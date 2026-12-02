<!-- 底部 TabBar 布局：首页 / 拼局 / 社区 / 我的 -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi } from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const active = computed(() => (route.meta.tab as string) ?? 'home')
/** 待支付订单数：底部「我的」挂角标，避免订单烂在列表里没人管 */
const pendingOrders = ref(0)

async function refreshPending(): Promise<void> {
  if (!userStore.isLogin) {
    pendingOrders.value = 0
    return
  }
  try {
    const page = await orderApi.page({ page: 1, size: 1, status: 'PENDING_PAY' })
    pendingOrders.value = Number(page?.total ?? 0)
  } catch {
    /* 静默：角标失败不影响主流程 */
  }
}

onMounted(refreshPending)
watch(() => route.fullPath, refreshPending)

function onChange(name: string | number): void {
  if (name === active.value) return
  router.push({ name: String(name) })
}
</script>

<template>
  <div class="layout">
    <router-view v-slot="{ Component }">
      <transition name="tab-fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>

    <van-tabbar
      :model-value="active"
      :border="false"
      :safe-area-inset-bottom="true"
      fixed
      placeholder
      @change="onChange"
    >
      <van-tabbar-item name="home" icon="wap-home-o">首页</van-tabbar-item>
      <van-tabbar-item name="groups" icon="friends-o">拼局</van-tabbar-item>
      <van-tabbar-item name="community" icon="chat-o">社区</van-tabbar-item>
      <van-tabbar-item name="profile" icon="user-o" :badge="pendingOrders > 0 ? pendingOrders : ''">
        我的
      </van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100%;
  background: var(--c-bg-base);
}

.tab-fade-enter-active {
  transition: opacity var(--d-base) var(--ease-out), transform var(--d-base) var(--ease-out);
}

.tab-fade-leave-active {
  transition: opacity var(--d-fast) var(--ease-out);
}

.tab-fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.tab-fade-leave-to {
  opacity: 0;
}
</style>
