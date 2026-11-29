/** 公共组件共享类型 */
export interface SearchField {
  field: string
  label: string
  type?: 'input' | 'select' | 'date' | 'dateRange' | 'number' | 'switch'
  placeholder?: string
  options?: { label: string; value: string | number }[]
  /** 栅格宽度（24 栅格制），默认按 cols 平均分配 */
  span?: number
  allowClear?: boolean
  showSearch?: boolean
  min?: number
  max?: number
}
