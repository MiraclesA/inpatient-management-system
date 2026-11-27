/**
 * Mock 路由：模拟后端接口行为（延迟、统一结构、错误）
 * 页面通过 src/api/request.js 调用，USE_MOCK=true 时进入此处。
 */
import * as db from './db'

const delay = (ms = 400 + Math.random() * 300) => new Promise((r) => setTimeout(r, ms))

/** 业务错误（模拟后端 code != 200） */
class ApiError extends Error {}

const ok = (data) => data
const fail = (message) => {
  throw new ApiError(message)
}

// Mock 仅用于前端演示；页面刷新会丢失任务，真实模式由服务端持久化。
const mockTimers = []

/** 格式化当前时间 */
function fmt(date) {
  const p = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())} ${p(date.getHours())}:${p(date.getMinutes())}`
}

/** 路由表：{ method, path, handler }，path 支持以 : 开头的参数占位 */
const routes = [
  /* ---------- 登录 ---------- */
  {
    method: 'POST', path: '/auth/login',
    handler: ({ data }) => {
      const { username, password } = data
      const user = db.users.find((u) => u.username === username)
      if (!user) fail('用户不存在，请检查用户名')
      if (user.password !== password) fail('密码错误，请重新输入')
      const { password: _pwd, ...safe } = user
      return ok({ token: `mock-token-${user.role}-${Date.now()}`, user: safe })
    },
  },

  /* ---------- 病人 ---------- */
  {
    method: 'GET', path: '/patients',
    handler: ({ params }) => {
      let list = [...db.patients]
      if (params.keyword) {
        const k = params.keyword.trim()
        list = list.filter((p) => p.name.includes(k) || p.phone.includes(k))
      }
      if (params.disease) list = list.filter((p) => p.disease === params.disease)
      if (params.allergy) list = list.filter((p) => p.allergy === params.allergy)
      if (params.department) list = list.filter((p) => p.department === params.department)
      // 附加病房信息
      return ok(list.map((p) => ({
        ...p,
        wardName: wardOf(p.wardId)?.name ?? '',
        building: wardOf(p.wardId)?.building ?? '',
      })))
    },
  },
  {
    method: 'GET', path: '/patients/:id',
    handler: ({ pathParams }) => {
      const p = db.patients.find((x) => x.id === pathParams.id)
      if (!p) fail('未找到该病人')
      return ok({ ...p, wardName: wardOf(p.wardId)?.name ?? '' })
    },
  },

  /* ---------- 病房 / 病床 ---------- */
  {
    method: 'GET', path: '/public/beds',
    handler: () => ok(db.patients.map((p) => ({
      wardId: p.wardId, wardName: wardOf(p.wardId)?.name ?? '',
      building: wardOf(p.wardId)?.building ?? '', bed: p.bed,
    }))),
  },
  {
    method: 'GET', path: '/wards',
    handler: () =>
      ok(db.wards.map((w) => {
        const occupied = db.wardOccupancy(w.id)
        return { ...w, occupied, available: w.bedsCount - occupied }
      })),
  },
  {
    method: 'GET', path: '/wards/:id/beds',
    handler: ({ pathParams }) => {
      const ward = wardOf(Number(pathParams.id))
      if (!ward) fail('未找到该病房')
      const beds = []
      for (let i = 1; i <= ward.bedsCount; i++) {
        const patient = db.patients.find((p) => p.wardId === ward.id && p.bed === i)
        beds.push({
          bed: i,
          patient: patient
            ? { id: patient.id, name: patient.name, age: patient.age, gender: patient.gender, disease: patient.disease, symptoms: patient.symptoms, cured: patient.cured }
            : null,
        })
      }
      return ok({ ward, beds })
    },
  },
  {
    method: 'GET', path: '/beds/available',
    handler: ({ params }) => {
      let list = db.wards
      if (params.department) list = list.filter((w) => w.department === params.department)
      const result = []
      list.forEach((w) => {
        for (let i = 1; i <= w.bedsCount; i++) {
          if (!db.patients.some((p) => p.wardId === w.id && p.bed === i)) {
            result.push({ wardId: w.id, bed: i, building: w.building, name: w.name, department: w.department })
          }
        }
      })
      return ok(result)
    },
  },

  /* ---------- 治疗疗程 ---------- */
  {
    method: 'GET', path: '/treatment/:patientId',
    handler: ({ pathParams }) => {
      const p = db.patients.find((x) => x.id === pathParams.patientId)
      if (!p) fail('未找到该病人')
      return ok(db.treatmentPlans[p.id] ?? db.defaultPlan(p))
    },
  },

  /* ---------- 住院申请 ---------- */
  {
    method: 'POST', path: '/admissions',
    handler: ({ data }) => {
      if (!data.name || !data.phone) fail('姓名与联系方式为必填项')
      if (db.admissions.some((a) => a.name === data.name && a.status === 'pending')) {
        fail('您已有一份待审核的申请，请勿重复提交')
      }
      const record = {
        id: db.nextId('A'), ...data,
        status: 'pending', applyTime: fmt(new Date()), reviewNote: '', assigned: null,
      }
      db.admissions.unshift(record)
      return ok(record)
    },
  },
  {
    method: 'GET', path: '/admissions',
    handler: ({ params }) => {
      let list = [...db.admissions]
      if (params.status) list = list.filter((a) => a.status === params.status)
      return ok(list)
    },
  },
  {
    method: 'POST', path: '/admissions/:id/review',
    handler: ({ pathParams, data }) => {
      const record = db.admissions.find((a) => a.id === pathParams.id)
      if (!record) fail('申请不存在')
      if (record.status !== 'pending') fail('该申请已完成审核，请刷新页面')
      if (data.approve) {
        if (!data.assigned) fail('请先为病人指定病床')
        const { wardId, bed } = data.assigned
        const ward = wardOf(wardId)
        if (!ward) fail('病房不存在')
        if (db.patients.some((p) => p.wardId === wardId && p.bed === bed)) fail('该病床已被占用，请重新选择')
        record.status = 'approved'
        record.assigned = { wardId, bed }
        record.reviewNote = data.note || `审核通过，已安排入住 ${ward.building} ${ward.name} 病房 ${bed} 床`
      } else {
        record.status = 'rejected'
        record.reviewNote = data.note || '不符合住院条件'
      }
      return ok(record)
    },
  },

  /* ---------- 出院申请 ---------- */
  {
    method: 'POST', path: '/discharges',
    handler: ({ data }) => {
      const p = db.patients.find((patient) => String(patient.wardId) === String(data.wardId) && String(patient.bed) === String(data.bed))
      if (!p) fail('未找到对应的在院床位')
      if (db.discharges.some((item) => item.patientId === p.id && ['待主治医生审核', '待管理员审核'].includes(item.status))) fail('该床位已有待审核的出院申请')
      const fee = (label) => ({ label: `${label}（待核实）`, amount: 0, paid: false })
      const record = { id: db.nextId('D'), patientId: p.id, applyTime: fmt(new Date()), status: '待主治医生审核', fees: { drug: fee('药物费用'), material: fee('耗材费用'), check: fee('检查费用') }, doctorApproved: null, doctorNote: '', cured: !!p.cured }
      db.discharges.unshift(record)
      return ok(record)
    },
  },
  {
    method: 'GET', path: '/discharges',
    handler: ({ params }) => {
      let list = [...db.discharges]
      if (params.status) list = list.filter((d) => d.status === params.status)
      return ok(list.map((d) => {
        const p = patientOf(d.patientId)
        const w = p ? wardOf(p.wardId) : null
        return {
          ...d,
          patient: p ? { ...p, wardName: w?.name ?? '', building: w?.building ?? '' } : null,
        }
      }))
    },
  },
  {
    method: 'POST', path: '/discharges/:id/doctor-review',
    handler: ({ pathParams, data }) => {
      const d = db.discharges.find((x) => x.id === pathParams.id)
      if (!d) fail('出院申请不存在')
      if (d.status !== '待主治医生审核') fail('当前节点不可由主治医生审核')
      if (data.approve) {
        d.doctorApproved = true
        d.doctorNote = data.note || (data.curedAgreed ? '病人尚未完全治愈，经协商后同意出院' : '同意出院')
        d.status = '待管理员审核'
      } else {
        d.doctorApproved = false
        d.doctorNote = data.note || '不同意出院'
        d.status = '已驳回'
      }
      return ok(d)
    },
  },
  {
    method: 'POST', path: '/discharges/:id/pay-fee',
    handler: ({ pathParams, data }) => {
      const d = db.discharges.find((x) => x.id === pathParams.id)
      if (!d) fail('出院申请不存在')
      if (!d.fees[data.feeKey]) fail('费用项不存在')
      d.fees[data.feeKey].paid = true
      return ok(d)
    },
  },
  {
    method: 'POST', path: '/discharges/:id/admin-review',
    handler: ({ pathParams, data }) => {
      const d = db.discharges.find((x) => x.id === pathParams.id)
      if (!d) fail('出院申请不存在')
      if (d.status !== '待管理员审核') fail('当前节点不可由住院管理人员审核')
      if (!data.approve) {
        d.status = '已驳回'
        d.reviewNote = data.note || '审核未通过'
        return ok(d)
      }
      // 三项校验：住院费已交（药物/耗材/检查） + 主治医生同意
      const unpaid = Object.values(d.fees).filter((f) => !f.paid)
      if (unpaid.length) fail(`住院费尚未缴清（${unpaid.map((f) => f.label).join('、')}），不能通过`)
      if (!d.doctorApproved) fail('主治医生尚未同意出院，不能通过')
      d.status = '已通过'
      d.reviewNote = '费用已缴清且主治医生同意，准予出院'
      // 办理出院：病人离院
      const idx = db.patients.findIndex((p) => p.id === d.patientId)
      if (idx >= 0) db.patients.splice(idx, 1)
      return ok(d)
    },
  },

  /* ---------- 消息 ---------- */
  {
    method: 'GET', path: '/messages/timers',
    handler: () => ok(mockTimers.filter((timer) => timer.dueAt > Date.now()).map(({ handle, ...timer }) => timer)),
  },
  {
    method: 'POST', path: '/messages/timers',
    handler: ({ data }) => {
      const minutes = Number(data.minutes)
      if (!data.room || !data.bed || !data.itemName || !Number.isFinite(minutes) || minutes < 1 || minutes > 120) fail('请输入有效的定时信息')
      if (mockTimers.some((timer) => String(timer.room) === String(data.room) && String(timer.bed) === String(data.bed) && timer.itemName === data.itemName)) fail('该项目已有进行中的定时任务')
      const timer = { id: `T-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`, room: data.room, bed: data.bed, itemName: data.itemName, dueAt: Date.now() + minutes * 60000 }
      timer.handle = setTimeout(() => {
        const index = mockTimers.indexOf(timer)
        if (index < 0) return
        mockTimers.splice(index, 1)
        db.messages.unshift({ id: db.nextId('M'), type: 'timer', content: `${timer.room}房${timer.bed}床${timer.itemName}结束`, time: fmt(new Date()), read: false })
      }, minutes * 60000)
      mockTimers.push(timer)
      const { handle, ...safe } = timer
      return ok(safe)
    },
  },
  {
    method: 'POST', path: '/messages/timers/:id/cancel',
    handler: ({ pathParams }) => {
      const index = mockTimers.findIndex((timer) => timer.id === pathParams.id)
      if (index < 0) fail('定时任务不存在或已完成')
      clearTimeout(mockTimers[index].handle)
      mockTimers.splice(index, 1)
      return ok(true)
    },
  },
  {
    method: 'GET', path: '/messages',
    handler: () => ok([...db.messages]),
  },
  {
    method: 'POST', path: '/messages/call',
    handler: ({ data }) => {
      const { room, bed, target } = data
      if (!room || !bed) fail('请选择病房与病床')
      const record = {
        id: db.nextId('M'), type: 'call',
        content: `${room}房${bed}床病人呼叫${target === 'doctor' ? '医生' : '护士'}`,
        time: fmt(new Date()), read: false,
      }
      db.messages.unshift(record)
      return ok(record)
    },
  },
  {
    method: 'POST', path: '/messages/timer',
    handler: ({ data }) => {
      const record = {
        id: db.nextId('M'), type: 'timer',
        content: data.content, time: fmt(new Date()), read: false,
      }
      db.messages.unshift(record)
      return ok(record)
    },
  },
  {
    method: 'POST', path: '/messages/:id/read',
    handler: ({ pathParams }) => {
      const m = db.messages.find((x) => x.id === pathParams.id)
      if (m) m.read = true
      return ok(true)
    },
  },
  {
    method: 'POST', path: '/messages/read-all',
    handler: () => {
      db.messages.forEach((m) => (m.read = true))
      return ok(true)
    },
  },

  /* ---------- 检查记录 ---------- */
  {
    method: 'GET', path: '/checks',
    handler: ({ params }) => {
      let list = [...db.checkRecords]
      if (params.patientId) list = list.filter((c) => c.patientId === params.patientId)
      return ok(list.reverse())
    },
  },
  {
    method: 'POST', path: '/checks',
    handler: ({ data }) => {
      const patient = patientOf(data.patientId)
      if (!patient) fail('请选择病人')
      if (!data.content || !data.content.trim()) fail('请填写检查结果')
      const record = {
        id: db.nextId('C'), patientId: patient.id, patientName: patient.name,
        doctor: data.doctor || '', time: fmt(new Date()), content: data.content.trim(),
      }
      db.checkRecords.push(record)
      return ok(record)
    },
  },
]

/* ---------- 路由匹配 ---------- */
function wardOf(id) {
  return db.wards.find((w) => w.id === id)
}
function patientOf(id) {
  return db.patients.find((p) => p.id === id) || null
}

function match(method, path) {
  for (const route of routes) {
    if (route.method !== method) continue
    const rp = route.path.split('/')
    const pp = path.split('/')
    if (rp.length !== pp.length) continue
    const pathParams = {}
    let matched = true
    for (let i = 0; i < rp.length; i++) {
      if (rp[i].startsWith(':')) pathParams[rp[i].slice(1)] = pp[i]
      else if (rp[i] !== pp[i]) { matched = false; break }
    }
    if (matched) return { route, pathParams }
  }
  return null
}

export async function handleMock(method, path, { params, data } = {}) {
  await delay()
  const found = match(method, path)
  if (!found) {
    throw new ApiError(`接口不存在：${method} ${path}`)
  }
  return found.route.handler({ params: params || {}, data: data || {}, pathParams: found.pathParams })
}
