/** 系统消息（docs/03 §3.12） */
import { get, put } from '../http'
import type { MessageVO, PageQuery, PageResult } from '../types'

export const messageApi = {
  /** 我的消息 */
  page: (params: PageQuery & { readFlag?: number; msgType?: string }) =>
    get<PageResult<MessageVO>>('/system/messages', params),
  /** 标记已读 */
  read: (id: number | string) => put<void>(`/system/messages/${id}/read`),
  /** 未读数 */
  unreadCount: () => get<number>('/system/messages/unread-count', undefined, { silent: true }),
}
