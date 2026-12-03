<template>
  <div class="page">
    <PageHeader title="排期日历" sub-title="按周查看场次排期（行=营业时段，列=日期）">
      <template #extra>
        <a-button-group>
          <a-button @click="shiftWeek(-1)"><template #icon><LeftOutlined /></template></a-button>
          <a-button @click="goToday">本周</a-button>
          <a-button @click="shiftWeek(1)"><template #icon><RightOutlined /></template></a-button>
        </a-button-group>
        <a-button :loading="loading" @click="load">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
      </template>
    </PageHeader>

    <section class="app-card calendar__summary">
      <div class="calendar__summary-item">
        <span class="muted">本周区间</span>
        <span class="num calendar__summary-value">{{ weekLabel }}</span>
      </div>
      <a-divider type="vertical" />
      <div class="calendar__summary-item">
        <span class="muted">场次总数</span>
        <span class="num calendar__summary-value">{{ sessions.length }}</span>
      </div>
      <a-divider type="vertical" />
      <div class="calendar__summary-item">
        <span class="muted">已安排 DM</span>
        <span class="num calendar__summary-value">{{ assignedCount }}</span>
      </div>
      <a-divider type="vertical" />
      <div class="calendar__summary-item">
        <span class="muted">上座率</span>
        <span class="num calendar__summary-value">{{ occupancy }}%</span>
      </div>
    </section>

    <SkeletonTable v-if="loading" :rows="8" :columns="7" />

    <ErrorState v-else-if="errorMsg" :message="errorMsg" :loading="loading" @retry="load" />

    <section v-else class="app-card calendar">
      <div v-if="!sessions.length" class="calendar__empty">
        <EmptyState title="本周暂无场次" description="可在「场次管理」中手动开台，或切换其他周查看" />
      </div>

      <table v-else class="calendar__table">
        <thead>
          <tr>
            <th class="calendar__corner">时段 \ 日期</th>
            <th
              v-for="day in weekDays"
              :key="day.key"
              :class="{ 'calendar__day--today': day.isToday }"
            >
              <div class="calendar__day-name">{{ day.weekday }}</div>
              <div class="num calendar__day-date">{{ day.label }}</div>
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="slot in TIME_SLOTS" :key="slot.id">
            <th class="calendar__slot">
              <div>{{ slot.name }}</div>
              <div class="muted-2 num">{{ slot.start }}-{{ slot.end }}</div>
            </th>
            <td
              v-for="day in weekDays"
              :key="`${day.key}-${slot.id}`"
              :class="{ 'calendar__day--today': day.isToday }"
            >
              <div class="calendar__cell">
                <article
                  v-for="item in cellSessions(day.key, slot.id)"
                  :key="item.id"
                  class="calendar__card"
                  :class="`calendar__card--${String(item.status ?? 'unknown').toLowerCase()}`"
                >
                  <div class="calendar__card-head">
                    <span class="num">{{ formatTime(item.startTime) }}</span>
                    <StatusTag dict="session" :value="item.status" :dot="false" />
                  </div>
                  <div class="calendar__card-script ellipsis">{{ item.scriptName || `剧本 #${item.scriptId}` }}</div>
                  <div class="calendar__card-meta">
                    <span>{{ item.roomName || roomName(item.roomId) }}</span>
                    <span>·</span>
                    <span>{{ item.dmName || '未排 DM' }}</span>
                  </div>
                  <div class="calendar__card-meta num">
                    上座 {{ item.seatSold }}/{{ item.seatTotal }} · <MoneyText :value="item.revenueAmount" />
                  </div>
                </article>
                <span v-if="!cellSessions(day.key, slot.id).length" class="calendar__cell-empty">—</span>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup lang="ts">
/** 排期日历：周视图（行=营业时段，列=日期），数据来自 GET /sessions */
import { computed, onMounted, ref } from 'vue'
import dayjs, { type Dayjs } from 'dayjs'
import { LeftOutlined, ReloadOutlined, RightOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import { pageSessions, type SessionItem } from '@/api/session'
import { TIME_SLOTS, roomName } from '@/constants/resources'
import { formatTime, toNumber } from '@/utils/format'

const weekStart = ref<Dayjs>(dayjs().startOf('week').add(0, 'day'))
const sessions = ref<SessionItem[]>([])
const loading = ref(false)
const errorMsg = ref('')

/** dayjs 默认周一为一周开始（zh-cn 语言包已设置），这里显式归一化到周一 */
function normalizeMonday(day: Dayjs): Dayjs {
  const weekday = day.day() === 0 ? 7 : day.day()
  return day.subtract(weekday - 1, 'day').startOf('day')
}

const weekDays = computed(() =>
  Array.from({ length: 7 }, (_, index) => {
    const day = weekStart.value.add(index, 'day')
    return {
      key: day.format('YYYY-MM-DD'),
      label: day.format('MM-DD'),
      weekday: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'][index],
      isToday: day.isSame(dayjs(), 'day')
    }
  })
)

const weekLabel = computed(
  () => `${weekStart.value.format('YYYY-MM-DD')} ~ ${weekStart.value.add(6, 'day').format('YYYY-MM-DD')}`
)

const assignedCount = computed(() => sessions.value.filter((item) => !!item.dmId).length)

const occupancy = computed(() => {
  const totalSeat = sessions.value.reduce((sum, item) => sum + (toNumber(item.seatTotal) ?? 0), 0)
  const sold = sessions.value.reduce((sum, item) => sum + (toNumber(item.seatSold) ?? 0), 0)
  if (!totalSeat) return 0
  return Math.round((sold / totalSeat) * 1000) / 10
})

/** 单元格取数：按日期 + 时段过滤 */
function cellSessions(dateKey: string, slotId: number): SessionItem[] {
  return sessions.value.filter((item) => {
    const dayKey = dayjs(item.startTime || item.sessionDate).format('YYYY-MM-DD')
    return dayKey === dateKey && Number(item.timeSlotId) === slotId
  })
}

async function load(): Promise<void> {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await pageSessions({
      page: 1,
      size: 200,
      startDate: weekStart.value.format('YYYY-MM-DD'),
      endDate: weekStart.value.add(6, 'day').format('YYYY-MM-DD')
    })
    sessions.value = res.records ?? []
  } catch (e) {
    sessions.value = []
    errorMsg.value = (e as Error).message || '排期数据加载失败'
  } finally {
    loading.value = false
  }
}

function shiftWeek(offset: number): void {
  weekStart.value = weekStart.value.add(offset * 7, 'day')
  void load()
}

function goToday(): void {
  weekStart.value = normalizeMonday(dayjs())
  void load()
}

onMounted(() => {
  weekStart.value = normalizeMonday(dayjs())
  void load()
})
</script>

<style scoped>
.calendar__summary {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: var(--sp-3) var(--sp-5);
  flex-wrap: wrap;
}

.calendar__summary-item {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-sm);
}

.calendar__summary-value {
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.calendar { padding: 0; overflow-x: auto; }

.calendar__empty { padding: var(--sp-8) 0; }

.calendar__table {
  width: 100%;
  border-collapse: separate;
  border-spacing: 0;
  min-width: 1180px;
}

.calendar__table th,
.calendar__table td {
  border-bottom: 1px solid var(--c-border);
  border-right: 1px solid var(--c-border);
  vertical-align: top;
  padding: var(--sp-2);
}

.calendar__table thead th {
  background: var(--c-bg-sunken);
  color: var(--c-text-secondary);
  font-weight: var(--fw-semibold);
  font-size: var(--fs-sm);
  text-align: center;
  padding: var(--sp-2);
}

.calendar__corner {
  width: 110px;
  text-align: left !important;
  color: var(--c-text-tertiary) !important;
  font-weight: var(--fw-normal) !important;
}

.calendar__day-name { font-size: var(--fs-sm); }

.calendar__day-date {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.calendar__day--today { background: var(--c-brand-soft); }

.calendar__slot {
  width: 110px;
  background: var(--c-bg-sunken);
  color: var(--c-text-secondary);
  font-weight: var(--fw-medium);
  font-size: var(--fs-sm);
  text-align: left;
}

.calendar__cell {
  display: flex;
  flex-direction: column;
  gap: var(--sp-1);
  min-height: 64px;
}

.calendar__cell-empty { color: var(--c-text-tertiary); font-size: var(--fs-xs); }

.calendar__card {
  border: 1px solid var(--c-border);
  border-left: 3px solid var(--c-brand);
  border-radius: var(--r-xs);
  background: var(--c-bg-elevated);
  padding: var(--sp-1) var(--sp-2);
  display: flex;
  flex-direction: column;
  gap: 2px;
  cursor: default;
  transition: box-shadow var(--d-fast) var(--ease-out);
}

.calendar__card:hover { box-shadow: var(--sh-2); }

.calendar__card--finished { border-left-color: var(--c-success); }
.calendar__card--cancelled { border-left-color: var(--c-text-tertiary); opacity: .7; }
.calendar__card--playing { border-left-color: var(--c-accent); }

.calendar__card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-1);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.calendar__card-script {
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
}

.calendar__card-meta {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}
</style>
