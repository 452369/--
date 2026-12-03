<!--
  侧边导航（深空紫专业风）
  ------------------------------------------------------------------
  结构：分组小标题 + 平铺菜单项（不再用折叠子菜单，减少一层点击）
  选中态：品牌渐变胶囊 + 白字 + 辉光，深色底上唯一的高亮
-->
<template>
  <nav class="smenu" aria-label="主导航">
    <template v-for="group in groups" :key="group.key">
      <p v-if="!appStore.collapsed" class="smenu__group">{{ group.title }}</p>
      <div v-else class="smenu__divider" aria-hidden="true" />

      <router-link
        v-for="item in group.items"
        :key="item.path"
        :to="item.path"
        class="smenu__item"
        :class="{ 'is-active': isActive(item.path) }"
        :title="item.label"
      >
        <component :is="item.icon" class="smenu__icon" />
        <span v-if="!appStore.collapsed" class="smenu__label">{{ item.label }}</span>
      </router-link>
    </template>
  </nav>
</template>

<script setup lang="ts">
/** 侧边菜单：由路由表 + 权限派生，按业务域分组，无权限的菜单不渲染 */
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import {
  BarChartOutlined,
  BookOutlined,
  CalendarOutlined,
  CommentOutlined,
  CrownOutlined,
  DashboardOutlined,
  GiftOutlined,
  IdcardOutlined,
  ProfileOutlined,
  SettingOutlined,
  TeamOutlined,
  UserSwitchOutlined
} from '@ant-design/icons-vue'
import { routes } from '@/router/routes'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'

interface MenuItem {
  path: string
  label: string
  icon: any
}

/** 业务域分组：与用户心智一致（运营 → 营销 → 社区 → 数据 → 系统） */
const GROUP_DEFS = [
  { key: 'ops', title: '门店运营', members: ['dashboard', 'script', 'group', 'session', 'order', 'refund', 'dm', 'member'] },
  { key: 'marketing', title: '营销', members: ['marketing'] },
  { key: 'community', title: '社区', members: ['community'] },
  { key: 'data', title: '数据', members: ['statistics'] },
  { key: 'system', title: '系统', members: ['system', 'account'] }
]

const ICONS: Record<string, any> = {
  dashboard: DashboardOutlined,
  script: BookOutlined,
  group: TeamOutlined,
  session: CalendarOutlined,
  order: ProfileOutlined,
  refund: ProfileOutlined,
  dm: UserSwitchOutlined,
  member: CrownOutlined,
  marketing: GiftOutlined,
  community: CommentOutlined,
  statistics: BarChartOutlined,
  system: SettingOutlined,
  account: IdcardOutlined
}

const route = useRoute()
const userStore = useUserStore()
const appStore = useAppStore()

const childRoutes = computed<RouteRecordRaw[]>(() => {
  const root = routes.find((item) => item.path === '/')
  return (root?.children ?? []) as RouteRecordRaw[]
})

function toPath(child: RouteRecordRaw): string {
  return `/${String(child.path).replace(/^\//, '')}`
}

const groups = computed(() => {
  return GROUP_DEFS.map((def) => {
    const items: MenuItem[] = []
    def.members.forEach((groupKey) => {
      childRoutes.value
        .filter((child) => child.meta?.group === groupKey && child.meta?.hidden !== true)
        .filter((child) => userStore.hasPerm(child.meta?.perm as string | undefined))
        .forEach((child) => {
          items.push({
            path: toPath(child),
            label: String(child.meta?.title ?? ''),
            icon: ICONS[groupKey]
          })
        })
    })
    return { key: def.key, title: def.title, items }
  }).filter((group) => group.items.length > 0)
})

/** 子路由（如 /scripts/create）高亮其所属菜单；多条命中时取最长路径，避免「剧本管理 + 损坏维修」同时高亮 */
const menuPaths = computed(() => groups.value.flatMap((group) => group.items.map((item) => item.path)))

const activePath = computed<string | null>(() => {
  const current = route.path
  let best: string | null = null
  for (const path of menuPaths.value) {
    if (current === path || current.startsWith(`${path}/`)) {
      if (best === null || path.length > best.length) best = path
    }
  }
  return best
})

function isActive(path: string): boolean {
  return activePath.value === path
}
</script>

<style scoped>
.smenu {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--sp-2) var(--sp-3) var(--sp-6);
  height: calc(100vh - var(--h-header));
  overflow-y: auto;
  overflow-x: hidden;
}

.smenu::-webkit-scrollbar { width: 6px; }
.smenu::-webkit-scrollbar-thumb { background: rgba(255, 255, 255, 0.12); }
.smenu::-webkit-scrollbar-thumb:hover { background: rgba(255, 255, 255, 0.22); }

.smenu__group {
  margin: var(--sp-4) 0 var(--sp-1);
  padding: 0 var(--sp-3);
  font-size: 11px;
  font-weight: var(--fw-medium);
  color: var(--c-sider-group);
  letter-spacing: 1.5px;
}

.smenu__group:first-child {
  margin-top: var(--sp-2);
}

.smenu__divider {
  height: 1px;
  margin: var(--sp-2) var(--sp-2);
  background: var(--c-sider-border);
}

.smenu__item {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  height: 40px;
  padding: 0 var(--sp-3);
  border-radius: 10px;
  color: var(--c-sider-text);
  font-size: var(--fs-base);
  text-decoration: none;
  transition:
    background var(--d-fast) var(--ease-out),
    color var(--d-fast) var(--ease-out),
    box-shadow var(--d-fast) var(--ease-out);
}

.smenu__item:hover {
  background: var(--c-sider-hover);
  color: var(--c-sider-text-strong);
}

/* 选中态：品牌渐变胶囊 + 白字 + 辉光 */
.smenu__item.is-active {
  background: var(--c-sider-active);
  color: var(--c-sider-text-active);
  font-weight: var(--fw-medium);
  box-shadow: var(--c-sider-active-shadow);
}

.smenu__icon {
  flex-shrink: 0;
  font-size: 16px;
  opacity: 0.85;
}

.smenu__item:hover .smenu__icon { opacity: 1; }

.smenu__item.is-active .smenu__icon {
  opacity: 1;
  filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.2));
}

.smenu__label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 折叠态：只留图标，垂直居中 */
:global(.ant-layout-sider-collapsed) .smenu {
  padding-left: var(--sp-2);
  padding-right: var(--sp-2);
}

:global(.ant-layout-sider-collapsed) .smenu__item {
  justify-content: center;
  padding: 0;
}
</style>
