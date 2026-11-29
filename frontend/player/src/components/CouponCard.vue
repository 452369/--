<!-- 优惠券卡片：左右缺口造型 + 面额大字 + 门槛小字 + 状态蒙层 -->
<script setup lang="ts">
import { computed } from 'vue'
import type { MemberCouponVO } from '@/api/types'
import { COUPON_TYPE, dictLabel } from '@/utils/dict'
import { formatDate, formatMoneyShort, toNum } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    coupon: MemberCouponVO
    /** 可选择（支付页选券） */
    selectable?: boolean
    selected?: boolean
    /** 不可用（不满足门槛等） */
    disabled?: boolean
    /** 展示操作按钮文案 */
    actionText?: string
  }>(),
  { selectable: false, selected: false, disabled: false, actionText: '' },
)

const emit = defineEmits<{ (e: 'select', coupon: MemberCouponVO): void; (e: 'action', coupon: MemberCouponVO): void }>()

const isDiscount = computed(() => props.coupon.couponType === 'DISCOUNT')

/** 面额：折扣券显示折数，其余显示金额 */
const faceText = computed(() => {
  if (isDiscount.value) {
    const rate = toNum(props.coupon.discountRate, 10)
    const zhe = rate > 1 ? rate / 10 : rate * 10
    return `${Number(zhe.toFixed(1))}`
  }
  return formatMoneyShort(props.coupon.faceValue)
})

const faceUnit = computed(() => (isDiscount.value ? '折' : '¥'))

const thresholdText = computed(() => {
  const threshold = toNum(props.coupon.thresholdAmount)
  if (threshold <= 0) return '无门槛'
  return `满 ${formatMoneyShort(threshold)} 可用`
})

/** 已使用/已过期 -> 蒙层 */
const inactive = computed(() => ['USED', 'EXPIRED', 'FROZEN'].includes(String(props.coupon.status)))

const statusText = computed(() => (props.coupon.status === 'USED' ? '已使用' : props.coupon.status === 'EXPIRED' ? '已过期' : '已冻结'))

function onClick(): void {
  if (inactive.value || props.disabled) return
  if (props.selectable) emit('select', props.coupon)
  else emit('action', props.coupon)
}
</script>

<template>
  <article
    class="coupon"
    :class="{ 'is-selected': props.selected, 'is-inactive': inactive, 'is-disabled': props.disabled && !inactive }"
    :role="props.selectable ? 'radio' : 'button'"
    :aria-checked="props.selectable ? props.selected : undefined"
    :aria-disabled="inactive || props.disabled"
    :tabindex="inactive || props.disabled ? -1 : 0"
    @click="onClick"
    @keydown.enter="onClick"
  >
    <div class="coupon__left">
      <div class="coupon__face">
        <span class="coupon__symbol">{{ faceUnit }}</span>
        <span class="coupon__value num">{{ faceText }}</span>
      </div>
      <span class="coupon__threshold">{{ thresholdText }}</span>
    </div>

    <div class="coupon__divider" aria-hidden="true">
      <i class="coupon__notch coupon__notch--top" />
      <i class="coupon__dash" />
      <i class="coupon__notch coupon__notch--bottom" />
    </div>

    <div class="coupon__right">
      <div class="row--between">
        <h3 class="coupon__name ellipsis">{{ props.coupon.name || dictLabel(COUPON_TYPE, props.coupon.couponType) }}</h3>
        <StatusTag kind="coupon" :value="props.coupon.status" />
      </div>
      <p class="coupon__scope ellipsis">
        {{ props.coupon.description || (props.coupon.scopeType === 'SCRIPT' ? '限指定剧本' : props.coupon.scopeType === 'CATEGORY' ? '限指定题材' : '全店通用') }}
      </p>
      <div class="coupon__foot">
        <span class="coupon__expire">有效期至 {{ formatDate(props.coupon.expireAt) }}</span>
        <span v-if="props.coupon.discountAmount && toNum(props.coupon.discountAmount) > 0" class="coupon__save">
          可省 ¥{{ formatMoneyShort(props.coupon.discountAmount) }}
        </span>
        <van-button v-else-if="props.actionText" class="coupon__action" size="mini" round type="primary" @click.stop="emit('action', props.coupon)">
          {{ props.actionText }}
        </van-button>
      </div>
    </div>

    <!-- 选中角标 -->
    <span v-if="props.selectable && props.selected" class="coupon__check" aria-hidden="true">
      <van-icon name="success" size="12" />
    </span>

    <!-- 状态蒙层 -->
    <div v-if="inactive" class="coupon__mask">
      <span class="coupon__stamp serif">{{ statusText }}</span>
    </div>
  </article>
</template>

<style scoped>
.coupon {
  position: relative;
  display: flex;
  align-items: stretch;
  min-height: 92px;
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  box-shadow: var(--sh-1);
  overflow: hidden;
  cursor: pointer;
  transition: transform var(--d-fast) var(--ease-out), border-color var(--d-base) var(--ease-out),
    box-shadow var(--d-base) var(--ease-out);
}

.coupon:active {
  transform: scale(0.99);
}

.coupon.is-selected {
  border-color: var(--c-brand-a60);
  box-shadow: var(--sh-glow);
}

.coupon.is-disabled {
  opacity: 0.62;
}

.coupon__left {
  width: 104px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  padding: var(--sp-3) var(--sp-2);
  background: var(--g-brand-soft);
  color: var(--c-accent);
}

.coupon__face {
  display: flex;
  align-items: baseline;
  gap: 1px;
}

.coupon__symbol {
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
}

.coupon__value {
  font-size: var(--fs-3xl);
  font-weight: var(--fw-bold);
  letter-spacing: -1px;
  line-height: 1;
  color: var(--c-accent);
  text-shadow: 0 2px 12px var(--c-accent-a35);
}

.coupon__threshold {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

/* 缺口分隔线 */
.coupon__divider {
  position: relative;
  width: 1px;
  flex-shrink: 0;
}

.coupon__dash {
  position: absolute;
  top: 10px;
  bottom: 10px;
  left: 0;
  border-left: 1px dashed var(--c-border-strong);
}

.coupon__notch {
  position: absolute;
  left: -7px;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: var(--c-bg-base);
  box-shadow: inset 0 0 0 1px var(--c-border);
}

.coupon__notch--top {
  top: -8px;
}

.coupon__notch--bottom {
  bottom: -8px;
}

.coupon__right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
  padding: var(--sp-3);
}

.coupon__name {
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  max-width: 62%;
}

.coupon__scope {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.coupon__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
}

.coupon__expire {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.coupon__save {
  font-size: var(--fs-xs);
  color: var(--c-success);
}

.coupon__action {
  flex-shrink: 0;
}

.coupon__check {
  position: absolute;
  right: 0;
  top: 0;
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--c-text-on-brand);
  background: var(--g-brand);
  border-bottom-left-radius: var(--r-md);
}

.coupon__mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c-mask-deep-a55);
  backdrop-filter: blur(1px);
}

.coupon__stamp {
  padding: 3px 12px;
  border-radius: var(--r-full);
  border: 1px solid var(--c-border-strong);
  color: var(--c-text-secondary);
  font-size: var(--fs-sm);
  letter-spacing: 2px;
  transform: rotate(-8deg);
}
</style>
