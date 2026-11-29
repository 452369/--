import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Antd from 'ant-design-vue'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'

import App from './App.vue'
import router from './router'
import { setupPermissionDirective } from './directives/perm'
import { onLoadingChange } from './api/request'
import { onUnauthorized } from './utils/authEvents'
import { useAppStore } from './stores/app'
import { useUserStore } from './stores/user'

import 'ant-design-vue/dist/reset.css'
import './styles/index.css'

dayjs.locale('zh-cn')

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(Antd)
setupPermissionDirective(app)

// axios loading 计数 -> 全局进度条
onLoadingChange((count) => {
  useAppStore(pinia).setLoadingCount(count)
})

// 40100 / 40101 或 HTTP 401：清空本地 token 并跳转登录
onUnauthorized(() => {
  const userStore = useUserStore(pinia)
  userStore.clearAuth()
  const current = router.currentRoute.value
  if (current.path !== '/login') {
    void router.replace({ path: '/login', query: { redirect: current.fullPath } })
  }
})

app.mount('#app')
