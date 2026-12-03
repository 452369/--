/** 订单与支付（docs/03 §3.6） */
import { get, post } from '../http'
import type {
  OrderCreateParams,
  OrderPreviewParams,
  OrderPreviewVO,
  OrderQuery,
  OrderVO,
  PageResult,
  PayParams,
  PaymentRecordVO,
  RefundEstimateVO,
  RefundRequestVO,
} from '../types'

export const orderApi = {
  /** 结算试算（券/积分/等级折扣，不落库） */
  preview: (data: OrderPreviewParams) => post<OrderPreviewVO>('/orders/preview', data),
  /** 创建订单【幂等】 */
  create: (data: OrderCreateParams) => post<OrderVO>('/orders', data, { idemKey: true }),
  /** 订单分页 */
  page: (params: OrderQuery) => get<PageResult<OrderVO>>('/orders', params),
  /** 订单详情（含支付/退款记录） */
  detail: (id: number | string) => get<OrderVO>(`/orders/${id}`),
  /** 支付【幂等】 */
  pay: (id: number | string, data: PayParams) => post<OrderVO>(`/orders/${id}/pay`, data, { idemKey: true }),
  /** 取消订单 */
  cancel: (id: number | string, reason?: string) => post<void>(`/orders/${id}/cancel`, { reason }),
  /** 退款试算：申请前获取精确的可退金额/违约金/实退金额 */
  estimateRefund: (id: number | string) => get<RefundEstimateVO>(`/refund-requests/orders/${id}/estimate`),
  /** 退款申请（提交后需门店审核，不再立即退款） */
  applyRefund: (id: number | string, reason: string) =>
    post<RefundRequestVO>(`/refund-requests/orders/${id}`, { reason }, { idemKey: true }),
  /** 撤回退款申请 */
  cancelRefund: (requestId: number | string) => post<void>(`/refund-requests/${requestId}/cancel`),
  /** 查询订单当前待审退款申请 */
  pendingRefund: (id: number | string) => get<RefundRequestVO | null>(`/refund-requests/orders/${id}/pending`),
  /** 支付流水 */
  payments: (id: number | string) => get<PaymentRecordVO[]>(`/orders/${id}/payments`),
  /** 入场二维码（SVG 字符串，内容 JBS:{核销码}） */
  qrcode: (id: number | string) => get<string>(`/orders/${id}/qrcode`),
}
