/** 路由守卫：登录校验 + 角色/权限校验 + 标题同步 */
import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { toast } from '@/utils/feedback'
import { loadResources } from '@/constants/resources'

export function setupRouterGuard(router: Router): void {
  router.beforeEach(async (to) => {
    const userStore = useUserStore()

    // 公开路由
    if (to.meta.public) {
      if (to.path === '/login' && userStore.isLogin) {
        const redirect = typeof to.query.redirect === 'string' ? to.query.redirect : '/dashboard'
        return redirect
      }
      return true
    }

    // 未登录 -> 登录页（保留回跳地址）
    if (!userStore.isLogin) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }

    // 首次进入或刷新后拉取用户信息与权限
    if (!userStore.loaded) {
      try {
        await userStore.fetchInfo()
      } catch {
        userStore.clearAuth()
        return { path: '/login', query: { redirect: to.fullPath } }
      }
    }

    // 门店基础资源（房间 / 营业时段）：首次进入时从后端加载，替换内置兜底值
    await loadResources()

    // 角色/权限校验
    const perm = to.meta.perm
    if (perm && !userStore.hasPerm(perm)) {
      if (to.path === '/dashboard') return true // 兜底页，避免重定向死循环
      toast.warning(`无权访问「${to.meta.title ?? to.path}」，已返回工作台`)
      return { path: '/dashboard' }
    }
    return true
  })

  router.afterEach((to) => {
    document.title = to.meta.title ? `${to.meta.title} · 迷雾剧场门店管理端` : '迷雾剧场门店管理端'
  })
}
