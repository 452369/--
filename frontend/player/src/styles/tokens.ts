/**
 * 设计令牌 · TS 侧（玩家端）
 *
 * 与 styles/tokens.css 一一对应，供图表、内联样式、Canvas 等无法使用 CSS 变量的场景引用。
 * 修改主色时必须两处同步，禁止只改其一。
 */

export const color = {
  /* 表面 */
  bgBase: '#0B0B12',
  bgElevated: '#16161F',
  bgSunken: '#08080D',
  bgHover: '#1C1C27',

  /* 品牌 */
  brand: '#7C3AED',
  brandHover: '#8B5CF6',
  brandActive: '#6D28D9',
  brandSoft: 'rgba(124, 58, 237, 0.16)',
  magenta: '#D946EF',

  /* 强调 */
  accent: '#D946EF',
  accentSoft: 'rgba(217, 70, 239, 0.16)',

  /* 等级 */
  gold: '#E8B93C',
  silver: '#C7CEDE',
  bronze: '#D08A5A',

  /* 语义 */
  success: '#34D399',
  warning: '#FBBF24',
  danger: '#F87171',
  info: '#60A5FA',

  /* 文本 */
  textPrimary: '#F4F4F8',
  textSecondary: '#A8A8BC',
  textTertiary: '#6E6E85',

  /* 描边 */
  border: 'rgba(255, 255, 255, 0.08)',
  borderStrong: 'rgba(255, 255, 255, 0.16)'
} as const

export const gradient = {
  brand: 'linear-gradient(135deg, #7C3AED 0%, #D946EF 100%)',
  brandSoft: 'linear-gradient(135deg, rgba(124,58,237,.28) 0%, rgba(217,70,239,.08) 100%)',
  gold: 'linear-gradient(135deg, #F6DD94 0%, #C8952A 100%)',
  silver: 'linear-gradient(135deg, #DFE5F2 0%, #97A1B8 100%)',
  bronze: 'linear-gradient(135deg, #E7B189 0%, #A9663A 100%)'
} as const

export const radius = {
  xs: 4,
  sm: 8,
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

/** 字号阶：12 / 13 / 14 / 16 / 18 / 22 / 28（3xl 为价格专用超大字） */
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
  card: '0 2px 8px rgba(0, 0, 0, 0.4)',
  modal: '0 8px 24px rgba(0, 0, 0, 0.5)',
  float: '0 16px 44px rgba(0, 0, 0, 0.6)',
  glowBrand: '0 8px 24px rgba(124, 58, 237, 0.32)'
} as const

/** ECharts / Canvas 调色板（顺序固定，禁止页面各画各的） */
export const chartPalette = [
  color.brand,
  color.magenta,
  color.success,
  color.warning,
  color.info,
  color.gold,
  color.silver,
  color.bronze
] as const

export const tokens = {
  color,
  gradient,
  radius,
  spacing,
  fontSize,
  fontWeight,
  duration,
  easing,
  shadow,
  chartPalette
} as const

export default tokens
