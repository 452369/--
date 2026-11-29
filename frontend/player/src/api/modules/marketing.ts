/** 营销优惠券（docs/03 §3.9，玩家端仅用可用券/我的券包/领券） */
import { get, post } from '../http'
import type { MemberCouponVO, PageQuery, PageResult } from '../types'

export const couponApi = {
  /** 当前用户可用券（按订单试算最优） */
  available: (params: { scriptId?: number; orderId?: number; playerCount?: number }) =>
    get<MemberCouponVO[]>('/coupons/available', params),
  /** 我的券包 */
  mine: (params: PageQuery & { status?: string }) =>
    get<PageResult<MemberCouponVO>>('/coupons/mine', params),
  /** 玩家领券【幂等】 */
  receive: (couponId: number | string) =>
    post<void>(`/coupons/${couponId}/receive`, undefined, { idemKey: true }),
}
