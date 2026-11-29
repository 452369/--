/**
 * 社区 store：评价、评分分布、拼车广场、榜单
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { carpoolApi, rankingApi, reviewApi } from '@/api'
import type {
  CarpoolQuery,
  CarpoolReplyVO,
  CarpoolVO,
  RankingDmVO,
  RankingScriptVO,
  ReviewCreateParams,
  ReviewQuery,
  ReviewSummaryVO,
  ReviewVO,
} from '@/api/types'
import { asList } from '@/utils/normalize'

export const useCommunityStore = defineStore('community', () => {
  const reviews = ref<ReviewVO[]>([])
  const reviewTotal = ref(0)
  const reviewsLoading = ref(false)
  const summary = ref<ReviewSummaryVO | null>(null)
  const carpools = ref<CarpoolVO[]>([])
  const carpoolsLoading = ref(false)
  const rankingScripts = ref<RankingScriptVO[]>([])
  const rankingDms = ref<RankingDmVO[]>([])
  const rankingsLoading = ref(false)
  /** 本地点赞态，保证交互即时反馈 */
  const likedIds = ref<number[]>([])

  /** 评价分页 */
  async function fetchReviews(params: ReviewQuery): Promise<ReviewVO[]> {
    reviewsLoading.value = true
    try {
      const data = await reviewApi.page(params)
      const records = data?.records ?? asList<ReviewVO>(data)
      reviews.value = records
      reviewTotal.value = data?.total ?? records.length
      return records
    } finally {
      reviewsLoading.value = false
    }
  }

  /** 评分分布 */
  async function fetchSummary(scriptId: number | string): Promise<ReviewSummaryVO> {
    const data = await reviewApi.summary(scriptId)
    summary.value = data
    return data
  }

  /** 发布评价 */
  async function createReview(payload: ReviewCreateParams): Promise<ReviewVO> {
    return reviewApi.create(payload)
  }

  /** 点赞/取消 */
  async function like(id: number): Promise<void> {
    const res = await reviewApi.like(id)
    const liked = res?.liked ?? !likedIds.value.includes(id)
    likedIds.value = liked ? [...likedIds.value, id] : likedIds.value.filter((item) => item !== id)
    reviews.value = reviews.value.map((item) =>
      item.id === id
        ? {
            ...item,
            liked,
            likeCount: res?.likeCount ?? Math.max(0, (item.likeCount ?? 0) + (liked ? 1 : -1)),
          }
        : item,
    )
  }

  function isLiked(id: number, fallback?: boolean): boolean {
    return likedIds.value.includes(id) || Boolean(fallback)
  }

  /** 拼车广场 */
  async function fetchCarpools(params: CarpoolQuery): Promise<CarpoolVO[]> {
    carpoolsLoading.value = true
    try {
      const data = await carpoolApi.page(params)
      const records = data?.records ?? asList<CarpoolVO>(data)
      carpools.value = records
      return records
    } finally {
      carpoolsLoading.value = false
    }
  }

  /** 发帖 */
  async function createCarpool(payload: Partial<CarpoolVO>): Promise<CarpoolVO> {
    return carpoolApi.create(payload)
  }

  /** 帖子详情 */
  async function fetchCarpoolDetail(id: number | string): Promise<CarpoolVO> {
    return carpoolApi.detail(id)
  }

  /** 回复列表 */
  async function fetchReplies(id: number | string): Promise<CarpoolReplyVO[]> {
    const data = await carpoolApi.replies(id, { page: 1, size: 50 })
    return asList<CarpoolReplyVO>(data)
  }

  /** 回复 */
  async function reply(id: number | string, content: string): Promise<void> {
    await carpoolApi.reply(id, content)
  }

  /** 改状态 */
  async function updateCarpoolStatus(id: number | string, status: string): Promise<void> {
    await carpoolApi.updateStatus(id, status)
  }

  /** 剧本榜 type=SCORE/HEAT/SALES */
  async function fetchRankingScripts(type = 'SCORE', size = 10): Promise<RankingScriptVO[]> {
    rankingsLoading.value = true
    try {
      const data = await rankingApi.scripts({ type, size })
      rankingScripts.value = asList<RankingScriptVO>(data)
      return rankingScripts.value
    } finally {
      rankingsLoading.value = false
    }
  }

  /** DM 人气榜 */
  async function fetchRankingDms(size = 10): Promise<RankingDmVO[]> {
    rankingsLoading.value = true
    try {
      const data = await rankingApi.dms({ size })
      rankingDms.value = asList<RankingDmVO>(data)
      return rankingDms.value
    } finally {
      rankingsLoading.value = false
    }
  }

  return {
    reviews,
    reviewTotal,
    reviewsLoading,
    summary,
    carpools,
    carpoolsLoading,
    rankingScripts,
    rankingDms,
    rankingsLoading,
    likedIds,
    fetchReviews,
    fetchSummary,
    createReview,
    like,
    isLiked,
    fetchCarpools,
    createCarpool,
    fetchCarpoolDetail,
    fetchReplies,
    reply,
    updateCarpoolStatus,
    fetchRankingScripts,
    fetchRankingDms,
  }
})
