/** 后端统一响应体（docs/03 2.1） */
export interface Result<T = unknown> {
  code: number
  message: string
  data: T
  traceId?: string
  timestamp?: number
}

/** 统一分页响应（docs/03 2.2） */
export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
  pages: number
}

/** 统一分页请求参数 */
export interface PageQuery {
  page?: number
  size?: number
  sortBy?: string
  sortOrder?: 'asc' | 'desc'
}

/** 空分页结构，用于兜底 */
export const EMPTY_PAGE: PageResult<never> = { records: [], total: 0, page: 1, size: 10, pages: 0 }

/** 后端错误码（docs/03 2.3） */
export const ErrorCode = {
  SUCCESS: 0,
  PARAM_ERROR: 40000,
  UNAUTHORIZED: 40100,
  TOKEN_EXPIRED: 40101,
  FORBIDDEN: 40300,
  NOT_FOUND: 40400,
  RATE_LIMIT: 42900,
  SYSTEM_ERROR: 50000,
  LOGIN_FAILED: 10001,
  ACCOUNT_DISABLED: 10002,
  DM_SCHEDULE_CONFLICT: 50002,
  DM_ON_LEAVE: 50003,
  SESSION_HAS_DM: 50004,
  REPEAT_REQUEST: 90002
} as const
