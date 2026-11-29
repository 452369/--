<template>
  <section class="chart-card">
    <header class="chart-card__head">
      <div class="chart-card__titles">
        <h3 class="chart-card__title">{{ title }}</h3>
        <p v-if="subTitle" class="chart-card__sub">{{ subTitle }}</p>
      </div>
      <div class="chart-card__extra">
        <slot name="extra" />
      </div>
    </header>

    <div class="chart-card__body" :style="{ height: `${height}px` }">
      <div v-if="loading" class="chart-card__center" aria-busy="true">
        <a-spin tip="图表加载中..." />
      </div>
      <ErrorState v-else-if="error" :message="error" @retry="emit('retry')" />
      <EmptyState
        v-else-if="empty || !hasOption"
        title="暂无统计数据"
        description="当前时间范围内没有可展示的数据"
      />
      <div v-show="!loading && !error && !empty && hasOption" ref="chartRef" class="chart-card__canvas" />
    </div>

    <footer v-if="$slots.footer" class="chart-card__foot">
      <slot name="footer" />
    </footer>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { ECHARTS_THEME_NAME, registerEchartsTheme } from '@/styles/echarts-theme'
import EmptyState from './EmptyState.vue'
import ErrorState from './ErrorState.vue'

/** ECharts 容器：负责初始化、选项更新、resize 与空/加载/错误态 */
interface Props {
  title: string
  subTitle?: string
  /** 图表高度（px） */
  height?: number
  option?: any
  loading?: boolean
  error?: string
  empty?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  subTitle: '',
  height: 320,
  option: null,
  loading: false,
  error: '',
  empty: false
})

const emit = defineEmits<{ (e: 'retry'): void }>()

const chartRef = ref<HTMLDivElement | null>(null)
let chart: ReturnType<typeof echarts.init> | null = null

// 主题只需注册一次，所有 ChartCard 共用
registerEchartsTheme()
let observer: ResizeObserver | null = null

const hasOption = computed(() => !!props.option)

/**
 * 统一关闭坐标轴刻度对齐。
 * 双轴（金额 / 数量）量级差异大时，ECharts 自动对齐会打印
 * "The ticks may be not readable when set min: 0, max: N and alignTicks: true"，
 * 业务上两轴无需严格对齐，这里在渲染前统一抹掉。
 */
function withAxisFix(option: any): any {
  if (!option || typeof option !== 'object') return option
  const patch = (axis: any) => {
    if (Array.isArray(axis)) return axis.map((item) => ({ ...item, alignTicks: false }))
    if (axis && typeof axis === 'object') return { ...axis, alignTicks: false }
    return axis
  }
  const next = { ...option }
  if (next.xAxis) next.xAxis = patch(next.xAxis)
  if (next.yAxis) next.yAxis = patch(next.yAxis)
  return next
}

/**
 * 渲染图表。
 * 注意：容器在 loading / empty 时被 v-show 隐藏（display:none），此时 clientWidth/Height 为 0，
 * ECharts 会按 0 尺寸建实例并告警 "Can't get DOM width or height"，之后即使显示也画不出来。
 * 因此必须等容器真正有尺寸再初始化；容器变可见时由 ResizeObserver 兜底重试。
 */
function render(): void {
  const el = chartRef.value
  if (!el || !props.option) return
  if (!el.clientWidth || !el.clientHeight) return
  if (!chart || chart.isDisposed()) {
    chart = echarts.init(el, ECHARTS_THEME_NAME)
  }
  chart.setOption(withAxisFix(props.option), true)
  chart.resize()
}

async function refresh(): Promise<void> {
  await nextTick()
  render()
}

function handleWindowResize(): void {
  if (!chart || chart.isDisposed()) return
  chart.resize()
}

onMounted(async () => {
  await refresh()
  const el = chartRef.value
  if (el && typeof ResizeObserver !== 'undefined') {
    observer = new ResizeObserver(() => {
      // 首次从隐藏切到可见时 chart 还不存在，这里补一次初始化
      if (!chart || chart.isDisposed()) {
        if (props.option && !props.loading && !props.error && !props.empty) render()
        return
      }
      chart.resize()
    })
    observer.observe(el)
  }
  window.addEventListener('resize', handleWindowResize)
})

watch(
  () => [props.option, props.loading, props.error, props.empty],
  async () => {
    if (props.loading || props.error || props.empty || !props.option) return
    await refresh()
  },
  { deep: true }
)

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleWindowResize)
  observer?.disconnect()
  observer = null
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.chart-card {
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  box-shadow: var(--sh-1);
  padding: var(--sp-5);
  display: flex;
  flex-direction: column;
}

.chart-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-3);
  margin-bottom: var(--sp-3);
}

.chart-card__title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.chart-card__sub {
  margin: var(--sp-1) 0 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.chart-card__extra {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.chart-card__body {
  position: relative;
  width: 100%;
  min-height: 180px;
}

.chart-card__canvas { width: 100%; height: 100%; }

.chart-card__center {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}

.chart-card__foot {
  margin-top: var(--sp-3);
  padding-top: var(--sp-3);
  border-top: 1px solid var(--c-border);
}

/* 空/错误态在图表容器内垂直居中 */
.chart-card__body :deep(.empty-state),
.chart-card__body :deep(.error-state) {
  height: 100%;
  padding-top: 0;
  padding-bottom: 0;
}
</style>
