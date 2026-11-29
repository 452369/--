/**
 * 鉴权失效事件总线
 * 目的：axios 封装不直接依赖 router / store，避免循环引用。
 * main.ts 在应用启动时注册真正的跳转逻辑。
 */
export type UnauthorizedHandler = (reason?: string) => void

let handler: UnauthorizedHandler | null = null

export function onUnauthorized(fn: UnauthorizedHandler): void {
  handler = fn
}

export function fireUnauthorized(reason?: string): void {
  handler?.(reason)
}
