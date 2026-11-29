/**
 * 导航行为统一封装
 *
 * 解决 H5 常见痛点：浏览器 / 手势返回在应用内历史栈见底时，会直接退出页面
 * （表现为"回到打开这个 H5 的浏览器窗口 / 上一个网站"）。
 *
 * 实现（哨兵条目 + state.back 判据）：
 * 1. 启动时压入一条「同 URL 的哨兵记录」，让栈底上方永远有一条应用内记录，
 *    这样按返回时浏览器先退到哨兵（页面不卸载，popstate 来得及处理）；
 * 2. popstate 后若 history.state.back == null，说明已退到应用内最底层：
 *    补一条新哨兵 + 落回首页；
 * 3. 还有上一页时不做任何干预，正常后退。
 *
 * 哨兵的 back 指向所在页面 URL，避免"从详情页返回时被误判为栈底"。
 */
import type { Router } from 'vue-router'

interface RouterHistoryState {
  back?: string | null
  current?: string
  forward?: string | null
  position?: number
  replaced?: boolean
  __appGuard?: boolean
}

/** 应用内是否还有上一页（Vue Router 4 把栈指针写在 history.state.back 中） */
export function hasInAppHistory(): boolean {
  const state = window.history.state as RouterHistoryState | null
  return Boolean(state && state.back != null)
}

/**
 * 统一返回：有上一页则后退，否则回首页（不会退出 H5）。
 */
export function goBack(router: Router, fallback: { name: string } = { name: 'home' }): void {
  if (hasInAppHistory()) {
    router.back()
    return
  }
  void router.replace(fallback)
}

/** 压入一条同 URL 的哨兵记录 */
function pushSentinel(): void {
  const state = (window.history.state ?? {}) as RouterHistoryState
  window.history.pushState(
    { ...state, back: window.location.href, __appGuard: 1 },
    '',
    window.location.href,
  )
}

/**
 * 安装浏览器返回兜底：栈底按返回时落回首页，而不是退出页面。
 */
export function setupHistoryGuard(router: Router): void {
  pushSentinel()

  window.addEventListener(
    'popstate',
    () => {
      // 等 Vue Router 处理完本次 popstate（会修正 history.state）再判断
      window.setTimeout(() => {
        const state = (window.history.state ?? {}) as RouterHistoryState
        if (state.back != null) return // 应用内还有上一页，正常后退
        // 已到栈底：补哨兵，并落回首页
        pushSentinel()
        const current = router.currentRoute.value
        if (current.name !== 'home' && current.name !== 'login') {
          void router.replace({ name: 'home' })
        }
      }, 0)
    },
    { passive: true },
  )
}
