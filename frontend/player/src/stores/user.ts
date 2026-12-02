/**
 * 用户 store：token / 用户信息 / 角色权限 / 登录登出
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi } from '@/api'
import { updateProfile as apiUpdateProfile, uploadAvatar as apiUploadAvatar } from '@/api/modules/profile'
import type { ProfileUpdateParams } from '@/api/modules/profile'
import type { LoginParams, LoginVO, RegisterParams, UserInfoVO } from '@/api/types'
import { clearToken, getCachedProfile, getToken, setCachedProfile, setToken } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getToken())
  const profile = ref<UserInfoVO | null>(getCachedProfile<UserInfoVO>())
  const roles = ref<string[]>([])
  const permissions = ref<string[]>([])
  const authLoaded = ref(false)
  const loading = ref(false)

  const isLogin = computed(() => Boolean(token.value))
  const nickname = computed(() => profile.value?.nickname || profile.value?.username || '神秘玩家')
  const memberId = computed(() => profile.value?.memberId ?? null)
  const initials = computed(() => nickname.value.slice(0, 1))

  /** 权限校验：支持单个码或数组（任一命中即可） */
  function hasPerm(code?: string | string[]): boolean {
    if (!code) return true
    const list = Array.isArray(code) ? code : [code]
    if (list.length === 0) return true
    // 权限未加载完成时 fail-closed
    if (!authLoaded.value) return false
    if (permissions.value.includes('*:*:*')) return true
    return list.some((item) => permissions.value.includes(item))
  }

  /** 角色校验 */
  function hasRole(code?: string | string[]): boolean {
    if (!code) return true
    const list = Array.isArray(code) ? code : [code]
    if (list.length === 0) return true
    if (!authLoaded.value) return false
    return list.some((item) => roles.value.includes(item))
  }

  /** 写入登录态 */
  function setSession(vo: LoginVO): void {
    token.value = vo?.token || ''
    setToken(token.value)
    const info = vo?.userInfo ?? null
    profile.value = info
    setCachedProfile(info)
    roles.value = vo?.roles ?? info?.roles ?? []
    permissions.value = vo?.permissions ?? info?.permissions ?? []
    authLoaded.value = (vo?.roles ?? info?.roles) != null
  }

  /** 清空登录态 */
  function reset(): void {
    token.value = ''
    profile.value = null
    roles.value = []
    permissions.value = []
    authLoaded.value = false
    clearToken()
    setCachedProfile(null)
  }

  /** 登录 */
  async function login(params: LoginParams): Promise<LoginVO> {
    loading.value = true
    try {
      const vo = await authApi.login(params)
      setSession(vo)
      // 登录响应可能不含 roles/permissions，补一次 /auth/me
      if (!permissions.value.length) await fetchMe().catch(() => undefined)
      return vo
    } finally {
      loading.value = false
    }
  }

  /** 注册（后端自动发新客券） */
  async function register(params: RegisterParams): Promise<LoginVO> {
    loading.value = true
    try {
      const vo = await authApi.register(params)
      setSession(vo)
      if (!permissions.value.length) await fetchMe().catch(() => undefined)
      return vo
    } finally {
      loading.value = false
    }
  }

  /** 拉取当前用户 */
  async function fetchMe(): Promise<UserInfoVO> {
    const info = await authApi.me()
    profile.value = info
    setCachedProfile(info)
    // 无条件覆盖，后端返回空数组表示权限已被撤销
    roles.value = info?.roles ?? []
    permissions.value = info?.permissions ?? []
    authLoaded.value = true
    return info
  }

  /** 更新个人资料并同步本地缓存 */
  async function updateProfile(data: ProfileUpdateParams): Promise<void> {
    await apiUpdateProfile(data)
    await fetchMe()
  }

  /** 上传头像：返回新地址并刷新资料 */
  async function uploadAvatar(file: File): Promise<string> {
    const url = await apiUploadAvatar(file)
    await fetchMe()
    return url
  }

  /** 退出登录 */
  async function logout(): Promise<void> {
    try {
      if (token.value) await authApi.logout()
    } catch {
      /* 退出失败也要清理本地态 */
    } finally {
      reset()
    }
  }

  return {
    token,
    profile,
    roles,
    permissions,
    authLoaded,
    loading,
    isLogin,
    nickname,
    memberId,
    initials,
    hasPerm,
    hasRole,
    setSession,
    reset,
    login,
    register,
    fetchMe,
    updateProfile,
    uploadAvatar,
    logout,
  }
})
