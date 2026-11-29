/** 认证与当前用户（docs/03 3.1） */
import { get, post, put } from './request'

export interface UserInfo {
  id: number
  username: string
  nickname: string
  realName?: string
  phone?: string
  email?: string
  avatar?: string
  gender?: number
  status?: number
  remark?: string
  lastLoginAt?: string
  lastLoginIp?: string
  createdAt?: string
  roles?: string[]
  permissions?: string[]
}

export interface LoginParams {
  username: string
  password: string
}

/** 登录返回：兼容 userInfo / user 两种字段命名 */
export interface LoginResult {
  token: string
  tokenType?: string
  expiresIn?: number
  userInfo?: UserInfo
  user?: UserInfo
  roles?: string[]
  permissions?: string[]
}

export function login(data: LoginParams): Promise<LoginResult> {
  return post<LoginResult>('/auth/login', data)
}

export function getMe(): Promise<UserInfo> {
  return get<UserInfo>('/auth/me')
}

export function logout(): Promise<void> {
  return post<void>('/auth/logout')
}

export function changePassword(data: {
  oldPassword: string
  newPassword: string
}): Promise<void> {
  return put<void>('/auth/password', data)
}
