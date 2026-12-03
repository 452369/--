/**
 * 格式化工具：金额 / 日期 / 时长 / 倒计时 / 手机号
 */
import dayjs from 'dayjs'

export type NumLike = number | string | null | undefined

/** 安全转数字 */
export function toNum(value: NumLike, fallback = 0): number {
  if (value === null || value === undefined || value === '') return fallback
  const n = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(n) ? n : fallback
}

/** 金额：128 -> ¥128.00 */
export function formatMoney(value: NumLike, withSymbol = true): string {
  const n = toNum(value)
  const text = n.toFixed(2)
  return withSymbol ? `¥${text}` : text
}

/** 金额（整数显示，用于券面额等）：128.00 -> 128，128.50 -> 128.5 */
export function formatMoneyShort(value: NumLike): string {
  const n = toNum(value)
  return Number.isInteger(n) ? String(n) : n.toFixed(2).replace(/0+$/, '').replace(/\.$/, '')
}

/** 日期时间格式化 */
export function formatDate(value: string | number | Date | null | undefined, template = 'YYYY-MM-DD'): string {
  if (!value) return '--'
  const d = dayjs(value)
  return d.isValid() ? d.format(template) : '--'
}

export function formatDateTime(value: string | number | Date | null | undefined): string {
  return formatDate(value, 'YYYY-MM-DD HH:mm')
}

export function formatTime(value: string | number | Date | null | undefined): string {
  return formatDate(value, 'HH:mm')
}

/** 月日（用于拼局卡片） */
export function formatMonthDay(value: string | number | Date | null | undefined): string {
  return formatDate(value, 'MM-DD')
}

/** 时长：300 -> 5小时；270 -> 4.5小时；90 -> 90分钟 */
export function formatDuration(minutes: NumLike): string {
  const m = toNum(minutes)
  if (m <= 0) return '--'
  if (m < 60) return `${m}分钟`
  const hours = m / 60
  return Number.isInteger(hours) ? `${hours}小时` : `${hours.toFixed(1)}小时`
}

/** 相对时间（中文，不引入 dayjs 插件） */
export function fromNow(value: string | number | Date | null | undefined): string {
  if (!value) return ''
  const target = dayjs(value)
  if (!target.isValid()) return ''
  const diff = Date.now() - target.valueOf()
  const abs = Math.abs(diff)
  const suffix = diff >= 0 ? '前' : '后'
  if (abs < 60_000) return '刚刚'
  if (abs < 3_600_000) return `${Math.floor(abs / 60_000)}分钟${suffix}`
  if (abs < 86_400_000) return `${Math.floor(abs / 3_600_000)}小时${suffix}`
  if (abs < 2_592_000_000) return `${Math.floor(abs / 86_400_000)}天${suffix}`
  return target.format('YYYY-MM-DD')
}

/** 手机号脱敏 */
export function maskPhone(phone?: string | null): string {
  if (!phone) return '--'
  return phone.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2')
}

export interface CountdownParts {
  days: number
  hours: number
  minutes: number
  seconds: number
  /** 是否已结束 */
  ended: boolean
  /** 展示文案：2天03:12:45 / 03:12:45 */
  text: string
}

/** 倒计时拆解（截止时间早于当前 -> ended） */
export function countdownParts(
  target: string | number | Date | null | undefined,
  now: number = Date.now()
): CountdownParts {
  const end = target ? dayjs(target).valueOf() : 0
  const rest = end - now
  if (!end || rest <= 0) {
    return { days: 0, hours: 0, minutes: 0, seconds: 0, ended: true, text: '已结束' }
  }
  const totalSeconds = Math.floor(rest / 1000)
  const days = Math.floor(totalSeconds / 86400)
  const hours = Math.floor((totalSeconds % 86400) / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  const hms = [hours, minutes, seconds].map((v) => String(v).padStart(2, '0')).join(':')
  return { days, hours, minutes, seconds, ended: false, text: days > 0 ? `${days}天 ${hms}` : hms }
}

export interface DayOption {
  /** YYYY-MM-DD */
  date: string
  /** 今天 / 明天 / 后天 / 周三 */
  label: string
  /** MM/DD */
  day: string
}

/** 生成未来 N 天日期选项（选日期用，无需日历组件） */
export function nextDays(count = 7): DayOption[] {
  const base = dayjs()
  const weekMap = ['日', '一', '二', '三', '四', '五', '六']
  return Array.from({ length: count }, (_, index) => {
    const d = base.add(index, 'day')
    const label = index === 0 ? '今天' : index === 1 ? '明天' : index === 2 ? '后天' : `周${weekMap[d.day()]}`
    return { date: d.format('YYYY-MM-DD'), label, day: d.format('MM/DD') }
  })
}

/** 拼局/订单倒计时文案：剩 2小时18分 */
export function remainText(target?: string | number | null, now?: number): string {
  const parts = countdownParts(target ?? null, now)
  if (parts.ended) return '已结束'
  if (parts.days > 0) return `剩 ${parts.days}天${parts.hours}小时`
  if (parts.hours > 0) return `剩 ${parts.hours}小时${parts.minutes}分`
  return `剩 ${parts.minutes}分${parts.seconds}秒`
}

/** 百分比（0-1 -> 62%） */
export function formatPercent(ratio: NumLike, digits = 0): string {
  return `${(toNum(ratio) * 100).toFixed(digits)}%`
}
