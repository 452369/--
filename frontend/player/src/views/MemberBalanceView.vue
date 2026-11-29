<!-- 储值中心：档位选择 + 赠额展示 + 自定义金额 + 储值流水 -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { memberApi } from '@/api'
import type { BalanceFlowVO, RechargeRuleVO } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { useMemberStore } from '@/stores/member'
import { formatDateTime, formatMoney, toNum } from '@/utils/format'
import { confirm, toastError, toastSuccess } from '@/utils/toast'

const router = useRouter()
const memberStore = useMemberStore()

const selectedRuleId = ref<number | null>(null)
const customAmount = ref<number | undefined>(undefined)
const submitting = ref(false)

const memberId = computed(() => memberStore.info?.id ?? 0)
const rules = computed(() => memberStore.rules)
const selectedRule = computed(() => rules.value.find((item) => item.id === selectedRuleId.value) ?? null)

/** 实际储值金额：优先自定义 */
const rechargeAmount = computed(() => toNum(customAmount.value) || toNum(selectedRule.value?.rechargeAmount))
const giftAmount = computed(() => (customAmount.value ? 0 : toNum(selectedRule.value?.giftAmount)))
const giftPoints = computed(() => (customAmount.value ? 0 : toNum(selectedRule.value?.giftPoints)))
const giftRate = computed(() => {
  const base = toNum(selectedRule.value?.rechargeAmount)
  if (!base || customAmount.value) return ''
  return '赠 ' + Math.round((toNum(selectedRule.value?.giftAmount) / base) * 100) + '%'
})

const paging = usePagedList<BalanceFlowVO>(
  (params) => memberApi.balanceFlows(memberId.value, params as { page: number; size: number }),
  { pageSize: 10 },
)

async function load(): Promise<void> {
  await memberStore.fetchInfo().catch(() => undefined)
  await memberStore.fetchRules().catch(() => [])
  if (!selectedRuleId.value && rules.value.length) {
    // 默认选赠额最多的档位
    const best = [...rules.value].sort((a, b) => toNum(b.giftAmount) - toNum(a.giftAmount))[0]
    selectedRuleId.value = best.id
  }
  if (memberId.value) await paging.reload()
}

function pickRule(rule: RechargeRuleVO): void {
  selectedRuleId.value = rule.id
  customAmount.value = undefined
}

async function onSubmit(): Promise<void> {
  if (!memberId.value) {
    toastError('会员信息加载中，请稍候')
    return
  }
  if (rechargeAmount.value <= 0) {
    toastError('请选择储值档位或输入金额')
    return
  }
  const ok = await confirm({
    title: '确认储值',
    message:
      '储值 ' + formatMoney(rechargeAmount.value) +
      (giftAmount.value > 0 ? '，赠送 ' + formatMoney(giftAmount.value) : '') +
      '，确认支付吗？',
  })
  if (!ok) return
  submitting.value = true
  try {
    // 选档位走 ruleId（后端按规则赠额）；自定义金额走 amount（可能自动匹配赠额规则）
    const payload = customAmount.value
      ? { amount: rechargeAmount.value }
      : { ruleId: selectedRuleId.value }
    await memberStore.recharge(payload)
    toastSuccess('储值成功，余额已到账')
    await paging.reload()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="balance page page--actionbar">
    <NavBar title="储值中心" />

    <div class="balance__body">
      <!-- 余额卡 -->
      <section class="balance__card">
        <p class="balance__label">当前总余额（含赠送金）</p>
        <p class="balance__value num">{{ formatMoney(memberStore.totalBalance) }}</p>
        <p class="balance__sub num">
          本金 {{ formatMoney(memberStore.info?.balance) }} · 赠送 {{ formatMoney(memberStore.info?.giftBalance) }}
        </p>
      </section>

      <!-- 档位 -->
      <SectionTitle title="选择储值档位" subtitle="储值即赠，多充多得" :arrow="false" />
      <div class="balance__rules">
        <button
          v-for="rule in rules"
          :key="rule.id"
          class="rule-card"
          :class="{ 'is-active': selectedRuleId === rule.id && !customAmount }"
          type="button"
          @click="pickRule(rule)"
        >
          <span class="rule-card__amount num">{{ formatMoney(rule.rechargeAmount) }}</span>
          <span class="rule-card__gift num">赠 {{ formatMoney(rule.giftAmount) }}</span>
          <span v-if="toNum(rule.giftPoints) > 0" class="rule-card__points num">+{{ rule.giftPoints }} 积分</span>
        </button>
        <EmptyState v-if="!rules.length" compact description="暂无储值活动" tip="可输入金额直接储值" />
      </div>

      <!-- 自定义金额 -->
      <section class="card balance__custom">
        <SectionTitle title="自定义金额" :arrow="false" />
        <van-field
          v-model="customAmount"
          type="digit"
          label="金额"
          placeholder="输入储值金额（元）"
          :border="false"
        />
        <p class="balance__tip">自定义金额不参与赠额活动</p>
      </section>

      <!-- 储值流水 -->
      <SectionTitle title="储值流水" :arrow="false" />
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="3" variant="row" />
        <ErrorState v-else-if="paging.error.value && !paging.list.value.length" compact message="流水加载失败" @retry="paging.reload" />
        <EmptyState v-else-if="!paging.list.value.length" compact description="暂无储值记录" />
        <div v-else class="balance__flows">
          <div v-for="flow in paging.list.value" :key="flow.id" class="flow-item">
            <div class="flow-item__main">
              <span class="flow-item__type">{{ flow.remark || '储值' }}</span>
              <span class="flow-item__time num">{{ formatDateTime(flow.createdAt) }}</span>
            </div>
            <div class="flow-item__right">
              <span class="flow-item__amount num" :class="{ 'is-plus': toNum(flow.amount) > 0 }">
                {{ toNum(flow.amount) > 0 ? '+' : '' }}{{ formatMoney(flow.amount) }}
              </span>
              <small class="num">余额 {{ formatMoney(flow.afterBalance) }}</small>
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

    <div class="action-bar">
      <div class="balance__bar">
        <span class="balance__bar-label">本次储值</span>
        <span class="balance__bar-value num">{{ formatMoney(rechargeAmount) }}</span>
        <span v-if="giftAmount > 0 || giftPoints > 0" class="balance__bar-gift">
          赠 {{ formatMoney(giftAmount) }}<template v-if="giftPoints > 0"> + {{ giftPoints }} 积分</template>
        </span>
      </div>
      <van-button round type="primary" block :loading="submitting" @click="onSubmit">立即储值</van-button>
    </div>
  </div>
</template>

<style scoped>
.balance__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.balance__card {
  padding: var(--sp-5);
  border-radius: var(--r-xl);
  background: var(--g-balance-card);
  border: 1px solid var(--c-brand-a30);
  box-shadow: var(--sh-2);
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.balance__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.balance__value {
  font-size: 34px;
  font-weight: var(--fw-bold);
  color: var(--c-gold);
  letter-spacing: -1px;
}

.balance__sub {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.balance__rules {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--sp-3);
}

.rule-card {
  padding: var(--sp-4) var(--sp-3);
  border-radius: var(--r-lg);
  border: 1px solid var(--c-border);
  background: var(--c-bg-elevated);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  cursor: pointer;
  transition: all var(--d-base) var(--ease-out);
}

.rule-card.is-active {
  border-color: var(--c-gold-a55);
  background: var(--c-gold-soft);
  box-shadow: var(--sh-glow-gold);
}

.rule-card__amount {
  font-size: var(--fs-xl);
  font-weight: var(--fw-bold);
  color: var(--c-text-primary);
}

.rule-card__gift {
  font-size: var(--fs-xs);
  color: var(--c-gold);
}

.rule-card__points {
  font-size: 10px;
  color: var(--c-brand-hover);
}

.balance__custom {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.balance__tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.balance__flows {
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
  gap: 2px;
  min-width: 0;
}

.flow-item__type {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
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
  color: var(--c-text-secondary);
}

.flow-item__amount.is-plus {
  color: var(--c-success);
}

.flow-item__right small {
  font-size: 10px;
  color: var(--c-text-tertiary);
}

.balance__bar {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.balance__bar-label {
  font-size: 10px;
  color: var(--c-text-tertiary);
}

.balance__bar-value {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  color: var(--c-gold);
}

.balance__bar-gift {
  font-size: 10px;
  color: var(--c-success);
}
</style>
