/**
 * 业务字典：枚举 -> 中文文案 + 语义色（语义色板见 docs/04 §1.1）
 * 状态标签统一使用 tone，不在业务组件中硬编码颜色。
 */
export type Tone = 'brand' | 'accent' | 'gold' | 'success' | 'warning' | 'danger' | 'info' | 'tertiary'

export interface DictItem {
  label: string
  tone: Tone
}

export type Dict = Record<string, DictItem>

/** 剧本题材 */
export const SCRIPT_CATEGORY: Dict = {
  EMOTION: { label: '情感', tone: 'accent' },
  HORROR: { label: '恐怖', tone: 'danger' },
  REASONING: { label: '推理', tone: 'info' },
  JOYFUL: { label: '欢乐', tone: 'warning' },
  HEALING: { label: '治愈', tone: 'success' },
  MECHANISM: { label: '机制', tone: 'brand' },
  HISTORY: { label: '历史', tone: 'gold' },
}

/** 难度 1-5 */
export const DIFFICULTY: Dict = {
  '1': { label: '新手', tone: 'success' },
  '2': { label: '入门', tone: 'info' },
  '3': { label: '进阶', tone: 'brand' },
  '4': { label: '硬核', tone: 'warning' },
  '5': { label: '地狱', tone: 'danger' },
}

/** 剧本状态 */
export const SCRIPT_STATUS: Dict = {
  DRAFT: { label: '草稿', tone: 'tertiary' },
  OFF_SHELF: { label: '已下架', tone: 'tertiary' },
  ON_SHELF: { label: '已上架', tone: 'success' },
  MAINTAINING: { label: '维护中', tone: 'warning' },
}

/** 拼局状态：待成团=warning 已成团=info 待支付=accent 已锁定=brand 已完成=success 已取消/已解散=tertiary */
export const GROUP_STATUS: Dict = {
  WAITING_FORMING: { label: '待成团', tone: 'warning' },
  FORMING: { label: '待成团', tone: 'warning' },
  FORMED: { label: '已成团', tone: 'info' },
  PENDING_PAY: { label: '待支付', tone: 'accent' },
  LOCKED: { label: '已锁定', tone: 'brand' },
  CANCELLED: { label: '已取消', tone: 'tertiary' },
  DISSOLVED: { label: '已解散', tone: 'tertiary' },
  COMPLETED: { label: '已完成', tone: 'success' },
}

/** 订单状态 */
export const ORDER_STATUS: Dict = {
  PENDING_PAY: { label: '待支付', tone: 'accent' },
  PAID: { label: '已支付', tone: 'info' },
  REFUNDING: { label: '退款中', tone: 'warning' },
  CANCELLED: { label: '已取消', tone: 'tertiary' },
  REFUNDED: { label: '已退款', tone: 'warning' },
  COMPLETED: { label: '已完成', tone: 'success' },
}

/** 订单类型 */
export const ORDER_TYPE: Dict = {
  GROUP: { label: '拼局', tone: 'brand' },
  FULL_CAR: { label: '整车', tone: 'gold' },
  WALK_IN: { label: '散客', tone: 'info' },
}

/** 支付方式 */
export const PAY_TYPE: Dict = {
  BALANCE: { label: '余额支付', tone: 'brand' },
  WECHAT: { label: '微信支付', tone: 'success' },
  ALIPAY: { label: '支付宝', tone: 'info' },
  CASH: { label: '到店现金', tone: 'warning' },
  MOCK: { label: '模拟支付', tone: 'tertiary' },
}

/** 会员券状态 */
export const COUPON_STATUS: Dict = {
  UNUSED: { label: '未使用', tone: 'brand' },
  USED: { label: '已使用', tone: 'tertiary' },
  EXPIRED: { label: '已过期', tone: 'tertiary' },
  FROZEN: { label: '已冻结', tone: 'warning' },
}

/** 券类型 */
export const COUPON_TYPE: Dict = {
  FULL_REDUCE: { label: '满减券', tone: 'brand' },
  NEW_CUSTOMER: { label: '新客券', tone: 'accent' },
  DISCOUNT: { label: '折扣券', tone: 'gold' },
  CASH: { label: '代金券', tone: 'info' },
}

/** 拼车帖状态 */
export const CARPOOL_STATUS: Dict = {
  RECRUITING: { label: '招募中', tone: 'warning' },
  FULL: { label: '已满员', tone: 'info' },
  CLOSED: { label: '已关闭', tone: 'tertiary' },
  CANCELLED: { label: '已取消', tone: 'tertiary' },
}

/** 评价状态 */
export const REVIEW_STATUS: Dict = {
  PENDING: { label: '审核中', tone: 'warning' },
  APPROVED: { label: '已通过', tone: 'success' },
  REJECTED: { label: '未通过', tone: 'danger' },
}

/** DM 等级 */
export const DM_LEVEL: Dict = {
  JUNIOR: { label: '初级', tone: 'tertiary' },
  SENIOR: { label: '中级', tone: 'info' },
  EXPERT: { label: '高级', tone: 'brand' },
  MASTER: { label: '金牌', tone: 'gold' },
}

/** DM 工作状态 */
export const DM_WORK_STATUS: Dict = {
  ON_DUTY: { label: '在岗', tone: 'success' },
  OFF_DUTY: { label: '休息', tone: 'tertiary' },
  LEAVE: { label: '请假', tone: 'warning' },
}

/** 会员状态 */
export const MEMBER_STATUS: Dict = {
  '0': { label: '已冻结', tone: 'danger' },
  '1': { label: '正常', tone: 'success' },
}

/** 储值/积分流水类型 */
export const BALANCE_FLOW_TYPE: Dict = {
  RECHARGE: { label: '储值', tone: 'success' },
  GIFT: { label: '赠送', tone: 'gold' },
  CONSUME: { label: '消费', tone: 'accent' },
  REFUND: { label: '退款', tone: 'info' },
  ADJUST: { label: '调整', tone: 'warning' },
  TRANSFER: { label: '转账', tone: 'brand' },
}

export const POINTS_FLOW_TYPE: Dict = {
  EARN: { label: '获得', tone: 'success' },
  USE: { label: '使用', tone: 'accent' },
  EXPIRE: { label: '过期', tone: 'tertiary' },
  REFUND: { label: '退回', tone: 'info' },
  ADJUST: { label: '调整', tone: 'warning' },
}

/** 站内消息类型 */
export const MSG_TYPE: Dict = {
  GROUP_FORMED: { label: '拼局成团', tone: 'success' },
  GROUP_JOIN: { label: '有人报名', tone: 'brand' },
  GROUP_MEMBER_DROP: { label: '成员掉队', tone: 'warning' },
  GROUP_PAY_REMIND: { label: '待支付提醒', tone: 'gold' },
  GROUP_DISSOLVED: { label: '拼局解散', tone: 'danger' },
  ORDER_PAID: { label: '订单支付', tone: 'brand' },
  SESSION_REMIND: { label: '开场提醒', tone: 'warning' },
  COUPON_EXPIRE: { label: '券将过期', tone: 'gold' },
  SYSTEM: { label: '系统通知', tone: 'info' },
}

/** 时段名称 */
export const TIME_SLOT: Dict = {
  MORNING: { label: '上午场', tone: 'info' },
  AFTERNOON: { label: '下午场', tone: 'brand' },
  EVENING: { label: '晚场', tone: 'accent' },
  NIGHT: { label: '午夜场', tone: 'danger' },
}

const FALLBACK: DictItem = { label: '未知', tone: 'tertiary' }

/** 取字典项（容错：未知 key 返回兜底项） */
export function dictItem(dict: Dict, key?: string | number | null, fallback: Partial<DictItem> = {}): DictItem {
  if (key === null || key === undefined) return { ...FALLBACK, ...fallback }
  const hit = dict[String(key)]
  return hit ? { ...hit, ...fallback } : { ...FALLBACK, label: String(key), ...fallback }
}

/** 取字典文案 */
export function dictLabel(dict: Dict, key?: string | number | null): string {
  return dictItem(dict, key).label
}
