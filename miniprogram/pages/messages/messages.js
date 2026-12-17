import { get, post } from '../../utils/request'

// 医护端 · 消息中心（对应需求第 9 条：护士在小程序上看到病人呼叫和定时器消息；医生同样可见）
// 数据来自两块：待处理提醒（GET /messages/timers）+ 消息列表（GET /messages，含呼叫和到期提醒）
Page({
  data: {
    user: null,
    messages: [], // 呼叫 / 定时提醒消息
    timers: [], // 还没到期的提醒任务
    loading: true,
    error: '',
  },

  onShow() {
    const user = wx.getStorageSync('user') || null
    this.setData({ user })
    // 未登录（或 token 被 401 清掉）时引导去登录页
    if (!wx.getStorageSync('token')) {
      wx.redirectTo({ url: '/pages/login/login' })
      return
    }
    this.loadAll()
  },

  onPullDownRefresh() {
    this.loadAll().finally(() => wx.stopPullDownRefresh())
  },

  async loadAll() {
    this.setData({ loading: true, error: '' })
    try {
      const [messages, timers] = await Promise.all([get('/messages'), get('/messages/timers')])
      this.setData({
        messages,
        timers: timers.map((t) => ({
          ...t,
          // dueAt 是后端存的到期时间戳（毫秒），换算成「约 X 分钟后」更直观
          remainText: this.remainText(t.dueAt),
        })),
      })
    } catch (e) {
      this.setData({ error: e.message || '加载失败，请下拉重试' })
    } finally {
      this.setData({ loading: false })
    }
  },

  remainText(dueAt) {
    const minutes = Math.max(0, Math.round((Number(dueAt) - Date.now()) / 60000))
    if (minutes <= 0) return '即将到期'
    if (minutes >= 60) return `约 ${Math.floor(minutes / 60)} 小时 ${minutes % 60} 分钟后到期`
    return `约 ${minutes} 分钟后到期`
  },

  // 点某一条消息 → 标记已读，同时本地更新小红点
  async markRead(e) {
    const { id, read } = e.currentTarget.dataset
    if (read) return
    // 先本地置灰，再通知后端；失败也不影响阅读
    this.setData({
      messages: this.data.messages.map((m) => (m.id === id ? { ...m, read: true } : m)),
    })
    try {
      await post(`/messages/${id}/read`, {})
    } catch (err) {
      /* 网络波动时静默处理，下次刷新会以服务端为准 */
    }
  },

  async markAll() {
    try {
      await post('/messages/read-all', {})
      this.setData({ messages: this.data.messages.map((m) => ({ ...m, read: true })) })
      wx.showToast({ title: '已全部已读', icon: 'none' })
    } catch (e) {
      wx.showToast({ title: e.message || '操作失败', icon: 'none' })
    }
  },

  goLogin() {
    wx.redirectTo({ url: '/pages/login/login' })
  },
})
