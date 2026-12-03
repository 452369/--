/**
 * 社区：评价 / 拼车广场（docs/03 3.10）
 * 注意：审核与删除接口在 docs/03 中未定义，此处按 RESTful 约定补全，
 * 后端需实现 PUT /reviews/{id}/status 与 DELETE /reviews/{id}、DELETE /carpools/{id}。
 */
import { del, get, put } from './request'
import type { PageQuery, PageResult } from './types'

export interface ReviewItem {
  id: number
  orderId: number
  sessionId?: number | null
  scriptId: number
  scriptName?: string
  dmId?: number | null
  dmName?: string
  userId: number
  userName?: string
  score: number
  dmScore?: number | null
  content: string
  isSpoiler: number
  images?: string | null
  likeCount: number
  replyCount: number
  status: string
  createdAt: string
}

export interface ReviewQuery extends PageQuery {
  keyword?: string
  scriptId?: number
  dmId?: number
  status?: string
  onlySpoiler?: boolean
}

export interface ReviewSummary {
  avgScore?: number
  total?: number
  distribution?: { score: number; count: number; ratio?: number }[]
}

export interface CarpoolItem {
  id: number
  postNo: string
  userId: number
  userName?: string
  title: string
  content: string
  scriptId?: number | null
  scriptName?: string | null
  playDate?: string | null
  timeSlotId?: number | null
  needPlayers: number
  contact?: string | null
  status: string
  expireAt?: string | null
  viewCount: number
  replyCount: number
  topFlag: number
  createdAt: string
}

export interface CarpoolReply {
  id: number
  postId: number
  userId: number
  userName?: string
  content: string
  createdAt: string
}

export interface CarpoolQuery extends PageQuery {
  keyword?: string
  status?: string
}

export function pageReviews(params: ReviewQuery): Promise<PageResult<ReviewItem>> {
  return get<PageResult<ReviewItem>>('/reviews', params as Record<string, unknown>)
}

export function updateReviewStatus(id: number | string, status: string): Promise<void> {
  // 后端是 @RequestParam status，必须走 query 而不是请求体
  return put<void>(`/reviews/${id}/status`, undefined, { params: { status } })
}

export function deleteReview(id: number | string): Promise<void> {
  return del<void>(`/reviews/${id}`)
}

export function getReviewSummary(scriptId: number | string): Promise<ReviewSummary> {
  return get<ReviewSummary>(`/reviews/script/${scriptId}/summary`)
}

export function pageCarpools(params: CarpoolQuery): Promise<PageResult<CarpoolItem>> {
  return get<PageResult<CarpoolItem>>('/carpools', params as Record<string, unknown>)
}

export function getCarpool(id: number | string): Promise<CarpoolItem> {
  return get<CarpoolItem>(`/carpools/${id}`)
}

export function updateCarpoolStatus(id: number | string, status: string): Promise<void> {
  return put<void>(`/carpools/${id}/status`, { status })
}

export function listCarpoolReplies(id: number | string): Promise<CarpoolReply[]> {
  return get<CarpoolReply[]>(`/carpools/${id}/replies`)
}

export function deleteCarpool(id: number | string): Promise<void> {
  return del<void>(`/carpools/${id}`)
}
