<!-- 我的评价：用户发布过的剧评列表（头像点击入口） -->
<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { reviewApi } from '@/api'
import type { ReviewVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { fromNow, toNum } from '@/utils/format'

const router = useRouter()

const paging = usePagedList<ReviewVO>((params) => reviewApi.mine(params), { pageSize: 10 })
const list = computed(() => paging.list.value)

const avgScore = computed(() => {
  if (!list.value.length) return '0.0'
  const sum = list.value.reduce((acc, item) => acc + toNum(item.score), 0)
  return (sum / list.value.length).toFixed(1)
})

function goScript(review: ReviewVO): void {
  if (!review.scriptId) return
  void router.push({ name: 'script-detail', params: { id: String(review.scriptId) } })
}
</script>

<template>
  <div class="my-reviews page">
    <NavBar title="我的评价" />

    <div class="mr-body">
      <section v-if="paging.firstLoaded.value && list.length" class="mr-stat">
        <div class="mr-stat__item">
          <span class="mr-stat__num num">{{ paging.total.value }}</span>
          <span class="mr-stat__label">条评价</span>
        </div>
        <div class="mr-stat__divider" />
        <div class="mr-stat__item">
          <span class="mr-stat__num num">{{ avgScore }}</span>
          <span class="mr-stat__label">平均分</span>
        </div>
        <p class="mr-stat__tip">你的评价会展示在对应剧本的剧评区</p>
      </section>

      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="card" />
        <ErrorState v-else-if="paging.error.value && !list.length" message="评价加载失败" @retry="paging.reload" />
        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          description="还没有写过评价"
          tip="玩完一场后，在订单详情里写下你的体验"
          action-text="去看看订单"
          @action="router.push({ name: 'orders' })"
        />

        <div v-else class="stack stagger">
          <article v-for="item in list" :key="item.id" class="mr-card card card--press" @click="goScript(item)">
            <header class="mr-card__head">
              <CoverPlaceholder :name="item.scriptName" :src="item.scriptCover" :width="42" :height="56" />
              <div class="mr-card__title">
                <p class="mr-card__name serif ellipsis">{{ item.scriptName || `剧本 #${item.scriptId}` }}</p>
                <div class="mr-card__meta">
                  <van-rate :model-value="toNum(item.score)" readonly allow-half :size="12" color="#e8b957" void-color="#3a3547" />
                  <span class="mr-card__time num">{{ fromNow(item.createdAt) }}</span>
                </div>
              </div>
              <van-icon name="arrow" size="14" class="mr-card__arrow" />
            </header>

            <p v-if="item.content" class="mr-card__content">{{ item.content }}</p>

            <footer class="mr-card__foot">
              <span v-if="item.dmName" class="mr-card__dm">DM {{ item.dmName }}</span>
              <span v-if="Number(item.isSpoiler) === 1" class="mr-card__spoiler">含剧透</span>
              <span class="mr-card__like">
                <van-icon name="good-job-o" size="13" />
                {{ item.likeCount ?? 0 }}
              </span>
            </footer>
          </article>
        </div>

        <van-list
          v-model:loading="paging.loading.value"
          :finished="paging.finished.value"
          :error="paging.error.value"
          finished-text="没有更多了"
          error-text="加载失败，点击重试"
          @load="paging.loadMore"
        />
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.mr-body {
  padding: var(--sp-3) var(--page-x) calc(var(--sp-6) + var(--safe-bottom));
}

.mr-stat {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: var(--sp-3) var(--sp-4);
  margin-bottom: var(--sp-3);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
}

.mr-stat__item {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.mr-stat__num {
  font-size: 20px;
  font-weight: var(--fw-bold);
  color: var(--c-accent);
}

.mr-stat__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.mr-stat__divider {
  width: 1px;
  height: 18px;
  background: var(--c-border);
}

.mr-stat__tip {
  margin-left: auto;
  font-size: 11px;
  color: var(--c-text-tertiary);
  text-align: right;
  max-width: 45%;
  line-height: 1.4;
}

.mr-card {
  padding: var(--sp-3);
}

.mr-card__head {
  display: flex;
  gap: var(--sp-3);
  align-items: flex-start;
}

.mr-card__title {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.mr-card__name {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.mr-card__meta {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.mr-card__time {
  font-size: 11px;
  color: var(--c-text-tertiary);
}

.mr-card__arrow {
  color: var(--c-text-tertiary);
  margin-top: 4px;
}

.mr-card__content {
  margin-top: var(--sp-2);
  font-size: var(--fs-sm);
  line-height: 1.6;
  color: var(--c-text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.mr-card__foot {
  margin-top: var(--sp-2);
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: 11px;
  color: var(--c-text-tertiary);
}

.mr-card__dm {
  color: var(--c-text-secondary);
}

.mr-card__spoiler {
  padding: 1px 6px;
  border-radius: 8px;
  background: var(--c-warning-soft);
  color: var(--c-warning);
}

.mr-card__like {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 3px;
}
</style>
