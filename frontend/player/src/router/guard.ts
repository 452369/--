/**
 * 路由守卫：登录校验 + 角色/权限校验 + 标题维护
 */
import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getToken } from '@/utils/auth'
import { toastError } from '@/utils/toast'

export function setupRouterGuard(router: Router): void {
  router.beforeEach(async (to) => {
    const userStore = useUserStore()

    document.title = to.meta.title ? `${to.meta.title} · 谜局剧本杀` : '谜局 · 剧本杀'

    const logged = Boolean(getToken())
    const isPublic = to.meta.public === true

    // 1) 登录校验
    if (!logged && !isPublic) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }

    // 2) 已登录：补齐用户信息（含 roles/permissions）
    if (logged) {
      if (!userStore.authLoaded) {
        try {
          await userStore.fetchMe()
        } catch {
          /* 拉取失败时 authLoaded 仍为 false，权限校验会 fail-closed */
        }
      }
      // 3) 权限校验
      if (to.meta.perms && !userStore.hasPerm(to.meta.perms)) {
        toastError('无权限访问该页面')
        return false
      }
      if (to.meta.roles && !userStore.hasRole(to.meta.roles)) {
        toastError('当前角色无权访问该页面')
        return false
      }
    }

    return true
  })

  // 已登录访问登录页：直接回首页
  router.beforeEach((to) => {
    if (to.name === 'login' && getToken()) {
      return { name: 'home' }
    }
    return true
  })

  router.afterEach((to) => {
    if (!to.meta.keepScroll) window.scrollTo({ top: 0 })
  })
}
