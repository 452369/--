<template>
  <article class="stat-card" :class="`stat-card--${tone}`">
    <div class="stat-card__head">
      <span class="stat-card__title">{{ title }}</span>
      <span v-if="icon" class="stat-card__icon" aria-hidden="true">
        <component :is="icon" />
      </span>
    </div>

    <a-skeleton v-if="loading" active :paragraph="{ rows: 2 }" :title="false" />

    <template v-else>
      <div class="stat-card__value num">
        <span v-if="prefix" class="stat-card__affix">{{ prefix }}</span>
        <span>{{ displayValue }}</span>
        <span v-if="suffix" class="stat-card__affix">{{ suffix }}</span>
      </div>

      <div v-if="sparkPoints" class="stat-card__spark" aria-hidden="true">
        <svg viewBox="0 0 100 28" preserveAspectRatio="none">
          <defs>
            <linearGradient :id="gradId" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="var(--stat-accent)" stop-opacity="0.26" />
              <stop offset="100%" stop-color="var(--stat-accent)" stop-opacity="0" />
            </linearGradient>
          </defs>
          <path :d="areaPath" :fill="`url(#${gradId})`" />
          <polyline
            :points="sparkPoints"
            fill="none"
            stroke="var(--stat-accent)"
            stroke-width="1.6"
            stroke-linecap="round"
            stroke-linejoin="round"
            vector-effect="non-scaling-stroke"
          />
        </svg>
      </div>

      <div class="stat-card__foot">
        <span
          v-if="trend !== null && trend !== undefined"
          class="stat-card__trend"
          :class="trend >= 0 ? 'stat-card__trend--up' : 'stat-card__trend--down'"
        >
          <component :is="trend >= 0 ? RiseOutlined : FallOutlined" aria-hidden="true" />
          {{ Math.abs(trend).toFixed(1) }}%
        </span>
        <span class="stat-card__hint">{{ trendLabel || footer }}</span>
      </div>
    </template>
  </article>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { FallOutlined, RiseOutlined } from '@ant-design/icons-vue'
import { formatNumber, formatMoney, toNumber } from '@/utils/format'

/** 概览指标卡：数值 + 环比趋势小箭头 */
interface Props {
  title: string
  value: number | string | null | undefined
  /** money 时使用 ¥ 前缀与两位小数 */
  format?: 'number' | 'money' | 'percent'
  precision?: number
  prefix?: string
  suffix?: string
  /** 环比变化百分比，null 表示不展示 */
  trend?: number | null
  trendLabel?: string
  icon?: any
  tone?: 'brand' | 'success' | 'warning' | 'accent' | 'info'
  loading?: boolean
  footer?: string
  /** 迷你趋势序列（近 N 期），为空则不展示 */
  spark?: number[] | null
}

const props = withDefaults(defineProps<Props>(), {
  format: 'number',
  precision: 0,
  prefix: '',
  suffix: '',
  trend: null,
  trendLabel: '',
  icon: null,
  tone: 'brand',
  loading: false,
  footer: '',
  spark: null
})

/** 每个实例独立的渐变 id，避免同页多卡片冲突 */
const gradId = `stat-spark-${Math.random().toString(36).slice(2, 9)}`

/** 归一化为 100×28 的折线；全等值时画中线，避免除零 */
const sparkPoints = computed(() => {
  const data = (props.spark ?? []).filter((n) => Number.isFinite(Number(n))).map(Number)
  if (data.length < 2) return ''
  const max = Math.max(...data)
  const min = Math.min(...data)
  const span = max - min || 1
  return data
    .map((value, index) => {
      const x = (index / (data.length - 1)) * 100
      const y = 26 - ((value - min) / span) * 24
      return `${x.toFixed(2)},${y.toFixed(2)}`
    })
    .join(' ')
})

/** 面积填充：折线首尾闭合到底部 */
const areaPath = computed(() => {
  if (!sparkPoints.value) return ''
  return `M0,28 L${sparkPoints.value.split(' ').join(' L')} L100,28 Z`
})

const displayValue = computed(() => {
  const n = toNumber(props.value)
  if (n === null) return '--'
  if (props.format === 'money') return formatMoney(n).replace('¥', '')
  if (props.format === 'percent') return `${n.toFixed(props.precision || 2)}`
  return formatNumber(n, props.precision)
})
</script>

<style scoped>
.stat-card {
  position: relative;
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  box-shadow: var(--sh-1);
  padding: var(--sp-5);
  overflow: hidden;
  transition: box-shadow var(--d-base) var(--ease-out), transform var(--d-base) var(--ease-out);
}

.stat-card:hover { box-shadow: var(--sh-2); transform: translateY(-1px); }

.stat-card::before {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 3px;
  background: var(--stat-accent);
}

.stat-card--brand { --stat-accent: var(--c-brand); }
.stat-card--success { --stat-accent: var(--c-success); }
.stat-card--warning { --stat-accent: var(--c-warning); }
.stat-card--accent { --stat-accent: var(--c-accent); }
.stat-card--info { --stat-accent: var(--c-info); }

.stat-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  margin-bottom: var(--sp-3);
}

.stat-card__title {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.stat-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: var(--r-sm);
  font-size: var(--fs-md);
  color: var(--stat-accent);
  background: var(--c-bg-sunken);
}

.stat-card__value {
  display: flex;
  align-items: baseline;
  gap: 2px;
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  line-height: 1.25;
}

.stat-card__affix {
  font-size: var(--fs-base);
  color: var(--c-text-secondary);
  font-weight: var(--fw-normal);
}

.stat-card__spark {
  height: 28px;
  margin: var(--sp-2) 0 calc(-1 * var(--sp-1));
}

.stat-card__spark svg {
  width: 100%;
  height: 100%;
  display: block;
  overflow: visible;
}

.stat-card__foot {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  margin-top: var(--sp-3);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  min-height: 20px;
}

.stat-card__trend {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-weight: var(--fw-medium);
}

.stat-card__trend--up { color: var(--c-success); }
.stat-card__trend--down { color: var(--c-danger); }
</style>
