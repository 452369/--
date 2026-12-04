<!-- 剧本剧评：评分分布条 + 剧评列表（剧透默认折叠）+ 点赞 -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { scriptApi } from '@/api'
import type { ReviewQuery, ReviewVO, ScriptVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useCommunityStore } from '@/stores/community'
import { formatPercent, fromNow, toNum } from '@/utils/format'
import { toAvatarItem, userNameOf } from '@/utils/user'

const route = useRoute()
const router = useRouter()
const store = useCommunityStore()

const scriptId = computed(() => String(route.params.scriptId ?? ''))
const script = ref<ScriptVO | null>(null)
const onlySpoiler = ref(false)
const filter = ref<'ALL' | 'GOOD'>('ALL')

const summary = computed(() => store.summary)

/** 评分分布（兼容对象与数组两种结构） */
const distribution = computed(() => {
  const raw = summary.value?.distribution
  const result: Array<{ score: number; count: number }> = []
  for (let score = 5; score >= 1; score -= 1) {
    let count = 0
    if (Array.isArray(raw)) {
      count = toNum(raw.find((item) => Number(item.score) === score)?.count)
    } else if (raw) {
      count = toNum((raw as Record<string, number>)[String(score)])
    }
    result.push({ score, count })
  }
  return result
})

const distributionMax = computed(() => Math.max(1, ...distribution.value.map((item) => item.count)))

const average = computed(() => toNum(summary.value?.avgScore ?? script.value?.rating).toFixed(1))
/** 评分人数：优先聚合结果，回退剧本档案上的累计评分人数 */
const ratingTotal = computed(() => Number(summary.value?.totalCount ?? script.value?.ratingCount ?? 0))

const paging = usePagedList<ReviewVO>((params) => store.fetchReviews(params as unknown as ReviewQuery), {
  pageSize: 10,
  params: () => {
    const extra: Record<string, unknown> = { scriptId: Number(scriptId.value) }
    if (onlySpoiler.value) extra.onlySpoiler = true
    // 好评优先：服务端按评分降序分页（此前是客户端过滤当前页，语义与结果都不对）
    if (filter.value === 'GOOD') {
      extra.sortBy = 'score'
      extra.sortOrder = 'desc'
    }
    return extra
  },
})

const list = computed(() => paging.list.value)

async function loadHead(): Promise<void> {
  script.value = await scriptApi.detail(scriptId.value).catch(() => null)
  await store.fetchSummary(scriptId.value).catch(() => null)
}

async function onLike(review: ReviewVO): Promise<void> {
  await store.like(review.id)
}

function toggleSpoiler(): void {
  onlySpoiler.value = !onlySpoiler.value
  void paging.reload()
}

function setFilter(value: 'ALL' | 'GOOD'): void {
  if (filter.value === value) return
  filter.value = value
  void paging.reload()
}

watch(scriptId, () => {
  void loadHead()
  void paging.reload()
})

onMounted(() => {
  void loadHead()
})
</script>

<template>
  <div class="reviews page">
    <NavBar :title="script ? script.name + ' 剧评' : '剧本剧评'" />

    <div class="reviews__body">
      <!-- 评分概览 -->
      <section class="reviews__summary card">
        <div class="reviews__score">
          <p class="reviews__score-value num">{{ average }}</p>
          <van-rate :model-value="toNum(summary?.avgScore ?? script?.rating)" readonly :size="14" gutter="2" />
          <p class="reviews__score-count">{{ ratingTotal }} 人评价</p>
        </div>
        <ul class="reviews__bars">
          <li v-for="item in distribution" :key="item.score">
            <span class="reviews__bar-label">{{ item.score }} 星</span>
            <span class="reviews__bar">
              <i :style="{ width: formatPercent(item.count / distributionMax) }" />
            </span>
            <span class="reviews__bar-count num">{{ item.count }}</span>
          </li>
        </ul>
      </section>

      <!-- 筛选 -->
      <div class="reviews__filters">
        <button class="chip" :class="{ 'is-active': filter === 'ALL' }" type="button" @click="setFilter('ALL')">
          全部剧评
        </button>
        <button class="chip" :class="{ 'is-active': filter === 'GOOD' }" type="button" @click="setFilter('GOOD')">
          好评优先
        </button>
        <button class="chip" :class="{ 'is-active': onlySpoiler }" type="button" @click="toggleSpoiler">
          {{ onlySpoiler ? '仅含剧透' : '只看剧透' }}
        </button>
        <button class="chip" type="button" @click="router.push({ name: 'review-create' })">写评价</button>
      </div>

      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="card" />
        <ErrorState v-else-if="paging.error.value && !list.length" message="剧评加载失败" @retry="paging.reload" />
        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          :description="ratingTotal > 0 ? '暂无文字剧评' : '还没有剧评'"
          :tip="ratingTotal > 0 ? `已有 ${ratingTotal} 位玩家打过分，来写第一条文字评价吧` : '玩过之后来写第一条吧'"
          action-text="写评价"
          @action="router.push({ name: 'review-create' })"
        />

        <div v-else class="stack stagger">
          <article v-for="item in list" :key="item.id" class="review card">
            <header class="row--between">
              <div class="row">
                <AvatarStack :users="[toAvatarItem(item)]" :size="30" />
                <div class="review__user">
                  <span class="review__name">{{ userNameOf(item) }}</span>
                  <span class="review__time">{{ fromNow(item.createdAt) }}</span>
                </div>
              </div>
              <van-rate :model-value="toNum(item.score)" readonly :size="12" gutter="1" />
            </header>

            <SpoilerBlock :content="item.content" :spoiler="item.isSpoiler" hint="该剧评含剧透，点击展开" />

            <footer class="review__foot">
              <span v-if="item.dmScore" class="review__dm">
                DM {{ toNum(item.dmScore).toFixed(1) }} 分
              </span>
              <button class="review__like" :class="{ 'is-liked': store.isLiked(item.id, item.liked) }" type="button" @click="onLike(item)">
                <van-icon :name="store.isLiked(item.id, item.liked) ? 'good-job' : 'good-job-o'" size="14" />
                {{ item.likeCount ?? 0 }}
              </button>
            </footer>
          </article>

          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多剧评了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.reviews__body {
  padding: 0 var(--page-x) var(--sp-6);
}

.reviews__summary {
  display: flex;
  gap: var(--sp-4);
  align-items: center;
  margin-top: var(--sp-3);
}

.reviews__score {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding-right: var(--sp-4);
  border-right: 1px dashed var(--c-border);
  flex-shrink: 0;
}

.reviews__score-value {
  font-size: 32px;
  font-weight: var(--fw-bold);
  color: var(--c-gold);
  letter-spacing: -1px;
}

.reviews__score-count {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  white-space: nowrap;
}

.reviews__bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.reviews__bars li {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-xs);
}

.reviews__bar-label {
  color: var(--c-text-tertiary);
  width: 26px;
  flex-shrink: 0;
}

.reviews__bar {
  flex: 1;
  height: 6px;
  border-radius: var(--r-full);
  background: var(--c-w-a07);
  overflow: hidden;
}

.reviews__bar i {
  display: block;
  height: 100%;
  border-radius: var(--r-full);
  background: var(--g-gold);
  transition: width var(--d-slow) var(--ease-out);
}

.reviews__bar-count {
  color: var(--c-text-tertiary);
  width: 22px;
  text-align: right;
  flex-shrink: 0;
}

.reviews__filters {
  display: flex;
  gap: var(--sp-2);
  overflow-x: auto;
  padding: var(--sp-4) 0;
}

.reviews__filters::-webkit-scrollbar {
  display: none;
}

.chip {
  flex-shrink: 0;
  padding: 5px 12px;
  border-radius: var(--r-full);
  border: 1px solid var(--c-border);
  background: var(--c-w-a05);
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
}

.chip.is-active {
  border-color: var(--c-brand-a50);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.review {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.review__user {
  display: flex;
  flex-direction: column;
}

.review__name {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
}

.review__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.review__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
}

.review__dm {
  font-size: var(--fs-xs);
  color: var(--c-gold);
}

.review__like {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--c-text-tertiary);
  font-size: var(--fs-xs);
  cursor: pointer;
  transition: color var(--d-base) var(--ease-out), transform var(--d-fast) var(--ease-spring);
}

.review__like:active {
  transform: scale(1.12);
}

.review__like.is-liked {
  color: var(--c-accent);
}
</style>
