/**
 * 通用分页列表逻辑：分页 + 无限滚动 + 下拉刷新 + 错误态 + 筛选重载
 * 配合 <van-list v-model:loading :finished :error> 使用。
 */
import { ref, type Ref } from 'vue'
import type { PageResult } from '@/api/types'
import { asList } from '@/utils/normalize'

export type PagedFetcher<T> = (params: Record<string, unknown>) => Promise<PageResult<T> | T[] | unknown>

export interface UsePagedListOptions {
  /** 每页条数，默认 10 */
  pageSize?: number
  /** 挂载后自动加载第一页（默认 true） */
  immediate?: boolean
  /** 额外查询条件（每次请求实时取值，配合筛选/搜索） */
  params?: () => Record<string, unknown>
}

export interface UsePagedListReturn<T> {
  list: Ref<T[]>
  total: Ref<number>
  page: Ref<number>
  size: Ref<number>
  /** van-list 的 loading */
  loading: Ref<boolean>
  finished: Ref<boolean>
  error: Ref<boolean>
  refreshing: Ref<boolean>
  firstLoaded: Ref<boolean>
  /** 是否已有数据（用于骨架屏/空态判断） */
  isEmpty: Ref<boolean>
  loadMore: () => Promise<void>
  /** 重置并重新加载第一页 */
  reload: () => Promise<void>
  /** 下拉刷新 */
  refresh: () => Promise<void>
  /** 不重置页码，静默拉取第一页（用于返回页面时恢复） */
  reset: () => void
}

export function usePagedList<T>(fetcher: PagedFetcher<T>, options: UsePagedListOptions = {}): UsePagedListReturn<T> {
  const list = ref([]) as Ref<T[]>
  const total = ref(0)
  const page = ref(1)
  const size = ref(options.pageSize ?? 10)
  const loading = ref(false)
  const finished = ref(false)
  const error = ref(false)
  const refreshing = ref(false)
  const firstLoaded = ref(false)
  const isEmpty = ref(false)

  /** 并发保护：van-list 滚动会重复触发 load */
  let pending = false
  /**
   * 请求序号。首屏自动加载与页面 onMounted 里的 reload 可能并发，
   * 用序号保证「后发起的请求胜出」，过期响应直接丢弃，
   * 否则慢的旧请求会把 reload 的新数据覆盖成空。
   */
  let seq = 0

  async function loadMore(): Promise<void> {
    if (finished.value) {
      loading.value = false
      return
    }
    // 翻页时若已有请求在飞，忽略重复触发；首屏（page=1）允许被 reload 覆盖
    if (pending && page.value > 1) {
      loading.value = false
      return
    }
    const mySeq = ++seq
    pending = true
    loading.value = true
    error.value = false
    const currentPage = page.value
    try {
      const extra = options.params ? options.params() : {}
      const data = await fetcher({ page: currentPage, size: size.value, ...extra })
      if (mySeq !== seq) return
      const records = asList<T>(data)
      list.value = currentPage === 1 ? records : [...list.value, ...records]
      const paged = data as PageResult<T> | undefined
      const pages = Number(paged?.pages ?? 0)
      total.value = Number(paged?.total ?? list.value.length)
      if (records.length === 0) finished.value = true
      else if (pages > 0) finished.value = currentPage >= pages
      else finished.value = records.length < size.value || list.value.length >= total.value
      page.value = currentPage + 1
    } catch {
      if (mySeq !== seq) return
      error.value = true
    } finally {
      if (mySeq === seq) {
        pending = false
        loading.value = false
        refreshing.value = false
        firstLoaded.value = true
        isEmpty.value = list.value.length === 0
      }
    }
  }

  /** 重置状态（不改动列表，供 reload 使用） */
  function reset(): void {
    page.value = 1
    finished.value = false
    error.value = false
    list.value = []
    total.value = 0
    isEmpty.value = false
  }

  async function reload(): Promise<void> {
    reset()
    await loadMore()
  }

  async function refresh(): Promise<void> {
    refreshing.value = true
    reset()
    await loadMore()
  }

  // 首屏必须由这里主动触发：van-list 通常被放在 v-else 分支（骨架屏之后才渲染），
  // 只靠它的 @load 会造成「骨架屏 → 列表未渲染 → van-list 不存在 → 永不加载」的死锁。
  if (options.immediate !== false) {
    void loadMore()
  }

  return {
    list,
    total,
    page,
    size,
    loading,
    finished,
    error,
    refreshing,
    firstLoaded,
    isEmpty,
    loadMore,
    reload,
    refresh,
    reset,
  }
}
