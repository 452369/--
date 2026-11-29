/** 认证与用户（docs/03 §3.1） */
import { get, post, put } from '../http'
import type { CaptchaVO, LoginParams, LoginVO, RegisterParams, UserInfoVO } from '../types'

export const authApi = {
  /** 登录 */
  login: (data: LoginParams) => post<LoginVO>('/auth/login', data, { silent: true }),
  /** 图形验证码（注册防刷） */
  captcha: () => get<CaptchaVO>('/auth/captcha', undefined, { silent: true }),
  /** 玩家注册（自动发新客券，注册即登录）【幂等】 */
  register: (data: RegisterParams) => post<LoginVO>('/auth/register', data, { idemKey: true, silent: true }),
  /** 当前用户（含 roles/permissions） */
  me: () => get<UserInfoVO>('/auth/me'),
  /** 退出登录 */
  logout: () => post<void>('/auth/logout', undefined, { silent: true }),
  /** 修改密码 */
  updatePassword: (data: { oldPassword: string; newPassword: string }) => put<void>('/auth/password', data),
}
