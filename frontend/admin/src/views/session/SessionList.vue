<template>
  <div class="page">
    <PageHeader title="场次管理" sub-title="开台、安排 DM、核销与结场">
      <template #extra>
        <a-button v-perm="'session:create'" type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          手动开台
        </a-button>
      </template>
    </PageHeader>

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1680"
      export-name="场次列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 个场次</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'sessionNo'">
          <span class="num">{{ record.sessionNo }}</span>
        </template>

        <template v-else-if="column.key === 'time'">
          <div class="num">{{ formatDate(record.startTime) }}</div>
          <div class="muted-2 num">{{ formatTime(record.startTime) }} - {{ formatTime(record.endTime) }}</div>
        </template>

        <template v-else-if="column.key === 'dmName'">
          <span v-if="record.dmName">{{ record.dmName }}</span>
          <a-tag v-else color="orange">未安排</a-tag>
        </template>

        <template v-else-if="column.key === 'seat'">
          <div class="seat-cell">
            <a-progress
              type="circle"
              :percent="seatPercent(record)"
              :width="36"
              :stroke-color="seatPercent(record) >= 80 ? CHART_COLORS.success : CHART_COLORS.brand"
            />
            <span class="num seat-cell__text">{{ record.seatSold }}/{{ record.seatTotal }}</span>
          </div>
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="session" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'revenueAmount'">
          <MoneyText :value="record.revenueAmount" bold />
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            <a-button
              v-perm="'session:assign'"
              type="link"
              size="small"
              :disabled="record.status === 'FINISHED' || record.status === 'CANCELLED'"
              @click="openAssign(record)"
            >
              安排 DM
            </a-button>
            <a-button
              v-perm="'session:checkin'"
              type="link"
              size="small"
              :disabled="record.status !== 'CONFIRMED'"
              @click="onCheckin(record)"
            >
              核销
            </a-button>
            <a-button
              v-perm="'session:checkin'"
              type="link"
              size="small"
              :disabled="record.status !== 'PLAYING' && record.status !== 'CONFIRMED'"
              @click="onFinish(record)"
            >
              结场
            </a-button>
            <a-button
              v-perm="'session:create'"
              type="link"
              size="small"
              danger
              :disabled="record.status === 'FINISHED' || record.status === 'CANCELLED'"
              @click="openCancel(record)"
            >
              取消
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 安排 DM：可用 DM 推荐（无冲突 + 题材匹配 + 评分排序） -->
    <a-modal
      v-model:open="assignOpen"
      title="安排 DM"
      :width="760"
      :confirm-loading="assignSubmitting"
      :ok-button-props="{ disabled: !selectedDmId }"
      @ok="onAssignConfirm"
    >
      <a-skeleton v-if="assignLoading" active :paragraph="{ rows: 6 }" />
      <ErrorState v-else-if="assignError" :message="assignError" @retry="loadAvailableDms" />
      <EmptyState v-else-if="!availableDms.length" title="暂无可推荐的 DM" description="请确认该时段是否有 DM 在岗" />
      <template v-else>
        <a-alert
          class="assign-alert"
          type="info"
          show-icon
          message="推荐规则：无排班冲突优先，其次匹配 DM 擅长题材，最后按评分排序"
        />
        <a-radio-group v-model:value="selectedDmId" class="assign-list">
          <label
            v-for="item in availableDms"
            :key="dmKey(item)"
            class="assign-item"
            :class="{ 'assign-item--conflict': item.conflict }"
          >
            <a-radio :value="dmKey(item)" :disabled="item.conflict" />
            <div class="assign-item__body">
              <div class="assign-item__head">
                <span class="assign-item__name">{{ dmName(item) }}</span>
                <StatusTag v-if="item.level" dict="dmLevel" :value="item.level" :dot="false" />
                <a-tag v-if="item.genreMatch" color="green">题材匹配</a-tag>
                <a-tag v-if="item.conflict" color="red">排班冲突</a-tag>
                <a-tag v-else color="blue">时间可用</a-tag>
                <a-tag v-if="item.recommend" color="purple">推荐</a-tag>
              </div>
              <div class="assign-item__meta">
                <span class="num">评分 {{ Number(item.rating ?? 0).toFixed(2) }}</span>
                <span class="num">好评率 {{ Number(item.goodRate ?? 0).toFixed(1) }}%</span>
                <span class="num">累计 {{ item.totalSessions ?? 0 }} 场</span>
                <span v-if="item.goodGenres">擅长：{{ item.goodGenres }}</span>
              </div>
              <p v-if="item.conflict && item.conflictMessage" class="assign-item__conflict">
                {{ item.conflictMessage }}
              </p>
            </div>
          </label>
        </a-radio-group>
      </template>
    </a-modal>

    <!-- 手动开台 -->
    <a-modal v-model:open="createOpen" title="手动开台" :confirm-loading="createSubmitting" @ok="onCreateSubmit">
      <a-form ref="createFormRef" :model="createForm" :rules="createRules" layout="vertical">
        <a-form-item label="剧本" name="scriptId">
          <a-select
            v-model:value="createForm.scriptId"
            show-search
            placeholder="请选择剧本"
            :options="scriptOptions"
            :filter-option="filterOption"
            @change="onScriptPick"
          />
        </a-form-item>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="联系人姓名" name="contactName">
              <a-input v-model:value="createForm.contactName" placeholder="散客订单联系人" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="联系人手机号" name="contactPhone">
              <a-input v-model:value="createForm.contactPhone" placeholder="11 位手机号" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="场次日期" name="sessionDate">
              <a-date-picker v-model:value="createForm.sessionDate" value-format="YYYY-MM-DD" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="营业时段" name="timeSlotId">
              <a-select v-model:value="createForm.timeSlotId" :options="slotOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="房间" name="roomId">
              <a-select v-model:value="createForm.roomId" :options="roomOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="总座位" name="seatTotal">
              <a-input-number v-model:value="createForm.seatTotal" :min="1" style="width: 100%" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="备注" name="remark">
          <a-input v-model:value="createForm.remark" placeholder="如：整车包场" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 取消场次 -->
    <ConfirmModal
      v-model:open="cancelOpen"
      title="取消场次"
      danger
      ok-text="确认取消"
      :confirm-loading="cancelLoading"
      @confirm="onCancelConfirm"
    >
      <p class="muted">取消场次将触发相关订单退款流程，请谨慎操作。</p>
      <a-textarea v-model:value="cancelReason" :rows="3" placeholder="请填写取消原因（必填）" />
    </ConfirmModal>

    <!-- 场次详情 -->
    <a-drawer v-model:open="detailOpen" title="场次详情" :width="600" destroy-on-close>
      <a-skeleton v-if="detailLoading" active :paragraph="{ rows: 8 }" />
      <ErrorState v-else-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <a-descriptions v-else-if="detail" :column="2" size="small" bordered>
        <a-descriptions-item label="场次编号">
          <span class="num">{{ detail.sessionNo }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="状态">
          <StatusTag dict="session" :value="detail.status" />
        </a-descriptions-item>
        <a-descriptions-item label="剧本">{{ detail.scriptName || `#${detail.scriptId}` }}</a-descriptions-item>
        <a-descriptions-item label="房间">{{ detail.roomName || roomName(detail.roomId) }}</a-descriptions-item>
        <a-descriptions-item label="DM">{{ detail.dmName || '未安排' }}</a-descriptions-item>
        <a-descriptions-item label="时段">{{ slotName(detail.timeSlotId) }}</a-descriptions-item>
        <a-descriptions-item label="开始时间">
          <span class="num">{{ formatDateTime(detail.startTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="结束时间">
          <span class="num">{{ formatDateTime(detail.endTime) }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="座位">
          <span class="num">{{ detail.seatSold }}/{{ detail.seatTotal }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="营业额">
          <MoneyText :value="detail.revenueAmount" />
        </a-descriptions-item>
        <a-descriptions-item label="核销时间">
          <span class="num">{{ formatDateTime(detail.checkedInAt) }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="结场时间">
          <span class="num">{{ formatDateTime(detail.finishedAt) }}</span>
        </a-descriptions-item>
        <a-descriptions-item label="备注" :span="2">{{ detail.remark || '—' }}</a-descriptions-item>
      </a-descriptions>

      <div v-if="detail" class="checkin-panel">
        <a-divider orientation="left" style="margin: 16px 0 12px">入场核销</a-divider>
        <a-space v-perm="'session:checkin'">
          <a-input
            v-model:value="checkinCode"
            placeholder="扫玩家二维码，或输入 8 位核销码"
            allow-clear
            style="width: 280px"
            @press-enter="onCheckinByCode"
          />
          <a-button type="primary" :loading="checkinLoading" @click="onCheckinByCode">核销</a-button>
        </a-space>
        <a-alert
          v-if="checkinResult"
          class="checkin-result"
          type="success"
          show-icon
          :message="`${checkinResult.nickname || '玩家'} 核销成功`"
          :description="`${checkinResult.scriptName || ''} · ${checkinResult.playerCount || 1} 人 · 本场已到 ${checkinResult.sessionCheckedCount || 0}/${checkinResult.sessionPlayerCount || 0}`"
        />
        <ul v-if="detail.orders?.length" class="checkin-list">
          <li v-for="o in detail.orders" :key="o.id">
            <span class="checkin-list__name">{{ o.contactName || o.orderNo }}</span>
            <span class="checkin-list__count num">{{ o.playerCount || 1 }} 人</span>
            <a-tag :color="o.checkedInAt ? 'green' : 'default'">
              {{ o.checkedInAt ? '已核销' : '未到' }}
            </a-tag>
          </li>
        </ul>
        <p v-else class="muted">本场暂无订单</p>
      </div>
      <EmptyState v-else title="暂无场次数据" />
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
/** 场次管理：开台 / 安排 DM（冲突提示）/ 核销 / 结场 / 取消 */
import { computed, onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { PlusOutlined } from '@ant-design/icons-vue'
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
  assignSessionDm,
  cancelSession,
  checkinSession,
  createSession,
  finishSession,
  getSession,
  listAvailableDms,
  pageSessions,
  type AvailableDm,
  type SessionDetail,
  type SessionItem
} from '@/api/session'
import { checkinOrder } from '@/api/order'
import { pageDms } from '@/api/dm'
import { pageScripts, type ScriptItem } from '@/api/script'
import { formatDate as fmtDate, formatDateTime, formatTime } from '@/utils/format'
import { statusOptions } from '@/constants/status'
import { ROOMS, TIME_SLOTS, roomName, slotName } from '@/constants/resources'
import { CHART_COLORS } from '@/constants/chart'
import { confirmModal, toast } from '@/utils/feedback'
import { BizError } from '@/api/request'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageSessions(params),
    defaultFilters: { dateRange: undefined, status: undefined, dmId: undefined, scriptId: undefined }
  })

/* ---------------------- 选项数据 ---------------------- */
const scriptList = ref<ScriptItem[]>([])
const scriptOptions = ref<{ label: string; value: number }[]>([])
const dmOptions = ref<{ label: string; value: number }[]>([])

const slotOptions = TIME_SLOTS.map((slot) => ({ label: `${slot.name}（${slot.start}-${slot.end}）`, value: slot.id }))
const roomOptions = ROOMS.map((room) => ({ label: `${room.name}（${room.capacity} 人）`, value: room.id }))

const searchFields = computed<SearchField[]>(() => [
  { field: 'dateRange', label: '日期区间', type: 'dateRange', span: 6 },
  { field: 'status', label: '场次状态', type: 'select', span: 4, options: statusOptions('session') },
  { field: 'dmId', label: 'DM', type: 'select', span: 4, options: dmOptions.value, showSearch: true },
  { field: 'scriptId', label: '剧本', type: 'select', span: 6, options: scriptOptions.value, showSearch: true }
])

onMounted(async () => {
  try {
    const [scriptRes, dmRes] = await Promise.all([
      pageScripts({ page: 1, size: 100 }),
      pageDms({ page: 1, size: 100 })
    ])
    scriptList.value = scriptRes.records ?? []
    scriptOptions.value = scriptList.value.map((item) => ({ label: item.name, value: item.id }))
    dmOptions.value = (dmRes.records ?? []).map((item) => ({ label: item.stageName, value: item.id }))
  } catch {
    /* 下拉数据缺失不影响列表展示 */
  }
})

/* ---------------------- 表格 ---------------------- */
const columns = [
  { title: '场次编号', key: 'sessionNo', dataIndex: 'sessionNo', width: 140, fixed: 'left' },
  { title: '剧本', key: 'scriptName', dataIndex: 'scriptName', width: 140, exportText: (r: SessionItem) => r.scriptName ?? '' },
  { title: '场次时间', key: 'time', dataIndex: 'startTime', width: 170, sorter: true },
  { title: '房间', key: 'roomName', dataIndex: 'roomName', width: 120, exportText: (r: SessionItem) => r.roomName || roomName(r.roomId) },
  { title: 'DM', key: 'dmName', dataIndex: 'dmName', width: 130, exportText: (r: SessionItem) => r.dmName ?? '' },
  { title: '上座', key: 'seat', dataIndex: 'seatSold', width: 130, sorter: true },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100 },
  { title: '营业额', key: 'revenueAmount', dataIndex: 'revenueAmount', width: 120, align: 'right', sorter: true },
  { title: '操作', key: 'action', width: 300, fixed: 'right', hideInExport: true, hideInSetting: true }
]

function formatDate(value?: string): string {
  return fmtDate(value)
}

function seatPercent(record: SessionItem): number {
  const totalSeat = record.seatTotal || 0
  if (!totalSeat) return 0
  return Math.min(100, Math.round(((record.seatSold || 0) / totalSeat) * 100))
}

/* ---------------------- 安排 DM ---------------------- */
const assignOpen = ref(false)
const assignLoading = ref(false)
const assignError = ref('')
const assignSubmitting = ref(false)
const availableDms = ref<AvailableDm[]>([])
const selectedDmId = ref<number | undefined>(undefined)
const assignTarget = ref<SessionItem | null>(null)

function dmKey(item: AvailableDm): number {
  return Number(item.dmId ?? item.id ?? 0)
}

function dmName(item: AvailableDm): string {
  return String(item.stageName ?? item.dmName ?? `DM #${dmKey(item)}`)
}

function openAssign(record: SessionItem): void {
  assignTarget.value = record
  selectedDmId.value = record.dmId ?? undefined
  assignOpen.value = true
  void loadAvailableDms()
}

async function loadAvailableDms(): Promise<void> {
  if (!assignTarget.value) return
  assignLoading.value = true
  assignError.value = ''
  try {
    const res = await listAvailableDms(assignTarget.value.id)
    availableDms.value = Array.isArray(res) ? res : []
  } catch (e) {
    availableDms.value = []
    assignError.value = (e as Error).message || 'DM 推荐列表加载失败'
  } finally {
    assignLoading.value = false
  }
}

async function onAssignConfirm(): Promise<void> {
  if (!assignTarget.value || !selectedDmId.value) return
  assignSubmitting.value = true
  try {
    await assignSessionDm(assignTarget.value.id, selectedDmId.value)
    toast.success('DM 安排成功')
    assignOpen.value = false
    await load()
  } catch (e) {
    // 50002 排班冲突 / 50004 场次已有 DM：后端 message 已足够明确，额外给出红色提示
    if (e instanceof BizError) {
      toast.error(e.message || 'DM 安排失败，请检查排班冲突')
    }
  } finally {
    assignSubmitting.value = false
  }
}

/* ---------------------- 核销 / 结场 / 取消 ---------------------- */
async function onCheckin(record: SessionItem): Promise<void> {
  const ok = await confirmModal({
    title: '核销开场',
    content: `确认核销场次 ${record.sessionNo} 并开始本场吗？`
  })
  if (!ok) return
  try {
    await checkinSession(record.id)
    toast.success('核销成功，场次已开始')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

async function onFinish(record: SessionItem): Promise<void> {
  const ok = await confirmModal({
    title: '结场',
    content: `确认结束场次 ${record.sessionNo} 吗？结场后将结算 DM 绩效与剧本销量。`
  })
  if (!ok) return
  try {
    await finishSession(record.id)
    toast.success('结场成功')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

const cancelOpen = ref(false)
const cancelLoading = ref(false)
const cancelReason = ref('')
const cancelTarget = ref<SessionItem | null>(null)

function openCancel(record: SessionItem): void {
  cancelTarget.value = record
  cancelReason.value = ''
  cancelOpen.value = true
}

async function onCancelConfirm(): Promise<void> {
  if (!cancelTarget.value) return
  if (!cancelReason.value.trim()) {
    toast.warning('请填写取消原因')
    return
  }
  cancelLoading.value = true
  try {
    await cancelSession(cancelTarget.value.id, cancelReason.value.trim())
    toast.success('场次已取消')
    cancelOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    cancelLoading.value = false
  }
}

/* ---------------------- 手动开台 ---------------------- */
const createOpen = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<any>(null)

const createForm = reactive({
  scriptId: undefined as number | undefined,
  contactName: '',
  contactPhone: '',
  sessionDate: dayjs().format('YYYY-MM-DD'),
  timeSlotId: 2,
  roomId: undefined as number | undefined,
  seatTotal: 6,
  remark: ''
})

const createRules = {
  scriptId: [{ required: true, message: '请选择剧本', trigger: 'change' }],
  contactName: [{ required: true, message: '请填写联系人姓名', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请填写联系人手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  sessionDate: [{ required: true, message: '请选择场次日期', trigger: 'change' }],
  timeSlotId: [{ required: true, message: '请选择营业时段', trigger: 'change' }],
  seatTotal: [{ required: true, message: '请输入总座位数', trigger: 'change' }]
}

function openCreate(): void {
  createForm.scriptId = undefined
  createForm.contactName = ''
  createForm.contactPhone = ''
  createForm.sessionDate = dayjs().format('YYYY-MM-DD')
  createForm.timeSlotId = 2
  createForm.roomId = undefined
  createForm.seatTotal = 6
  createForm.remark = ''
  createOpen.value = true
}

/** 选择剧本后按剧本人数区间预填座位数 */
function onScriptPick(value: unknown): void {
  const script = scriptList.value.find((item) => item.id === value)
  if (script && script.maxPlayers) createForm.seatTotal = script.maxPlayers
}

async function onCreateSubmit(): Promise<void> {
  try {
    await createFormRef.value?.validate()
  } catch {
    return
  }
  createSubmitting.value = true
  try {
    await createSession({
      ...createForm,
      // 后端 SessionCreateDTO 用 playerCount 作为开台座位数
      playerCount: createForm.seatTotal,
      // 后端 SessionCreateDTO 不识别 startTime/endTime，时段由服务端按剧本时长推导
      contactName: createForm.contactName.trim(),
      contactPhone: createForm.contactPhone.trim()
    })
    toast.success('开台成功')
    createOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    createSubmitting.value = false
  }
}

/* ---------------------- 详情 ---------------------- */
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref<SessionDetail | null>(null)
const detailId = ref<number | undefined>(undefined)
const checkinCode = ref('')
const checkinLoading = ref(false)
const checkinResult = ref<Awaited<ReturnType<typeof checkinOrder>> | null>(null)

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailLoading.value = true
  detailError.value = ''
  try {
    detail.value = await getSession(id)
  } catch (e) {
    detail.value = null
    detailError.value = (e as Error).message || '场次详情加载失败'
  } finally {
    detailLoading.value = false
  }
}

async function onCheckinByCode(): Promise<void> {
  const code = checkinCode.value.trim()
  if (!code) {
    toast.warning('请扫描或输入核销码')
    return
  }
  checkinLoading.value = true
  try {
    checkinResult.value = await checkinOrder({ code, sessionId: detailId.value })
    toast.success(`${checkinResult.value.nickname || '玩家'} 核销成功`)
    checkinCode.value = ''
    await loadDetail(detailId.value)
  } catch {
    checkinResult.value = null
  } finally {
    checkinLoading.value = false
  }
}

function openDetail(record: SessionItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}

function filterOption(input: string, option: { label: string }): boolean {
  return String(option.label).toLowerCase().includes(input.toLowerCase())
}
</script>

<style scoped>
.checkin-panel {
  margin-top: 4px;
}

.checkin-result {
  margin-top: 12px;
}

.checkin-list {
  margin: 12px 0 0;
  padding: 0;
  list-style: none;
}

.checkin-list li {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.checkin-list__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.checkin-list__count {
  color: var(--text-secondary, #8b8b96);
  font-size: 12px;
}

.seat-cell {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.seat-cell__text {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
  white-space: nowrap;
}

.seat-cell :deep(.ant-progress-text) { font-size: 10px; }

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}

.assign-alert { margin-bottom: var(--sp-3); }

.assign-list {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  width: 100%;
}

.assign-item {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-3);
  padding: var(--sp-3);
  border: 1px solid var(--c-border);
  border-radius: var(--r-sm);
  cursor: pointer;
  transition: border-color var(--d-fast) var(--ease-out), background var(--d-fast) var(--ease-out);
}

.assign-item:hover { border-color: var(--c-brand); background: var(--c-brand-soft); }

.assign-item--conflict {
  border-color: var(--c-danger);
  background: var(--c-danger-soft);
  cursor: not-allowed;
}

.assign-item__body { flex: 1; min-width: 0; }

.assign-item__head {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
}

.assign-item__name {
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
}

.assign-item__meta {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  margin-top: var(--sp-1);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  flex-wrap: wrap;
}

.assign-item__conflict {
  margin: var(--sp-2) 0 0;
  font-size: var(--fs-xs);
  color: var(--c-danger);
  font-weight: var(--fw-medium);
}
</style>
