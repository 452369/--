<!--
  剧本详情
  ------------------------------------------------------------------
  封面（3:4 剧本盒）→ 标题/评分/题材 → 关键参数条 → 价格与会员权益
  → 防剧透简介 → 可选时段 → 玩家剧评 → 底部固定操作栏
-->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { contactApi, groupApi, reviewApi, scriptApi } from '@/api'
import type { ContactVO, GroupSlotVO, GroupVO, ReviewVO, ScriptDetailVO } from '@/api/types'
import { DIFFICULTY, SCRIPT_CATEGORY, dictLabel } from '@/utils/dict'
import { nextDays, toNum } from '@/utils/format'
import { asList, toStringList } from '@/utils/normalize'
import { userNameOf, userAvatarOf } from '@/utils/user'
import ScriptCover from '@/components/ScriptCover.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import ContactPanel from '@/components/ContactPanel.vue'

const route = useRoute()
const router = useRouter()

const scriptId = computed(() => String(route.params.id ?? ''))
const detail = ref<ScriptDetailVO | null>(null)
const loading = ref(true)
const error = ref(false)
const days = nextDays(7)
const activeDate = ref(days[0].date)
const slots = ref<GroupSlotVO[]>([])
const slotsLoading = ref(false)
const reviews = ref<ReviewVO[]>([])
const selectedSlotId = ref<number>(0)
const slotGroups = ref<Record<number, GroupVO>>({})
const contact = ref<ContactVO | null>(null)
const contactOpen = ref(false)

/** 标签去掉与题材重复的项，避免「治愈·治愈」 */
const tags = computed(() => {
  const cat = categoryLabel.value
  return toStringList(detail.value?.tags).filter((tag) => tag && tag !== cat)
})

const difficulty = computed(() => Math.min(5, Math.max(0, Math.round(toNum(detail.value?.difficulty, 3)))))
const difficultyText = computed(() => dictLabel(DIFFICULTY, String(difficulty.value)) || '待定')

const categoryLabel = computed(() =>
  detail.value?.category ? dictLabel(SCRIPT_CATEGORY, detail.value.category) : ''
)

const playerText = computed(() => {
  const script = detail.value
  if (!script) return '--'
  if (script.minPlayers && script.maxPlayers && script.minPlayers !== script.maxPlayers) {
    return `${script.minPlayers}-${script.maxPlayers}`
  }
  return String(script.maxPlayers || script.minPlayers || '--')
})

/** 时长：约4h */
const durationText = computed(() => {
  const m = toNum(detail.value?.durationMinutes)
  if (m <= 0) return '--'
  if (m < 60) return `${m}min`
  const hours = m / 60
  return `${Number.isInteger(hours) ? hours : Number(hours.toFixed(1))}h`
})

const ratingText = computed(() => {
  const r = toNum(detail.value?.rating)
  return r > 0 ? r.toFixed(1) : '暂无'
})

const availableCount = computed(() => slots.value.filter((item) => item.available !== false).length)
const selectedSlot = computed(() =>
  slots.value.find((item) => Number(item.timeSlotId ?? item.id) === selectedSlotId.value && item.available !== false)
)

async function loadSlots(): Promise<void> {
  if (!scriptId.value) return
  slotsLoading.value = true
  selectedSlotId.value = 0
  try {
    const [slotResult, groupResult] = await Promise.allSettled([
      groupApi.slots({ scriptId: scriptId.value, date: activeDate.value }),
      groupApi.page({ scriptId: Number(scriptId.value), date: activeDate.value, page: 1, size: 50 })
    ])
    slots.value = slotResult.status === 'fulfilled' ? asList<GroupSlotVO>(slotResult.value) : []
    const groupList = groupResult.status === 'fulfilled'
      ? groupResult.value?.records ?? asList<GroupVO>(groupResult.value)
      : []
    slotGroups.value = groupList
      .filter((item) => item.timeSlotId)
      .reduce<Record<number, GroupVO>>((map, item) => {
        map[Number(item.timeSlotId)] = item
        return map
      }, {})
    selectedSlotId.value = Number(slots.value.find((item) => item.available !== false)?.timeSlotId ?? 0)
  } finally {
    slotsLoading.value = false
  }
}

async function loadDetail(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    const [data, contactData] = await Promise.all([
      scriptApi.detail(scriptId.value),
      contactApi.get().catch(() => null)
    ])
    detail.value = data
    contact.value = contactData
    reviews.value = data?.recentReviews?.length
      ? data.recentReviews
      : asList<ReviewVO>(
          await reviewApi.page({ scriptId: Number(scriptId.value), page: 1, size: 3 }).catch(() => [])
        )
    await loadSlots()
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

function pickDate(date: string): void {
  activeDate.value = date
  void loadSlots()
}

function goCreate(slot?: GroupSlotVO): void {
  if (slot && slot.available === false) return
  void router.push({
    name: 'group-create',
    query: {
      scriptId: scriptId.value,
      date: activeDate.value,
      ...(slot ? { timeSlotId: String(slot.timeSlotId ?? slot.id ?? '') } : {})
    }
  })
}

function selectSlot(slot: GroupSlotVO): void {
  if (slot.available === false) return
  selectedSlotId.value = Number(slot.timeSlotId ?? slot.id ?? 0)
}

function slotGroup(slot: GroupSlotVO): GroupVO | undefined {
  return slotGroups.value[Number(slot.timeSlotId ?? slot.id)]
}

function slotRemaining(slot: GroupSlotVO): number | undefined {
  return slot.remaining ?? slot.remainSeats
}

function goSlot(slot: GroupSlotVO): void {
  if (slot.available === false) return
  selectSlot(slot)
  const group = slotGroup(slot)
  if (group && ['WAITING_FORMING', 'FORMING'].includes(String(group.status))) {
    void router.push({ name: 'group-detail', params: { id: String(group.id) } })
    return
  }
  goCreate(slot)
}

function slotTime(slot: GroupSlotVO): string {
  const start = (slot.startTime || '').slice(11, 16) || '--:--'
  const end = (slot.endTime || '').slice(11, 16) || '--:--'
  return `${start} - ${end}`
}

onMounted(() => {
  void loadDetail()
})
</script>

<template>
  <div class="detail page page--actionbar">
    <NavBar transparent :border="false" :placeholder="false" title="">
      <template #title>
        <span class="detail__nav-title serif ellipsis">{{ detail?.name || '剧本详情' }}</span>
      </template>
    </NavBar>

    <SkeletonList v-if="loading" :count="1" variant="detail" />
    <ErrorState v-else-if="error" message="剧本详情加载失败" @retry="loadDetail" />

    <template v-else-if="detail">
      <!-- ============ 头部：封面 + 主信息 ============ -->
      <header class="detail__hero">
        <div class="detail__hero-bg">
          <ScriptCover
            :id="detail.id"
            :name="detail.name"
            :category="detail.category"
            :src="detail.cover"
            width="100%"
            height="100%"
            radius="0"
            :show-category="false"
            :show-watermark="false"
            size="lg"
          />
        </div>

        <div class="detail__hero-inner">
          <ScriptCover
            class="detail__poster"
            :id="detail.id"
            :name="detail.name"
            :category="detail.category"
            :src="detail.cover"
            :width="132"
            size="lg"
            radius="14px"
            fit="contain"
          />

          <div class="detail__head">
            <span class="detail__serial num">剧本档案 · NO. {{ String(detail.id).padStart(3, '0') }}</span>
            <h1 class="detail__name serif">{{ detail.name }}</h1>
            <p class="detail__author">
              {{ detail.author || '佚名' }}
              <span class="detail__sep">·</span>
              {{ detail.publisher || '未知发行' }}
            </p>

            <div class="detail__rate">
              <van-icon name="star" size="13" />
              <b class="num">{{ ratingText }}</b>
              <span class="num detail__rate-count">{{ detail.ratingCount ?? 0 }} 人评价</span>
            </div>

            <div class="detail__tags">
              <span v-if="categoryLabel" class="detail__tag detail__tag--cat">{{ categoryLabel }}</span>
              <span v-for="tag in tags.slice(0, 3)" :key="tag" class="detail__tag">{{ tag }}</span>
            </div>

            <button v-if="contact" class="detail__store" type="button" @click="contactOpen = true">
              <span class="detail__store-line">
                <span class="detail__store-key"><van-icon name="location-o" size="12" />地址</span>
                <span class="detail__store-val ellipsis">{{ contact.storeAddress }}</span>
              </span>
              <span class="detail__store-line">
                <span class="detail__store-key"><van-icon name="phone-o" size="12" />电话</span>
                <span class="detail__store-val num">{{ contact.storePhone }}</span>
                <van-icon class="detail__store-arrow" name="arrow" size="11" />
              </span>
            </button>
          </div>
        </div>
      </header>

      <div class="detail__body">
        <!-- ============ 关键参数 ============ -->
        <ul class="detail__specs">
          <li>
            <span class="detail__spec-value num">{{ playerText }}<i>人</i></span>
            <span class="detail__spec-label">游戏人数</span>
          </li>
          <li>
            <span class="detail__spec-value num">{{ durationText }}</span>
            <span class="detail__spec-label">预计时长</span>
          </li>
          <li>
            <span class="detail__spec-value detail__pips" :aria-label="`难度 ${difficulty} 星`">
              <i v-for="n in 5" :key="n" class="detail__pip" :class="{ 'is-on': n <= difficulty }" />
            </span>
            <span class="detail__spec-label">难度 · {{ difficultyText }}</span>
          </li>
          <li>
            <span class="detail__spec-value num">{{ detail.salesCount ?? 0 }}</span>
            <span class="detail__spec-label">累计已售</span>
          </li>
        </ul>

        <!-- ============ 价格 ============ -->
        <section class="detail__price">
          <div class="detail__price-main">
            <p class="detail__price-now">
              <span class="detail__price-symbol">¥</span>
              <b class="num">{{ toNum(detail.price).toFixed(2) }}</b>
              <span class="detail__price-unit">/人</span>
            </p>
            <p v-if="toNum(detail.originalPrice) > toNum(detail.price)" class="detail__price-old num">
              门市价 ¥{{ toNum(detail.originalPrice).toFixed(2) }}
            </p>
          </div>
          <ul class="detail__benefits">
            <li><van-icon name="passed" size="12" />会员折扣</li>
            <li><van-icon name="passed" size="12" />优惠券可叠加</li>
            <li><van-icon name="passed" size="12" />积分抵扣</li>
          </ul>
        </section>

        <!-- ============ 取消政策 ============ -->
        <section class="detail__cancel-policy">
          <div class="cancel-policy__head">
            <van-icon name="shield-o" size="14" />
            <span>取消政策</span>
          </div>
          <div class="cancel-policy__body">
            <div class="cancel-policy__item">
              <span class="cancel-policy__dot cancel-policy__dot--free" />
              <span class="cancel-policy__text">
                开场前 <b class="num">{{ detail.cancelFreeHours ?? 24 }} 小时</b> 免费取消，全额退款
              </span>
            </div>
            <div class="cancel-policy__item">
              <span class="cancel-policy__dot cancel-policy__dot--fee" />
              <span class="cancel-policy__text">
                不足 {{ detail.cancelFreeHours ?? 24 }} 小时取消，收取
                <b class="num">{{ Math.round(toNum(detail.cancelFeeRate) * 100) }}%</b> 违约金
              </span>
            </div>
          </div>
        </section>

        <!-- ============ 剧情简介 ============ -->
        <section class="detail__section">
          <SectionTitle title="剧本故事" subtitle="作者笔下的案件现场" :arrow="false" />
          <p class="detail__intro">{{ detail.intro || '暂无简介' }}</p>
          <SpoilerBlock :content="detail.background" :spoiler="true" hint="本段含剧透，点击展开背景故事" />
        </section>

        <!-- ============ 可选时段 ============ -->
        <section class="detail__section">
          <SectionTitle
            title="可选时段"
            :subtitle="availableCount > 0 ? `当日 ${availableCount} 个时段可约` : '当日暂无可约时段'"
            :arrow="false"
          />

          <div class="detail__days">
            <button
              v-for="item in days"
              :key="item.date"
              class="day-item"
              :class="{ 'is-active': activeDate === item.date }"
              type="button"
              @click="pickDate(item.date)"
            >
              <span class="day-item__label">{{ item.label }}</span>
              <span class="day-item__date num">{{ item.day }}</span>
            </button>
          </div>

          <SkeletonList v-if="slotsLoading" :count="1" variant="row" />
          <EmptyState v-else-if="!slots.length" compact description="当日暂无可约时段" tip="可切换日期，或到下方门店信息联系门店" />
          <ul v-else class="detail__slots">
            <li
              v-for="slot in slots"
              :key="slot.timeSlotId ?? slot.name"
              class="slot"
              :class="{
                'is-disabled': slot.available === false,
                'is-selected': selectedSlotId === Number(slot.timeSlotId ?? slot.id)
              }"
              role="button"
              tabindex="0"
              @click="selectSlot(slot)"
              @keydown.enter="selectSlot(slot)"
            >
              <div class="slot__main">
                <p class="slot__name">{{ slot.timeSlotName || slot.name || '时段' }}</p>
                <p class="slot__time num">{{ slotTime(slot) }}</p>
                <p v-if="slot.available === false" class="slot__reason">
                  <van-icon name="close" size="10" />
                  {{ slot.reason || '该时段已被占用' }}
                </p>
                <p v-else-if="slotGroup(slot)" class="slot__left num">
                  拼局 {{ toNum(slotGroup(slot)?.currentPlayers) }}/{{ toNum(slotGroup(slot)?.needPlayers) }} 人 · 剩
                  {{ Math.max(0, toNum(slotGroup(slot)?.needPlayers) - toNum(slotGroup(slot)?.currentPlayers)) }} 名
                </p>
                <p v-else-if="slotRemaining(slot) != null" class="slot__left num">
                  剩余 {{ slotRemaining(slot) }} 个可约场地
                </p>
              </div>
              <van-button
                size="small"
                round
                class="slot__btn"
                :type="slot.available === false ? 'default' : 'primary'"
                :plain="selectedSlotId !== Number(slot.timeSlotId ?? slot.id)"
                :disabled="slot.available === false"
                @click.stop="goSlot(slot)"
              >
                {{
                  slot.available === false
                    ? '已占用'
                    : slotGroup(slot) && ['WAITING_FORMING', 'FORMING'].includes(String(slotGroup(slot)?.status))
                      ? '加入拼局'
                      : '发起拼局'
                }}
              </van-button>
            </li>
          </ul>
        </section>

        <!-- ============ 玩家剧评 ============ -->
        <section class="detail__section">
          <SectionTitle
            title="玩家剧评"
            more-text="查看详情"
            @more="router.push({ name: 'review-list', params: { scriptId: String(scriptId) } })"
          />
          <EmptyState
            v-if="!reviews.length"
            compact
            :description="toNum(detail.ratingCount) > 0 ? '暂无文字剧评' : '还没有剧评'"
            :tip="toNum(detail.ratingCount) > 0 ? '评分来自到店玩家打星，期待你的文字评价' : '玩过之后来写第一条吧'"
          />
          <div v-else class="stack">
            <article v-for="item in reviews" :key="item.id" class="review">
              <header class="review__head">
                <UserAvatar :name="userNameOf(item)" :seed="item.userId" :src="userAvatarOf(item)" :size="28" />
                <div class="review__who">
                  <span class="review__name">{{ userNameOf(item) }}</span>
                  <span class="review__rate">
                    <van-rate :model-value="toNum(item.score)" readonly :size="11" gutter="1" />
                  </span>
                </div>
              </header>
              <SpoilerBlock :content="item.content" :spoiler="item.isSpoiler" hint="该剧评含剧透，点击展开" />
            </article>
          </div>
        </section>

        <!-- ============ 同款拼局 ============ -->
        <section class="detail__section detail__section--last">
          <SectionTitle title="同款拼局" subtitle="正在招募中" :arrow="false" />
          <div class="detail__links">
            <button type="button" class="detail__link" @click="router.push({ name: 'groups', query: { scriptId } })">
              <van-icon name="friends-o" size="16" />
              查看该剧本的拼局
              <van-icon name="arrow" size="12" />
            </button>
            <button type="button" class="detail__link" @click="goCreate()">
              <van-icon name="add-o" size="16" />
              发起新拼局
              <van-icon name="arrow" size="12" />
            </button>
          </div>
        </section>
      </div>

      <!-- ============ 底部操作栏 ============ -->
      <div class="action-bar detail__bar">
        <div class="detail__bar-price">
          <p class="detail__bar-now">
            <span class="detail__bar-symbol">¥</span>
            <b class="num">{{ toNum(detail.price).toFixed(2) }}</b>
            <span class="detail__bar-unit">/人</span>
          </p>
          <span class="detail__bar-tip">含场地 · DM · 道具</span>
        </div>
        <van-button round plain class="detail__bar-btn" @click="router.push({ name: 'groups', query: { scriptId } })">
          加入拼局
        </van-button>
        <van-button round type="primary" class="detail__bar-btn" @click="goCreate(selectedSlot)">
          发起拼局
        </van-button>
      </div>
    </template>

    <ContactPanel v-model:open="contactOpen" mode="store" />
  </div>
</template>

<style scoped>
.detail {
  padding-bottom: var(--sp-4);
}

.detail__nav-title {
  font-size: var(--fs-md);
  max-width: 200px;
  display: inline-block;
}

/* ==================== 头部 ==================== */
.detail__hero {
  position: relative;
  padding: calc(var(--safe-top) + 46px) var(--page-x) var(--sp-4);
  overflow: hidden;
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
}

/* 背景：封面模糊平铺，制造影院海报的沉浸感 */
.detail__hero-bg {
  position: absolute;
  inset: 0;
  filter: blur(26px) saturate(1.15) brightness(0.42);
  transform: scale(1.25);
  opacity: 0.85;
  pointer-events: none;
}

.detail__hero::after {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(88% 58% at 18% -6%, rgba(168, 85, 247, 0.2) 0%, rgba(168, 85, 247, 0) 58%),
    var(--g-hero-veil);
  pointer-events: none;
}

.detail__hero-inner {
  position: relative;
  z-index: 1;
  display: flex;
  gap: var(--sp-4);
}

.detail__poster {
  box-shadow:
    0 10px 28px rgba(0, 0, 0, 0.55),
    inset 0 0 0 1px rgba(255, 255, 255, 0.12);
}

.detail__head {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding-top: 2px;
}

.detail__name {
  margin: 0;
  font-size: var(--fs-xl);
  font-weight: var(--fw-bold);
  line-height: var(--lh-tight);
  letter-spacing: 0.5px;
  color: var(--c-text-primary);
}

.detail__author {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.detail__sep {
  margin: 0 3px;
  opacity: 0.6;
}

.detail__rate {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
  color: var(--c-gold);
  font-size: var(--fs-xs);
}

.detail__rate b {
  font-size: var(--fs-md);
  font-weight: var(--fw-bold);
  font-variant-numeric: tabular-nums;
}

.detail__rate-count {
  color: var(--c-text-tertiary);
}

.detail__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 2px;
}

.detail__tag {
  padding: 2px 8px;
  border-radius: var(--r-tag);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--c-border);
  white-space: nowrap;
}

.detail__tag--cat {
  color: #e9d5ff;
  background: var(--c-brand-soft-2);
  border-color: var(--c-border-brand);
}

/* ==================== 参数条 ==================== */
.detail__body {
  display: flex;
  flex-direction: column;
  gap: var(--sp-4);
  padding: var(--sp-4) var(--page-x) 0;
}

.detail__specs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin: 0;
  padding: var(--sp-4) 0;
  list-style: none;
  border-radius: var(--r-lg);
  background: var(--c-bg-raised);
  border: 1px solid var(--c-border-subtle);
}

.detail__specs li {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
}

.detail__specs li + li {
  border-left: 1px solid var(--c-border-subtle);
}

.detail__spec-value {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
  letter-spacing: -0.2px;
  color: var(--c-text-primary);
  font-variant-numeric: tabular-nums;
}

.detail__spec-value i {
  margin-left: 1px;
  font-size: var(--fs-xs);
  font-weight: var(--fw-normal);
  font-style: normal;
  color: var(--c-text-tertiary);
}

.detail__spec-label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

/* 难度点 */
.detail__pips {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  height: 22px;
}

.detail__pip {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
}

.detail__pip.is-on {
  background: var(--g-brand);
}

/* ==================== 价格 ==================== */
.detail__price {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-bg-raised);
  border: 1px solid var(--c-border-subtle);
}

.detail__price-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.detail__price-now,
.detail__bar-now {
  display: flex;
  align-items: baseline;
  gap: 1px;
  margin: 0;
  color: var(--c-text-primary);
}

.detail__price-symbol,
.detail__bar-symbol {
  font-size: var(--fs-base);
  font-weight: var(--fw-medium);
  color: var(--c-text-secondary);
}

.detail__price-now b {
  font-size: var(--fs-3xl);
  font-weight: var(--fw-bold);
  letter-spacing: -1px;
  font-variant-numeric: tabular-nums;
}

.detail__price-unit,
.detail__bar-unit {
  margin-left: 2px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.detail__price-old {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  text-decoration: line-through;
}

.detail__benefits {
  display: flex;
  flex-direction: column;
  gap: 3px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.detail__benefits li {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.detail__benefits :deep(.van-icon) {
  color: var(--c-success);
}

/* 取消政策卡片 */
.detail__cancel-policy {
  margin-top: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
}
.cancel-policy__head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold, 600);
  color: var(--c-text-secondary);
}
.cancel-policy__head :deep(.van-icon) {
  color: var(--c-brand-hover);
}
.cancel-policy__body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: var(--sp-3);
  padding-left: 2px;
}
.cancel-policy__item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.cancel-policy__dot {
  flex-shrink: 0;
  width: 7px;
  height: 7px;
  margin-top: 6px;
  border-radius: 50%;
}
.cancel-policy__dot--free {
  background: var(--c-success);
  box-shadow: 0 0 6px var(--c-success);
}
.cancel-policy__dot--fee {
  background: var(--c-warning);
  box-shadow: 0 0 6px var(--c-warning);
}
.cancel-policy__text {
  font-size: var(--fs-xs);
  line-height: 1.6;
  color: var(--c-text-secondary);
}
.cancel-policy__text b {
  color: var(--c-text-primary);
  font-variant-numeric: tabular-nums;
}

/* ==================== 通用区块 ==================== */
.detail__section {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.detail__section--last {
  padding-bottom: var(--sp-2);
}

.detail__intro {
  margin: 0;
  font-size: var(--fs-base);
  line-height: var(--lh-loose);
  color: var(--c-text-secondary);
}

/* ==================== 日期 ==================== */
.detail__days {
  display: flex;
  gap: var(--sp-2);
  overflow-x: auto;
  padding-bottom: var(--sp-1);
  scrollbar-width: none;
}

.detail__days::-webkit-scrollbar {
  display: none;
}

.day-item {
  flex-shrink: 0;
  min-width: 54px;
  padding: 7px 10px;
  border-radius: var(--r-md);
  border: 1px solid var(--c-border-subtle);
  background: var(--c-bg-elevated);
  color: var(--c-text-secondary);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  cursor: pointer;
  transition: all var(--d-base) var(--ease-out);
}

.day-item.is-active {
  border-color: var(--c-border-brand);
  background: var(--c-brand-soft-2);
  color: #ede9fe;
}

.day-item__label {
  font-size: var(--fs-xs);
}

.day-item__date {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  font-variant-numeric: tabular-nums;
}

.day-item.is-active .day-item__date {
  color: #ddd6fe;
}

/* ==================== 时段 ==================== */
.detail__slots {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  margin: 0;
  padding: 0;
  list-style: none;
}

.slot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
  transition:
    border-color var(--d-fast) var(--ease-out),
    background var(--d-fast) var(--ease-out);
}

.slot:not(.is-disabled):active {
  border-color: var(--c-border-brand);
  background: var(--c-bg-raised);
}

.slot.is-disabled {
  opacity: 0.55;
}

.slot__main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.slot__name {
  margin: 0;
  font-size: var(--fs-base);
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
}

.slot__time {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  font-variant-numeric: tabular-nums;
}

.slot__reason {
  display: flex;
  align-items: center;
  gap: 3px;
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-warning);
}

.slot__left {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-success);
}

/* ==================== 剧评 ==================== */
.review {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  padding: var(--sp-3);
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
}

.review__head {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.review__who {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.review__name {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
}

.review__rate {
  display: flex;
}

/* ==================== 头部门店信息 ==================== */
.detail__store {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
  margin-top: 3px;
  padding: 8px 10px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  background: rgba(255, 255, 255, 0.04);
  color: inherit;
  font-family: inherit;
  text-align: left;
}

.detail__store-line {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.detail__store-key {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 11px;
  color: var(--c-text-tertiary);
}

.detail__store-key :deep(.van-icon) {
  color: var(--c-brand-hover);
}

.detail__store-val {
  flex: 1;
  min-width: 0;
  font-size: 11px;
  color: var(--c-text-secondary);
  line-height: 1.3;
}

.detail__store-arrow {
  flex: none;
  color: var(--c-text-tertiary);
}

/* ==================== 同款拼局入口 ==================== */
.detail__links {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.detail__link {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  border: 1px solid var(--c-border-subtle);
  background: var(--c-bg-elevated);
  color: var(--c-text-secondary);
  font-size: var(--fs-sm);
  cursor: pointer;
  text-align: left;
  transition: border-color var(--d-fast) var(--ease-out);
}

.detail__link:active {
  border-color: var(--c-border-brand);
}

.detail__link :deep(.van-icon:last-child) {
  margin-left: auto;
  color: var(--c-text-tertiary);
}

.detail__link :deep(.van-icon:first-child) {
  color: var(--c-brand-hover);
}

/* ==================== 底部栏 ==================== */
.detail__bar {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.detail__bar-price {
  display: flex;
  flex-direction: column;
  gap: 1px;
  flex-shrink: 0;
}

.detail__bar-now b {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  font-variant-numeric: tabular-nums;
}

.detail__bar-tip {
  font-size: 10px;
  color: var(--c-text-tertiary);
  white-space: nowrap;
}

.detail__bar-btn {
  flex: 1;
  min-width: 0;
}

/* ==================== 暗夜剧场 · 沉浸式详情精修 ==================== */
.detail.page--actionbar {
  padding-bottom: calc(108px + var(--safe-bottom));
}

.detail {
  background: var(--c-bg-base);
}

.detail__nav-title {
  max-width: 220px;
  letter-spacing: 0.8px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.55);
}

.detail__hero {
  padding: calc(var(--safe-top) + 68px) var(--sp-5) var(--sp-6);
  border-radius: 0 0 26px 26px;
  background: #101018;
}

.detail__hero-bg {
  filter: blur(34px) saturate(1.08) brightness(0.38);
  opacity: 0.58;
  transform: scale(1.35);
}

.detail__hero::after {
  background:
    radial-gradient(72% 46% at 16% -4%, rgba(139, 92, 246, 0.16) 0%, rgba(139, 92, 246, 0) 62%),
    linear-gradient(180deg, rgba(11, 12, 18, 0.2) 0%, rgba(11, 12, 18, 0.72) 58%, #0b0c12 100%);
}

.detail__hero-inner {
  align-items: center;
  gap: var(--sp-4);
}

.detail__poster {
  border-radius: 14px;
  box-shadow:
    0 18px 38px rgba(0, 0, 0, 0.5),
    0 0 0 1px rgba(255, 255, 255, 0.08);
}

.detail__head {
  gap: 7px;
  padding-top: 0;
}

.detail__serial {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  width: fit-content;
  padding: 3px 8px;
  border: 1px solid var(--c-border);
  border-radius: var(--r-full);
  color: var(--c-text-tertiary);
  background: rgba(21, 21, 31, 0.72);
  font-size: 9px;
  letter-spacing: 1px;
}

.detail__name {
  font-size: 24px;
  line-height: 1.28;
  letter-spacing: 0.8px;
  text-shadow: 0 3px 16px rgba(0, 0, 0, 0.45);
}

.detail__author {
  font-size: 10px;
  letter-spacing: 0.3px;
}

.detail__rate {
  gap: 5px;
  margin-top: 1px;
}

.detail__rate b {
  font-size: 18px;
}

.detail__rate-count {
  font-size: 10px;
}

.detail__tag {
  padding: 3px 8px;
  font-size: 10px;
  background: rgba(255, 255, 255, 0.05);
}

.detail__tag--cat {
  background: var(--c-brand-soft);
  border-color: var(--c-border-brand);
  color: #e4d5ff;
}

.detail__body {
  gap: 20px;
  padding: 20px var(--page-x) 0;
}

.detail__specs {
  padding: 18px 0;
  border-color: var(--c-border-subtle);
  border-radius: 18px;
  background:
    radial-gradient(84% 100% at 0% 0%, rgba(139, 92, 246, 0.07), transparent 62%),
    var(--c-bg-elevated);
}

.detail__spec-value {
  font-size: 20px;
}

.detail__spec-label {
  font-size: 10px;
  letter-spacing: 0.4px;
}

.detail__pip {
  width: 4px;
  height: 14px;
  border-radius: 2px;
  background: var(--c-w-a10);
}

.detail__pip.is-on {
  background: var(--g-brand);
}

.detail__price {
  padding: 18px;
  border-color: var(--c-border-subtle);
  border-radius: 18px;
  background: var(--c-bg-elevated);
}

.detail__price-now b {
  font-size: 32px;
  letter-spacing: -1.2px;
}

.detail__price-symbol {
  color: var(--c-brand-hover);
}

.detail__benefits {
  gap: 4px;
  text-align: right;
}

.detail__benefits li {
  justify-content: flex-end;
  gap: 5px;
  font-size: 10px;
}

.detail__section {
  gap: var(--sp-2);
}

.detail__intro {
  padding: 0 2px;
  line-height: 1.9;
  color: #b7b2c4;
}

.detail__days {
  gap: 8px;
  padding-right: 26px;
  -webkit-mask-image: linear-gradient(90deg, #000 0, #000 calc(100% - 30px), transparent 100%);
  mask-image: linear-gradient(90deg, #000 0, #000 calc(100% - 30px), transparent 100%);
}

.day-item {
  min-width: 58px;
  padding: 8px 11px;
  border-radius: 12px;
}

.day-item.is-active {
  border-color: var(--c-border-brand);
  background: var(--c-brand-soft);
}

.detail__slots {
  gap: 12px;
}

.slot {
  position: relative;
  min-height: 70px;
  padding: 13px 14px;
  border-color: var(--c-border-subtle);
  border-radius: 16px;
  cursor: pointer;
  transition:
    border-color var(--d-fast) var(--ease-out),
    background-color var(--d-fast) var(--ease-out),
    transform var(--d-fast) var(--ease-out);
}

.slot:not(.is-disabled):active {
  transform: scale(0.99);
  background: var(--c-bg-raised);
}

.slot.is-selected {
  border-color: var(--c-border-brand);
  background: linear-gradient(120deg, rgba(139, 92, 246, 0.13), rgba(217, 70, 239, 0.04));
}

.slot__name {
  font-size: 15px;
}

.slot__time {
  color: var(--c-text-secondary);
  font-size: 10px;
  letter-spacing: 0.4px;
}

.slot__left {
  font-size: 10px;
}

.slot__btn {
  min-width: 82px;
  height: 32px;
  border-radius: 9px;
  font-size: 11px;
}

.review {
  padding: 14px;
  border-color: var(--c-border-subtle);
  border-radius: 16px;
}

.review__name {
  font-size: 12px;
}

.detail__link {
  border-color: var(--c-border-subtle);
  border-radius: 16px;
  color: var(--c-text-primary);
  font-size: 13px;
}

.detail__bar {
  gap: 12px;
  padding: 12px var(--page-x) calc(12px + var(--safe-bottom));
  background: rgba(15, 14, 22, 0.96);
  border-top-color: var(--c-border-subtle);
  backdrop-filter: blur(18px);
}

.detail__bar-price {
  gap: 2px;
}

.detail__bar-now b {
  font-size: 22px;
  letter-spacing: -0.5px;
}

.detail__bar-symbol {
  color: var(--c-brand-hover);
  font-size: 14px;
  line-height: 1;
  transform: translateY(-1px);
}

.detail__bar-tip {
  color: var(--c-text-tertiary);
  font-size: 9px;
  letter-spacing: 0.3px;
}

.detail__bar-btn {
  height: 44px;
  padding-inline: 18px;
  border-radius: 11px;
  font-size: 13px;
}

@media (max-width: 359px) {
  .detail__hero {
    padding-inline: var(--sp-3);
  }

  .detail__poster {
    width: 112px !important;
    height: 149px !important;
  }

  .detail__name {
    font-size: 21px;
  }

  .detail__benefits {
    text-align: left;
  }

  .detail__benefits li {
    justify-content: flex-start;
  }
}
</style>
