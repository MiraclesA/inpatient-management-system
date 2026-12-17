import { get, post } from '../../utils/request'

// 医生端 · 写检查结果（对应需求第 10 条：医生在自己的小程序上写病人的检查结果）
// 流程：选择在院病人 → 填写检查结果 → 提交；下方显示该病人的历史检查记录
Page({
  data: {
    isDoctor: false,
    patients: [],
    patientLabels: [],
    patientIndex: -1,
    content: '',
    records: [], // 当前选中病人的历史检查记录
    loading: true,
    recordsLoading: false,
    submitting: false,
    error: '',
  },

  onShow() {
    const user = wx.getStorageSync('user') || null
    if (!wx.getStorageSync('token')) {
      wx.redirectTo({ url: '/pages/login/login' })
      return
    }
    // 后端只允许 doctor 角色新增检查记录，这里先拦截，提示更友好
    this.setData({ isDoctor: !!user && user.role === 'doctor' })
    if (user && user.role === 'doctor') this.fetchPatients()
    else this.setData({ loading: false })
  },

  async fetchPatients() {
    this.setData({ loading: true, error: '' })
    try {
      const patients = await get('/patients')
      this.setData({
        patients,
        patientLabels: patients.map((p) => `${p.name}（${p.wardId}病房 ${p.bed}床）`),
      })
    } catch (e) {
      this.setData({ error: e.message || '加载病人列表失败' })
    } finally {
      this.setData({ loading: false })
    }
  },

  // 选中病人后顺手把他的历史检查记录拉出来，方便对照
  async onPatientChange(e) {
    const patientIndex = Number(e.detail.value)
    this.setData({ patientIndex, records: [], recordsLoading: true })
    try {
      const records = await get('/checks', { patientId: this.data.patients[patientIndex].id })
      this.setData({ records })
    } catch (err) {
      /* 历史记录拉取失败不影响填写，忽略 */
    } finally {
      this.setData({ recordsLoading: false })
    }
  },

  onInput(e) {
    this.setData({ content: e.detail.value, error: '' })
  },

  async onSubmit() {
    if (this.data.patientIndex < 0) {
      this.setData({ error: '请选择病人' })
      return
    }
    if (!this.data.content.trim()) {
      this.setData({ error: '请填写检查结果' })
      return
    }
    const patient = this.data.patients[this.data.patientIndex]
    this.setData({ submitting: true, error: '' })
    try {
      await post('/checks', { patientId: patient.id, content: this.data.content.trim() })
      wx.showToast({ title: '检查结果已保存', icon: 'none' })
      // 提交成功后清空输入并刷新历史记录
      this.setData({ content: '', recordsLoading: true })
      const records = await get('/checks', { patientId: patient.id })
      this.setData({ records })
    } catch (e) {
      this.setData({ error: e.message || '提交失败，请稍后重试' })
    } finally {
      this.setData({ submitting: false, recordsLoading: false })
    }
  },
})
