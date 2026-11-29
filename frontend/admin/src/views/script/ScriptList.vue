<template>
  <div class="page">
    <PageHeader title="剧本管理" sub-title="剧本库维护、上下架与库存管理">
      <template #extra>
        <a-button v-perm="'script:create'" type="primary" @click="router.push('/scripts/create')">
          <template #icon><PlusOutlined /></template>
          新增剧本
        </a-button>
      </template>
    </PageHeader>

    <SearchForm
      :model-value="filters"
      :fields="searchFields"
      :loading="loading"
      @search="search"
      @reset="reset"
    />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1560"
      export-name="剧本列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 个剧本</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'name'">
          <div class="script-cell">
            <ScriptCover :name="record.name" :cover="record.cover" :category="record.category" size="md" />
            <div class="script-cell__info">
              <span class="script-cell__name">{{ record.name }}</span>
              <span class="script-cell__code num">{{ record.code }}</span>
              <span v-if="record.tags" class="script-cell__tags">{{ record.tags }}</span>
            </div>
          </div>
        </template>

        <template v-else-if="column.key === 'category'">
          <StatusTag dict="scriptCategory" :value="record.category" :dot="false" />
        </template>

        <template v-else-if="column.key === 'difficulty'">
          <span class="num">{{ record.difficulty }} 级</span>
          <span class="muted-2"> · {{ difficultyText(record.difficulty) }}</span>
        </template>

        <template v-else-if="column.key === 'players'">
          <span class="num">{{ record.minPlayers }}-{{ record.maxPlayers }} 人</span>
        </template>

        <template v-else-if="column.key === 'durationMinutes'">
          <span class="num">{{ formatDuration(record.durationMinutes) }}</span>
        </template>

        <template v-else-if="column.key === 'price'">
          <MoneyText :value="record.price" bold />
          <div v-if="record.originalPrice" class="muted-2 script-price-origin num">
            {{ formatMoney(record.originalPrice) }}
          </div>
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="script" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'rating'">
          <span class="num">{{ Number(record.rating || 0).toFixed(2) }}</span>
          <span class="muted-2"> ({{ record.ratingCount }})</span>
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button v-perm="'script:update'" type="link" size="small" @click="router.push(`/scripts/${record.id}/edit`)">
              编辑
            </a-button>

            <a-dropdown>
              <a-button v-perm="'script:publish'" type="link" size="small">状态 <DownOutlined /></a-button>
              <template #overlay>
                <a-menu @click="statusMenuHandler(record)">
                  <a-menu-item key="ON_SHELF">上架</a-menu-item>
                  <a-menu-item key="OFF_SHELF">下架</a-menu-item>
                  <a-menu-item key="MAINTAINING">转维护中</a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>

            <a-button type="link" size="small" @click="router.push({ path: '/scripts/damage', query: { scriptId: record.id } })">
              记录
            </a-button>

            <a-button v-perm="'script:delete'" type="link" size="small" danger @click="onDelete(record)">
              删除
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>
  </div>
</template>

<script setup lang="ts">
/** 剧本管理：筛选 + 分页 + 排序 + 列配置 + 导出 CSV + 上下架/删除 */
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { DownOutlined, PlusOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import ScriptCover from '@/components/ScriptCover.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import { deleteScript, pageScripts, updateScriptStatus, type ScriptItem } from '@/api/script'
import { useDictStore } from '@/stores/dict'
import { formatDuration, formatMoney } from '@/utils/format'
import { difficultyText, statusOptions } from '@/constants/status'
import { confirmModal, toast } from '@/utils/feedback'

const router = useRouter()
const dictStore = useDictStore()

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageScripts(params),
    defaultFilters: {
      keyword: '',
      category: undefined,
      status: undefined,
      difficulty: undefined,
      minPrice: undefined,
      maxPrice: undefined
    }
  })

onMounted(() => {
  void dictStore.loadScriptDict()
})

/* ---------------------- 筛选配置 ---------------------- */
const categoryOptions = computed(() =>
  (dictStore.categories.length ? dictStore.categories : statusOptions('scriptCategory')).map((item) => ({
    label: String(item.label),
    value: String(item.value)
  }))
)

const statusOpts = computed(() =>
  (dictStore.scriptStatuses.length ? dictStore.scriptStatuses : statusOptions('script')).map((item) => ({
    label: String(item.label),
    value: String(item.value)
  }))
)

const searchFields = computed<SearchField[]>(() => [
  { field: 'keyword', label: '关键字', placeholder: '剧本名称 / 编号 / 标签', span: 6 },
  { field: 'category', label: '题材', type: 'select', options: categoryOptions.value, span: 4 },
  { field: 'status', label: '状态', type: 'select', options: statusOpts.value, span: 4 },
  {
    field: 'difficulty',
    label: '难度',
    type: 'select',
    span: 4,
    options: [
      { label: '入门 (1级)', value: 1 },
      { label: '简单 (2级)', value: 2 },
      { label: '进阶 (3级)', value: 3 },
      { label: '困难 (4级)', value: 4 },
      { label: '硬核 (5级)', value: 5 }
    ]
  },
  { field: 'minPrice', label: '最低价', type: 'number', min: 0, span: 3 },
  { field: 'maxPrice', label: '最高价', type: 'number', min: 0, span: 3 }
])

/* ---------------------- 表格列 ---------------------- */
const columns = computed(() => [
  { title: '剧本', key: 'name', dataIndex: 'name', width: 260, fixed: 'left', exportText: (r: ScriptItem) => r.name },
  { title: '题材', key: 'category', dataIndex: 'category', width: 100, exportText: (r: ScriptItem) => r.category },
  { title: '难度', key: 'difficulty', dataIndex: 'difficulty', width: 140, sorter: true },
  { title: '人数', key: 'players', dataIndex: 'minPlayers', width: 100 },
  { title: '时长', key: 'durationMinutes', dataIndex: 'durationMinutes', width: 110, sorter: true },
  {
    title: '单人价',
    key: 'price',
    dataIndex: 'price',
    width: 120,
    align: 'right',
    sorter: true,
    exportText: (r: ScriptItem) => String(r.price)
  },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100, exportText: (r: ScriptItem) => r.status },
  { title: '库存', key: 'stock', dataIndex: 'stock', width: 80, align: 'right', sorter: true },
  { title: '累计场次', key: 'salesCount', dataIndex: 'salesCount', width: 100, align: 'right', sorter: true },
  { title: '评分', key: 'rating', dataIndex: 'rating', width: 110, sorter: true },
  { title: '操作', key: 'action', width: 240, fixed: 'right', hideInExport: true, hideInSetting: true }
])

/* ---------------------- 行操作 ---------------------- */
function statusMenuHandler(record: ScriptItem) {
  return (info: { key: string | number }) => {
    void changeStatus(record, String(info.key))
  }
}

async function changeStatus(record: ScriptItem, status: string): Promise<void> {
  const labelMap: Record<string, string> = { ON_SHELF: '上架', OFF_SHELF: '下架', MAINTAINING: '转维护中' }
  const ok = await confirmModal({
    title: '确认操作',
    content: `确认将《${record.name}》${labelMap[status] ?? status}吗？`
  })
  if (!ok) return
  try {
    await updateScriptStatus(record.id, status)
    toast.success(`《${record.name}》已${labelMap[status] ?? status}`)
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

async function onDelete(record: ScriptItem): Promise<void> {
  const ok = await confirmModal({
    title: '删除剧本',
    content: `确认删除《${record.name}》吗？删除后将从剧本库中移除（软删除）。`,
    okText: '删除',
    danger: true
  })
  if (!ok) return
  try {
    await deleteScript(record.id)
    toast.success('删除成功')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}
</script>

<style scoped>
.script-cell {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.script-cell__info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.script-cell__name {
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
}

.script-cell__code {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.script-cell__tags {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 200px;
}

.script-price-origin {
  font-size: var(--fs-xs);
  text-decoration: line-through;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}
</style>
