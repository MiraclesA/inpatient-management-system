import { get, post } from '../../utils/request'

// 病人端 · 呼叫医护（对应网页端 /call，无需登录）
// 流程：加载在院床位 → 选择自己的床位和呼叫对象 → 提交后消息出现在医护消息中心
Page({
  data: {
    beds: [], // 在院床位列表（后端公开接口，不含病人隐私信息）
    bedLabels: [], // picker 显示用的文字
    bedIndex: -1,
    target: '', // 'nurse' | 'doctor'
    loading: true,
    loadError: '',
    sending: false,
    sentText: '', // 非空时显示绿色成功条
    errors: {},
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
      this.setData({ loadError: e.message || '加载床位信息失败' })
    } finally {
      this.setData({ loading: false })
    }
  },

  onBedChange(e) {
    this.setData({ bedIndex: Number(e.detail.value), 'errors.bed': '' })
  },

  pickTarget(e) {
    this.setData({ target: e.currentTarget.dataset.value, 'errors.target': '' })
  },

  async onCall() {
    // 提交前校验：床位和呼叫对象都必须选
    const errors = {}
    if (this.data.bedIndex < 0) errors.bed = '请选择您所在的病房与病床'
    if (!this.data.target) errors.target = '请选择呼叫对象'
    this.setData({ errors })
    if (Object.keys(errors).length) return

    const bed = this.data.beds[this.data.bedIndex]
    this.setData({ sending: true, sentText: '' })
    try {
      // 后端只需要 room（病房名）、bed（床号）、target（doctor/nurse）
      await post('/messages/call', { room: bed.wardName, bed: bed.bed, target: this.data.target })
      this.setData({
        sentText: `已通知${this.data.target === 'doctor' ? '医生' : '护士'}前往 ${bed.building}${bed.wardName}病房 ${bed.bed}床，医护将尽快到达`,
      })
    } catch (e) {
      wx.showToast({ title: e.message || '呼叫失败，请稍后重试', icon: 'none' })
    } finally {
      this.setData({ sending: false })
    }
  },
})
