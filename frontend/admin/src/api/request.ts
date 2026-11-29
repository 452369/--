/**
 * axios 统一封装
 * - 请求拦截：注入 Authorization / X-Idem-Key（幂等键）/ loading 计数
 * - 响应拦截：解析统一响应体 Result，按错误码分流处理，错误去重
 * - 40100 / 40101：清空本地 token 并跳转登录（通过 authEvents 解耦）
 * - 40300：提示无权限
 * - 其余非 0：Toast 展示后端 message
 */
import axios, {
  type AxiosInstance,
  type AxiosRequestConfig,
  type InternalAxiosRequestConfig
} from 'axios'
import { toast } from '@/utils/feedback'
import { fireUnauthorized } from '@/utils/authEvents'
import { getToken } from '@/utils/storage'
import { uuid } from '@/utils/idem'
import { ErrorCode, type Result } from './types'

/** 业务异常：携带后端 code / traceId / data，页面可精确捕获（如 50002 排班冲突） */
export class BizError extends Error {
  code: number
  traceId?: string
  data?: unknown

  constructor(code: number, message: string, data?: unknown, traceId?: string) {
    super(message)
    this.name = 'BizError'
    this.code = code
    this.data = data
    this.traceId = traceId
  }
}

/* ------------------------- 全局 loading 计数 ------------------------- */
let loadingCount = 0
const loadingListeners = new Set<(count: number) => void>()

export function onLoadingChange(fn: (count: number) => void): () => void {
  loadingListeners.add(fn)
  return () => loadingListeners.delete(fn)
}

export function getLoadingCount(): number {
  return loadingCount
}

function emitLoading(): void {
  loadingListeners.forEach((fn) => fn(loadingCount))
}

function acquire(): void {
  loadingCount += 1
  emitLoading()
}

function release(): void {
  loadingCount = Math.max(0, loadingCount - 1)
  emitLoading()
}

/* ------------------------------ 实例 ------------------------------ */
export const http: AxiosInstance = axios.create({
  baseURL: '/api/v1',
  timeout: 20000,
  headers: { 'Content-Type': 'application/json;charset=utf-8' }
})

const WRITE_METHODS = ['POST', 'PUT', 'PATCH', 'DELETE']

http.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    const method = (config.method ?? 'get').toUpperCase()
    // 幂等写接口：未显式指定时自动生成 X-Idem-Key
    if (WRITE_METHODS.includes(method) && !config.headers['X-Idem-Key']) {
      config.headers['X-Idem-Key'] = uuid()
    }
    acquire()
    return config
  },
  (error: unknown) => {
    release()
    return Promise.reject(error)
  }
)

http.interceptors.response.use(
  (response) => {
    release()
    const payload = response.data as Result | undefined
    // 非统一响应体（如二进制流）原样返回
    if (!payload || typeof payload.code !== 'number') {
      return response.data
    }
    if (payload.code === ErrorCode.SUCCESS) {
      return payload.data
    }
    const bizError = new BizError(payload.code, payload.message, payload.data, payload.traceId)
    if (payload.code === ErrorCode.UNAUTHORIZED || payload.code === ErrorCode.TOKEN_EXPIRED) {
      fireUnauthorized(payload.message)
      toast.error(payload.message || '登录状态已失效，请重新登录', 'auth-expired')
    } else if (payload.code === ErrorCode.FORBIDDEN) {
      toast.warning(payload.message || '您没有该操作权限', 'forbidden')
    } else if (payload.code === ErrorCode.REPEAT_REQUEST) {
      toast.warning(payload.message || '请勿重复提交', 'repeat')
    } else {
      toast.error(payload.message || `请求失败（${payload.code}）`, `biz-${payload.code}-${payload.message}`)
    }
    return Promise.reject(bizError)
  },
  (error: any) => {
    release()
    if (axios.isCancel(error)) {
      return Promise.reject(error)
    }
    const status = error?.response?.status as number | undefined
    let msg = '网络异常，请检查网络后重试'
    if (status === 401) {
      fireUnauthorized()
      msg = '登录状态已失效，请重新登录'
    } else if (status === 403) {
      msg = '您没有该操作权限'
    } else if (status === 404) {
      msg = '接口不存在（404），请确认后端服务版本'
    } else if (status === 429) {
      msg = '请求过于频繁，请稍后重试'
    } else if (status && status >= 500) {
      msg = `服务异常（${status}），请稍后重试`
    } else if (error?.code === 'ECONNABORTED') {
      msg = '请求超时，请检查后端服务是否已启动'
    }
    toast.error(msg, `http-${status ?? error?.code ?? 'net'}`)
    return Promise.reject(new BizError(status ?? -1, msg, error?.response?.data))
  }
)

/* --------------------------- 类型化快捷方法 --------------------------- */
/** 说明：响应拦截器已把 Result.data 解包，因此这里的返回值即业务数据 */
export function get<T = unknown>(
  url: string,
  params?: Record<string, unknown>,
  config?: AxiosRequestConfig
): Promise<T> {
  return http.get(url, { params, ...config }) as unknown as Promise<T>
}

export function post<T = unknown>(
  url: string,
  data?: unknown,
  config?: AxiosRequestConfig
): Promise<T> {
  return http.post(url, data, config) as unknown as Promise<T>
}

export function put<T = unknown>(
  url: string,
  data?: unknown,
  config?: AxiosRequestConfig
): Promise<T> {
  return http.put(url, data, config) as unknown as Promise<T>
}

export function del<T = unknown>(
  url: string,
  params?: Record<string, unknown>,
  config?: AxiosRequestConfig
): Promise<T> {
  return http.delete(url, { params, ...config }) as unknown as Promise<T>
}

export default http
