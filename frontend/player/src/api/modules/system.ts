/** 系统消息（docs/03 §3.12） */
import { get, put } from '../http'
import type { ContactVO, MessageVO, PageQuery, PageResult } from '../types'

/** 门店与客服联系方式（系统配置） */
export const contactApi = {
  get: () => get<ContactVO>('/system/contact'),
}

export const messageApi = {
  /** 我的消息 */
  page: (params: PageQuery & { readFlag?: number; msgType?: string }) =>
    get<PageResult<MessageVO>>('/system/messages', params),
  /** 标记已读 */
  read: (id: number | string) => put<void>(`/system/messages/${id}/read`),
  /** 全部标记已读 */
  readAll: () => put<void>('/system/messages/read-all'),
  /** 未读数 */
  unreadCount: () => get<number>('/system/messages/unread-count', undefined, { silent: true }),
}
