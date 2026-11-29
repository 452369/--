<template>
  <div class="page">
    <PageHeader title="工作台" :sub-title="`${today} · 欢迎回来，${userStore.nickname}`">
      <template #extra>
        <a-button :loading="overviewLoading" @click="refreshAll">
          <template #icon><ReloadOutlined /></template>
          刷新数据
        </a-button>
      </template>
    </PageHeader>

    <!-- 概览指标卡 ×4（GET /statistics/overview） -->
    <div class="grid grid-4">
      <StatCard
        title="今日营业额"
        :value="todayStat('revenue')"
        format="money"
        prefix="¥"
        :trend="trendOf('revenue')"
        trend-label="较昨日"
        tone="brand"
        :icon="AccountBookOutlined"
        :loading="overviewLoading"
        :spark="sparks.revenue"
      />
      <StatCard
        title="今日场次"
        :value="todayStat('sessionCount')"
        suffix="场"
        :trend="trendOf('sessionCount')"
        trend-label="较昨日"
        tone="info"
        :icon="CalendarOutlined"
        :loading="overviewLoading"
        :spark="sparks.sessions"
      />
      <StatCard
        title="今日上座率"
        :value="todayStat('occupancyRate')"
        format="percent"
        :precision="1"
        suffix="%"
        :trend="trendOf('occupancyRate')"
        trend-label="较昨日"
        tone="success"
        :icon="PieChartOutlined"
        :loading="overviewLoading"
        :spark="sparks.occupancy"
      />
      <StatCard
        title="今日新增会员"
        :value="todayStat('newMemberCount')"
        suffix="人"
        :trend="trendOf('newMemberCount')"
        trend-label="较昨日"
        tone="accent"
        :icon="TeamOutlined"
        :loading="overviewLoading"
        :spark="sparks.members"
      />
    </div>

    <div class="dashboard__main">
      <!-- 近 7 日营业额趋势（GET /statistics/trend） -->
      <ChartCard
        title="近 7 日营业额趋势"
        sub-title="数据来源：/statistics/trend?metric=revenue"
        :height="240"
        :option="trendOption"
        :loading="trendLoading"
        :error="trendError"
        :empty="!trendLoading && !trend.length"
        @retry="loadTrend"
      >
        <template #extra>
          <a-radio-group v-model:value="trendDays" size="small" button-style="solid" @change="loadTrend">
            <a-radio-button :value="7">7 天</a-radio-button>
            <a-radio-button :value="14">14 天</a-radio-button>
          </a-radio-group>
        </template>
      </ChartCard>

      <!-- 今日场次时间轴 -->
      <section class="app-card dashboard__timeline">
        <header class="dashboard__card-head">
          <h3 class="dashboard__card-title">今日场次时间轴</h3>
          <a-button type="link" size="small" @click="router.push('/sessions')">全部场次</a-button>
        </header>

        <a-skeleton v-if="sessionLoading" active :paragraph="{ rows: 5 }" />

        <ErrorState
          v-else-if="sessionError"
          :message="sessionError"
          :loading="sessionLoading"
          @retry="loadSessions"
        />

        <EmptyState v-else-if="!sessions.length" title="今日暂无场次" description="可在「场次管理」中手动开台" />

        <a-timeline v-else class="dashboard__timeline-list">
          <a-timeline-item
            v-for="item in sessions"
            :key="item.id"
            :color="timelineColor(item.status)"
          >
            <div class="dashboard__session">
              <div class="dashboard__session-main">
                <span class="dashboard__session-time num">
                  {{ formatTime(item.startTime) }} - {{ formatTime(item.endTime) }}
                </span>
                <span class="dashboard__session-name">{{ item.scriptName || `剧本 #${item.scriptId}` }}</span>
                <StatusTag dict="session" :value="item.status" />
              </div>
              <div class="dashboard__session-meta">
                <span>房间：{{ item.roomName || '待分配' }}</span>
                <span>DM：{{ item.dmName || '未安排' }}</span>
                <span class="num">上座 {{ item.seatSold }}/{{ item.seatTotal }}</span>
                <MoneyText :value="item.revenueAmount" />
              </div>
            </div>
          </a-timeline-item>
        </a-timeline>
      </section>
    </div>

    <!-- 待办列表 -->
    <div class="grid grid-2">
      <section class="app-card">
        <header class="dashboard__card-head">
          <h3 class="dashboard__card-title">待核销场次</h3>
          <a-tag color="orange">{{ pendingCheckin.length }}</a-tag>
        </header>
        <a-skeleton v-if="sessionLoading" active :paragraph="{ rows: 3 }" />
        <EmptyState
          v-else-if="!pendingCheckin.length"
          title="暂无待核销场次"
          description="所有已确认场次均已完成核销"
        />
        <ul v-else class="dashboard__todo">
          <li v-for="item in pendingCheckin" :key="item.id" class="dashboard__todo-item">
            <div class="dashboard__todo-main">
              <span class="dashboard__todo-title">{{ item.scriptName || `剧本 #${item.scriptId}` }}</span>
              <span class="muted-2 num">{{ formatTime(item.startTime) }} · {{ item.roomName || '待分配' }}</span>
            </div>
            <a-button type="link" size="small" @click="router.push('/sessions')">去核销</a-button>
          </li>
        </ul>
      </section>

      <section class="app-card">
        <header class="dashboard__card-head">
          <h3 class="dashboard__card-title">待办订单</h3>
          <a-tag color="red">{{ todoOrders.length }}</a-tag>
        </header>
        <a-skeleton v-if="orderLoading" active :paragraph="{ rows: 3 }" />
        <ErrorState v-else-if="orderError" :message="orderError" @retry="loadOrders" />
        <EmptyState v-else-if="!todoOrders.length" title="暂无待处理订单" description="待支付与退款订单会展示在这里" />
        <ul v-else class="dashboard__todo">
          <li v-for="item in todoOrders" :key="item.id" class="dashboard__todo-item">
            <div class="dashboard__todo-main">
              <span class="dashboard__todo-title num">{{ item.orderNo }}</span>
              <span class="muted-2">{{ item.contactName }} · {{ item.scriptName || `剧本 #${item.scriptId}` }}</span>
            </div>
            <div class="dashboard__todo-side">
              <MoneyText :value="item.payAmount" bold />
              <StatusTag dict="order" :value="item.status" />
            </div>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
/** 工作台：概览卡片 + 趋势迷你图 + 今日场次时间轴 + 待办列表 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  AccountBookOutlined,
  CalendarOutlined,
  PieChartOutlined,
  ReloadOutlined,
  TeamOutlined
} from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import ChartCard from '@/components/ChartCard.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import { useUserStore } from '@/stores/user'
import { useStatisticsStore } from '@/stores/statistics'
import { pageSessions, type SessionItem } from '@/api/session'
import { pageOrders, type OrderItem } from '@/api/order'
import { getTrend } from '@/api/statistics'
import { formatTime, toNumber } from '@/utils/format'
import { CHART_COLORS, baseGrid, baseTooltip, categoryAxis, valueAxis } from '@/constants/chart'

const router = useRouter()
const userStore = useUserStore()
const statisticsStore = useStatisticsStore()

const today = dayjs().format('YYYY年MM月DD日')
const trendDays = ref(7)

/* ---------------------- 概览 ---------------------- */
const overviewLoading = computed(() => statisticsStore.loading.overview)
const overview = computed(() => statisticsStore.overview)

/** 后端字段别名：overview 返回扁平结构（todaySessions / todayOccupancy / todayNewMembers），
 *  而页面使用的是统计口径命名，这里统一收敛 */
const FIELD_ALIAS: Record<string, string[]> = {
  revenue: ['revenue'],
  sessionCount: ['sessionCount', 'sessions'],
  occupancyRate: ['occupancyRate', 'occupancy'],
  newMemberCount: ['newMemberCount', 'newMembers', 'newMember']
}

function blockOf(key: 'today' | 'week'): Record<string, any> {
  const data = overview.value as Record<string, any> | null
  if (!data) return {}
  const nested = data[key]
  if (nested && typeof nested === 'object') return nested as Record<string, any>
  // 扁平结构：todayRevenue -> { revenue }，weekRevenue -> { revenue }
  const out: Record<string, any> = {}
  Object.keys(data).forEach((k) => {
    if (!k.startsWith(key) || k.length === key.length) return
    const raw = k.slice(key.length)
    out[raw.charAt(0).toLowerCase() + raw.slice(1)] = data[k]
  })
  return out
}

/** 按别名逐个尝试取值，全部缺失时返回 null（便于环比逻辑判断） */
function pick(block: Record<string, any>, field: string): number | null {
  const keys = FIELD_ALIAS[field] ?? [field]
  for (const k of keys) {
    const v = toNumber(block[k])
    if (v !== null) return v
  }
  return null
}

function todayStat(field: string): number {
  return pick(blockOf('today'), field) ?? 0
}

/** 环比：优先使用后端返回的 xxxCompare / xxxTrend / xxxGrowth 字段，否则用本周均值近似 */
function trendOf(field: string): number | null {
  const todayBlock = blockOf('today')
  const weekBlock = blockOf('week')
  const direct = toNumber(
    todayBlock[`${field}Compare`] ?? todayBlock[`${field}Trend`] ?? todayBlock[`${field}Growth`]
  )
  if (direct !== null) return direct
  // 后端营业额环比直接给 revenueGrowth（今日 vs 昨日）
  if (field === 'revenue') {
    const growth = toNumber((overview.value as Record<string, any> | null)?.revenueGrowth)
    if (growth !== null) return growth
  }
  const weekValue = pick(weekBlock, field)
  const todayValue = pick(todayBlock, field) ?? 0
  if (weekValue === null || weekValue <= 0) return null
  return ((todayValue - weekValue) / weekValue) * 100
}

/* ---------------------- 趋势 ---------------------- */
const trendLoading = computed(() => statisticsStore.loading.trend)
const trendError = computed(() => statisticsStore.errors.trend)
const trend = computed(() => statisticsStore.trend)

const trendOption = computed(() => {
  const dates = trend.value.map((item) => item.date)
  const values = trend.value.map((item) => item.value)
  return {
    color: [CHART_COLORS.brand],
    tooltip: baseTooltip({
      valueFormatter: (value: number) => `¥${Number(value).toFixed(2)}`
    }),
    grid: baseGrid({ top: 16, right: 24 }),
    xAxis: categoryAxis(dates, {
      boundaryGap: false,
      axisLabel: { color: CHART_COLORS.textTertiary, fontSize: 12, formatter: (v: string) => v.slice(5) }
    }),
    yAxis: valueAxis(),
    series: [
      {
        name: '营业额',
        type: 'line',
        smooth: true,
        showSymbol: false,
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

/* ---------------------- 今日场次 ---------------------- */
const sessions = ref<SessionItem[]>([])
const sessionLoading = ref(false)
const sessionError = ref('')

async function loadSessions(): Promise<void> {
  sessionLoading.value = true
  sessionError.value = ''
  try {
    const res = await pageSessions({ page: 1, size: 20, date: dayjs().format('YYYY-MM-DD') })
    sessions.value = res.records ?? []
  } catch (e) {
    sessions.value = []
    sessionError.value = (e as Error).message || '今日场次加载失败'
  } finally {
    sessionLoading.value = false
  }
}

const pendingCheckin = computed(() => sessions.value.filter((item) => item.status === 'CONFIRMED'))

function timelineColor(status: string): string {
  if (status === 'FINISHED') return 'green'
  if (status === 'CANCELLED') return 'gray'
  if (status === 'PLAYING') return 'blue'
  return 'purple'
}

/* ---------------------- 待办订单 ---------------------- */
const orders = ref<OrderItem[]>([])
const orderLoading = ref(false)
const orderError = ref('')

async function loadOrders(): Promise<void> {
  orderLoading.value = true
  orderError.value = ''
  try {
    const [pending, refunded] = await Promise.all([
      pageOrders({ page: 1, size: 5, status: 'PENDING_PAY' }),
      pageOrders({ page: 1, size: 5, status: 'REFUNDED' })
    ])
    orders.value = [...(pending.records ?? []), ...(refunded.records ?? [])].slice(0, 6)
  } catch (e) {
    orders.value = []
    orderError.value = (e as Error).message || '待办订单加载失败'
  } finally {
    orderLoading.value = false
  }
}

const todoOrders = computed(() => orders.value)

/* ---------------------- 初始化 ---------------------- */
async function loadOverview(): Promise<void> {
  try {
    await statisticsStore.fetchOverview()
  } catch {
    /* 错误由 store 记录 */
  }
}

/** 四张指标卡的迷你趋势（近 7 日），与主趋势图共用同一接口 */
const sparks = ref<Record<string, number[]>>({})

const SPARK_METRICS: Record<string, string> = {
  revenue: 'REVENUE',
  sessions: 'SESSION_COUNT',
  occupancy: 'OCCUPANCY_RATE',
  members: 'NEW_MEMBER'
}

async function loadSparks(): Promise<void> {
  const entries = Object.entries(SPARK_METRICS)
  const results = await Promise.allSettled(
    entries.map(([, metric]) => getTrend({ metric, days: 7 }))
  )
  const next: Record<string, number[]> = {}
  results.forEach((result, index) => {
    if (result.status !== 'fulfilled') return
    const rows = (result.value as unknown as Array<{ value?: number | string }>) ?? []
    const values = rows.map((row) => toNumber(row.value) ?? 0)
    if (values.length >= 2) next[entries[index][0]] = values
  })
  sparks.value = next
}

async function loadTrend(): Promise<void> {
  try {
    await statisticsStore.fetchTrend({ metric: 'revenue', days: trendDays.value })
  } catch {
    /* 错误由 store 记录 */
  }
}

function refreshAll(): void {
  void loadOverview()
  void loadTrend()
  void loadSparks()
  void loadSessions()
  void loadOrders()
}

onMounted(() => {
  refreshAll()
})
</script>

<style scoped>
.dashboard__main {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
  gap: var(--sp-4);
}

@media (max-width: 1439px) {
  .dashboard__main { grid-template-columns: 1fr; }
}

.dashboard__card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  margin-bottom: var(--sp-3);
}

.dashboard__card-title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.dashboard__timeline { min-height: 240px; }

.dashboard__timeline-list { padding-top: var(--sp-1); }

.dashboard__session {
  display: flex;
  flex-direction: column;
  gap: var(--sp-1);
}

.dashboard__session-main {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
}

.dashboard__session-time {
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
}

.dashboard__session-name { color: var(--c-text-secondary); }

.dashboard__session-meta {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  flex-wrap: wrap;
}

.dashboard__todo {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.dashboard__todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-2) var(--sp-3);
  border-radius: var(--r-sm);
  background: var(--c-bg-sunken);
}

.dashboard__todo-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.dashboard__todo-title {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dashboard__todo-side {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex: none;
}
</style>
