/**
 * 剧本封面资源配置（script.covers）
 *
 * 目的：把「封面从哪来」和「封面怎么画」彻底解耦。
 * - 有真实封面图时：把图片放进本目录，在 SCRIPT_COVERS 里登记一行即可，组件代码零改动。
 * - 没有图片时：自动回落到 ScriptCover 的排版占位封面（主题底纹 + 竖排剧名 + 题材角标）。
 *
 * 登记优先级：数据库 cover 字段 > 本表按 id > 本表按剧名 > 排版占位
 *
 * ⚠ 当前线上数据的封面走的是后端静态资源 `/api/v1/files/covers/{id}.jpg`
 *   （文件在 backend/uploads/covers/），两端共用同一份，不再放进 public 目录。
 *   本表用于「想用打包进前端的图片」这种场景，例如需要 CDN 或版本化资源时。
 *
 * 用法示例（放好文件后取消注释）：
 *   import guMuYin from './gumuyin.jpg'
 *   export const SCRIPT_COVERS = {
 *     2: guMuYin,
 *     '古木吟': guMuYin
 *   }
 */

/** 剧本 ID 或剧名 -> 图片 URL / import 资源 */
export const SCRIPT_COVERS: Record<string | number, string> = {
  // TODO: 如需前端打包封面，在此登记，例如 2: '/covers/gumuyin.jpg'
}

/** 按 id / 剧名解析封面，未登记返回 null（由组件走排版占位） */
export function lookupCover(id?: number | string | null, name?: string | null): string | null {
  if (id !== null && id !== undefined && SCRIPT_COVERS[id]) return SCRIPT_COVERS[id]
  if (name && SCRIPT_COVERS[name]) return SCRIPT_COVERS[name]
  return null
}

export default SCRIPT_COVERS
