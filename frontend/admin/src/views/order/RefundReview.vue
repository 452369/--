<template>
  <div class="page">
    <PageHeader title="退款审核" sub-title="处理玩家提交的退款申请，审核通过后自动执行退款" />

    <div class="refund-review__toolbar">
      <a-radio-group v-model:value="statusFilter" button-style="solid" @change="reload">
        <a-radio-button value="PENDING">待审核<span v-if="pendingCount > 0"> ({{ pendingCount }})</span></a-radio-button>
        <a-radio-button value="APPROVED">已通过</a-radio-button>
        <a-radio-button value="REJECTED">已拒绝</a-radio-button>
      </a-radio-group>
      <a-button :loading="loading" @click="reload">刷新</a-button>
    </div>

    <a-table
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      row-key="id"
      :pagination="{ current: page, pageSize: size, total, showSizeChanger: false, onChange: onPageChange }"
      :scroll="{ x: 1100 }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'orderNo'">
          <div class="num">{{ record.orderNo }}</div>
          <div class="muted-2 num">申请 #{{ record.id }}</div>
        </template>
        <template v-else-if="column.key === 'applicant'">
          <div>{{ record.userNickname || ('玩家#' + record.userId) }}</div>
          <div class="muted-2">{{ record.createdAt ? formatDateTime(record.createdAt) : '' }}</div>
        </template>
        <template v-else-if="column.key === 'amount'">
          <MoneyText :value="record.amount" colored />
          <div class="muted-2" v-if="(toNumber(record.fee) ?? 0) > 0">含违约金 {{ formatMoney(record.fee) }}</div>
        </template>
        <template v-else-if="column.key === 'status'">
          <a-tag :color="statusColor(record.status)">{{ record.statusLabel || record.status }}</a-tag>
          <div v-if="record.reviewNote" class="muted-2">{{ record.reviewNote }}</div>
        </template>
        <template v-else-if="column.key === 'action'">
          <template v-if="record.status === 'PENDING'">
            <a-space>
              <a-button type="primary" size="small" :loading="acting === record.id" @click="review(record, true)">同意退款</a-button>
              <a-button size="small" danger :loading="acting === record.id" @click="review(record, false)">拒绝</a-button>
            </a-space>
          </template>
          <span v-else class="muted-2">已处理</span>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import MoneyText from '@/components/MoneyText.vue'
import { get, post } from '@/api/request'
import { toast } from '@/utils/feedback'
import { formatDateTime, formatMoney, toNumber } from '@/utils/format'

interface RefundRequest {
  id: number
  orderId: number
  orderNo?: string
  userId?: number
  userNickname?: string
  scriptName?: string
  reason?: string
  amount?: number | string
  fee?: number | string
  status: string
  statusLabel?: string
  reviewNote?: string | null
  createdAt?: string
}

const columns = [
  { title: '订单号', key: 'orderNo', width: 200 },
  { title: '剧本', key: 'scriptName', dataIndex: 'scriptName', width: 160 },
  { title: '申请人', key: 'applicant', width: 180 },
  { title: '退款原因', key: 'reason', dataIndex: 'reason', width: 220 },
  { title: '预计退款', key: 'amount', width: 140 },
  { title: '状态', key: 'status', width: 160 },
  { title: '操作', key: 'action', width: 200 }
]

const statusFilter = ref<string>('PENDING')
const rows = ref<RefundRequest[]>([])
const loading = ref(false)
const acting = ref<number>(0)
const page = ref(1)
const size = ref(20)
const total = ref(0)
const pendingCount = ref(0)

const statusColor = (s: string) =>
  s === 'PENDING' ? 'orange' : s === 'APPROVED' ? 'green' : s === 'REJECTED' ? 'red' : 'default'

async function load(): Promise<void> {
  loading.value = true
  try {
    const data = await get<{ records: RefundRequest[]; total: number }>('/refund-requests', {
      status: statusFilter.value,
      page: page.value,
      size: size.value
    })
    rows.value = data?.records ?? []
    total.value = data?.total ?? 0
    if (statusFilter.value === 'PENDING') pendingCount.value = total.value
  } catch {
    rows.value = []
  } finally {
    loading.value = false
  }
}

function reload(): void {
  page.value = 1
  void load()
}

function onPageChange(p: number): void {
  page.value = p
  void load()
}

async function review(record: RefundRequest, approved: boolean): Promise<void> {
  acting.value = record.id
  try {
    await post(`/refund-requests/${record.id}/review`, {
      approved,
      note: approved ? '审核通过' : '审核未通过，请联系门店'
    })
    toast.success(approved ? '已同意退款' : '已拒绝申请')
    await load()
  } finally {
    acting.value = 0
  }
}

onMounted(() => void load())
</script>

<style scoped>
.refund-review__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>
