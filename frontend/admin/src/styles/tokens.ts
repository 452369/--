/**
 * 设计令牌 · TS 侧（管理端）
 *
 * 与 styles/tokens.css 一一对应，供 ECharts 主题、内联样式等无法使用 CSS 变量的场景引用。
 * 修改主色时必须两处同步。
 */

export const color = {
  bgBase: '#F4F5FA',
  bgElevated: '#FFFFFF',
  bgSunken: '#EEF0F6',
  bgHover: '#F7F8FC',

  brand: '#6D5AE6',
  brandHover: '#8B7BF0',
  brandActive: '#5744C9',
  brandSoft: '#F0EDFF',
  brandBorder: '#D6CFFD',

  siderBg: '#17142E',
  siderText: '#A3A1C5',
  siderTextStrong: '#ECEAFB',

  accent: '#D946EF',
  gold: '#E8B93C',
  success: '#14A76C',
  warning: '#E8890C',
  danger: '#E5484D',
  info: '#2E7CF6',

  textPrimary: '#1D2129',
  textSecondary: '#4E5969',
  textTertiary: '#86909C',

  border: '#E8EAF1',
  borderStrong: '#D5D9E3'
} as const

export const radius = {
  xs: 4,
  sm: 6,
  btn: 8,
  md: 12,
  lg: 16,
  xl: 20,
  tag: 999,
  full: 999
} as const

export const spacing = {
  1: 4,
  2: 8,
  3: 12,
  4: 16,
  5: 20,
  6: 24,
  8: 32,
  10: 40
} as const

export const fontSize = {
  xs: 12,
  sm: 13,
  base: 14,
  md: 16,
  lg: 18,
  xl: 22,
  '2xl': 28,
  '3xl': 34
} as const

export const fontWeight = {
  normal: 400,
  medium: 500,
  semibold: 600,
  bold: 700
} as const

export const duration = {
  fast: 150,
  base: 250,
  slow: 400
} as const

export const easing = {
  out: 'cubic-bezier(0.22, 0.61, 0.36, 1)',
  spring: 'cubic-bezier(0.34, 1.56, 0.64, 1)'
} as const

export const shadow = {
  card: '0 1px 2px rgba(16,24,40,.05)',
  modal: '0 6px 16px rgba(16,24,40,.08)',
  float: '0 14px 36px rgba(16,24,40,.14)'
} as const

/** 图表统一调色板：所有页面共用，禁止各页各画 */
export const chartPalette = [
  color.brand,
  color.accent,
  color.success,
  color.warning,
  color.info,
  color.gold,
  '#9F8FEF',
  '#B8C0CC'
] as const

/** ECharts 通用网格 / 坐标轴配置 */
export const chartAxis = {
  splitLine: { lineStyle: { color: color.border, type: 'dashed' as const } },
  axisLine: { lineStyle: { color: color.border } },
  axisTick: { show: false },
  axisLabel: { color: color.textTertiary, fontSize: 12 }
} as const

export const tokens = {
  color,
  radius,
  spacing,
  fontSize,
  fontWeight,
  duration,
  easing,
  shadow,
  chartPalette,
  chartAxis
} as const

export default tokens
