<template>
  <div class="page">
    <PageHeader title="操作日志" sub-title="按 traceId / 用户 / 模块检索接口调用记录" />

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1760"
      export-name="操作日志"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 条日志</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'traceId'">
          <a-tooltip :title="record.traceId">
            <span class="num log-trace">{{ record.traceId || '—' }}</span>
          </a-tooltip>
        </template>

        <template v-else-if="column.key === 'operation'">
          <div>{{ record.operation || '—' }}</div>
          <div class="muted-2 num">{{ record.method || '' }}</div>
        </template>

        <template v-else-if="column.key === 'requestUri'">
          <a-tag>{{ record.httpMethod || 'GET' }}</a-tag>
          <span class="num">{{ record.requestUri }}</span>
        </template>

        <template v-else-if="column.key === 'resultCode'">
          <span class="num" :class="record.success === 1 ? 'tone-success' : 'tone-danger'">
            {{ record.resultCode ?? '—' }}
          </span>
        </template>

        <template v-else-if="column.key === 'durationMs'">
          <span class="num">{{ record.durationMs ?? 0 }} ms</span>
        </template>

        <template v-else-if="column.key === 'success'">
          <StatusTag
            :dict="'bool'"
            :value="record.success === 1 ? 'true' : 'false'"
            :text="record.success === 1 ? '成功' : '失败'"
          />
        </template>

        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
        </template>
      </template>
    </DataTable>

    <a-drawer v-model:open="detailOpen" title="日志详情" :width="640" destroy-on-close>
      <template v-if="detail">
        <a-descriptions :column="1" size="small" bordered>
          <a-descriptions-item label="TraceId">
            <span class="num">{{ detail.traceId || '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="操作人">{{ detail.username || '—' }}</a-descriptions-item>
          <a-descriptions-item label="模块 / 操作">{{ detail.module || '—' }} / {{ detail.operation || '—' }}</a-descriptions-item>
          <a-descriptions-item label="请求">
            <span class="num">{{ detail.httpMethod }} {{ detail.requestUri }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="方法">{{ detail.method || '—' }}</a-descriptions-item>
          <a-descriptions-item label="结果码 / 耗时">
            <span class="num">{{ detail.resultCode ?? '—' }} / {{ detail.durationMs ?? 0 }} ms</span>
          </a-descriptions-item>
          <a-descriptions-item label="IP">
            <span class="num">{{ detail.ip || '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="时间">
            <span class="num">{{ formatDateTime(detail.createdAt) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="请求参数">
            <pre class="log-params">{{ detail.params || '—' }}</pre>
          </a-descriptions-item>
          <a-descriptions-item v-if="detail.errorMsg" label="错误信息">
            <pre class="log-params log-params--error">{{ detail.errorMsg }}</pre>
          </a-descriptions-item>
        </a-descriptions>
      </template>
      <EmptyState v-else title="请选择一条日志" />
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
/** 操作日志：traceId 检索 + 详情抽屉 */
import { computed, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import { pageOperLogs, type OperLogItem } from '@/api/system'
import { formatDateTime } from '@/utils/format'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageOperLogs(params),
    defaultFilters: { traceId: '', username: '', module: '', success: undefined, dateRange: undefined }
  })

const searchFields: SearchField[] = [
  { field: 'traceId', label: 'TraceId', placeholder: '链路追踪 ID', span: 6 },
  { field: 'username', label: '操作人', placeholder: '登录账号', span: 4 },
  { field: 'module', label: '模块', placeholder: '如 order / script', span: 4 },
  {
    field: 'success',
    label: '结果',
    type: 'select',
    span: 3,
    options: [
      { label: '成功', value: 1 },
      { label: '失败', value: 0 }
    ]
  },
  { field: 'dateRange', label: '时间区间', type: 'dateRange', span: 7 }
]

const columns = [
  { title: 'TraceId', key: 'traceId', dataIndex: 'traceId', width: 180, fixed: 'left' },
  { title: '操作人', key: 'username', dataIndex: 'username', width: 120 },
  { title: '模块', key: 'module', dataIndex: 'module', width: 100 },
  { title: '操作', key: 'operation', width: 220 },
  { title: '请求', key: 'requestUri', width: 300 },
  { title: '结果码', key: 'resultCode', dataIndex: 'resultCode', width: 100, align: 'right' },
  { title: '耗时', key: 'durationMs', dataIndex: 'durationMs', width: 100, align: 'right', sorter: true },
  { title: '结果', key: 'success', dataIndex: 'success', width: 100, exportText: (r: OperLogItem) => (r.success === 1 ? '成功' : '失败') },
  { title: 'IP', key: 'ip', dataIndex: 'ip', width: 140 },
  { title: '时间', key: 'createdAt', dataIndex: 'createdAt', width: 170, sorter: true },
  { title: '操作', key: 'action', width: 90, fixed: 'right', hideInExport: true, hideInSetting: true }
]

const detailOpen = ref(false)
const detail = ref<OperLogItem | null>(null)

function openDetail(record: OperLogItem): void {
  detail.value = record
  detailOpen.value = true
}
</script>

<style scoped>
.log-trace {
  display: inline-block;
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}

.log-params {
  margin: 0;
  max-height: 220px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
  font-family: var(--font-num);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.log-params--error { color: var(--c-danger); }
</style>
