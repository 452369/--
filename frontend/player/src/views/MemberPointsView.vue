<!-- 我的积分：积分余额 + 使用说明 + 积分流水 -->
<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { memberApi } from '@/api'
import type { PointsFlowVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useMemberStore } from '@/stores/member'
import { formatDateTime, formatMoney, toNum } from '@/utils/format'

const router = useRouter()
const memberStore = useMemberStore()

const memberId = computed(() => memberStore.info?.id ?? 0)

const paging = usePagedList<PointsFlowVO>(
  (params) => memberApi.pointsFlows(memberId.value, params as { page: number; size: number }),
  { pageSize: 10 },
)

/** 100 积分约抵 1 元（以后端试算为准） */
const pointsValue = computed(() => toNum(memberStore.info?.points) / 100)

async function load(): Promise<void> {
  await memberStore.fetchInfo().catch(() => undefined)
  if (memberId.value) await paging.reload()
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="points page">
    <NavBar title="我的积分" />

    <div class="points__body">
      <section class="points__card">
        <div class="points__glow" />
        <p class="points__label">可用积分</p>
        <p class="points__value num">{{ memberStore.info?.points ?? 0 }}</p>
        <p class="points__sub">约可抵扣 {{ formatMoney(pointsValue) }}</p>
        <div class="points__tips">
          <span>消费 1 元累计积分</span>
          <span>最高抵扣订单 50%</span>
        </div>
      </section>

      <div class="points__rules card">
        <SectionTitle title="积分规则" :arrow="false" />
        <ul>
          <li>· 每笔消费按会员等级倍率累计积分，等级越高倍率越高</li>
          <li>· 积分可在支付页抵扣现金，单笔最多抵扣订单金额的 50%</li>
          <li>· 订单退款时，已使用积分原路退回</li>
          <li>· 积分有效期与会员等级相关，过期前会自动提醒</li>
        </ul>
        <van-button size="small" round plain @click="router.push({ name: 'scripts' })">去消费攒积分</van-button>
      </div>

      <SectionTitle title="积分流水" :arrow="false" />
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="row" />
        <ErrorState v-else-if="paging.error.value && !paging.list.value.length" compact message="流水加载失败" @retry="paging.reload" />
        <EmptyState v-else-if="!paging.list.value.length" compact description="暂无积分记录" />
        <div v-else class="points__flows">
          <div v-for="flow in paging.list.value" :key="flow.id" class="flow-item">
            <div class="flow-item__main">
              <span class="flow-item__type">
                <StatusTag kind="pointsFlow" :value="flow.flowType" ghost />
              </span>
              <span class="flow-item__time num">{{ formatDateTime(flow.createdAt) }}</span>
            </div>
            <div class="flow-item__right">
              <span class="flow-item__amount num" :class="{ 'is-plus': toNum(flow.points) > 0 }">
                {{ toNum(flow.points) > 0 ? '+' : '' }}{{ flow.points }}
              </span>
              <small class="num">余额 {{ flow.afterPoints ?? 0 }}</small>
            </div>
          </div>
          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多记录了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.points {
  padding-bottom: var(--sp-8);
}

.points__body {
  padding: 0 var(--page-x);
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.points__card {
  position: relative;
  padding: var(--sp-5);
  border-radius: var(--r-xl);
  background: var(--g-points-card);
  border: 1px solid var(--c-gold-a30);
  box-shadow: var(--sh-2);
  display: flex;
  flex-direction: column;
  gap: 2px;
  overflow: hidden;
}

.points__glow {
  position: absolute;
  top: -50px;
  right: -30px;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background: radial-gradient(circle, var(--c-gold-a35) 0%, var(--c-gold-a00) 70%);
}

.points__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.points__value {
  font-size: 36px;
  font-weight: var(--fw-bold);
  color: var(--c-gold);
  letter-spacing: -1px;
}

.points__sub {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.points__tips {
  display: flex;
  gap: var(--sp-3);
  margin-top: var(--sp-3);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.points__rules {
  margin-top: var(--sp-3);
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  align-items: flex-start;
}

.points__rules ul {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
}

.points__flows {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.flow-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3);
  border-radius: var(--r-md);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
}

.flow-item__main {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.flow-item__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.flow-item__right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}

.flow-item__amount {
  font-size: var(--fs-base);
  color: var(--c-accent);
}

.flow-item__amount.is-plus {
  color: var(--c-success);
}

.flow-item__right small {
  font-size: 10px;
  color: var(--c-text-tertiary);
}
</style>
