/** 会员（docs/03 3.8） */
import { get, post, put } from './request'
import type { PageQuery, PageResult } from './types'

export interface MemberItem {
  id: number
  userId: number
  memberNo: string
  nickname?: string
  realName?: string
  phone?: string
  levelId: number
  levelName?: string
  levelCode?: string
  balance: number
  giftBalance: number
  points: number
  totalRecharge: number
  totalConsume: number
  totalSessions: number
  status: number
  joinAt: string
}

export interface MemberLevel {
  id: number
  code: string
  name: string
  levelOrder: number
  discountRate: number
  upgradeAmount: number
  pointsRate: number
  icon?: string | null
  benefits?: string | null
}

export interface RechargeRule {
  id: number
  name: string
  rechargeAmount: number
  giftAmount: number
  giftPoints: number
  startAt?: string | null
  endAt?: string | null
  status: number
  sort: number
}

export interface FlowRecord {
  id: number
  flowNo: string
  flowType: string
  amount?: number
  giftAmount?: number
  points?: number
  beforeBalance?: number
  afterBalance?: number
  beforePoints?: number
  afterPoints?: number
  bizType?: string | null
  bizId?: number | null
  remark?: string | null
  createdAt: string
}

export interface MemberQuery extends PageQuery {
  keyword?: string
  levelId?: number
  status?: number
}

export function pageMembers(params: MemberQuery): Promise<PageResult<MemberItem>> {
  return get<PageResult<MemberItem>>('/members', params as Record<string, unknown>)
}

export function getMember(id: number | string): Promise<MemberItem> {
  return get<MemberItem>(`/members/${id}`)
}

export function rechargeMember(
  id: number | string,
  data: { amount: number; ruleId?: number; remark?: string }
): Promise<{ giftAmount?: number; giftPoints?: number } & Record<string, unknown>> {
  return post<{ giftAmount?: number; giftPoints?: number } & Record<string, unknown>>(
    `/members/${id}/recharge`,
    data
  )
}

export function adjustMemberPoints(
  id: number | string,
  data: { points: number; remark: string; type?: string }
): Promise<void> {
  return post<void>(`/members/${id}/points/adjust`, data)
}

export function pageBalanceFlows(
  id: number | string,
  params?: PageQuery
): Promise<PageResult<FlowRecord>> {
  return get<PageResult<FlowRecord>>(
    `/members/${id}/balance-flows`,
    params as Record<string, unknown>
  )
}

export function pagePointsFlows(
  id: number | string,
  params?: PageQuery
): Promise<PageResult<FlowRecord>> {
  return get<PageResult<FlowRecord>>(
    `/members/${id}/points-flows`,
    params as Record<string, unknown>
  )
}

export function listMemberLevels(): Promise<MemberLevel[]> {
  return get<MemberLevel[]>('/member-levels')
}

export function createMemberLevel(data: Partial<MemberLevel>): Promise<void> {
  return post<void>('/member-levels', data)
}

export function updateMemberLevel(id: number | string, data: Partial<MemberLevel>): Promise<void> {
  return put<void>(`/member-levels/${id}`, data)
}

export function listRechargeRules(): Promise<RechargeRule[]> {
  return get<RechargeRule[]>('/recharge-rules')
}

export function createRechargeRule(data: Partial<RechargeRule>): Promise<void> {
  return post<void>('/recharge-rules', data)
}

export function updateRechargeRule(
  id: number | string,
  data: Partial<RechargeRule>
): Promise<void> {
  return put<void>(`/recharge-rules/${id}`, data)
}
