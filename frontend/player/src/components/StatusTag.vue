<!-- 状态标签：统一按语义色板着色，禁止业务组件硬编码颜色 -->
<script setup lang="ts">
import { computed } from 'vue'
import {
  BALANCE_FLOW_TYPE,
  CARPOOL_STATUS,
  COUPON_STATUS,
  COUPON_TYPE,
  DIFFICULTY,
  DM_LEVEL,
  DM_WORK_STATUS,
  GROUP_STATUS,
  MEMBER_STATUS,
  MSG_TYPE,
  ORDER_STATUS,
  ORDER_TYPE,
  PAY_TYPE,
  POINTS_FLOW_TYPE,
  REVIEW_STATUS,
  SCRIPT_CATEGORY,
  SCRIPT_STATUS,
  TIME_SLOT,
  dictItem,
  type Dict,
} from '@/utils/dict'

const props = withDefaults(
  defineProps<{
    /** 字典类型 */
    kind?:
      | 'group'
      | 'order'
      | 'orderType'
      | 'payType'
      | 'script'
      | 'category'
      | 'difficulty'
      | 'coupon'
      | 'couponType'
      | 'carpool'
      | 'review'
      | 'dm'
      | 'dmWork'
      | 'member'
      | 'balanceFlow'
      | 'pointsFlow'
      | 'msg'
      | 'timeSlot'
    /** 枚举值 */
    value?: string | number | null
    /** 覆盖文案 */
    label?: string
    /** 是否显示前置圆点（不依赖颜色单独传达状态） */
    dot?: boolean
    size?: 'sm' | 'md'
    /** 幽灵样式（仅描边） */
    ghost?: boolean
  }>(),
  { kind: 'order', value: null, label: '', dot: false, size: 'sm', ghost: false },
)

const DICTS: Record<string, Dict> = {
  group: GROUP_STATUS,
  order: ORDER_STATUS,
  orderType: ORDER_TYPE,
  payType: PAY_TYPE,
  script: SCRIPT_STATUS,
  category: SCRIPT_CATEGORY,
  difficulty: DIFFICULTY,
  coupon: COUPON_STATUS,
  couponType: COUPON_TYPE,
  carpool: CARPOOL_STATUS,
  review: REVIEW_STATUS,
  dm: DM_LEVEL,
  dmWork: DM_WORK_STATUS,
  member: MEMBER_STATUS,
  balanceFlow: BALANCE_FLOW_TYPE,
  pointsFlow: POINTS_FLOW_TYPE,
  msg: MSG_TYPE,
  timeSlot: TIME_SLOT,
}

const item = computed(() =>
  dictItem(DICTS[props.kind] ?? ORDER_STATUS, props.value, props.label ? { label: props.label } : {}),
)
</script>

<template>
  <span
    class="status-tag"
    :class="[`status-tag--${item.tone}`, `status-tag--${props.size}`, { 'is-ghost': props.ghost }]"
  >
    <i v-if="props.dot" class="status-tag__dot" aria-hidden="true" />
    <span>{{ item.label }}</span>
  </span>
</template>

<style scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border-radius: var(--r-full);
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  line-height: 18px;
  white-space: nowrap;
  border: 1px solid transparent;
}

.status-tag--md {
  padding: 3px 10px;
  font-size: var(--fs-sm);
  line-height: 20px;
}

.status-tag__dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.status-tag--brand {
  color: var(--c-brand-hover);
  background: var(--c-brand-soft);
  border-color: var(--c-brand-a32);
}
.status-tag--accent {
  color: var(--c-accent);
  background: var(--c-accent-soft);
  border-color: var(--c-accent-a32);
}
.status-tag--gold {
  color: var(--c-gold);
  background: var(--c-gold-soft);
  border-color: var(--c-gold-a32);
}
.status-tag--success {
  color: var(--c-success);
  background: var(--c-success-soft);
  border-color: var(--c-success-a32);
}
.status-tag--warning {
  color: var(--c-warning);
  background: var(--c-warning-soft);
  border-color: var(--c-warning-a32);
}
.status-tag--danger {
  color: var(--c-danger);
  background: var(--c-danger-soft);
  border-color: var(--c-danger-a32);
}
.status-tag--info {
  color: var(--c-info);
  background: var(--c-info-soft);
  border-color: var(--c-info-a32);
}
.status-tag--tertiary {
  color: var(--c-text-secondary);
  background: var(--c-w-a06);
  border-color: var(--c-border);
}

.is-ghost {
  background: transparent;
}
</style>
