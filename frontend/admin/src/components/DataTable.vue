<template>
  <section class="data-table">
    <div class="data-table__toolbar">
      <div class="data-table__left">
        <slot name="toolbar" />
      </div>
      <div class="data-table__right">
        <slot name="toolbar-extra" />

        <a-popover v-if="showColumnSetting" trigger="click" placement="bottomRight">
          <template #content>
            <div class="data-table__cols">
              <p class="data-table__cols-title">列显示</p>
              <a-checkbox-group v-model:value="visibleKeys" :options="checkboxOptions" />
            </div>
          </template>
          <a-button>
            <template #icon><SettingOutlined /></template>
            列设置
          </a-button>
        </a-popover>

        <a-button v-if="showExport" :disabled="!dataSource.length" @click="handleExport">
          <template #icon><DownloadOutlined /></template>
          导出 CSV
        </a-button>
      </div>
    </div>

    <!-- 四态：错误 / 加载骨架 / 成功（空状态由 a-table #empty 呈现） -->
    <ErrorState v-if="error" :message="error" :loading="loading" @retry="emit('retry')" />
    <SkeletonTable v-else-if="loading && !dataSource.length" :rows="rows" :columns="visibleColumns.length" />
    <a-table
      v-else
      :columns="visibleColumns"
      :data-source="dataSource"
      :row-key="rowKey"
      :loading="loading"
      :pagination="paginationConfig"
      :scroll="scrollConfig"
      :row-selection="rowSelection"
      :size="size"
      :bordered="bordered"
      @change="onTableChange"
    >
      <template #empty>
        <EmptyState :title="emptyText" :description="emptyDescription" />
      </template>
      <template #bodyCell="scope">
        <slot name="bodyCell" v-bind="scope" />
      </template>
    </a-table>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { DownloadOutlined, SettingOutlined } from '@ant-design/icons-vue'
import EmptyState from './EmptyState.vue'
import ErrorState from './ErrorState.vue'
import SkeletonTable from './SkeletonTable.vue'
import { exportCsv, type CsvColumn } from '@/utils/csv'

/**
 * 表格封装：分页 / 排序 / 筛选 / 列配置 / 导出 CSV / 四态展示
 * 列定义支持扩展字段：exportText?(record)（导出取值）、hideInExport、hideInSetting
 */
interface Props {
  columns: any[]
  dataSource?: any[]
  rowKey?: string
  loading?: boolean
  error?: string
  total?: number
  page?: number
  pageSize?: number
  /** 导出文件名（不含扩展名） */
  exportName?: string
  showExport?: boolean
  showColumnSetting?: boolean
  scrollX?: number | string
  scrollY?: number | string
  rowSelection?: any
  size?: 'small' | 'middle' | 'large'
  bordered?: boolean
  emptyText?: string
  emptyDescription?: string
  /** 骨架屏行数 */
  rows?: number
}

const props = withDefaults(defineProps<Props>(), {
  dataSource: () => [],
  rowKey: 'id',
  loading: false,
  error: '',
  total: 0,
  page: 1,
  pageSize: 10,
  exportName: 'export',
  showExport: true,
  showColumnSetting: true,
  scrollX: undefined,
  scrollY: undefined,
  rowSelection: undefined,
  size: 'middle',
  bordered: false,
  emptyText: '暂无数据',
  emptyDescription: '调整筛选条件或稍后再试',
  rows: 6
})

const emit = defineEmits<{
  (e: 'update:page', value: number): void
  (e: 'update:pageSize', value: number): void
  (e: 'change', payload: { current?: number; pageSize?: number; sorter?: any; filters?: any }): void
  (e: 'retry'): void
}>()

/* --------------------------- 列配置 --------------------------- */
function keyOf(column: any, index: number): string {
  if (column.key) return String(column.key)
  if (Array.isArray(column.dataIndex)) return column.dataIndex.join('.')
  if (column.dataIndex) return String(column.dataIndex)
  return `col-${index}`
}

const columnKeys = computed(() => props.columns.map((c, i) => keyOf(c, i)))
const visibleKeys = ref<string[]>([])

watch(
  columnKeys,
  (keys) => {
    // 首次或列变化时重置为全部可见
    visibleKeys.value = keys.filter((key) => {
      const column = props.columns.find((c, i) => keyOf(c, i) === key)
      return column?.hideInSetting !== true
    })
  },
  { immediate: true }
)

const checkboxOptions = computed(() =>
  props.columns
    .filter((c) => c.hideInSetting !== true)
    .map((c, i) => ({
      label: typeof c.title === 'string' ? c.title : keyOf(c, i),
      value: keyOf(c, i)
    }))
)

const visibleColumns = computed(() =>
  props.columns.filter((c, i) => {
    if (c.hideInSetting === true) return true
    return visibleKeys.value.includes(keyOf(c, i))
  })
)

/* --------------------------- 分页 / 滚动 --------------------------- */
const paginationConfig = computed(() => ({
  current: props.page,
  pageSize: props.pageSize,
  total: props.total,
  showSizeChanger: true,
  showQuickJumper: true,
  size: 'default',
  pageSizeOptions: ['10', '20', '50', '100'],
  showTotal: (total: number, range: number[]) => `第 ${range[0]}-${range[1]} 条 / 共 ${total} 条`
}))

const scrollConfig = computed(() => ({ x: props.scrollX, y: props.scrollY }))

function onTableChange(pagination: any, filters: any, sorter: any): void {
  emit('update:page', pagination?.current ?? 1)
  emit('update:pageSize', pagination?.pageSize ?? props.pageSize)
  emit('change', { current: pagination?.current, pageSize: pagination?.pageSize, sorter, filters })
}

/* --------------------------- 导出 CSV --------------------------- */
function handleExport(): void {
  const csvColumns: CsvColumn[] = props.columns
    .filter((c) => c.hideInExport !== true)
    .map((c, i) => ({
      title: typeof c.title === 'string' ? c.title : keyOf(c, i),
      dataIndex: c.dataIndex,
      renderText: typeof c.exportText === 'function' ? c.exportText : undefined
    }))
  exportCsv(props.exportName, csvColumns, props.dataSource as Record<string, unknown>[])
}
</script>

<style scoped>
.data-table {
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  box-shadow: var(--sh-1);
  padding: var(--sp-4);
}

.data-table__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  margin-bottom: var(--sp-3);
  flex-wrap: wrap;
}

.data-table__left,
.data-table__right {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
}

.data-table__cols { min-width: 160px; }

.data-table__cols-title {
  margin: 0 0 var(--sp-2);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.data-table :deep(.ant-checkbox-group) {
  display: flex;
  flex-direction: column;
  gap: var(--sp-1);
}
</style>
