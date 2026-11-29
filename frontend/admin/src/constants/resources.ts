/**
 * 门店基础资源（营业时段 / 房间）
 *
 * 数据来源：GET /api/v1/sessions/time-slots、GET /api/v1/sessions/rooms。
 * 下面的数组只是**首屏兜底值**：进入任意受保护路由前，路由守卫会调用 loadResources()
 * 用真实数据原地替换；数组用 reactive 包装，替换后引用它的模板与计算属性会自动刷新。
 */
import { reactive } from 'vue'
import dayjs from 'dayjs'
import { get } from '@/api/request'

export interface TimeSlotOption {
  id: number
  code: string
  name: string
  start: string
  end: string
  crossDay: boolean
}

export interface RoomOption {
  id: number
  name: string
  capacity: number
}

export const TIME_SLOTS = reactive<TimeSlotOption[]>([
  { id: 1, code: 'AFTERNOON', name: '下午场', start: '14:00', end: '18:00', crossDay: false },
  { id: 2, code: 'EVENING', name: '晚场', start: '19:00', end: '23:00', crossDay: false },
  { id: 3, code: 'MIDNIGHT', name: '午夜场', start: '23:30', end: '03:30', crossDay: true }
])

export const ROOMS = reactive<RoomOption[]>([
  { id: 1, name: '民国公馆', capacity: 8 },
  { id: 2, name: '推理密室', capacity: 6 },
  { id: 3, name: '恐怖地下室', capacity: 6 },
  { id: 4, name: '欢乐派对房', capacity: 10 },
  { id: 5, name: 'VIP 包厢', capacity: 12 }
])

export function findSlot(id?: number | null): TimeSlotOption | undefined {
  if (!id) return undefined
  return TIME_SLOTS.find((slot) => slot.id === Number(id))
}

export function slotName(id?: number | null): string {
  return findSlot(id)?.name ?? (id ? `时段 #${id}` : '未指定时段')
}

export function slotRange(id?: number | null): string {
  const slot = findSlot(id)
  return slot ? `${slot.start}-${slot.end}` : '--'
}

export function roomName(id?: number | null): string {
  if (!id) return '待分配'
  return ROOMS.find((room) => room.id === Number(id))?.name ?? `房间 #${id}`
}

/** 按日期 + 时段推导开始时间（yyyy-MM-dd HH:mm:ss） */
export function buildStartTime(date: string | undefined, slotId?: number | null): string {
  const slot = findSlot(slotId)
  if (!date || !slot) return ''
  return `${dayjs(date).format('YYYY-MM-DD')} ${slot.start}:00`
}

/** 按日期 + 时段推导结束时间，跨天时段自动 +1 天 */
/** 后端返回的房间结构（GET /sessions/rooms） */
interface RoomApiVO {
  id: number
  name: string
  capacity?: number
}

/** 后端返回的时段结构（GET /sessions/time-slots） */
interface TimeSlotApiVO {
  id: number
  code: string
  name: string
  startTime?: string
  endTime?: string
  crossDay?: number
}

let resourcesLoaded = false
let resourcesLoading: Promise<void> | null = null

/**
 * 拉取门店基础资源（房间 / 营业时段）并原地替换兜底数组。
 * 失败时静默保留兜底值，不影响页面可用性。
 */
export function loadResources(force = false): Promise<void> {
  if (resourcesLoaded && !force) return Promise.resolve()
  if (resourcesLoading) return resourcesLoading
  resourcesLoading = Promise.all([
    get<RoomApiVO[]>('/sessions/rooms').catch(() => null),
    get<TimeSlotApiVO[]>('/sessions/time-slots').catch(() => null)
  ])
    .then(([rooms, slots]) => {
      if (Array.isArray(rooms) && rooms.length) {
        ROOMS.splice(
          0,
          ROOMS.length,
          ...rooms.map((r) => ({ id: Number(r.id), name: r.name, capacity: Number(r.capacity ?? 0) }))
        )
      }
      if (Array.isArray(slots) && slots.length) {
        TIME_SLOTS.splice(
          0,
          TIME_SLOTS.length,
          ...slots.map((s) => ({
            id: Number(s.id),
            code: s.code,
            name: s.name,
            start: String(s.startTime ?? '').slice(0, 5),
            end: String(s.endTime ?? '').slice(0, 5),
            crossDay: Number(s.crossDay ?? 0) === 1
          }))
        )
      }
      resourcesLoaded = true
    })
    .finally(() => {
      resourcesLoading = null
    })
  return resourcesLoading
}

export function buildEndTime(date: string | undefined, slotId?: number | null): string {
  const slot = findSlot(slotId)
  if (!date || !slot) return ''
  const base = dayjs(date).format('YYYY-MM-DD')
  return slot.crossDay
    ? `${dayjs(base).add(1, 'day').format('YYYY-MM-DD')} ${slot.end}:00`
    : `${base} ${slot.end}:00`
}
