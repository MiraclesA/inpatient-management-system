import { get, post } from '../request'

/** 检查记录列表（可按病人过滤） */
export const getCheckRecords = (patientId) => get('/checks', { patientId })

/** 医生提交检查结果 */
export const addCheckRecord = (data) => post('/checks', data)
