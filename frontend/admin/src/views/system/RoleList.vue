<template>
  <div class="page">
    <PageHeader title="角色权限" sub-title="角色列表与权限树勾选（RBAC）">
      <template #extra>
        <a-button :loading="roleLoading" @click="loadRoles">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
        <a-button v-perm="'system:role'" type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          新增角色
        </a-button>
      </template>
    </PageHeader>

    <div class="role-layout">
      <!-- 角色列表 -->
      <section class="app-card role-list">
        <header class="card-head">
          <h3 class="card-head__title">角色</h3>
          <a-tag color="purple">{{ roles.length }}</a-tag>
        </header>

        <SkeletonTable v-if="roleLoading" :rows="5" :columns="1" />
        <ErrorState v-else-if="roleError" :message="roleError" @retry="loadRoles" />
        <EmptyState v-else-if="!roles.length" title="暂无角色" />
        <ul v-else class="role-items">
          <li
            v-for="role in roles"
            :key="role.id"
            class="role-item"
            :class="{ 'role-item--active': role.id === activeRoleId }"
            @click="selectRole(role)"
          >
            <div class="role-item__main">
              <span class="role-item__name">{{ role.name }}</span>
              <span class="muted-2 num">{{ role.code }}</span>
            </div>
            <div class="role-item__meta">
              <a-tag :color="role.status === 1 ? 'green' : 'default'">
                {{ role.status === 1 ? '启用' : '停用' }}
              </a-tag>
              <span class="muted-2">数据范围 {{ dataScopeText(role.dataScope) }}</span>
            </div>
            <p v-if="role.description" class="role-item__desc">{{ role.description }}</p>
          </li>
        </ul>
      </section>

      <!-- 权限树 -->
      <section class="app-card role-perm">
        <header class="card-head">
          <h3 class="card-head__title">
            权限配置
            <span v-if="activeRole" class="muted-2">· {{ activeRole.name }}</span>
          </h3>
          <div class="card-head__actions">
            <a-button size="small" @click="checkAll">全选</a-button>
            <a-button size="small" @click="clearAll">清空</a-button>
            <a-button
              v-perm="'system:role'"
              type="primary"
              size="small"
              :loading="saving"
              :disabled="!activeRole"
              @click="onSave"
            >
              保存权限
            </a-button>
          </div>
        </header>

        <a-input v-model:value="permKeyword" placeholder="搜索权限名称 / 标识" allow-clear class="role-perm__search">
          <template #prefix><SearchOutlined /></template>
        </a-input>

        <SkeletonTable v-if="permLoading" :rows="8" :columns="2" />
        <ErrorState v-else-if="permError" :message="permError" @retry="loadPermissions" />
        <EmptyState v-else-if="!permissionTree.length" title="暂无权限数据" />
        <a-tree
          v-else
          v-model:checkedKeys="checkedKeys"
          :tree-data="permissionTree"
          checkable
          :default-expand-all="true"
          :selectable="false"
          class="role-perm__tree"
          @check="onCheck"
        />
      </section>
    </div>

    <!-- 新增角色 -->
    <a-modal v-model:open="createOpen" title="新增角色" :confirm-loading="creating" @ok="onCreate">
      <a-form ref="createFormRef" :model="createForm" :rules="createRules" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="角色编码" name="code">
              <a-input v-model:value="createForm.code" placeholder="如 ASSISTANT" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="角色名称" name="name">
              <a-input v-model:value="createForm.name" placeholder="如 店助" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="数据范围" name="dataScope">
              <a-select
                v-model:value="createForm.dataScope"
                :options="[
                  { label: '仅本人', value: 1 },
                  { label: '本门店', value: 2 },
                  { label: '全部数据', value: 3 }
                ]"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="排序" name="sort">
              <a-input-number v-model:value="createForm.sort" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="24">
            <a-form-item label="描述" name="description">
              <a-textarea v-model:value="createForm.description" :rows="2" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
/** 角色权限：左侧角色列表 + 右侧权限树（a-tree checkable），保存 PUT /roles/{id} */
import { computed, onMounted, reactive, ref } from 'vue'
import { PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import {
  createRole,
  getPermissionTree,
  listRoles,
  updateRole,
  type PermissionNode,
  type RoleItem
} from '@/api/system'
import { toast } from '@/utils/feedback'

/* ---------------------- 角色 ---------------------- */
const roles = ref<RoleItem[]>([])
const roleLoading = ref(false)
const roleError = ref('')
const activeRoleId = ref<number | undefined>(undefined)

const activeRole = computed(() => roles.value.find((item) => item.id === activeRoleId.value))

function dataScopeText(scope: number): string {
  const map: Record<number, string> = { 1: '仅本人', 2: '本门店', 3: '全部' }
  return map[scope] ?? String(scope)
}

async function loadRoles(): Promise<void> {
  roleLoading.value = true
  roleError.value = ''
  try {
    roles.value = await listRoles()
    if (roles.value.length && !roles.value.some((item) => item.id === activeRoleId.value)) {
      selectRole(roles.value[0])
    }
  } catch (e) {
    roles.value = []
    roleError.value = (e as Error).message || '角色列表加载失败'
  } finally {
    roleLoading.value = false
  }
}

function selectRole(role: RoleItem): void {
  activeRoleId.value = role.id
  checkedKeys.value = [...(role.permissionIds ?? [])]
  halfCheckedKeys.value = []
}

/* ---------------------- 权限树 ---------------------- */
interface TreeNode {
  key: number
  title: string
  children?: TreeNode[]
}

const permissions = ref<PermissionNode[]>([])
const permLoading = ref(false)
const permError = ref('')
const permKeyword = ref('')
const checkedKeys = ref<number[]>([])
const halfCheckedKeys = ref<number[]>([])

/** 关键字过滤（命中子节点时保留父链） */
function buildTree(nodes: PermissionNode[], keyword: string): TreeNode[] {
  const kw = keyword.trim().toLowerCase()
  const result: TreeNode[] = []
  nodes.forEach((node) => {
    const children = buildTree(node.children ?? [], keyword)
    const selfMatched =
      !kw || node.name.toLowerCase().includes(kw) || node.code.toLowerCase().includes(kw)
    if (selfMatched || children.length) {
      const item: TreeNode = { key: node.id, title: `${node.name}（${node.code}）` }
      if (children.length) item.children = children
      result.push(item)
    }
  })
  return result
}

const permissionTree = computed(() => buildTree(permissions.value, permKeyword.value))

function collectKeys(nodes: PermissionNode[]): number[] {
  const keys: number[] = []
  nodes.forEach((node) => {
    keys.push(node.id)
    keys.push(...collectKeys(node.children ?? []))
  })
  return keys
}

function checkAll(): void {
  checkedKeys.value = collectKeys(permissions.value)
  halfCheckedKeys.value = []
}

function clearAll(): void {
  checkedKeys.value = []
  halfCheckedKeys.value = []
}

/**
 * a-tree 的 check 事件签名为 (checkedKeys, eventObj)：
 * 未完全勾选的父节点只会出现在 eventObj.halfCheckedKeys 中，
 * 保存时必须一并提交，否则后端无法还原菜单层级。
 */
function onCheck(_checkedKeys: unknown, info: { halfCheckedKeys?: (number | string)[] }): void {
  halfCheckedKeys.value = (info?.halfCheckedKeys ?? []).map((item) => Number(item))
}

async function loadPermissions(): Promise<void> {
  permLoading.value = true
  permError.value = ''
  try {
    const res = await getPermissionTree()
    permissions.value = Array.isArray(res) ? res : []
  } catch (e) {
    permissions.value = []
    permError.value = (e as Error).message || '权限树加载失败'
  } finally {
    permLoading.value = false
  }
}

/* ---------------------- 保存 ---------------------- */
const saving = ref(false)

async function onSave(): Promise<void> {
  if (!activeRole.value) return
  saving.value = true
  try {
    const permissionIds = [...new Set([...checkedKeys.value, ...halfCheckedKeys.value])]
    await updateRole(activeRole.value.id, {
      ...activeRole.value,
      permissionIds
    })
    toast.success(`已保存「${activeRole.value.name}」的权限配置`)
    await loadRoles()
  } catch {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

/* ---------------------- 新增角色 ---------------------- */
const createOpen = ref(false)
const creating = ref(false)
const createFormRef = ref<any>(null)
const createForm = reactive({ code: '', name: '', dataScope: 2, sort: 10, description: '' })

const createRules = {
  code: [{ required: true, message: '请输入角色编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
}

function openCreate(): void {
  Object.assign(createForm, { code: '', name: '', dataScope: 2, sort: 10, description: '' })
  createOpen.value = true
}

async function onCreate(): Promise<void> {
  try {
    await createFormRef.value?.validate()
  } catch {
    return
  }
  creating.value = true
  try {
    await createRole({ ...createForm, permissionIds: [] })
    toast.success('角色创建成功')
    createOpen.value = false
    await loadRoles()
  } catch {
    /* 拦截器已提示 */
  } finally {
    creating.value = false
  }
}

onMounted(() => {
  void loadRoles()
  void loadPermissions()
})
</script>

<style scoped>
.role-layout {
  display: grid;
  grid-template-columns: 340px minmax(0, 1fr);
  gap: var(--sp-4);
}

@media (max-width: 1439px) {
  .role-layout { grid-template-columns: 300px minmax(0, 1fr); }
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  margin-bottom: var(--sp-3);
}

.card-head__title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.card-head__actions { display: flex; align-items: center; gap: var(--sp-2); }

.role-items {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  max-height: 620px;
  overflow-y: auto;
}

.role-item {
  padding: var(--sp-3);
  border: 1px solid var(--c-border);
  border-radius: var(--r-sm);
  cursor: pointer;
  transition: border-color var(--d-fast) var(--ease-out), background var(--d-fast) var(--ease-out);
}

.role-item:hover { border-color: var(--c-brand); }

.role-item--active {
  border-color: var(--c-brand);
  background: var(--c-brand-soft);
}

.role-item__main {
  display: flex;
  align-items: baseline;
  gap: var(--sp-2);
}

.role-item__name { font-weight: var(--fw-medium); color: var(--c-text-primary); }

.role-item__meta {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  margin-top: var(--sp-1);
  font-size: var(--fs-xs);
}

.role-item__desc {
  margin: var(--sp-1) 0 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.role-perm__search { max-width: 320px; margin-bottom: var(--sp-3); }

.role-perm__tree {
  max-height: 560px;
  overflow-y: auto;
  background: transparent;
}
</style>
