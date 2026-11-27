import { get, post } from '../request'

/** 病人提交住院申请 */
export const submitAdmission = (data) => post('/admissions', data)

/** 住院申请列表（可按状态过滤） */
export const getAdmissions = (status) => get('/admissions', { status })

/** 住院管理人员审核：通过需传 assigned: { wardId, bed }，驳回传 note */
export const reviewAdmission = (id, data) => post(`/admissions/${id}/review`, data)
