import { post } from '../request'

/** 登录：返回 { token, user } */
export const login = (data) => post('/auth/login', data)
