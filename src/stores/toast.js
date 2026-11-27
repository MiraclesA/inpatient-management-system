import { reactive } from 'vue'

/**
 * 全局消息提示（Toast）
 * 统一入口 toast(text, type)；ToastHost.vue 负责渲染
 */
let seed = 0
const state = reactive({
  toasts: [], // { id, type: 'success'|'error'|'info', text }
})

export function toast(text, type = 'success', duration = 2600) {
  const id = ++seed
  state.toasts.push({ id, type, text })
  setTimeout(() => dismiss(id), duration)
  return id
}

export function dismiss(id) {
  const i = state.toasts.findIndex((t) => t.id === id)
  if (i >= 0) state.toasts.splice(i, 1)
}

export const toastState = state
