<template>
  <div class="page">
    <PageHeader title="订单管理" sub-title="订单查询、详情、退款与取消" />

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1960"
      export-name="订单列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 笔订单</a-tag>
        <a-tag v-if="paidSummary" color="green">本页实付合计 {{ paidSummary }}</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'orderNo'">
          <span class="num">{{ record.orderNo }}</span>
          <div class="muted-2">{{ orderTypeText(record.orderType) }}</div>
        </template>

        <template v-else-if="column.key === 'contact'">
          <div>{{ record.contactName }}</div>
          <div class="muted-2 num">{{ record.contactPhone }}</div>
        </template>

        <template v-else-if="column.key === 'sessionStartTime'">
          <span class="num">{{ formatDateTime(record.sessionStartTime) }}</span>
        </template>

        <template v-else-if="column.key === 'playerCount'">
          <span class="num">{{ record.playerCount }} 人</span>
        </template>

        <template v-else-if="column.key === 'totalAmount'">
          <MoneyText :value="record.totalAmount" />
        </template>

        <template v-else-if="column.key === 'promotionAmount'">
          <MoneyText :value="record.promotionAmount" colored />
          <div class="muted-2 order-discount">
            等级 {{ formatMoney(record.levelDiscount) }} / 券 {{ formatMoney(record.couponAmount) }} / 积分
            {{ formatMoney(record.pointsDeduct) }}
          </div>
        </template>

        <template v-else-if="column.key === 'payAmount'">
          <MoneyText :value="record.payAmount" bold />
        </template>

        <template v-else-if="column.key === 'paidAmount'">
          <MoneyText :value="record.paidAmount" />
        </template>

        <template v-else-if="column.key === 'refundAmount'">
          <MoneyText :value="record.refundAmount" />
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="order" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'payType'">
          <StatusTag v-if="record.payType" dict="payType" :value="record.payType" :dot="false" />
          <span v-else class="muted-2">—</span>
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            <a-button
              v-perm="'order:refund'"
              type="link"
              size="small"
              :disabled="!canRefund(record)"
              @click="openRefund(record)"
            >
              退款
            </a-button>
            <a-button
              v-perm="'order:cancel'"
              type="link"
              size="small"
              danger
              :disabled="record.status !== 'PENDING_PAY'"
              @click="openCancel(record)"
            >
              取消
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 详情抽屉 -->
    <a-drawer v-model:open="detailOpen" title="订单详情" :width="680" destroy-on-close>
      <a-skeleton v-if="detailLoading" active :paragraph="{ rows: 10 }" />
      <ErrorState v-else-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <template v-else-if="detail">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="订单号">
            <span class="num">{{ detail.orderNo }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="状态">
            <StatusTag dict="order" :value="detail.status" />
          </a-descriptions-item>
          <a-descriptions-item label="联系人">{{ detail.contactName }}</a-descriptions-item>
          <a-descriptions-item label="联系电话">
            <span class="num">{{ detail.contactPhone }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="剧本">{{ detail.scriptName || `#${detail.scriptId}` }}</a-descriptions-item>
          <a-descriptions-item label="人数">
            <span class="num">{{ detail.playerCount }} 人</span>
          </a-descriptions-item>
          <a-descriptions-item label="单价">
            <MoneyText :value="detail.unitPrice" />
          </a-descriptions-item>
          <a-descriptions-item label="原价">
            <MoneyText :value="detail.totalAmount" />
          </a-descriptions-item>
          <a-descriptions-item label="等级优惠">
            <MoneyText :value="detail.levelDiscount" />
          </a-descriptions-item>
          <a-descriptions-item label="优惠券">
            <MoneyText :value="detail.couponAmount" />
          </a-descriptions-item>
          <a-descriptions-item label="积分抵扣">
            <MoneyText :value="detail.pointsDeduct" />
          </a-descriptions-item>
          <a-descriptions-item label="应付金额">
            <MoneyText :value="detail.payAmount" bold />
          </a-descriptions-item>
          <a-descriptions-item label="实付金额">
            <MoneyText :value="detail.paidAmount" bold />
          </a-descriptions-item>
          <a-descriptions-item label="已退款">
            <MoneyText :value="detail.refundAmount" />
          </a-descriptions-item>
          <a-descriptions-item label="支付方式">
            <StatusTag v-if="detail.payType" dict="payType" :value="detail.payType" :dot="false" />
            <span v-else class="muted-2">—</span>
          </a-descriptions-item>
          <a-descriptions-item label="支付时间">
            <span class="num">{{ formatDateTime(detail.payTime) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="场次开始">
            <span class="num">{{ formatDateTime(detail.sessionStartTime) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="支付超时">
            <span class="num">{{ formatDateTime(detail.expireAt) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="备注" :span="2">{{ detail.remark || '—' }}</a-descriptions-item>
        </a-descriptions>

        <h4 class="order-detail__title">支付流水</h4>
        <a-table
          :data-source="detail.payments ?? payments"
          :columns="paymentColumns"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'channel'">
              <StatusTag dict="payType" :value="record.channel" :dot="false" />
            </template>
            <template v-else-if="column.key === 'status'">
              <StatusTag dict="paymentStatus" :value="record.status" />
            </template>
            <template v-else-if="column.key === 'amount'">
              <MoneyText :value="record.amount" />
            </template>
          </template>
        </a-table>
      </template>
      <EmptyState v-else title="暂无订单数据" />
    </a-drawer>

    <!-- 退款 -->
    <ConfirmModal
      v-model:open="refundOpen"
      title="订单退款"
      danger
      ok-text="确认退款"
      :confirm-loading="refundLoading"
      @confirm="onRefundConfirm"
    >
      <p class="muted">
        订单 <b class="num">{{ refundTarget?.orderNo }}</b> 实付
        <b class="num">{{ formatMoney(refundTarget?.paidAmount) }}</b>，已退款
        <b class="num">{{ formatMoney(refundTarget?.refundAmount) }}</b>。
      </p>
      <a-form layout="vertical">
        <a-form-item label="退款金额（元）">
          <a-input-number v-model:value="refundAmount" :min="0" :precision="2" style="width: 100%" />
        </a-form-item>
        <a-form-item label="退款原因">
          <a-textarea v-model:value="refundReason" :rows="3" placeholder="请填写退款原因（必填）" />
        </a-form-item>
      </a-form>
      <a-alert type="warning" show-icon message="退款金额将按后端时间窗规则扣除违约金，实际退款以后端返回为准。" />
    </ConfirmModal>

    <!-- 取消 -->
    <ConfirmModal
      v-model:open="cancelOpen"
      title="取消订单"
      danger
      ok-text="确认取消"
      :confirm-loading="cancelLoading"
      @confirm="onCancelConfirm"
    >
      <p class="muted">仅待支付订单可直接取消。</p>
      <a-textarea v-model:value="cancelReason" :rows="3" placeholder="请填写取消原因（必填）" />
    </ConfirmModal>
  </div>
</template>

<script setup lang="ts">
/** 订单管理：多条件筛选 + 详情抽屉 + 退款 / 取消 + 导出 */
import { computed, ref } from 'vue'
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
  cancelOrder,
  getOrder,
  listOrderPayments,
  pageOrders,
  refundOrder,
  type OrderItem,
  type PaymentRecord
} from '@/api/order'
import { formatDateTime, formatMoney, toNumber } from '@/utils/format'
import { statusOptions } from '@/constants/status'
import { toast } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageOrders(params),
    defaultFilters: { orderNo: '', status: undefined, dateRange: undefined }
  })

const searchFields: SearchField[] = [
  { field: 'orderNo', label: '订单号', placeholder: '如 OD20240001', span: 6 },
  { field: 'status', label: '订单状态', type: 'select', span: 5, options: statusOptions('order') },
  { field: 'dateRange', label: '下单时间', type: 'dateRange', span: 8 }
]

const columns = [
  { title: '订单号', key: 'orderNo', dataIndex: 'orderNo', width: 160, fixed: 'left' },
  { title: '联系人', key: 'contact', width: 140, exportText: (r: OrderItem) => `${r.contactName} ${r.contactPhone}` },
  { title: '剧本', key: 'scriptName', dataIndex: 'scriptName', width: 140, exportText: (r: OrderItem) => r.scriptName ?? '' },
  { title: '场次开始', key: 'sessionStartTime', dataIndex: 'sessionStartTime', width: 170 },
  { title: '人数', key: 'playerCount', dataIndex: 'playerCount', width: 80, align: 'right' },
  { title: '原价', key: 'totalAmount', dataIndex: 'totalAmount', width: 110, align: 'right' },
  { title: '优惠合计', key: 'promotionAmount', dataIndex: 'promotionAmount', width: 200, align: 'right' },
  { title: '应付', key: 'payAmount', dataIndex: 'payAmount', width: 110, align: 'right', sorter: true },
  { title: '实付', key: 'paidAmount', dataIndex: 'paidAmount', width: 110, align: 'right', sorter: true },
  { title: '已退款', key: 'refundAmount', dataIndex: 'refundAmount', width: 110, align: 'right' },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100 },
  { title: '支付方式', key: 'payType', dataIndex: 'payType', width: 110, exportText: (r: OrderItem) => r.payType ?? '' },
  { title: '下单时间', key: 'createdAt', dataIndex: 'createdAt', width: 170, sorter: true },
  { title: '操作', key: 'action', width: 190, fixed: 'right', hideInExport: true, hideInSetting: true }
]

const paymentColumns = [
  { title: '支付流水号', key: 'paymentNo', dataIndex: 'paymentNo', width: 160 },
  { title: '渠道', key: 'channel', dataIndex: 'channel', width: 110 },
  { title: '金额', key: 'amount', dataIndex: 'amount', width: 110, align: 'right' },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100 },
  { title: '回调时间', key: 'callbackAt', dataIndex: 'callbackAt', width: 170 }
]

const paidSummary = computed(() => {
  const sum = (rows.value as OrderItem[]).reduce((acc, item) => acc + (toNumber(item.paidAmount) ?? 0), 0)
  return sum > 0 ? formatMoney(sum) : ''
})

function orderTypeText(type: string): string {
  const map: Record<string, string> = { GROUP: '拼局订单', FULL_CAR: '整车预约', WALK_IN: '散客开台' }
  return map[type] ?? type
}

function canRefund(record: OrderItem): boolean {
  if (!['PAID', 'COMPLETED'].includes(record.status)) return false
  return (toNumber(record.paidAmount) ?? 0) - (toNumber(record.refundAmount) ?? 0) > 0
}

/* ---------------------- 详情 ---------------------- */
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref<OrderItem | null>(null)
const payments = ref<PaymentRecord[]>([])
const detailId = ref<number | undefined>(undefined)

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailLoading.value = true
  detailError.value = ''
  try {
    const [order, flow] = await Promise.all([getOrder(id), listOrderPayments(id).catch(() => [])])
    detail.value = order
    payments.value = Array.isArray(flow) ? flow : []
  } catch (e) {
    detail.value = null
    payments.value = []
    detailError.value = (e as Error).message || '订单详情加载失败'
  } finally {
    detailLoading.value = false
  }
}

function openDetail(record: OrderItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}

/* ---------------------- 退款 ---------------------- */
const refundOpen = ref(false)
const refundLoading = ref(false)
const refundAmount = ref(0)
const refundReason = ref('')
const refundTarget = ref<OrderItem | null>(null)

function openRefund(record: OrderItem): void {
  refundTarget.value = record
  refundAmount.value = Math.max(0, (toNumber(record.paidAmount) ?? 0) - (toNumber(record.refundAmount) ?? 0))
  refundReason.value = ''
  refundOpen.value = true
}

async function onRefundConfirm(): Promise<void> {
  if (!refundTarget.value) return
  if (!refundReason.value.trim()) {
    toast.warning('请填写退款原因')
    return
  }
  refundLoading.value = true
  try {
    await refundOrder(refundTarget.value.id, {
      amount: refundAmount.value,
      reason: refundReason.value.trim()
    })
    toast.success('退款申请已提交')
    refundOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    refundLoading.value = false
  }
}

/* ---------------------- 取消 ---------------------- */
const cancelOpen = ref(false)
const cancelLoading = ref(false)
const cancelReason = ref('')
const cancelTarget = ref<OrderItem | null>(null)

function openCancel(record: OrderItem): void {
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
    await cancelOrder(cancelTarget.value.id, cancelReason.value.trim())
    toast.success('订单已取消')
    cancelOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    cancelLoading.value = false
  }
}
</script>

<style scoped>
.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}

.order-discount {
  font-size: var(--fs-xs);
  margin-top: 2px;
}

.order-detail__title {
  margin: var(--sp-5) 0 var(--sp-3);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
}
</style>
