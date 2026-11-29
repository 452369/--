/**
 * Toast / 确认弹窗统一封装
 * - 全局静态 message/modal（无需组件上下文，任意位置可用）
 * - 内置「错误去重」：相同内容在短时间内只提示一次
 */
import { message, Modal } from 'ant-design-vue'

const DEDUPE_WINDOW = 1800
const recent = new Map<string, number>()

function shouldEmit(key: string): boolean {
  const now = Date.now()
  const last = recent.get(key)
  if (last !== undefined && now - last < DEDUPE_WINDOW) return false
  recent.set(key, now)
  if (recent.size > 80) {
    recent.forEach((t, k) => {
      if (now - t > DEDUPE_WINDOW) recent.delete(k)
    })
  }
  return true
}

export const toast = {
  success(content: string, key?: string): void {
    if (key && !shouldEmit(`success:${key}`)) return
    message.success(content)
  },
  warning(content: string, key?: string): void {
    if (key && !shouldEmit(`warning:${key}`)) return
    message.warning(content)
  },
  info(content: string, key?: string): void {
    if (key && !shouldEmit(`info:${key}`)) return
    message.info(content)
  },
  error(content: string, key?: string): void {
    const k = `error:${key ?? content}`
    if (!shouldEmit(k)) return
    message.error(content)
  },
  loading(content = '加载中...'): void {
    message.loading(content, 0)
  }
}

export interface ConfirmOptions {
  title?: string
  content?: string
  okText?: string
  cancelText?: string
  /** 危险操作使用红色主按钮 */
  danger?: boolean
  width?: number
  onOk?: () => void | Promise<void>
}

/** Promise 化的确认弹窗：确认返回 true，取消返回 false */
export function confirmModal(options: ConfirmOptions = {}): Promise<boolean> {
  return new Promise<boolean>((resolve) => {
    Modal.confirm({
      title: options.title ?? '操作确认',
      content: options.content ?? '',
      okText: options.okText ?? '确定',
      cancelText: options.cancelText ?? '取消',
      centered: true,
      width: options.width ?? 420,
      okButtonProps: options.danger ? { danger: true } : undefined,
      onOk: async () => {
        if (options.onOk) await options.onOk()
        resolve(true)
      },
      onCancel: () => resolve(false)
    })
  })
}

export { message, Modal }
