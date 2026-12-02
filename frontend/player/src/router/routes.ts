/**
 * 路由表（玩家端 22 条路由）
 * meta.public 公开页；meta.requiresAuth 需登录；meta.perms/roles 角色权限校验；meta.tab 底部 Tab。
 */
import type { RouteRecordRaw } from 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    /** 页面标题 */
    title?: string
    /** 无需登录 */
    public?: boolean
    /** 底部 TabBar 高亮项 */
    tab?: 'home' | 'groups' | 'community' | 'profile'
    /** 需要的权限码（任一命中） */
    perms?: string | string[]
    /** 需要的角色码（任一命中） */
    roles?: string | string[]
    /** 返回时保留滚动位置 */
    keepScroll?: boolean
  }
}

export const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true },
  },
  {
    // 底部 TabBar 布局
    path: '/',
    component: () => import('@/layouts/TabBarLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '首页', tab: 'home', public: true },
      },
      {
        path: 'groups',
        name: 'groups',
        component: () => import('@/views/GroupListView.vue'),
        meta: { title: '拼局广场', tab: 'groups', public: true },
      },
      {
        path: 'community',
        name: 'community',
        component: () => import('@/views/CommunityView.vue'),
        meta: { title: '拼车广场', tab: 'community', public: true },
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '我的', tab: 'profile' },
      },
    ],
  },
  {
    path: '/scripts',
    name: 'scripts',
    component: () => import('@/views/ScriptListView.vue'),
    meta: { title: '剧本库', public: true, perms: 'script:view' },
  },
  {
    path: '/scripts/:id',
    name: 'script-detail',
    component: () => import('@/views/ScriptDetailView.vue'),
    meta: { title: '剧本详情', public: true, perms: 'script:view' },
  },
  {
    // 注意：必须在 /groups/:id 之前声明
    path: '/groups/create',
    name: 'group-create',
    component: () => import('@/views/GroupCreateView.vue'),
    meta: { title: '发起拼局', perms: 'group:create' },
  },
  {
    path: '/groups/:id',
    name: 'group-detail',
    component: () => import('@/views/GroupDetailView.vue'),
    meta: { title: '拼局详情', public: true },
  },
  {
    path: '/me/reviews',
    name: 'my-reviews',
    component: () => import('@/views/MyReviewsView.vue'),
    meta: { title: '我的评价' },
  },
  {
    path: '/orders',
    name: 'orders',
    component: () => import('@/views/OrderListView.vue'),
    meta: { title: '我的订单' },
  },
  {
    path: '/orders/:id',
    name: 'order-detail',
    component: () => import('@/views/OrderDetailView.vue'),
    meta: { title: '订单详情' },
  },
  {
    path: '/orders/:id/pay',
    name: 'order-pay',
    component: () => import('@/views/OrderPayView.vue'),
    meta: { title: '订单支付', perms: 'order:create' },
  },
  {
    path: '/member',
    name: 'member',
    component: () => import('@/views/MemberCenterView.vue'),
    meta: { title: '会员中心' },
  },
  {
    path: '/member/balance',
    name: 'member-balance',
    component: () => import('@/views/MemberBalanceView.vue'),
    meta: { title: '储值中心' },
  },
  {
    path: '/member/points',
    name: 'member-points',
    component: () => import('@/views/MemberPointsView.vue'),
    meta: { title: '我的积分' },
  },
  {
    path: '/member/coupons',
    name: 'member-coupons',
    component: () => import('@/views/MemberCouponsView.vue'),
    meta: { title: '我的券包' },
  },
  {
    // 必须在 /community/:id 之前声明
    path: '/community/create',
    name: 'community-create',
    component: () => import('@/views/CommunityCreateView.vue'),
    meta: { title: '发布拼车', perms: 'community:view' },
  },
  {
    path: '/community/:id',
    name: 'community-detail',
    component: () => import('@/views/CommunityDetailView.vue'),
    meta: { title: '拼车详情', public: true },
  },
  {
    path: '/reviews/create',
    name: 'review-create',
    component: () => import('@/views/ReviewCreateView.vue'),
    meta: { title: '写评价' },
  },
  {
    path: '/reviews/:scriptId',
    name: 'review-list',
    component: () => import('@/views/ReviewListView.vue'),
    meta: { title: '剧本剧评', public: true },
  },
  {
    path: '/rankings',
    name: 'rankings',
    component: () => import('@/views/RankingView.vue'),
    meta: { title: '榜单', public: true },
  },
  {
    path: '/messages',
    name: 'messages',
    component: () => import('@/views/MessageView.vue'),
    meta: { title: '消息中心' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    redirect: { name: 'home' },
  },
]
