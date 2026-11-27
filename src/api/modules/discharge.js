import { get, post } from '../request'

/** 病人通过床位提交出院申请，最终仍需医生和管理员审核。 */
export const submitDischarge = (data) => post('/discharges', data)

/** 出院申请列表（可按状态过滤） */
export const getDischarges = (status) => get('/discharges', { status })

/** 主治医生审核出院申请 */
export const doctorReview = (id, data) => post(`/discharges/${id}/doctor-review`, data)

/** 住院管理人员终审出院申请（内部校验费用/医生意见） */
export const adminReview = (id, data) => post(`/discharges/${id}/admin-review`, data)

/** 标记某费用项已缴纳（模拟缴费） */
export const payFee = (id, feeKey) => post(`/discharges/${id}/pay-fee`, { feeKey })
