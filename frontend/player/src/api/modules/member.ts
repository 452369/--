/** 会员（docs/03 §3.8） */
import { get, post } from '../http'
import type {
  BalanceFlowVO,
  MemberLevelVO,
  MemberVO,
  PageQuery,
  PageResult,
  PointsFlowVO,
  RechargeParams,
  RechargeRuleVO,
} from '../types'

export const memberApi = {
  /** 我的会员信息 */
  me: () => get<MemberVO>('/members/me'),
  /** 等级列表（公开） */
  levels: () => get<MemberLevelVO[]>('/member-levels'),
  /** 储值规则维护接口（玩家端只读） */
  rechargeRules: (params?: PageQuery) =>
    get<RechargeRuleVO[] | PageResult<RechargeRuleVO>>('/recharge-rules', params ?? { size: 50 }),
  /** 储值（按规则赠额，仅限本人）【幂等】 */
  recharge: (data: RechargeParams) =>
    post<void>('/members/me/recharge', data, { idemKey: true }),
  /** 储值流水分页 */
  balanceFlows: (id: number | string, params?: PageQuery) =>
    get<PageResult<BalanceFlowVO>>(`/members/${id}/balance-flows`, params),
  /** 积分流水分页 */
  pointsFlows: (id: number | string, params?: PageQuery) =>
    get<PageResult<PointsFlowVO>>(`/members/${id}/points-flows`, params),
}
