/**
 * 头像确定性生成（管理端）
 * 与玩家端 tools 一致的算法：同一 seed 永远得到同一张脸，全部本地渲染，不依赖外部图床。
 */

/** FNV-1a：相邻种子也能落到不同档，避免一排头像长得一样 */
function hash(text: string): number {
  let h = 2166136261
  for (let i = 0; i < text.length; i += 1) {
    h ^= text.charCodeAt(i)
    h = Math.imul(h, 16777619)
  }
  return Math.abs(h)
}

export interface AvatarSpec {
  bg: string
  skin: string
  hair: string
  hairStyle: 0 | 1 | 2 | 3
  cloth: string
  glasses: boolean
  mouth: 0 | 1 | 2
}

const SKINS = ['#f2c9a0', '#e8b48c', '#d99a72', '#c07f56', '#f7d7b5']
const HAIRS = ['#1f1320', '#2b1b12', '#3f2a1d', '#5b3a29', '#241a2e']
const CLOTHS = ['#6d5ae6', '#2563eb', '#0f766e', '#b45309', '#be185d', '#475569']
const BGS = ['#e9e5ff', '#e6eefc', '#e4f4ee', '#fdf0e6', '#fce8f3', '#eef1f7', '#f0e8ff', '#e2f1f7']

export function avatarSpec(seed?: string | number | null): AvatarSpec {
  const h = hash(String(seed ?? 'user'))
  return {
    bg: BGS[h % BGS.length],
    skin: SKINS[(h >> 3) % SKINS.length],
    hair: HAIRS[(h >> 6) % HAIRS.length],
    hairStyle: ((h >> 9) % 4) as 0 | 1 | 2 | 3,
    cloth: CLOTHS[(h >> 12) % CLOTHS.length],
    glasses: (h >> 15) % 2 === 0,
    mouth: ((h >> 17) % 3) as 0 | 1 | 2
  }
}

export function avatarInitial(name?: string | null): string {
  if (!name) return '客'
  return name.replace(/\s/g, '').slice(0, 1) || '客'
}
