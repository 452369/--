<template>
  <div class="page">
    <PageHeader title="拼车管理" sub-title="拼车帖状态管理、回复查看与下架" />

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1700"
      export-name="拼车帖子"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 个帖子</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'postNo'">
          <span class="num">{{ record.postNo }}</span>
        </template>

        <template v-else-if="column.key === 'title'">
          <div class="carpool-title">{{ record.title }}</div>
          <div class="muted-2 carpool-content ellipsis">{{ record.content }}</div>
        </template>

        <template v-else-if="column.key === 'scriptName'">
          <span v-if="record.scriptName">{{ record.scriptName }}</span>
          <span v-else class="muted-2">不限剧本</span>
        </template>

        <template v-else-if="column.key === 'playDate'">
          <span class="num">{{ record.playDate || '—' }}</span>
          <div class="muted-2">{{ record.timeSlotId ? slotName(record.timeSlotId) : '—' }}</div>
        </template>

        <template v-else-if="column.key === 'needPlayers'">
          <a-tag color="orange">缺 {{ record.needPlayers }} 人</a-tag>
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="carpool" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            <a-dropdown>
              <a-button v-perm="'community:audit'" type="link" size="small">改状态 <DownOutlined /></a-button>
              <template #overlay>
                <a-menu @click="handleStatusClick(record, $event)">
                  <a-menu-item key="RECRUITING">恢复招募中</a-menu-item>
                  <a-menu-item key="FULL">标记已满员</a-menu-item>
                  <a-menu-item key="CLOSED">关闭帖子</a-menu-item>
                  <a-menu-item key="CANCELLED">取消帖子</a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
            <a-button v-perm="'community:delete'" type="link" size="small" danger @click="onDelete(record)">
              下架
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 详情 -->
    <a-drawer v-model:open="detailOpen" title="拼车帖详情" :width="620" destroy-on-close>
      <a-skeleton v-if="detailLoading" active :paragraph="{ rows: 8 }" />
      <ErrorState v-else-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <template v-else-if="detail">
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="帖子编号">
            <span class="num">{{ detail.postNo }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="状态">
            <StatusTag dict="carpool" :value="detail.status" />
          </a-descriptions-item>
          <a-descriptions-item label="发帖人">{{ detail.userName || `用户 #${detail.userId}` }}</a-descriptions-item>
          <a-descriptions-item label="联系方式">
            <span class="num">{{ detail.contact || '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="目标剧本">{{ detail.scriptName || '不限' }}</a-descriptions-item>
          <a-descriptions-item label="开局日期">
            <span class="num">{{ detail.playDate || '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="时段">{{ detail.timeSlotId ? slotName(detail.timeSlotId) : '—' }}</a-descriptions-item>
          <a-descriptions-item label="还缺人数">
            <span class="num">{{ detail.needPlayers }} 人</span>
          </a-descriptions-item>
          <a-descriptions-item label="浏览 / 回复">
            <span class="num">{{ detail.viewCount }} / {{ detail.replyCount }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="发布时间">
            <span class="num">{{ formatDateTime(detail.createdAt) }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="标题" :span="2">{{ detail.title }}</a-descriptions-item>
          <a-descriptions-item label="内容" :span="2">
            <p class="carpool-detail__content">{{ detail.content }}</p>
          </a-descriptions-item>
        </a-descriptions>

        <h4 class="carpool-detail__title">回复（{{ replies.length }}）</h4>
        <a-skeleton v-if="replyLoading" active :paragraph="{ rows: 3 }" />
        <EmptyState v-else-if="!replies.length" title="暂无回复" />
        <ul v-else class="carpool-replies">
          <li v-for="item in replies" :key="item.id" class="carpool-replies__item">
            <div class="carpool-replies__head">
              <span class="carpool-replies__user">{{ item.userName || `用户 #${item.userId}` }}</span>
              <span class="muted-2 num">{{ formatDateTime(item.createdAt) }}</span>
            </div>
            <p class="carpool-replies__content">{{ item.content }}</p>
          </li>
        </ul>
      </template>
      <EmptyState v-else title="暂无帖子数据" />
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
/**
 * 拼车管理
 * 契约缺口：docs/03 未定义 DELETE /carpools/{id}，此处按 RESTful 约定调用，后端需补齐。
 */
import { ref } from 'vue'
import { DownOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import {
  deleteCarpool,
  getCarpool,
  listCarpoolReplies,
  pageCarpools,
  updateCarpoolStatus,
  type CarpoolItem,
  type CarpoolReply
} from '@/api/community'
import { formatDateTime } from '@/utils/format'
import { statusOptions } from '@/constants/status'
import { slotName } from '@/constants/resources'
import { confirmModal, toast } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageCarpools(params),
    defaultFilters: { keyword: '', status: undefined }
  })

const searchFields: SearchField[] = [
  { field: 'keyword', label: '关键字', placeholder: '帖子标题 / 内容', span: 10 },
  { field: 'status', label: '帖子状态', type: 'select', span: 6, options: statusOptions('carpool') }
]

const columns = [
  { title: '帖子编号', key: 'postNo', dataIndex: 'postNo', width: 140, fixed: 'left' },
  { title: '标题 / 内容', key: 'title', dataIndex: 'title', width: 300 },
  { title: '目标剧本', key: 'scriptName', dataIndex: 'scriptName', width: 140, exportText: (r: CarpoolItem) => r.scriptName ?? '不限' },
  { title: '开局时间', key: 'playDate', dataIndex: 'playDate', width: 150 },
  { title: '缺人数', key: 'needPlayers', dataIndex: 'needPlayers', width: 90, align: 'right' },
  { title: '联系方式', key: 'contact', dataIndex: 'contact', width: 160 },
  { title: '浏览', key: 'viewCount', dataIndex: 'viewCount', width: 80, align: 'right', sorter: true },
  { title: '回复', key: 'replyCount', dataIndex: 'replyCount', width: 80, align: 'right', sorter: true },
  { title: '状态', key: 'status', dataIndex: 'status', width: 110 },
  { title: '发布时间', key: 'createdAt', dataIndex: 'createdAt', width: 170, sorter: true },
  { title: '操作', key: 'action', width: 200, fixed: 'right', hideInExport: true, hideInSetting: true }
]

async function onDelete(record: CarpoolItem): Promise<void> {
  const ok = await confirmModal({
    title: '下架拼车帖',
    content: `确认下架「${record.title}」吗？`,
    okText: '下架',
    danger: true
  })
  if (!ok) return
  try {
    await deleteCarpool(record.id)
    toast.success('已下架')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

function handleStatusClick(record: CarpoolItem, info: unknown): void {
  const key = (info as { key?: string | number })?.key
  if (key != null) void changeStatus(record, String(key))
}

async function changeStatus(record: CarpoolItem, status: string): Promise<void> {
  try {
    await updateCarpoolStatus(record.id, status)
    toast.success('状态已更新')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

/* ---------------------- 详情 ---------------------- */
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref<CarpoolItem | null>(null)
const detailId = ref<number | undefined>(undefined)
const replies = ref<CarpoolReply[]>([])
const replyLoading = ref(false)

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailLoading.value = true
  detailError.value = ''
  replyLoading.value = true
  try {
    const [post, replyList] = await Promise.all([
      getCarpool(id),
      listCarpoolReplies(id).catch(() => [])
    ])
    detail.value = post
    replies.value = Array.isArray(replyList) ? replyList : []
  } catch (e) {
    detail.value = null
    replies.value = []
    detailError.value = (e as Error).message || '帖子详情加载失败'
  } finally {
    detailLoading.value = false
    replyLoading.value = false
  }
}

function openDetail(record: CarpoolItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}
</script>

<style scoped>
.carpool-title { font-weight: var(--fw-medium); color: var(--c-text-primary); }
.carpool-content { font-size: var(--fs-xs); max-width: 280px; }

.carpool-detail__content { margin: 0; white-space: pre-wrap; }

.carpool-detail__title {
  margin: var(--sp-5) 0 var(--sp-3);
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
}

.carpool-replies {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.carpool-replies__item {
  padding: var(--sp-3);
  border-radius: var(--r-sm);
  background: var(--c-bg-sunken);
}

.carpool-replies__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.carpool-replies__user { color: var(--c-text-secondary); font-weight: var(--fw-medium); }

.carpool-replies__content { margin: var(--sp-1) 0 0; color: var(--c-text-primary); }

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}
</style>
