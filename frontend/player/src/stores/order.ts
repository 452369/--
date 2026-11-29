/**
 * 订单 store：详情、结算试算、支付
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { orderApi } from '@/api'
import type { OrderPreviewParams, OrderPreviewVO, OrderVO, PayParams } from '@/api/types'
import { toNum } from '@/utils/format'

export const useOrderStore = defineStore('order', () => {
  const detail = ref<OrderVO | null>(null)
  const detailLoading = ref(false)
  const preview = ref<OrderPreviewVO | null>(null)
  const previewLoading = ref(false)
  const submitting = ref(false)

  /** 试算结果（无结果时用订单自身字段兜底） */
  const breakdown = computed(() => {
    const p = preview.value
    const o = detail.value
    const total = toNum(p?.totalAmount ?? o?.totalAmount)
    const levelDiscount = toNum(p?.levelDiscount ?? o?.levelDiscount)
    const couponAmount = toNum(p?.couponAmount ?? o?.couponAmount)
    const pointsDeduct = toNum(p?.pointsDeduct ?? o?.pointsDeduct)
    const payAmount = toNum(p?.payAmount ?? o?.payAmount)
    const promotion = toNum(p?.promotionAmount ?? levelDiscount + couponAmount + pointsDeduct)
    return {
      totalAmount: total,
      levelDiscount,
      couponAmount,
      pointsDeduct,
      promotionAmount: promotion,
      payAmount,
    }
  })

  /** 积分最多抵扣 50% */
  const maxPointsDeduct = computed(() => {
    const p = preview.value
    if (p?.maxPointsDeduct !== undefined && p?.maxPointsDeduct !== null) return toNum(p.maxPointsDeduct)
    return Math.floor((breakdown.value.totalAmount * 0.5) / 1)
  })

  async function fetchDetail(id: number | string): Promise<OrderVO> {
    detailLoading.value = true
    try {
      const data = await orderApi.detail(id)
      detail.value = data
      return data
    } finally {
      detailLoading.value = false
    }
  }

  /** 结算试算（券/积分/等级折扣，不落库） */
  async function runPreview(params: OrderPreviewParams): Promise<OrderPreviewVO> {
    previewLoading.value = true
    try {
      const data = await orderApi.preview(params)
      preview.value = data
      return data
    } finally {
      previewLoading.value = false
    }
  }

  /** 支付 */
  async function pay(id: number | string, params: PayParams): Promise<OrderVO> {
    submitting.value = true
    try {
      const data = await orderApi.pay(id, params)
      if (detail.value && Number(detail.value.id) === Number(id)) {
        detail.value = { ...detail.value, ...data }
      }
      return data
    } finally {
      submitting.value = false
    }
  }

  async function cancel(id: number | string, reason?: string): Promise<void> {
    await orderApi.cancel(id, reason)
  }

  async function refund(id: number | string, reason?: string): Promise<void> {
    await orderApi.refund(id, reason)
  }

  /** 支付流水 */
  async function fetchPayments(id: number | string) {
    return orderApi.payments(id)
  }

  function clearPreview(): void {
    preview.value = null
  }

  return {
    detail,
    detailLoading,
    preview,
    previewLoading,
    submitting,
    breakdown,
    maxPointsDeduct,
    fetchDetail,
    runPreview,
    pay,
    cancel,
    refund,
    fetchPayments,
    clearPreview,
  }
})
