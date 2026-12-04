<!-- 会员中心：等级卡（渐变）+ 余额/积分/券包 + 快捷入口 -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { couponApi } from '@/api'
import type { MemberCouponVO } from '@/api/types'
import { useMemberStore } from '@/stores/member'
import { useUserStore } from '@/stores/user'
import { formatMoney, toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'

const router = useRouter()
const memberStore = useMemberStore()
const userStore = useUserStore()

const error = ref(false)
const unusedCoupons = ref(0)

const info = computed(() => memberStore.info)
const levelName = computed(() => memberStore.currentLevel?.name || info.value?.levelName || '普通会员')
const discountText = computed(() => {
  const rate = memberStore.discountRate
  return rate >= 1 ? '暂无折扣' : Number((rate * 10).toFixed(1)) + ' 折'
})
const nextLevel = computed(() => {
  const levels = [...memberStore.levels].sort((a, b) => toNum(a.levelOrder) - toNum(b.levelOrder))
  const index = levels.findIndex((item) => item.id === info.value?.levelId)
  return index >= 0 && index < levels.length - 1 ? levels[index + 1] : null
})
const upgradeGap = computed(() => {
  if (!nextLevel.value) return 0
  // 后端升级口径 member.level.upgrade.mode=CONSUME（按累计消费），与个人中心保持一致
  return Math.max(0, toNum(nextLevel.value.upgradeAmount) - toNum(info.value?.totalConsume))
})

/** 必须用 computed：券数是异步拉取的，普通数组会在 setup 阶段就把 0 固化下来 */
const quickLinks = computed(() => [
  { label: '储值中心', icon: 'balance-o', name: 'member-balance', tip: '充值送赠额' },
  { label: '我的积分', icon: 'gold-coin-o', name: 'member-points', tip: '可抵扣现金' },
  { label: '我的券包', icon: 'coupon-o', name: 'member-coupons', tip: `${unusedCoupons.value} 张可用` },
  { label: '我的订单', icon: 'bill-o', name: 'orders', tip: '查看全部订单' }
])

async function load(): Promise<void> {
  error.value = false
  try {
    await Promise.all([memberStore.fetchInfo(), memberStore.fetchLevels().catch(() => [])])
    const coupons = asList<MemberCouponVO>(await couponApi.mine({ status: 'UNUSED', page: 1, size: 50 }).catch(() => []))
    unusedCoupons.value = coupons.length
  } catch {
    error.value = true
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="member page">
    <NavBar title="会员中心" transparent />

    <SkeletonList v-if="memberStore.infoLoading && !info" :count="2" variant="card" />
    <ErrorState v-else-if="error && !info" message="会员信息加载失败" @retry="load" />

    <template v-else>
      <!-- 等级卡 -->
      <section class="level-card">
        <div class="level-card__glow" />
        <div class="row--between level-card__top">
          <div>
            <p class="level-card__nickname serif">{{ userStore.nickname }}</p>
            <p class="level-card__no num">会员号 {{ info?.memberNo || info?.id || '--' }}</p>
          </div>
          <span class="level-card__badge serif">{{ levelName }}</span>
        </div>

        <div class="level-card__balance">
          <p class="level-card__label">账户总余额（含赠送金）</p>
          <p class="level-card__value num">{{ formatMoney(memberStore.totalBalance) }}</p>
          <p class="level-card__sub num">
            本金 {{ formatMoney(info?.balance) }} · 赠送 {{ formatMoney(info?.giftBalance) }}
          </p>
        </div>

        <div class="level-card__grid">
          <div class="level-card__cell">
            <span class="num">{{ info?.points ?? 0 }}</span>
            <i>可用积分</i>
          </div>
          <div class="level-card__cell">
            <span class="num">{{ unusedCoupons }}</span>
            <i>可用券</i>
          </div>
          <div class="level-card__cell">
            <span class="num">{{ discountText }}</span>
            <i>等级折扣</i>
          </div>
          <div class="level-card__cell">
            <span class="num">{{ info?.totalSessions ?? 0 }}</span>
            <i>累计场次</i>
          </div>
        </div>

        <div v-if="nextLevel" class="level-card__upgrade">
          <div class="row--between">
            <span>再消费 {{ formatMoney(upgradeGap) }} 升级 {{ nextLevel.name }}</span>
            <span class="text-gold">{{ nextLevel.name }}</span>
          </div>
        </div>
      </section>

      <!-- 快捷入口 -->
      <section class="member__links">
        <button
          v-for="item in quickLinks"
          :key="item.name"
          class="member__link card card--press"
          type="button"
          @click="router.push({ name: item.name })"
        >
          <span class="member__link-icon"><van-icon :name="item.icon" size="20" /></span>
          <span class="member__link-main">
            <span class="member__link-label">{{ item.label }}</span>
            <span class="member__link-tip">{{ item.tip }}</span>
          </span>
          <van-icon name="arrow" size="14" class="text-tertiary" />
        </button>
      </section>

      <!-- 等级权益 -->
      <section class="member__levels card">
        <SectionTitle title="等级权益" :arrow="false" />
        <div v-for="item in memberStore.levels" :key="item.id" class="level-row" :class="{ 'is-current': item.id === info?.levelId }">
          <div class="level-row__main">
            <span class="level-row__name">{{ item.name }}</span>
            <span class="level-row__benefit">{{ item.benefits || '会员折扣与积分加速' }}</span>
          </div>
          <div class="level-row__right">
            <span class="num">{{ toNum(item.discountRate) >= 1 ? '无折扣' : Number((toNum(item.discountRate) * 10).toFixed(1)) + ' 折' }}</span>
            <small>满 {{ formatMoney(item.upgradeAmount) }}</small>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.member {
  padding-bottom: var(--sp-8);
}

.level-card {
  position: relative;
  margin: 0 var(--page-x) var(--sp-4);
  padding: var(--sp-5);
  border-radius: var(--r-xl);
  background: var(--g-member-card);
  border: 1px solid var(--c-brand-a32);
  box-shadow: var(--sh-2), 0 0 30px var(--c-brand-a18);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  gap: var(--sp-4);
}

.level-card__glow {
  position: absolute;
  top: -60px;
  right: -40px;
  width: 180px;
  height: 180px;
  border-radius: 50%;
  background: radial-gradient(circle, var(--c-gold-a35) 0%, var(--c-gold-a00) 70%);
}

.level-card__top {
  position: relative;
}

.level-card__nickname {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}

.level-card__no {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.level-card__badge {
  padding: 3px 12px;
  border-radius: var(--r-full);
  background: var(--g-gold);
  color: var(--c-text-on-gold);
  font-size: var(--fs-xs);
  font-weight: var(--fw-bold);
  letter-spacing: 1px;
}

.level-card__balance {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.level-card__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.level-card__value {
  font-size: 34px;
  font-weight: var(--fw-bold);
  color: var(--c-text-primary);
  letter-spacing: -1px;
}

.level-card__sub {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.level-card__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-2);
}

.level-card__cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.level-card__cell span {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-gold);
}

.level-card__cell i {
  font-size: 10px;
  font-style: normal;
  color: var(--c-text-tertiary);
}

.level-card__upgrade {
  padding: var(--sp-2) var(--sp-3);
  border-radius: var(--r-md);
  background: var(--c-gold-a10);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.member__links {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  padding: 0 var(--page-x);
  margin-bottom: var(--sp-4);
}

.member__link {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  cursor: pointer;
  text-align: left;
}

.member__link-icon {
  width: 34px;
  height: 34px;
  border-radius: var(--r-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.member__link-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.member__link-label {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
}

.member__link-tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.member__levels {
  margin: 0 var(--page-x);
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.level-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: var(--sp-3);
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: var(--c-w-a03);
}

.level-row.is-current {
  border-color: var(--c-gold-a45);
  background: var(--c-gold-soft);
}

.level-row__main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.level-row__name {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
}

.level-row__benefit {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.level-row__right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  font-size: var(--fs-sm);
  color: var(--c-gold);
}

.level-row__right small {
  font-size: 10px;
  color: var(--c-text-tertiary);
}
</style>
