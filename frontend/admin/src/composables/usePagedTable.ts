/**
 * 列表页通用分页逻辑：分页 / 排序 / 筛选 / 加载 / 错误 统一管理。
 * 每个数据页面的四态（加载、空、错误、成功）与分页、导出都基于此实现。
 *
 * 用法（务必解构使用，模板中才会自动解包 ref）：
 *   const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, handleTableChange }
 *     = usePagedTable({ fetcher: (params) => pageScripts(params as ScriptQuery) })
 */
import { reactive, ref } from 'vue'
import type { PageResult } from '@/api/types'
import { dateRangeToParams } from '@/utils/format'

export interface PagedTableOptions {
  /** 请求函数：接收合并后的查询参数（可直接透传给 api 层函数） */
  fetcher: (params: any) => Promise<PageResult<any>>
  /** 默认查询条件（筛选表单字段） */
  defaultFilters?: Record<string, any>
  size?: number
  sortBy?: string
  sortOrder?: 'asc' | 'desc'
  /** 是否立即加载，默认 true */
  immediate?: boolean
}

export function usePagedTable(options: PagedTableOptions) {
  const rows = ref<any[]>([])
  const total = ref(0)
  const page = ref(1)
  const size = ref(options.size ?? 10)
  const sortBy = ref<string | undefined>(options.sortBy)
  const sortOrder = ref<'asc' | 'desc' | undefined>(options.sortOrder)
  const loading = ref(false)
  const errorMsg = ref('')
  const filters = reactive<Record<string, any>>({ ...(options.defaultFilters ?? {}) })

  /** 过滤空值，避免后端收到空字符串参数 */
  function cleanParams(): Record<string, unknown> {
    const params: Record<string, unknown> = {
      page: page.value,
      size: size.value,
      sortBy: sortBy.value,
      sortOrder: sortOrder.value
    }
    Object.keys(filters).forEach((key) => {
      const value = filters[key]
      if (value === '' || value === null || value === undefined) return
      if (Array.isArray(value) && value.length === 0) return
      // 日期区间控件返回 [start, end]，后端统一认 startDate / endDate
      if (key === 'dateRange') {
        Object.assign(params, dateRangeToParams(value))
        return
      }
      params[key] = value
    })
    return params
  }

  let seq = 0

  async function load(): Promise<void> {
    const mySeq = ++seq
    loading.value = true
    errorMsg.value = ''
    try {
      const res = await options.fetcher(cleanParams())
      if (mySeq !== seq) return
      rows.value = res?.records ?? []
      total.value = res?.total ?? 0
    } catch (e) {
      if (mySeq !== seq) return
      rows.value = []
      total.value = 0
      errorMsg.value = (e as Error).message || '数据加载失败，请稍后重试'
    } finally {
      if (mySeq === seq) loading.value = false
    }
  }

  /** 查询：重置到第 1 页 */
  async function search(): Promise<void> {
    page.value = 1
    await load()
  }

  /** 重置筛选条件并重新查询 */
  async function reset(): Promise<void> {
    Object.keys(filters).forEach((key) => {
      filters[key] = options.defaultFilters?.[key] ?? undefined
    })
    page.value = 1
    await load()
  }

  async function changePage(nextPage: number, nextSize?: number): Promise<void> {
    page.value = nextPage
    if (nextSize) size.value = nextSize
    await load()
  }

  /** a-table 分页 / 排序变化 */
  function handleTableChange(payload: {
    current?: number
    pageSize?: number
    sorter?: { field?: string | string[]; order?: string }
  }): void {
    if (payload.sorter?.field && payload.sorter?.order) {
      sortBy.value = Array.isArray(payload.sorter.field)
        ? payload.sorter.field.join('.')
        : String(payload.sorter.field)
      sortOrder.value = payload.sorter.order === 'ascend' ? 'asc' : 'desc'
    } else if (payload.sorter && !payload.sorter.order) {
      sortBy.value = undefined
      sortOrder.value = undefined
    }
    page.value = payload.current ?? 1
    size.value = payload.pageSize ?? size.value
    void load()
  }

  if (options.immediate !== false) void load()

  return {
    rows,
    total,
    page,
    size,
    sortBy,
    sortOrder,
    loading,
    errorMsg,
    filters,
    load,
    search,
    reset,
    changePage,
    handleTableChange
  }
}

export default usePagedTable
