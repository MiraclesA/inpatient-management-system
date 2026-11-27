/**
 * Spring Boot API 端到端验收。
 *
 * 必须指向一份刚创建的隔离演示数据：本测试会提交申请、分床、
 * 办理模拟出院并改动通知。它不会启动或清理服务和数据。
 *
 * PowerShell:
 *   $env:TEST_API_URL='http://127.0.0.1:18080/api'
 *   $env:TEST_ISOLATED='yes'
 *   node tests/spring-api-acceptance.mjs
 */
import assert from 'node:assert/strict'

if (process.env.TEST_ISOLATED !== 'yes' || !process.env.TEST_API_URL) {
  throw new Error('本测试会写入数据。请明确设置 TEST_ISOLATED=yes 和隔离服务 TEST_API_URL。')
}

const base = new URL(process.env.TEST_API_URL)
if (!['127.0.0.1', 'localhost', '::1', '[::1]'].includes(base.hostname)) {
  throw new Error('验收测试只允许连接本机隔离服务。')
}
if (base.port === '8080') {
  throw new Error('拒绝使用常规服务端口 8080；请为隔离服务指定独立端口。')
}
const baseUrl = base.toString().replace(/\/$/, '')

async function request(method, endpoint, { token, body } = {}) {
  const response = await fetch(`${baseUrl}${endpoint}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  })
  const payload = await response.json()
  assert.equal(typeof payload.code, 'number', `${method} ${endpoint} 应返回统一响应`)
  if (response.ok) assert.equal(payload.code, 200, `${method} ${endpoint} 应返回成功码 200`)
  return { status: response.status, ...payload }
}

async function login(role) {
  const result = await request('POST', '/auth/login', { body: { username: role, password: '123456' } })
  assert.equal(result.status, 200, `${role} 登录失败`)
  assert.equal(result.data.user.role, role)
  assert.ok(result.data.token)
  assert.equal(result.data.user.password, undefined, '登录响应不能包含密码')
  return result.data.token
}

const unauthenticated = await request('GET', '/patients')
assert.equal(unauthenticated.status, 401, '医护病人列表必须先登录')
const invalidLogin = await request('POST', '/auth/login', { body: { username: 'doctor', password: 'wrong' } })
assert.equal(invalidLogin.status, 401)
const doctor = await login('doctor')
const nurse = await login('nurse')
const admin = await login('admin')

const patients = await request('GET', '/patients?department=呼吸内科', { token: doctor })
assert.equal(patients.status, 200)
assert.ok(patients.data.length > 0)
assert.ok(patients.data.every((person) => person.department === '呼吸内科'))
const patient = patients.data.find((person) => person.id === 'P-001')
assert.ok(patient, '隔离数据应包含种子病人 P-001')
assert.equal((await request('GET', '/patients/P-001', { token: nurse })).status, 200)
assert.equal((await request('GET', '/wards/1/beds', { token: doctor })).status, 200)
assert.equal((await request('GET', '/treatment/P-001', { token: doctor })).status, 200)

// 病人入口可以匿名使用；公开床位信息不应包含敏感病历。
const publicBeds = await request('GET', '/public/beds')
assert.equal(publicBeds.status, 200)
assert.ok(Array.isArray(publicBeds.data))
for (const bed of publicBeds.data) {
  for (const field of ['phone', 'address', 'disease', 'symptoms', 'allergy']) {
    assert.equal(bed[field], undefined, `公开床位不能包含 ${field}`)
  }
}

// 病人可匿名提出出院申请；费用必须由住院处之后核实，不能默认缴清。
const dischargeRequest = await request('POST', '/discharges', { body: { wardId: 1, bed: 1 } })
assert.equal(dischargeRequest.status, 200)
assert.equal(dischargeRequest.data.patientId, 'P-001')
assert.equal(dischargeRequest.data.status, '待主治医生审核')
assert.deepEqual(Object.keys(dischargeRequest.data.fees).sort(), ['check', 'drug', 'material'])
assert.ok(Object.values(dischargeRequest.data.fees).every((fee) => fee.paid === false), '新申请费用不能默认为已缴清')
assert.equal((await request('POST', '/discharges', { body: { wardId: 1, bed: 1 } })).status, 409, '同一病人不能重复提交待审核申请')
assert.equal((await request('POST', '/discharges', { body: { wardId: 1, bed: 4 } })).status, 404, '空床不能提交出院申请')

const form = { name: '自动验收病人', age: 32, gender: '女', phone: '13800009999', address: '测试地址', symptom: '测试症状', department: '呼吸内科' }
const admission = await request('POST', '/admissions', { body: form })
assert.equal(admission.status, 200)
assert.equal(admission.data.status, 'pending')
const available = await request('GET', '/beds/available?department=呼吸内科', { token: admin })
assert.ok(available.data.length > 0, '测试病区需要空床')
const chosen = { wardId: available.data[0].wardId, bed: available.data[0].bed }
const reviewBody = { approve: true, assigned: chosen }
assert.equal((await request('POST', `/admissions/${admission.data.id}/review`, { token: nurse, body: reviewBody })).status, 403)
const approved = await request('POST', `/admissions/${admission.data.id}/review`, { token: admin, body: reviewBody })
assert.equal(approved.status, 200)
assert.equal(approved.data.status, 'approved')
const ward = await request('GET', `/wards/${chosen.wardId}/beds`, { token: admin })
assert.equal(ward.data.beds.find((bed) => bed.bed === chosen.bed)?.patient?.name, form.name, '审核后病床必须显示新病人')
assert.equal((await request('POST', `/admissions/${admission.data.id}/review`, { token: admin, body: reviewBody })).status, 409, '重复审核应被拒绝')
assert.equal((await request('POST', '/admissions/A-001/review', { token: admin, body: reviewBody })).status, 409, '不能把同一病床重复分配')

// D-002 已有医生同意，但检查费未付；先拒绝终审，缴费后才允许通过。
const discharges = await request('GET', '/discharges', { token: admin })
assert.ok(discharges.data.find((entry) => entry.id === 'D-002'))
assert.equal((await request('POST', '/discharges/D-002/admin-review', { token: admin, body: { approve: true } })).status, 409)
assert.equal((await request('POST', '/discharges/D-002/pay-fee', { token: admin, body: { feeKey: 'check' } })).status, 200)
assert.equal((await request('POST', '/discharges/D-002/admin-review', { token: admin, body: { approve: true } })).status, 200)
const afterDischarge = await request('GET', '/wards/4/beds', { token: admin })
assert.equal(afterDischarge.data.beds.find((bed) => bed.bed === 1)?.patient, null, '出院后应释放床位')
assert.equal((await request('POST', '/discharges/D-001/doctor-review', { token: nurse, body: { approve: true } })).status, 403)
assert.equal((await request('POST', '/discharges/D-001/doctor-review', { token: doctor, body: { approve: true } })).status, 200)
assert.equal((await request('POST', '/discharges/D-001/admin-review', { token: admin, body: { approve: true } })).status, 200)

const call = await request('POST', '/messages/call', { body: { room: '301', bed: 1, target: 'nurse' } })
assert.equal(call.status, 200)
assert.equal((await request('POST', '/messages/timer', { token: nurse, body: { content: '301房1床排痰结束' } })).status, 200)
const timer = await request('POST', '/messages/timers', { token: nurse, body: { room: '301', bed: 1, itemName: '排痰', minutes: 1 } })
assert.equal(timer.status, 200)
assert.ok(timer.data.id && Number(timer.data.dueAt) > Date.now(), '定时器应返回未来的到期时间')
const activeTimers = await request('GET', '/messages/timers', { token: nurse })
assert.ok(activeTimers.data.some((item) => item.id === timer.data.id), '重新进入页面时应能恢复定时器')
assert.equal((await request('POST', `/messages/timers/${timer.data.id}/cancel`, { token: nurse, body: {} })).status, 200)
assert.ok(!(await request('GET', '/messages/timers', { token: nurse })).data.some((item) => item.id === timer.data.id), '取消后定时器不应保留在活动列表')
// 使用短时间隔验证后台调度：无需打开页面，到期只生成一条通知。
const due = await request('POST', '/messages/timers', { token: nurse, body: { room: '301', bed: 1, itemName: '验收到期提醒', minutes: 0.03 } })
assert.equal(due.status, 200)
await new Promise((resolve) => setTimeout(resolve, 3500))
const afterDue = await request('GET', '/messages', { token: nurse })
assert.equal(afterDue.data.filter((message) => message.id === `timer-${due.data.id}`).length, 1, '到期后应产生一条通知')
await new Promise((resolve) => setTimeout(resolve, 1200))
const afterAgain = await request('GET', '/messages', { token: nurse })
assert.equal(afterAgain.data.filter((message) => message.id === `timer-${due.data.id}`).length, 1, '到期通知不能重复生成')
const messages = await request('GET', '/messages', { token: nurse })
assert.ok(messages.data.some((message) => message.id === call.data.id))
assert.equal((await request('POST', `/messages/${call.data.id}/read`, { token: nurse, body: {} })).status, 200)
assert.equal((await request('POST', '/checks', { token: nurse, body: { patientId: 'P-001', content: '测试' } })).status, 403)
assert.equal((await request('POST', '/checks', { token: doctor, body: { patientId: 'P-001', content: '测试检查结果' } })).status, 200)
const checks = await request('GET', '/checks?patientId=P-001', { token: doctor })
assert.ok(checks.data.some((record) => record.content === '测试检查结果'))

console.log('Spring API 验收通过：登录、权限、匿名床位、分床、出院、呼叫、消息和检查记录。')
