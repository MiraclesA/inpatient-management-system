import { reactive, watch } from 'vue'

const STORAGE_KEY = 'hims_auth'

/** 全局登录态（简单响应式 store，后端接入后可替换为 Pinia 等） */
const state = reactive({
  token: '',
  user: null, // { id, name, role: 'doctor'|'nurse'|'admin', title }
})

// 启动时从本地恢复登录态
try {
  const cached = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
  if (cached?.token && cached?.user) {
    state.token = cached.token
    state.user = cached.user
  }
} catch { /* ignore */ }

watch(
  () => [state.token, state.user],
  () => {
    if (state.token && state.user) localStorage.setItem(STORAGE_KEY, JSON.stringify({ token: state.token, user: state.user }))
    else localStorage.removeItem(STORAGE_KEY)
  },
  { deep: true },
)

export function setAuth(token, user) {
  state.token = token
  state.user = user
}

export function logout() {
  state.token = ''
  state.user = null
}

/** 仅清除登录态（不跳转），供 401 拦截器使用 */
export const clearAuth = logout

export const auth = state
export const getToken = () => state.token
export const getUser = () => state.user
export const isLoggedIn = () => !!state.token
export const hasRole = (...roles) => roles.includes(state.user?.role)

export const ROLE_TEXT = { doctor: '医生', nurse: '护士', admin: '住院管理人员' }
