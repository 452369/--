/**
 * 拼局 store：详情、可用时段、我的拼局、报名/退出
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { groupApi } from '@/api'
import type { GroupCreateParams, GroupQuery, GroupSlotVO, GroupVO } from '@/api/types'
import { asList } from '@/utils/normalize'

export const useGroupStore = defineStore('group', () => {
  const detail = ref<GroupVO | null>(null)
  const detailLoading = ref(false)
  const slots = ref<GroupSlotVO[]>([])
  const slotsLoading = ref(false)
  const myGroups = ref<GroupVO[]>([])
  /** 已报名过的拼局 id（本地即时反馈，服务端为准） */
  const joinedIds = ref<number[]>([])
  const submitting = ref(false)

  /** 拼局详情 */
  async function fetchDetail(id: number | string): Promise<GroupVO> {
    detailLoading.value = true
    try {
      const data = await groupApi.detail(id)
      detail.value = data
      // 以服务端实时结果为准同步本地标记：超时被踢/已退出时 joined=false，要清掉本地缓存，
      // 否则详情页会一直显示「退出拼局」（本地缓存永不自动清除）。
      if (data?.joined || data?.joinedFlag) markJoined(data.id)
      else joinedIds.value = joinedIds.value.filter((item) => item !== Number(data?.id ?? id))
      return data
    } finally {
      detailLoading.value = false
    }
  }

  /** 可用时段（按剧本时长与已有拼局计算） */
  async function fetchSlots(scriptId: number | string, date: string): Promise<GroupSlotVO[]> {
    slotsLoading.value = true
    try {
      const data = await groupApi.slots({ scriptId, date })
      slots.value = asList<GroupSlotVO>(data)
      return slots.value
    } finally {
      slotsLoading.value = false
    }
  }

  /** 我的拼局 */
  async function fetchMine(params: GroupQuery = { page: 1, size: 20, mine: true }): Promise<GroupVO[]> {
    const data = await groupApi.page({ ...params, mine: true })
    myGroups.value = data?.records ?? asList<GroupVO>(data)
    return myGroups.value
  }

  /** 发起拼局 */
  async function createGroup(payload: GroupCreateParams): Promise<GroupVO> {
    submitting.value = true
    try {
      return await groupApi.create(payload)
    } finally {
      submitting.value = false
    }
  }

  function markJoined(id: number): void {
    if (!joinedIds.value.includes(id)) joinedIds.value = [...joinedIds.value, id]
  }

  /** 取消订单/退款成功后移除本地「已加入」标记（与服务端状态对齐） */
  function unmarkJoined(id: number | string): void {
    joinedIds.value = joinedIds.value.filter((item) => item !== Number(id))
  }

  /**
   * 用服务端列表的实时 joined 值批量校准本地缓存：
   * 报名后取消订单/退款，本地缓存不会自动失效，需以服务端为准清理，
   * 否则首页/列表会一直显示「已加入」。
   */
  function syncJoinedFromList(list: Array<{ id: number; joined?: boolean }>): void {
    list.forEach((item) => {
      const id = Number(item.id)
      if (!id || Number.isNaN(id)) return
      if (item.joined) {
        if (!joinedIds.value.includes(id)) joinedIds.value = [...joinedIds.value, id]
      } else {
        joinedIds.value = joinedIds.value.filter((item2) => item2 !== id)
      }
    })
  }

  function isJoined(id?: number | string): boolean {
    if (id === undefined || id === null) return false
    return joinedIds.value.includes(Number(id))
  }

  /** 报名 */
  async function join(id: number | string): Promise<GroupVO> {
    const data = await groupApi.join(id)
    markJoined(Number(id))
    if (detail.value && Number(detail.value.id) === Number(id)) {
      detail.value = { ...detail.value, ...data, currentPlayers: data?.currentPlayers ?? (detail.value.currentPlayers ?? 0) + 1 }
    }
    return data
  }

  /** 退出 */
  async function quit(id: number | string): Promise<void> {
    await groupApi.quit(id)
    joinedIds.value = joinedIds.value.filter((item) => item !== Number(id))
  }

  /** 取消/解散 */
  async function cancel(id: number | string, reason?: string): Promise<void> {
    await groupApi.cancel(id, reason)
  }

  /** 锁局 */
  async function lock(id: number | string): Promise<void> {
    await groupApi.lock(id)
  }

  /** 转整车 */
  async function fullCar(id: number | string): Promise<void> {
    await groupApi.fullCar(id)
  }

  return {
    detail,
    detailLoading,
    slots,
    slotsLoading,
    myGroups,
    joinedIds,
    submitting,
    fetchDetail,
    fetchSlots,
    fetchMine,
    createGroup,
    join,
    quit,
    cancel,
    lock,
    fullCar,
    isJoined,
    markJoined,
    unmarkJoined,
    syncJoinedFromList,
  }
})
