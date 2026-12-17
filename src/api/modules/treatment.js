/**
 * ============================================================================
 * 文件：src/api/modules/treatment.js
 * 说明：治疗疗程相关接口
 * ----------------------------------------------------------------------------
 * 相关组件：
 *   - components/common/TreatmentPlanModal.vue  治疗疗程弹窗（病人总览 / 病房视图共用）
 * ============================================================================
 */
import { get, post } from '../request'

/**
 * 病人治疗疗程计划表
 * @param {number} patientId 病人 id
 * @returns {Promise<object>} 疗程数据（含每日治疗项目、检查记录等）
 */
export const getTreatmentPlan = (patientId) => get(`/treatment/${patientId}`)

/* ===== 治疗疗程项目编辑（医生 / 护士 / 住院管理人员） ===== */

/**
 * 新增治疗项目
 * @param {string} patientId 病人 id
 * @param {object} data { name, timable, days }  timable=true 时项目旁出现「⏱ 定时」按钮
 * @returns {Promise<object>} 新建的项目
 */
export const addTreatmentItem = (patientId, data) => post(`/treatment/${patientId}/items`, data)

/**
 * 修改治疗项目名称 / 是否可定时
 * @param {string} patientId 病人 id
 * @param {string} itemId 项目 id
 * @param {object} data { name, timable }
 * @returns {Promise<object>}
 */
export const updateTreatmentItem = (patientId, itemId, data) =>
  post(`/treatment/${patientId}/items/${itemId}/update`, data)

/**
 * 删除治疗项目
 * @param {string} patientId 病人 id
 * @param {string} itemId 项目 id
 * @returns {Promise<object>}
 */
export const deleteTreatmentItem = (patientId, itemId) =>
  post(`/treatment/${patientId}/items/${itemId}/delete`, {})
