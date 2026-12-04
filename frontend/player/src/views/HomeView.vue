<!--
  首页
  ------------------------------------------------------------------
  剧场品牌头（标志 + 店名 + 副标题 + 消息）→ 搜索（热门本名轮播）
  → 快捷入口 → 活动条 → 本周精选（3:4 海报横滑）
  → 正在拼局 → 人气榜
-->
<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { groupApi, messageApi, rankingApi } from '@/api'
import type { GroupVO, MessageVO, RankingScriptVO, ScriptVO } from '@/api/types'
import { useScriptStore } from '@/stores/script'
import { useGroupStore } from '@/stores/group'
import { useUserStore } from '@/stores/user'
import { toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { SCRIPT_CATEGORY, dictLabel } from '@/utils/dict'
import { confirm, redirectWithLoading, toastSuccess } from '@/utils/toast'
import ScriptCover from '@/components/ScriptCover.vue'
import GroupCard from '@/components/GroupCard.vue'
import RankingCard from '@/components/RankingCard.vue'
import SectionTitle from '@/components/SectionTitle.vue'
import SkeletonList from '@/components/SkeletonList.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'

const router = useRouter()
const scriptStore = useScriptStore()
const groupStore = useGroupStore()
const userStore = useUserStore()

const loading = ref(true)
const error = ref(false)
const groups = ref<GroupVO[]>([])
const rankings = ref<RankingScriptVO[]>([])
/** 消息轮播：多条站内消息每 4 秒轮换一条 */
const notices = ref<MessageVO[]>([])
const noticeIndex = ref(0)
const notice = computed(() => notices.value[noticeIndex.value] ?? null)
let noticeTimer: ReturnType<typeof setInterval> | undefined
const unread = ref(0)
const joiningId = ref(0)

const recommended = computed(() => scriptStore.recommendList)
const rankingSubtitle = computed(() =>
  rankings.value.length ? `本周热度 TOP${rankings.value.length}` : '本周热度榜'
)
const noticeTag = computed(() => {
  const type = notice.value?.msgType ?? 'SYSTEM'
  if (type.startsWith('GROUP')) return '拼局动态'
  if (type.startsWith('ORDER')) return '订单提醒'
  return '剧场公告'
})
const noticeIcon = computed(() => {
  const type = notice.value?.msgType ?? 'SYSTEM'
  if (type.startsWith('GROUP')) return 'passed'
  if (type.startsWith('ORDER')) return 'bill-o'
  return 'volume-o'
})

function categoryLabel(category?: string): string {
  return category ? dictLabel(SCRIPT_CATEGORY, category) : '精选剧本'
}

/* ---------------- 营业状态 ---------------- */
/** 营业时段：10:00 - 次日 02:00 */
const OPEN_HOUR = 10
const CLOSE_HOUR = 2

const isOpen = computed(() => {
  const h = new Date().getHours()
  return h >= OPEN_HOUR || h < CLOSE_HOUR
})
const openText = computed(() => (isOpen.value ? '营业中 · 至次日 02:00' : '已打烊 · 明日 10:00 营业'))

/* ---------------- 搜索词轮播 ---------------- */
const searchPlaceholder = ref('搜索剧本 / 题材 / 作者')
let placeholderTimer: ReturnType<typeof setInterval> | undefined

function rotatePlaceholder(): void {
  const names = recommended.value.map((item) => item.name).filter(Boolean).slice(0, 6)
  if (!names.length) return
  const index = Number(searchPlaceholder.value.match(/^#(\d+)#/)?.[1] ?? -1)
  const next = (index + 1) % (names.length + 1)
  searchPlaceholder.value = next === 0 ? '搜索剧本 / 题材 / 作者' : `大家都在搜「${names[next - 1]}」`
}

/* ---------------- 数据 ---------------- */
async function loadAll(): Promise<void> {
  loading.value = true
  error.value = false
  const tasks = [
    scriptStore.fetchRecommend(8).catch(() => []),
    groupApi
      .page({ page: 1, size: 3, status: 'WAITING_FORMING' })
      .then((data) => {
        groups.value = data?.records ?? asList<GroupVO>(data)
        // 以服务端实时 joined 校准本地缓存：取消订单/退款后不再误显示「已加入」
        groupStore.syncJoinedFromList(groups.value)
      })
      .catch(() => {
        groups.value = []
      }),
    rankingApi
      .scripts({ type: 'HEAT', size: 10 })
      .then((data) => {
        rankings.value = asList<RankingScriptVO>(data).slice(0, 10)
      })
      .catch(() => {
        rankings.value = []
      }),
    // 游客不请求需登录的消息接口，避免 401 把首页踢去登录页
    userStore.isLogin
      ? messageApi
          .page({ page: 1, size: 5 })
          .then((data) => {
            notices.value = data?.records ?? []
            noticeIndex.value = 0
            startNoticeRotation()
          })
          .catch(() => {
            notices.value = []
            stopNoticeRotation()
          })
      : Promise.resolve(),
    userStore.isLogin
      ? messageApi
          .unreadCount()
          .then((count) => {
            unread.value = toNum(count)
          })
          .catch(() => {
            unread.value = 0
          })
      : Promise.resolve()
  ]
  const results = await Promise.allSettled(tasks)
  error.value = results.every((item) => item.status === 'rejected') && recommended.value.length === 0
  loading.value = false
}

function goScript(id: number | string): void {
  void router.push({ name: 'script-detail', params: { id: String(id) } })
}

function goGroup(id: number | string): void {
  void router.push({ name: 'group-detail', params: { id: String(id) } })
}

/** 首页搜索框只是入口：点击进入剧本库，真正的输入与筛选在列表页完成 */
function onSearch(): void {
  void router.push({ name: 'scripts' })
}

function openNotice(item: MessageVO | null): void {
  if (!item) return
  if (item.bizId && item.msgType?.startsWith('GROUP')) {
    goGroup(item.bizId)
    return
  }
  if (item.bizId && item.msgType?.startsWith('ORDER')) {
    void router.push({ name: 'order-detail', params: { id: String(item.bizId) } })
    return
  }
  void router.push({ name: 'messages' })
}

async function onJoin(group: GroupVO): Promise<void> {
  if (!userStore.isLogin) {
    void router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  // 与列表页/详情页一致：先确认，再报名，确认后跳订单详情支付
  const ok = await confirm({
    title: '加入拼局',
    message: `确定加入《${group.scriptName ?? '该剧本'}》的拼局吗？确认后将生成订单，请在 15 分钟内完成支付以锁定名额。`,
    confirmText: '确认加入',
  })
  if (!ok) return
  joiningId.value = group.id
  try {
    const data = await groupStore.join(group.id)
    const orderId = (data as { myOrderId?: number | null } | null)?.myOrderId
    if (orderId) {
      redirectWithLoading(router, { name: 'order-detail', params: { id: String(orderId) } }, '生成订单中…')
    } else {
      toastSuccess('报名成功，请按时到场')
      const page = await groupApi.page({ page: 1, size: 3, status: 'WAITING_FORMING' })
      groups.value = page?.records ?? asList<GroupVO>(page)
    }
  } finally {
    joiningId.value = 0
  }
}

/** 快捷入口：统一线性图标 */
const quickLinks = [
  { name: 'scripts', label: '剧本库', icon: 'bookmark-o', to: { name: 'scripts' } },
  { name: 'member', label: '会员中心', icon: 'diamond-o', to: { name: 'member' } },
  { name: 'coupons', label: '我的券包', icon: 'coupon-o', to: { name: 'member-coupons' } },
  { name: 'orders', label: '我的订单', icon: 'bill-o', to: { name: 'orders' } },
  { name: 'rankings', label: '人气榜单', icon: 'fire-o', to: { name: 'rankings' } }
]

function startNoticeRotation(): void {
  if (notices.value.length < 2) return
  stopNoticeRotation()
  noticeTimer = setInterval(() => {
    noticeIndex.value = (noticeIndex.value + 1) % notices.value.length
  }, 4000)
}

function stopNoticeRotation(): void {
  if (noticeTimer) {
    clearInterval(noticeTimer)
    noticeTimer = undefined
  }
}

onMounted(() => {
  void loadAll()
  placeholderTimer = setInterval(rotatePlaceholder, 3200)
})

onBeforeUnmount(() => {
  if (placeholderTimer) clearInterval(placeholderTimer)
  stopNoticeRotation()
})
</script>

<template>
  <div class="home page page--tabbar">
    <!-- ============ 剧场品牌头 ============ -->
    <header class="brand">
      <div class="brand__mark" aria-hidden="true">
        <svg viewBox="0 0 32 32" width="29" height="29" fill="none">
          <path d="M7 26V13a9 9 0 0 1 18 0v13" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
          <path d="M10 10.5c3.8 2.4 8.2 2.4 12 0M10 14v8m12-8v8" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" />
          <path d="M13 22c1.8-2.8 4.2-2.8 6 0" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" />
          <circle cx="13" cy="17" r="1" fill="currentColor" />
          <circle cx="19" cy="17" r="1" fill="currentColor" />
          <path d="M5 26h22" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
        </svg>
      </div>

      <div class="brand__text">
        <span class="brand__eyebrow">MIJU · DARK THEATER</span>
        <h1 class="brand__name">谜局 <span>剧本杀</span></h1>
        <p class="brand__slogan">每一场推理，都是一段未知旅程</p>
      </div>

      <button class="brand__msg" type="button" aria-label="消息中心" @click="router.push({ name: 'messages' })">
        <van-icon name="bell" size="20" />
        <span v-if="unread > 0" class="brand__msg-badge num">{{ unread > 99 ? '99+' : unread }}</span>
      </button>
    </header>

    <div class="brand__meta">
      <span class="brand__status" :class="{ 'is-closed': !isOpen }">
        <i class="brand__status-dot" />
        {{ openText }}
      </span>
      <span class="brand__divider" />
      <span class="brand__hint">沉浸叙事 · 同城拼局</span>
    </div>

    <!-- ============ 搜索（入口：点击直接进入剧本库，搜索在列表页完成） ============ -->
    <button class="search" type="button" aria-label="搜索剧本名称、题材或作者" @click="onSearch">
      <van-icon name="search" size="18" class="search__icon" />
      <span class="search__text">{{ searchPlaceholder }}</span>
    </button>

    <!-- ============ 快捷入口 ============ -->
    <nav class="quick" aria-label="快捷入口">
      <button
        v-for="item in quickLinks"
        :key="item.name"
        class="quick__item"
        type="button"
        @click="router.push(item.to)"
      >
        <span class="quick__icon">
          <van-icon :name="item.icon" size="21" />
        </span>
        <span class="quick__label">{{ item.label }}</span>
      </button>
    </nav>

    <!-- ============ 活动条 ============ -->
    <button v-if="notice" class="notice" type="button" @click="openNotice(notice)">
      <span class="notice__icon"><van-icon :name="noticeIcon" size="15" /></span>
      <span class="notice__tag">{{ noticeTag }}</span>
      <p class="notice__text ellipsis">{{ notice.title }}</p>
      <span v-if="notices.length > 1" class="notice__dots">
        <i
          v-for="(item, index) in notices"
          :key="index"
          class="notice__dot"
          :class="{ 'is-active': index === noticeIndex }"
        />
      </span>
      <van-icon name="arrow" size="12" class="notice__arrow" />
    </button>

    <ErrorState v-if="error && !loading" message="首页数据加载失败" @retry="loadAll" />

    <template v-else>
      <!-- ============ 本周精选 ============ -->
      <section class="section">
        <SectionTitle
          title="本周精选"
          subtitle="值得体验的推理故事"
          more-text="全部"
          @more="router.push({ name: 'scripts' })"
        />

        <SkeletonList v-if="loading && !recommended.length" :count="1" variant="script" />
        <div v-else-if="recommended.length" class="rail">
          <article
            v-for="item in recommended"
            :key="item.id"
            class="pick"
            role="button"
            tabindex="0"
            @click="goScript(item.id)"
            @keydown.enter="goScript(item.id)"
          >
            <div class="pick__cover">
              <ScriptCover
                :id="item.id"
                :name="item.name"
                :category="item.category"
                :src="item.cover"
                width="100%"
                height="100%"
                radius="0"
                size="md"
                fit="contain"
                :show-category="false"
              />
              <span v-if="toNum(item.rating) >= 4.5" class="pick__badge">
                <van-icon name="star" size="9" />高分
              </span>
            </div>

            <div class="pick__body">
              <h4 class="pick__name ellipsis">{{ item.name }}</h4>
              <p class="pick__category">{{ categoryLabel(item.category) }}<i />沉浸剧本</p>
              <div class="pick__meta">
                <span class="pick__price num"><small>¥</small>{{ toNum(item.price).toFixed(0) }}<em>/人</em></span>
                <span v-if="toNum(item.rating) > 0" class="pick__rate num">
                  <van-icon name="star" size="10" />
                  {{ toNum(item.rating).toFixed(1) }}
                </span>
              </div>
            </div>
          </article>
        </div>
        <EmptyState v-else compact description="暂无推荐剧本" tip="换个时间再来看看吧" />
      </section>

      <!-- ============ 正在拼局 ============ -->
      <section class="section">
        <SectionTitle
          title="正在拼局"
          subtitle="差你一个就成团"
          more-text="拼局广场"
          @more="router.push({ name: 'groups' })"
        />
        <SkeletonList v-if="loading && !groups.length" :count="2" variant="card" />
        <div v-else class="stack">
          <GroupCard
            v-for="item in groups"
            :key="item.id"
            :group="item"
            :joined="groupStore.isJoined(item.id) || Boolean(item.joined)"
            :joining="joiningId === item.id"
            @click="goGroup(item.id)"
            @join="onJoin"
          />
          <EmptyState
            v-if="!groups.length"
            compact
            description="暂无进行中的拼局"
            action-text="发起拼局"
            @action="router.push({ name: 'group-create' })"
          />
        </div>
      </section>

      <!-- ============ 人气榜 ============ -->
      <section class="section">
        <SectionTitle
          title="人气榜"
          :subtitle="rankingSubtitle"
          more-text="完整榜单"
          @more="router.push({ name: 'rankings' })"
        />
        <div class="stack">
          <RankingCard
            v-for="(item, index) in rankings"
            :key="item.scriptId ?? item.id ?? index"
            :rank="item.rank ?? index + 1"
            :title="item.scriptName ?? item.name ?? '未知剧本'"
            :subtitle="(item as any).subtitle ?? item.category"
            :cover="item.cover"
            :category="item.category"
            :seed="item.scriptId ?? item.id"
            :metric="item.rating ?? item.heat ?? 0"
            :metric-label="item.rating ? '评分' : '热度'"
            @click="goScript(item.scriptId ?? item.id ?? 0)"
          />
          <EmptyState v-if="!rankings.length && !loading" compact description="榜单暂未生成" />
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.home {
  padding-bottom: var(--sp-6);
  /* 推荐横滑使用负 margin 撑满，必须裁掉横向溢出，否则整页会被推出视口 */
  overflow-x: hidden;
  background: var(--g-hero);
}

/* ==================== 品牌头 ==================== */
.brand {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: calc(var(--safe-top) + var(--sp-5)) var(--page-x) 0;
}

.brand__mark {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
  background: var(--g-brand);
  box-shadow: 0 6px 18px rgba(139, 92, 246, 0.32);
}

.brand__text {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.brand__name {
  margin: 0;
  font-family: var(--font-serif);
  font-size: var(--fs-xl);
  font-weight: var(--fw-bold);
  letter-spacing: 3px;
  line-height: 1.1;
  color: var(--c-text-primary);
}

.brand__slogan {
  margin: 0;
  font-size: 11px;
  letter-spacing: 0.3px;
  color: var(--c-text-tertiary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.brand__msg {
  position: relative;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 50%;
  border: 1px solid var(--c-border);
  background: var(--c-bg-elevated);
  color: var(--c-text-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: border-color var(--d-fast) var(--ease-out);
}

.brand__msg:active {
  border-color: var(--c-border-brand);
}

.brand__msg-dot {
  position: absolute;
  top: 9px;
  right: 10px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--c-accent);
  box-shadow: 0 0 0 2px var(--c-bg-elevated);
}

/* 状态行 */
.brand__meta {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--page-x) 0;
}

.brand__status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--c-success);
}

.brand__status.is-closed {
  color: var(--c-text-tertiary);
}

.brand__status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
  animation: breathe 2.6s var(--ease-out) infinite;
}

.brand__status.is-closed .brand__status-dot {
  animation: none;
}

@keyframes breathe {
  0% {
    box-shadow: 0 0 0 0 rgba(45, 212, 160, 0.5);
  }
  70% {
    box-shadow: 0 0 0 6px rgba(45, 212, 160, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(45, 212, 160, 0);
  }
}

.brand__divider {
  width: 1px;
  height: 9px;
  background: var(--c-border-strong);
}

.brand__hint {
  font-size: 11px;
  color: var(--c-text-tertiary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ==================== 搜索 ==================== */
.search {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  width: calc(100% - var(--page-x) * 2);
  margin: var(--sp-4) var(--page-x) 0;
  padding: 11px var(--sp-2) 11px var(--sp-4);
  font-family: inherit;
  border-radius: var(--r-full);
  border: 1px solid var(--c-border);
  background: var(--c-bg-elevated);
  color: var(--c-text-tertiary);
  font-size: var(--fs-sm);
  cursor: pointer;
  text-align: left;
  transition: border-color var(--d-fast) var(--ease-out);
}

.search__icon {
  flex-shrink: 0;
  color: var(--c-text-tertiary);
}

.search__text {
  flex: 1;
  min-width: 0;
  transition: opacity var(--d-base) var(--ease-out);
}

.search__go {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: var(--g-brand);
}

/* ==================== 六宫格 ==================== */
.quick {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--sp-2);
  padding: var(--sp-4) var(--page-x) 0;
}

.quick__item {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 11px 9px;
  border-radius: var(--r-lg);
  border: 1px solid var(--c-border-subtle);
  background: var(--c-bg-elevated);
  color: var(--c-text-secondary);
  cursor: pointer;
  text-align: left;
  transition:
    transform var(--d-fast) var(--ease-spring),
    border-color var(--d-fast) var(--ease-out);
  -webkit-tap-highlight-color: transparent;
}

.quick__item:active {
  transform: scale(0.96);
  border-color: var(--c-border-brand);
}

.quick__icon {
  position: relative;
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 9px;
  color: var(--c-brand-hover);
  background: var(--c-brand-soft);
}

.quick__label {
  font-size: 12px;
  color: var(--c-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ==================== 活动条 ==================== */
.notice {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  width: calc(100% - var(--page-x) * 2);
  margin: var(--sp-3) var(--page-x) 0;
  padding: 10px var(--sp-3);
  border-radius: var(--r-md);
  border: 1px solid var(--c-border-subtle);
  background: var(--c-bg-elevated);
  cursor: pointer;
  text-align: left;
}

.notice__tag {
  flex-shrink: 0;
  padding: 2px 7px;
  border-radius: var(--r-xs);
  font-size: 10px;
  font-weight: var(--fw-medium);
  letter-spacing: 0.5px;
  color: var(--c-gold);
  background: var(--c-gold-soft);
}

.notice__text {
  flex: 1;
  min-width: 0;
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.notice__arrow {
  flex-shrink: 0;
  color: var(--c-text-tertiary);
}

/* 轮播进度点 */
.notice__dots {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 3px;
}
.notice__dot {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--c-text-tertiary);
  opacity: 0.4;
  transition: all var(--d-fast) var(--ease-out);
}
.notice__dot.is-active {
  width: 10px;
  border-radius: var(--r-full);
  background: var(--c-brand-hover);
  opacity: 1;
}

/* ==================== 区块 ==================== */
.section {
  padding: 0 var(--page-x);
}

/* ==================== 精选海报 ==================== */
.rail {
  display: flex;
  gap: var(--sp-3);
  overflow-x: auto;
  scroll-snap-type: x mandatory;
  /* 吸附对齐要用 scroll-padding，只写 padding-left 会被 snap 到边缘吃掉，导致首张封面被裁 */
  scroll-padding-left: var(--page-x);
  padding-bottom: var(--sp-2);
  width: calc(100% + var(--page-x) * 2);
  margin-left: calc(-1 * var(--page-x));
  padding-left: var(--page-x);
  padding-right: var(--page-x);
  scrollbar-width: none;
}

.rail::-webkit-scrollbar {
  display: none;
}

.pick {
  width: 132px;
  flex-shrink: 0;
  scroll-snap-align: start;
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
  transition: transform var(--d-fast) var(--ease-out);
}

.pick:active {
  transform: translateY(-2px);
}

.pick__cover {
  position: relative;
  width: 132px;
  height: 176px;
  border-radius: var(--r-md);
  overflow: hidden;
  background: var(--c-bg-raised);
  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.42);
}

/* 海报标题多在上方，顶部对齐比居中裁切更保信息 */
.pick__cover :deep(img) {
  object-position: center top;
}

.pick__badge {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 7px;
  border-radius: var(--r-xs);
  font-size: 10px;
  font-weight: var(--fw-medium);
  color: #1a1305;
  background: var(--g-gold);
}

.pick__body {
  padding-top: 9px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.pick__name {
  margin: 0;
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
  line-height: 1.3;
  color: var(--c-text-primary);
}

.pick__meta {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--sp-1);
}

.pick__price {
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  font-variant-numeric: tabular-nums;
}

.pick__rate {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 11px;
  color: var(--c-gold);
  font-variant-numeric: tabular-nums;
}

/* ==================== 暗夜剧场 · 商业视觉精修 ==================== */
.home {
  background:
    radial-gradient(90% 34% at 0% 0%, rgba(139, 92, 246, 0.12), transparent 68%),
    linear-gradient(180deg, #0e0e16 0%, var(--c-bg-base) 320px);
}

.brand {
  align-items: center;
  gap: 14px;
  padding-top: calc(var(--safe-top) + 28px);
}

.brand__mark {
  width: 48px;
  height: 52px;
  border: 1px solid var(--c-border-brand);
  border-radius: 15px;
  color: #d8b4fe;
  background: linear-gradient(160deg, var(--c-bg-raised), var(--c-bg-elevated));
  box-shadow: 0 10px 24px rgba(0, 0, 0, 0.28);
}

.brand__text {
  gap: 0;
}

.brand__eyebrow {
  margin-bottom: 4px;
  color: var(--c-text-tertiary);
  font-family: var(--font-num);
  font-size: 8px;
  line-height: 1;
  letter-spacing: 1.8px;
}

.brand__name {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 28px;
  letter-spacing: 4px;
}

.brand__name span {
  color: var(--c-text-secondary);
  font-family: var(--font-sans);
  font-size: 11px;
  font-weight: var(--fw-normal);
  letter-spacing: 2px;
}

.brand__slogan {
  margin-top: 5px;
  color: var(--c-text-secondary);
  font-size: 10px;
  letter-spacing: 0.6px;
}

.brand__msg {
  width: 40px;
  height: 40px;
  border-color: var(--c-border-subtle);
  background: rgba(21, 21, 31, 0.78);
  color: var(--c-text-primary);
}

.brand__msg-badge {
  position: absolute;
  top: -5px;
  right: -5px;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border: 2px solid #0e0e16;
  border-radius: var(--r-full);
  background: var(--g-brand);
  color: #fff;
  font-size: 9px;
  line-height: 1;
}

.brand__meta {
  padding-top: 14px;
}

.brand__status-dot {
  animation: none;
  box-shadow: 0 0 0 3px var(--c-success-soft);
}

.brand__status.is-closed .brand__status-dot {
  box-shadow: none;
}

.search {
  height: 50px;
  margin-top: 22px;
  padding: 5px 6px 5px 14px;
  gap: 10px;
  border-color: var(--c-border-subtle);
  border-radius: 14px;
  background: rgba(21, 21, 31, 0.92);
}

.search:focus-within {
  border-color: var(--c-border-subtle);
  box-shadow: none;
}

/* 现在它是跳转入口（button），点完不该留紫色焦点框 */
.search:focus,
.search:focus-visible {
  outline: none;
}

.search__input {
  flex: 1;
  min-width: 0;
  height: 100%;
  padding: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--c-text-primary);
  font-family: inherit;
  font-size: var(--fs-sm);
}

.search__input:focus-visible {
  box-shadow: none;
}

.search__input::placeholder {
  color: var(--c-text-tertiary);
  opacity: 1;
}

.search__input::-webkit-search-cancel-button {
  filter: invert(0.6);
}

.search__go {
  width: auto;
  height: 38px;
  padding: 0 16px;
  border: 0;
  border-radius: 10px;
  background: var(--g-brand);
  color: #fff;
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  cursor: pointer;
}

.quick {
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 4px;
  padding-top: 22px;
}

.quick__item {
  flex-direction: column;
  gap: 8px;
  padding: 0;
  border: 0;
  border-radius: var(--r-md);
  background: transparent;
}

.quick__item:active {
  border-color: transparent;
}

.quick__icon {
  width: 40px;
  height: 40px;
  border: 1px solid var(--c-border-subtle);
  border-radius: 12px;
  background: var(--c-bg-elevated);
  color: var(--c-text-secondary);
  transition: color var(--d-fast) var(--ease-out), border-color var(--d-fast) var(--ease-out),
    background-color var(--d-fast) var(--ease-out);
}

.quick__item:first-child .quick__icon {
  color: var(--c-brand-hover);
  background: var(--c-brand-soft);
  border-color: var(--c-border-brand);
}

.quick__item:active .quick__icon {
  color: var(--c-brand-hover);
  border-color: var(--c-border-brand);
  background: var(--c-brand-soft);
}

.quick__label {
  color: var(--c-text-secondary);
  font-size: 11px;
}

.notice {
  gap: 8px;
  margin-top: 20px;
  padding: 10px 12px;
  border-radius: var(--r-md);
  background: #12121b;
}

.notice__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  border-radius: 8px;
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.notice__tag {
  padding: 0;
  background: transparent;
  color: var(--c-brand-hover);
  font-size: 10px;
  white-space: nowrap;
}

.notice__text {
  font-size: 11px;
}

.rail {
  gap: 14px;
  padding-right: calc(var(--page-x) + 18px);
  padding-bottom: 10px;
  -webkit-mask-image: linear-gradient(90deg, #000 0, #000 calc(100% - 34px), transparent 100%);
  mask-image: linear-gradient(90deg, #000 0, #000 calc(100% - 34px), transparent 100%);
}

.pick {
  width: 144px;
}

.pick:active {
  transform: scale(0.98);
}

.pick__cover {
  width: 144px;
  height: 192px;
  border-radius: 14px;
  box-shadow: 0 12px 26px rgba(0, 0, 0, 0.38);
}

.pick__cover :deep(img) {
  object-position: center;
}

.pick__badge {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  top: 8px;
  left: auto;
  right: 8px;
  padding: 3px 7px;
  border: 1px solid rgba(232, 185, 87, 0.25);
  border-radius: var(--r-full);
  background: rgba(17, 15, 18, 0.82);
  backdrop-filter: blur(8px);
  color: var(--c-gold);
  font-size: 9px;
}

.pick__body {
  gap: 5px;
  padding-top: 11px;
}

.pick__name {
  font-size: var(--fs-base);
  letter-spacing: 0.2px;
}

.pick__category {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  color: var(--c-text-tertiary);
  font-size: 10px;
}

.pick__category i {
  width: 2px;
  height: 2px;
  border-radius: 50%;
  background: var(--c-border-strong);
}

.pick__meta {
  margin-top: 2px;
}

.pick__price {
  display: inline-flex;
  align-items: baseline;
  color: var(--c-text-primary);
  font-size: 18px;
  line-height: 1;
}

.pick__price small {
  margin-right: 2px;
  color: var(--c-brand-hover);
  font-size: 11px;
}

.pick__price em {
  margin-left: 3px;
  color: var(--c-text-tertiary);
  font-size: 9px;
  font-style: normal;
  font-weight: var(--fw-normal);
}

.pick__rate {
  gap: 3px;
  font-size: 11px;
}

@media (max-width: 359px) {
  .brand__name {
    font-size: 25px;
  }

  .brand__slogan {
    letter-spacing: 0.2px;
  }

  .quick__icon {
    width: 36px;
    height: 36px;
  }

  .quick__label {
    font-size: 10px;
  }

  .search__go {
    padding-inline: 12px;
  }
}
</style>
