/**
 * ============================================================================
 * 文件：src/api/modules/patient.js
 * 说明：病人相关接口
 * ----------------------------------------------------------------------------
 * 相关页面：
 *   - views/PatientsView.vue      病人总览列表与筛选
 *   - views/CheckRecordsView.vue  检查记录页的病人下拉选择
 * ============================================================================
 */
import { get, post } from '../request'

/**
 * 在院病人列表
 * @param {Object} filters - { keyword, disease, allergy, department }
 *   keyword    姓名 / 手机号关键字
 *   disease    病名筛选
 *   allergy    药物过敏筛选
 *   department 住院科筛选
 * @returns {Promise<Array>} 病人列表
 */
export const getPatients = (filters) => get('/patients', filters)

/**
 * 病人详情
 * @param {number} id 病人 id
 * @returns {Promise<object>}
 */
export const getPatient = (id) => get(`/patients/${id}`)

/**
 * 修改病人药物过敏史（医生 / 护士 / 住院管理人员）
 * @param {string} id 病人 id
 * @param {string} allergy 过敏史文案；无过敏填「无」
 * @returns {Promise<object>} 更新后的病人信息
 */
export const updateAllergy = (id, allergy) => post(`/patients/${id}/allergy`, { allergy })
