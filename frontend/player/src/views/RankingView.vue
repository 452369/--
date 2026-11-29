<!-- 榜单：高分剧本 / 热销剧本 / 高人气 DM，前三名特殊样式 -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { dmApi, rankingApi } from '@/api'
import type { DmVO, RankingDmVO, RankingScriptVO } from '@/api/types'
import { useCommunityStore } from '@/stores/community'
import ScriptCover from '@/components/ScriptCover.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { toast } from '@/utils/toast'

const router = useRouter()
const store = useCommunityStore()

type TabKey = 'SCORE' | 'SALES' | 'DM'
const activeTab = ref<TabKey>('SCORE')
const loading = ref(false)
const error = ref(false)
const dms = ref<DmVO[]>([])

const tabs: Array<{ key: TabKey; label: string }> = [
  { key: 'SCORE', label: '高分剧本' },
  { key: 'SALES', label: '热销剧本' },
  { key: 'DM', label: '高人气 DM' },
]

/** 剧本榜当前数据 */
const scriptList = computed<RankingScriptVO[]>(() => store.rankingScripts)
/** DM 榜当前数据（后端两种来源兼容） */
const dmList = computed<RankingDmVO[]>(() => {
  if (store.rankingDms.length) return store.rankingDms
  return dms.value.map((item, index) => ({
    rank: index + 1,
    dmId: item.id,
    stageName: item.stageName,
    avatar: item.avatar,
    level: item.level,
    rating: item.rating,
    goodRate: item.goodRate,
    totalSessions: item.totalSessions,
    goodGenres: item.goodGenres,
  }))
})

const top3Scripts = computed(() => scriptList.value.slice(0, 3))
const restScripts = computed(() => scriptList.value.slice(3))
const top3Dms = computed(() => dmList.value.slice(0, 3))
const restDms = computed(() => dmList.value.slice(3))

/** 剧本榜指标 */
function scriptMetric(item: RankingScriptVO): string {
  if (activeTab.value === 'SCORE') return toNum(item.rating ?? item.score).toFixed(1)
  return String(item.salesCount ?? item.heat ?? 0)
}

function scriptMetricLabel(): string {
  return activeTab.value === 'SCORE' ? '评分' : '销量'
}

function scriptName(item: RankingScriptVO): string {
  return item.scriptName ?? item.name ?? '未知剧本'
}

function scriptId(item: RankingScriptVO): number {
  return Number(item.scriptId ?? item.id ?? 0)
}

function dmMetric(item: RankingDmVO): string {
  return toNum(item.rating).toFixed(1)
}

function goScript(item: RankingScriptVO): void {
  const id = scriptId(item)
  if (!id) return
  void router.push({ name: 'script-detail', params: { id: String(id) } })
}

function goDm(item: RankingDmVO): void {
  toast((item.stageName ?? 'DM') + ' · 带本 ' + (item.totalSessions ?? 0) + ' 场')
}

async function load(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    if (activeTab.value === 'DM') {
      const [rankData, dmData] = await Promise.all([
        store.fetchRankingDms(10).catch(() => []),
        dmApi.page({ page: 1, size: 10, workStatus: 'ON_DUTY' }).catch(() => null),
      ])
      dms.value = dmData?.records ?? asList<DmVO>(dmData)
      if (!rankData.length && !dms.value.length) error.value = true
    } else {
      const data = await rankingApi.scripts({ type: activeTab.value, size: 10 })
      store.rankingScripts = asList<RankingScriptVO>(data)
      if (!store.rankingScripts.length) error.value = false
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

// Tab 切换后重新加载数据。
// 注意：这里必须用 watch 驱动，不能写成 @change="switchTab(activeTab)" 再在函数里做等值守卫——
// v-model:active 已经把 activeTab 改成目标值，等值守卫会立刻 return，导致 load() 永远不执行
// （表现为：Tab 高亮变了，但列表数据不刷新）。本项目其它带 Tab 的列表页统一用 watch。
watch(activeTab, () => {
  void load()
})

/** 内容区左右滑动切换榜单（不影响纵向滚动） */
const touchStart = ref<{ x: number; y: number } | null>(null)

function onTouchStart(event: TouchEvent): void {
  const touch = event.touches[0]
  if (touch) touchStart.value = { x: touch.clientX, y: touch.clientY }
}

function onTouchEnd(event: TouchEvent): void {
  const start = touchStart.value
  const touch = event.changedTouches[0]
  touchStart.value = null
  if (!start || !touch) return
  const dx = touch.clientX - start.x
  const dy = touch.clientY - start.y
  if (Math.abs(dx) < 56 || Math.abs(dx) < Math.abs(dy) * 1.3) return
  const index = tabs.findIndex((item) => item.key === activeTab.value)
  const next = Math.min(tabs.length - 1, Math.max(0, index + (dx < 0 ? 1 : -1)))
  if (next !== index) activeTab.value = tabs[next].key
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="ranking page" @touchstart.passive="onTouchStart" @touchend.passive="onTouchEnd">
    <NavBar title="人气榜单" />

    <van-tabs v-model:active="activeTab" shrink line-width="26px">
      <van-tab v-for="item in tabs" :key="item.key" :name="item.key" :title="item.label" />
    </van-tabs>

    <div class="ranking__body">
      <!-- 顶部三甲领奖台 -->
      <section v-if="!loading && !error" class="ranking__podium">
        <div
          v-for="(item, index) in activeTab === 'DM' ? top3Dms : top3Scripts"
          :key="index"
          class="podium-item"
          :class="'is-rank' + (index + 1)"
          role="button"
          tabindex="0"
          @click="activeTab === 'DM' ? goDm(item as RankingDmVO) : goScript(item as RankingScriptVO)"
        >
          <span class="podium-item__medal serif">{{ ['金', '银', '铜'][index] }}</span>
          <div class="podium-item__cover" :class="{ 'is-circle': activeTab === 'DM' }">
            <UserAvatar
              v-if="activeTab === 'DM'"
              :name="(item as RankingDmVO).stageName"
              :seed="(item as RankingDmVO).dmId ?? index"
              :src="(item as any).avatar"
              :size="56"
            />
            <ScriptCover
              v-else
              :name="scriptName(item as RankingScriptVO)"
              :src="(item as RankingScriptVO).cover"
              :category="(item as RankingScriptVO).category"
              :width="56"
              :height="72"
              size="xs"
              :show-category="false"
            />
          </div>
          <p class="podium-item__name serif ellipsis">
            {{ activeTab === 'DM' ? (item as RankingDmVO).stageName : scriptName(item as RankingScriptVO) }}
          </p>
          <p class="podium-item__metric num">
            {{ activeTab === 'DM' ? dmMetric(item as RankingDmVO) : scriptMetric(item as RankingScriptVO) }}
          </p>
          <p class="podium-item__label">{{ activeTab === 'DM' ? '评分' : scriptMetricLabel() }}</p>
        </div>
        <EmptyState
          v-if="!(activeTab === 'DM' ? top3Dms : top3Scripts).length"
          compact
          description="榜单数据生成中"
        />
      </section>

      <!-- 4 名以后列表 -->
      <SkeletonList v-if="loading" :count="4" variant="card" />
      <ErrorState v-else-if="error" message="榜单加载失败" @retry="load" />

      <template v-else>
        <template v-if="activeTab === 'DM'">
          <div v-if="restDms.length" class="stack stagger ranking__list">
            <RankingCard
              v-for="(item, index) in restDms"
              :key="item.dmId ?? index"
              :rank="item.rank ?? index + 4"
              :title="item.stageName ?? 'DM'"
              :subtitle="(item.totalSessions ?? 0) + ' 场 · 好评率 ' + toNum(item.goodRate).toFixed(0) + '%'"
              :metric="dmMetric(item)"
              metric-label="评分"
              avatar
              :seed="item.dmId ?? index"
              @click="goDm(item)"
            />
          </div>
        </template>
        <template v-else>
          <div v-if="restScripts.length" class="stack stagger ranking__list">
            <RankingCard
              v-for="(item, index) in restScripts"
              :key="scriptId(item) || index"
              :rank="item.rank ?? index + 4"
              :title="scriptName(item)"
              :subtitle="(item as any).subtitle ?? item.category"
              :cover="item.cover"
              :category="item.category"
              :metric="scriptMetric(item)"
              :metric-label="scriptMetricLabel()"
              :seed="scriptId(item)"
              @click="goScript(item)"
            />
          </div>
        </template>

        <EmptyState
          v-if="activeTab === 'DM' ? !dmList.length : !scriptList.length"
          compact
          description="暂无榜单数据"
          tip="榜单每日凌晨更新"
        />
      </template>
    </div>
  </div>
</template>

<style scoped>
.ranking__body {
  padding: var(--sp-5) var(--page-x) var(--sp-8);
}

.ranking__podium {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--sp-2);
  margin-bottom: var(--sp-5);
}

.podium-item {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: var(--sp-4) var(--sp-2) var(--sp-3);
  border-radius: var(--r-lg);
  border: 1px solid var(--c-border);
  background: var(--c-bg-elevated);
  cursor: pointer;
  transition: transform var(--d-base) var(--ease-out);
}

.podium-item:active {
  transform: translateY(-2px);
}

.podium-item.is-rank1 {
  border-color: var(--c-gold-a50);
  background: var(--g-podium-1);
  box-shadow: var(--sh-2), var(--sh-glow-gold);
  transform: translateY(-6px);
}

.podium-item.is-rank2 {
  border-color: var(--c-silver-a35);
}

.podium-item.is-rank3 {
  border-color: var(--c-bronze-a35);
}

.podium-item__medal {
  position: absolute;
  top: -10px;
  font-size: 12px;
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  color: var(--c-text-inverse);
  font-weight: var(--fw-bold);
}

.is-rank1 .podium-item__medal {
  background: var(--g-gold);
}

.is-rank2 .podium-item__medal {
  background: var(--g-silver);
}

.is-rank3 .podium-item__medal {
  background: var(--g-bronze);
}

.podium-item__cover {
  width: 56px;
  height: 72px;
  border-radius: var(--r-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--c-w-a94);
  font-size: var(--fs-xl);
  font-weight: var(--fw-bold);
  box-shadow: inset 0 0 0 1px var(--c-w-a12);
}

.podium-item__cover.is-circle {
  border-radius: 50%;
  width: 60px;
  height: 60px;
}

.podium-item__name {
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  max-width: 100%;
}

.podium-item__metric {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  color: var(--c-gold);
  line-height: 1.1;
}

.podium-item__label {
  font-size: 10px;
  color: var(--c-text-tertiary);
}

.ranking__list {
  gap: var(--sp-2);
}
</style>
