<template>
  <div class="page">
    <PageHeader title="评价管理" sub-title="剧评审核、剧透标记与评分分布">
      <template #extra>
        <a-button :loading="loading" @click="load">
          <template #icon><ReloadOutlined /></template>
          刷新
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
      :scroll-x="1660"
      export-name="评价列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 条评价</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'scriptName'">
          <div>{{ record.scriptName || `剧本 #${record.scriptId}` }}</div>
          <div class="muted-2">{{ record.dmName || '未关联 DM' }}</div>
        </template>

        <template v-else-if="column.key === 'userName'">
          <span>{{ record.userName || `用户 #${record.userId}` }}</span>
        </template>

        <template v-else-if="column.key === 'score'">
          <a-rate :value="record.score" disabled :count="5" class="review-rate" />
          <span class="num muted-2">{{ record.score }}.0</span>
        </template>

        <template v-else-if="column.key === 'dmScore'">
          <span v-if="record.dmScore" class="num">{{ record.dmScore }} 分</span>
          <span v-else class="muted-2">—</span>
        </template>

        <template v-else-if="column.key === 'content'">
          <div class="review-content">
            <a-tag v-if="record.isSpoiler" color="red">剧透</a-tag>
            <span class="review-content__text">{{ record.content }}</span>
          </div>
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="review" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            <a-button
              v-perm="'community:audit'"
              type="link"
              size="small"
              :disabled="record.status === 'APPROVED'"
              @click="onAudit(record, 'APPROVED')"
            >
              通过
            </a-button>
            <a-button
              v-perm="'community:audit'"
              type="link"
              size="small"
              :disabled="record.status === 'REJECTED'"
              @click="onAudit(record, 'REJECTED')"
            >
              拒绝
            </a-button>
            <a-button v-perm="'community:delete'" type="link" size="small" danger @click="onDelete(record)">
              删除
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 详情 + 评分分布 -->
    <a-drawer v-model:open="detailOpen" title="评价详情" :width="620" destroy-on-close>
      <ErrorState v-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <template v-else-if="detail">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="剧本">{{ detail.scriptName || `#${detail.scriptId}` }}</a-descriptions-item>
          <a-descriptions-item label="DM">{{ detail.dmName || '—' }}</a-descriptions-item>
          <a-descriptions-item label="用户">{{ detail.userName || `#${detail.userId}` }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <StatusTag dict="review" :value="detail.status" />
          </a-descriptions-item>
          <a-descriptions-item label="剧本评分">
            <a-rate :value="detail.score" disabled :count="5" />
          </a-descriptions-item>
          <a-descriptions-item label="DM 评分">
            <span class="num">{{ detail.dmScore ?? '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="点赞 / 回复">
            <span class="num">{{ detail.likeCount }} / {{ detail.replyCount }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="是否剧透">
            <a-tag :color="detail.isSpoiler ? 'red' : 'default'">{{ detail.isSpoiler ? '含剧透' : '无剧透' }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="发布时间" :span="2">
            <span class="num">{{ formatDateTime(detail.createdAt) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="内容" :span="2">
            <p class="review-detail__content">{{ detail.content }}</p>
          </a-descriptions-item>
        </a-descriptions>

        <h4 class="review-detail__title">评分分布（GET /reviews/script/{id}/summary）</h4>
        <a-skeleton v-if="summaryLoading" active :paragraph="{ rows: 3 }" />
        <ErrorState v-else-if="summaryError" :message="summaryError" @retry="loadSummary" />
        <div v-else-if="summaryRows.length" class="review-summary">
          <div v-for="item in summaryRows" :key="item.score" class="review-summary__row">
            <span class="num review-summary__label">{{ item.score }} 星</span>
            <a-progress
              :percent="item.percent"
              :stroke-color="CHART_COLORS.brand"
              size="small"
              :format="() => `${item.count} 条`"
            />
          </div>
          <p class="muted-2">
            平均分 <b class="num">{{ Number(summary?.avgScore ?? 0).toFixed(2) }}</b> · 共
            <b class="num">{{ summary?.total ?? 0 }}</b> 条评价
          </p>
        </div>
        <EmptyState v-else title="暂无评分分布数据" />
      </template>
      <EmptyState v-else title="请选择一条评价" />
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
/**
 * 评价管理
 * 契约缺口：docs/03 未定义评价审核 / 删除接口，此处按 RESTful 约定调用
 * PUT /reviews/{id}/status 与 DELETE /reviews/{id}，后端需补齐。
 */
import { computed, reactive, ref } from 'vue'
import { ReloadOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import {
  deleteReview,
  getReviewSummary,
  pageReviews,
  updateReviewStatus,
  type ReviewItem,
  type ReviewSummary
} from '@/api/community'
import { pageScripts } from '@/api/script'
import { formatDateTime } from '@/utils/format'
import { statusOptions } from '@/constants/status'
import { CHART_COLORS } from '@/constants/chart'
import { confirmModal, toast } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageReviews(params),
    defaultFilters: { keyword: '', scriptId: undefined, status: undefined, onlySpoiler: undefined }
  })

const scriptOptions = ref<{ label: string; value: number }[]>([])

async function loadScriptOptions(): Promise<void> {
  try {
    const res = await pageScripts({ page: 1, size: 100 })
    scriptOptions.value = (res.records ?? []).map((item) => ({ label: item.name, value: item.id }))
  } catch {
    /* 忽略 */
  }
}

const searchFields = computed<SearchField[]>(() => [
  { field: 'keyword', label: '剧评关键字', placeholder: '搜索评价内容', span: 8 },
  { field: 'scriptId', label: '剧本', type: 'select', span: 6, options: scriptOptions.value, showSearch: true },
  { field: 'status', label: '审核状态', type: 'select', span: 5, options: statusOptions('review') },
  { field: 'onlySpoiler', label: '仅看剧透', type: 'switch', span: 5 }
])

const columns = [
  { title: '剧本 / DM', key: 'scriptName', width: 160, fixed: 'left', exportText: (r: ReviewItem) => `${r.scriptName ?? ''} / ${r.dmName ?? ''}` },
  { title: '用户', key: 'userName', dataIndex: 'userName', width: 120 },
  { title: '剧本评分', key: 'score', dataIndex: 'score', width: 170, sorter: true },
  { title: 'DM 评分', key: 'dmScore', dataIndex: 'dmScore', width: 100, align: 'right' },
  { title: '评价内容', key: 'content', dataIndex: 'content', width: 460 },
  { title: '点赞', key: 'likeCount', dataIndex: 'likeCount', width: 80, align: 'right', sorter: true },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100 },
  { title: '发布时间', key: 'createdAt', dataIndex: 'createdAt', width: 170, sorter: true },
  { title: '操作', key: 'action', width: 220, fixed: 'right', hideInExport: true, hideInSetting: true }
]

/* ---------------------- 审核 / 删除 ---------------------- */
async function onAudit(record: ReviewItem, status: string): Promise<void> {
  const label = status === 'APPROVED' ? '通过' : '拒绝'
  const ok = await confirmModal({
    title: '评价审核',
    content: `确认${label}该条评价吗？`,
    danger: status === 'REJECTED'
  })
  if (!ok) return
  try {
    await updateReviewStatus(record.id, status)
    toast.success(`已${label}`)
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

async function onDelete(record: ReviewItem): Promise<void> {
  const ok = await confirmModal({
    title: '删除评价',
    content: '确认删除该条评价吗？删除后不可恢复。',
    okText: '删除',
    danger: true
  })
  if (!ok) return
  try {
    await deleteReview(record.id)
    toast.success('删除成功')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

/* ---------------------- 详情与评分分布 ---------------------- */
const detailOpen = ref(false)
const detail = ref<ReviewItem | null>(null)
const detailId = ref<number | undefined>(undefined)
const detailError = ref('')

const summary = ref<ReviewSummary | null>(null)
const summaryLoading = ref(false)
const summaryError = ref('')

const summaryRows = computed(() => {
  const distribution = summary.value?.distribution ?? []
  if (!distribution.length) return []
  const totalCount = distribution.reduce((sum, item) => sum + (item.count ?? 0), 0) || 1
  return distribution
    .slice()
    .sort((a, b) => b.score - a.score)
    .map((item) => ({
      score: item.score,
      count: item.count,
      percent: item.ratio !== undefined ? Number(item.ratio) : Math.round(((item.count ?? 0) / totalCount) * 100)
    }))
})

async function loadSummary(): Promise<void> {
  if (!detail.value?.scriptId) return
  summaryLoading.value = true
  summaryError.value = ''
  try {
    summary.value = await getReviewSummary(detail.value.scriptId)
  } catch (e) {
    summary.value = null
    summaryError.value = (e as Error).message || '评分分布加载失败'
  } finally {
    summaryLoading.value = false
  }
}

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailError.value = ''
  const record = (rows.value as ReviewItem[]).find((item) => item.id === id)
  detail.value = record ?? null
  if (!record) {
    detailError.value = '未能在当前列表中找到该评价，请刷新后重试'
    return
  }
  await loadSummary()
}

function openDetail(record: ReviewItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}

void loadScriptOptions()
</script>

<style scoped>
.review-rate { font-size: var(--fs-xs); }

.review-content {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-2);
}

.review-content__text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  color: var(--c-text-secondary);
}

.review-detail__content {
  margin: 0;
  white-space: pre-wrap;
  color: var(--c-text-primary);
}

.review-detail__title {
  margin: var(--sp-5) 0 var(--sp-3);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
}

.review-summary { display: flex; flex-direction: column; gap: var(--sp-1); }

.review-summary__row {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.review-summary__label { width: 46px; color: var(--c-text-secondary); font-size: var(--fs-sm); }

.review-summary__row :deep(.ant-progress) { flex: 1; margin-bottom: 0; }

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}
</style>
