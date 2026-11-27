/**
 * 接口配置
 *
 * 数据契约：后端统一返回 code、message、data。
 * - 统一响应：{ code: 200, message: "ok", data: <业务数据> }，code=200 成功
 * - 鉴权：请求头 Authorization: Bearer <JWT>
 *
 * Vite 将 /api 代理到 http://localhost:8080（Spring Boot）。
 * 可通过 .env.local 的 VITE_USE_MOCK=true 切换到前端演示数据。
 */

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

// 默认使用后端；需要独立演示前端时，可设置 VITE_USE_MOCK=true。
export const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'false') === 'true'

// 请求超时时间（毫秒）
export const REQUEST_TIMEOUT = 10000
