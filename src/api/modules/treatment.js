import { get } from '../request'

/** 病人治疗疗程计划表 */
export const getTreatmentPlan = (patientId) => get(`/treatment/${patientId}`)
