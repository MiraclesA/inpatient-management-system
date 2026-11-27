/**
 * Mock 数据库（内存模拟）
 * 后端对接后此目录可整体移除，或保留用于离线开发演示。
 */

let seq = 1000
export const nextId = (prefix) => `${prefix}-${++seq}`

/** 系统用户（登录账号） */
export const users = [
  { id: 1, username: 'doctor', password: '123456', name: '张三', role: 'doctor', title: '主治医生' },
  { id: 2, username: 'nurse', password: '123456', name: '李梅', role: 'nurse', title: '护士' },
  { id: 3, username: 'admin', password: '123456', name: '王强', role: 'admin', title: '住院管理人员' },
]

/** 病房（住院楼） */
export const wards = [
  { id: 1, building: '内科楼', name: '301', department: '呼吸内科', bedsCount: 4 },
  { id: 2, building: '内科楼', name: '302', department: '心血管内科', bedsCount: 4 },
  { id: 3, building: '内科楼', name: '303', department: '消化内科', bedsCount: 6 },
  { id: 4, building: '外科楼', name: '201', department: '普外科', bedsCount: 4 },
  { id: 5, building: '外科楼', name: '202', department: '骨科', bedsCount: 6 },
  { id: 6, building: '儿科楼', name: '101', department: '儿科', bedsCount: 4 },
]

/** 在院病人 */
export const patients = [
  { id: 'P-001', name: '陈建国', age: 58, gender: '男', phone: '13800000001', address: '幸福市平安区幸福路12号', disease: '细菌性肺炎', symptoms: '咳嗽咳痰、发热（最高38.5℃）、胸闷乏力，双肺可闻及湿啰音', allergy: '青霉素过敏', department: '呼吸内科', wardId: 1, bed: 1, doctor: '张三', admissionDate: '2026-11-18', cured: false },
  { id: 'P-002', name: '刘芳', age: 45, gender: '女', phone: '13800000002', address: '幸福市平安区文化路8号', disease: '哮喘', symptoms: '反复喘息、夜间咳嗽加重，可闻及哮鸣音', allergy: '无', department: '呼吸内科', wardId: 1, bed: 2, doctor: '张三', admissionDate: '2026-11-20', cured: false },
  { id: 'P-003', name: '赵敏', age: 62, gender: '男', phone: '13800000003', address: '幸福市朝阳街21号', disease: '高血压3级', symptoms: '头晕头痛，血压 180/110mmHg，心悸', allergy: '无', department: '心血管内科', wardId: 2, bed: 1, doctor: '张三', admissionDate: '2026-11-15', cured: false },
  { id: 'P-004', name: '孙丽华', age: 70, gender: '女', phone: '13800000004', address: '幸福市和平里5号院', disease: '冠心病', symptoms: '心前区闷痛，活动后气短', allergy: '头孢类过敏', department: '心血管内科', wardId: 2, bed: 2, doctor: '张三', admissionDate: '2026-11-12', cured: false },
  { id: 'P-005', name: '周涛', age: 36, gender: '男', phone: '13800000005', address: '幸福市学院路66号', disease: '急性胃肠炎', symptoms: '腹痛腹泻、恶心呕吐，已明显缓解', allergy: '无', department: '消化内科', wardId: 3, bed: 1, doctor: '张三', admissionDate: '2026-11-19', cured: true },
  { id: 'P-006', name: '吴秀英', age: 54, gender: '女', phone: '13800000006', address: '幸福市建设路99号', disease: '肝硬化', symptoms: '乏力腹胀、食欲减退、下肢轻度水肿', allergy: '无', department: '消化内科', wardId: 3, bed: 2, doctor: '张三', admissionDate: '2026-11-10', cured: false },
  { id: 'P-007', name: '郑浩', age: 29, gender: '男', phone: '13800000007', address: '幸福市高新区创新路3号', disease: '急性阑尾炎（术后）', symptoms: '转移性右下腹痛，阑尾切除术后恢复中，切口愈合良好', allergy: '无', department: '普外科', wardId: 4, bed: 1, doctor: '张三', admissionDate: '2026-11-21', cured: true },
  { id: 'P-008', name: '冯桂香', age: 48, gender: '女', phone: '13800000008', address: '幸福市西城区新华街18号', disease: '胆结石', symptoms: '右上腹阵发性绞痛，向右肩背部放射', allergy: '磺胺类过敏', department: '普外科', wardId: 4, bed: 2, doctor: '张三', admissionDate: '2026-11-17', cured: false },
  { id: 'P-009', name: '韩磊', age: 41, gender: '男', phone: '13800000009', address: '幸福市南湖路45号', disease: '胫骨骨折', symptoms: '右小腿肿痛、活动受限，石膏外固定中', allergy: '无', department: '骨科', wardId: 5, bed: 1, doctor: '张三', admissionDate: '2026-11-14', cured: false },
  { id: 'P-010', name: '曹雪', age: 8, gender: '女', phone: '13800000010', address: '幸福市桃花园小区', disease: '小儿肺炎', symptoms: '发热咳嗽、气促，双肺纹理增粗', allergy: '无', department: '儿科', wardId: 6, bed: 1, doctor: '张三', admissionDate: '2026-11-22', cured: false },
  { id: 'P-011', name: '侯宇轩', age: 5, gender: '男', phone: '13800000011', address: '幸福市梧桐苑', disease: '手足口病', symptoms: '手足皮疹、口腔疱疹伴发热，现已退热', allergy: '无', department: '儿科', wardId: 6, bed: 2, doctor: '张三', admissionDate: '2026-11-16', cured: true },
  { id: 'P-012', name: '林淑芬', age: 66, gender: '女', phone: '13800000012', address: '幸福市东湖小区', disease: '慢性阻塞性肺疾病', symptoms: '慢性咳嗽咳痰、活动后呼吸困难', allergy: '无', department: '呼吸内科', wardId: 1, bed: 3, doctor: '张三', admissionDate: '2026-11-08', cured: false },
  { id: 'P-013', name: '高翔', age: 33, gender: '男', phone: '13800000013', address: '幸福市青年路77号', disease: '消化道溃疡', symptoms: '上腹隐痛、反酸嗳气，大便潜血转阴', allergy: '无', department: '消化内科', wardId: 3, bed: 3, doctor: '张三', admissionDate: '2026-11-13', cured: true },
  { id: 'P-014', name: '秦岚', age: 25, gender: '女', phone: '13800000014', address: '幸福市望江路30号', disease: '腰椎间盘突出', symptoms: '腰痛伴左下肢放射痛，直腿抬高试验阳性', allergy: '无', department: '骨科', wardId: 5, bed: 2, doctor: '张三', admissionDate: '2026-11-11', cured: false },
]

/** 住院申请（病人提交） */
export const admissions = [
  { id: 'A-001', name: '罗大勇', age: 52, gender: '男', phone: '13911110001', address: '幸福市湖滨路2号', symptom: '发热咳嗽三天，疑似肺炎，申请呼吸内科住院', department: '呼吸内科', status: 'pending', applyTime: '2026-11-22 09:30', reviewNote: '', assigned: null },
  { id: 'A-002', name: '唐婷', age: 30, gender: '女', phone: '13911110002', address: '幸福市明珠广场A座', symptom: '体检发现胆囊息肉，拟入院手术治疗', department: '普外科', status: 'pending', applyTime: '2026-11-22 10:15', reviewNote: '', assigned: null },
  { id: 'A-003', name: '邓小川', age: 7, gender: '男', phone: '13911110003', address: '幸福市康乐家园', symptom: '发热伴皮疹两天，申请儿科住院观察', department: '儿科', status: 'pending', applyTime: '2026-11-23 08:40', reviewNote: '', assigned: null },
  { id: 'A-004', name: '姜文斌', age: 61, gender: '男', phone: '13911110004', address: '幸福市杏花村', symptom: '慢性胃炎加重，上腹持续隐痛', department: '消化内科', status: 'approved', applyTime: '2026-11-21 15:20', reviewNote: '审核通过，已安排病床', assigned: { wardId: 3, bed: 4 } },
  { id: 'A-005', name: '何雨', age: 40, gender: '女', phone: '13911110005', address: '幸福市春晖路9号', symptom: '甲状腺结节，申请外科手术治疗', department: '普外科', status: 'rejected', applyTime: '2026-11-20 11:00', reviewNote: '当前科室病床已满，建议到合作医院就诊', assigned: null },
]

/** 出院申请（费用/主治医生/管理员三级审核） */
export const discharges = [
  {
    id: 'D-001', patientId: 'P-005', applyTime: '2026-11-23 08:00', status: '待主治医生审核',
    fees: { drug: { label: '药物费用', amount: 680, paid: true }, material: { label: '耗材费用', amount: 120, paid: true }, check: { label: '检查费用', amount: 300, paid: true } },
    doctorApproved: null, doctorNote: '', cured: true,
  },
  {
    id: 'D-002', patientId: 'P-007', applyTime: '2026-11-23 09:10', status: '待管理员审核',
    fees: { drug: { label: '药物费用', amount: 540, paid: true }, material: { label: '耗材费用', amount: 200, paid: true }, check: { label: '检查费用', amount: 350, paid: false } },
    doctorApproved: true, doctorNote: '术后恢复良好，同意出院', cured: true,
  },
  {
    id: 'D-003', patientId: 'P-011', applyTime: '2026-11-22 14:30', status: '已通过',
    fees: { drug: { label: '药物费用', amount: 320, paid: true }, material: { label: '耗材费用', amount: 80, paid: true }, check: { label: '检查费用', amount: 150, paid: true } },
    doctorApproved: true, doctorNote: '疱疹消退，体温正常，同意出院', cured: true,
  },
  {
    id: 'D-004', patientId: 'P-003', applyTime: '2026-11-21 16:40', status: '已驳回',
    fees: { drug: { label: '药物费用', amount: 410, paid: true }, material: { label: '耗材费用', amount: 60, paid: true }, check: { label: '检查费用', amount: 220, paid: true } },
    doctorApproved: false, doctorNote: '血压尚未控制达标，病情不稳定，暂不同意出院', cured: false,
  },
]

/** 治疗疗程计划（按病人 id 索引） */
export const treatmentPlans = {
  'P-001': {
    startDate: '2026-11-18',
    dischargeReady: false,
    items: [
      { id: 'T1', name: '服药：连花清瘟冲剂，一日三次，一次一包', timable: false, schedule: [
        { day: 1, content: '一次一包', status: 'done' }, { day: 2, content: '一次一包', status: 'done' },
        { day: 3, content: '一次一包', status: 'done' }, { day: 4, content: '一次一包', status: 'doing' },
        { day: 5, content: '一次一包', status: 'pending' } ] },
      { id: 'T2', name: '静脉输液：氯化钠药水一瓶', timable: false, schedule: [
        { day: 1, content: '500ml，缓慢滴注', status: 'done' }, { day: 2, content: '500ml，缓慢滴注', status: 'done' },
        { day: 3, content: '500ml，缓慢滴注', status: 'doing' }, { day: 4, content: '', status: 'pending' } ] },
      { id: 'T3', name: '排痰', timable: true, schedule: [
        { day: 1, content: '雾化后协助排痰', status: 'done' }, { day: 2, content: '每2小时协助排痰一次', status: 'doing' },
        { day: 3, content: '每2小时协助排痰一次', status: 'pending' }, { day: 4, content: '每2小时协助排痰一次', status: 'pending' },
        { day: 5, content: '按医嘱执行', status: 'pending' } ] },
      { id: 'T4', name: '张三医生检查', timable: false, schedule: [
        { day: 1, content: '检查结果：双肺呼吸音粗，可闻及湿啰音', status: 'done' },
        { day: 3, content: '复查血常规', status: 'pending' } ] },
    ],
  },
  'P-007': {
    startDate: '2026-11-21',
    dischargeReady: true,
    items: [
      { id: 'T1', name: '静脉输液：头孢呋辛钠抗感染', timable: false, schedule: [
        { day: 1, content: '每日两次', status: 'done' }, { day: 2, content: '每日两次', status: 'done' },
        { day: 3, content: '每日两次', status: 'doing' } ] },
      { id: 'T2', name: '下床活动（循序渐进）', timable: false, schedule: [
        { day: 2, content: '床边站立，每次5分钟', status: 'doing' }, { day: 3, content: '病室内行走', status: 'pending' } ] },
      { id: 'T3', name: '张三医生检查', timable: false, schedule: [
        { day: 3, content: '切口换药并评估愈合情况', status: 'pending' } ] },
    ],
  },
  'P-009': {
    startDate: '2026-11-14',
    dischargeReady: false,
    items: [
      { id: 'T1', name: '患肢消肿止痛治疗', timable: false, schedule: [
        { day: 1, content: '甘露醇静滴', status: 'done' }, { day: 2, content: '甘露醇静滴', status: 'done' },
        { day: 3, content: '甘露醇静滴', status: 'done' }, { day: 4, content: '改口服止痛药', status: 'doing' } ] },
      { id: 'T2', name: '抬高患肢、观察末梢血运', timable: false, schedule: [
        { day: 1, content: '每班交接记录', status: 'done' }, { day: 2, content: '每班交接记录', status: 'done' },
        { day: 3, content: '每班交接记录', status: 'done' }, { day: 4, content: '每班交接记录', status: 'doing' } ] },
      { id: 'T3', name: '张三医生检查', timable: false, schedule: [
        { day: 7, content: '复查右胫骨X线', status: 'pending' } ] },
    ],
  },
  'P-010': {
    startDate: '2026-11-22',
    dischargeReady: false,
    items: [
      { id: 'T1', name: '雾化吸入', timable: true, schedule: [
        { day: 1, content: '布地奈德混悬液，每日两次', status: 'doing' }, { day: 2, content: '布地奈德混悬液，每日两次', status: 'pending' },
        { day: 3, content: '布地奈德混悬液，每日两次', status: 'pending' } ] },
      { id: 'T2', name: '服药：小儿肺热咳喘口服液', timable: false, schedule: [
        { day: 1, content: '按体重计算剂量，一日三次', status: 'doing' }, { day: 2, content: '按体重计算剂量，一日三次', status: 'pending' },
        { day: 3, content: '按体重计算剂量，一日三次', status: 'pending' } ] },
      { id: 'T3', name: '张三医生检查', timable: false, schedule: [
        { day: 2, content: '听诊评估肺部体征', status: 'pending' } ] },
    ],
  },
}

/** 未配置专属计划的病人，按是否治愈生成通用计划 */
export function defaultPlan(patient) {
  return {
    startDate: patient.admissionDate,
    dischargeReady: !!patient.cured,
    items: [
      { id: 'T1', name: '按医嘱用药', timable: false, schedule: [
        { day: 1, content: '遵医嘱执行', status: 'done' }, { day: 2, content: '遵医嘱执行', status: 'done' },
        { day: 3, content: '遵医嘱执行', status: 'doing' } ] },
      { id: 'T2', name: '生命体征监测', timable: false, schedule: [
        { day: 1, content: '每日两次', status: 'done' }, { day: 2, content: '每日两次', status: 'done' },
        { day: 3, content: '每日两次', status: 'doing' } ] },
      { id: 'T3', name: '张三医生查房', timable: false, schedule: [
        { day: 1, content: '常规查房', status: 'done' }, { day: 3, content: '评估病情', status: 'pending' } ] },
    ],
  }
}

/** 消息（病人呼叫 / 定时器提醒） */
export const messages = [
  { id: 'M-001', type: 'timer', content: '301房1床排痰结束', time: '2026-11-23 09:05', read: true },
  { id: 'M-002', type: 'call', content: '101房2床病人呼叫护士', time: '2026-11-23 10:20', read: false },
]

/** 医生检查记录 */
export const checkRecords = [
  { id: 'C-001', patientId: 'P-001', patientName: '陈建国', doctor: '张三', time: '2026-11-19 09:00', content: '双肺呼吸音粗，可闻及湿啰音，继续抗感染治疗，注意观察体温变化。' },
  { id: 'C-002', patientId: 'P-004', patientName: '孙丽华', doctor: '张三', time: '2026-11-22 15:30', content: '心前区闷痛较前减轻，复查心电图未见动态变化，继续目前治疗方案。' },
]

/** 辅助：查询病房占用情况 */
export function wardOccupancy(wardId) {
  return patients.filter((p) => p.wardId === wardId).length
}
