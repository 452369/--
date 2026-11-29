/** 枚举字典缓存：剧本题材/难度/状态等，10 分钟内复用 */
import { defineStore } from 'pinia'
import { getScriptDict, type ScriptDict } from '@/api/script'

interface DictState {
  scriptDict: ScriptDict | null
  loading: boolean
  loadedAt: number
}

const CACHE_TTL = 10 * 60 * 1000

export const useDictStore = defineStore('dict', {
  state: (): DictState => ({
    scriptDict: null,
    loading: false,
    loadedAt: 0
  }),

  getters: {
    categories: (state) => state.scriptDict?.categories ?? [],
    difficulties: (state) => state.scriptDict?.difficulties ?? [],
    scriptStatuses: (state) => state.scriptDict?.statuses ?? []
  },

  actions: {
    async loadScriptDict(force = false): Promise<ScriptDict | null> {
      if (!force && this.scriptDict && Date.now() - this.loadedAt < CACHE_TTL) {
        return this.scriptDict
      }
      this.loading = true
      try {
        this.scriptDict = await getScriptDict()
        this.loadedAt = Date.now()
      } catch {
        // 字典接口失败不阻断页面，页面侧使用本地 status.ts 字典兜底
      } finally {
        this.loading = false
      }
      return this.scriptDict
    }
  }
})
