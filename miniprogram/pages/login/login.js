import { post } from '../../utils/request'

// 医护登录页：登录成功后把 token 和用户信息存到本地，供请求封装自动带鉴权头
Page({
  data: {
    username: '',
    password: '',
    loading: false,
    error: '',
    // 演示账号快捷填入（与网页端登录页一致）
    accounts: [
      { label: '医生 张三', username: 'doctor' },
      { label: '护士 李梅', username: 'nurse' },
    ],
  },

  onInput(e) {
    this.setData({ [e.currentTarget.dataset.field]: e.detail.value, error: '' })
  },

  // 点一下就把演示账号和密码填好（演示密码统一 123456）
  quickFill(e) {
    this.setData({ username: e.currentTarget.dataset.username, password: '123456', error: '' })
  },

  async onLogin() {
    const { username, password } = this.data
    if (!username.trim() || !password.trim()) {
      this.setData({ error: '请输入用户名和密码' })
      return
    }
    this.setData({ loading: true, error: '' })
    try {
      // auth: false —— 登录接口本身不需要带 token
      const data = await post('/auth/login', { username: username.trim(), password }, { auth: false })
      wx.setStorageSync('token', data.token)
      wx.setStorageSync('user', data.user)
      wx.showToast({ title: `欢迎，${data.user.name}`, icon: 'none' })
      // 返回首页，首页 onShow 会读出刚保存的登录状态
      setTimeout(() => wx.navigateBack({ delta: 1 }), 600)
    } catch (e) {
      this.setData({ error: e.message || '登录失败，请稍后重试' })
    } finally {
      this.setData({ loading: false })
    }
  },
})
