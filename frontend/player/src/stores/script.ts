/**
 * 剧本 store：筛选条件、字典、推荐位、详情缓存
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { SCRIPT_DICT_FALLBACK, scriptApi } from '@/api'
import type { ScriptDetailVO, ScriptQuery, ScriptVO } from '@/api/types'
import { asList } from '@/utils/normalize'

/** 默认筛选条件（列表页与首页共用） */
function defaultFilters(): ScriptQuery {
  return {
    keyword: '',
    category: '',
    difficulty: undefined,
    minPlayers: undefined,
    players: undefined,
    minPrice: undefined,
    maxPrice: undefined,
    status: 'ON_SHELF',
    sortBy: 'heat',
    sortOrder: 'desc',
  }
}

export const useScriptStore = defineStore('script', () => {
  /** 筛选条件（跨页面保留） */
  const filters = ref<ScriptQuery>(defaultFilters())
  /** 最近一次列表结果缓存 */
  const listCache = ref<ScriptVO[]>([])
  const total = ref(0)
  /** 首页推荐 */
  const recommendList = ref<ScriptVO[]>([])
  const recommendLoading = ref(false)
  /** 字典 */
  const dict = ref({ ...SCRIPT_DICT_FALLBACK })
  const dictLoaded = ref(false)
  /** 详情缓存 */
  const detailCache = ref<Record<string, ScriptDetailVO>>({})

  /** 已选筛选项数量（用于「筛选」按钮角标） */
  const activeFilterCount = computed(() => {
    const f = filters.value
    let count = 0
    if (f.category) count += 1
    if (f.difficulty) count += 1
    if (f.minPlayers) count += 1
    if (f.players) count += 1
    if (f.minPrice !== undefined || f.maxPrice !== undefined) count += 1
    return count
  })

  function resetFilters(): void {
    filters.value = defaultFilters()
  }

  function patchFilters(patch: Partial<ScriptQuery>): void {
    filters.value = { ...filters.value, ...patch }
  }

  /** 首页推荐（热销 + 高分） */
  async function fetchRecommend(size = 6): Promise<ScriptVO[]> {
    recommendLoading.value = true
    try {
      const data = await scriptApi.recommend({ size })
      recommendList.value = asList<ScriptVO>(data)
      return recommendList.value
    } finally {
      recommendLoading.value = false
    }
  }

  /** 字典（题材/难度/状态） */
  async function fetchDict(): Promise<void> {
    if (dictLoaded.value) return
    try {
      const data = await scriptApi.dict()
      if (data) {
        dict.value = {
          categories: data.categories?.length ? data.categories : SCRIPT_DICT_FALLBACK.categories,
          difficulties: data.difficulties?.length ? data.difficulties : SCRIPT_DICT_FALLBACK.difficulties,
          statuses: data.statuses?.length ? data.statuses : SCRIPT_DICT_FALLBACK.statuses,
        }
      }
      dictLoaded.value = true
    } catch {
      // 字典接口失败时使用本地兜底，不阻塞页面
      dictLoaded.value = true
    }
  }

  /** 剧本详情（带缓存，force 强制刷新） */
  async function fetchDetail(id: number | string, force = false): Promise<ScriptDetailVO> {
    const key = String(id)
    if (!force && detailCache.value[key]) return detailCache.value[key]
    const data = await scriptApi.detail(id)
    detailCache.value = { ...detailCache.value, [key]: data }
    return data
  }

  /** 列表缓存读写，便于返回列表时秒开 */
  function setListCache(records: ScriptVO[], count: number): void {
    listCache.value = records
    total.value = count
  }

  return {
    filters,
    listCache,
    total,
    recommendList,
    recommendLoading,
    dict,
    dictLoaded,
    detailCache,
    activeFilterCount,
    resetFilters,
    patchFilters,
    fetchRecommend,
    fetchDict,
    fetchDetail,
    setListCache,
  }
})
