/** 剧本库（docs/03 §3.3） */
import { get } from '../http'
import type { OptionVO, PageResult, ScriptDetailVO, ScriptDictVO, ScriptQuery, ScriptVO } from '../types'

export const scriptApi = {
  /** 剧本分页筛选（公开） */
  page: (params: ScriptQuery) => get<PageResult<ScriptVO>>('/scripts', params),
  /** 剧本详情（含近 5 条评价摘要） */
  detail: (id: number | string) => get<ScriptDetailVO>(`/scripts/${id}`),
  /** 首页推荐（热销 + 高分） */
  recommend: (params?: { size?: number }) => get<ScriptVO[] | PageResult<ScriptVO>>('/scripts/recommend', params ?? { size: 6 }),
  /** 题材/难度/状态字典 */
  dict: () => get<ScriptDictVO>('/scripts/dict'),
  /** 状态/损坏维修记录 */
  records: (id: number | string) => get<ScriptDetailVO['records']>(`/scripts/${id}/records`),
}

/** 字典兜底：后端未返回字典时使用（与 seed 数据一致） */
export const SCRIPT_DICT_FALLBACK: Required<Pick<ScriptDictVO, 'categories' | 'difficulties' | 'statuses'>> = {
  categories: [
    { label: '情感', value: 'EMOTION' },
    { label: '恐怖', value: 'HORROR' },
    { label: '推理', value: 'REASONING' },
    { label: '欢乐', value: 'JOYFUL' },
    { label: '治愈', value: 'HEALING' },
    { label: '机制', value: 'MECHANISM' },
    { label: '历史', value: 'HISTORY' },
  ] as OptionVO[],
  difficulties: [
    { label: '新手', value: 1 },
    { label: '入门', value: 2 },
    { label: '进阶', value: 3 },
    { label: '硬核', value: 4 },
    { label: '地狱', value: 5 },
  ] as OptionVO[],
  statuses: [
    { label: '已上架', value: 'ON_SHELF' },
    { label: '维护中', value: 'MAINTAINING' },
    { label: '已下架', value: 'OFF_SHELF' },
  ] as OptionVO[],
}
