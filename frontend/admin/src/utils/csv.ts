/**
 * 前端 CSV 导出：Blob 下载，带 UTF-8 BOM（Excel 打开不乱码）
 */
export interface CsvColumn {
  title: string
  dataIndex?: string | string[]
  /** 自定义取值（优先级高于 dataIndex） */
  renderText?: (record: Record<string, unknown>) => string
}

function pick(record: Record<string, unknown>, path?: string | string[]): unknown {
  if (!path) return ''
  if (Array.isArray(path)) {
    let cur: unknown = record
    for (const key of path) {
      if (cur === null || cur === undefined || typeof cur !== 'object') return ''
      cur = (cur as Record<string, unknown>)[key]
    }
    return cur
  }
  return record[path]
}

function escapeCell(value: unknown): string {
  if (value === null || value === undefined) return ''
  let text = typeof value === 'object' ? JSON.stringify(value) : String(value)
  // 防止 Excel 公式注入
  if (/^[=+\-@]/.test(text)) text = `'${text}`
  return `"${text.replace(/"/g, '""')}"`
}

export function buildCsv(columns: CsvColumn[], rows: Record<string, unknown>[]): string {
  const header = columns.map((c) => escapeCell(c.title)).join(',')
  const body = rows.map((row) =>
    columns
      .map((c) => escapeCell(c.renderText ? c.renderText(row) : pick(row, c.dataIndex)))
      .join(',')
  )
  return [header, ...body].join('\r\n')
}

/** 触发浏览器下载 */
export function exportCsv(
  fileName: string,
  columns: CsvColumn[],
  rows: Record<string, unknown>[]
): void {
  const csv = buildCsv(columns, rows)
  const blob = new Blob([`\ufeff${csv}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName.endsWith('.csv') ? fileName : `${fileName}.csv`
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}
