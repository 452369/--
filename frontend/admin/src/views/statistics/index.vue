<template>
  <div class="page">
    <PageHeader title="经营统计" sub-title="营业额趋势、上座率、DM 绩效、热销剧本与复购率分析">
      <template #extra>
        <a-range-picker
          v-model:value="dateRange"
          value-format="YYYY-MM-DD"
          :allow-clear="false"
          @change="reload"
        />
        <a-select v-model:value="metric" style="width: 140px" :options="metricOptions" @change="reload" />
        <a-button :loading="anyLoading" @click="reload">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
        <a-button v-perm="'statistics:export'" @click="rebuildOpen = true">
          <template #icon><DatabaseOutlined /></template>
          重建快照
        </a-button>
      </template>
    </PageHeader>

    <!-- 复购率指标卡 -->
    <div class="grid grid-4">
      <StatCard
        title="复购率"
        :value="repeatRate"
        :precision="2"
        suffix="%"
        tone="brand"
        :icon="RiseOutlined"
        :loading="store.loading.repeat"
        footer="累计到店场次 > 1 的会员占比"
      />
      <StatCard
        title="复购会员数"
        :value="repeatMembers"
        suffix="人"
        tone="success"
        :icon="TeamOutlined"
        :loading="store.loading.repeat"
      />
      <StatCard
        title="消费会员数"
        :value="consumeMembers"
        suffix="人"
        tone="info"
        :icon="UserOutlined"
        :loading="store.loading.repeat"
      />
      <StatCard
        title="首购会员数"
        :value="firstTimeMembers"
        suffix="人"
        tone="accent"
        :icon="UserAddOutlined"
        :loading="store.loading.repeat"
      />
    </div>

    <div class="grid grid-2">
      <ChartCard
        title="营业额趋势"
        :sub-title="`GET /statistics/trend?metric=${metric}`"
        :height="320"
        :option="trendOption"
        :loading="store.loading.trend"
        :error="store.errors.trend"
        :empty="!store.loading.trend && !store.trend.length"
        @retry="() => store.fetchTrend(query)"
      />

      <ChartCard
        title="上座率"
        sub-title="GET /statistics/occupancy（按场次 / 时段）"
        :height="320"
        :option="occupancyOption"
        :loading="store.loading.occupancy"
        :error="store.errors.occupancy"
        :empty="!store.loading.occupancy && !store.occupancy.length"
        @retry="() => store.fetchOccupancy(query)"
      />
    </div>

    <div class="grid grid-2">
      <ChartCard
        title="DM 绩效排行"
        sub-title="GET /statistics/dm-ranking（按带本场次降序）"
        :height="360"
        :option="dmRankOption"
        :loading="store.loading.dmRanking"
        :error="store.errors.dmRanking"
        :empty="!store.loading.dmRanking && !store.dmRanking.length"
        @retry="() => store.fetchDmRanking(query)"
      />

      <ChartCard
        title="热销剧本占比"
        sub-title="GET /statistics/hot-scripts（Top N 场次占比）"
        :height="360"
        :option="hotScriptOption"
        :loading="store.loading.hotScripts"
        :error="store.errors.hotScripts"
        :empty="!store.loading.hotScripts && !store.hotScripts.length"
        @retry="() => store.fetchHotScripts(query)"
      />
    </div>

    <!-- 排行榜表格 -->
    <div class="grid grid-2">
      <section class="app-card">
        <header class="stat-head">
          <h3 class="stat-head__title">DM 绩效明细</h3>
          <a-tag color="purple">{{ store.dmRanking.length }} 位 DM</a-tag>
        </header>
        <SkeletonTable v-if="store.loading.dmRanking" :rows="5" :columns="5" />
        <ErrorState v-else-if="store.errors.dmRanking" :message="store.errors.dmRanking" @retry="() => store.fetchDmRanking(query)" />
        <EmptyState v-else-if="!store.dmRanking.length" title="暂无 DM 绩效数据" />
        <a-table v-else :data-source="store.dmRanking" :columns="dmColumns" :pagination="false" row-key="rank" size="small">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'revenue'">
              <MoneyText :value="record.revenue" bold />
            </template>
            <template v-else-if="column.key === 'avgScore'">
              <span class="num">{{ Number(record.avgScore || 0).toFixed(2) }}</span>
            </template>
          </template>
        </a-table>
      </section>

      <section class="app-card">
        <header class="stat-head">
          <h3 class="stat-head__title">热销剧本明细</h3>
          <a-tag color="purple">{{ store.hotScripts.length }} 个剧本</a-tag>
        </header>
        <SkeletonTable v-if="store.loading.hotScripts" :rows="5" :columns="4" />
        <ErrorState v-else-if="store.errors.hotScripts" :message="store.errors.hotScripts" @retry="() => store.fetchHotScripts(query)" />
        <EmptyState v-else-if="!store.hotScripts.length" title="暂无热销剧本数据" />
        <a-table v-else :data-source="store.hotScripts" :columns="scriptColumns" :pagination="false" row-key="rank" size="small">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'revenue'">
              <MoneyText :value="record.revenue" />
            </template>
          </template>
        </a-table>
      </section>
    </div>

    <!-- 复购构成 -->
    <section class="app-card">
      <header class="stat-head">
        <h3 class="stat-head__title">复购构成</h3>
        <span class="muted-2">GET /statistics/repeat</span>
      </header>
      <SkeletonTable v-if="store.loading.repeat" :rows="3" :columns="3" />
      <ErrorState v-else-if="store.errors.repeat" :message="store.errors.repeat" @retry="() => store.fetchRepeat(query)" />
      <div v-else class="repeat-grid">
        <div v-for="item in repeatDistribution" :key="item.label" class="repeat-item">
          <div class="repeat-item__label">{{ item.label }}</div>
          <div class="repeat-item__value num">{{ formatNumber(item.value) }}</div>
          <a-progress
            :percent="repeatPercent(item.value)"
            :stroke-color="item.color"
            size="small"
            :show-info="false"
          />
        </div>
      </div>
    </section>

    <!-- 重建快照 -->
    <ConfirmModal
      v-model:open="rebuildOpen"
      title="重建统计快照"
      ok-text="开始重建"
      :confirm-loading="rebuildLoading"
      @confirm="onRebuild"
    >
      <p class="muted">将重新计算指定日期的经营统计快照（POST /statistics/rebuild）。</p>
      <a-date-picker v-model:value="rebuildDate" value-format="YYYY-MM-DD" style="width: 100%" />
    </ConfirmModal>
  </div>
</template>

<script setup lang="ts">
/** 经营统计：ECharts 真实渲染（趋势 / 上座率 / DM 排行 / 热销剧本）+ 复购率指标 */
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import {
  DatabaseOutlined,
  ReloadOutlined,
  RiseOutlined,
  TeamOutlined,
  UserAddOutlined,
  UserOutlined
} from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import ChartCard from '@/components/ChartCard.vue'
import MoneyText from '@/components/MoneyText.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import ConfirmModal from '@/components/ConfirmModal.vue'
import { useStatisticsStore } from '@/stores/statistics'
import { rebuildStatistics } from '@/api/statistics'
import { formatNumber, toNumber } from '@/utils/format'
import { CHART_COLORS, CHART_PALETTE, baseGrid, baseLegend, baseTooltip, categoryAxis, valueAxis } from '@/constants/chart'
import { toast } from '@/utils/feedback'

const store = useStatisticsStore()

const dateRange = ref<string[]>([
  dayjs().subtract(13, 'day').format('YYYY-MM-DD'),
  dayjs().format('YYYY-MM-DD')
])
// metric 取值必须与后端 StatMetric 枚举一致（REVENUE/ORDER_COUNT/SESSION_COUNT/OCCUPANCY_RATE），
// 否则后端 of() 匹配不到会静默按营业额计算，四个指标会画出同一条曲线。
const metric = ref('REVENUE')

const metricOptions = [
  { label: '营业额', value: 'REVENUE' },
  { label: '订单数', value: 'ORDER_COUNT' },
  { label: '场次数', value: 'SESSION_COUNT' },
  { label: '上座率', value: 'OCCUPANCY_RATE' }
]

// 后端统计接口统一用 start / end（不是 startDate / endDate）
const query = computed(() => ({
  start: dateRange.value[0],
  end: dateRange.value[1],
  metric: metric.value
}))

const anyLoading = computed(() => Object.values(store.loading).some(Boolean))

/* ---------------------- 复购 ---------------------- */
const repeatRate = computed(() => toNumber(store.repeat?.repeatRate) ?? 0)
const repeatMembers = computed(() => toNumber(store.repeat?.repeatMembers) ?? 0)
const consumeMembers = computed(() => toNumber(store.repeat?.consumeMembers) ?? 0)
const firstTimeMembers = computed(() => {
  const direct = toNumber(store.repeat?.firstTimeMembers)
  if (direct !== null) return direct
  return Math.max(0, consumeMembers.value - repeatMembers.value)
})

const repeatDistribution = computed(() => {
  const list = store.repeat?.distribution
  if (Array.isArray(list) && list.length) {
    return list.map((item, index) => ({
      label: String(item.label ?? `分类 ${index + 1}`),
      value: Number(item.value ?? 0),
      color: CHART_PALETTE[index % CHART_PALETTE.length]
    }))
  }
  return [
    { label: '复购会员', value: repeatMembers.value, color: CHART_COLORS.brand },
    { label: '首购会员', value: firstTimeMembers.value, color: CHART_COLORS.info },
    { label: '消费会员总数', value: consumeMembers.value, color: CHART_COLORS.success }
  ]
})

const repeatMax = computed(() => Math.max(1, ...repeatDistribution.value.map((item) => item.value)))

function repeatPercent(value: number): number {
  return Math.round((value / repeatMax.value) * 100)
}

/* ---------------------- 图表配置 ---------------------- */
const trendOption = computed(() => {
  const dates = store.trend.map((item) => item.date)
  const values = store.trend.map((item) => item.value)
  const isMoney = metric.value === 'revenue'
  return {
    color: [CHART_COLORS.brand],
    tooltip: baseTooltip({
      valueFormatter: (value: number) => (isMoney ? `¥${Number(value).toFixed(2)}` : String(value))
    }),
    legend: baseLegend({ data: ['趋势值'] }),
    grid: baseGrid({ top: 40 }),
    xAxis: categoryAxis(dates, { boundaryGap: false }),
    yAxis: valueAxis(),
    series: [
      {
        name: '趋势值',
        type: 'line',
        smooth: true,
        showSymbol: true,
        symbolSize: 6,
        data: values,
        lineStyle: { width: 3, color: CHART_COLORS.brand },
        itemStyle: { color: CHART_COLORS.brand },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: CHART_COLORS.brandAreaFrom },
              { offset: 1, color: CHART_COLORS.brandAreaTo }
            ]
          }
        }
      }
    ]
  }
})

const occupancyOption = computed(() => ({
  color: [CHART_COLORS.info],
  tooltip: baseTooltip({ valueFormatter: (value: number) => `${Number(value).toFixed(2)}%` }),
  grid: baseGrid({ top: 24 }),
  xAxis: categoryAxis(store.occupancy.map((item) => item.name), { axisLabel: { color: CHART_COLORS.textTertiary, fontSize: 12, interval: 0, rotate: store.occupancy.length > 8 ? 30 : 0 } }),
  yAxis: valueAxis({ max: 100, axisLabel: { color: CHART_COLORS.textTertiary, fontSize: 12, formatter: '{value}%' } }),
  series: [
    {
      name: '上座率',
      type: 'bar',
      barMaxWidth: 28,
      data: store.occupancy.map((item) => item.value),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: CHART_COLORS.brand },
            { offset: 1, color: CHART_COLORS.brandHover }
          ]
        }
      },
      label: { show: true, position: 'top', color: CHART_COLORS.textSecondary, fontSize: 11, formatter: '{c}%' }
    }
  ]
}))

const dmRankOption = computed(() => {
  const sorted = [...store.dmRanking].sort((a, b) => a.sessionCount - b.sessionCount)
  return {
    color: [CHART_COLORS.brand],
    tooltip: baseTooltip({ axisPointer: { type: 'shadow' } }),
    grid: baseGrid({ top: 16, right: 48 }),
    xAxis: valueAxis({ name: '场次' }),
    yAxis: categoryAxis(sorted.map((item) => item.name)),
    series: [
      {
        name: '带本场次',
        type: 'bar',
        barMaxWidth: 16,
        data: sorted.map((item) => item.sessionCount),
        itemStyle: { color: CHART_COLORS.brand, borderRadius: [0, 6, 6, 0] },
        label: { show: true, position: 'right', color: CHART_COLORS.textSecondary, fontSize: 12 }
      }
    ]
  }
})

const hotScriptOption = computed(() => ({
  color: CHART_PALETTE,
  tooltip: {
    trigger: 'item',
    backgroundColor: CHART_COLORS.panel,
    borderColor: CHART_COLORS.axis,
    textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 },
    formatter: '{b}<br/>场次：{c}（{d}%）'
  },
  legend: baseLegend({ orient: 'vertical', right: 8, top: 'middle', type: 'scroll' }),
  series: [
    {
      name: '热销剧本',
      type: 'pie',
      radius: ['42%', '68%'],
      center: ['38%', '52%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: CHART_COLORS.panel, borderWidth: 2 },
      label: { show: false },
      labelLine: { show: false },
      emphasis: { label: { show: true, fontSize: 14, fontWeight: 600, color: CHART_COLORS.textPrimary } },
      data: store.hotScripts.map((item) => ({ name: item.name, value: item.salesCount || 1 }))
    }
  ]
}))

/* ---------------------- 表格列 ---------------------- */
const dmColumns = [
  { title: '排名', key: 'rank', dataIndex: 'rank', width: 70, align: 'center' },
  { title: 'DM', key: 'name', dataIndex: 'name', width: 120 },
  { title: '带本场次', key: 'sessionCount', dataIndex: 'sessionCount', width: 110, align: 'right' },
  { title: '营业额', key: 'revenue', dataIndex: 'revenue', width: 120, align: 'right' },
  { title: '平均评分', key: 'avgScore', dataIndex: 'avgScore', width: 110, align: 'right' }
]

const scriptColumns = [
  { title: '排名', key: 'rank', dataIndex: 'rank', width: 70, align: 'center' },
  { title: '剧本', key: 'name', dataIndex: 'name' },
  { title: '场次', key: 'salesCount', dataIndex: 'salesCount', width: 90, align: 'right' },
  { title: '营业额', key: 'revenue', dataIndex: 'revenue', width: 120, align: 'right' }
]

/* ---------------------- 数据与重建 ---------------------- */
function reload(): void {
  void store.fetchAll(query.value)
}

const rebuildOpen = ref(false)
const rebuildLoading = ref(false)
const rebuildDate = ref(dayjs().format('YYYY-MM-DD'))

async function onRebuild(): Promise<void> {
  if (!rebuildDate.value) {
    toast.warning('请选择需要重建的日期')
    return
  }
  rebuildLoading.value = true
  try {
    await rebuildStatistics(rebuildDate.value)
    toast.success('快照重建完成')
    rebuildOpen.value = false
    reload()
  } catch {
    /* 拦截器已提示 */
  } finally {
    rebuildLoading.value = false
  }
}

onMounted(() => {
  reload()
})
</script>

<style scoped>
.stat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  margin-bottom: var(--sp-3);
}

.stat-head__title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.repeat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--sp-5);
}

.repeat-item__label {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.repeat-item__value {
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  margin: var(--sp-1) 0 var(--sp-2);
}
</style>
