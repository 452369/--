/**
 * 路由表（24 个业务路由 + 404）
 * meta 约定：
 *  - title  面包屑与页面标题
 *  - perm   访问所需权限码（路由守卫校验，无权限不出现在菜单）
 *  - group  所属菜单分组
 *  - hidden 不出现在侧边菜单
 *  - public 无需登录
 */
import type { RouteRecordRaw } from 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    perm?: string
    group?: string
    hidden?: boolean
    public?: boolean
  }
}

/** 菜单分组（顺序即侧边栏顺序） */
export interface RouteGroupMeta {
  key: string
  title: string
  icon: string
}

export const ROUTE_GROUPS: RouteGroupMeta[] = [
  { key: 'dashboard', title: '工作台', icon: 'dashboard' },
  { key: 'script', title: '剧本库', icon: 'book' },
  { key: 'group', title: '拼局监控', icon: 'team' },
  { key: 'session', title: '场次管理', icon: 'calendar' },
  { key: 'order', title: '订单管理', icon: 'order' },
  { key: 'refund', title: '退款审核', icon: 'order' },
  { key: 'dm', title: 'DM 管理', icon: 'user-star' },
  { key: 'member', title: '会员管理', icon: 'crown' },
  { key: 'marketing', title: '营销中心', icon: 'gift' },
  { key: 'community', title: '社区管理', icon: 'comment' },
  { key: 'statistics', title: '经营统计', icon: 'chart' },
  { key: 'system', title: '系统设置', icon: 'setting' },
  { key: 'account', title: '个人中心', icon: 'profile' }
]

export const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true, hidden: true }
  },
  {
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', perm: 'statistics:view', group: 'dashboard' }
      },
      {
        path: 'scripts',
        name: 'ScriptList',
        component: () => import('@/views/script/ScriptList.vue'),
        meta: { title: '剧本管理', perm: 'script:view', group: 'script' }
      },
      {
        path: 'scripts/create',
        name: 'ScriptCreate',
        component: () => import('@/views/script/ScriptForm.vue'),
        meta: { title: '新增剧本', perm: 'script:create', group: 'script', hidden: true }
      },
      {
        path: 'scripts/:id/edit',
        name: 'ScriptEdit',
        component: () => import('@/views/script/ScriptForm.vue'),
        meta: { title: '编辑剧本', perm: 'script:update', group: 'script', hidden: true }
      },
      {
        path: 'scripts/damage',
        name: 'ScriptDamage',
        component: () => import('@/views/script/ScriptDamage.vue'),
        meta: { title: '损坏维修', perm: 'script:damage', group: 'script' }
      },
      {
        path: 'groups',
        name: 'GroupList',
        component: () => import('@/views/group/GroupList.vue'),
        meta: { title: '拼局监控', perm: 'group:view', group: 'group' }
      },
      {
        path: 'sessions',
        name: 'SessionList',
        component: () => import('@/views/session/SessionList.vue'),
        meta: { title: '场次管理', perm: 'session:view', group: 'session' }
      },
      {
        path: 'sessions/calendar',
        name: 'SessionCalendar',
        component: () => import('@/views/session/SessionCalendar.vue'),
        meta: { title: '排期日历', perm: 'session:view', group: 'session' }
      },
      {
        path: 'orders',
        name: 'OrderList',
        component: () => import('@/views/order/OrderList.vue'),
        meta: { title: '订单管理', perm: 'order:view', group: 'order' }
      },
      {
        path: 'refunds',
        name: 'RefundReview',
        component: () => import('@/views/order/RefundReview.vue'),
        meta: { title: '退款审核', perm: 'order:refund', group: 'refund' }
      },
      {
        // 别名：/refund 也指向退款审核页，避免单复数路径差异导致 404
        path: 'refund',
        name: 'RefundReviewAlias',
        component: () => import('@/views/order/RefundReview.vue'),
        meta: { title: '退款审核', perm: 'order:refund', group: 'refund', hidden: true }
      },
      {
        path: 'dms',
        name: 'DmList',
        component: () => import('@/views/dm/DmList.vue'),
        meta: { title: 'DM 档案', perm: 'dm:view', group: 'dm' }
      },
      {
        path: 'dms/schedule',
        name: 'DmSchedule',
        component: () => import('@/views/dm/DmSchedule.vue'),
        meta: { title: '排班管理', perm: 'dm:schedule', group: 'dm' }
      },
      {
        path: 'dms/performance',
        name: 'DmPerformance',
        component: () => import('@/views/dm/DmPerformance.vue'),
        meta: { title: '绩效排行', perm: 'dm:performance', group: 'dm' }
      },
      {
        path: 'members',
        name: 'MemberList',
        component: () => import('@/views/member/MemberList.vue'),
        meta: { title: '会员管理', perm: 'member:view', group: 'member' }
      },
      {
        path: 'members/levels',
        name: 'MemberLevels',
        component: () => import('@/views/member/MemberLevels.vue'),
        meta: { title: '等级与储值规则', perm: 'member:level', group: 'member' }
      },
      {
        path: 'marketing/coupons',
        name: 'CouponList',
        component: () => import('@/views/marketing/CouponList.vue'),
        meta: { title: '优惠券', perm: 'coupon:view', group: 'marketing' }
      },
      {
        path: 'community/reviews',
        name: 'ReviewList',
        component: () => import('@/views/community/ReviewList.vue'),
        meta: { title: '评价管理', perm: 'community:view', group: 'community' }
      },
      {
        path: 'community/carpools',
        name: 'CarpoolList',
        component: () => import('@/views/community/CarpoolList.vue'),
        meta: { title: '拼车管理', perm: 'community:view', group: 'community' }
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: () => import('@/views/statistics/index.vue'),
        meta: { title: '经营统计', perm: 'statistics:view', group: 'statistics' }
      },
      {
        path: 'system/configs',
        name: 'SystemConfigs',
        component: () => import('@/views/system/ConfigList.vue'),
        meta: { title: '参数配置', perm: 'system:config', group: 'system' }
      },
      {
        path: 'system/users',
        name: 'SystemUsers',
        component: () => import('@/views/system/UserList.vue'),
        meta: { title: '用户管理', perm: 'system:user', group: 'system' }
      },
      {
        path: 'system/roles',
        name: 'SystemRoles',
        component: () => import('@/views/system/RoleList.vue'),
        meta: { title: '角色权限', perm: 'system:role', group: 'system' }
      },
      {
        path: 'system/logs',
        name: 'SystemLogs',
        component: () => import('@/views/system/LogList.vue'),
        meta: { title: '操作日志', perm: 'system:log', group: 'system' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心', group: 'account' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/NotFound.vue'),
    meta: { title: '页面不存在', public: true, hidden: true }
  }
]
