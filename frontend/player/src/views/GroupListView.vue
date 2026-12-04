<!-- 拼局广场：状态 Tab + 拼局卡片 + 进度条 + 报名 -->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { groupApi } from '@/api'
import type { GroupQuery, GroupVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useGroupStore } from '@/stores/group'
import { useUserStore } from '@/stores/user'
import { confirm, redirectWithLoading, toastSuccess } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const groupStore = useGroupStore()
const userStore = useUserStore()

const tabs = [
  { key: 'ALL', label: '全部' },
  { key: 'WAITING_FORMING', label: '待成团' },
  { key: 'MINE', label: '我的拼局' },
  { key: 'FORCED', label: '已满员' },
] as const

const TAB_KEYS = tabs.map((item) => item.key) as readonly string[]
function normalizeTab(value: unknown): string {
  const next = String(value ?? '')
  return TAB_KEYS.includes(next) ? next : 'ALL'
}
/** 支持「我的 → 我的拼局」带 tab=MINE 直接落到对应 Tab */
const activeTab = ref<string>(normalizeTab(route.query.tab))
const joiningId = ref<number>(0)
const scriptIdFilter = computed(() => (route.query.scriptId ? Number(route.query.scriptId) : undefined))

/** 各 Tab 对应查询条件 */
function buildParams(): Record<string, unknown> {
  const base: Record<string, unknown> = {}
  if (scriptIdFilter.value) base.scriptId = scriptIdFilter.value
  if (activeTab.value === 'MINE') {
    base.mine = true
  } else if (activeTab.value === 'WAITING_FORMING') {
    base.status = 'WAITING_FORMING'
  } else if (activeTab.value === 'FORCED') {
    // 已满员：后端按状态过滤能力有限，这里用「已成团 + 锁定」近似呈现
    base.status = 'FORMED'
  }
  return base
}

const paging = usePagedList<GroupVO>((params) => groupApi.page(params as unknown as GroupQuery), {
  pageSize: 10,
  params: buildParams,
})

const list = computed(() => {
  const records = paging.list.value
  if (activeTab.value !== 'FORCED') return records
  // 前端兜底：仅展示已满员
  return records.filter((item) => Number(item.currentPlayers) >= Number(item.needPlayers))
})

async function onJoin(group: GroupVO): Promise<void> {
  if (!userStore.isLogin) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  // 先确认，避免误点直接占名额并生成订单
  const ok = await confirm({
    title: '加入拼局',
    message: `确定加入《${group.scriptName ?? '该剧本'}》的拼局吗？确认后将生成订单，请在 15 分钟内完成支付以锁定名额。`,
    confirmText: '确认加入',
  })
  if (!ok) return
  joiningId.value = group.id
  try {
    const data = await groupStore.join(group.id)
    const orderId = (data as { myOrderId?: number | null } | null)?.myOrderId
    if (orderId) {
      // 报名即生成订单：加载圈过渡后直接进订单详情，用户可在此支付
      redirectWithLoading(router, { name: 'order-detail', params: { id: String(orderId) } }, '生成订单中…')
    } else {
      toastSuccess('报名成功，请按时到场')
      await paging.refresh()
    }
  } finally {
    joiningId.value = 0
  }
}

function goDetail(group: GroupVO): void {
  void router.push({ name: 'group-detail', params: { id: String(group.id) } })
}

watch(activeTab, () => {
  void paging.reload()
})

// 以服务端实时 joined 校准本地缓存：取消订单/退款后不再误显示「已加入」
watch(list, (records) => {
  if (records.length) groupStore.syncJoinedFromList(records as unknown as Array<{ id: number; joined?: boolean }>)
})

watch(
  () => route.query.tab,
  (value) => {
    const next = normalizeTab(value)
    if (next !== activeTab.value) activeTab.value = next
  }
)
</script>

<template>
  <div class="group-list page page--tabbar">
    <NavBar title="拼局广场" :back="false">
      <template #right>
        <span class="group-list__create" @click="router.push({ name: 'group-create' })">
          <van-icon name="plus" size="14" />
          发起
        </span>
      </template>
    </NavBar>

    <van-tabs v-model:active="activeTab" shrink line-width="24px" swipeable>
      <van-tab v-for="item in tabs" :key="item.key" :name="item.key" :title="item.label" />
    </van-tabs>

    <div class="group-list__body">
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="card" />

        <ErrorState
          v-else-if="paging.error.value && !paging.list.value.length"
          message="拼局列表加载失败"
          @retry="paging.reload"
        />

        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          description="暂无符合条件的拼局"
          tip="发起一场拼局，等待同好加入"
          action-text="发起拼局"
          @action="router.push({ name: 'group-create' })"
        />

        <div v-else class="stack stagger">
          <GroupCard
            v-for="item in list"
            :key="item.id"
            :group="item"
            :joined="groupStore.isJoined(item.id) || Boolean(item.joined)"
            :joining="joiningId === item.id"
            @click="goDetail"
            @join="onJoin"
          />
          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多拼局了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.group-list__create {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 4px 10px;
  border-radius: var(--r-full);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
  font-size: var(--fs-xs);
}

.group-list__body {
  padding: var(--sp-4) var(--page-x) 0;
}
</style>
