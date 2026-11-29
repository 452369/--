<!-- 应用根组件：全局请求进度条 + 路由过渡 -->
<script setup lang="ts">
import { computed } from 'vue'
import { pendingCount } from '@/api/http'

/** 顶部细进度条：请求计数 > 0 时显示 */
const busy = computed(() => pendingCount.value > 0)
</script>

<template>
  <div class="app-shell">
    <div class="app-progress" :class="{ 'is-active': busy }" aria-hidden="true">
      <span class="app-progress__bar" />
    </div>

    <router-view v-slot="{ Component, route }">
      <transition name="page" mode="out-in">
        <component :is="Component" :key="route.path" />
      </transition>
    </router-view>
  </div>
</template>

<style scoped>
.app-shell {
  min-height: 100%;
  background: var(--c-bg-base);
}

.app-progress {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  z-index: 3000;
  opacity: 0;
  transition: opacity var(--d-fast) var(--ease-out);
  pointer-events: none;
}

.app-progress.is-active {
  opacity: 1;
}

.app-progress__bar {
  display: block;
  height: 100%;
  width: 40%;
  background: linear-gradient(90deg, var(--c-brand), var(--c-accent), var(--c-gold));
  border-radius: var(--r-full);
  animation: progress-run 1.1s var(--ease-out) infinite;
}

@keyframes progress-run {
  0% {
    transform: translateX(-100%);
  }
  100% {
    transform: translateX(350%);
  }
}

.page-enter-active {
  transition: opacity var(--d-base) var(--ease-out), transform var(--d-base) var(--ease-out);
}

.page-leave-active {
  transition: opacity var(--d-fast) var(--ease-out);
}

.page-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.page-leave-to {
  opacity: 0;
}
</style>
