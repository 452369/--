<template>
  <a-layout class="basic-layout">
    <a-layout-sider
      class="basic-layout__sider"
      :collapsed="appStore.collapsed"
      :width="224"
      :collapsed-width="64"
      :trigger="null"
      collapsible
    >
      <div class="brand" :class="{ 'brand--collapsed': appStore.collapsed }">
        <span class="brand__logo" aria-hidden="true">迷</span>
        <span v-show="!appStore.collapsed" class="brand__text">
          迷雾剧场
          <small>STORE ADMIN</small>
        </span>
      </div>
      <div class="basic-layout__menu">
        <SideMenu />
      </div>
    </a-layout-sider>

    <a-layout class="basic-layout__main" :class="{ 'basic-layout__main--collapsed': appStore.collapsed }">
      <a-layout-header class="app-header">
        <HeaderBar />
      </a-layout-header>

      <a-layout-content class="basic-layout__content">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </a-layout-content>
    </a-layout>
  </a-layout>
</template>

<script setup lang="ts">
/** 主布局：可折叠深色侧边栏 + 顶栏 + 内容区 */
import { useAppStore } from '@/stores/app'
import SideMenu from './SideMenu.vue'
import HeaderBar from './HeaderBar.vue'

const appStore = useAppStore()
</script>

<style scoped>
.basic-layout {
  min-height: 100vh;
}

.basic-layout__sider {
  position: fixed;
  inset: 0 auto 0 0;
  z-index: 120;
  overflow: hidden;
  background: var(--c-sider-grad);
  box-shadow: 4px 0 24px rgba(20, 17, 39, 0.16);
}

.basic-layout__sider :deep(.ant-layout-sider-children) {
  display: flex;
  flex-direction: column;
  background: transparent;
}

.basic-layout__menu {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
}

.brand {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  height: 56px;
  padding: 0 var(--sp-4);
  color: var(--c-sider-text-strong);
  border-bottom: 1px solid var(--c-sider-border);
  flex-shrink: 0;
}

.brand--collapsed { justify-content: center; padding: 0; }

.brand__logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex: none;
  border-radius: 9px;
  background: var(--c-sider-active);
  color: #fff;
  font-weight: var(--fw-bold);
  font-size: var(--fs-sm);
  box-shadow: var(--c-sider-active-shadow);
}

.brand__text {
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
  white-space: nowrap;
  letter-spacing: 0.5px;
}

.brand__text small {
  display: block;
  font-size: 10px;
  font-weight: var(--fw-normal);
  color: var(--c-sider-group);
  letter-spacing: 2px;
  line-height: 1;
  margin-top: 2px;
}

.basic-layout__main {
  margin-left: var(--w-sider);
  transition: margin-left var(--d-base) var(--ease-out);
  min-width: 0;
}

.basic-layout__content {
  padding: var(--sp-5) var(--sp-6) var(--sp-8);
  min-height: calc(100vh - 56px);
}

/* 侧边栏折叠时内容区跟随 */
.basic-layout__main--collapsed {
  margin-left: var(--w-sider-collapsed);
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity var(--d-base) var(--ease-out), transform var(--d-base) var(--ease-out);
}

.fade-slide-enter-from { opacity: 0; transform: translateY(6px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-4px); }

@media (max-width: 1439px) {
  .basic-layout__content { padding: var(--sp-4) var(--sp-4) var(--sp-6); }
}
</style>
