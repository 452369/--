/** 经营统计：概览 / 趋势 / 上座率 / DM 排行 / 热销剧本 / 复购率 */
import { defineStore } from 'pinia'
import {
  getDmRanking,
  getHotScripts,
  getOccupancy,
  getOverview,
  getRepeat,
  getTrend,
  type OverviewData,
  type RepeatData,
  type StatQuery
} from '@/api/statistics'

export interface TrendRow {
  date: string
  value: number
}

export interface OccRow {
  name: string
  value: number
}

export interface DmRankRow {
  rank: number
  dmId?: number
  name: string
  level?: string
  sessionCount: number
  revenue: number
  avgScore: number
}

export interface HotScriptRow {
  rank: number
  scriptId?: number
  name: string
  category?: string
  salesCount: number
  revenue: number
}

type LoadingKey = 'overview' | 'trend' | 'occupancy' | 'dmRanking' | 'hotScripts' | 'repeat'

interface StatisticsState {
  overview: OverviewData | null
  trend: TrendRow[]
  occupancy: OccRow[]
  dmRanking: DmRankRow[]
  hotScripts: HotScriptRow[]
  repeat: RepeatData | null
  loading: Record<LoadingKey, boolean>
  errors: Record<LoadingKey, string>
}

function num(value: unknown): number {
  const n = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(n) ? n : 0
}

export const useStatisticsStore = defineStore('statistics', {
  state: (): StatisticsState => ({
    overview: null,
    trend: [],
    occupancy: [],
    dmRanking: [],
    hotScripts: [],
    repeat: null,
    loading: {
      overview: false,
      trend: false,
      occupancy: false,
      dmRanking: false,
      hotScripts: false,
      repeat: false
    },
    errors: {
      overview: '',
      trend: '',
      occupancy: '',
      dmRanking: '',
      hotScripts: '',
      repeat: ''
    }
  }),

  getters: {
    /** 概览卡片取数：today / week / month，缺省回退到顶层字段 */
    todayBlock: (state) => state.overview?.today ?? (state.overview as Record<string, unknown> | null) ?? {},
    weekBlock: (state) => state.overview?.week ?? {},
    monthBlock: (state) => state.overview?.month ?? {}
  },

  actions: {
    async fetchOverview(params?: StatQuery) {
      this.loading.overview = true
      this.errors.overview = ''
      try {
        this.overview = await getOverview(params)
        return this.overview
      } catch (e) {
        this.errors.overview = (e as Error).message || '概览数据加载失败'
        throw e
      } finally {
        this.loading.overview = false
      }
    },

    /** 趋势接口形态可能是数组 / {dates,values} / {points}，统一归一化 */
    async fetchTrend(params?: StatQuery) {
      this.loading.trend = true
      this.errors.trend = ''
      try {
        const res = await getTrend(params)
        let rows: TrendRow[] = []
        if (Array.isArray(res)) {
          rows = (res as unknown as Record<string, unknown>[]).map((item) => ({
            date: String(item.date ?? item.statDate ?? ''),
            value: num(item.value ?? item.revenue ?? item.amount)
          }))
        } else if (Array.isArray(res?.points)) {
          rows = res.points.map((item) => ({ date: String(item.date), value: num(item.value) }))
        } else if (Array.isArray(res?.dates) && Array.isArray(res?.values)) {
          const dates = res.dates as string[]
          const values = res.values as number[]
          rows = dates.map((date, index) => ({ date, value: num(values[index]) }))
        }
        this.trend = rows
        return rows
      } catch (e) {
        this.errors.trend = (e as Error).message || '趋势数据加载失败'
        throw e
      } finally {
        this.loading.trend = false
      }
    },

    async fetchOccupancy(params?: StatQuery) {
      this.loading.occupancy = true
      this.errors.occupancy = ''
      try {
        const res = await getOccupancy(params)
        const outer = res as unknown as Record<string, unknown>
        const raw: Record<string, unknown>[] = Array.isArray(res)
          ? (res as unknown as Record<string, unknown>[])
          : Array.isArray(outer.points)
            ? (outer.points as Record<string, unknown>[])
            : Array.isArray(outer.records)
              ? (outer.records as Record<string, unknown>[])
              : []
        this.occupancy = raw.map((item) => ({
          name: String(item.timeSlot ?? item.timeSlotName ?? item.name ?? item.label ?? item.date ?? '-'),
          value: num(item.occupancyRate ?? item.rate ?? item.value)
        }))
        return this.occupancy
      } catch (e) {
        this.errors.occupancy = (e as Error).message || '上座率数据加载失败'
        throw e
      } finally {
        this.loading.occupancy = false
      }
    },

    async fetchDmRanking(params?: StatQuery) {
      this.loading.dmRanking = true
      this.errors.dmRanking = ''
      try {
        const res = await getDmRanking(params)
        const raw = Array.isArray(res) ? (res as unknown as Record<string, unknown>[]) : []
        this.dmRanking = raw.map((item, index) => ({
          rank: num(item.rank) || index + 1,
          dmId: item.dmId ? num(item.dmId) : item.id ? num(item.id) : undefined,
          name: String(item.stageName ?? item.dmName ?? item.name ?? '-'),
          level: item.level ? String(item.level) : undefined,
          sessionCount: num(item.sessionCount ?? item.totalSessions),
          revenue: num(item.revenue),
          avgScore: num(item.avgScore ?? item.rating)
        }))
        return this.dmRanking
      } catch (e) {
        this.errors.dmRanking = (e as Error).message || 'DM 绩效加载失败'
        throw e
      } finally {
        this.loading.dmRanking = false
      }
    },

    async fetchHotScripts(params?: StatQuery) {
      this.loading.hotScripts = true
      this.errors.hotScripts = ''
      try {
        const res = await getHotScripts(params)
        const raw = Array.isArray(res) ? (res as unknown as Record<string, unknown>[]) : []
        this.hotScripts = raw.map((item, index) => ({
          rank: num(item.rank) || index + 1,
          scriptId: item.scriptId ? num(item.scriptId) : item.id ? num(item.id) : undefined,
          name: String(item.name ?? item.scriptName ?? '-'),
          category: item.category ? String(item.category) : undefined,
          salesCount: num(item.salesCount ?? item.sessionCount),
          revenue: num(item.revenue)
        }))
        return this.hotScripts
      } catch (e) {
        this.errors.hotScripts = (e as Error).message || '热销剧本加载失败'
        throw e
      } finally {
        this.loading.hotScripts = false
      }
    },

    async fetchRepeat(params?: StatQuery) {
      this.loading.repeat = true
      this.errors.repeat = ''
      try {
        this.repeat = await getRepeat(params)
        return this.repeat
      } catch (e) {
        this.errors.repeat = (e as Error).message || '复购率加载失败'
        throw e
      } finally {
        this.loading.repeat = false
      }
    },

    /** 一次性刷新统计页全部数据块（相互独立，失败互不影响） */
    async fetchAll(params?: StatQuery) {
      const tasks = [
        this.fetchOverview(params),
        this.fetchTrend({ ...params, metric: params?.metric ?? 'revenue' }),
        this.fetchOccupancy(params),
        this.fetchDmRanking(params),
        this.fetchHotScripts(params),
        this.fetchRepeat(params)
      ]
      await Promise.allSettled(tasks)
    }
  }
})
