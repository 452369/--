/** 营销 / 优惠券（docs/03 3.9） */
import { get, post, put } from './request'
import type { PageQuery, PageResult } from './types'

export interface CouponItem {
  id: number
  name: string
  couponType: string
  faceValue: number
  discountRate: number
  thresholdAmount: number
  maxDiscount?: number | null
  totalCount: number
  issuedCount: number
  perUserLimit: number
  validType: string
  startAt?: string | null
  endAt?: string | null
  validDays?: number | null
  scopeType: string
  /** 后端是 List<String>，创建/编辑时必须传数组 */
  scopeIds?: string[] | null
  stackable: number
  description?: string | null
  status: number
  createdAt?: string
}

export interface CouponQuery extends PageQuery {
  keyword?: string
  couponType?: string
  status?: number
}

export function pageCoupons(params: CouponQuery): Promise<PageResult<CouponItem>> {
  return get<PageResult<CouponItem>>('/coupons', params as Record<string, unknown>)
}

export function createCoupon(data: Partial<CouponItem>): Promise<number> {
  return post<number>('/coupons', data)
}

export function updateCoupon(id: number | string, data: Partial<CouponItem>): Promise<void> {
  return put<void>(`/coupons/${id}`, data)
}

/** 批量发放 */
export function issueCoupon(
  id: number | string,
  userIds: number[]
): Promise<{ issued?: number } & Record<string, unknown>> {
  return post<{ issued?: number } & Record<string, unknown>>(`/coupons/${id}/issue`, { userIds })
}

/** 券码核销 */
export function verifyCoupon(couponNo: string, orderId?: number): Promise<Record<string, unknown>> {
  return post<Record<string, unknown>>('/coupons/verify', { couponNo, orderId })
}
