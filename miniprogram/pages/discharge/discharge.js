import { get, post } from '../../utils/request'

// 病人端 · 出院申请（对应网页端 /request-discharge，无需登录）
// 提交后进入「待主治医生审核」，后续由医生、住院管理人员依次审核
Page({
  data: {
    beds: [],
    bedLabels: [],
    bedIndex: -1,
    loading: true,
    loadError: '',
    submitting: false,
    success: false,
    error: '',
  },

  onLoad() {
    this.fetchBeds()
  },

  async fetchBeds() {
    this.setData({ loading: true, loadError: '' })
    try {
      const beds = await get('/public/beds')
      this.setData({
        beds,
        bedLabels: beds.map((b) => `${b.building}${b.wardName}病房 ${b.bed}床`),
      })
    } catch (e) {
      this.setData({ loadError: e.message || '床位信息加载失败，请稍后重试' })
    } finally {
      this.setData({ loading: false })
    }
  },

  onBedChange(e) {
    this.setData({ bedIndex: Number(e.detail.value), error: '' })
  },

  async submit() {
    if (this.data.bedIndex < 0) {
      this.setData({ error: '请选择所在床位' })
      return
    }
    if (this.data.submitting) return
    const bed = this.data.beds[this.data.bedIndex]
    this.setData({ submitting: true, error: '' })
    try {
      // 后端按「病房 + 床号」找到在院病人并创建出院申请
      await post('/discharges', { wardId: bed.wardId, bed: bed.bed })
      this.setData({ success: true })
    } catch (e) {
      this.setData({ error: e.message || '提交失败，请稍后重试' })
    } finally {
      this.setData({ submitting: false })
    }
  },

  backHome() {
    wx.navigateBack({ delta: 1 })
  },
})
