/**
 * 表单校验规则（与后端校验保持一致的占位约定）
 */
export const rules = {
  required: (msg = '该项为必填项') => ({
    validate: (v) => (v !== undefined && v !== null && String(v).trim() !== ''),
    message: msg,
  }),
  name: (msg = '姓名须为2-20个字符') => ({
    validate: (v) => /^[\u4e00-\u9fa5a-zA-Z·]{2,20}$/.test(String(v).trim()),
    message: msg,
  }),
  age: (msg = '请输入0-150之间的年龄') => ({
    validate: (v) => Number.isInteger(Number(v)) && Number(v) >= 0 && Number(v) <= 150,
    message: msg,
  }),
  phone: (msg = '请输入正确的手机号码') => ({
    validate: (v) => /^1[3-9]\d{9}$/.test(String(v).trim()),
    message: msg,
  }),
  minLen: (n, msg) => ({
    validate: (v) => String(v || '').trim().length >= n,
    message: msg || `至少填写${n}个字符`,
  }),
}

/** 逐字段校验：validators 形如 { name: [rules.name()] }，返回 errors 对象（空对象=通过） */
export function validateForm(form, validators) {
  const errors = {}
  Object.entries(validators).forEach(([field, list]) => {
    for (const rule of list) {
      if (!rule.validate(form[field])) {
        errors[field] = rule.message
        break
      }
    }
  })
  return errors
}
