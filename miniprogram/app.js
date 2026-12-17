// 小程序入口：启动时把本地保存的登录态读回内存，刷新页面后不用重新登录
App({
  globalData: {
    token: '',
    user: null,
  },
  onLaunch() {
    this.globalData.token = wx.getStorageSync('token') || ''
    this.globalData.user = wx.getStorageSync('user') || null
  },
})
