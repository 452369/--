/** 拼局（docs/03 3.4） */
import { get, post } from './request'
import type { PageQuery, PageResult } from './types'

export interface GroupItem {
  id: number
  groupNo: string
  scriptId: number
  scriptName?: string
  initiatorId: number
  initiatorName?: string
  groupDate: string
  timeSlotId: number
  timeSlotName?: string
  startTime: string
  endTime: string
  roomId?: number | null
  roomName?: string | null
  needPlayers: number
  minPlayers: number
  currentPlayers: number
  pricePerPerson: number
  status: string
  deadlineAt: string
  formedAt?: string | null
  lockedAt?: string | null
  cancelledAt?: string | null
  cancelReason?: string | null
  sessionId?: number | null
  remark?: string | null
  createdAt?: string
  members?: GroupMember[]
}

export interface GroupMember {
  id: number
  groupId: number
  userId: number
  nickname?: string
  phone?: string
  memberRole: string
  status: string
  seats: number
  joinedAt: string
}

export interface GroupQuery extends PageQuery {
  status?: string
  scriptId?: number
  date?: string
  mine?: boolean
  keyword?: string
}

export function pageGroups(params: GroupQuery): Promise<PageResult<GroupItem>> {
  return get<PageResult<GroupItem>>('/groups', params as Record<string, unknown>)
}

export function getGroup(id: number | string): Promise<GroupItem> {
  return get<GroupItem>(`/groups/${id}`)
}

export function lockGroup(id: number | string): Promise<void> {
  return post<void>(`/groups/${id}/lock`)
}

export function cancelGroup(id: number | string, reason: string): Promise<void> {
  // 后端是 @RequestParam reason
  return post<void>(`/groups/${id}/cancel`, undefined, { params: { reason } })
}

export function fullCarGroup(id: number | string): Promise<void> {
  return post<void>(`/groups/${id}/full-car`)
}
