/**
 * ECharts 统一主题
 *
 * 目的：全站图表共用一套色板与坐标轴规范，禁止每个页面各配各的颜色。
 * 使用方式：
 *   import { ECHARTS_THEME_NAME, registerEchartsTheme } from '@/styles/echarts-theme'
 *   registerEchartsTheme()                       // 应用启动时注册一次
 *   echarts.init(el, ECHARTS_THEME_NAME)         // 初始化时指定主题
 *
 * 页面里的 option 只需描述「数据与图表类型」，样式默认由主题提供。
 */
import * as echarts from 'echarts'
import { chartPalette, color, fontSize } from './tokens'

export const ECHARTS_THEME_NAME = 'jubensha'

const FONT_FAMILY = '-apple-system, "Segoe UI", "Microsoft YaHei", system-ui, sans-serif'

export const echartsTheme = {
  color: [...chartPalette],
  backgroundColor: 'transparent',

  textStyle: {
    fontFamily: FONT_FAMILY,
    fontSize: fontSize.xs,
    color: color.textSecondary
  },

  title: {
    textStyle: { color: color.textPrimary, fontWeight: 600, fontSize: fontSize.md },
    subtextStyle: { color: color.textTertiary, fontSize: fontSize.xs }
  },

  legend: {
    textStyle: { color: color.textSecondary, fontSize: fontSize.xs },
    icon: 'roundRect',
    itemWidth: 10,
    itemHeight: 10,
    itemGap: 16
  },

  tooltip: {
    backgroundColor: 'rgba(255, 255, 255, 0.98)',
    borderColor: color.border,
    borderWidth: 1,
    padding: [8, 12],
    textStyle: { color: color.textPrimary, fontSize: fontSize.xs },
    extraCssText: 'box-shadow: 0 6px 16px rgba(16,24,40,.08); border-radius: 8px;',
    axisPointer: {
      type: 'line',
      lineStyle: { color: color.borderStrong, type: 'dashed' },
      crossStyle: { color: color.borderStrong }
    }
  },

  grid: {
    left: 8,
    right: 16,
    top: 24,
    bottom: 4,
    containLabel: true
  },

  categoryAxis: {
    axisLine: { lineStyle: { color: color.border } },
    axisTick: { show: false },
    axisLabel: { color: color.textTertiary, fontSize: fontSize.xs, margin: 10 },
    splitLine: { show: false }
  },

  valueAxis: {
    // 双 Y 轴（金额 / 数量）量级差异大时，ECharts 默认对齐刻度会提示「ticks may be not readable」，
    // 业务上两轴不需要严格对齐，这里在主题层统一关闭
    alignTicks: false,
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: color.textTertiary, fontSize: fontSize.xs },
    splitLine: { lineStyle: { color: color.border, type: 'dashed' } }
  },

  line: {
    smooth: true,
    symbol: 'circle',
    symbolSize: 5,
    showSymbol: false,
    lineStyle: { width: 2 },
    itemStyle: { borderWidth: 2, borderColor: '#fff' }
  },

  bar: {
    barMaxWidth: 28,
    itemStyle: { borderRadius: [4, 4, 0, 0] }
  },

  pie: {
    itemStyle: { borderColor: '#fff', borderWidth: 2 },
    label: { color: color.textSecondary, fontSize: fontSize.xs },
    labelLine: { lineStyle: { color: color.borderStrong } }
  }
}

let registered = false

/** 注册主题（重复调用安全） */
export function registerEchartsTheme(): void {
  if (registered) return
  echarts.registerTheme(ECHARTS_THEME_NAME, echartsTheme)
  registered = true
}

export default echartsTheme
