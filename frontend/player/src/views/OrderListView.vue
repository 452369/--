<!-- 我的订单：状态 Tab + 订单卡片 + 去支付/取消/评价 -->
<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi } from '@/api'
import type { OrderQuery, OrderVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useGroupStore } from '@/stores/group'
import { formatDateTime, formatMoney, remainText } from '@/utils/format'
import { confirm, toastSuccess } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const groupStore = useGroupStore()

const tabs = [
  { key: 'ALL', label: '全部' },
  { key: 'PENDING_PAY', label: '待支付' },
  { key: 'PAID', label: '待使用' },
  { key: 'COMPLETED', label: '已完成' },
  { key: 'AFTER_SALE', label: '退款/售后' },
] as const

const activeTab = ref<string>(String(route.query.status ?? 'ALL'))
const acting = ref<number>(0)

/** 每秒递增的时间戳：驱动待支付订单的剩余支付时间实时刷新 */
const now = ref(Date.now())
let tickTimer: ReturnType<typeof setInterval> | undefined
onMounted(() => {
  tickTimer = setInterval(() => { now.value = Date.now() }, 1000)
})
onUnmounted(() => {
  if (tickTimer) clearInterval(tickTimer)
})

const paging = usePagedList<OrderVO>((params) => orderApi.page(params as unknown as OrderQuery), {
  pageSize: 10,
  params: () => {
    const extra: Record<string, unknown> = { mine: true }
    if (activeTab.value === 'AFTER_SALE') {
      extra.afterSale = true
    } else if (activeTab.value !== 'ALL') {
      extra.status = activeTab.value
    }
    return extra
  },
})

const list = computed(() => paging.list.value)

function goDetail(order: OrderVO): void {
  void router.push({ name: 'order-detail', params: { id: String(order.id) } })
}

function goPay(order: OrderVO): void {
  void router.push({ name: 'order-pay', params: { id: String(order.id) } })
}

function goReview(order: OrderVO): void {
  void router.push({ name: 'review-create', query: { orderId: String(order.id) } })
}

function goScript(order: OrderVO): void {
  void router.push({ name: 'script-detail', params: { id: String(order.scriptId) } })
}

async function onCancel(order: OrderVO): Promise<void> {
  const ok = await confirm({ title: '取消订单', message: '取消后名额将被释放，确定取消该订单吗？', danger: true })
  if (!ok) return
  acting.value = order.id
  try {
    await orderApi.cancel(order.id, '用户主动取消')
    // 拼局订单取消后清本地「已加入」标记，首页/列表不再误显示已加入
    if (order.groupId) groupStore.unmarkJoined(order.groupId)
    toastSuccess('订单已取消')
    await paging.refresh()
  } finally {
    acting.value = 0
  }
}

/** 退款申请已改为「申请→门店审核」，列表页统一跳详情提交（那里有规则展示弹窗） */
function onRefund(order: OrderVO): void {
  void router.push({ name: 'order-detail', params: { id: String(order.id) } })
}

watch(activeTab, () => {
  void paging.reload()
})
</script>

<template>
  <div class="orders page">
    <NavBar title="我的订单" />

    <van-tabs v-model:active="activeTab" shrink line-width="22px" swipeable>
      <van-tab v-for="item in tabs" :key="item.key" :name="item.key" :title="item.label" />
    </van-tabs>

    <div class="orders__body">
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="card" />

        <ErrorState v-else-if="paging.error.value && !list.length" message="订单加载失败" @retry="paging.reload" />

        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          description="暂无订单"
          tip="挑一个喜欢的剧本，开启你的第一场谜局"
          action-text="去看看剧本"
          @action="router.push({ name: 'scripts' })"
        />

        <div v-else class="stack stagger">
          <article v-for="item in list" :key="item.id" class="order-card card card--press" @click="goDetail(item)">
            <header class="row--between">
              <span class="order-card__no num">订单号 {{ item.orderNo || item.id }}</span>
              <StatusTag kind="order" :value="item.status" dot />
            </header>

            <div class="order-card__main">
              <CoverPlaceholder :name="item.scriptName" :src="item.scriptCover" :width="56" :height="72" />
              <div class="order-card__info">
                <p class="order-card__name serif ellipsis" @click.stop="goScript(item)">{{ item.scriptName || '剧本 #' + item.scriptId }}</p>
                <p class="order-card__meta">
                  {{ item.orderType === 'FULL_CAR' ? '整车预约' : '拼局' }} · {{ item.playerCount }} 人
                </p>
                <p class="order-card__time num">{{ formatDateTime(item.sessionStartTime || item.createdAt) }}</p>
              </div>
              <div class="order-card__amount">
                <span class="order-card__pay num">{{ formatMoney(item.payAmount) }}</span>
                <span v-if="item.status === 'PENDING_PAY'" class="order-card__remain">{{ remainText(item.expireAt, now) }}</span>
              </div>
            </div>

            <footer class="order-card__actions">
              <template v-if="item.status === 'PENDING_PAY'">
                <van-button size="small" round plain :loading="acting === item.id" @click.stop="onCancel(item)">取消</van-button>
                <van-button size="small" round type="primary" @click.stop="goPay(item)">去支付</van-button>
              </template>
              <template v-else-if="item.status === 'PAID'">
                <van-button size="small" round plain @click.stop="goDetail(item)">查看详情</van-button>
                <van-button size="small" round plain :loading="acting === item.id" @click.stop="onRefund(item)">申请退款</van-button>
              </template>
              <template v-else-if="item.status === 'COMPLETED'">
                <van-button size="small" round plain @click.stop="goDetail(item)">查看详情</van-button>
                <van-button size="small" round type="primary" @click.stop="goReview(item)">写评价</van-button>
              </template>
              <template v-else-if="item.status === 'REFUNDING'">
                <van-button size="small" round plain @click.stop="goDetail(item)">查看进度</van-button>
              </template>
              <template v-else>
                <van-button size="small" round plain @click.stop="goScript(item)">再约一次</van-button>
              </template>
            </footer>
          </article>

          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多订单了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.orders__body {
  padding: var(--sp-4) var(--page-x) var(--sp-6);
}

.order-card {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  cursor: pointer;
}

.order-card__no {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.order-card__main {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.order-card__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.order-card__name {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.order-card__meta {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.order-card__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.order-card__amount {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 3px;
}

.order-card__pay {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  color: var(--c-accent);
}

.order-card__remain {
  font-size: var(--fs-xs);
  color: var(--c-warning);
}

.order-card__actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--sp-2);
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
}
</style>
