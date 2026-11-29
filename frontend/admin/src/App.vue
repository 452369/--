<template>
  <a-config-provider :locale="zhCN" :theme="antdTheme">
    <div class="app-root">
      <router-view />
      <!-- 全局请求进度条（由 axios loading 计数驱动） -->
      <div v-if="appStore.globalLoading" class="app-root__loading" role="progressbar" aria-label="加载中" />
    </div>
  </a-config-provider>
</template>

<script setup lang="ts">
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import { useAppStore } from '@/stores/app'
import antdTheme from '@/styles/antd-theme'

const appStore = useAppStore()
</script>

<style scoped>
.app-root {
  height: 100%;
  position: relative;
}

.app-root__loading {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  z-index: 2000;
  background: linear-gradient(90deg, transparent, var(--c-brand), transparent);
  background-size: 40% 100%;
  animation: app-loading 1.1s linear infinite;
}

@keyframes app-loading {
  0% { background-position: -40% 0; }
  100% { background-position: 140% 0; }
}
</style>
