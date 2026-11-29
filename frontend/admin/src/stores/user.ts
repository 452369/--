/** 用户 / 鉴权 / 权限 */
import { defineStore } from 'pinia'
import {
  getMe,
  login as loginApi,
  logout as logoutApi,
  type LoginParams,
  type UserInfo
} from '@/api/auth'
import { getToken, removeToken, setToken } from '@/utils/storage'

interface UserState {
  token: string
  info: UserInfo | null
  roles: string[]
  permissions: string[]
  /** 是否已拉取过 /auth/me */
  loaded: boolean
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    token: getToken(),
    info: null,
    roles: [],
    permissions: [],
    loaded: false
  }),

  getters: {
    isLogin: (state): boolean => !!state.token,
    nickname: (state): string => state.info?.nickname || state.info?.username || '未登录',
    avatar: (state): string => state.info?.avatar || '',
    isAdmin: (state): boolean => state.roles.includes('ADMIN')
  },

  actions: {
    /** 登录：写入 token 与权限；若接口未返回用户信息则回查 /auth/me */
    async login(params: LoginParams) {
      const res = await loginApi(params)
      const token = res.token ?? ''
      this.token = token
      setToken(token)
      this.roles = res.roles ?? res.userInfo?.roles ?? res.user?.roles ?? []
      this.permissions = res.permissions ?? res.userInfo?.permissions ?? res.user?.permissions ?? []
      const info = res.userInfo ?? res.user ?? null
      if (info) {
        this.info = info
        this.loaded = true
      } else {
        await this.fetchInfo()
      }
      return res
    },

    /** 拉取当前用户信息（含 roles / permissions） */
    async fetchInfo(): Promise<UserInfo> {
      const me = await getMe()
      this.info = me
      if (me.roles && me.roles.length) this.roles = me.roles
      if (me.permissions && me.permissions.length) this.permissions = me.permissions
      this.loaded = true
      return me
    },

    /** 权限判定：ADMIN 或 * 视为全量权限 */
    hasPerm(code?: string | string[]): boolean {
      if (!code) return true
      if (this.roles.includes('ADMIN')) return true
      if (this.permissions.includes('*')) return true
      const codes = Array.isArray(code) ? code : [code]
      return codes.some((c) => this.permissions.includes(c))
    },

    hasRole(code: string | string[]): boolean {
      const codes = Array.isArray(code) ? code : [code]
      return codes.some((c) => this.roles.includes(c))
    },

    /** 清空本地鉴权状态（401/40101 或主动退出时调用） */
    clearAuth(): void {
      this.token = ''
      this.info = null
      this.roles = []
      this.permissions = []
      this.loaded = false
      removeToken()
    },

    async logout(): Promise<void> {
      try {
        await logoutApi()
      } catch {
        /* 退出接口失败也要清理本地状态 */
      } finally {
        this.clearAuth()
      }
    }
  }
})
