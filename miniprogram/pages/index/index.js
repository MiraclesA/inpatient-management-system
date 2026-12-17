// 首页：病人服务入口（无需登录）+ 医护人员入口（需登录）
Page({
  data: {
    user: null, // 当前登录的医护账号，null 表示未登录
  },

  // 每次回到首页都重新读登录状态，从登录页返回后能立刻显示已登录
  onShow() {
    this.setData({ user: wx.getStorageSync('user') || null })
  },

  // 病人服务：直接跳转
  go(e) {
    wx.navigateTo({ url: e.currentTarget.dataset.url })
  },

  // 医护功能：未登录时先去登录页
  goStaff(e) {
    if (!this.data.user) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }
    wx.navigateTo({ url: e.currentTarget.dataset.url })
  },

  logout() {
    wx.removeStorageSync('token')
    wx.removeStorageSync('user')
    this.setData({ user: null })
    wx.showToast({ title: '已退出登录', icon: 'none' })
  },
})
