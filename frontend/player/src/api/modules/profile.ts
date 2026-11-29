/** 个人资料（自助） */
import { post, put } from '../http'
import type { UserInfoVO } from '../types'

export interface ProfileUpdateParams {
  nickname?: string
  /** 0 未知 / 1 男 / 2 女 */
  gender?: number
  signature?: string
  /** preset:N 或上传接口返回的地址 */
  avatar?: string
  phone?: string
}

/** 更新资料：字段留空表示不修改 */
export function updateProfile(data: ProfileUpdateParams): Promise<void> {
  return put<void>('/profile', data)
}

/** 上传头像，返回新头像地址 */
export function uploadAvatar(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  return post<string>('/profile/avatar', form, {
    // 交给浏览器生成 boundary，不能沿用全局的 application/json
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export type { UserInfoVO }
