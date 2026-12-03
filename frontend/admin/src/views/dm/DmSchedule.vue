<template>
  <div class="page">
    <PageHeader title="排班管理" sub-title="周排班矩阵（行 = DM，列 = 日期 / 时段），冲突自动标红">
      <template #extra>
        <a-button v-perm="'dm:schedule'" type="primary" @click="openBatch">
          <template #icon><ThunderboltOutlined /></template>
          批量排班
        </a-button>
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

    <!-- 冲突提示：后端返回 code=50002 时给出明确的红色提示 -->
    <a-alert
      v-if="conflictMessage"
      class="schedule__conflict"
      type="error"
      show-icon
      closable
      :message="conflictMessage"
      description="冲突单元格已在矩阵中标红，请更换 DM 或调整时段后重试。"
      @close="conflictMessage = ''"
    />

    <section class="app-card schedule__summary">
      <div class="schedule__summary-item">
        <span class="muted">周区间</span>
        <span class="num schedule__summary-value">{{ weekLabel }}</span>
      </div>
      <a-divider type="vertical" />
      <div class="schedule__summary-item">
        <span class="muted">在岗 DM</span>
        <span class="num schedule__summary-value">{{ dms.length }}</span>
      </div>
      <a-divider type="vertical" />
      <div class="schedule__summary-item">
        <span class="muted">已排班次</span>
        <span class="num schedule__summary-value">{{ schedules.length }}</span>
      </div>
      <a-divider type="vertical" />
      <div class="schedule__summary-item">
        <span class="muted">冲突单元格</span>
        <span class="num schedule__summary-value schedule__summary-value--danger">{{ conflictCells.length }}</span>
      </div>
    </section>

    <SkeletonTable v-if="loading" :rows="6" :columns="8" />

    <ErrorState v-else-if="errorMsg" :message="errorMsg" :loading="loading" @retry="load" />

    <section v-else class="app-card schedule__matrix-card">
      <div v-if="!dms.length" class="schedule__empty">
        <EmptyState title="暂无 DM 档案" description="请先在「DM 档案」中新增 DM" />
      </div>

      <table v-else class="matrix">
        <thead>
          <tr>
            <th class="matrix__corner" rowspan="2">DM \ 时段</th>
            <th
              v-for="day in weekDays"
              :key="day.key"
              colspan="3"
              class="matrix__day"
              :class="{ 'matrix__day--today': day.isToday }"
            >
              {{ day.weekday }} · <span class="num">{{ day.label }}</span>
            </th>
          </tr>
          <tr>
            <template v-for="day in weekDays" :key="`h-${day.key}`">
              <th
                v-for="slot in TIME_SLOTS"
                :key="`h-${day.key}-${slot.id}`"
                class="matrix__slot"
                :class="{ 'matrix__day--today': day.isToday }"
              >
                {{ slot.name }}
              </th>
            </template>
          </tr>
        </thead>
        <tbody>
          <tr v-for="dm in dms" :key="dm.id">
            <th class="matrix__dm">
              <div class="matrix__dm-name">{{ dm.stageName }}</div>
              <StatusTag dict="dmLevel" :value="dm.level" :dot="false" />
            </th>
            <template v-for="day in weekDays" :key="`r-${dm.id}-${day.key}`">
              <td
                v-for="slot in TIME_SLOTS"
                :key="`c-${dm.id}-${day.key}-${slot.id}`"
                class="matrix__cell"
                :class="cellClass(dm.id, day.key, slot.id)"
              >
                <button
                  type="button"
                  class="matrix__cell-btn"
                  :title="cellTip(dm.id, day.key, slot.id)"
                  @click="onCellClick(dm, day.key, slot, cellMap[cellKey(dm.id, day.key, slot.id)])"
                >
                  <template v-if="cellMap[cellKey(dm.id, day.key, slot.id)]">
                    <StatusTag
                      dict="schedule"
                      :value="cellMap[cellKey(dm.id, day.key, slot.id)].status"
                      :dot="false"
                    />
                    <span
                      v-if="cellMap[cellKey(dm.id, day.key, slot.id)].sessionNo"
                      class="matrix__cell-session num"
                    >
                      {{ cellMap[cellKey(dm.id, day.key, slot.id)].sessionNo }}
                    </span>
                  </template>
                  <span v-else class="matrix__cell-add" aria-hidden="true">+</span>
                </button>
              </td>
            </template>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- 排班弹窗 -->
    <a-modal
      v-model:open="formOpen"
      title="排班"
      :confirm-loading="submitting"
      :ok-button-props="okButtonProps"
      centered
      @ok="onSubmit"
    >
      <a-form :model="form" layout="vertical">
        <a-form-item label="DM">
          <a-input :value="currentDmName" disabled />
        </a-form-item>
        <a-form-item label="排班日期">
          <a-input :value="form.scheduleDate" disabled />
        </a-form-item>
        <a-form-item label="营业时段">
          <a-input :value="currentSlotName" disabled />
        </a-form-item>
        <a-form-item label="排班状态">
          <a-select v-model:value="form.status" :options="scheduleStatusOptions" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="form.remark" placeholder="如：可接恐怖本" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 批量排班 -->
    <a-modal
      v-model:open="batchOpen"
      title="批量排班"
      :width="640"
      :confirm-loading="batchSubmitting"
      centered
      @ok="onBatchSubmit"
    >
      <a-form :model="batchForm" layout="vertical">
        <a-form-item label="选择 DM（可多选）">
          <a-select
            v-model:value="batchForm.dmIds"
            mode="multiple"
            placeholder="请选择需要排班的 DM"
            :options="dmOptions"
            option-filter-prop="label"
          />
        </a-form-item>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="日期区间">
              <a-range-picker
                v-model:value="batchForm.dateRange"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="营业时段（可多选）">
              <a-select
                v-model:value="batchForm.slotIds"
                mode="multiple"
                :options="slotOptions"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="排班状态">
          <a-select v-model:value="batchForm.status" :options="scheduleStatusOptions" />
        </a-form-item>
      </a-form>

      <a-alert
        v-if="batchResult"
        class="batch-result"
        :type="batchResult.conflicts.length ? 'warning' : 'success'"
        show-icon
        :message="`成功 ${batchResult.success} 条，冲突 ${batchResult.conflicts.length} 条`"
      >
        <template v-if="batchResult.conflicts.length" #description>
          <ul class="batch-result__list">
            <li v-for="(item, index) in batchResult.conflicts" :key="index">{{ item }}</li>
          </ul>
        </template>
      </a-alert>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
/**
 * DM 排班：周排班矩阵
 * 冲突处理：POST /dms/schedules 返回 code=50002 时，
 * 顶部给出红色冲突提示并把冲突单元格标红（conflictCells）。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs, { type Dayjs } from 'dayjs'
import { LeftOutlined, ReloadOutlined, RightOutlined, ThunderboltOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import StatusTag from '@/components/StatusTag.vue'
import { createSchedule, deleteSchedule, listAllDms, pageSchedules, type DmItem, type ScheduleItem } from '@/api/dm'
import { TIME_SLOTS, slotName } from '@/constants/resources'
import { ErrorCode } from '@/api/types'
import { BizError } from '@/api/request'
import { confirmModal, toast } from '@/utils/feedback'

/* ---------------------- 周区间 ---------------------- */
function normalizeMonday(day: Dayjs): Dayjs {
  const weekday = day.day() === 0 ? 7 : day.day()
  return day.subtract(weekday - 1, 'day').startOf('day')
}

const weekStart = ref<Dayjs>(normalizeMonday(dayjs()))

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

/* ---------------------- 数据 ---------------------- */
const dms = ref<DmItem[]>([])
const schedules = ref<ScheduleItem[]>([])
const loading = ref(false)
const errorMsg = ref('')
const conflictMessage = ref('')
const conflictCells = ref<string[]>([])

function cellKey(dmId: number, date: string, slotId: number): string {
  return `${dmId}|${date}|${slotId}`
}

/** 排班查找表：key = dmId|date|slotId */
const cellMap = computed<Record<string, ScheduleItem>>(() => {
  const map: Record<string, ScheduleItem> = {}
  schedules.value.forEach((item) => {
    const date = dayjs(item.scheduleDate).format('YYYY-MM-DD')
    map[cellKey(item.dmId ?? 0, date, item.timeSlotId)] = item
  })
  return map
})

async function load(preserveConflict = false): Promise<void> {
  loading.value = true
  errorMsg.value = ''
  try {
    const [dmRes, scheduleRes] = await Promise.all([
      listAllDms(),
      pageSchedules({
        page: 1,
        size: 500,
        startDate: weekStart.value.format('YYYY-MM-DD'),
        endDate: weekStart.value.add(6, 'day').format('YYYY-MM-DD')
      })
    ])
    dms.value = dmRes.records ?? []
    schedules.value = scheduleRes.records ?? []
    // 刷新后清除历史冲突标记（批量排班提交时保留本次冲突结果）
    if (!preserveConflict) {
      conflictCells.value = []
      conflictMessage.value = ''
    }
  } catch (e) {
    dms.value = []
    schedules.value = []
    errorMsg.value = (e as Error).message || '排班数据加载失败'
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

/* ---------------------- 单元格状态 ---------------------- */
function cellClass(dmId: number, date: string, slotId: number): Record<string, boolean> {
  const key = cellKey(dmId, date, slotId)
  const item = cellMap.value[key]
  return {
    'matrix__cell--filled': !!item,
    'matrix__cell--assigned': item?.status === 'ASSIGNED',
    'matrix__cell--leave': item?.status === 'LEAVE',
    'matrix__cell--conflict': conflictCells.value.includes(key)
  }
}

function cellTip(dmId: number, date: string, slotId: number): string {
  const item = cellMap.value[cellKey(dmId, date, slotId)]
  if (!item) return '点击新增排班'
  return `${item.status} · ${item.source === 'AUTO' ? '自动匹配' : '手动排班'}${item.remark ? ` · ${item.remark}` : ''}`
}

const scheduleStatusOptions = [
  { label: '空闲（可接单）', value: 'FREE' },
  { label: '已排场', value: 'ASSIGNED' },
  { label: '请假', value: 'LEAVE' },
  { label: '锁定', value: 'LOCKED' }
]

/* ---------------------- 单个排班 ---------------------- */
const formOpen = ref(false)
const submitting = ref(false)
const currentDm = ref<DmItem | null>(null)

const form = reactive({
  dmId: 0,
  scheduleDate: '',
  timeSlotId: 0,
  status: 'FREE',
  remark: ''
})

const currentDmName = computed(() => currentDm.value?.stageName ?? '-')
const currentSlotName = computed(() => slotName(form.timeSlotId))
const okButtonProps = computed(() => ({ disabled: !form.dmId || !form.scheduleDate || !form.timeSlotId }))

function onCellClick(dm: DmItem, date: string, slot: { id: number }, existing?: ScheduleItem): void {
  if (existing) {
    if (existing.sessionId) {
      toast.info('该排班已关联场次，请先在「场次管理」中处理场次')
      return
    }
    void removeSchedule(existing)
    return
  }
  currentDm.value = dm
  form.dmId = dm.id
  form.scheduleDate = date
  form.timeSlotId = slot.id
  form.status = 'FREE'
  form.remark = ''
  formOpen.value = true
}

async function removeSchedule(item: ScheduleItem): Promise<void> {
  const ok = await confirmModal({
    title: '删除排班',
    content: `确认删除该排班吗？（${slotName(item.timeSlotId)} / ${item.scheduleDate}）`,
    okText: '删除',
    danger: true
  })
  if (!ok) return
  try {
    await deleteSchedule(item.id)
    toast.success('排班已删除')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

/** 冲突提示统一处理：标记单元格 + 顶部红色提示 */
function markConflict(key: string, message: string): void {
  if (!conflictCells.value.includes(key)) {
    conflictCells.value = [...conflictCells.value, key]
  }
  conflictMessage.value = message
}

async function onSubmit(): Promise<void> {
  submitting.value = true
  const key = cellKey(form.dmId, form.scheduleDate, form.timeSlotId)
  try {
    await createSchedule({ ...form })
    toast.success('排班成功')
    formOpen.value = false
    conflictCells.value = conflictCells.value.filter((item) => item !== key)
    await load()
  } catch (e) {
    if (e instanceof BizError && e.code === ErrorCode.DM_SCHEDULE_CONFLICT) {
      // 50002：DM 排班冲突
      markConflict(key, e.message || `该 DM 在 ${slotName(form.timeSlotId)} 已有排班，冲突！`)
    } else if (e instanceof BizError && e.code === ErrorCode.DM_ON_LEAVE) {
      markConflict(key, e.message || '该时段该 DM 已请假，无法排班')
    }
  } finally {
    submitting.value = false
  }
}

/* ---------------------- 批量排班 ---------------------- */
const batchOpen = ref(false)
const batchSubmitting = ref(false)
const batchResult = ref<{ success: number; conflicts: string[] } | null>(null)

const batchForm = reactive({
  dmIds: [] as number[],
  dateRange: [] as string[],
  slotIds: [2] as number[],
  status: 'FREE'
})

const dmOptions = computed(() => dms.value.map((item) => ({ label: item.stageName, value: item.id })))
const slotOptions = TIME_SLOTS.map((slot) => ({ label: `${slot.name}（${slot.start}-${slot.end}）`, value: slot.id }))

function openBatch(): void {
  batchForm.dmIds = []
  batchForm.dateRange = [weekStart.value.format('YYYY-MM-DD'), weekStart.value.add(6, 'day').format('YYYY-MM-DD')]
  batchForm.slotIds = [2]
  batchForm.status = 'FREE'
  batchResult.value = null
  batchOpen.value = true
}

async function onBatchSubmit(): Promise<void> {
  if (!batchForm.dmIds.length || !batchForm.dateRange.length || !batchForm.slotIds.length) {
    toast.warning('请选择 DM、日期区间与时段')
    return
  }
  batchSubmitting.value = true
  batchResult.value = null
  let success = 0
  const conflicts: string[] = []
  const newConflictCells: string[] = []

  const start = dayjs(batchForm.dateRange[0])
  const end = dayjs(batchForm.dateRange[1])
  const days: string[] = []
  for (let cursor = start; !cursor.isAfter(end, 'day'); cursor = cursor.add(1, 'day')) {
    days.push(cursor.format('YYYY-MM-DD'))
  }

  try {
    for (const dmId of batchForm.dmIds) {
      for (const date of days) {
        for (const slotId of batchForm.slotIds) {
          try {
            await createSchedule({
              dmId,
              scheduleDate: date,
              timeSlotId: slotId,
              status: batchForm.status,
              remark: '批量排班'
            })
            success += 1
          } catch (e) {
            if (e instanceof BizError && e.code === ErrorCode.DM_SCHEDULE_CONFLICT) {
              const dmName = dms.value.find((item) => item.id === dmId)?.stageName ?? `DM #${dmId}`
              conflicts.push(`${dmName} · ${date} · ${slotName(slotId)}：${e.message || '排班冲突'}`)
              newConflictCells.push(cellKey(dmId, date, slotId))
            } else {
              throw e
            }
          }
        }
      }
    }
    batchResult.value = { success, conflicts }
    if (conflicts.length) {
      conflictCells.value = [...new Set([...conflictCells.value, ...newConflictCells])]
      conflictMessage.value = `批量排班存在 ${conflicts.length} 条冲突，已在矩阵中标红：${conflicts[0]}`
    }
    if (success) toast.success(`成功排班 ${success} 条`)
    if (!conflicts.length) batchOpen.value = false
    await load(conflicts.length > 0)
  } catch {
    /* 拦截器已提示 */
  } finally {
    batchSubmitting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<style scoped>
.schedule__conflict { margin-bottom: 0; }

.schedule__summary {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: var(--sp-3) var(--sp-5);
  flex-wrap: wrap;
}

.schedule__summary-item {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  font-size: var(--fs-sm);
}

.schedule__summary-value {
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.schedule__summary-value--danger { color: var(--c-danger); }

.schedule__matrix-card { padding: 0; overflow-x: auto; }
.schedule__empty { padding: var(--sp-8) 0; }

.matrix {
  width: 100%;
  border-collapse: separate;
  border-spacing: 0;
  min-width: 1280px;
}

.matrix th,
.matrix td {
  border-bottom: 1px solid var(--c-border);
  border-right: 1px solid var(--c-border);
  padding: var(--sp-1);
  text-align: center;
}

.matrix thead th {
  background: var(--c-bg-sunken);
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  font-weight: var(--fw-semibold);
  position: sticky;
  top: 0;
  z-index: 2;
}

.matrix__corner { width: 110px; text-align: left !important; }

.matrix__day { border-bottom: 1px solid var(--c-border-strong) !important; }

.matrix__day--today { background: var(--c-brand-soft) !important; }

.matrix__slot { width: 120px; }

.matrix__dm {
  width: 110px;
  text-align: left !important;
  background: var(--c-bg-sunken);
  font-weight: var(--fw-medium);
}

.matrix__dm-name { font-size: var(--fs-sm); color: var(--c-text-primary); }

.matrix__cell { padding: 0 !important; }

.matrix__cell-btn {
  width: 100%;
  min-height: 46px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  transition: background var(--d-fast) var(--ease-out);
}

.matrix__cell-btn:hover { background: var(--c-brand-soft); }

.matrix__cell-add { font-size: var(--fs-md); color: var(--c-border-strong); }
.matrix__cell-btn:hover .matrix__cell-add { color: var(--c-brand); }

.matrix__cell-session { font-size: 10px; color: var(--c-text-tertiary); }

.matrix__cell--filled { background: var(--c-success-soft); }
.matrix__cell--assigned { background: var(--c-info-soft); }
.matrix__cell--leave { background: var(--c-warning-soft); }

/* 冲突单元格标红：底色 + 内描边 + 左侧粗边，确保不仅依赖颜色 */
.matrix__cell--conflict {
  background: var(--c-danger-soft) !important;
  box-shadow: inset 0 0 0 2px var(--c-danger);
  position: relative;
}

.matrix__cell--conflict::after {
  content: '冲突';
  position: absolute;
  top: 1px;
  right: 2px;
  font-size: 10px;
  color: var(--c-danger);
  font-weight: var(--fw-semibold);
}

.batch-result { margin-top: var(--sp-3); }

.batch-result__list {
  margin: 0;
  padding-left: var(--sp-4);
  max-height: 140px;
  overflow-y: auto;
  font-size: var(--fs-xs);
}
</style>
