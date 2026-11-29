/**
 * ECharts 统一配色与通用配置片段
 * 色值与 src/styles/tokens.css 的设计令牌一一对应（图表必须使用真实色值，
 * 因此集中在此处维护，业务页面不得再出现颜色字面量）。
 */
export const CHART_COLORS = {
  brand: '#6C5CE7',
  brandHover: '#8577F0',
  brandAreaFrom: 'rgba(108,92,231,.28)',
  brandAreaTo: 'rgba(108,92,231,0)',
  accent: '#FF4D6D',
  gold: '#E8B93C',
  success: '#14A76C',
  warning: '#E8890C',
  danger: '#E5484D',
  info: '#2E7CF6',
  textPrimary: '#1D2129',
  textSecondary: '#4E5969',
  textTertiary: '#86909C',
  axis: '#E5E8EF',
  split: '#EEF1F7',
  panel: '#FFFFFF',
  sunken: '#EEF1F7'
}

/** 分类色板：主色系优先 */
export const CHART_PALETTE = [
  CHART_COLORS.brand,
  CHART_COLORS.info,
  CHART_COLORS.success,
  CHART_COLORS.accent,
  CHART_COLORS.warning,
  CHART_COLORS.gold,
  CHART_COLORS.brandHover,
  CHART_COLORS.textTertiary
]

/** 统一 tooltip 配置 */
export function baseTooltip(extra: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    trigger: 'axis',
    backgroundColor: CHART_COLORS.panel,
    borderColor: CHART_COLORS.axis,
    borderWidth: 1,
    padding: [8, 12],
    textStyle: { color: CHART_COLORS.textPrimary, fontSize: 12 },
    axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(108,92,231,.06)' } },
    ...extra
  }
}

/** 统一 grid 配置 */
export function baseGrid(extra: Record<string, unknown> = {}): Record<string, unknown> {
  return { left: 8, right: 16, top: 28, bottom: 4, containLabel: true, ...extra }
}

/** 统一 legend 配置 */
export function baseLegend(extra: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    top: 0,
    right: 0,
    icon: 'roundRect',
    itemWidth: 8,
    itemHeight: 8,
    itemGap: 16,
    textStyle: { color: CHART_COLORS.textSecondary, fontSize: 12 },
    ...extra
  }
}

/** 类目轴 */
export function categoryAxis(data: (string | number)[], extra: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    type: 'category',
    data,
    boundaryGap: true,
    axisLine: { lineStyle: { color: CHART_COLORS.axis } },
    axisTick: { show: false },
    axisLabel: { color: CHART_COLORS.textTertiary, fontSize: 12 },
    ...extra
  }
}

/** 数值轴 */
export function valueAxis(extra: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    type: 'value',
    // 双 Y 轴默认会对齐刻度，数据量级差异大时 ECharts 会提示刻度不可读，
    // 这里显式关闭：业务上金额轴与数量轴不需要严格对齐
    alignTicks: false,
    splitLine: { lineStyle: { color: CHART_COLORS.split, type: 'dashed' } },
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: CHART_COLORS.textTertiary, fontSize: 12 },
    ...extra
  }
}
