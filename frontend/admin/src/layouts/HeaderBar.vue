<template>
  <div class="header-bar">
    <div class="header-bar__left">
      <a-button type="text" class="header-bar__collapse" :aria-label="collapsed ? '展开侧边栏' : '收起侧边栏'" @click="appStore.toggleSider()">
        <template #icon>
          <component :is="collapsed ? MenuUnfoldOutlined : MenuFoldOutlined" />
        </template>
      </a-button>

      <a-breadcrumb class="header-bar__breadcrumb">
        <a-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
          {{ item.title }}
        </a-breadcrumb-item>
      </a-breadcrumb>
    </div>

    <div class="header-bar__right">
      <a-tag v-if="userStore.isAdmin" color="purple" class="header-bar__role">超级管理员</a-tag>
      <span v-else-if="primaryRole" class="header-bar__role-text">{{ primaryRole }}</span>

      <a-dropdown placement="bottomRight">
        <button class="header-bar__user" type="button">
          <UserAvatar :name="userStore.nickname" :src="userStore.avatar" :size="30" />
          <span class="header-bar__name">{{ userStore.nickname }}</span>
          <DownOutlined class="header-bar__caret" />
        </button>
        <template #overlay>
          <a-menu @click="onUserMenu">
            <a-menu-item key="profile">
              <template #icon><IdcardOutlined /></template>
              个人中心
            </a-menu-item>
            <a-menu-divider />
            <a-menu-item key="logout" danger>
              <template #icon><LogoutOutlined /></template>
              退出登录
            </a-menu-item>
          </a-menu>
        </template>
      </a-dropdown>
    </div>
  </div>
</template>

<script setup lang="ts">
/** 顶栏：折叠按钮 + 面包屑 + 用户区 */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  DownOutlined,
  IdcardOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined
} from '@ant-design/icons-vue'
import { ROUTE_GROUPS } from '@/router/routes'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'
import { confirmModal, toast } from '@/utils/feedback'
import UserAvatar from '@/components/UserAvatar.vue'

const appStore = useAppStore()
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()

const collapsed = computed(() => appStore.collapsed)

const breadcrumbs = computed(() => {
  const list: { title: string }[] = [{ title: '工作台' }]
  const group = ROUTE_GROUPS.find((item) => item.key === route.meta.group)
  if (group && group.key !== 'dashboard') list.push({ title: group.title })
  const title = route.meta.title
  if (title && title !== '工作台') list.push({ title })
  return list
})

const avatarChar = computed(() => userStore.nickname.slice(0, 1))

const ROLE_LABEL: Record<string, string> = {
  ADMIN: '超级管理员',
  MANAGER: '店长',
  STAFF: '店员',
  DM: '剧本主持人',
  PLAYER: '玩家'
}

const primaryRole = computed(() => {
  const code = userStore.roles[0]
  return code ? ROLE_LABEL[code] ?? code : ''
})

async function onUserMenu(info: { key: string | number }): Promise<void> {
  if (info.key === 'profile') {
    void router.push('/profile')
    return
  }
  if (info.key === 'logout') {
    const ok = await confirmModal({
      title: '退出登录',
      content: '确认退出当前账号吗？退出后需要重新登录。',
      okText: '退出',
      danger: true
    })
    if (!ok) return
    await userStore.logout()
    toast.success('已退出登录')
    void router.replace('/login')
  }
}
</script>

<style scoped>
.header-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
  gap: var(--sp-4);
}

.header-bar__left,
.header-bar__right {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.header-bar__collapse {
  color: var(--c-text-secondary);
}

.header-bar__breadcrumb { font-size: var(--fs-sm); }

.header-bar__role {
  margin: 0;
  border: none;
  padding: 2px 10px;
  border-radius: var(--r-full);
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  background: var(--c-brand-soft);
  color: var(--c-brand);
}

.header-bar__role-text {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.header-bar__user {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-2);
  padding: 4px 10px 4px 4px;
  border: 1px solid var(--c-border);
  background: var(--c-bg-elevated);
  border-radius: var(--r-full);
  cursor: pointer;
  color: var(--c-text-primary);
  transition:
    border-color var(--d-fast) var(--ease-out),
    box-shadow var(--d-fast) var(--ease-out);
}

.header-bar__user:hover {
  border-color: var(--c-brand-border);
  box-shadow: var(--sh-1);
}

.header-bar__name {
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
}

.header-bar__caret {
  font-size: 10px;
  color: var(--c-text-tertiary);
}
</style>
