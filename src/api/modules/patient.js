import { get } from '../request'

/**
 * 在院病人列表
 * @param {Object} filters - { keyword, disease, allergy, department }
 */
export const getPatients = (filters) => get('/patients', filters)

/** 病人详情 */
export const getPatient = (id) => get(`/patients/${id}`)
