/** 剧本库（docs/03 3.3） */
import { del, get, post, put } from './request'
import type { PageQuery, PageResult } from './types'

export interface ScriptItem {
  id: number
  code: string
  name: string
  category: string
  difficulty: number
  minPlayers: number
  maxPlayers: number
  durationMinutes: number
  price: number
  originalPrice?: number | null
  cover?: string | null
  images?: string | null
  tags?: string | null
  author?: string | null
  publisher?: string | null
  intro?: string | null
  background?: string | null
  status: string
  stock: number
  heat: number
  rating: number
  ratingCount: number
  salesCount: number
  playerCount: number
  recommended: number
  publishAt?: string | null
  createdAt?: string
}

export interface ScriptQuery extends PageQuery {
  keyword?: string
  category?: string
  status?: string
  difficulty?: number
  minPlayers?: number
  minPrice?: number
  maxPrice?: number
  recommended?: number
}

export interface ScriptRecord {
  id: number
  scriptId: number
  recordType: string
  beforeStatus?: string | null
  afterStatus?: string | null
  damageLevel?: number | null
  quantity: number
  cost?: number | null
  description?: string | null
  images?: string | null
  handlerId?: number | null
  handlerName?: string | null
  createdAt: string
}

export function pageScripts(params: ScriptQuery): Promise<PageResult<ScriptItem>> {
  return get<PageResult<ScriptItem>>('/scripts', params as Record<string, unknown>)
}

export function getScript(id: number | string): Promise<ScriptItem> {
  return get<ScriptItem>(`/scripts/${id}`)
}

export function createScript(data: Partial<ScriptItem>): Promise<number> {
  return post<number>('/scripts', data)
}

export function updateScript(id: number | string, data: Partial<ScriptItem>): Promise<void> {
  return put<void>(`/scripts/${id}`, data)
}

export function deleteScript(id: number | string): Promise<void> {
  return del<void>(`/scripts/${id}`)
}

/** 上架 / 下架 / 维护 */
export function updateScriptStatus(id: number | string, status: string): Promise<void> {
  return put<void>(`/scripts/${id}/status`, { status })
}

export function pageScriptRecords(
  id: number | string,
  params?: PageQuery
): Promise<PageResult<ScriptRecord>> {
  return get<PageResult<ScriptRecord>>(`/scripts/${id}/records`, params as Record<string, unknown>)
}

export function createScriptRecord(
  id: number | string,
  data: Partial<ScriptRecord>
): Promise<void> {
  return post<void>(`/scripts/${id}/records`, data)
}

/** 题材 / 难度 / 状态字典 */
export interface ScriptDict {
  categories?: { label: string; value: string }[]
  difficulties?: { label: string; value: number }[]
  statuses?: { label: string; value: string }[]
}

export function getScriptDict(): Promise<ScriptDict> {
  return get<ScriptDict>('/scripts/dict')
}
