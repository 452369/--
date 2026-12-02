<!-- 订单详情：结算明细 + 支付信息 + 支付流水 + 操作 -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi } from '@/api'
import type { OrderVO, PaymentRecordVO } from '@/api/types'
import { useOrderStore } from '@/stores/order'
import { formatDateTime, formatMoney, remainText, toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { confirm, toastSuccess } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const orderStore = useOrderStore()

const orderId = computed(() => String(route.params.id ?? ''))
const payments = ref<PaymentRecordVO[]>([])
const acting = ref(false)
const qrSvg = ref('')

const detail = computed(() => orderStore.detail)
const breakdown = computed(() => orderStore.breakdown)

async function load(): Promise<void> {
  try {
    await orderStore.fetchDetail(orderId.value)
    payments.value = asList<PaymentRecordVO>(await orderApi.payments(orderId.value).catch(() => []))
    if (showTicket.value) {
      qrSvg.value = await orderApi.qrcode(orderId.value).catch(() => '')
    }
  } catch {
    /* 统一提示 */
  }
}

/** 已支付/已完成且有核销码才展示入场凭证 */
const showTicket = computed(
  () => Boolean(detail.value?.checkinCode) && ['PAID', 'COMPLETED'].includes(String(detail.value?.status)),
)

async function onCancel(): Promise<void> {
  const ok = await confirm({ title: '取消订单', message: '取消后名额将被释放，确定吗？', danger: true })
  if (!ok) return
  acting.value = true
  try {
    await orderStore.cancel(orderId.value, '用户主动取消')
    toastSuccess('订单已取消')
    await load()
  } finally {
    acting.value = false
  }
}

async function onRefund(): Promise<void> {
  const ok = await confirm({ title: '申请退款', message: '退款将按开场时间窗计算违约金，确定申请吗？' })
  if (!ok) return
  acting.value = true
  try {
    await orderStore.refund(orderId.value, '用户申请退款')
    toastSuccess('退款申请已提交')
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
  <div class="order-detail page">
    <NavBar title="订单详情" />

    <SkeletonList v-if="orderStore.detailLoading && !detail" :count="2" variant="card" />
    <ErrorState v-else-if="!detail" message="订单不存在" @retry="load" />

    <template v-else>
      <header class="order-detail__hero hero">
        <div class="glow-orb order-detail__orb" />
        <StatusTag kind="order" :value="detail.status" dot size="md" />
        <p class="order-detail__amount num">{{ formatMoney(detail.payAmount) }}</p>
        <p class="order-detail__amount-label">
          {{ detail.status === 'PENDING_PAY' ? '待支付金额' : '订单金额' }}
        </p>
        <p v-if="detail.status === 'PENDING_PAY'" class="order-detail__remain">{{ remainText(detail.expireAt) }}</p>
      </header>

      <div class="order-detail__body">
        <!-- 剧本信息 -->
        <section class="card order-detail__script">
          <CoverPlaceholder :name="detail.scriptName" :src="detail.scriptCover" :width="64" :height="84" />
          <div class="order-detail__script-main">
            <p class="order-detail__script-name serif">{{ detail.scriptName || '剧本 #' + detail.scriptId }}</p>
            <p class="order-detail__script-meta">
              {{ detail.orderType === 'FULL_CAR' ? '整车预约' : detail.orderType === 'WALK_IN' ? '到店散客' : '拼局' }} ·
              {{ detail.playerCount }} 人
            </p>
            <p class="order-detail__script-meta num">
              开场：{{ formatDateTime(detail.sessionStartTime || detail.createdAt) }}
            </p>
            <van-button size="mini" round plain @click="router.push({ name: 'script-detail', params: { id: String(detail.scriptId) } })">
              查看剧本
            </van-button>
          </div>
        </section>

        <!-- 入场凭证 -->
        <section v-if="showTicket" class="card ticket">
          <SectionTitle title="入场凭证" :arrow="false" />
          <div class="ticket__body">
            <div class="ticket__qr" v-html="qrSvg" />
            <div class="ticket__meta">
              <p class="ticket__label">核销码</p>
              <p class="ticket__code num">{{ detail.checkinCode }}</p>
              <p class="ticket__tip">到店出示二维码，或直接报这 8 位码给店员</p>
              <p v-if="detail.checkedInAt" class="ticket__done">
                已于 {{ formatDateTime(detail.checkedInAt) }} 核销
              </p>
            </div>
          </div>
        </section>

        <!-- 结算明细 -->
        <section class="card order-detail__bill">
          <SectionTitle title="费用明细" :arrow="false" />
          <div class="bill-row">
            <span>剧本原价（{{ detail.playerCount }} 人）</span>
            <span class="num">{{ formatMoney(breakdown.totalAmount) }}</span>
          </div>
          <div v-if="breakdown.levelDiscount > 0" class="bill-row is-discount">
            <span>会员等级折扣</span>
            <span class="num">-{{ formatMoney(breakdown.levelDiscount) }}</span>
          </div>
          <div v-if="breakdown.couponAmount > 0" class="bill-row is-discount">
            <span>优惠券抵扣</span>
            <span class="num">-{{ formatMoney(breakdown.couponAmount) }}</span>
          </div>
          <div v-if="breakdown.pointsDeduct > 0" class="bill-row is-discount">
            <span>积分抵扣（{{ detail.pointsUsed ?? 0 }} 分）</span>
            <span class="num">-{{ formatMoney(breakdown.pointsDeduct) }}</span>
          </div>
          <div class="bill-row is-total">
            <span>应付金额</span>
            <span class="num">{{ formatMoney(breakdown.payAmount) }}</span>
          </div>
          <div v-if="toNum(detail.paidAmount) > 0" class="bill-row">
            <span>实付金额</span>
            <span class="num">{{ formatMoney(detail.paidAmount) }}</span>
          </div>
          <div v-if="toNum(detail.refundAmount) > 0" class="bill-row is-discount">
            <span>已退款</span>
            <span class="num">{{ formatMoney(detail.refundAmount) }}</span>
          </div>
        </section>

        <!-- 订单信息 -->
        <section class="card order-detail__info">
          <SectionTitle title="订单信息" :arrow="false" />
          <div class="info-row"><span>订单号</span><span class="num">{{ detail.orderNo || detail.id }}</span></div>
          <div class="info-row"><span>下单时间</span><span class="num">{{ formatDateTime(detail.createdAt) }}</span></div>
          <div class="info-row"><span>联系人</span><span>{{ detail.contactName || '--' }} {{ detail.contactPhone || '' }}</span></div>
          <div v-if="detail.payType" class="info-row"><span>支付方式</span><StatusTag kind="payType" :value="detail.payType" /></div>
          <div v-if="detail.payTime" class="info-row"><span>支付时间</span><span class="num">{{ formatDateTime(detail.payTime) }}</span></div>
          <div v-if="detail.pointsEarned" class="info-row"><span>获得积分</span><span class="num text-gold">+{{ detail.pointsEarned }}</span></div>
          <div v-if="detail.remark" class="info-row"><span>备注</span><span class="text-secondary">{{ detail.remark }}</span></div>
        </section>

        <!-- 支付流水 -->
        <section v-if="payments.length" class="card order-detail__flows">
          <SectionTitle title="支付流水" :arrow="false" />
          <div v-for="item in payments" :key="item.id" class="flow-row">
            <div>
              <p class="flow-row__no num">{{ item.paymentNo || item.id }}</p>
              <p class="flow-row__time num">{{ formatDateTime(item.createdAt) }}</p>
            </div>
            <div class="flow-row__right">
              <span class="num">{{ formatMoney(item.amount) }}</span>
              <StatusTag kind="payType" :value="item.channel" ghost />
            </div>
          </div>
        </section>
      </div>

      <div class="action-bar">
        <template v-if="detail.status === 'PENDING_PAY'">
          <van-button round plain class="order-detail__btn" :loading="acting" @click="onCancel">取消订单</van-button>
          <van-button round type="primary" class="order-detail__btn" @click="router.push({ name: 'order-pay', params: { id: orderId } })">
            去支付
          </van-button>
        </template>
        <template v-else-if="detail.status === 'PAID'">
          <van-button round plain class="order-detail__btn" :loading="acting" @click="onRefund">申请退款</van-button>
          <van-button round plain class="order-detail__btn" @click="router.push({ name: 'messages' })">联系门店</van-button>
        </template>
        <template v-else-if="detail.status === 'COMPLETED'">
          <van-button round plain class="order-detail__btn" @click="router.push({ name: 'review-create', query: { orderId } })">
            写评价
          </van-button>
          <van-button round type="primary" class="order-detail__btn" @click="router.push({ name: 'scripts' })">再约一场</van-button>
        </template>
        <van-button v-else round plain block @click="router.push({ name: 'orders' })">返回订单列表</van-button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.ticket__body {
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 4px 0 2px;
}

.ticket__qr {
  flex: none;
  width: 118px;
  height: 118px;
  padding: 8px;
  border-radius: 12px;
  background: #fff;
  line-height: 0;
}

.ticket__qr :deep(svg) {
  width: 100%;
  height: 100%;
  display: block;
}

.ticket__meta {
  flex: 1;
  min-width: 0;
}

.ticket__label {
  font-size: 12px;
  color: var(--text-tertiary, #8b8b96);
  margin: 0 0 2px;
}

.ticket__code {
  margin: 0 0 6px;
  font-size: 24px;
  letter-spacing: 3px;
  font-weight: 600;
  color: var(--text-primary, #f5f5f7);
}

.ticket__tip {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-secondary, #a1a1aa);
}

.ticket__done {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--success, #34c759);
}

.order-detail__hero {
  position: relative;
  padding: calc(var(--safe-top) + 52px) var(--page-x) var(--sp-6);
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.order-detail__orb {
  top: -60px;
  right: -40px;
}

.order-detail__amount {
  font-size: 40px;
  font-weight: var(--fw-bold);
  color: var(--c-accent);
  letter-spacing: -1px;
  margin-top: var(--sp-3);
}

.order-detail__amount-label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.order-detail__remain {
  margin-top: 4px;
  font-size: var(--fs-sm);
  color: var(--c-warning);
}

.order-detail__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.order-detail__script {
  display: flex;
  gap: var(--sp-3);
}

.order-detail__script-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-start;
}

.order-detail__script-name {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.order-detail__script-meta {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.order-detail__bill,
.order-detail__info {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.bill-row,
.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-4);
  font-size: var(--fs-sm);
}

.bill-row span:first-child,
.info-row span:first-child {
  color: var(--c-text-secondary);
}

.bill-row.is-discount span:last-child {
  color: var(--c-success);
}

.bill-row.is-total {
  margin-top: var(--sp-1);
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
  font-size: var(--fs-md);
}

.bill-row.is-total span:last-child {
  color: var(--c-accent);
  font-weight: var(--fw-bold);
}

.order-detail__flows {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.flow-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
}

.flow-row__no {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
}

.flow-row__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.flow-row__right {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-sm);
}

.order-detail__btn {
  flex: 1;
}
</style>
