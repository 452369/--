/** DM 与排班（docs/03 3.7） */
import { del, get, post, put } from './request'
import type { PageQuery, PageResult } from './types'

export interface DmItem {
  id: number
  userId: number
  dmNo: string
  stageName: string
  avatar?: string | null
  phone?: string | null
  gender: number
  level: string
  goodGenres?: string | string[] | null
  goodGenreLabels?: string[] | null
  intro?: string | null
  sessionPrice?: number | null
  rating: number
  ratingCount: number
  totalSessions: number
  totalPlayers: number
  goodRate: number
  restMinutes: number
  workStatus: string
  entryDate?: string | null
  username?: string
}

export interface DmQuery extends PageQuery {
  keyword?: string
  level?: string
  genre?: string
  workStatus?: string
}

export interface ScheduleItem {
  id: number
  dmId: number
  dmName?: string
  scheduleDate: string
  timeSlotId: number
  timeSlotName?: string
  startTime: string
  endTime: string
  status: string
  sessionId?: number | null
  sessionNo?: string | null
  source: string
  remark?: string | null
}

export interface PerformanceItem {
  dmId?: number
  id?: number
  stageName?: string
  dmName?: string
  level?: string
  sessionCount?: number
  totalSessions?: number
  playerCount?: number
  totalPlayers?: number
  revenue?: number
  avgScore?: number
  avgRating?: number
  rating?: number
  goodRate?: number
  rank?: number
}

export function pageDms(params: DmQuery): Promise<PageResult<DmItem>> {
  return get<PageResult<DmItem>>('/dms', params as Record<string, unknown>)
}

export function listAllDms(): Promise<PageResult<DmItem>> {
  return get<PageResult<DmItem>>('/dms', { page: 1, size: 100 })
}

export function getDm(id: number | string): Promise<DmItem> {
  return get<DmItem>(`/dms/${id}`)
}

export function createDm(data: Partial<DmItem> & { username?: string; password?: string }): Promise<number> {
  return post<number>('/dms', data)
}

export function updateDm(id: number | string, data: Partial<DmItem>): Promise<void> {
  return put<void>(`/dms/${id}`, data)
}

export function pageSchedules(params: {
  page?: number
  size?: number
  startDate?: string
  endDate?: string
  dmId?: number
  date?: string
}): Promise<PageResult<ScheduleItem>> {
  return get<PageResult<ScheduleItem>>('/dms/schedules', params as Record<string, unknown>)
}

export function createSchedule(data: {
  dmId: number
  scheduleDate: string
  timeSlotId: number
  status?: string
  remark?: string
}): Promise<number> {
  return post<number>('/dms/schedules', data)
}

export function deleteSchedule(id: number | string): Promise<void> {
  return del<void>(`/dms/schedules/${id}`)
}

export function getPerformanceRanking(period = 'MONTH'): Promise<PerformanceItem[]> {
  return get<PerformanceItem[]>('/dms/performance/ranking', { period })
}
