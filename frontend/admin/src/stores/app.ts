/** 应用级状态：侧边栏折叠、全局 loading 计数 */
import { defineStore } from 'pinia'
import { getCollapsed, setCollapsed } from '@/utils/storage'

interface AppState {
  collapsed: boolean
  /** 进行中的请求数（由 axios 封装的 loading 计数驱动） */
  loadingCount: number
}

export const useAppStore = defineStore('app', {
  state: (): AppState => ({
    collapsed: getCollapsed(),
    loadingCount: 0
  }),

  getters: {
    globalLoading: (state): boolean => state.loadingCount > 0
  },

  actions: {
    toggleSider(value?: boolean): void {
      this.collapsed = typeof value === 'boolean' ? value : !this.collapsed
      setCollapsed(this.collapsed)
    },
    setLoadingCount(count: number): void {
      this.loadingCount = count
    }
  }
})
