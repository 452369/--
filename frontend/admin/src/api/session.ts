/** 场次（docs/03 3.5） */
import { get, post, put } from './request'
import type { PageQuery, PageResult } from './types'

export interface SessionItem {
  id: number
  sessionNo: string
  scriptId: number
  scriptName?: string
  category?: string
  groupId?: number | null
  roomId?: number | null
  roomName?: string | null
  dmId?: number | null
  dmName?: string | null
  sessionDate: string
  timeSlotId: number
  timeSlotName?: string
  startTime: string
  endTime: string
  seatTotal: number
  seatSold: number
  status: string
  revenueAmount: number
  checkedInAt?: string | null
  finishedAt?: string | null
  remark?: string | null
}

export interface SessionOrderBrief {
  id: number
  orderNo?: string
  contactName?: string
  playerCount?: number
  status?: string
  payAmount?: number
  checkedInAt?: string | null
}

export interface SessionDetail extends SessionItem {
  orders?: SessionOrderBrief[]
  playerNames?: string[]
  orderCount?: number
  refundAmount?: number
}

export interface AvailableDm {
  dmId?: number
  id?: number
  stageName?: string
  dmName?: string
  level?: string
  avatar?: string | null
  rating?: number
  goodRate?: number
  totalSessions?: number
  goodGenres?: string
  sessionPrice?: number
  /** 是否与已有排班冲突 */
  conflict?: boolean
  /** 冲突描述，如「该 DM 在 19:00-23:30 已有排班，冲突！」 */
  conflictMessage?: string
  /** 擅长题材与场次剧本题材是否匹配 */
  genreMatch?: boolean
  /** 后端给出的推荐分 */
  score?: number
  recommend?: boolean
}

export interface SessionQuery extends PageQuery {
  date?: string
  startDate?: string
  endDate?: string
  status?: string
  dmId?: number
  scriptId?: number
  roomId?: number
}

export function pageSessions(params: SessionQuery): Promise<PageResult<SessionItem>> {
  return get<PageResult<SessionItem>>('/sessions', params as Record<string, unknown>)
}

export function getSession(id: number | string): Promise<SessionDetail> {
  return get<SessionItem>(`/sessions/${id}`)
}

export function createSession(
  data: Partial<SessionItem> & {
    /** 后端开台用 playerCount 表示座位数 */
    playerCount?: number
    contactName?: string
    contactPhone?: string
  }
): Promise<number> {
  return post<number>('/sessions', data)
}

/** 安排 DM（后端返回冲突明细） */
export function assignSessionDm(
  id: number | string,
  dmId: number
): Promise<{ conflict?: boolean; conflictMessage?: string } & Record<string, unknown>> {
  return put<{ conflict?: boolean; conflictMessage?: string } & Record<string, unknown>>(
    `/sessions/${id}/dm`,
    { dmId }
  )
}

/** 可用 DM 推荐（无冲突 + 题材匹配 + 评分排序） */
export function listAvailableDms(id: number | string): Promise<AvailableDm[]> {
  return get<AvailableDm[]>(`/sessions/${id}/available-dms`)
}

export function checkinSession(id: number | string): Promise<void> {
  return post<void>(`/sessions/${id}/checkin`)
}

export function finishSession(id: number | string): Promise<void> {
  return post<void>(`/sessions/${id}/finish`)
}

export function cancelSession(id: number | string, reason: string): Promise<void> {
  // 后端 cancel 接口用 @RequestParam 接收 reason，必须放在 query 而不是 body
  return post<void>(`/sessions/${id}/cancel`, undefined, { params: { reason } })
}
