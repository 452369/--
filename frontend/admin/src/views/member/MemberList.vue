<template>
  <div class="page">
    <PageHeader title="会员管理" sub-title="会员信息、储值、积分与流水查询" />

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1560"
      export-name="会员列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 位会员</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'memberNo'">
          <span class="num">{{ record.memberNo }}</span>
        </template>

        <template v-else-if="column.key === 'member'">
          <div>{{ record.nickname || record.realName || '—' }}</div>
          <div class="muted-2 num">{{ record.phone || '—' }}</div>
        </template>

        <template v-else-if="column.key === 'levelCode'">
          <StatusTag dict="memberLevel" :value="record.levelCode" :dot="false" :text="record.levelName" />
        </template>

        <template v-else-if="column.key === 'balance'">
          <MoneyText :value="record.balance" bold />
          <div class="muted-2 member-gift">赠送 {{ formatMoney(record.giftBalance) }}</div>
        </template>

        <template v-else-if="column.key === 'points'">
          <span class="num">{{ formatNumber(record.points) }}</span>
        </template>

        <template v-else-if="column.key === 'totalRecharge'">
          <MoneyText :value="record.totalRecharge" />
        </template>

        <template v-else-if="column.key === 'totalConsume'">
          <MoneyText :value="record.totalConsume" />
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="memberStatus" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            <a-button v-perm="'member:recharge'" type="link" size="small" @click="openRecharge(record)">储值</a-button>
            <a-button v-perm="'member:points'" type="link" size="small" @click="openPoints(record)">积分</a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 储值 -->
    <a-modal
      v-model:open="rechargeOpen"
      title="会员储值"
      :confirm-loading="rechargeLoading"
      centered
      @ok="onRechargeSubmit"
    >
      <a-alert
        v-if="currentMember"
        class="member-alert"
        type="info"
        show-icon
        :message="`${currentMember.nickname || currentMember.memberNo} · 当前余额 ${formatMoney(currentMember.balance)}（赠送 ${formatMoney(currentMember.giftBalance)}）`"
      />
      <a-form :model="rechargeForm" layout="vertical">
        <a-form-item label="储值规则">
          <a-select
            v-model:value="rechargeForm.ruleId"
            placeholder="选择储值档位（可不选，直接填写金额）"
            allow-clear
            :options="ruleOptions"
            @change="onRuleChange"
          />
        </a-form-item>
        <a-form-item label="储值金额（元）">
          <a-input-number v-model:value="rechargeForm.amount" :min="0" :precision="2" style="width: 100%" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="rechargeForm.remark" placeholder="如：门店活动充值" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 积分调整 -->
    <a-modal
      v-model:open="pointsOpen"
      title="积分调整"
      :confirm-loading="pointsLoading"
      centered
      @ok="onPointsSubmit"
    >
      <a-alert
        v-if="currentMember"
        class="member-alert"
        type="info"
        show-icon
        :message="`当前可用积分 ${formatNumber(currentMember.points)}`"
      />
      <a-form :model="pointsForm" layout="vertical">
        <a-form-item label="积分变动（正数增加 / 负数扣减）">
          <a-input-number v-model:value="pointsForm.points" style="width: 100%" />
        </a-form-item>
        <a-form-item label="调整原因">
          <a-textarea v-model:value="pointsForm.remark" :rows="3" placeholder="请填写调整原因（必填）" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 详情 + 流水 -->
    <a-drawer v-model:open="detailOpen" title="会员详情" :width="720" destroy-on-close>
      <a-skeleton v-if="detailLoading" active :paragraph="{ rows: 8 }" />
      <ErrorState v-else-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <template v-else-if="detail">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="会员卡号">
            <span class="num">{{ detail.memberNo }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="等级">
            <StatusTag dict="memberLevel" :value="detail.levelCode" :dot="false" :text="detail.levelName" />
          </a-descriptions-item>
          <a-descriptions-item label="昵称">{{ detail.nickname || '—' }}</a-descriptions-item>
          <a-descriptions-item label="手机号">
            <span class="num">{{ detail.phone || '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="储值余额">
            <MoneyText :value="detail.balance" bold />
          </a-descriptions-item>
          <a-descriptions-item label="赠送余额">
            <MoneyText :value="detail.giftBalance" />
          </a-descriptions-item>
          <a-descriptions-item label="可用积分">
            <span class="num">{{ formatNumber(detail.points) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="累计充值">
            <MoneyText :value="detail.totalRecharge" />
          </a-descriptions-item>
          <a-descriptions-item label="累计消费">
            <MoneyText :value="detail.totalConsume" />
          </a-descriptions-item>
          <a-descriptions-item label="到店场次">
            <span class="num">{{ detail.totalSessions }} 场</span>
          </a-descriptions-item>
          <a-descriptions-item label="入会时间">
            <span class="num">{{ formatDateTime(detail.joinAt) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="状态">
            <StatusTag dict="memberStatus" :value="detail.status" />
          </a-descriptions-item>
        </a-descriptions>

        <a-tabs v-model:activeKey="flowTab" class="member-flows" @change="onFlowTabChange">
          <a-tab-pane key="balance" tab="储值流水">
            <a-table
              :data-source="balanceFlows"
              :columns="balanceColumns"
              :loading="flowLoading"
              :pagination="flowPagination"
              row-key="id"
              size="small"
              @change="onBalanceFlowPage"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.key === 'flowType'">
                  <StatusTag dict="balanceFlow" :value="record.flowType" :dot="false" />
                </template>
                <template v-else-if="column.key === 'amount'">
                  <MoneyText :value="record.amount" colored signed />
                </template>
                <template v-else-if="column.key === 'afterBalance'">
                  <MoneyText :value="record.afterBalance" />
                </template>
              </template>
            </a-table>
          </a-tab-pane>

          <a-tab-pane key="points" tab="积分流水">
            <a-table
              :data-source="pointsFlows"
              :columns="pointsColumns"
              :loading="flowLoading"
              :pagination="flowPagination"
              row-key="id"
              size="small"
              @change="onPointsFlowPage"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.key === 'flowType'">
                  <StatusTag dict="pointsFlow" :value="record.flowType" :dot="false" />
                </template>
                <template v-else-if="column.key === 'points'">
                  <span class="num">{{ record.points > 0 ? '+' : '' }}{{ record.points }}</span>
                </template>
                <template v-else-if="column.key === 'afterPoints'">
                  <span class="num">{{ record.afterPoints }}</span>
                </template>
              </template>
            </a-table>
          </a-tab-pane>
        </a-tabs>
      </template>
      <EmptyState v-else title="暂无会员数据" />
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
/** 会员管理：列表 + 储值 / 积分调整 + 流水抽屉 */
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import {
  adjustMemberPoints,
  getMember,
  listMemberLevels,
  listRechargeRules,
  pageBalanceFlows,
  pageMembers,
  pagePointsFlows,
  rechargeMember,
  type FlowRecord,
  type MemberItem,
  type RechargeRule
} from '@/api/member'
import { formatDateTime, formatMoney, formatNumber } from '@/utils/format'
import { toast } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageMembers(params),
    defaultFilters: { keyword: '', levelId: undefined, status: undefined }
  })

const levelOptions = ref<{ label: string; value: number }[]>([])
const rules = ref<RechargeRule[]>([])

onMounted(async () => {
  try {
    const [levels, rechargeRules] = await Promise.all([listMemberLevels(), listRechargeRules()])
    levelOptions.value = (levels ?? []).map((item) => ({ label: item.name, value: item.id }))
    rules.value = rechargeRules ?? []
  } catch {
    /* 字典失败不影响列表 */
  }
})

const searchFields = computed<SearchField[]>(() => [
  { field: 'keyword', label: '关键字', placeholder: '会员卡号 / 昵称 / 手机号', span: 8 },
  { field: 'levelId', label: '会员等级', type: 'select', span: 5, options: levelOptions.value },
  {
    field: 'status',
    label: '状态',
    type: 'select',
    span: 5,
    options: [
      { label: '正常', value: 1 },
      { label: '已冻结', value: 0 }
    ]
  }
])

const columns = [
  { title: '会员卡号', key: 'memberNo', dataIndex: 'memberNo', width: 140, fixed: 'left' },
  { title: '会员', key: 'member', width: 150, exportText: (r: MemberItem) => `${r.nickname ?? ''} ${r.phone ?? ''}` },
  { title: '等级', key: 'levelCode', dataIndex: 'levelCode', width: 120, exportText: (r: MemberItem) => r.levelName ?? r.levelCode ?? '' },
  { title: '储值余额', key: 'balance', dataIndex: 'balance', width: 130, align: 'right', sorter: true },
  { title: '积分', key: 'points', dataIndex: 'points', width: 110, align: 'right', sorter: true },
  { title: '累计充值', key: 'totalRecharge', dataIndex: 'totalRecharge', width: 120, align: 'right', sorter: true },
  { title: '累计消费', key: 'totalConsume', dataIndex: 'totalConsume', width: 120, align: 'right', sorter: true },
  { title: '到店场次', key: 'totalSessions', dataIndex: 'totalSessions', width: 110, align: 'right', sorter: true },
  { title: '入会时间', key: 'joinAt', dataIndex: 'joinAt', width: 170 },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100, exportText: (r: MemberItem) => (r.status === 1 ? '正常' : '已冻结') },
  { title: '操作', key: 'action', width: 180, fixed: 'right', hideInExport: true, hideInSetting: true }
]

const currentMember = ref<MemberItem | null>(null)

/* ---------------------- 储值 ---------------------- */
const rechargeOpen = ref(false)
const rechargeLoading = ref(false)
const rechargeForm = reactive({ ruleId: undefined as number | undefined, amount: 0, remark: '' })

const ruleOptions = computed(() =>
  rules.value.map((item) => ({
    label: `${item.name}（充 ${formatMoney(item.rechargeAmount)} 送 ${formatMoney(item.giftAmount)} + ${item.giftPoints} 积分）`,
    value: item.id
  }))
)

function openRecharge(record: MemberItem): void {
  currentMember.value = record
  rechargeForm.ruleId = undefined
  rechargeForm.amount = 0
  rechargeForm.remark = ''
  rechargeOpen.value = true
}

function onRuleChange(value: unknown): void {
  const rule = rules.value.find((item) => item.id === value)
  if (rule) rechargeForm.amount = Number(rule.rechargeAmount)
}

async function onRechargeSubmit(): Promise<void> {
  if (!currentMember.value) return
  if (!rechargeForm.amount || rechargeForm.amount <= 0) {
    toast.warning('请输入大于 0 的储值金额')
    return
  }
  rechargeLoading.value = true
  try {
    const res = await rechargeMember(currentMember.value.id, { ...rechargeForm })
    const gift = res?.giftAmount ?? 0
    toast.success(gift ? `储值成功，赠送 ${formatMoney(gift)}` : '储值成功')
    rechargeOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    rechargeLoading.value = false
  }
}

/* ---------------------- 积分调整 ---------------------- */
const pointsOpen = ref(false)
const pointsLoading = ref(false)
const pointsForm = reactive({ points: 0, remark: '' })

function openPoints(record: MemberItem): void {
  currentMember.value = record
  pointsForm.points = 0
  pointsForm.remark = ''
  pointsOpen.value = true
}

async function onPointsSubmit(): Promise<void> {
  if (!currentMember.value) return
  if (!pointsForm.points) {
    toast.warning('请输入积分变动值')
    return
  }
  if (!pointsForm.remark.trim()) {
    toast.warning('请填写调整原因')
    return
  }
  pointsLoading.value = true
  try {
    // 后端要求 type 必填，人工调整统一走 ADJUST
    await adjustMemberPoints(currentMember.value.id, { ...pointsForm, type: 'ADJUST' })
    toast.success('积分调整成功')
    pointsOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    pointsLoading.value = false
  }
}

/* ---------------------- 详情与流水 ---------------------- */
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref<MemberItem | null>(null)
const detailId = ref<number | undefined>(undefined)

const flowTab = ref<'balance' | 'points'>('balance')
const flowLoading = ref(false)
const balanceFlows = ref<FlowRecord[]>([])
const pointsFlows = ref<FlowRecord[]>([])
const flowPage = ref(1)
const flowTotal = ref(0)
const flowSize = 5

const flowPagination = computed(() => ({
  current: flowPage.value,
  pageSize: flowSize,
  total: flowTotal.value,
  size: 'small' as const,
  showSizeChanger: false
}))

const balanceColumns = [
  { title: '流水号', key: 'flowNo', dataIndex: 'flowNo', width: 140 },
  { title: '类型', key: 'flowType', dataIndex: 'flowType', width: 90 },
  { title: '金额', key: 'amount', dataIndex: 'amount', width: 110, align: 'right' },
  { title: '余额', key: 'afterBalance', dataIndex: 'afterBalance', width: 110, align: 'right' },
  { title: '备注', key: 'remark', dataIndex: 'remark' },
  { title: '时间', key: 'createdAt', dataIndex: 'createdAt', width: 150 }
]

const pointsColumns = [
  { title: '流水号', key: 'flowNo', dataIndex: 'flowNo', width: 140 },
  { title: '类型', key: 'flowType', dataIndex: 'flowType', width: 90 },
  { title: '积分', key: 'points', dataIndex: 'points', width: 90, align: 'right' },
  { title: '剩余积分', key: 'afterPoints', dataIndex: 'afterPoints', width: 100, align: 'right' },
  { title: '备注', key: 'remark', dataIndex: 'remark' },
  { title: '时间', key: 'createdAt', dataIndex: 'createdAt', width: 150 }
]

async function loadFlows(): Promise<void> {
  if (!detailId.value) return
  flowLoading.value = true
  try {
    if (flowTab.value === 'balance') {
      const res = await pageBalanceFlows(detailId.value, { page: flowPage.value, size: flowSize })
      balanceFlows.value = res.records ?? []
      flowTotal.value = res.total ?? 0
    } else {
      const res = await pagePointsFlows(detailId.value, { page: flowPage.value, size: flowSize })
      pointsFlows.value = res.records ?? []
      flowTotal.value = res.total ?? 0
    }
  } catch {
    balanceFlows.value = []
    pointsFlows.value = []
    flowTotal.value = 0
  } finally {
    flowLoading.value = false
  }
}

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailLoading.value = true
  detailError.value = ''
  try {
    detail.value = await getMember(id)
    flowPage.value = 1
    await loadFlows()
  } catch (e) {
    detail.value = null
    detailError.value = (e as Error).message || '会员详情加载失败'
  } finally {
    detailLoading.value = false
  }
}

function openDetail(record: MemberItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}

function onFlowTabChange(): void {
  flowPage.value = 1
  void loadFlows()
}

function onBalanceFlowPage(pagination: { current?: number }): void {
  flowPage.value = pagination.current ?? 1
  void loadFlows()
}

function onPointsFlowPage(pagination: { current?: number }): void {
  flowPage.value = pagination.current ?? 1
  void loadFlows()
}
</script>

<style scoped>
.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}

.member-gift { font-size: var(--fs-xs); }

.member-alert { margin-bottom: var(--sp-3); }

.member-flows { margin-top: var(--sp-5); }
</style>
