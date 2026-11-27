import { get } from '../request'

/** 病房列表（含占用统计） */
export const getWards = () => get('/wards')

/** 某病房的病床与入住病人 */
export const getWardBeds = (wardId) => get(`/wards/${wardId}/beds`)

/** 可用病床（可按科室过滤，用于住院审核分配） */
export const getAvailableBeds = (department) => get('/beds/available', { department })

/** 病人端只使用脱敏床位信息，不能读取完整病人档案。 */
export const getPublicBeds = () => get('/public/beds')
