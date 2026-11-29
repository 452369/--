/** 社区：评价 / 拼车广场 / 榜单（docs/03 §3.10） */
import { get, post, put } from '../http'
import type {
  CarpoolQuery,
  CarpoolReplyVO,
  CarpoolVO,
  PageResult,
  RankingDmVO,
  RankingScriptVO,
  ReviewCreateParams,
  ReviewQuery,
  ReviewSummaryVO,
  ReviewVO,
} from '../types'

export const reviewApi = {
  /** 评价分页（公开） */
  page: (params: ReviewQuery) => get<PageResult<ReviewVO>>('/reviews', params),
  /** 发布评价（校验已完成订单）【幂等】 */
  create: (data: ReviewCreateParams) => post<ReviewVO>('/reviews', data, { idemKey: true }),
  /** 点赞/取消 */
  like: (id: number | string) => post<{ liked?: boolean; likeCount?: number }>(`/reviews/${id}/like`),
  /** 评分分布 */
  summary: (scriptId: number | string) => get<ReviewSummaryVO>(`/reviews/script/${scriptId}/summary`),
  /** 我的评价 */
  mine: (params?: ReviewQuery) => get<PageResult<ReviewVO>>('/reviews/mine', params),
}

export const carpoolApi = {
  /** 拼车广场分页（公开） */
  page: (params: CarpoolQuery) => get<PageResult<CarpoolVO>>('/carpools', params),
  /** 发帖 */
  create: (data: Partial<CarpoolVO>) => post<CarpoolVO>('/carpools', data, { idemKey: true }),
  /** 帖子详情 */
  detail: (id: number | string) => get<CarpoolVO>(`/carpools/${id}`),
  /** 改状态（招募中/已满/关闭） */
  updateStatus: (id: number | string, status: string) => put<void>(`/carpools/${id}/status`, { status }),
  /** 回复 */
  reply: (id: number | string, content: string) => post<void>(`/carpools/${id}/reply`, { content }),
  /** 回复列表（公开） */
  replies: (id: number | string, params?: { page?: number; size?: number }) =>
    get<PageResult<CarpoolReplyVO> | CarpoolReplyVO[]>(`/carpools/${id}/replies`, params),
}

export const rankingApi = {
  /** 剧本榜 type=SCORE/HEAT/SALES */
  scripts: (params: { type?: string; size?: number }) =>
    get<RankingScriptVO[] | PageResult<RankingScriptVO>>('/rankings/scripts', params),
  /** DM 人气榜 */
  dms: (params?: { size?: number }) => get<RankingDmVO[] | PageResult<RankingDmVO>>('/rankings/dms', params ?? { size: 10 }),
}
