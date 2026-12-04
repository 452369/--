<!-- 拼局详情：成员头像墙 + 倒计时 + 报名/退出 + 状态说明 -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { contactApi } from '@/api'
import type { ContactVO, GroupMemberVO } from '@/api/types'
import { useGroupStore } from '@/stores/group'
import { useUserStore } from '@/stores/user'
import { formatDateTime, formatMoney, toNum } from '@/utils/format'
import { confirm, redirectWithLoading, toastSuccess } from '@/utils/toast'
import { goBack } from '@/utils/navigation'
import { toAvatarItem, userNameOf } from '@/utils/user'

const route = useRoute()
const router = useRouter()
const groupStore = useGroupStore()
const userStore = useUserStore()

const groupId = computed(() => String(route.params.id ?? ''))
const acting = ref(false)
const contact = ref<ContactVO | null>(null)
const contactOpen = ref(false)

const detail = computed(() => groupStore.detail)
const need = computed(() => Math.max(1, toNum(detail.value?.needPlayers, 6)))
const current = computed(() => toNum(detail.value?.currentPlayers))
const paid = computed(() => toNum(detail.value?.paidPlayers))
/** 当前用户退款申请审核中：已让出名额，不允许再次加入 */
const refunding = computed(() => Boolean(detail.value?.refunding))
const paidPercent = computed(() => Math.min(100, Math.round((paid.value / need.value) * 100)))
const percent = computed(() => Math.min(100, Math.round((current.value / need.value) * 100)))
const remaining = computed(() => Math.max(0, need.value - current.value))
const isWaiting = computed(() => ['WAITING_FORMING', 'FORMING'].includes(String(detail.value?.status)))
/** 终态（已完成/已取消/已解散）：不可再退款 */
const isTerminalStatus = computed(() =>
  ['COMPLETED', 'CANCELLED', 'DISSOLVED'].includes(String(detail.value?.status))
)
// 以服务端实时的 joined 为准；仅在详情尚未加载时用本地缓存兜底，避免首帧闪烁。
// 不能长期用本地缓存：超时被踢/退款后服务端 joined=false，本地缓存却永远是 true。
const joined = computed(() => (detail.value ? Boolean(detail.value.joined) : groupStore.isJoined(groupId.value)))
const isInitiator = computed(
  () => Boolean(userStore.profile?.id) && Number(detail.value?.initiatorId) === Number(userStore.profile?.id),
)

const members = computed<GroupMemberVO[]>(() => detail.value?.members ?? [])
const myOrderId = computed(() => (detail.value as { myOrderId?: number | null } | null)?.myOrderId ?? null)
/** 我报名了但还没付钱 → 底部直接给支付入口 */
const myUnpaid = computed(() => {
  const me = userStore.profile?.id
  if (!me) return false
  const self = members.value.find((m) => Number(m.userId) === Number(me))
  return self?.status === 'RESERVED'
})
const payAmount = computed(() => toNum(detail.value?.pricePerPerson))
/** 我已支付 → 退出应走退款申请，而不是直接退出（后端也拒绝已支付直接退出） */
const myPaid = computed(() => {
  const me = userStore.profile?.id
  if (!me) return false
  const self = members.value.find((m) => Number(m.userId) === Number(me))
  return self?.status === 'PAID'
})

/** 点头像/海报 → 剧本详情 */
function goScriptDetail(): void {
  if (!detail.value?.scriptId) return
  void router.push({ name: 'script-detail', params: { id: String(detail.value.scriptId) } })
}

/** 已支付成员点退出 → 跳订单详情的退款申请流程 */
function goRefund(): void {
  if (!myOrderId.value) {
    void router.push({ name: 'orders', query: { status: 'PAID' } })
    return
  }
  void router.push({ name: 'order-detail', params: { id: String(myOrderId.value) } })
}

/** 成员头像墙：有真实成员用真实昵称与头像，否则按已报名人数生成占位 */
const memberList = computed(() => {
  if (members.value.length) return members.value
  return Array.from({ length: current.value }, (_, index) => ({
    nickname: index === 0 ? detail.value?.initiatorNickname || detail.value?.initiatorName || '发起人' : `玩家${index + 1}`,
    userId: index
  }))
})

const canJoin = computed(() => isWaiting.value && remaining.value > 0 && !joined.value && !refunding.value && !acting.value)
/** 非招募中的状态文案，避免已解散的局还显示报名/退出/进度 */
const closedText = computed(() => {
  switch (String(detail.value?.status)) {
    case 'DISSOLVED':
      return '拼局已解散'
    case 'CANCELLED':
      return '拼局已取消'
    case 'LOCKED':
      return '拼局已锁定'
    case 'COMPLETED':
      return '拼局已结束'
    default:
      return '当前状态不可报名'
  }
})

async function load(): Promise<void> {
  try {
    await groupStore.fetchDetail(groupId.value)
  } catch {
    /* 错误已统一提示 */
  }
  if (!contact.value) {
    contact.value = await contactApi.get().catch(() => null)
  }
}

function goPay(): void {
  if (!myOrderId.value) return
  void router.push({ name: 'order-pay', params: { id: String(myOrderId.value) } })
}

async function onJoin(): Promise<void> {
  if (!userStore.isLogin) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  // 先确认，避免误点直接占名额并生成订单
  const ok = await confirm({
    title: '加入拼局',
    message: '确定加入这场拼局吗？确认后将生成订单，请在 15 分钟内完成支付以锁定名额。',
    confirmText: '确认加入',
  })
  if (!ok) return
  acting.value = true
  try {
    const data = await groupStore.join(groupId.value)
    const orderId = (data as { myOrderId?: number | null } | null)?.myOrderId
    if (orderId) {
      // 报名即生成订单：加载圈过渡后直接进订单详情，用户可在此支付
      redirectWithLoading(router, { name: 'order-detail', params: { id: String(orderId) } }, '生成订单中…')
    } else {
      toastSuccess('报名成功，进度条已更新')
      await load()
    }
  } finally {
    acting.value = false
  }
}

async function onQuit(): Promise<void> {
  const ok = await confirm({ title: '退出拼局', message: '确定要退出这场拼局吗？名额将释放给其他玩家。', danger: true })
  if (!ok) return
  acting.value = true
  try {
    await groupStore.quit(groupId.value)
    toastSuccess('已退出拼局')
    await load()
  } finally {
    acting.value = false
  }
}

async function onCancel(): Promise<void> {
  const ok = await confirm({ title: '解散拼局', message: '解散后本场拼局将关闭，确定继续吗？', danger: true })
  if (!ok) return
  acting.value = true
  try {
    await groupStore.cancel(groupId.value, '发起人主动解散')
    toastSuccess('拼局已解散')
    goBack(router, { name: 'groups' })
  } finally {
    acting.value = false
  }
}

async function onFullCar(): Promise<void> {
  const ok = await confirm({ title: '转整车预约', message: '将按整车预约下单，未成团时也可开台，确定转换吗？' })
  if (!ok) return
  acting.value = true
  try {
    await groupStore.fullCar(groupId.value)
    toastSuccess('已转为整车预约')
    await load()
  } finally {
    acting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="group-detail page page--actionbar">
    <NavBar transparent :border="false" :placeholder="false" title="">
      <template #title>
        <span class="group-detail__nav-title serif ellipsis">{{ detail?.scriptName || '拼局详情' }}</span>
      </template>
    </NavBar>

    <SkeletonList v-if="groupStore.detailLoading && !detail" :count="2" variant="card" />
    <ErrorState v-else-if="!detail" message="拼局不存在或已解散" @retry="load" />

    <template v-else>
      <header class="group-detail__hero">
        <div class="group-detail__hero-bg">
          <ScriptCover
            :id="detail.scriptId"
            :name="detail.scriptName"
            :category="detail.category"
            :src="detail.scriptCover"
            width="100%"
            height="100%"
            radius="0"
            :show-category="false"
            :show-watermark="false"
            size="lg"
          />
        </div>
        <div class="group-detail__hero-inner">
          <ScriptCover
            class="group-detail__poster is-clickable"
            :id="detail.scriptId"
            :name="detail.scriptName"
            :category="detail.category"
            :src="detail.scriptCover"
            :width="132"
            size="lg"
            radius="14px"
            fit="contain"
            @click="goScriptDetail"
          />
          <div class="group-detail__head">
            <span class="group-detail__serial num">拼局档案 · NO. {{ String(detail.id).padStart(3, '0') }}</span>
            <div class="row--between">
              <h1 class="group-detail__name serif">{{ detail.scriptName || '拼局 #' + detail.id }}</h1>
              <StatusTag kind="group" :value="detail.status" dot size="md" />
            </div>
            <p class="group-detail__author">
              发起人 {{ detail.initiatorNickname || detail.initiatorName || '神秘玩家' }}
              <span class="group-detail__sep">·</span>
              {{ need }} 人本
            </p>
            <div class="group-detail__rate">
              <van-icon name="star" size="13" />
              <b class="num">{{ formatMoney(detail.pricePerPerson) }}</b>
              <span class="num group-detail__rate-count">/ 人</span>
            </div>
            <div class="group-detail__tags">
              <span v-if="detail.categoryLabel" class="group-detail__tag group-detail__tag--cat">{{ detail.categoryLabel }}</span>
              <span v-if="detail.scriptDuration" class="group-detail__tag">约 {{ Math.round(detail.scriptDuration / 60) }} 小时</span>
              <span class="group-detail__tag">{{ current }}/{{ need }} 已报名</span>
            </div>

            <button v-if="contact" class="group-detail__store" type="button" @click="contactOpen = true">
              <span class="group-detail__store-line">
                <span class="group-detail__store-key"><van-icon name="location-o" size="12" />地址</span>
                <span class="group-detail__store-val ellipsis">{{ contact.storeAddress }}</span>
              </span>
              <span class="group-detail__store-line">
                <span class="group-detail__store-key"><van-icon name="phone-o" size="12" />电话</span>
                <span class="group-detail__store-val num">{{ contact.storePhone }}</span>
                <van-icon class="group-detail__store-arrow" name="arrow" size="11" />
              </span>
            </button>
          </div>
        </div>

      </header>

      <div class="group-detail__body">
        <!-- 报名进度 + 倒计时：紧贴在头部下方，避免被海报遮罩盖住 -->
        <section class="card group-detail__status-card">
          <div v-if="isWaiting" class="group-detail__progress">
            <div class="group-detail__progress-head">
              <span>已报名 <b class="num">{{ current }}</b> / {{ need }} 人 · 已付 <b class="num">{{ paid }}</b> 人</span>
              <span class="num">{{ paidPercent }}%</span>
            </div>
            <div class="group-detail__bar" role="progressbar" :aria-valuenow="percent" aria-valuemin="0" aria-valuemax="100">
              <span class="group-detail__bar-inner" :style="{ width: paidPercent + '%' }" />
            </div>
            <p class="group-detail__remain">
              {{ remaining > 0 ? '还差 ' + remaining + ' 人成团' : '人数已满，等待全员支付后锁局' }}
            </p>
          </div>
          <div class="group-detail__countdown">
            <CountDown v-if="isWaiting" :target="detail.deadlineAt" prefix="距报名截止" boxed />
            <span v-else-if="['DISSOLVED', 'CANCELLED'].includes(String(detail.status))" class="text-secondary">
              {{ closedText }} · 报名通道已关闭
            </span>
            <span v-else class="text-secondary">开团时间 {{ formatDateTime(detail.startTime) }}</span>
          </div>
        </section>

        <!-- 成员头像墙 -->
        <section class="card">
          <SectionTitle title="已报名玩家" :subtitle="current + '/' + need" :arrow="false" />
          <div class="group-detail__wall">
            <div v-for="(m, index) in memberList" :key="index" class="wall-item">
              <AvatarStack :users="[toAvatarItem(m as any)]" :size="40" />
              <span class="wall-item__name ellipsis">{{ userNameOf(m as any) }}</span>
              <span v-if="index === 0" class="wall-item__role">发起人</span>
            </div>
            <div v-for="slot in (isWaiting ? Math.min(remaining, 6) : 0)" :key="'empty-' + slot" class="wall-item is-empty">
              <span class="wall-item__empty">
                <van-icon name="plus" size="16" />
              </span>
              <span class="wall-item__name">待加入</span>
            </div>
          </div>
        </section>

        <!-- 场次信息 -->
        <section class="card group-detail__info">
          <SectionTitle title="场次信息" :arrow="false" />
          <div class="info-row">
            <span>开局日期</span>
            <span class="num">{{ detail.groupDate || '--' }}</span>
          </div>
          <div class="info-row">
            <span>时段</span>
            <span>{{ detail.timeSlotName || '--' }} {{ (detail.startTime || '').slice(11, 16) }}-{{ (detail.endTime || '').slice(11, 16) }}</span>
          </div>
          <div class="info-row">
            <span>房间</span>
            <span>{{ detail.roomName || '开班前分配' }}</span>          </div>
          <div class="info-row">
            <span>单人价格</span>
            <span class="num text-accent">{{ formatMoney(detail.pricePerPerson) }}</span>
          </div>
          <div class="info-row">
            <span>发起人</span>
            <span>{{ detail.initiatorNickname || detail.initiatorName || '神秘玩家' }}</span>
          </div>
          <div v-if="detail.remark" class="info-row">
            <span>备注</span>
            <span class="group-detail__remark">{{ detail.remark }}</span>
          </div>
        </section>

        <!-- 状态说明 -->
        <section class="card group-detail__tips">
          <SectionTitle title="拼局规则" :arrow="false" />
          <ul>
            <li>· 报名即生成订单，请在 15 分钟内完成支付，超时名额自动释放</li>
            <li>· 满员后系统自动锁局并生成场次，DM 由门店安排</li>
            <li>· 开场前 24 小时可免费退出，之后退出将产生违约金</li>
            <li>· 未成团时可按门店配置转为整车预约</li>
          </ul>
        </section>
      </div>

      <div class="action-bar">
        <template v-if="isWaiting">
          <van-button v-if="myUnpaid && myOrderId" round type="primary" block @click="goPay">
            去支付 {{ formatMoney(payAmount) }}
          </van-button>
          <van-button v-else-if="refunding" round plain block disabled>退款审核中，已让出名额</van-button>
          <van-button v-else-if="canJoin" round type="primary" block :loading="acting" @click="onJoin">加入拼局</van-button>
          <van-button v-else-if="myPaid && myOrderId" round plain block @click="goRefund">申请退款</van-button>
          <van-button v-else-if="joined" round plain block :loading="acting" @click="onQuit">退出拼局</van-button>
          <van-button v-else round plain block disabled>{{ remaining > 0 ? '当前状态不可报名' : '名额已满' }}</van-button>

          <template v-if="isInitiator">
            <van-button v-if="remaining > 0" round plain class="group-detail__cancel" @click="onFullCar">
              转整车
            </van-button>
            <van-button round plain class="group-detail__cancel" @click="onCancel">解散</van-button>
          </template>
        </template>
        <!-- 已锁定/已完成等非招募状态：已支付成员仍可申请退款（场次未开场） -->
        <van-button
          v-else-if="myPaid && myOrderId && !isTerminalStatus"
          round
          plain
          block
          @click="goRefund"
        >
          申请退款
        </van-button>
        <van-button v-else round plain block disabled>{{ closedText }}</van-button>
      </div>
    </template>

    <ContactPanel v-model:open="contactOpen" mode="store" />
  </div>
</template>

<style scoped>
.group-detail__nav-title {
  font-size: var(--fs-md);
  max-width: 200px;
  display: inline-block;
}

/* 头部：与剧本详情一致的影院海报风格 */
.group-detail__hero {
  position: relative;
  padding: calc(var(--safe-top) + 46px) var(--page-x) var(--sp-4);
  overflow: hidden;
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
}
.group-detail__hero-bg {
  position: absolute;
  inset: 0;
  filter: blur(26px) saturate(1.15) brightness(0.42);
  transform: scale(1.25);
  opacity: 0.85;
  pointer-events: none;
}
.group-detail__hero::after {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(88% 58% at 18% -6%, rgba(168, 85, 247, 0.2) 0%, rgba(168, 85, 247, 0) 58%),
    var(--g-hero-veil);
  pointer-events: none;
}
.group-detail__hero-inner {
  position: relative;
  z-index: 1;
  display: flex;
  gap: var(--sp-4);
}
.group-detail__poster {
  box-shadow:
    0 10px 28px rgba(0, 0, 0, 0.55),
    inset 0 0 0 1px rgba(255, 255, 255, 0.12);
}
.group-detail__poster.is-clickable {
  cursor: pointer;
}
.group-detail__head {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding-top: 2px;
}
.group-detail__serial {
  align-self: flex-start;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}
.group-detail__name {
  margin: 0;
  font-size: var(--fs-xl);
  font-weight: var(--fw-bold);
  line-height: var(--lh-tight);
  letter-spacing: 0.5px;
  color: var(--c-text-primary);
}
.group-detail__author {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}
.group-detail__sep {
  margin: 0 3px;
  opacity: 0.6;
}
.group-detail__rate {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
  color: var(--c-gold);
  font-size: var(--fs-xs);
}
.group-detail__rate b {
  font-size: var(--fs-md);
  font-weight: var(--fw-bold);
  font-variant-numeric: tabular-nums;
}
.group-detail__rate-count {
  color: var(--c-text-tertiary);
}
.group-detail__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 2px;
}
.group-detail__tag {
  padding: 2px 8px;
  border-radius: var(--r-tag);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--c-border);
  white-space: nowrap;
}
.group-detail__tag--cat {
  color: #e9d5ff;
  background: var(--c-brand-soft-2);
  border-color: var(--c-border-brand);
}

/* 联系门店条（与剧本详情一致） */
.group-detail__store {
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
.group-detail__store-line {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.group-detail__store-key {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 11px;
  color: var(--c-text-tertiary);
}
.group-detail__store-val {
  flex: 1;
  min-width: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}
.group-detail__store-arrow {
  color: var(--c-text-tertiary);
}

.group-detail__status-card {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.group-detail__progress {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.group-detail__progress-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.group-detail__progress-head b {
  color: var(--c-brand-hover);
  font-size: var(--fs-md);
}

.group-detail__bar {
  height: 8px;
  border-radius: var(--r-full);
  background: var(--c-w-a08);
  overflow: hidden;
}

.group-detail__bar-inner {
  display: block;
  height: 100%;
  border-radius: var(--r-full);
  background: var(--g-brand);
  box-shadow: 0 0 12px var(--c-brand-a60);
  transition: width var(--d-slow) var(--ease-spring);
}

.group-detail__remain {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.group-detail__countdown {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-sm);
}

.group-detail__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.group-detail__wall {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-3) var(--sp-2);
}

.wall-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.wall-item__name {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  max-width: 100%;
}

.wall-item__role {
  font-size: 10px;
  padding: 0 5px;
  border-radius: var(--r-full);
  background: var(--c-gold-soft);
  color: var(--c-gold);
}

.wall-item__empty {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 1px dashed var(--c-border-strong);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--c-text-tertiary);
}

.wall-item.is-empty .wall-item__name {
  color: var(--c-text-tertiary);
}

.group-detail__info {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.info-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-4);
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
}

.info-row span:first-child {
  color: var(--c-text-secondary);
  flex-shrink: 0;
}

.group-detail__remark {
  text-align: right;
  color: var(--c-text-secondary);
}

.group-detail__tips ul {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
}

.group-detail__cancel {
  flex-shrink: 0;
  width: 84px;
}
</style>
