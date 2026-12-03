<!-- 支付页：POST /orders/preview 试算（原价→等级折扣→券→积分→应付），可切券、可拖积分（最多 50%），提交 POST /orders/{id}/pay -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { couponApi, get, post } from '@/api'
import type { MemberCouponVO } from '@/api/types'
import { useMemberStore } from '@/stores/member'
import { useOrderStore } from '@/stores/order'
import { formatMoney, toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { hideToast, redirectWithLoading, toast, toastError, toastLoading } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const orderStore = useOrderStore()
const memberStore = useMemberStore()

const orderId = computed(() => String(route.params.id ?? ''))
const loading = ref(true)
const error = ref(false)
const coupons = ref<MemberCouponVO[]>([])
const selectedCouponId = ref<number | null>(null)
const pointsUsed = ref(0)
const payType = ref('BALANCE')
/** 积分兑换比例：多少积分抵 1 元（默认 100） */
const pointsPerYuan = ref(100)
const submitting = ref(false)
/** 当前激活的支付网关渠道（mock / wechat），决定支付方式列表 */
const payChannel = ref('MOCK')

/** 发起支付的返回结构（后端 PayResultVO） */
interface PayResultVO {
  orderId?: number
  orderNo?: string
  orderStatus?: string
  paymentNo?: string
  channel?: string
  amount?: number | string
  payStatus?: string
  payParams?: Record<string, string>
}

const order = computed(() => orderStore.detail)
const breakdown = computed(() => orderStore.breakdown)

/** 最多可抵扣积分：50% 上限 + 用户积分余额 */
const maxPoints = computed(() => {
  const moneyLimit = orderStore.maxPointsDeduct
  const pointsLimit = Math.floor(moneyLimit * pointsPerYuan.value)
  return Math.max(0, Math.min(pointsLimit, memberStore.info?.points ?? 0))
})

const pointsDeductPreview = computed(() => (pointsUsed.value / pointsPerYuan.value))

const balanceEnough = computed(() => memberStore.totalBalance >= breakdown.value.payAmount)

const payMethods = computed(() => {
  const list = [
    {
      value: 'BALANCE',
      label: '会员余额',
      tip: '余额 ' + formatMoney(memberStore.totalBalance),
      icon: 'balance-o',
      disabled: !balanceEnough.value,
    },
  ]
  // 渠道由后端 activeChannel() 决定：mock 环境下只有模拟网关，发 WECHAT/ALIPAY 会被拒绝
  if (payChannel.value === 'MOCK') {
    list.push({ value: 'MOCK', label: '微信 / 支付宝', tip: '本地模拟网关，确认后立即到账', icon: 'wechat', disabled: false })
  } else {
    list.push(
      { value: 'WECHAT', label: '微信支付', tip: '跳转微信完成付款', icon: 'wechat', disabled: false },
      { value: 'ALIPAY', label: '支付宝', tip: '跳转支付宝完成付款', icon: 'alipay', disabled: false },
    )
  }
  return list
})

/** 试算 */
async function runPreview(): Promise<void> {
  if (!order.value) return
  try {
    const data = await orderStore.runPreview({
      orderId: Number(orderId.value),
      scriptId: order.value.scriptId,
      groupId: order.value.groupId ?? undefined,
      playerCount: order.value.playerCount,
      memberCouponId: selectedCouponId.value,
      pointsUsed: pointsUsed.value,
    })
    // 比例校准：后端按 积分 -> 抵扣金额 计算
    if (data?.pointsUsed && toNum(data?.pointsDeduct) > 0) {
      pointsPerYuan.value = Math.max(1, Math.round(toNum(data.pointsUsed) / toNum(data.pointsDeduct)))
    }
    if (data?.availableCoupons?.length) coupons.value = data.availableCoupons
  } catch {
    /* 试算失败保留订单自身金额 */
  }
}

async function loadChannel(): Promise<void> {
  try {
    const data = await get<{ channel?: string }>('/orders/pay/channel', undefined, { silent: true })
    payChannel.value = (data?.channel || 'MOCK').toUpperCase()
    if (payChannel.value === 'MOCK' && payType.value === 'BALANCE' && !balanceEnough.value) {
      payType.value = 'MOCK'
    }
  } catch {
    payChannel.value = 'MOCK'
  }
}

async function load(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    const detail = await orderStore.fetchDetail(orderId.value)
    await memberStore.fetchInfo().catch(() => undefined)
    await loadChannel()
    const available = asList<MemberCouponVO>(
      await couponApi.available({
        scriptId: detail.scriptId,
        orderId: detail.id,
        playerCount: detail.playerCount,
      }).catch(() => []),
    )
    coupons.value = available
    // 默认选中可省最多的券
    const best = [...available]
      .filter((item) => item.usable !== false)
      .sort((a, b) => toNum(b.discountAmount) - toNum(a.discountAmount))[0]
    if (best) selectedCouponId.value = best.id
    await runPreview()
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function selectCoupon(coupon: MemberCouponVO | null): Promise<void> {
  selectedCouponId.value = coupon ? coupon.id : null
  await runPreview()
}

function onPointsChange(value: number | number[]): void {
  pointsUsed.value = Array.isArray(value) ? value[0] : value
  void runPreview()
}

async function onSubmit(): Promise<void> {
  if (!order.value || submitting.value) return
  const method = payMethods.value.find((item) => item.value === payType.value)
  if (method?.disabled) {
    toastError('余额不足，请选择其它支付方式')
    return
  }
  submitting.value = true
  toastLoading('支付中...')
  try {
    // 1) 发起支付：余额同步成功；第三方渠道只拿到 payParams，订单仍待支付
    const result = (await orderStore.pay(orderId.value, {
      payType: payType.value,
      memberCouponId: selectedCouponId.value,
      pointsUsed: pointsUsed.value,
    })) as unknown as PayResultVO

    if (result?.payStatus === 'SUCCESS') {
      finishPay()
      return
    }

    // 2) 本地 mock 闭环：模拟网关确认后走与真实回调完全一致的逻辑
    if (payChannel.value === 'MOCK' && result?.paymentNo) {
      await post<void>('/orders/pay/mock-confirm', undefined, { params: { paymentNo: result.paymentNo } })
      await orderStore.fetchDetail(orderId.value).catch(() => undefined)
      finishPay()
      return
    }

    // 3) 真实渠道：跳转由 payParams 驱动（当前未接入商户号，正常不会走到这里）
    hideToast()
    await orderStore.fetchDetail(orderId.value).catch(() => undefined)
    toast('支付已发起，请按渠道提示完成付款')
  } catch {
    hideToast()
  } finally {
    submitting.value = false
  }
}

function finishPay(): void {
  hideToast()
  // 支付成功后停留 1 秒展示加载圈，再进订单详情
  redirectWithLoading(
    router,
    { name: 'order-detail', params: { id: orderId.value } },
    '支付成功'
  )
}

onMounted(() => {
  void load()
})

// 提示：券的可用性由后端试算结果决定
function couponDisabled(coupon: MemberCouponVO): boolean {
  return coupon.usable === false || coupon.status === 'USED' || coupon.status === 'EXPIRED'
}

function couponReason(coupon: MemberCouponVO): string {
  if (coupon.unusableReason) return coupon.unusableReason
  if (coupon.usable === false) return '本单不可用'
  return ''
}

function tipCoupon(coupon: MemberCouponVO): void {
  const reason = couponReason(coupon)
  if (reason) toast(reason)
}
</script>

<template>
  <div class="pay page page--actionbar">
    <NavBar title="收银台" />

    <SkeletonList v-if="loading" :count="2" variant="card" />
    <ErrorState v-else-if="error || !order" message="订单加载失败" @retry="load" />

    <template v-else>
      <div class="pay__body">
        <!-- 金额明细 -->
        <section class="pay__amount hero">
          <div class="glow-orb pay__orb" />
          <p class="pay__label">应付金额</p>
          <p class="pay__value num">{{ formatMoney(breakdown.payAmount) }}</p>
          <p class="pay__origin num">原价 {{ formatMoney(breakdown.totalAmount) }}</p>

          <ul class="pay__steps">
            <li class="pay__step">
              <span>剧本原价</span>
              <span class="num">{{ formatMoney(breakdown.totalAmount) }}</span>
            </li>
            <li class="pay__step is-discount">
              <span>会员等级折扣</span>
              <span class="num">-{{ formatMoney(breakdown.levelDiscount) }}</span>
            </li>
            <li class="pay__step is-discount">
              <span>优惠券抵扣</span>
              <span class="num">-{{ formatMoney(breakdown.couponAmount) }}</span>
            </li>
            <li class="pay__step is-discount">
              <span>积分抵扣（{{ pointsUsed }} 分）</span>
              <span class="num">-{{ formatMoney(breakdown.pointsDeduct) }}</span>
            </li>
            <li class="pay__step is-total">
              <span>应付</span>
              <span class="num">{{ formatMoney(breakdown.payAmount) }}</span>
            </li>
          </ul>
        </section>

        <!-- 选券 -->
        <section class="pay__section">
          <SectionTitle title="优惠券" :subtitle="coupons.length ? coupons.length + ' 张可用' : '暂无可用券'" :arrow="false" />
          <div v-if="coupons.length" class="pay__coupons">
            <button
              class="pay__coupon-none"
              :class="{ 'is-active': selectedCouponId === null }"
              type="button"
              @click="selectCoupon(null)"
            >
              <van-icon :name="selectedCouponId === null ? 'checked' : 'circle'" size="16" />
              不使用优惠券
            </button>
            <div
              v-for="coupon in coupons"
              :key="coupon.id"
              class="pay__coupon-wrap"
              @click="tipCoupon(coupon)"
            >
              <CouponCard
                :coupon="coupon"
                selectable
                :selected="selectedCouponId === coupon.id"
                :disabled="couponDisabled(coupon)"
                @select="selectCoupon(coupon)"
              />
            </div>
          </div>
          <div v-else class="pay__tip">本单暂无可用券，可到券包查看其它优惠</div>
        </section>

        <!-- 积分抵扣 -->
        <section class="pay__section card">
          <SectionTitle title="积分抵扣" :subtitle="'最多抵扣订单金额的 50%'" :arrow="false" />
          <div class="pay__points">
            <div class="pay__points-head">
              <span class="pay__points-value num">
                使用 <b>{{ pointsUsed }}</b> 积分
              </span>
              <span class="pay__points-deduct num">-{{ formatMoney(pointsDeductPreview) }}</span>
            </div>
            <van-slider
              :model-value="pointsUsed"
              :min="0"
              :max="maxPoints"
              :step="Math.max(1, Math.floor(maxPoints / 100))"
              bar-height="6px"
              :disabled="maxPoints <= 0"
              @update:model-value="onPointsChange"
              @change="onPointsChange"
            />
            <div class="pay__points-foot">
              <span>可用积分 {{ memberStore.info?.points ?? 0 }}</span>
              <span>本单最多可用 {{ maxPoints }} 积分</span>
            </div>
          </div>
        </section>

        <!-- 支付方式 -->
        <section class="pay__section card">
          <SectionTitle title="支付方式" :arrow="false" />
          <button
            v-for="method in payMethods"
            :key="method.value"
            class="pay__method"
            :class="{ 'is-active': payType === method.value, 'is-disabled': method.disabled }"
            type="button"
            @click="payType = method.value"
          >
            <span class="pay__method-icon"><van-icon :name="method.icon" size="18" /></span>
            <span class="pay__method-main">
              <span class="pay__method-label">{{ method.label }}</span>
              <span class="pay__method-tip">{{ method.tip }}</span>
            </span>
            <van-icon :name="payType === method.value ? 'checked' : 'circle'" size="18" :class="{ 'text-brand': payType === method.value }" />
          </button>
          <p v-if="!balanceEnough" class="pay__tip">
            余额不足，可选择微信 / 支付宝（演示环境为模拟支付）
          </p>
        </section>

        <p class="pay__notice">
          支付即视为同意《预约与退改规则》：开场前 24 小时可免费退款，之后按时间窗扣除违约金。
        </p>
      </div>

      <div class="action-bar">
        <div class="pay__bar">
          <span class="pay__bar-label">应付</span>
          <span class="pay__bar-value num">{{ formatMoney(breakdown.payAmount) }}</span>
        </div>
        <van-button round type="primary" block :loading="submitting" loading-text="支付中..." @click="onSubmit">
          确认支付
        </van-button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.pay__body {
  padding: 0 var(--page-x) var(--sp-4);
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.pay__amount {
  position: relative;
  margin: 0 calc(-1 * var(--page-x));
  padding: var(--sp-6) var(--page-x) var(--sp-5);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.pay__orb {
  top: -60px;
  left: -40px;
}

.pay__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.pay__value {
  font-size: 40px;
  font-weight: var(--fw-bold);
  color: var(--c-accent);
  letter-spacing: -1px;
}

.pay__origin {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.pay__steps {
  width: 100%;
  margin-top: var(--sp-4);
  padding: var(--sp-3) var(--sp-4);
  border-radius: var(--r-lg);
  background: var(--c-w-a05);
  border: 1px solid var(--c-border);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.pay__step {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.pay__step.is-discount span:last-child {
  color: var(--c-success);
}

.pay__step.is-total {
  margin-top: 4px;
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
  font-size: var(--fs-md);
  color: var(--c-text-primary);
}

.pay__step.is-total span:last-child {
  color: var(--c-accent);
  font-weight: var(--fw-bold);
}

.pay__section {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.pay__coupons {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.pay__coupon-wrap {
  display: block;
}

.pay__coupon-none {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding: var(--sp-3);
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: var(--c-w-a04);
  color: var(--c-text-secondary);
  font-size: var(--fs-sm);
  cursor: pointer;
}

.pay__coupon-none.is-active {
  border-color: var(--c-brand-a50);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.pay__points {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding: var(--sp-2) 0;
}

.pay__points-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.pay__points-value b {
  font-size: var(--fs-lg);
  color: var(--c-brand-hover);
}

.pay__points-deduct {
  color: var(--c-success);
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.pay__points-foot {
  display: flex;
  justify-content: space-between;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.pay__method {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3);
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: var(--c-w-a03);
  cursor: pointer;
  text-align: left;
  transition: all var(--d-base) var(--ease-out);
}

.pay__method.is-active {
  border-color: var(--c-brand-a50);
  background: var(--c-brand-soft);
}

.pay__method.is-disabled {
  opacity: 0.55;
}

.pay__method-icon {
  width: 34px;
  height: 34px;
  border-radius: var(--r-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c-w-a06);
  color: var(--c-brand-hover);
}

.pay__method-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.pay__method-label {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
}

.pay__method-tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.pay__tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.pay__notice {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
}

.pay__bar {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.pay__bar-label {
  font-size: 10px;
  color: var(--c-text-tertiary);
}

.pay__bar-value {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  color: var(--c-accent);
}
</style>
