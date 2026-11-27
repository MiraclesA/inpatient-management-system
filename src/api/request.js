import { API_BASE_URL, USE_MOCK, REQUEST_TIMEOUT } from './config'
import { handleMock } from './mock'
import { getToken, clearAuth } from '@/stores/auth'

/**
 * 统一请求封装
 *
 * 请求和响应与 Spring Boot 后端的统一格式对齐：
 * - 成功: HTTP 200 + { code: 200, message: "ok", data: <业务数据> }
 * - 失败: HTTP 4xx/5xx + { code: 400|401|403|404|409|500, message: "可直接展示的中文文案", data: null }
 * - 鉴权: Authorization: Bearer <token>；收到 401 时自动清除登录态并跳转登录页
 *
 * - Mock 模式：转发到本地 mock 路由（src/api/mock），行为与本契约一致，可离线开发
 * - 真实模式：fetch + 超时控制 + 统一响应解析
 */
export async function request(method, path, { params, data } = {}) {
  if (USE_MOCK) {
    return handleMock(method, path, { params, data })
  }
  return realRequest(method, path, { params, data })
}

function buildQuery(params) {
  if (!params) return ''
  const qs = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') qs.append(k, v)
  })
  const s = qs.toString()
  return s ? `?${s}` : ''
}

async function realRequest(method, path, { params, data } = {}) {
  const url = `${API_BASE_URL}${path}${buildQuery(params)}`
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT)

  try {
    const resp = await fetch(url, {
      method,
      signal: controller.signal,
      headers: {
        'Content-Type': 'application/json',
        ...(getToken() ? { Authorization: `Bearer ${getToken()}` } : {}),
      },
      body: data ? JSON.stringify(data) : undefined,
    })

    // 后端保证 4xx/5xx 也返回 Result 结构；body 解析失败时给出统一提示
    const json = await resp.json().catch(() => {
      throw new Error('服务响应格式异常，请稍后重试')
    })

    // 401：未登录 / token 过期 → 清除本地登录态并回登录页（避免循环依赖，此处用原生跳转）
    if (resp.status === 401 || json.code === 401) {
      clearAuth()
      if (!location.pathname.startsWith('/login')) {
        location.href = `/login?redirect=${encodeURIComponent(location.pathname + location.search)}`
      }
      throw new Error(json.message || '未登录或登录已过期')
    }

    // 网关/服务器未按契约返回时的兜底提示
    if (!resp.ok && !json.code) {
      throw new Error(`服务异常（${resp.status}），请稍后重试`)
    }

    if (!resp.ok || json.code !== 200) {
      throw new Error(json.message || `请求失败（${resp.status}）`)
    }
    return json.data
  } catch (err) {
    if (err.name === 'AbortError') throw new Error('请求超时，请检查网络后重试')
    throw err
  } finally {
    clearTimeout(timer)
  }
}

/* 语义化快捷方法（按项目实际使用的 HTTP 方法提供） */
export const get = (path, params) => request('GET', path, { params })
export const post = (path, data) => request('POST', path, { data })
