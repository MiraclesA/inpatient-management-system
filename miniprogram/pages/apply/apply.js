import { post } from '../../utils/request'

// 与网页端可选科室保持一致（src/views/patient/ApplyView.vue）
const departments = ['呼吸内科', '心血管内科', '消化内科', '普外科', '骨科', '儿科']
const genderOptions = ['男', '女']

// 校验规则与网页端 src/utils/validators.js 保持一致，返回空字符串表示通过
const validators = {
  name: (v) =>
    /^[一-龥a-zA-Z·]{2,20}$/.test(String(v).trim()) ? '' : '请输入真实姓名（2-20个字符）',
  age: (v) => {
    if (String(v).trim() === '') return '请输入年龄'
    const n = Number(v)
    return Number.isInteger(n) && n >= 0 && n <= 150 ? '' : '请输入0-150之间的年龄'
  },
  gender: (v) => (v ? '' : '请选择性别'),
  phone: (v) => (/^1[3-9]\d{9}$/.test(String(v).trim()) ? '' : '请输入正确的手机号码'),
  address: (v) => (String(v).trim().length >= 5 ? '' : '请填写详细的家庭住址（至少5个字符）'),
  department: (v) => (v ? '' : '请选择拟入住科室'),
  symptom: (v) => {
    if (!String(v).trim()) return '请简述病情'
    return String(v).trim().length >= 5 ? '' : '病情说明至少填写5个字符'
  },
}

// 病人端 · 住院申请（对应网页端 /apply，无需登录）
Page({
  data: {
    form: { name: '', age: '', gender: '', phone: '', address: '', department: '', symptom: '' },
    errors: {},
    departments,
    genderOptions,
    deptIndex: -1, // picker 选中项下标，-1 表示未选
    submitting: false,
    successVisible: false,
    successName: '',
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`form.${field}`]: e.detail.value })
  },

  onGenderChange(e) {
    this.setData({ 'form.gender': genderOptions[Number(e.detail.value)] })
  },

  onDeptChange(e) {
    this.setData({
      deptIndex: Number(e.detail.value),
      'form.department': departments[Number(e.detail.value)],
    })
  },

  // 逐项校验，返回 { 字段: 错误提示 }；空对象表示全部通过
  validate() {
    const errors = {}
    Object.keys(validators).forEach((field) => {
      const message = validators[field](this.data.form[field])
      if (message) errors[field] = message
    })
    return errors
  },

  async onSubmit() {
    const errors = this.validate()
    this.setData({ errors })
    if (Object.keys(errors).length) {
      wx.showToast({ title: '请先修正标红的项目', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    try {
      // 年龄转成数字再提交，与网页端 submitAdmission({ ...form, age: Number(form.age) }) 一致
      await post('/admissions', { ...this.data.form, age: Number(this.data.form.age) })
      this.setData({ successVisible: true, successName: this.data.form.name })
    } catch (e) {
      wx.showToast({ title: e.message || '提交失败，请稍后重试', icon: 'none' })
    } finally {
      this.setData({ submitting: false })
    }
  },

  // 再申请一份：清空表单，回到填写状态
  resetAll() {
    this.setData({
      form: { name: '', age: '', gender: '', phone: '', address: '', department: '', symptom: '' },
      errors: {},
      deptIndex: -1,
      successVisible: false,
      successName: '',
    })
  },

  finish() {
    this.resetAll()
    wx.navigateBack({ delta: 1 })
  },
})
