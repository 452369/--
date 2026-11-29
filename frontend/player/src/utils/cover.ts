/**
 * 封面 / 头像的确定性视觉生成。
 *
 * 两层：
 * 1. 真实封面：优先取 assets/covers 登记表或数据库 cover 字段
 * 2. 排版占位：按题材（category）选主题底纹 + 竖排剧名 + 水印，绝不使用纯色块 + 单个大字
 *
 * 所有结果为纯 CSS / SVG，不依赖任何外部图片服务，离线可用。
 */
import { lookupCover } from '@/assets/covers'

export interface CoverInput {
  id?: number | string | null
  name?: string | null
  category?: string | null
  cover?: string | null
}

/** 题材主题：底纹配色 + 水印词，保证同类剧本视觉同族，避免每本一个随机色 */
export interface CoverTheme {
  /** 主底色（深） */
  from: string
  /** 次底色（更深） */
  to: string
  /** 主题强调色（角标 / 竖线 / 水印） */
  accent: string
  /** 底纹类型 */
  pattern: 'rings' | 'slashes' | 'grid' | 'dust'
  /** 竖排水印英文 */
  watermark: string
}

const THEMES: Record<string, CoverTheme> = {
  EMOTION: { from: '#4c1d95', to: '#1a0b2e', accent: '#e879f9', pattern: 'rings', watermark: 'EMOTION' },
  HORROR: { from: '#450a0a', to: '#140608', accent: '#f87171', pattern: 'slashes', watermark: 'HORROR' },
  REASONING: { from: '#1e1b4b', to: '#0a0a1f', accent: '#818cf8', pattern: 'grid', watermark: 'REASONING' },
  JOYFUL: { from: '#78350f', to: '#1c1006', accent: '#fbbf24', pattern: 'rings', watermark: 'JOYFUL' },
  HEALING: { from: '#134e4a', to: '#06140f', accent: '#5eead4', pattern: 'dust', watermark: 'HEALING' },
  MECHANISM: { from: '#164e63', to: '#06131a', accent: '#67e8f9', pattern: 'grid', watermark: 'MECHANISM' },
  HISTORY: { from: '#422006', to: '#170d04', accent: '#fcd34d', pattern: 'slashes', watermark: 'HISTORY' }
}

const FALLBACK_THEME: CoverTheme = {
  from: '#3b1d6e',
  to: '#150c25',
  accent: '#c4b5fd',
  pattern: 'rings',
  watermark: 'SCRIPT'
}

/**
 * 稳定哈希（FNV-1a）。
 * 早期用 h*31+code，对 "21"/"22" 这类连续 ID 只差 1，取模后大量落到同一档，
 * 表现为「一排头像长得一模一样」。FNV-1a 的雪崩性更好，能有效打散相邻种子。
 */
function hash(text: string): number {
  let h = 2166136261
  for (let i = 0; i < text.length; i += 1) {
    h ^= text.charCodeAt(i)
    h = Math.imul(h, 16777619)
  }
  return Math.abs(h)
}

/** 题材 -> 主题 */
export function coverTheme(category?: string | null): CoverTheme {
  if (!category) return FALLBACK_THEME
  return THEMES[category.toUpperCase()] ?? FALLBACK_THEME
}

/**
 * 解析最终封面地址：数据库字段 > 资源登记表 > null（走排版占位）
 */
export function resolveCover(input: CoverInput): string | null {
  if (input.cover && input.cover.trim()) return input.cover.trim()
  return lookupCover(input.id, input.name)
}

/** 竖排封面标题：去掉书名号、限制字数，避免长剧名撑破封面 */
export function coverTitle(name?: string | null): string {
  if (!name) return '未命名'
  return name.replace(/[《》【】\[\]()（）]/g, '').trim().slice(0, 8)
}

/** 取封面首字（真实封面加载失败时的兜底） */
export function coverInitial(name?: string | null): string {
  if (!name) return '谜'
  const cleaned = name.replace(/[《》【】\[\]()（）\s·—\-]/g, '')
  return cleaned.slice(0, 1) || '谜'
}

/** 兼容旧调用：返回主题渐变（不再是随机六选一） */
export function coverGradient(name?: string | null, category?: string | null): string {
  const theme = themeOf(name, category)
  return `linear-gradient(158deg, ${theme.from} 0%, ${theme.to} 100%)`
}

function themeOf(name?: string | null, category?: string | null): CoverTheme {
  if (category) return coverTheme(category)
  // 无题材时按剧名哈希在品牌色系内微调，保持同族
  const theme = FALLBACK_THEME
  const shift = hash(name ?? '剧本') % 3
  const froms = ['#3b1d6e', '#4a1d5e', '#2f1d6e']
  return { ...theme, from: froms[shift] }
}

/** 头像背景渐变（成员/DM/用户） */
const AVATAR_BG = [
  'linear-gradient(140deg, #7c3aed 0%, #4c1d95 100%)',
  'linear-gradient(140deg, #d946ef 0%, #86198f 100%)',
  'linear-gradient(140deg, #0ea5e9 0%, #0c4a6e 100%)',
  'linear-gradient(140deg, #10b981 0%, #065f46 100%)',
  'linear-gradient(140deg, #f59e0b 0%, #78350f 100%)',
  'linear-gradient(140deg, #f43f5e 0%, #881337 100%)'
]

export function avatarGradient(seed?: string | number | null): string {
  return AVATAR_BG[hash(String(seed ?? 'user')) % AVATAR_BG.length]
}

/** 头像首字（真实插画头像加载失败时的兜底） */
export function avatarInitial(name?: string | null): string {
  if (!name) return '客'
  return name.replace(/\s/g, '').slice(0, 1) || '客'
}

/* ==================== 确定性插画头像 ==================== */

export interface AvatarSpec {
  /** 背景色 */
  bg: string
  /** 肤色 */
  skin: string
  /** 发色 */
  hair: string
  /** 发型：0 短发 1 中分 2 丸子头 3 帽衫帽 */
  hairStyle: 0 | 1 | 2 | 3
  /** 衣服色 */
  cloth: string
  /** 是否戴眼镜 */
  glasses: boolean
  /** 表情：0 微笑 1 平静 2 大笑 */
  mouth: 0 | 1 | 2
}

const SKINS = ['#f2c9a0', '#e8b48c', '#d99a72', '#c07f56', '#f7d7b5']
const HAIRS = ['#1f1320', '#2b1b12', '#3f2a1d', '#5b3a29', '#241a2e']
const CLOTHS = ['#7c3aed', '#2563eb', '#0f766e', '#b45309', '#be185d', '#334155']
const BGS = ['#3b2a63', '#5c2340', '#1f3a5c', '#1c4a41', '#5a3b18', '#3a2350', '#2a3550', '#4a2a35']

/**
 * 根据种子生成稳定的人像参数：同一用户永远得到同一张脸。
 * 组合维度足够大（背景 6 × 肤色 5 × 发色 5 × 发型 4 × 衣服 6 × 眼镜 2 × 表情 3 = 21600 张），
 * 且全部为几何插画风，比纯色字母头像更接近真实产品。
 */
export function avatarSpec(seed?: string | number | null): AvatarSpec {
  const h = hash(String(seed ?? 'user'))
  return {
    bg: BGS[h % BGS.length],
    skin: SKINS[(h >> 3) % SKINS.length],
    hair: HAIRS[(h >> 6) % HAIRS.length],
    hairStyle: ((((h >> 9) % 4) as 0 | 1 | 2 | 3)),
    cloth: CLOTHS[(h >> 12) % CLOTHS.length],
    glasses: ((h >> 15) % 2) === 0,
    mouth: ((((h >> 17) % 3) as 0 | 1 | 2))
  }
}
