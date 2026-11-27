import { get, post } from '../request'

/** 消息列表（病人呼叫 / 定时器提醒） */
export const getMessages = () => get('/messages')

/** 病人呼叫：target 为 'doctor' | 'nurse' */
export const sendCall = (data) => post('/messages/call', data)

/** 定时器结束提醒，如 "301房1床排痰结束" */
export const sendTimerMessage = (content) => post('/messages/timer', { content })

/** 服务端保存计时任务，即使离开页面也继续计时。 */
export const getActiveTimers = () => get('/messages/timers')
export const createTimer = (data) => post('/messages/timers', data)
export const cancelTimer = (id) => post(`/messages/timers/${id}/cancel`)

/** 标记单条已读 */
export const markRead = (id) => post(`/messages/${id}/read`)

/** 全部已读 */
export const markAllRead = () => post('/messages/read-all')
