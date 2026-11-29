/**
 * 会员 store：会员信息、等级、储值规则、券包
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { couponApi, memberApi } from '@/api'
import type { MemberCouponVO, MemberLevelVO, MemberVO, RechargeRuleVO } from '@/api/types'
import { toNum } from '@/utils/format'
import { asList, asPage } from '@/utils/normalize'

export const useMemberStore = defineStore('member', () => {
  const info = ref<MemberVO | null>(null)
  const infoLoading = ref(false)
  const levels = ref<MemberLevelVO[]>([])
  const rules = ref<RechargeRuleVO[]>([])
  const coupons = ref<MemberCouponVO[]>([])
  const couponsLoading = ref(false)
  const couponTotal = ref(0)

  /** 总余额 = 本金 + 赠送金 */
  const totalBalance = computed(() => toNum(info.value?.balance) + toNum(info.value?.giftBalance))
  /** 当前等级折扣（8.5 折 -> 0.85） */
  const discountRate = computed(() => {
    const rate = toNum(info.value?.discountRate, 1)
    return rate > 1 ? rate / 10 : rate || 1
  })
  /** 当前等级的升级门槛 */
  const currentLevel = computed(() => levels.value.find((item) => item.id === info.value?.levelId) ?? null)

  async function fetchInfo(): Promise<MemberVO> {
    infoLoading.value = true
    try {
      const data = await memberApi.me()
      info.value = data
      return data
    } finally {
      infoLoading.value = false
    }
  }

  async function fetchLevels(): Promise<MemberLevelVO[]> {
    const data = await memberApi.levels()
    levels.value = asList<MemberLevelVO>(data)
    return levels.value
  }

  async function fetchRules(): Promise<RechargeRuleVO[]> {
    const data = await memberApi.rechargeRules()
    rules.value = asList<RechargeRuleVO>(data).filter((item) => item.status === undefined || item.status === 1)
    return rules.value
  }

  /** 券包（status: UNUSED/USED/EXPIRED） */
  async function fetchCoupons(status = 'UNUSED', page = 1, size = 10): Promise<MemberCouponVO[]> {
    couponsLoading.value = true
    try {
      const data = await couponApi.mine({ status, page, size })
      const paged = asPage<MemberCouponVO>(data)
      coupons.value = paged.records
      couponTotal.value = paged.total
      return coupons.value
    } finally {
      couponsLoading.value = false
    }
  }

  /** 储值（自助接口，仅限本人） */
  async function recharge(payload: { ruleId?: number | null; amount?: number }) {
    await memberApi.recharge(payload)
    await fetchInfo()
  }

  return {
    info,
    infoLoading,
    levels,
    rules,
    coupons,
    couponsLoading,
    couponTotal,
    totalBalance,
    discountRate,
    currentLevel,
    fetchInfo,
    fetchLevels,
    fetchRules,
    fetchCoupons,
    recharge,
  }
})
