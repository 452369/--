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
  /** 退款 */
  refund: (id: number | string, reason?: string) => post<void>(`/orders/${id}/refund`, { reason }),
  /** 支付流水 */
  payments: (id: number | string) => get<PaymentRecordVO[]>(`/orders/${id}/payments`),
  /** 入场二维码（SVG 字符串，内容 JBS:{核销码}） */
  qrcode: (id: number | string) => get<string>(`/orders/${id}/qrcode`),
}
