/**
 * axios 统一封装
 * - 请求拦截：注入 Authorization、幂等写接口自动生成 X-Idem-Key、loading 计数、清理空参数
 * - 响应拦截：拆包 Result、处理业务错误码、401 清理登录态、错误去重
 */
import axios, {
  AxiosError,
  type AxiosInstance,
  type AxiosRequestConfig,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { ref } from 'vue'
import { clearToken, emitUnauthorized, getToken } from '@/utils/auth'
import { uuid } from '@/utils/idem'
import { toastError } from '@/utils/toast'
import type { Result } from './types'

/** 扩展请求配置：业务自定义开关 */
declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 写接口：自动附加 X-Idem-Key（幂等） */
    idemKey?: boolean
    /** 静默：失败不弹 Toast（用于后台轮询/可选数据） */
    silent?: boolean
  }
}

/** 业务异常（携带后端 code / traceId） */
export class ApiError extends Error {
  code: number
  traceId?: string

  constructor(code: number, message: string, traceId?: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.traceId = traceId
  }
}

/** 全局请求计数（驱动顶部细进度条） */
export const pendingCount = ref(0)

/** 错误码文案兜底 */
const CODE_MESSAGE: Record<number, string> = {
  40000: '参数校验失败',
  40100: '登录已过期，请重新登录',
  40101: '登录状态无效，请重新登录',
  40300: '无权限访问该功能',
  40400: '请求的数据不存在',
  42900: '操作过于频繁，请稍后再试',
  50000: '系统繁忙，请稍后再试',
  90002: '重复请求，请勿多次提交',
  90003: '数据已被修改，请重试',
}

const DEDUP_WINDOW = 1500
const recentToast = new Map<string, number>()

/** 去重后的错误提示：短时间内相同文案只弹一次 */
function toastOnce(message: string): void {
  const now = Date.now()
  const last = recentToast.get(message)
  if (last !== undefined && now - last < DEDUP_WINDOW) return
  recentToast.set(message, now)
  if (recentToast.size > 40) {
    recentToast.forEach((time, key) => {
      if (now - time > DEDUP_WINDOW * 4) recentToast.delete(key)
    })
  }
  toastError(message)
}

/** 清理 undefined / null / '' 查询参数 */
function cleanParams(params?: Record<string, unknown>): Record<string, unknown> | undefined {
  if (!params) return undefined
  const result: Record<string, unknown> = {}
  Object.keys(params).forEach((key) => {
    const value = params[key]
    if (value === undefined || value === null || value === '') return
    result[key] = value
  })
  return result
}

/** 登录态失效统一处理：只有「带着 token 仍被拒」才是过期，游客的匿名请求不踢登录页 */
function handleUnauthorized(): void {
  const hadToken = Boolean(getToken())
  clearToken()
  if (hadToken) emitUnauthorized()
}

const instance: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api/v1',
  timeout: 20000,
  headers: { 'Content-Type': 'application/json' },
})

instance.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = getToken()
    if (token) {
      config.headers.set('Authorization', `Bearer ${token}`)
    }
    // 幂等写接口：同一逻辑请求必须有稳定的幂等键
    if (config.idemKey && !config.headers.get('X-Idem-Key')) {
      config.headers.set('X-Idem-Key', uuid())
    }
    if (config.method === 'get') {
      config.params = cleanParams(config.params as Record<string, unknown> | undefined)
    }
    pendingCount.value += 1
    return config
  },
  (error: AxiosError) => {
    pendingCount.value = Math.max(0, pendingCount.value - 1)
    return Promise.reject(error)
  },
)

instance.interceptors.response.use(
  (response: AxiosResponse<Result<unknown>>) => {
    pendingCount.value = Math.max(0, pendingCount.value - 1)
    const body = response.data

    // 非标准响应（如二进制）直接返回
    if (!body || typeof body !== 'object' || typeof (body as Result<unknown>).code !== 'number') {
      return body as unknown as AxiosResponse
    }

    const { code, message, data, traceId } = body
    if (code === 0) {
      return data as unknown as AxiosResponse
    }

    // 未认证 / 认证过期：清 token 并跳登录
    if (code === 40100 || code === 40101) {
      handleUnauthorized()
      return Promise.reject(new ApiError(code, message || CODE_MESSAGE[code], traceId))
    }

    const text = message || CODE_MESSAGE[code] || '请求失败'
    if (!response.config.silent) {
      if (code === 40300) toastError(CODE_MESSAGE[40300])
      // 90002「重复请求」是幂等命中：重复提交已被服务端正确拦下，属预期行为，
      // 不再弹「请勿多次提交」打扰用户（退款等场景重复点击尤其常见）。
      else if (code !== 90002) toastOnce(text)
    }
    return Promise.reject(new ApiError(code, text, traceId))
  },
  (error: AxiosError<Result<unknown>>) => {
    pendingCount.value = Math.max(0, pendingCount.value - 1)

    // 请求被主动取消，不提示
    if (axios.isCancel(error)) {
      return Promise.reject(new ApiError(-1, '请求已取消'))
    }

    const status = error.response?.status
    const body = error.response?.data
    const silent = error.config?.silent

    if (status === 401) {
      handleUnauthorized()
      return Promise.reject(new ApiError(40100, CODE_MESSAGE[40100]))
    }

    let code = status ?? -1
    let message = '网络异常，请检查网络后重试'

    if (status && body && typeof body === 'object' && typeof body.code === 'number') {
      code = body.code
      message = body.message || CODE_MESSAGE[code] || message
    } else if (status === 403) {
      code = 40300
      message = CODE_MESSAGE[40300]
    } else if (status === 404) {
      code = 40400
      message = CODE_MESSAGE[40400]
    } else if (status === 429) {
      code = 42900
      message = CODE_MESSAGE[42900]
    } else if (status && status >= 500) {
      code = 50000
      message = CODE_MESSAGE[50000]
    } else if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      message = '请求超时，请稍后重试'
    }

    if (code === 40100) {
      handleUnauthorized()
    } else if (!silent) {
      toastOnce(message)
    }
    return Promise.reject(new ApiError(code, message))
  },
)

/** GET */
export function get<T>(url: string, params?: object, config?: AxiosRequestConfig): Promise<T> {
  return instance.get(url, { params, ...config }) as unknown as Promise<T>
}

/** POST */
export function post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return instance.post(url, data, config) as unknown as Promise<T>
}

/** PUT */
export function put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return instance.put(url, data, config) as unknown as Promise<T>
}

/** DELETE */
export function del<T>(url: string, params?: object, config?: AxiosRequestConfig): Promise<T> {
  return instance.delete(url, { params, ...config }) as unknown as Promise<T>
}

export const http = { get, post, put, del, instance }
export default instance
