/** 应用入口 */
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'vant/lib/index.css'
import './styles/index.css'
import App from './App.vue'
import router from './router'
import { setupRouterGuard } from './router/guard'
import { setupDirectives } from './directives/perm'
import { bindUnauthorizedHandler } from './utils/auth'
import { setupHistoryGuard } from './utils/navigation'
import { useUserStore } from './stores/user'

const app = createApp(App)

app.use(createPinia())
setupRouterGuard(router)
setupHistoryGuard(router)
app.use(router)
setupDirectives(app)

// 40100/40101：清空本地 token + 跳转登录页（axios 层统一触发）
bindUnauthorizedHandler(() => {
  const userStore = useUserStore()
  userStore.reset()
  const current = router.currentRoute.value
  if (current.name === 'login') return
  void router.replace({ name: 'login', query: { redirect: current.fullPath } })
})

app.mount('#app')
