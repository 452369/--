<template>
  <div class="page">
    <PageHeader title="DM 绩效排行" sub-title="带本场次、营业额与评分的横向对比">
      <template #extra>
        <a-radio-group v-model:value="period" button-style="solid" @change="load">
          <a-radio-button value="MONTH">本月</a-radio-button>
          <a-radio-button value="QUARTER">本季</a-radio-button>
          <a-radio-button value="ALL">全部</a-radio-button>
        </a-radio-group>
        <a-button :loading="loading" @click="load">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
      </template>
    </PageHeader>

    <div class="grid grid-4">
      <StatCard title="榜单人数" :value="rows.length" suffix="人" tone="brand" :icon="TeamOutlined" :loading="loading" />
      <StatCard title="带本总场次" :value="totalSessions" suffix="场" tone="info" :icon="CalendarOutlined" :loading="loading" />
      <StatCard title="带本总营业额" :value="totalRevenue" format="money" prefix="¥" tone="success" :icon="AccountBookOutlined" :loading="loading" />
      <StatCard
        title="平均评分"
        :value="avgScore"
        :precision="2"
        tone="accent"
        :icon="StarOutlined"
        :loading="loading"
      />
    </div>

    <div class="grid grid-2">
      <ChartCard
        title="带本场次排行"
        sub-title="GET /dms/performance/ranking"
        :height="380"
        :option="barOption"
        :loading="loading"
        :error="errorMsg"
        :empty="!loading && !rows.length"
        @retry="load"
      />

      <ChartCard
        title="头部 DM 能力雷达"
        sub-title="以榜单首位 DM 的场次/营业额/评分/好评率归一化对比"
        :height="380"
        :option="radarOption"
        :loading="loading"
        :error="errorMsg"
        :empty="!loading && !rows.length"
        @retry="load"
      />
    </div>

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="rows.length"
      :page="1"
      :page-size="rows.length || 10"
      :show-column-setting="false"
      export-name="DM 绩效排行"
      :show-export="true"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ rows.length }} 位 DM</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'rank'">
          <span class="rank-badge" :class="rankClass(record.rank)">{{ record.rank }}</span>
        </template>
        <template v-else-if="column.key === 'level'">
          <StatusTag v-if="record.level" dict="dmLevel" :value="record.level" :dot="false" />
          <span v-else class="muted-2">—</span>
        </template>
        <template v-else-if="column.key === 'revenue'">
          <MoneyText :value="record.revenue" bold />
        </template>
        <template v-else-if="column.key === 'avgScore'">
          <span class="num">{{ Number(record.avgScore || 0).toFixed(2) }}</span>
        </template>
        <template v-else-if="column.key === 'progress'">
          <a-progress
            :percent="progressOf(record)"
            size="small"
            :stroke-color="CHART_COLORS.brand"
            :format="() => `${record.sessionCount} 场`"
          />
        </template>
      </template>
    </DataTable>
  </div>
</template>

<script setup lang="ts">
/** DM 绩效：排行表 + 横向条形图 + 头部 DM 雷达图 */
import { computed, onMounted, ref } from 'vue'
import {
  AccountBookOutlined,
  CalendarOutlined,
  ReloadOutlined,
  StarOutlined,
  TeamOutlined
} from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import DataTable from '@/components/DataTable.vue'
import StatCard from '@/components/StatCard.vue'
import ChartCard from '@/components/ChartCard.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import { getPerformanceRanking, type PerformanceItem } from '@/api/dm'
import { toNumber } from '@/utils/format'
import { CHART_COLORS, baseGrid, baseTooltip, categoryAxis, valueAxis } from '@/constants/chart'

interface RankRow {
  rank: number
  dmId?: number
  name: string
  level?: string
  sessionCount: number
  revenue: number
  avgScore: number
  goodRate: number
}

const period = ref('MONTH')
const loading = ref(false)
const errorMsg = ref('')
const rows = ref<RankRow[]>([])

async function load(): Promise<void> {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await getPerformanceRanking(period.value)
    const list = Array.isArray(res) ? res : []
    rows.value = list.map((item: PerformanceItem, index: number) => ({
      rank: toNumber(item.rank) || index + 1,
      dmId: item.dmId ?? item.id,
      name: String(item.stageName ?? item.dmName ?? `DM #${item.dmId ?? index}`),
      level: item.level,
      sessionCount: toNumber(item.sessionCount ?? item.totalSessions) ?? 0,
      revenue: toNumber(item.revenue) ?? 0,
      avgScore: toNumber(item.avgScore ?? item.avgRating ?? item.rating) ?? 0,
      goodRate: toNumber(item.goodRate) ?? 0
    }))
  } catch (e) {
    rows.value = []
    errorMsg.value = (e as Error).message || 'DM 绩效数据加载失败'
  } finally {
    loading.value = false
  }
}

const totalSessions = computed(() => rows.value.reduce((sum, item) => sum + item.sessionCount, 0))
const totalRevenue = computed(() => rows.value.reduce((sum, item) => sum + item.revenue, 0))
const avgScore = computed(() => {
  if (!rows.value.length) return 0
  return rows.value.reduce((sum, item) => sum + item.avgScore, 0) / rows.value.length
})
const maxSessions = computed(() => Math.max(1, ...rows.value.map((item) => item.sessionCount)))

const columns = [
  { title: '排名', key: 'rank', width: 80, align: 'center' },
  { title: 'DM', key: 'name', dataIndex: 'name', width: 140 },
  { title: '等级', key: 'level', dataIndex: 'level', width: 100 },
  { title: '带本场次', key: 'sessionCount', dataIndex: 'sessionCount', width: 120, align: 'right', sorter: true },
  { title: '占比', key: 'progress', width: 200 },
  { title: '营业额', key: 'revenue', dataIndex: 'revenue', width: 130, align: 'right', sorter: true },
  { title: '平均评分', key: 'avgScore', dataIndex: 'avgScore', width: 120, align: 'right' },
  { title: '好评率', key: 'goodRate', dataIndex: 'goodRate', width: 110, align: 'right' }
]

function rankClass(rank: number): string {
  if (rank === 1) return 'rank-badge--gold'
  if (rank === 2) return 'rank-badge--silver'
  if (rank === 3) return 'rank-badge--bronze'
  return ''
}

function progressOf(record: RankRow): number {
  return Math.round((record.sessionCount / maxSessions.value) * 100)
}

/* ---------------------- 图表 ---------------------- */
const barOption = computed(() => {
  const sorted = [...rows.value].sort((a, b) => a.sessionCount - b.sessionCount)
  return {
    color: [CHART_COLORS.brand],
    tooltip: baseTooltip({ axisPointer: { type: 'shadow' } }),
    grid: baseGrid({ top: 16, right: 40, left: 8 }),
    xAxis: valueAxis({ name: '场次', nameTextStyle: { color: CHART_COLORS.textTertiary } }),
    yAxis: categoryAxis(
      sorted.map((item) => item.name),
      { axisLabel: { color: CHART_COLORS.textSecondary, fontSize: 12 } }
    ),
    series: [
      {
        name: '带本场次',
        type: 'bar',
        data: sorted.map((item) => item.sessionCount),
        barWidth: 14,
        itemStyle: { color: CHART_COLORS.brand, borderRadius: [0, 6, 6, 0] },
        label: { show: true, position: 'right', color: CHART_COLORS.textSecondary, fontSize: 12 }
      }
    ]
  }
})

const radarOption = computed(() => {
  const top = rows.value[0]
  if (!top) return null
  const maxRevenue = Math.max(1, ...rows.value.map((item) => item.revenue))
  const maxScore = 5
  const maxGood = Math.max(1, ...rows.value.map((item) => item.goodRate))
  return {
    color: [CHART_COLORS.brand],
    tooltip: { trigger: 'item', backgroundColor: CHART_COLORS.panel, borderColor: CHART_COLORS.axis, textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 } },
    radar: {
      radius: '62%',
      center: ['50%', '54%'],
      indicator: [
        { name: '带本场次', max: maxSessions.value },
        { name: '营业额', max: maxRevenue },
        { name: '平均评分', max: maxScore },
        { name: '好评率', max: maxGood }
      ],
      axisName: { color: CHART_COLORS.textSecondary, fontSize: 12 },
      splitLine: { lineStyle: { color: CHART_COLORS.split } },
      splitArea: { areaStyle: { color: [CHART_COLORS.panel, CHART_COLORS.sunken] } },
      axisLine: { lineStyle: { color: CHART_COLORS.axis } }
    },
    series: [
      {
        type: 'radar',
        data: [
          {
            value: [top.sessionCount, top.revenue, top.avgScore, top.goodRate],
            name: top.name,
            areaStyle: { color: CHART_COLORS.brandAreaFrom },
            lineStyle: { color: CHART_COLORS.brand, width: 2 },
            itemStyle: { color: CHART_COLORS.brand }
          }
        ]
      }
    ]
  }
})

onMounted(() => {
  void load()
})
</script>

<style scoped>
.rank-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: var(--r-full);
  background: var(--c-bg-sunken);
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  font-weight: var(--fw-semibold);
}

.rank-badge--gold { background: var(--c-gold-soft); color: var(--c-warning); }
.rank-badge--silver { background: var(--c-bg-sunken); color: var(--c-text-secondary); }
.rank-badge--bronze { background: var(--c-warning-soft); color: var(--c-warning); }
</style>
