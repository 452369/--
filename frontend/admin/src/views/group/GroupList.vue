<template>
  <div class="page">
    <PageHeader title="拼局监控" sub-title="拼局进度、锁局与解散管理" />

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1520"
      export-name="拼局列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 个拼局</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'groupNo'">
          <span class="num">{{ record.groupNo }}</span>
        </template>

        <template v-else-if="column.key === 'progress'">
          <div class="group-progress">
            <a-progress
              :percent="progressPercent(record)"
              :stroke-color="progressColor(record)"
              size="small"
              :show-info="false"
            />
            <span class="num group-progress__text">{{ record.currentPlayers }}/{{ record.needPlayers }} 人</span>
            <span class="muted-2">（最低 {{ record.minPlayers }} 人）</span>
          </div>
        </template>

        <template v-else-if="column.key === 'pricePerPerson'">
          <MoneyText :value="record.pricePerPerson" />
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="group" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'time'">
          <div class="num">{{ record.groupDate }}</div>
          <div class="muted-2">{{ slotName(record.timeSlotId) }} · {{ slotRange(record.timeSlotId) }}</div>
        </template>

        <template v-else-if="column.key === 'deadlineAt'">
          <span class="num">{{ formatDateTime(record.deadlineAt) }}</span>
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            <a-button
              v-perm="'group:close'"
              type="link"
              size="small"
              :disabled="!canLock(record)"
              @click="onLock(record)"
            >
              锁局
            </a-button>
            <a-button
              v-perm="'group:close'"
              type="link"
              size="small"
              :disabled="!canFullCar(record)"
              @click="onFullCar(record)"
            >
              转整车
            </a-button>
            <a-button
              v-perm="'group:cancel'"
              type="link"
              size="small"
              danger
              :disabled="!canCancel(record)"
              @click="openCancel(record)"
            >
              解散
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 拼局详情抽屉 -->
    <a-drawer v-model:open="detailOpen" title="拼局详情" :width="620" destroy-on-close>
      <a-skeleton v-if="detailLoading" active :paragraph="{ rows: 8 }" />
      <ErrorState v-else-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <template v-else-if="detail">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="拼局编号">
            <span class="num">{{ detail.groupNo }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="状态">
            <StatusTag dict="group" :value="detail.status" />
          </a-descriptions-item>
          <a-descriptions-item label="剧本">{{ detail.scriptName || `#${detail.scriptId}` }}</a-descriptions-item>
          <a-descriptions-item label="房间">{{ detail.roomName || roomName(detail.roomId) }}</a-descriptions-item>
          <a-descriptions-item label="开局日期">
            <span class="num">{{ detail.groupDate }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="时段">
            {{ detail.timeSlotName || slotName(detail.timeSlotId) }}
          </a-descriptions-item>
          <a-descriptions-item label="开始时间">
            <span class="num">{{ formatDateTime(detail.startTime) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="截止时间">
            <span class="num">{{ formatDateTime(detail.deadlineAt) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="人数进度">
            <span class="num">{{ detail.currentPlayers }}/{{ detail.needPlayers }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="单人价">
            <MoneyText :value="detail.pricePerPerson" />
          </a-descriptions-item>
          <a-descriptions-item label="备注" :span="2">{{ detail.remark || '—' }}</a-descriptions-item>
        </a-descriptions>

        <h4 class="group-detail__title">成员（{{ detail.members?.length ?? 0 }}）</h4>
        <a-table
          :data-source="detail.members ?? []"
          :columns="memberColumns"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'memberRole'">
              <StatusTag :dict="'group'" :value="record.memberRole === 'LEADER' ? 'LOCKED' : 'FORMED'" :text="record.memberRole === 'LEADER' ? '团长' : '成员'" />
            </template>
            <template v-else-if="column.key === 'status'">
              <StatusTag dict="carpool" :value="record.status" />
            </template>
          </template>
        </a-table>
      </template>
      <EmptyState v-else title="暂无拼局数据" />
    </a-drawer>

    <!-- 解散确认（填写原因） -->
    <ConfirmModal
      v-model:open="cancelOpen"
      title="解散拼局"
      danger
      ok-text="确认解散"
      :confirm-loading="cancelLoading"
      @confirm="onCancelConfirm"
    >
      <p class="muted">解散后拼局将标记为「已解散」，已支付的成员需线下处理退款。</p>
      <a-textarea v-model:value="cancelReason" :rows="3" placeholder="请填写解散原因（必填）" />
    </ConfirmModal>
  </div>
</template>

<script setup lang="ts">
/** 拼局监控：进度展示 + 锁局 / 转整车 / 解散 */
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import ConfirmModal from '@/components/ConfirmModal.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import {
  cancelGroup,
  fullCarGroup,
  getGroup,
  lockGroup,
  pageGroups,
  type GroupItem
} from '@/api/group'
import { pageScripts } from '@/api/script'
import { formatDateTime } from '@/utils/format'
import { statusOptions } from '@/constants/status'
import { slotName, slotRange, roomName } from '@/constants/resources'
import { CHART_COLORS } from '@/constants/chart'
import { confirmModal, toast } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageGroups(params),
    defaultFilters: { status: undefined, date: undefined, scriptId: undefined, keyword: '' }
  })

const scriptOptions = ref<{ label: string; value: number }[]>([])

onMounted(async () => {
  try {
    const res = await pageScripts({ page: 1, size: 100 })
    scriptOptions.value = (res.records ?? []).map((item) => ({ label: item.name, value: item.id }))
  } catch {
    /* 下拉为空不影响列表 */
  }
})

const searchFields = computed<SearchField[]>(() => [
  { field: 'keyword', label: '拼局编号', placeholder: '如 PG20240001', span: 6 },
  {
    field: 'status',
    label: '状态',
    type: 'select',
    span: 5,
    options: statusOptions('group')
  },
  { field: 'scriptId', label: '剧本', type: 'select', span: 6, options: scriptOptions.value, showSearch: true },
  { field: 'date', label: '开局日期', type: 'date', span: 5 }
])

const columns = [
  { title: '拼局编号', key: 'groupNo', dataIndex: 'groupNo', width: 150, fixed: 'left' },
  { title: '剧本', key: 'scriptName', dataIndex: 'scriptName', width: 140, exportText: (r: GroupItem) => r.scriptName ?? '' },
  { title: '发起人', key: 'initiatorName', dataIndex: 'initiatorName', width: 120 },
  { title: '开局时间', key: 'time', width: 180 },
  { title: '进度', key: 'progress', dataIndex: 'currentPlayers', width: 200, sorter: true },
  { title: '单人价', key: 'pricePerPerson', dataIndex: 'pricePerPerson', width: 110, align: 'right', sorter: true },
  { title: '状态', key: 'status', dataIndex: 'status', width: 110 },
  { title: '截止时间', key: 'deadlineAt', dataIndex: 'deadlineAt', width: 170 },
  { title: '操作', key: 'action', width: 220, fixed: 'right', hideInExport: true, hideInSetting: true }
]

const memberColumns = [
  { title: '昵称', key: 'nickname', dataIndex: 'nickname' },
  { title: '手机号', key: 'phone', dataIndex: 'phone' },
  { title: '身份', key: 'memberRole', dataIndex: 'memberRole', width: 90 },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100 },
  { title: '报名时间', key: 'joinedAt', dataIndex: 'joinedAt', width: 160 }
]

/* ---------------------- 进度与可用操作 ---------------------- */
function progressPercent(record: GroupItem): number {
  const need = record.needPlayers || 1
  return Math.min(100, Math.round(((record.currentPlayers || 0) / need) * 100))
}

function progressColor(record: GroupItem): string {
  const percent = progressPercent(record)
  if (percent >= 100) return CHART_COLORS.success
  if (record.currentPlayers >= record.minPlayers) return CHART_COLORS.info
  return CHART_COLORS.warning
}

const ACTIVE_STATUS = ['WAITING_FORMING', 'FORMED', 'PENDING_PAY']

function canLock(record: GroupItem): boolean {
  return ACTIVE_STATUS.includes(record.status)
}

function canCancel(record: GroupItem): boolean {
  return ACTIVE_STATUS.includes(record.status) || record.status === 'LOCKED'
}

function canFullCar(record: GroupItem): boolean {
  return record.status === 'WAITING_FORMING'
}

/* ---------------------- 操作 ---------------------- */
async function onLock(record: GroupItem): Promise<void> {
  const ok = await confirmModal({
    title: '手动锁局',
    content: `确认锁定拼局 ${record.groupNo} 吗？锁定后不可再报名。`
  })
  if (!ok) return
  try {
    await lockGroup(record.id)
    toast.success('锁局成功')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

async function onFullCar(record: GroupItem): Promise<void> {
  const ok = await confirmModal({
    title: '转整车预约',
    content: `确认将拼局 ${record.groupNo} 转为整车预约吗？剩余名额将打包成整车订单。`
  })
  if (!ok) return
  try {
    await fullCarGroup(record.id)
    toast.success('已转为整车预约')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

const cancelOpen = ref(false)
const cancelLoading = ref(false)
const cancelReason = ref('')
const cancelTarget = ref<GroupItem | null>(null)

function openCancel(record: GroupItem): void {
  cancelTarget.value = record
  cancelReason.value = ''
  cancelOpen.value = true
}

async function onCancelConfirm(): Promise<void> {
  if (!cancelTarget.value) return
  if (!cancelReason.value.trim()) {
    toast.warning('请填写解散原因')
    return
  }
  cancelLoading.value = true
  try {
    await cancelGroup(cancelTarget.value.id, cancelReason.value.trim())
    toast.success('拼局已解散')
    cancelOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    cancelLoading.value = false
  }
}

/* ---------------------- 详情 ---------------------- */
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref<GroupItem | null>(null)
const detailId = ref<number | undefined>(undefined)

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailLoading.value = true
  detailError.value = ''
  try {
    detail.value = await getGroup(id)
  } catch (e) {
    detail.value = null
    detailError.value = (e as Error).message || '拼局详情加载失败'
  } finally {
    detailLoading.value = false
  }
}

function openDetail(record: GroupItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}
</script>

<style scoped>
.group-progress {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.group-progress__text {
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
  white-space: nowrap;
}

.group-progress :deep(.ant-progress) { flex: 1; min-width: 60px; margin-bottom: 0; }

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}

.group-detail__title {
  margin: var(--sp-5) 0 var(--sp-3);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
}
</style>
