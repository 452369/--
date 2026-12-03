<!-- 剧本列表：题材/难度/人数/价格筛选 + 搜索 + 无限滚动 + 骨架屏 -->
<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { scriptApi } from '@/api'
import type { ScriptQuery, ScriptVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useScriptStore } from '@/stores/script'
import { toastSuccess } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const store = useScriptStore()

/** 分享/收藏链接里的 ?keyword= 直接落到筛选条件，否则直达会退化成全量列表 */
const queryKeyword = String(route.query.keyword ?? '').trim()
if (queryKeyword) store.patchFilters({ keyword: queryKeyword })

const keyword = ref(queryKeyword || store.filters.keyword || '')
const showFilter = ref(false)
const sortKey = ref('heat')

/** 筛选抽屉草稿 */
const draft = reactive({
  category: store.filters.category ?? '',
  difficulty: undefined as number | undefined,
  players: 0,
  maxPrice: 300,
})

const sortOptions = [
  { key: 'heat', label: '热度', sortBy: 'heat', sortOrder: 'desc' },
  { key: 'rating', label: '评分', sortBy: 'rating', sortOrder: 'desc' },
  { key: 'priceAsc', label: '价格升', sortBy: 'price', sortOrder: 'asc' },
  { key: 'priceDesc', label: '价格降', sortBy: 'price', sortOrder: 'desc' },
  // 排序字段用数据库列名（后端也会做驼峰转换与列名校验，非法列会自动回退默认排序）
  { key: 'newest', label: '最新', sortBy: 'created_at', sortOrder: 'desc' },
] as const

/** 题材快捷筛选 */
const categories = computed(() => store.dict.categories ?? [])
const difficulties = computed(() => store.dict.difficulties ?? [])

const paging = usePagedList<ScriptVO>((params) => scriptApi.page(params as unknown as ScriptQuery), {
  pageSize: 10,
  params: () => ({ ...store.filters }),
})

// 同页内 query 变化（如从分享链接再次跳入）时同步关键词；空 query 不入，避免清掉首页传来的关键词
watch(
  () => route.query.keyword,
  (value) => {
    const next = String(value ?? '').trim()
    if (!next || next === keyword.value) return
    keyword.value = next
    store.patchFilters({ keyword: next })
    void paging.reload()
  }
)

/** 结果计数文案 */
const countText = computed(() => (paging.firstLoaded.value ? `共找到 ${paging.total.value} 个剧本` : '正在加载...'))

function applySort(key: string): void {
  const hit = sortOptions.find((item) => item.key === key)
  if (!hit) return
  sortKey.value = key
  store.patchFilters({ sortBy: hit.sortBy, sortOrder: hit.sortOrder })
  void paging.reload()
}

function toggleCategory(value: string): void {
  const next = store.filters.category === value ? '' : value
  store.patchFilters({ category: next })
  draft.category = next
  void paging.reload()
}

function onSearch(): void {
  store.patchFilters({ keyword: keyword.value.trim() })
  void paging.reload()
}

function openFilter(): void {
  draft.category = store.filters.category ?? ''
  draft.difficulty = store.filters.difficulty
  draft.players = store.filters.players ?? 0
  draft.maxPrice = Number(store.filters.maxPrice ?? 300)
  showFilter.value = true
}

function resetFilter(): void {
  store.resetFilters()
  keyword.value = ''
  draft.category = ''
  draft.difficulty = undefined
  draft.players = 0
  draft.maxPrice = 300
  showFilter.value = false
  void paging.reload()
}

function confirmFilter(): void {
  store.patchFilters({
    category: draft.category,
    difficulty: draft.difficulty,
    // 可玩人数：命中 minPlayers <= N <= maxPlayers 的剧本；传 minPlayers=undefined 清掉旧值
    players: draft.players > 0 ? draft.players : undefined,
    minPlayers: undefined,
    maxPrice: draft.maxPrice < 300 ? draft.maxPrice : undefined,
  })
  showFilter.value = false
  void paging.reload()
  toastSuccess('筛选已应用')
}

function goDetail(script: ScriptVO): void {
  store.setListCache(paging.list.value, paging.total.value)
  void router.push({ name: 'script-detail', params: { id: String(script.id) } })
}
</script>

<template>
  <div class="script-list page">
    <NavBar title="剧本库" :back="true">
      <template #right>
        <span class="script-list__filter-btn" @click="openFilter">
          <van-icon name="filter-o" size="16" />
          <i v-if="store.activeFilterCount > 0">{{ store.activeFilterCount }}</i>
        </span>
      </template>
    </NavBar>

    <div class="script-list__search">
      <van-search
        v-model="keyword"
        placeholder="搜索剧本名 / 题材 / 作者"
        shape="round"
        :clearable="true"
        @search="onSearch"
        @clear="onSearch"
      />
    </div>

    <!-- 题材快捷筛选 -->
    <div class="script-list__chips">
      <button
        class="chip"
        :class="{ 'is-active': !store.filters.category }"
        type="button"
        @click="toggleCategory('')"
      >
        全部
      </button>
      <button
        v-for="item in categories"
        :key="String(item.value)"
        class="chip"
        :class="{ 'is-active': store.filters.category === String(item.value) }"
        type="button"
        @click="toggleCategory(String(item.value))"
      >
        {{ item.label }}
      </button>
    </div>

    <!-- 排序 -->
    <div class="script-list__sort">
      <span class="script-list__count">{{ countText }}</span>
      <div class="script-list__sort-list">
        <button
          v-for="item in sortOptions"
          :key="item.key"
          class="sort-item"
          :class="{ 'is-active': sortKey === item.key }"
          type="button"
          @click="applySort(item.key)"
        >
          {{ item.label }}
        </button>
      </div>
    </div>

    <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
      <!-- 首屏骨架屏 -->
      <SkeletonList v-if="!paging.firstLoaded.value" :count="4" variant="script" />

      <ErrorState
        v-else-if="paging.error.value && !paging.list.value.length"
        message="剧本列表加载失败"
        @retry="paging.reload"
      />

      <EmptyState
        v-else-if="paging.firstLoaded.value && !paging.list.value.length"
        description="没有找到符合条件的剧本"
        tip="试试清空筛选条件或换个关键词"
        action-text="重置筛选"
        @action="resetFilter"
      />

      <div v-else class="script-list__items stagger">
        <ScriptCard
          v-for="item in paging.list.value"
          :key="item.id"
          :script="item"
          @click="goDetail"
        />
        <van-list
          v-model:loading="paging.loading.value"
          :finished="paging.finished.value"
          :error="paging.error.value"
          :immediate-check="false"
          finished-text="已经到底啦"
          error-text="加载失败，点击重试"
          @load="paging.loadMore"
        />
      </div>
    </van-pull-refresh>

    <!-- 筛选抽屉 -->
    <van-popup v-model:show="showFilter" position="bottom" round :style="{ maxHeight: '78%' }">
      <div class="filter">
        <h3 class="filter__title serif">筛选剧本</h3>

        <div class="filter__group">
          <p class="filter__label">题材</p>
          <div class="filter__chips">
            <button
              class="chip"
              :class="{ 'is-active': !draft.category }"
              type="button"
              @click="draft.category = ''"
            >
              不限
            </button>
            <button
              v-for="item in categories"
              :key="String(item.value)"
              class="chip"
              :class="{ 'is-active': draft.category === String(item.value) }"
              type="button"
              @click="draft.category = String(item.value)"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <div class="filter__group">
          <p class="filter__label">难度</p>
          <div class="filter__chips">
            <button class="chip" :class="{ 'is-active': !draft.difficulty }" type="button" @click="draft.difficulty = undefined">
              不限
            </button>
            <button
              v-for="item in difficulties"
              :key="String(item.value)"
              class="chip"
              :class="{ 'is-active': draft.difficulty === Number(item.value) }"
              type="button"
              @click="draft.difficulty = Number(item.value)"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <div class="filter__group">
          <p class="filter__label">可玩人数：{{ draft.players > 0 ? draft.players + ' 人' : '不限' }}</p>
          <van-slider v-model="draft.players" :min="0" :max="10" :step="1" bar-height="4px" />
        </div>

        <div class="filter__group">
          <p class="filter__label">价格上限：{{ draft.maxPrice >= 300 ? '不限' : '¥' + draft.maxPrice }}</p>
          <van-slider v-model="draft.maxPrice" :min="60" :max="300" :step="10" bar-height="4px" />
        </div>

        <div class="filter__actions">
          <van-button block round plain @click="resetFilter">重置</van-button>
          <van-button block round type="primary" @click="confirmFilter">查看结果</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.script-list__filter-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: var(--c-text-primary);
}

.script-list__filter-btn i {
  padding: 0 5px;
  border-radius: var(--r-full);
  background: var(--c-accent);
  color: var(--c-text-on-brand);
  font-size: 10px;
  font-style: normal;
  line-height: 15px;
}

.script-list__search {
  padding: 0 var(--page-x);
}

.script-list__chips {
  display: flex;
  gap: var(--sp-2);
  overflow-x: auto;
  padding: var(--sp-2) var(--page-x);
}

.script-list__chips::-webkit-scrollbar {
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
  transition: all var(--d-base) var(--ease-out);
}

.chip.is-active {
  border-color: var(--c-brand-a50);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.script-list__sort {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  padding: var(--sp-2) var(--page-x) var(--sp-3);
}

.script-list__count {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  flex-shrink: 0;
}

.script-list__sort-list {
  display: flex;
  gap: var(--sp-3);
  overflow-x: auto;
}

.sort-item {
  border: none;
  background: transparent;
  padding: 2px 0;
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
  white-space: nowrap;
}

.sort-item.is-active {
  color: var(--c-brand-hover);
  font-weight: var(--fw-semibold);
}

.script-list__items {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding: 0 var(--page-x) var(--sp-6);
}

.filter {
  padding: var(--sp-5) var(--page-x) calc(var(--sp-5) + var(--safe-bottom));
  display: flex;
  flex-direction: column;
  gap: var(--sp-5);
  max-height: 78vh;
  overflow-y: auto;
}

.filter__title {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}

.filter__group {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.filter__label {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.filter__chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-2);
}

.filter__actions {
  display: flex;
  gap: var(--sp-3);
}
</style>
