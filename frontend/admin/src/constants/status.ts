/**
 * 状态枚举字典：后端枚举 -> 中文文案 + 语义色令牌
 * 语义色板见 docs/04 1.1（待成团=warning、已成团=info、待支付=accent、
 * 已锁定=brand、已完成=success、已取消/已解散=tertiary）
 */
export type ToneKey =
  | 'success'
  | 'warning'
  | 'danger'
  | 'info'
  | 'brand'
  | 'accent'
  | 'gold'
  | 'tertiary'

export interface StatusMeta {
  text: string
  tone: ToneKey
  hint?: string
}

export const STATUS_MAP: Record<string, Record<string, StatusMeta>> = {
  /* 拼局 */
  group: {
    WAITING_FORMING: { text: '待成团', tone: 'warning' },
    FORMING: { text: '待成团', tone: 'warning' },
    FORMED: { text: '已成团', tone: 'info' },
    PENDING_PAY: { text: '待支付', tone: 'accent' },
    LOCKED: { text: '已锁定', tone: 'brand' },
    CANCELLED: { text: '已取消', tone: 'tertiary' },
    DISSOLVED: { text: '已解散', tone: 'tertiary' },
    COMPLETED: { text: '已完成', tone: 'success' }
  },
  /* 场次 */
  session: {
    CONFIRMED: { text: '已确认', tone: 'info' },
    PLAYING: { text: '进行中', tone: 'brand' },
    FINISHED: { text: '已完成', tone: 'success' },
    CANCELLED: { text: '已取消', tone: 'tertiary' }
  },
  /* 订单 */
  order: {
    PENDING_PAY: { text: '待支付', tone: 'accent' },
    PAID: { text: '已支付', tone: 'info' },
    REFUNDING: { text: '退款中', tone: 'warning' },
    CANCELLED: { text: '已取消', tone: 'tertiary' },
    REFUNDED: { text: '已退款', tone: 'warning' },
    COMPLETED: { text: '已完成', tone: 'success' }
  },
  /* 支付渠道 */
  payType: {
    BALANCE: { text: '余额支付', tone: 'brand' },
    WECHAT: { text: '微信支付', tone: 'success' },
    ALIPAY: { text: '支付宝', tone: 'info' },
    CASH: { text: '现金', tone: 'gold' },
    MOCK: { text: '模拟支付', tone: 'tertiary' }
  },
  /* 支付记录状态 */
  paymentStatus: {
    PENDING: { text: '待支付', tone: 'warning' },
    SUCCESS: { text: '成功', tone: 'success' },
    FAIL: { text: '失败', tone: 'danger' },
    REFUNDED: { text: '已退款', tone: 'warning' }
  },
  /* 剧本 */
  script: {
    DRAFT: { text: '草稿', tone: 'tertiary' },
    ON_SHELF: { text: '已上架', tone: 'success' },
    OFF_SHELF: { text: '已下架', tone: 'tertiary' },
    MAINTAINING: { text: '维护中', tone: 'warning' }
  },
  scriptCategory: {
    EMOTION: { text: '情感', tone: 'accent' },
    HORROR: { text: '恐怖', tone: 'danger' },
    REASONING: { text: '推理', tone: 'info' },
    JOYFUL: { text: '欢乐', tone: 'gold' },
    HEALING: { text: '治愈', tone: 'success' },
    MECHANISM: { text: '机制', tone: 'brand' },
    HISTORY: { text: '历史', tone: 'tertiary' }
  },
  scriptRecord: {
    PUBLISH: { text: '上架', tone: 'success' },
    UNPUBLISH: { text: '下架', tone: 'tertiary' },
    DAMAGE: { text: '损坏登记', tone: 'danger' },
    REPAIR: { text: '维修完成', tone: 'success' },
    STOCK_CHANGE: { text: '库存变更', tone: 'info' }
  },
  damageLevel: {
    1: { text: '轻微', tone: 'info' },
    2: { text: '中等', tone: 'warning' },
    3: { text: '严重报废', tone: 'danger' }
  },
  /* DM */
  dmLevel: {
    JUNIOR: { text: '初级', tone: 'tertiary' },
    SENIOR: { text: '中级', tone: 'info' },
    EXPERT: { text: '高级', tone: 'brand' },
    MASTER: { text: '大师', tone: 'gold' }
  },
  dmWorkStatus: {
    ON_DUTY: { text: '在岗', tone: 'success' },
    OFF_DUTY: { text: '休息', tone: 'tertiary' },
    LEAVE: { text: '请假', tone: 'warning' }
  },
  schedule: {
    FREE: { text: '空闲', tone: 'info' },
    ASSIGNED: { text: '已排场', tone: 'success' },
    LEAVE: { text: '请假', tone: 'warning' },
    LOCKED: { text: '已锁定', tone: 'brand' }
  },
  scheduleSource: {
    AUTO: { text: '自动匹配', tone: 'info' },
    MANUAL: { text: '手动排班', tone: 'tertiary' }
  },
  /* 会员 */
  memberStatus: {
    0: { text: '已冻结', tone: 'danger' },
    1: { text: '正常', tone: 'success' }
  },
  userStatus: {
    0: { text: '已禁用', tone: 'danger' },
    1: { text: '已启用', tone: 'success' }
  },
  memberLevel: {
    NORMAL: { text: '普通会员', tone: 'tertiary' },
    SILVER: { text: '白银会员', tone: 'info' },
    GOLD: { text: '黄金会员', tone: 'gold' },
    DIAMOND: { text: '钻石会员', tone: 'brand' }
  },
  balanceFlow: {
    RECHARGE: { text: '充值', tone: 'success' },
    GIFT: { text: '赠送', tone: 'brand' },
    CONSUME: { text: '消费', tone: 'info' },
    REFUND: { text: '退款', tone: 'warning' },
    ADJUST: { text: '人工调整', tone: 'tertiary' },
    TRANSFER: { text: '转账', tone: 'tertiary' }
  },
  pointsFlow: {
    EARN: { text: '获得', tone: 'success' },
    USE: { text: '使用', tone: 'info' },
    EXPIRE: { text: '过期', tone: 'warning' },
    REFUND: { text: '退还', tone: 'brand' },
    ADJUST: { text: '人工调整', tone: 'tertiary' }
  },
  /* 营销 */
  couponType: {
    FULL_REDUCE: { text: '满减券', tone: 'brand' },
    NEW_CUSTOMER: { text: '新客券', tone: 'accent' },
    DISCOUNT: { text: '折扣券', tone: 'info' },
    CASH: { text: '代金券', tone: 'gold' }
  },
  couponStatus: {
    UNUSED: { text: '未使用', tone: 'success' },
    USED: { text: '已使用', tone: 'tertiary' },
    EXPIRED: { text: '已过期', tone: 'warning' },
    FROZEN: { text: '已冻结', tone: 'danger' }
  },
  couponTemplateStatus: {
    0: { text: '已停发', tone: 'tertiary' },
    1: { text: '发放中', tone: 'success' }
  },
  /* 社区 */
  review: {
    PENDING: { text: '待审核', tone: 'warning' },
    APPROVED: { text: '已通过', tone: 'success' },
    REJECTED: { text: '已拒绝', tone: 'danger' }
  },
  carpool: {
    RECRUITING: { text: '招募中', tone: 'success' },
    FULL: { text: '已满员', tone: 'info' },
    CLOSED: { text: '已关闭', tone: 'tertiary' },
    CANCELLED: { text: '已取消', tone: 'tertiary' }
  },
  /* 配置 / 日志 */
  configValueType: {
    STRING: { text: '文本', tone: 'tertiary' },
    INT: { text: '整数', tone: 'info' },
    BOOL: { text: '开关', tone: 'brand' },
    DECIMAL: { text: '小数', tone: 'gold' },
    JSON: { text: 'JSON', tone: 'accent' }
  },
  bool: {
    true: { text: '是', tone: 'success' },
    false: { text: '否', tone: 'tertiary' }
  }
}

/** 取状态元信息，未命中时降级展示原始值 */
export function statusMeta(dict: string, value: unknown): StatusMeta {
  const group = STATUS_MAP[dict]
  const key = String(value ?? '')
  if (group && group[key]) return group[key]
  return { text: key || '--', tone: 'tertiary' }
}

/** 难度 1-5 -> 文案 */
export function difficultyText(level: unknown): string {
  const n = Number(level)
  if (!Number.isFinite(n)) return '--'
  return ['', '入门', '简单', '进阶', '困难', '硬核'][n] ?? `${n}级`
}

/** 字典下拉选项（供 SearchForm / 表单复用） */
export function statusOptions(dict: string): { label: string; value: string }[] {
  const group = STATUS_MAP[dict] ?? {}
  return Object.entries(group).map(([value, meta]) => ({ label: meta.text, value }))
}
