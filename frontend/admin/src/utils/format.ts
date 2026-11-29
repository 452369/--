/** 通用格式化工具：金额 / 数字 / 百分比 / 日期 */
import dayjs from 'dayjs'

const moneyFormatter = new Intl.NumberFormat('zh-CN', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2
})

/** 金额：1234.5 -> ¥1,234.50（symbol=false 时只返回数字） */
export function formatMoney(value: unknown, symbol = true): string {
  const n = toNumber(value)
  if (n === null) return symbol ? '¥--' : '--'
  const text = moneyFormatter.format(n)
  return symbol ? `¥${text}` : text
}

/** 千分位数字 */
export function formatNumber(value: unknown, digits = 0): string {
  const n = toNumber(value)
  if (n === null) return '--'
  return new Intl.NumberFormat('zh-CN', {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits
  }).format(n)
}

/** 百分比：85 -> 85.00% */
export function formatPercent(value: unknown, digits = 2): string {
  const n = toNumber(value)
  if (n === null) return '--'
  return `${n.toFixed(digits)}%`
}

/** 安全转数字，非法值返回 null */
export function toNumber(value: unknown): number | null {
  if (value === null || value === undefined || value === '') return null
  const n = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(n) ? n : null
}

export function formatDate(value: unknown, fmt = 'YYYY-MM-DD'): string {
  if (!value) return '--'
  const d = dayjs(value as string)
  return d.isValid() ? d.format(fmt) : '--'
}

export function formatDateTime(value: unknown): string {
  return formatDate(value, 'YYYY-MM-DD HH:mm')
}

export function formatTime(value: unknown): string {
  return formatDate(value, 'HH:mm')
}

/** 日期区间 -> [开始, 结束] ISO 字符串，供后端查询使用 */
export function dateRangeToParams(range: unknown): { startDate?: string; endDate?: string } {
  if (!Array.isArray(range) || range.length !== 2) return {}
  const [start, end] = range as [unknown, unknown]
  return {
    startDate: start ? dayjs(start as string).format('YYYY-MM-DD') : undefined,
    endDate: end ? dayjs(end as string).format('YYYY-MM-DD') : undefined
  }
}

/** 分钟 -> 5小时30分 */
export function formatDuration(minutes: unknown): string {
  const n = toNumber(minutes)
  if (n === null) return '--'
  const h = Math.floor(n / 60)
  const m = n % 60
  if (h <= 0) return `${m}分钟`
  if (m === 0) return `${h}小时`
  return `${h}小时${m}分`
}

/** 相对时间：3分钟前 */
export function fromNow(value: unknown): string {
  if (!value) return '--'
  const d = dayjs(value as string)
  if (!d.isValid()) return '--'
  const diff = Date.now() - d.valueOf()
  const min = Math.floor(diff / 60000)
  if (min < 1) return '刚刚'
  if (min < 60) return `${min}分钟前`
  const hour = Math.floor(min / 60)
  if (hour < 24) return `${hour}小时前`
  const day = Math.floor(hour / 24)
  if (day < 30) return `${day}天前`
  return d.format('YYYY-MM-DD')
}

/** 取中文首字（占位封面用） */
export function firstChar(text: unknown): string {
  const s = String(text ?? '').trim()
  return s ? s.slice(0, 1) : '本'
}
