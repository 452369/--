/** DM（docs/03 §3.7，玩家端只读） */
import { get } from '../http'
import type { DmVO, PageQuery, PageResult } from '../types'

export const dmApi = {
  page: (params: PageQuery & { level?: string; genre?: string; workStatus?: string }) =>
    get<PageResult<DmVO>>('/dms', params),
  detail: (id: number | string) => get<DmVO>(`/dms/${id}`),
}
