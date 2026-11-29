/**
 * 本地登录态存储（独立于 Pinia，供 axios 拦截器使用，避免循环依赖）
 */
const TOKEN_KEY = 'jb_player_token'
const PROFILE_KEY = 'jb_player_profile'

/** 401 未授权统一回调（由 main.ts 绑定跳转登录页） */
let unauthorizedHandler: (() => void) | null = null

export function bindUnauthorizedHandler(handler: () => void): void {
  unauthorizedHandler = handler
}

export function emitUnauthorized(): void {
  if (unauthorizedHandler) unauthorizedHandler()
}

export function getToken(): string {
  try {
    return localStorage.getItem(TOKEN_KEY) || ''
  } catch {
    return ''
  }
}

export function setToken(token: string): void {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    /* 隐私模式下 localStorage 可能不可用，忽略 */
  }
}

export function clearToken(): void {
  try {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(PROFILE_KEY)
  } catch {
    /* ignore */
  }
}

/** 缓存用户档案，首屏可先渲染再用 /auth/me 校正 */
export function getCachedProfile<T>(): T | null {
  try {
    const raw = localStorage.getItem(PROFILE_KEY)
    return raw ? (JSON.parse(raw) as T) : null
  } catch {
    return null
  }
}

export function setCachedProfile(profile: unknown): void {
  try {
    if (profile) localStorage.setItem(PROFILE_KEY, JSON.stringify(profile))
    else localStorage.removeItem(PROFILE_KEY)
  } catch {
    /* ignore */
  }
}
