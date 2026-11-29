<template>
  <div class="page">
    <PageHeader title="用户管理" sub-title="系统账号、角色分配与启用禁用" />

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1460"
      export-name="系统用户"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 个账号</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'user'">
          <div class="user-cell">
            <UserAvatar :name="record.nickname || record.username" :seed="record.id" :src="record.avatar" :size="30" />
            <div>
              <div class="user-cell__name">{{ record.nickname || record.username }}</div>
              <div class="muted-2 num">{{ record.username }}</div>
            </div>
          </div>
        </template>

        <template v-else-if="column.key === 'roleCodes'">
          <a-tag v-for="role in record.roles || []" :key="role" color="purple">
            {{ roleLabel(role) }}
          </a-tag>
          <span v-if="!(record.roles || []).length" class="muted-2">未分配</span>
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="userStatus" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button v-perm="'system:user'" type="link" size="small" @click="openEdit(record)">编辑</a-button>
            <a-button v-perm="'system:user'" type="link" size="small" @click="openRole(record)">分配角色</a-button>
            <a-button
              v-perm="'system:user'"
              type="link"
              size="small"
              :danger="record.status === 1"
              @click="onToggleStatus(record)"
            >
              {{ record.status === 1 ? '禁用' : '启用' }}
            </a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 编辑用户 -->
    <a-modal v-model:open="editOpen" title="编辑用户" :confirm-loading="submitting" @ok="onEditSubmit">
      <a-form ref="editFormRef" :model="editForm" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="昵称">
              <a-input v-model:value="editForm.nickname" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="真实姓名">
              <a-input v-model:value="editForm.realName" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="手机号">
              <a-input v-model:value="editForm.phone" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="邮箱">
              <a-input v-model:value="editForm.email" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="24">
            <a-form-item label="备注">
              <a-textarea v-model:value="editForm.remark" :rows="2" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>

    <!-- 分配角色 -->
    <a-modal v-model:open="roleOpen" title="分配角色" :confirm-loading="roleSubmitting" @ok="onRoleSubmit">
      <a-alert
        v-if="currentUser"
        class="user-alert"
        type="info"
        show-icon
        :message="`为 ${currentUser.nickname || currentUser.username} 分配角色`"
      />
      <a-checkbox-group v-model:value="selectedRoleIds" class="role-group">
        <a-checkbox v-for="role in roles" :key="role.id" :value="role.id" class="role-group__item">
          <span class="role-group__name">{{ role.name }}</span>
          <span class="muted-2">（{{ role.code }}）</span>
          <span v-if="role.description" class="muted-2 role-group__desc">{{ role.description }}</span>
        </a-checkbox>
      </a-checkbox-group>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
/** 系统用户管理：编辑资料、分配角色、启用/禁用 */
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import type { SearchField } from '@/components/types'
import type { UserInfo } from '@/api/auth'
import { usePagedTable } from '@/composables/usePagedTable'
import {
  assignUserRoles,
  listRoles,
  pageUsers,
  updateUser,
  updateUserStatus,
  type RoleItem
} from '@/api/system'
import { confirmModal, toast } from '@/utils/feedback'
import UserAvatar from '@/components/UserAvatar.vue'

const ROLE_LABEL: Record<string, string> = {
  ADMIN: '超级管理员',
  MANAGER: '店长',
  STAFF: '店员',
  DM: '剧本主持人',
  PLAYER: '玩家'
}

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageUsers(params),
    defaultFilters: { keyword: '', status: undefined, roleCode: undefined }
  })

const roles = ref<RoleItem[]>([])

onMounted(async () => {
  try {
    roles.value = await listRoles()
  } catch {
    /* 角色列表失败时仍可编辑用户 */
  }
})

const searchFields = computed<SearchField[]>(() => [
  { field: 'keyword', label: '关键字', placeholder: '账号 / 昵称 / 手机号', span: 8 },
  {
    field: 'status',
    label: '状态',
    type: 'select',
    span: 5,
    options: [
      { label: '已启用', value: 1 },
      { label: '已禁用', value: 0 }
    ]
  },
  {
    field: 'roleCode',
    label: '角色',
    type: 'select',
    span: 5,
    options: roles.value.map((item) => ({ label: item.name, value: item.code }))
  }
])

const columns = [
  { title: '账号', key: 'user', width: 200, fixed: 'left', exportText: (r: UserInfo) => `${r.nickname ?? ''}（${r.username}）` },
  { title: '手机号', key: 'phone', dataIndex: 'phone', width: 140 },
  { title: '邮箱', key: 'email', dataIndex: 'email', width: 200 },
  { title: '角色', key: 'roleCodes', width: 220, exportText: (r: UserInfo) => (r.roles ?? []).join('/') },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100, exportText: (r: UserInfo) => (r.status === 1 ? '已启用' : '已禁用') },
  { title: '最近登录', key: 'lastLoginAt', dataIndex: 'lastLoginAt', width: 170, sorter: true },
  { title: '登录 IP', key: 'lastLoginIp', dataIndex: 'lastLoginIp', width: 140 },
  { title: '创建时间', key: 'createdAt', dataIndex: 'createdAt', width: 170, sorter: true },
  { title: '操作', key: 'action', width: 220, fixed: 'right', hideInExport: true, hideInSetting: true }
]

function roleLabel(code: string): string {
  return ROLE_LABEL[code] ?? code
}

/* ---------------------- 编辑 ---------------------- */
const editOpen = ref(false)
const submitting = ref(false)
const editFormRef = ref<any>(null)
const editForm = reactive<Partial<UserInfo>>({ id: undefined, nickname: '', realName: '', phone: '', email: '', remark: '' })

function openEdit(record: UserInfo): void {
  Object.assign(editForm, {
    id: record.id,
    nickname: record.nickname,
    realName: record.realName,
    phone: record.phone,
    email: record.email,
    remark: record.remark
  })
  editOpen.value = true
}

async function onEditSubmit(): Promise<void> {
  if (!editForm.id) return
  submitting.value = true
  try {
    await updateUser(editForm.id, editForm)
    toast.success('保存成功')
    editOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

/* ---------------------- 角色分配 ---------------------- */
const roleOpen = ref(false)
const roleSubmitting = ref(false)
const currentUser = ref<UserInfo | null>(null)
const selectedRoleIds = ref<number[]>([])

function openRole(record: UserInfo): void {
  currentUser.value = record
  selectedRoleIds.value = roles.value
    .filter((role) => (record.roles ?? []).includes(role.code))
    .map((role) => role.id)
  roleOpen.value = true
}

async function onRoleSubmit(): Promise<void> {
  if (!currentUser.value) return
  roleSubmitting.value = true
  try {
    await assignUserRoles(currentUser.value.id, selectedRoleIds.value)
    toast.success('角色分配成功')
    roleOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    roleSubmitting.value = false
  }
}

/* ---------------------- 启用 / 禁用 ---------------------- */
async function onToggleStatus(record: UserInfo): Promise<void> {
  const next = record.status === 1 ? 0 : 1
  const ok = await confirmModal({
    title: next === 1 ? '启用账号' : '禁用账号',
    content: `确认${next === 1 ? '启用' : '禁用'}账号 ${record.username} 吗？`,
    danger: next === 0
  })
  if (!ok) return
  try {
    await updateUserStatus(record.id, next)
    toast.success('状态已更新')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}
</script>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.user-cell__avatar {
  background: var(--c-brand);
  color: var(--c-text-inverse);
  flex: none;
}

.user-cell__name { font-weight: var(--fw-medium); color: var(--c-text-primary); }

.user-alert { margin-bottom: var(--sp-3); }

.role-group {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  width: 100%;
}

.role-group__item { display: flex; align-items: center; }

.role-group__name { font-weight: var(--fw-medium); }

.role-group__desc { margin-left: var(--sp-1); }

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}
</style>
