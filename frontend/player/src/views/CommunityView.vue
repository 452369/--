<!-- 拼车广场：帖子流 + 状态筛选 + 发帖悬浮按钮 -->
<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { carpoolApi } from '@/api'
import type { CarpoolQuery, CarpoolVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useUserStore } from '@/stores/user'
import { formatDate, fromNow, toNum } from '@/utils/format'
import { toAvatarItem, userNameOf } from '@/utils/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const filters = reactive({ status: '', keyword: '' })
const showSearch = ref(false)

const statusTabs = [
  { key: '', label: '全部' },
  { key: 'RECRUITING', label: '招募中' },
  { key: 'FULL', label: '已满员' },
  { key: 'CLOSED', label: '已关闭' },
]

const paging = usePagedList<CarpoolVO>((params) => carpoolApi.page(params as unknown as CarpoolQuery), {
  pageSize: 10,
  params: () => {
    const extra: Record<string, unknown> = {}
    if (filters.status) extra.status = filters.status
    if (filters.keyword.trim()) extra.keyword = filters.keyword.trim()
    return extra
  },
})

const list = computed(() => paging.list.value)

function goDetail(post: CarpoolVO): void {
  void router.push({ name: 'community-detail', params: { id: String(post.id) } })
}

function goCreate(): void {
  if (!userStore.isLogin) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  void router.push({ name: 'community-create' })
}

function applyStatus(key: string): void {
  filters.status = key
  void paging.reload()
}

function onSearch(): void {
  void paging.reload()
}

watch(
  () => filters.keyword,
  () => {
    if (!filters.keyword) void paging.reload()
  },
)
</script>

<template>
  <div class="community page page--tabbar">
    <NavBar title="拼车广场" :back="false">
      <template #right>
        <span class="community__search-btn" @click="showSearch = !showSearch">
          <van-icon name="search" size="18" />
        </span>
      </template>
    </NavBar>

    <div v-if="showSearch" class="community__search">
      <van-search
        v-model="filters.keyword"
        placeholder="搜索帖子标题 / 剧本"
        shape="round"
        @search="onSearch"
        @clear="onSearch"
      />
    </div>

    <div class="community__tabs">
      <button
        v-for="item in statusTabs"
        :key="item.key"
        class="chip"
        :class="{ 'is-active': filters.status === item.key }"
        type="button"
        @click="applyStatus(item.key)"
      >
        {{ item.label }}
      </button>
    </div>

    <div class="community__body">
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="card" />

        <ErrorState v-else-if="paging.error.value && !list.length" message="帖子加载失败" @retry="paging.reload" />

        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          description="还没有拼车帖"
          tip="发一条拼车帖，快速找齐同好"
          action-text="发布拼车"
          @action="goCreate"
        />

        <div v-else class="stack stagger">
          <article v-for="post in list" :key="post.id" class="post-card card card--press" @click="goDetail(post)">
            <header class="row--between">
              <h3 class="post-card__title serif ellipsis">{{ post.title }}</h3>
              <StatusTag kind="carpool" :value="post.status" dot />
            </header>

            <p class="post-card__content clamp-2">{{ post.content }}</p>

            <div class="post-card__meta">
              <span v-if="post.scriptName" class="post-card__tag">
                <van-icon name="bookmark-o" size="12" />
                {{ post.scriptName }}
              </span>
              <span class="post-card__tag num">
                <van-icon name="calendar-o" size="12" />
                {{ formatDate(post.playDate) }} {{ post.timeSlotName || '' }}
              </span>
              <span v-if="(post.needPlayers ?? 0) > 0" class="post-card__tag num">
                <van-icon name="friends-o" size="12" />
                缺 {{ post.needPlayers }} 人
              </span>
            </div>

            <footer class="row--between post-card__foot">
              <div class="row">
                <AvatarStack :users="[toAvatarItem(post)]" :size="20" />
                <span class="post-card__author">{{ userNameOf(post) }} · {{ fromNow(post.createdAt) }}</span>
              </div>
              <span class="post-card__reply">
                <van-icon name="chat-o" size="12" />
                {{ post.replyCount ?? 0 }}
              </span>
            </footer>
          </article>

          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多帖子了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>

    <!-- 发帖悬浮按钮 -->
    <button class="community__fab" type="button" aria-label="发布拼车帖" @click="goCreate">
      <van-icon name="plus" size="20" />
    </button>
  </div>
</template>

<style scoped>
.community__search-btn {
  display: inline-flex;
  align-items: center;
  color: var(--c-text-primary);
}

.community__search {
  padding: 0 var(--page-x);
}

.community__tabs {
  display: flex;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--page-x);
  overflow-x: auto;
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

.community__body {
  padding: 0 var(--page-x);
}

.post-card {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  cursor: pointer;
}

.post-card__title {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  max-width: 70%;
}

.post-card__content {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
  line-height: 1.6;
}

.post-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-2);
}

.post-card__tag {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 2px 8px;
  border-radius: var(--r-full);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  background: var(--c-w-a06);
}

.post-card__foot {
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
}

.post-card__author {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.post-card__reply {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.community__fab {
  position: fixed;
  right: calc(50% - var(--page-max, 100%) / 2 + var(--sp-4));
  bottom: calc(var(--tabbar-h) + var(--sp-4) + var(--safe-bottom));
  width: 48px;
  height: 48px;
  border-radius: 50%;
  border: none;
  background: var(--g-brand);
  color: var(--c-text-on-brand);
  box-shadow: var(--sh-2), 0 0 20px var(--c-brand-a50);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: transform var(--d-fast) var(--ease-spring);
  z-index: var(--z-actionbar);
}

.community__fab:active {
  transform: scale(0.92);
}

@media (max-width: 599px) {
  .community__fab {
    right: var(--page-x);
  }
}
</style>
