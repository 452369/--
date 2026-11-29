<!-- 价格展示：统一货币符号、小数位与 tabular-nums -->
<script setup lang="ts">
import { computed } from 'vue'
import { formatMoney, toNum } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    value?: number | string | null
    /** 划线原价 */
    original?: number | string | null
    size?: 'sm' | 'md' | 'lg'
    /** 单位，如 /人 */
    unit?: string
    /** 是否展示划线原价 */
    showOriginal?: boolean
    /** 免费文案（值为 0 时展示） */
    freeText?: string
  }>(),
  { value: 0, original: null, size: 'md', unit: '', showOriginal: true, freeText: '' },
)

const current = computed(() => toNum(props.value))
const origin = computed(() => toNum(props.original))
const hasDiscount = computed(() => props.showOriginal && origin.value > current.value && current.value > 0)
</script>

<template>
  <span class="price" :class="`price--${props.size}`">
    <template v-if="current > 0">
      <span class="price__symbol">¥</span>
      <span class="price__value num">{{ formatMoney(current, false) }}</span>
      <span v-if="props.unit" class="price__unit">{{ props.unit }}</span>
      <s v-if="hasDiscount" class="price__original num">{{ formatMoney(origin, true) }}</s>
    </template>
    <span v-else class="price__free">{{ props.freeText || '免费' }}</span>
  </span>
</template>

<style scoped>
.price {
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
  color: var(--c-accent);
  font-weight: var(--fw-semibold);
}

.price--sm {
  font-size: var(--fs-base);
}
.price--md {
  font-size: var(--fs-lg);
}
.price--lg {
  font-size: var(--fs-2xl);
}

.price__symbol {
  font-size: 0.72em;
  font-weight: var(--fw-medium);
}

.price__value {
  letter-spacing: -0.2px;
}

.price__unit {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  font-weight: var(--fw-normal);
}

.price__original {
  margin-left: 6px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  font-weight: var(--fw-normal);
}

.price__free {
  color: var(--c-success);
  font-size: var(--fs-base);
}
</style>
