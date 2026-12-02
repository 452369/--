/**
 * Toast 与确认弹窗统一封装（业务层不直接依赖 Vant 函数式组件）
 */
import type { Router } from 'vue-router'
import { closeToast, showConfirmDialog, showFailToast, showLoadingToast, showSuccessToast, showToast } from 'vant'

export interface ConfirmOptions {
  title?: string
  message: string
  confirmText?: string
  cancelText?: string
  /** 危险操作（红色确认按钮） */
  danger?: boolean
}

/** 轻提示 */
export function toast(message: string, duration = 2000): void {
  showToast({ message, duration, position: 'middle' })
}

export function toastSuccess(message: string): void {
  showSuccessToast({ message, position: 'middle', duration: 1600 })
}

export function toastError(message: string): void {
  showFailToast({ message, position: 'middle', duration: 2200 })
}

export function toastLoading(message = '处理中...'): void {
  showLoadingToast({ message, forbidClick: true, duration: 0 })
}

export function hideToast(): void {
  closeToast()
}

/**
 * 确认弹窗：resolve(true) 表示用户确认
 */
export function confirm(options: string | ConfirmOptions): Promise<boolean> {
  const opts: ConfirmOptions = typeof options === 'string' ? { message: options } : options
  return showConfirmDialog({
    title: opts.title ?? '提示',
    message: opts.message,
    confirmButtonText: opts.confirmText ?? '确定',
    cancelButtonText: opts.cancelText ?? '取消',
    confirmButtonColor: opts.danger ? 'var(--c-danger)' : 'var(--c-brand-hover)',
  })
    .then(() => true)
    .catch(() => false)
}

/**
 * 统一的「加载圈过渡跳转」：屏幕中心转圈 delay 毫秒后 replace 到目标路由。
 * 用于下单→收银台、支付成功→订单详情这类需要中间态的场景，避免硬跳像卡住。
 */
export function redirectWithLoading(
  router: Router,
  to: { name: string; params?: Record<string, string>; query?: Record<string, string> },
  message = '加载中…',
  delay = 1000
): void {
  showLoadingToast({
    message,
    forbidClick: true,
    duration: 0,
    loadingType: 'spinner',
  })
  window.setTimeout(() => {
    closeToast()
    void router.replace(to)
  }, delay)
}

/** 下单成功后进入收银台 */
export function payWithLoading(router: Router, orderId: number | string): void {
  redirectWithLoading(router, { name: 'order-pay', params: { id: String(orderId) } }, '下单中…')
}
