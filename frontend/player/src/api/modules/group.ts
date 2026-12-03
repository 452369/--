/** 拼局（docs/03 §3.4） */
import { get, post } from '../http'
import type { GroupCreateParams, GroupQuery, GroupSlotVO, GroupVO, PageResult } from '../types'

export const groupApi = {
  /** 发起拼局【幂等】 */
  create: (data: GroupCreateParams) => post<GroupVO>('/groups', data, { idemKey: true }),
  /** 拼局分页（公开） */
  page: (params: GroupQuery) => get<PageResult<GroupVO>>('/groups', params),
  /** 拼局详情（含成员列表、剧本、时段） */
  detail: (id: number | string) => get<GroupVO>(`/groups/${id}`),
  /** 报名（分布式锁占座）【幂等】 */
  join: (id: number | string) => post<GroupVO>(`/groups/${id}/join`, undefined, { idemKey: true }),
  /** 退出 */
  quit: (id: number | string) => post<void>(`/groups/${id}/quit`),
  /** 取消/解散 */
  cancel: (id: number | string, reason?: string) =>
    post<void>(`/groups/${id}/cancel`, undefined, { params: { reason } }),
  /** 手动锁局 */
  lock: (id: number | string) => post<void>(`/groups/${id}/lock`),
  /** 转整车预约 */
  fullCar: (id: number | string) => post<void>(`/groups/${id}/full-car`),
  /** 可用时段（按剧本时长与已有拼局计算） */
  slots: (params: { scriptId: number | string; date: string }) =>
    get<GroupSlotVO[]>('/groups/slots', params),
}
