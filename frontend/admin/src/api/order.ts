/** 订单与支付（docs/03 3.6） */
import { get, post } from './request'
import type { PageQuery, PageResult } from './types'

export interface OrderItem {
  id: number
  orderNo: string
  userId: number
  userName?: string
  memberId?: number | null
  orderType: string
  groupId?: number | null
  scriptId: number
  scriptName?: string
  sessionId?: number | null
  contactName: string
  contactPhone: string
  playerCount: number
  unitPrice: number
  totalAmount: number
  levelDiscount: number
  couponAmount: number
  pointsDeduct: number
  promotionAmount: number
  payAmount: number
  paidAmount: number
  refundAmount: number
  pointsUsed: number
  pointsEarned: number
  status: string
  payType?: string | null
  payTime?: string | null
  expireAt: string
  sessionStartTime?: string | null
  cancelReason?: string | null
  cancelledAt?: string | null
  finishedAt?: string | null
  remark?: string | null
  createdAt: string
  payments?: PaymentRecord[]
  refunds?: RefundRecord[]
}

export interface PaymentRecord {
  id: number
  paymentNo: string
  orderId: number
  channel: string
  amount: number
  status: string
  thirdPartyNo?: string | null
  callbackAt?: string | null
  failReason?: string | null
  createdAt: string
}

export interface RefundRecord {
  id: number
  refundNo: string
  orderId: number
  amount: number
  fee: number
  reason?: string | null
  status: string
  channel: string
  refundedAt?: string | null
  createdAt: string
}

export interface OrderQuery extends PageQuery {
  status?: string
  orderNo?: string
  mine?: boolean
  userId?: number
  scriptId?: number
  startDate?: string
  endDate?: string
}

export function pageOrders(params: OrderQuery): Promise<PageResult<OrderItem>> {
  return get<PageResult<OrderItem>>('/orders', params as Record<string, unknown>)
}

export function getOrder(id: number | string): Promise<OrderItem> {
  return get<OrderItem>(`/orders/${id}`)
}

export function cancelOrder(id: number | string, reason: string): Promise<void> {
  // 后端 cancel 接口用 @RequestParam 接收 reason，必须放在 query 而不是 body
  return post<void>(`/orders/${id}/cancel`, undefined, { params: { reason } })
}

export function refundOrder(
  id: number | string,
  data: { amount?: number; reason: string }
): Promise<{ amount?: number; fee?: number } & Record<string, unknown>> {
  return post<{ amount?: number; fee?: number } & Record<string, unknown>>(`/orders/${id}/refund`, data)
}

export function listOrderPayments(id: number | string): Promise<PaymentRecord[]> {
  return get<PaymentRecord[]>(`/orders/${id}/payments`)
}

/** 核销入场（扫码/输码）。sessionId 传入时校验订单归属该场次 */
export function checkinOrder(data: { code: string; sessionId?: number | string }): Promise<{
  orderId: number
  orderNo: string
  nickname?: string
  scriptName?: string
  playerCount?: number
  sessionCheckedCount?: number
  sessionPlayerCount?: number
  checkedInAt?: string
}> {
  return post(`/orders/checkin`, data)
}
