<template>
  <span
    class="money-text num"
    :class="{
      'money-text--bold': bold,
      'money-text--positive': colored && numeric > 0,
      'money-text--negative': colored && numeric < 0
    }"
  >{{ text }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { formatMoney, toNumber } from '@/utils/format'

/** 金额文本：千分位 + tabular-nums + 可着色（正绿负红） */
interface Props {
  value: number | string | null | undefined
  symbol?: boolean
  bold?: boolean
  /** 正负着色（流水、差额场景） */
  colored?: boolean
  /** 带符号显示（+/-） */
  signed?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  symbol: true,
  bold: false,
  colored: false,
  signed: false
})

const numeric = computed(() => toNumber(props.value) ?? 0)

const text = computed(() => {
  const n = toNumber(props.value)
  if (n === null) return props.symbol ? '¥--' : '--'
  const base = formatMoney(n, props.symbol)
  if (props.signed && n > 0) return `+${base}`
  return base
})
</script>

<style scoped>
.money-text { font-variant-numeric: tabular-nums; font-feature-settings: "tnum"; white-space: nowrap; }
.money-text--bold { font-weight: var(--fw-semibold); }
.money-text--positive { color: var(--c-success); }
.money-text--negative { color: var(--c-danger); }
</style>
