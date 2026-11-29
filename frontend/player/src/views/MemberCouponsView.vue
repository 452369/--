<!-- 我的券包：未使用/已使用/已过期 Tab + 缺口券样式 -->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { couponApi } from '@/api'
import type { MemberCouponVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { toastSuccess } from '@/utils/toast'

const router = useRouter()

const tabs = [
  { key: 'UNUSED', label: '未使用' },
  { key: 'USED', label: '已使用' },
  { key: 'EXPIRED', label: '已过期' },
] as const

const activeTab = ref<string>('UNUSED')

const paging = usePagedList<MemberCouponVO>(
  (params) => couponApi.mine({ ...(params as { page: number; size: number }), status: activeTab.value }),
  { pageSize: 10, params: () => ({ status: activeTab.value }) },
)

const list = computed(() => paging.list.value)

async function onUse(coupon: MemberCouponVO): Promise<void> {
  void router.push({ name: 'scripts' })
}

async function onReceive(coupon: MemberCouponVO): Promise<void> {
  if (!coupon.couponId) return
  await couponApi.receive(coupon.couponId)
  toastSuccess('领取成功')
  await paging.reload()
}

watch(activeTab, () => {
  void paging.reload()
})
</script>

<template>
  <div class="coupons page">
    <NavBar title="我的券包" />

    <van-tabs v-model:active="activeTab" shrink line-width="24px" swipeable>
      <van-tab v-for="item in tabs" :key="item.key" :name="item.key" :title="item.label" />
    </van-tabs>

    <div class="coupons__body">
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="row" />

        <ErrorState v-else-if="paging.error.value && !list.length" message="券包加载失败" @retry="paging.reload" />

        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          description="这里空空如也"
          tip="参与活动或储值可获得更多优惠券"
          action-text="去逛逛剧本"
          @action="router.push({ name: 'scripts' })"
        />

        <div v-else class="stack stagger">
          <CouponCard
            v-for="item in list"
            :key="item.id"
            :coupon="item"
            :action-text="activeTab === 'UNUSED' ? '去使用' : ''"
            @action="onUse"
          />
          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多券了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.coupons__body {
  padding: var(--sp-4) var(--page-x) var(--sp-6);
}
</style>
