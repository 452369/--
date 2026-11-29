/** 个人资料（自助）：与玩家端共用 /api/v1/profile，身份取 JWT */
import { post, put } from './request'

export interface ProfileUpdateParams {
  nickname?: string
  /** 0 未知 / 1 男 / 2 女 */
  gender?: number
  signature?: string
  /** preset:N 或上传返回地址 */
  avatar?: string
  phone?: string
}

export function updateProfile(data: ProfileUpdateParams): Promise<void> {
  return put<void>('/profile', data)
}

export function uploadAvatar(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  return post<string>('/profile/avatar', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
