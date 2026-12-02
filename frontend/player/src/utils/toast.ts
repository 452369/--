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
 * 下单成功后的统一过渡：屏幕中心加载圈 1 秒，再进入收银台。
 * 直接硬跳会让「下单 → 支付」之间没有反馈，看起来像卡了一下。
 */
export function payWithLoading(router: Router, orderId: number | string): void {
  showLoadingToast({
    message: '下单中…',
    forbidClick: true,
    duration: 0,
    loadingType: 'spinner',
  })
  window.setTimeout(() => {
    closeToast()
    void router.replace({ name: 'order-pay', params: { id: String(orderId) } })
  }, 1000)
}
