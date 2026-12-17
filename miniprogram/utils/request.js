import { BASE_URL } from './config'

/**
 * 统一请求封装：和网页端（src/api/request.js）遵守同一套后端约定。
 * - 成功：HTTP 200 + { code: 200, data: 业务数据 } → 直接返回 data
 * - 失败：抛出 Error，message 是后端返回的中文提示，页面直接展示即可
 * - 鉴权：本地有 token 时自动带上 Authorization: Bearer <token>；
 *   收到 401 时清除本地登录态，下次操作会要求重新登录
 */
export function request(method, path, { params, data, auth = true } = {}) {
  // 把 { status: 'pending' } 这类参数拼成 ?status=pending
  const query = params
    ? Object.entries(params)
        .filter(([, v]) => v !== undefined && v !== null && v !== '')
        .map(([k, v]) => `${k}=${encodeURIComponent(v)}`)
        .join('&')
    : ''
  const url = BASE_URL + path + (query ? `?${query}` : '')
  const token = wx.getStorageSync('token')

  return new Promise((resolve, reject) => {
    wx.request({
      url,
      method,
      data,
      timeout: 10000,
      header: {
        'Content-Type': 'application/json',
        ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
      },
      success(res) {
        const body = res.data || {}
        if (res.statusCode === 401 || body.code === 401) {
          wx.removeStorageSync('token')
          wx.removeStorageSync('user')
          reject(new Error(body.message || '登录已失效，请重新登录'))
          return
        }
        if (res.statusCode !== 200 || body.code !== 200) {
          reject(new Error(body.message || `请求失败（${res.statusCode}）`))
          return
        }
        resolve(body.data)
      },
      fail() {
        reject(new Error('无法连接服务器，请确认后端已启动（端口 8080）'))
      },
    })
  })
}

/* 语义化快捷方法，与网页端保持一致 */
export const get = (path, params, opts) => request('GET', path, { params, ...(opts || {}) })
export const post = (path, data, opts) => request('POST', path, { data, ...(opts || {}) })
