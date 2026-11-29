<template>
  <div class="page">
    <PageHeader title="损坏维修" sub-title="剧本损坏登记、维修费用与状态变更记录">
      <template #extra>
        <a-button v-perm="'script:damage'" type="primary" :disabled="!selectedScriptId" @click="openModal">
          <template #icon><ToolOutlined /></template>
          登记记录
        </a-button>
      </template>
    </PageHeader>

    <section class="app-card">
      <div class="damage__picker">
        <span class="damage__picker-label">选择剧本</span>
        <a-select
          v-model:value="selectedScriptId"
          show-search
          placeholder="输入剧本名称搜索"
          style="width: 320px"
          :options="scriptOptions"
          :filter-option="filterScriptOption"
          @change="onScriptChange"
        />
        <a-button :disabled="!selectedScriptId" @click="load">
          <template #icon><ReloadOutlined /></template>
          刷新记录
        </a-button>
      </div>
    </section>

    <!-- 维修费用统计 -->
    <div class="grid grid-4">
      <StatCard title="记录总数" :value="stats.total" suffix="条" tone="info" :icon="ProfileOutlined" />
      <StatCard title="维修费用合计" :value="stats.cost" format="money" prefix="¥" tone="brand" :icon="AccountBookOutlined" />
      <StatCard title="损坏涉及套数" :value="stats.damageQuantity" suffix="套" tone="warning" :icon="ToolOutlined" />
      <StatCard
        title="待修复登记"
        :value="stats.pendingRepair"
        suffix="条"
        tone="accent"
        :icon="ExclamationCircleOutlined"
        footer="损坏登记后未登记维修完成的记录数"
      />
    </div>

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1180"
      export-name="剧本损坏维修记录"
      :empty-text="selectedScriptId ? '该剧本暂无记录' : '请先选择剧本'"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'recordType'">
          <StatusTag dict="scriptRecord" :value="record.recordType" :dot="false" />
        </template>
        <template v-else-if="column.key === 'statusChange'">
          <span v-if="record.beforeStatus || record.afterStatus" class="num">
            {{ record.beforeStatus || '—' }} → {{ record.afterStatus || '—' }}
          </span>
          <span v-else class="muted-2">—</span>
        </template>
        <template v-else-if="column.key === 'damageLevel'">
          <StatusTag v-if="record.damageLevel" dict="damageLevel" :value="record.damageLevel" :dot="false" />
          <span v-else class="muted-2">—</span>
        </template>
        <template v-else-if="column.key === 'cost'">
          <MoneyText :value="record.cost" />
        </template>
      </template>
    </DataTable>

    <!-- 登记弹窗 -->
    <a-modal
      v-model:open="modalOpen"
      title="登记损坏 / 维修记录"
      :confirm-loading="submitting"
      centered
      @ok="onSubmit"
    >
      <a-form ref="modalFormRef" :model="modalForm" :rules="modalRules" layout="vertical">
        <a-form-item label="记录类型" name="recordType">
          <a-select v-model:value="modalForm.recordType" :options="recordTypeOptions" />
        </a-form-item>
        <a-form-item v-if="modalForm.recordType === 'DAMAGE'" label="损坏等级" name="damageLevel">
          <a-select v-model:value="modalForm.damageLevel" :options="damageLevelOptions" />
        </a-form-item>
        <a-form-item label="涉及套数" name="quantity">
          <a-input-number v-model:value="modalForm.quantity" :min="1" style="width: 100%" />
        </a-form-item>
        <a-form-item label="维修费用（元）" name="cost">
          <a-input-number v-model:value="modalForm.cost" :min="0" :precision="2" style="width: 100%" />
        </a-form-item>
        <a-form-item label="说明" name="description">
          <a-textarea v-model:value="modalForm.description" :rows="3" placeholder="如：第二幕线索卡被玩家撕坏 2 张，需重新打印" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
/** 损坏维修：按剧本查看状态/损坏记录，登记损坏与维修费用 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  AccountBookOutlined,
  ExclamationCircleOutlined,
  ProfileOutlined,
  ReloadOutlined,
  ToolOutlined
} from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import DataTable from '@/components/DataTable.vue'
import StatCard from '@/components/StatCard.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import { usePagedTable } from '@/composables/usePagedTable'
import { createScriptRecord, pageScriptRecords, pageScripts, type ScriptItem } from '@/api/script'
import { toNumber } from '@/utils/format'
import { toast } from '@/utils/feedback'

const route = useRoute()

const scriptList = ref<ScriptItem[]>([])
const selectedScriptId = ref<number | undefined>(undefined)

const { rows, total, page, size, loading, errorMsg, load, changePage, handleTableChange } = usePagedTable({
  immediate: false,
  size: 10,
  fetcher: (params) => {
    if (!selectedScriptId.value) {
      return Promise.resolve({ records: [], total: 0, page: 1, size: 10, pages: 0 })
    }
    return pageScriptRecords(selectedScriptId.value, params)
  }
})

const scriptOptions = computed(() =>
  scriptList.value.map((item) => ({ label: `${item.name}（${item.code}）`, value: item.id }))
)

function filterScriptOption(input: string, option: { label: string }): boolean {
  return String(option.label).toLowerCase().includes(input.toLowerCase())
}

async function loadScriptOptions(): Promise<void> {
  try {
    const res = await pageScripts({ page: 1, size: 100 })
    scriptList.value = res.records ?? []
  } catch {
    /* 忽略：下拉为空时页面仍可查看统计 */
  }
}

function onScriptChange(): void {
  void load()
}

/* ---------------------- 统计 ---------------------- */
const stats = computed(() => {
  const list = rows.value as any[]
  return {
    total: total.value,
    cost: list.reduce((sum, item) => sum + (toNumber(item.cost) ?? 0), 0),
    damageQuantity: list
      .filter((item) => item.recordType === 'DAMAGE')
      .reduce((sum, item) => sum + (toNumber(item.quantity) ?? 0), 0),
    pendingRepair: list.filter((item) => item.recordType === 'DAMAGE').length
  }
})

/* ---------------------- 表格列 ---------------------- */
const columns = [
  { title: '记录时间', key: 'createdAt', dataIndex: 'createdAt', width: 170, sorter: true },
  { title: '记录类型', key: 'recordType', dataIndex: 'recordType', width: 120, exportText: (r: any) => r.recordType },
  { title: '状态变化', key: 'statusChange', width: 180 },
  { title: '损坏等级', key: 'damageLevel', dataIndex: 'damageLevel', width: 110 },
  { title: '套数', key: 'quantity', dataIndex: 'quantity', width: 80, align: 'right' },
  { title: '维修费用', key: 'cost', dataIndex: 'cost', width: 120, align: 'right', exportText: (r: any) => String(r.cost ?? '') },
  { title: '说明', key: 'description', dataIndex: 'description', ellipsis: true },
  { title: '登记人', key: 'handlerName', dataIndex: 'handlerName', width: 110 }
]

/* ---------------------- 登记弹窗 ---------------------- */
const modalOpen = ref(false)
const submitting = ref(false)
const modalFormRef = ref<any>(null)

const modalForm = reactive({
  recordType: 'DAMAGE',
  damageLevel: 1,
  quantity: 1,
  cost: 0,
  description: ''
})

const recordTypeOptions = [
  { label: '损坏登记', value: 'DAMAGE' },
  { label: '维修完成', value: 'REPAIR' },
  { label: '上架', value: 'PUBLISH' },
  { label: '下架', value: 'UNPUBLISH' },
  { label: '库存变更', value: 'STOCK_CHANGE' }
]

const damageLevelOptions = [
  { label: '轻微', value: 1 },
  { label: '中等', value: 2 },
  { label: '严重报废', value: 3 }
]

const modalRules = {
  recordType: [{ required: true, message: '请选择记录类型', trigger: 'change' }],
  description: [{ required: true, message: '请填写说明', trigger: 'blur' }]
}

function openModal(): void {
  modalForm.recordType = 'DAMAGE'
  modalForm.damageLevel = 1
  modalForm.quantity = 1
  modalForm.cost = 0
  modalForm.description = ''
  modalOpen.value = true
}

async function onSubmit(): Promise<void> {
  if (!selectedScriptId.value) return
  try {
    await modalFormRef.value?.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await createScriptRecord(selectedScriptId.value, { ...modalForm })
    toast.success('登记成功')
    modalOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await loadScriptOptions()
  const fromQuery = toNumber(route.query.scriptId)
  if (fromQuery) {
    selectedScriptId.value = fromQuery
    await load()
  }
})
</script>

<style scoped>
.damage__picker {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  flex-wrap: wrap;
}

.damage__picker-label {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}
</style>
