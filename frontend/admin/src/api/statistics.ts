/** 经营统计（docs/03 3.11） */
import { get, post } from './request'

export interface OverviewBlock {
  revenue?: number
  sessionCount?: number
  occupancyRate?: number
  newMemberCount?: number
  orderCount?: number
  refundAmount?: number
  repeatRate?: number
  memberConsume?: number
  [key: string]: unknown
}

export interface OverviewData {
  today?: OverviewBlock
  week?: OverviewBlock
  month?: OverviewBlock
  [key: string]: unknown
}

export interface TrendPoint {
  date: string
  value: number
  [key: string]: unknown
}

export interface OccupancyPoint {
  name?: string
  label?: string
  date?: string
  timeSlot?: string
  occupancyRate?: number
  rate?: number
  seatTotal?: number
  seatSold?: number
  [key: string]: unknown
}

export interface DmRankingItem {
  dmId?: number
  id?: number
  stageName?: string
  dmName?: string
  level?: string
  sessionCount?: number
  totalSessions?: number
  revenue?: number
  playerCount?: number
  avgScore?: number
  rating?: number
  [key: string]: unknown
}

export interface HotScriptItem {
  scriptId?: number
  id?: number
  name?: string
  scriptName?: string
  salesCount?: number
  sessionCount?: number
  revenue?: number
  category?: string
  [key: string]: unknown
}

export interface RepeatData {
  repeatRate?: number
  repeatMembers?: number
  consumeMembers?: number
  totalMembers?: number
  firstTimeMembers?: number
  distribution?: { label: string; value: number }[]
  [key: string]: unknown
}

export interface StatQuery {
  /** 起止日期，格式 YYYY-MM-DD（后端参数名就是 start / end） */
  start?: string
  end?: string
  period?: string
  days?: number
  metric?: string
  top?: number
  limit?: number
}

export function getOverview(params?: StatQuery): Promise<OverviewData> {
  return get<OverviewData>('/statistics/overview', params as Record<string, unknown>)
}

export function getTrend(
  params?: StatQuery
): Promise<{ dates?: string[]; values?: number[]; points?: TrendPoint[] } & Record<string, unknown>> {
  return get<{ dates?: string[]; values?: number[]; points?: TrendPoint[] } & Record<string, unknown>>(
    '/statistics/trend',
    params as Record<string, unknown>
  )
}

export function getOccupancy(
  params?: StatQuery
): Promise<{ points?: OccupancyPoint[] } & Record<string, unknown>> {
  return get<{ points?: OccupancyPoint[] } & Record<string, unknown>>(
    '/statistics/occupancy',
    params as Record<string, unknown>
  )
}

export function getDmRanking(params?: StatQuery): Promise<DmRankingItem[]> {
  return get<DmRankingItem[]>('/statistics/dm-ranking', params as Record<string, unknown>)
}

export function getHotScripts(params?: StatQuery): Promise<HotScriptItem[]> {
  return get<HotScriptItem[]>('/statistics/hot-scripts', params as Record<string, unknown>)
}

export function getCategoryPie(
  params?: StatQuery
): Promise<{ name: string; value: number }[]> {
  return get<{ name: string; value: number }[]>('/statistics/category-pie', params as Record<string, unknown>)
}

export function getRepeat(params?: StatQuery): Promise<RepeatData> {
  return get<RepeatData>('/statistics/repeat', params as Record<string, unknown>)
}

export function rebuildStatistics(date: string): Promise<void> {
  // 后端是 @RequestParam date
  return post<void>('/statistics/rebuild', undefined, { params: { date } })
}
