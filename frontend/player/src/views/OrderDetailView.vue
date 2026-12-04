<!-- 订单详情：仿美团团购订单结构（状态条 → 商品卡 → 入场券 → 订单信息 → 金额明细） -->
<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi } from '@/api'
import type { OrderVO, PaymentRecordVO, RefundEstimateVO, RefundRequestVO } from '@/api/types'
import { useOrderStore } from '@/stores/order'
import { useGroupStore } from '@/stores/group'
import { useUserStore } from '@/stores/user'
import { formatDateTime, formatMoney, remainText, toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { confirm, toastError, toastSuccess } from '@/utils/toast'
import ContactPanel from '@/components/ContactPanel.vue'

const route = useRoute()
const router = useRouter()
const orderStore = useOrderStore()
const groupStore = useGroupStore()
const userStore = useUserStore()

const orderId = computed(() => String(route.params.id ?? ''))
const payments = ref<PaymentRecordVO[]>([])
const acting = ref(false)
const qrSvg = ref('')
const billOpen = ref(false)
const contactOpen = ref(false)

const detail = computed(() => orderStore.detail)
const breakdown = computed(() => orderStore.breakdown)

/** 每秒递增的时间戳：驱动待支付状态条的剩余支付时间实时刷新 */
const now = ref(Date.now())
let tickTimer: ReturnType<typeof setInterval> | undefined
onMounted(() => {
  tickTimer = setInterval(() => { now.value = Date.now() }, 1000)
})
onUnmounted(() => {
  if (tickTimer) clearInterval(tickTimer)
})

/** 已支付/已完成且有核销码才展示入场凭证 */
const showTicket = computed(
  () => Boolean(detail.value?.checkinCode) && ['PAID', 'COMPLETED'].includes(String(detail.value?.status)),
)

const orderNo = computed(() => detail.value?.orderNo || String(detail.value?.id ?? ''))
const scriptName = computed(() => detail.value?.scriptName || `剧本 #${detail.value?.scriptId ?? ''}`)
const typeLabel = computed(() => {
  const t = detail.value?.orderType
  return t === 'FULL_CAR' ? '整车预约' : t === 'WALK_IN' ? '到店散客' : '拼局'
})
const paidAmount = computed(() => toNum(detail.value?.paidAmount))
const discount = computed(
  () =>
    toNum(breakdown.value.totalAmount) -
    toNum(breakdown.value.payAmount),
)
const checkedIn = computed(() => Boolean(detail.value?.checkedInAt))

const statusMeta = computed(() => {
  const status = String(detail.value?.status ?? '')
  const remain = detail.value?.expireAt ? remainText(detail.value.expireAt, now.value) : ''
  switch (status) {
    case 'PENDING_PAY':
      return { title: '待支付', desc: remain || '请在倒计时结束前完成支付' }
    case 'REFUNDING': {
      const hours = refundPending.value?.reviewHours ?? 48
      const fee = toNum(refundPending.value?.fee)
      const amount = toNum(refundPending.value?.amount)
      const feeTip = fee > 0 ? `（违约金 ${formatMoney(fee)}，预计实退 ${formatMoney(amount)}）` : `（预计全额退款 ${formatMoney(amount || detail.value?.paidAmount)}）`
      return { title: '退款中', desc: `退款申请已提交，预计 ${hours} 小时内处理 ${feeTip}` }
    }
    case 'PAID':
      if (refundPending.value?.status === 'PENDING') {
        return { title: '退款审核中', desc: '你的退款申请已提交，等待门店审核处理' }
      }
      return checkedIn.value
        ? { title: '已入场', desc: '祝你体验愉快，结束后欢迎评价' }
        : { title: '待使用', desc: '到店出示入场码即可，开场前 24 小时可申请退款' }
    case 'COMPLETED':
      return { title: '已完成', desc: '本场已结束，欢迎写下你的体验' }
    case 'CANCELLED':
      return { title: '已取消', desc: detail.value?.cancelReason || '订单已取消，名额已释放' }
    case 'REFUNDED':
      return { title: '已退款', desc: '款项已原路退回，到账时间以支付渠道为准' }
    default:
      return { title: '订单详情', desc: '' }
  }
})

async function load(): Promise<void> {
  try {
    await orderStore.fetchDetail(orderId.value)
    // 同步退款申请状态：详情页按钮据此显示「审核中/撤回申请」
    refundPending.value = await orderApi.pendingRefund(orderId.value).catch(() => null)
    // 拼局订单：按订单实时状态校准本地「已加入」缓存。
    // REFUNDING 已让出名额（与后端 GroupRefundSeatService 口径一致），同样视为未加入。
    const gid = detail.value?.groupId
    if (gid) {
      if (detail.value?.status === 'PAID') groupStore.markJoined(gid)
      else groupStore.unmarkJoined(gid)
    }
    payments.value = asList<PaymentRecordVO>(await orderApi.payments(orderId.value).catch(() => []))
    if (showTicket.value) {
      qrSvg.value = await orderApi.qrcode(orderId.value).catch(() => '')
    }
  } catch {
    /* 统一提示 */
  }
}

async function copyText(text: string, tip = '已复制'): Promise<void> {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text)
    } else {
      const el = document.createElement('textarea')
      el.value = text
      el.style.position = 'fixed'
      el.style.opacity = '0'
      document.body.appendChild(el)
      el.select()
      document.execCommand('copy')
      document.body.removeChild(el)
    }
    toastSuccess(tip)
  } catch {
    toastError('复制失败，请手动选择')
  }
}

function goScript(): void {
  if (!detail.value?.scriptId) return
  void router.push({ name: 'script-detail', params: { id: String(detail.value.scriptId) } })
}

async function onCancel(): Promise<void> {
  const ok = await confirm({ title: '取消订单', message: '取消后名额将被释放，确定吗？', danger: true })
  if (!ok) return
  acting.value = true
  try {
    await orderStore.cancel(orderId.value, '用户主动取消')
    // 拼局订单取消后清本地「已加入」标记，首页/列表不再误显示已加入
    if (detail.value?.groupId) groupStore.unmarkJoined(detail.value.groupId)
    toastSuccess('订单已取消')
    await load()
  } finally {
    acting.value = false
  }
}

/** 退款申请弹窗 */
const refundOpen = ref(false)
const refundReason = ref('')
const refundPending = ref<RefundRequestVO | null>(null)
const refundReasons = ['临时有事，无法到场', '时间冲突，另有安排', '身体不适', '其他原因']

/** 退款试算：由后端按 sys_config 实时计算，与门店审核口径完全一致 */
const refundEstimate = ref<RefundEstimateVO | null>(null)

async function openRefund(): Promise<void> {
  if (!userStore.isLogin) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  refundReason.value = ''
  refundEstimate.value = null
  try {
    const [pending, estimate] = await Promise.all([
      orderApi.pendingRefund(orderId.value),
      orderApi.estimateRefund(orderId.value),
    ])
    refundPending.value = pending
    refundEstimate.value = estimate
  } catch {
    refundPending.value = null
  }
  refundOpen.value = true
}

/** 提交退款申请（不再直接退款，由门店审核） */
async function submitRefund(): Promise<void> {
  if (!refundReason.value) {
    toastError('请选择退款原因')
    return
  }
  const est = refundEstimate.value
  const actual = est ? formatMoney(est.actualRefund) : ''
  const feeTip = est && toNum(est.fee) > 0 ? `，其中扣除违约金 ${formatMoney(est.fee)}` : ''
  // 拼局订单：申请退款即视为退出拼局，名额立即释放给别人，审核期间不可再次加入
  const groupTip = detail.value?.groupId
    ? '该订单属于拼局，提交后你将立即退出当前拼局并释放名额给其他玩家；审核期间不可再次加入该局。'
    : ''
  const ok = await confirm({
    title: '确认退款申请',
    message: `确认提交退款申请吗？预计实退 ${actual}${feeTip}。提交后需门店审核，审核通过才会退款。${groupTip}`,
    confirmText: '确认提交',
  })
  if (!ok) return
  acting.value = true
  try {
    await orderApi.applyRefund(orderId.value, refundReason.value)
    refundOpen.value = false
    toastSuccess('退款申请已提交，请等待门店审核')
    await load()
  } finally {
    acting.value = false
  }
}

/** 撤回待审申请 */
async function withdrawRefund(): Promise<void> {
  if (!refundPending.value) return
  const ok = await confirm({ title: '撤回申请', message: '确定撤回本次退款申请吗？' })
  if (!ok) return
  acting.value = true
  try {
    await orderApi.cancelRefund(refundPending.value.id)
    refundPending.value = null
    toastSuccess('已撤回退款申请')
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
  <div class="order-detail page page--actionbar">
    <NavBar title="订单详情" />

    <SkeletonList v-if="orderStore.detailLoading && !detail" :count="3" variant="card" />
    <ErrorState v-else-if="!detail" message="订单不存在" @retry="load" />

    <template v-else>
      <div class="od-wrap">
        <!-- 状态条 -->
        <section class="od-status">
          <div class="od-status__text">
            <h2 class="od-status__title">{{ statusMeta.title }}</h2>
            <p class="od-status__desc">{{ statusMeta.desc }}</p>
          </div>
        </section>

        <!-- 商品卡 -->
        <section class="card od-goods">
          <div class="od-goods__main">
            <CoverPlaceholder
              :name="detail.scriptName"
              :src="detail.scriptCover"
              :width="86"
              :height="110"
              class="od-goods__cover"
            />
            <div class="od-goods__info">
              <p class="od-goods__title">{{ scriptName }}</p>
              <p class="od-goods__meta">{{ typeLabel }} · {{ detail.playerCount }} 人</p>
              <p class="od-goods__meta num">开场 {{ formatDateTime(detail.sessionStartTime || detail.createdAt) }}</p>
              <div class="od-goods__price">
                <span class="od-goods__amount num">{{ formatMoney(detail.payAmount) }}</span>
                <span v-if="paidAmount > 0 && paidAmount !== toNum(detail.payAmount)" class="od-goods__paid">
                  实付 {{ formatMoney(paidAmount) }}
                </span>
              </div>
            </div>
          </div>
          <div class="od-goods__foot">
            <button class="od-link" type="button" @click="copyText(orderNo, '订单号已复制')">
              订单号 {{ orderNo }}
            </button>
            <button class="od-link od-link--brand" type="button" @click="goScript">查看剧本</button>
          </div>
        </section>

        <!-- 入场券 -->
        <section v-if="showTicket" class="od-ticket">
          <div class="od-ticket__main">
            <p class="od-ticket__label">{{ checkedIn ? '已核销 · 入场码' : '入场码' }}</p>
            <p class="od-ticket__code num">{{ detail.checkinCode }}</p>
            <p class="od-ticket__tip">
              {{ checkedIn ? `已于 ${formatDateTime(detail.checkedInAt)} 核销` : '到店向店员出示此码' }}
            </p>
            <p class="od-ticket__scene num">
              {{ formatDateTime(detail.sessionStartTime || detail.createdAt) }} · {{ detail.playerCount }} 人
            </p>
          </div>
          <div class="od-ticket__qr" v-html="qrSvg" />
          <span class="od-ticket__notch od-ticket__notch--top" />
          <span class="od-ticket__notch od-ticket__notch--bottom" />
        </section>

        <!-- 订单信息 -->
        <section class="card od-info">
          <h3 class="od-section__head">订单信息</h3>
          <div class="od-row">
            <span class="od-row__k">订单号</span>
            <span class="od-row__v num">
              {{ orderNo }}
              <button class="od-copy" type="button" @click="copyText(orderNo, '订单号已复制')">复制</button>
            </span>
          </div>
          <div class="od-row">
            <span class="od-row__k">下单时间</span>
            <span class="od-row__v num">{{ formatDateTime(detail.createdAt) }}</span>
          </div>
          <div v-if="detail.payType" class="od-row">
            <span class="od-row__k">支付方式</span>
            <span class="od-row__v"><StatusTag kind="payType" :value="detail.payType" /></span>
          </div>
          <div v-if="detail.payTime" class="od-row">
            <span class="od-row__k">支付时间</span>
            <span class="od-row__v num">{{ formatDateTime(detail.payTime) }}</span>
          </div>
          <div class="od-row">
            <span class="od-row__k">联系人</span>
            <span class="od-row__v">{{ detail.contactName || '--' }} {{ detail.contactPhone || '' }}</span>
          </div>
          <div v-if="detail.remark" class="od-row">
            <span class="od-row__k">备注</span>
            <span class="od-row__v od-row__v--muted">{{ detail.remark }}</span>
          </div>
        </section>

        <!-- 金额明细 -->
        <section class="card od-bill">
          <button class="od-bill__head" type="button" @click="billOpen = !billOpen">
            <span class="od-section__head od-section__head--inline">金额明细</span>
            <span class="od-bill__sum num">{{ formatMoney(detail.payAmount) }}</span>
            <van-icon :name="billOpen ? 'arrow-up' : 'arrow-down'" class="od-bill__arrow" />
          </button>
          <p v-if="!billOpen" class="od-bill__hint">
            {{ detail.playerCount }} 人 · {{ discount > 0 ? `已优惠 ${formatMoney(discount)}` : '无其他优惠' }}
          </p>
          <div v-show="billOpen" class="od-bill__body">
            <div class="od-row">
              <span class="od-row__k">剧本原价（{{ detail.playerCount }} 人）</span>
              <span class="od-row__v num">{{ formatMoney(breakdown.totalAmount) }}</span>
            </div>
            <div v-if="breakdown.levelDiscount > 0" class="od-row">
              <span class="od-row__k">会员等级折扣</span>
              <span class="od-row__v od-row__v--discount num">-{{ formatMoney(breakdown.levelDiscount) }}</span>
            </div>
            <div v-if="breakdown.couponAmount > 0" class="od-row">
              <span class="od-row__k">优惠券抵扣</span>
              <span class="od-row__v od-row__v--discount num">-{{ formatMoney(breakdown.couponAmount) }}</span>
            </div>
            <div v-if="breakdown.pointsDeduct > 0" class="od-row">
              <span class="od-row__k">积分抵扣（{{ detail.pointsUsed ?? 0 }} 分）</span>
              <span class="od-row__v od-row__v--discount num">-{{ formatMoney(breakdown.pointsDeduct) }}</span>
            </div>
            <div class="od-row od-row--total">
              <span class="od-row__k">应付金额</span>
              <span class="od-row__v num">{{ formatMoney(breakdown.payAmount) }}</span>
            </div>
            <div v-if="paidAmount > 0" class="od-row">
              <span class="od-row__k">实付金额</span>
              <span class="od-row__v num">{{ formatMoney(paidAmount) }}</span>
            </div>
            <div v-if="toNum(detail.refundAmount) > 0" class="od-row">
              <span class="od-row__k">已退款</span>
              <span class="od-row__v od-row__v--discount num">{{ formatMoney(detail.refundAmount) }}</span>
            </div>
          </div>
        </section>

        <!-- 支付流水 -->
        <section v-if="payments.length" class="card od-flows">
          <h3 class="od-section__head">支付流水</h3>
          <div v-for="item in payments" :key="item.id" class="od-flow">
            <div>
              <p class="od-flow__no num">{{ item.paymentNo || item.id }}</p>
              <p class="od-flow__time num">{{ formatDateTime(item.createdAt) }}</p>
            </div>
            <span class="od-flow__amount num">{{ formatMoney(item.amount) }}</span>
          </div>
        </section>

        <p class="od-foot-tip">如有疑问可联系门店，我们会尽快回复</p>
      </div>

      <div class="action-bar">
        <template v-if="detail.status === 'PENDING_PAY'">
          <van-button round plain class="od-btn" :loading="acting" @click="onCancel">取消订单</van-button>
          <van-button
            round
            type="primary"
            class="od-btn"
            @click="router.push({ name: 'order-pay', params: { id: orderId } })"
          >
            去支付
          </van-button>
        </template>
        <template v-else-if="detail.status === 'REFUNDING'">
          <van-button round plain class="od-btn" :loading="acting" @click="withdrawRefund">
            撤回退款申请
          </van-button>
          <van-button
            round
            type="primary"
            class="od-btn od-btn--accent"
            @click="contactOpen = true"
          >
            联系门店
          </van-button>
        </template>
        <template v-else-if="detail.status === 'PAID'">
          <van-button round plain class="od-btn" :loading="acting" @click="openRefund">
            {{ refundPending?.status === 'REJECTED' ? '重新申请退款' : '申请退款' }}
          </van-button>
          <van-button
            round
            type="primary"
            class="od-btn od-btn--accent"
            @click="contactOpen = true"
          >
            联系门店
          </van-button>
        </template>
        <template v-else-if="detail.status === 'COMPLETED'">
          <van-button
            round
            plain
            class="od-btn"
            @click="router.push({ name: 'review-create', query: { orderId } })"
          >
            写评价
          </van-button>
          <van-button round type="primary" class="od-btn" @click="router.push({ name: 'scripts' })">
            再约一场
          </van-button>
        </template>
        <van-button v-else round plain block class="od-btn" @click="router.push({ name: 'orders' })">
          返回订单列表
        </van-button>
      </div>
    </template>

    <ContactPanel v-model:open="contactOpen" mode="store" />

    <!-- 退款申请弹窗：先展示规则与预估金额，确认后提交给门店审核 -->
    <van-popup v-model:show="refundOpen" position="bottom" round :style="{ maxHeight: '80%' }">
      <div class="refund-sheet">
        <h3 class="refund-sheet__title serif">申请退款</h3>
        <div class="refund-sheet__info">
          <p>{{ detail?.scriptName || '剧本' }} · 实付 {{ formatMoney(detail?.paidAmount) }}</p>
          <template v-if="refundEstimate">
            <p v-if="refundEstimate.chargeFee" class="refund-sheet__rule refund-sheet__rule--warn">
              距开场不足 {{ refundEstimate.freeHours }} 小时，需收取违约金（{{ Math.round(toNum(refundEstimate.feeRate) * 100) }}%）
            </p>
            <p v-else class="refund-sheet__rule">
              距开场超过 {{ refundEstimate.freeHours }} 小时，免违约金
            </p>
            <div class="refund-sheet__calc">
              <span>可退金额 {{ formatMoney(refundEstimate.refundable) }}</span>
              <span v-if="refundEstimate.chargeFee" class="refund-sheet__fee">− 违约金 {{ formatMoney(refundEstimate.fee) }}</span>
              <strong>预计实退 {{ formatMoney(refundEstimate.actualRefund) }}</strong>
            </div>
          </template>
          <p v-else class="refund-sheet__rule">场次已开场或不可退，请联系门店处理</p>
        </div>
        <p class="refund-sheet__label">退款原因</p>
        <van-radio-group v-model="refundReason" class="refund-sheet__reasons">
          <van-radio v-for="r in refundReasons" :key="r" :name="r">{{ r }}</van-radio>
        </van-radio-group>
        <p class="refund-sheet__hint">提交后需门店审核，审核通过才会退款；拼局订单提交后将立即退出当前拼局并释放名额。</p>
        <p v-if="detail?.groupId" class="refund-sheet__hint refund-sheet__hint--warn">
          <van-icon name="info-o" size="12" />
          如果你是该拼局的发起人：退款成功后将自动把发起人转让给其他成员（优先已支付者）；若无人接手，拼局将解散。
        </p>
        <div class="refund-sheet__actions">
          <van-button round plain block @click="refundOpen = false">取消</van-button>
          <van-button round type="primary" block :loading="acting" @click="submitRefund">提交申请</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.od-wrap {
  padding: var(--sp-3) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

/* ---------- 状态条 ---------- */
.od-status {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-2) var(--sp-1);
}

.od-status__title {
  font-size: 22px;
  font-weight: var(--fw-bold);
  letter-spacing: 0.5px;
  line-height: 1.2;
}

.od-status__desc {
  margin-top: 6px;
  font-size: var(--fs-xs);
  line-height: 1.5;
  color: var(--c-text-tertiary);
}

/* ---------- 商品卡 ---------- */
.od-goods {
  padding: var(--sp-3) var(--sp-3) 0;
}

.od-goods__main {
  display: flex;
  gap: var(--sp-3);
}

.od-goods__cover {
  flex: none;
  border-radius: var(--r-md);
  overflow: hidden;
}

.od-goods__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.od-goods__title {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  line-height: 1.35;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.od-goods__meta {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.od-goods__price {
  margin-top: auto;
  display: flex;
  align-items: baseline;
  gap: var(--sp-2);
}

.od-goods__amount {
  font-size: 22px;
  font-weight: var(--fw-bold);
  color: var(--c-accent);
  letter-spacing: -0.5px;
}

.od-goods__paid {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.od-goods__foot {
  margin-top: var(--sp-3);
  padding: var(--sp-2) 0;
  border-top: 1px dashed var(--c-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
}

.od-link {
  padding: 0;
  border: 0;
  background: none;
  font-family: inherit;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  max-width: 70%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.od-link--brand {
  color: var(--c-brand);
  font-weight: var(--fw-medium);
  flex: none;
}

/* ---------- 入场券 ---------- */
.od-ticket {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: var(--sp-4);
  border-radius: var(--r-lg);
  background: linear-gradient(135deg, rgba(168, 85, 247, 0.18), rgba(217, 70, 239, 0.08));
  border: 1px solid var(--c-brand-soft-2);
  overflow: hidden;
}

.od-ticket__main {
  flex: 1;
  min-width: 0;
  padding-right: var(--sp-4);
  border-right: 1px dashed var(--c-brand-soft-2);
}

.od-ticket__label {
  font-size: var(--fs-xs);
  color: var(--c-brand);
  letter-spacing: 0.5px;
}

.od-ticket__code {
  margin: 6px 0;
  font-size: 26px;
  font-weight: var(--fw-bold);
  letter-spacing: 3px;
  color: var(--c-text-primary);
}

.od-ticket__tip {
  font-size: var(--fs-xs);
  line-height: 1.5;
  color: var(--c-text-secondary);
}

.od-ticket__scene {
  margin-top: 6px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.od-ticket__qr {
  flex: none;
  width: 96px;
  height: 96px;
  padding: 6px;
  border-radius: var(--r-md);
  background: #fff;
  line-height: 0;
}

.od-ticket__qr :deep(svg) {
  width: 100%;
  height: 100%;
  display: block;
}

.od-ticket__notch {
  position: absolute;
  right: 110px;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: var(--c-bg-base);
}

.od-ticket__notch--top {
  top: -8px;
}

.od-ticket__notch--bottom {
  bottom: -8px;
}

/* ---------- 通用行 ---------- */
.od-section__head {
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  margin-bottom: var(--sp-2);
}

.od-section__head--inline {
  margin: 0;
}

.od-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: 7px 0;
  font-size: var(--fs-sm);
}

.od-row__k {
  flex: none;
  color: var(--c-text-tertiary);
}

.od-row__v {
  flex: 1;
  min-width: 0;
  text-align: right;
  word-break: break-all;
}

.od-row__v--muted {
  color: var(--c-text-secondary);
}

.od-row__v--discount {
  color: var(--c-success);
}

.od-row--total {
  margin-top: 4px;
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
  font-size: var(--fs-md);
}

.od-row--total .od-row__v {
  color: var(--c-accent);
  font-weight: var(--fw-bold);
}

.od-copy {
  margin-left: 6px;
  padding: 0 6px;
  height: 20px;
  border-radius: 10px;
  border: 1px solid var(--c-border);
  background: transparent;
  color: var(--c-text-secondary);
  font-family: inherit;
  font-size: 11px;
  vertical-align: 2px;
}

/* ---------- 金额明细 ---------- */
.od-bill__head {
  width: 100%;
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font-family: inherit;
  text-align: left;
}

.od-bill__sum {
  margin-left: auto;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-accent);
}

.od-bill__arrow {
  color: var(--c-text-tertiary);
  font-size: 14px;
}

.od-bill__hint {
  margin-top: 6px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.od-bill__body {
  margin-top: var(--sp-2);
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
}

/* ---------- 流水 ---------- */
.od-flow {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: 8px 0;
  border-top: 1px dashed var(--c-border);
}

.od-flow:first-of-type {
  border-top: 0;
}

.od-flow__no {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.od-flow__time {
  margin-top: 2px;
  font-size: 11px;
  color: var(--c-text-tertiary);
}

.od-flow__amount {
  font-size: var(--fs-sm);
}

/* ---------- 页脚 ---------- */
.od-foot-tip {
  padding: var(--sp-4) 0 var(--sp-2);
  text-align: center;
  font-size: 11px;
  color: var(--c-text-tertiary);
}

/* ---------- 底部按钮 ---------- */
.od-btn {
  flex: 1;
}

/* ---------- 退款申请弹窗 ---------- */
.refund-sheet {
  padding: var(--sp-5) var(--page-x) calc(var(--sp-5) + var(--safe-bottom));
}
.refund-sheet__title {
  margin: 0 0 var(--sp-4);
  font-size: var(--fs-lg);
}
.refund-sheet__info {
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-md);
  background: var(--c-bg-elevated);
  font-size: var(--fs-sm);
  line-height: 1.7;
}
.refund-sheet__rule--warn {
  color: var(--c-warning);
}
.refund-sheet__calc {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-top: var(--sp-2);
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}
.refund-sheet__fee {
  color: var(--c-warning);
}
.refund-sheet__calc strong {
  margin-top: 2px;
  font-size: var(--fs-md);
  color: var(--c-accent);
}
.refund-sheet__rule {
  margin: var(--sp-1) 0 0;
  color: var(--c-accent);
  font-size: var(--fs-xs);
}
.refund-sheet__label {
  margin: var(--sp-4) 0 var(--sp-2);
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}
.refund-sheet__reasons {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding: var(--sp-2) 0;
}
.refund-sheet__hint {
  margin: var(--sp-3) 0 var(--sp-4);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
}
.refund-sheet__hint--warn {
  display: flex;
  align-items: flex-start;
  gap: 4px;
  margin-top: calc(var(--sp-2) * -1);
  color: var(--c-warning, #e8a33d);
}
.refund-sheet__actions {
  display: flex;
  gap: var(--sp-3);
}
</style>
