/**
 * 响应结构兼容处理：列表接口可能返回数组 / 分页对象，统一收敛为数组。
 */
import type { PageResult } from '@/api/types'

export function asList<T>(data: unknown): T[] {
  if (!data) return []
  if (Array.isArray(data)) return data as T[]
  const maybe = data as Partial<PageResult<T>> & { list?: T[] }
  if (Array.isArray(maybe.records)) return maybe.records
  if (Array.isArray(maybe.list)) return maybe.list as T[]
  return []
}

/** 分页对象兼容 */
export function asPage<T>(data: unknown): PageResult<T> {
  const list = asList<T>(data)
  const raw = (data ?? {}) as Partial<PageResult<T>>
  return {
    records: list,
    total: Number(raw.total ?? list.length),
    page: Number(raw.page ?? 1),
    size: Number(raw.size ?? (list.length || 10)),
    pages: Number(raw.pages ?? 1),
  }
}

/**
 * 字符串列表归一化：后端 VO 对 tags / goodGenres 这类字段返回的是 List<String>（数组），
 * 早期种子数据里又可能是逗号分隔字符串。统一收敛为 string[]，避免在模板里直接 .split 崩溃。
 */
export function toStringList(value: unknown): string[] {
  if (!value) return []
  if (Array.isArray(value)) {
    return value.map((item) => String(item).trim()).filter(Boolean)
  }
  return String(value)
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}
