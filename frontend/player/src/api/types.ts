/**
 * 后端契约类型定义（对齐 docs/03-接口清单.md 与 db/migration 字段）
 * 统一响应：{ code, message, data, traceId, timestamp }
 */

/** 统一响应体 */
export interface Result<T = unknown> {
  code: number
  message: string
  data: T
  traceId?: string
  timestamp?: number
}

/** 统一分页体 */
export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
  pages: number
}

/** 统一分页请求参数 */
export interface PageQuery {
  /** 从 1 开始 */
  page?: number
  /** 默认 10，最大 100 */
  size?: number
  sortBy?: string
  sortOrder?: 'asc' | 'desc'
}

/** 通用选项 */
export interface OptionVO {
  label: string
  value: string | number
  tone?: string
}

/* ------------------------- auth / user ------------------------- */
export interface LoginParams {
  username: string
  password: string
}

export interface RegisterParams {
  username: string
  password: string
  nickname?: string
  phone: string
  /** 图形验证码会话 key（GET /auth/captcha 返回） */
  captchaKey: string
  /** 用户输入的验证码答案 */
  captchaCode: string
}

/** 图形验证码 */
export interface CaptchaVO {
  captchaKey: string
  /** PNG data URL，可直接放 <img src> */
  image: string
}

export interface UserInfoVO {
  id: number
  username: string
  nickname?: string
  avatar?: string | null
  /** 个性签名 */
  signature?: string | null
  phone?: string | null
  email?: string | null
  gender?: number | null
  status?: number
  memberId?: number | null
  roles?: string[]
  permissions?: string[]
  createdAt?: string
}

export interface LoginVO {
  token: string
  tokenType?: string
  expiresIn?: number
  userInfo?: UserInfoVO
  roles?: string[]
  permissions?: string[]
}

/* ------------------------- script ------------------------- */
export interface ScriptVO {
  id: number
  code?: string
  name: string
  category?: string
  /** 难度 1-5 */
  difficulty?: number
  minPlayers?: number
  maxPlayers?: number
  durationMinutes?: number
  price?: number | string
  originalPrice?: number | string
  cover?: string | null
  images?: string | null
  tags?: string | string[] | null
  author?: string | null
  publisher?: string | null
  intro?: string | null
  background?: string | null
  status?: string
  stock?: number
  heat?: number
  rating?: number | string
  ratingCount?: number
  salesCount?: number
  playerCount?: number
  recommended?: number | boolean
  publishAt?: string | null
  createdAt?: string
}

export interface ScriptDetailVO extends ScriptVO {
  /** 近 5 条评价摘要 */
  recentReviews?: ReviewVO[]
  records?: ScriptStatusRecordVO[]
  /** 免费取消窗口（小时） */
  cancelFreeHours?: number
  /** 超时取消费率（0~1） */
  cancelFeeRate?: number | string
}

export interface ScriptStatusRecordVO {
  id: number
  scriptId: number
  recordType: string
  beforeStatus?: string | null
  afterStatus?: string | null
  damageLevel?: number | null
  quantity?: number | null
  cost?: number | string | null
  description?: string | null
  createdAt?: string
}

export interface ScriptDictVO {
  categories?: OptionVO[]
  difficulties?: OptionVO[]
  statuses?: OptionVO[]
  [key: string]: OptionVO[] | undefined
}

export interface ScriptQuery extends PageQuery {
  category?: string
  difficulty?: number
  minPlayers?: number
  /** 可玩人数：当前能凑出的人数，命中 minPlayers <= N <= maxPlayers 的剧本 */
  players?: number
  minPrice?: number
  maxPrice?: number
  keyword?: string
  status?: string
  recommended?: number | boolean
}

/* ------------------------- group ------------------------- */
export interface GroupVO {
  id: number
  groupNo?: string
  scriptId: number
  scriptName?: string
  scriptCover?: string | null
  scriptCategory?: string
  /** 后端 GroupVO 实际返回的题材编码与名称 */
  category?: string
  categoryLabel?: string
  scriptDuration?: number
  initiatorId?: number
  /** 发起人昵称（后端字段名是 initiatorNickname，两种都兼容） */
  initiatorName?: string
  initiatorNickname?: string
  initiatorAvatar?: string | null
  groupDate?: string
  timeSlotId?: number
  timeSlotName?: string
  startTime?: string
  endTime?: string
  roomId?: number | null
  roomName?: string | null
  needPlayers: number
  minPlayers?: number
  currentPlayers: number
  /** 已支付人数（名额锁定以支付为准） */
  paidPlayers?: number
  pricePerPerson?: number | string
  status: string
  autoFullCar?: number | boolean
  deadlineAt?: string
  formedAt?: string | null
  lockedAt?: string | null
  cancelReason?: string | null
  sessionId?: number | null
  orderId?: number | null
  remark?: string | null
  members?: GroupMemberVO[]
  /** 当前用户是否已报名 */
  joined?: boolean
  joinedFlag?: boolean
  /** 当前用户正在申请退款：已让出名额，审核期间不可再次加入 */
  refunding?: boolean
  isInitiator?: boolean
  /** 当前用户在该拼局下的订单（用于直接跳支付） */
  myOrderId?: number | null
  createdAt?: string
}

export interface GroupMemberVO {
  id?: number
  groupId?: number
  userId: number
  nickname?: string
  avatar?: string | null
  memberRole?: string
  status?: string
  seats?: number
  joinedAt?: string
  remark?: string | null
}

export interface GroupCreateParams {
  scriptId: number
  groupDate: string
  timeSlotId: number
  /** 目标人数（后端字段名为 players） */
  players: number
  remark?: string
  /** 未成团是否转整车预约 */
  autoFullCar?: boolean
}

export interface GroupQuery extends PageQuery {
  status?: string
  scriptId?: number
  date?: string
  mine?: boolean | number
}

export interface GroupSlotVO {
  /** 部分实现返回 id */
  id?: number
  timeSlotId: number
  timeSlotName?: string
  name?: string
  startTime?: string
  endTime?: string
  /** 是否可预约 */
  available?: boolean
  /** 不可预约原因 */
  reason?: string | null
  /** 剩余名额（兼容旧接口字段） */
  remaining?: number
  /** 剩余可预约场地数 */
  remainSeats?: number
  /** 同时段已有拼局，可直接进入详情报名 */
  occupiedGroupId?: number
  price?: number | string
}

/* ------------------------- order ------------------------- */
export interface OrderVO {
  id: number
  orderNo?: string
  /** 核销码（支付成功后生成） */
  checkinCode?: string | null
  /** 核销时间，为空表示未核销 */
  checkedInAt?: string | null
  userId?: number
  memberId?: number | null
  orderType?: string
  groupId?: number | null
  scriptId: number
  scriptName?: string
  scriptCover?: string | null
  sessionId?: number | null
  contactName?: string
  contactPhone?: string
  playerCount: number
  unitPrice?: number | string
  totalAmount?: number | string
  levelDiscount?: number | string
  couponAmount?: number | string
  pointsDeduct?: number | string
  promotionAmount?: number | string
  payAmount?: number | string
  paidAmount?: number | string
  refundAmount?: number | string
  memberCouponId?: number | null
  pointsUsed?: number
  pointsEarned?: number
  status: string
  payType?: string | null
  payTime?: string | null
  expireAt?: string
  sessionStartTime?: string | null
  cancelReason?: string | null
  remark?: string | null
  createdAt?: string
  payments?: PaymentRecordVO[]
  players?: OrderPlayerVO[]
}

export interface OrderPlayerVO {
  id?: number
  orderId?: number
  userId?: number
  playerName: string
  phone?: string | null
  seatNo?: string | null
  isLeader?: number | boolean
}

export interface PaymentRecordVO {
  id: number
  paymentNo?: string
  orderId?: number
  channel?: string
  amount?: number | string
  status?: string
  thirdPartyNo?: string | null
  failReason?: string | null
  createdAt?: string
}

/** 退款试算（申请前展示，与审核口径一致） */
export interface RefundEstimateVO {
  refundable?: number | string
  fee?: number | string
  actualRefund?: number | string
  feeRate?: number | string
  freeHours?: number
  hoursToSession?: number | null
  chargeFee?: boolean
}

/** 退款申请单（用户申请 -> 门店审核） */
export interface RefundRequestVO {
  id: number
  orderId: number
  orderNo?: string
  userId?: number
  scriptId?: number
  scriptName?: string
  reason?: string
  /** 预估实退金额 */
  amount?: number | string
  /** 预估违约金 */
  fee?: number | string
  status: string
  statusLabel?: string
  reviewNote?: string | null
  reviewAt?: string | null
  createdAt?: string
  /** 预计处理时限（小时） */
  reviewHours?: number
  /** 预计完成时间 */
  expectedAt?: string | null
}

export interface OrderPreviewParams {
  scriptId?: number
  groupId?: number | null
  playerCount?: number
  memberCouponId?: number | null
  pointsUsed?: number
  orderId?: number | null
}

export interface OrderPreviewVO {
  totalAmount?: number | string
  levelDiscount?: number | string
  couponAmount?: number | string
  pointsDeduct?: number | string
  promotionAmount?: number | string
  payAmount?: number | string
  /** 可用积分上限（最多抵扣 50%） */
  maxPointsDeduct?: number
  pointsUsed?: number
  /** 积分抵扣比例：1 积分 = ? 元 */
  pointsRate?: number
  memberCouponId?: number | null
  couponName?: string | null
  availableCoupons?: MemberCouponVO[]
}

export interface OrderCreateParams {
  scriptId: number
  groupId?: number | null
  orderType?: string
  playerCount: number
  contactName: string
  contactPhone: string
  memberCouponId?: number | null
  pointsUsed?: number
  remark?: string
}

export interface OrderQuery extends PageQuery {
  status?: string
  mine?: boolean | number
  orderNo?: string
  /** 退款/售后：已退款或发生过部分退款 */
  afterSale?: boolean
}

export interface PayParams {
  payType: string
  memberCouponId?: number | null
  pointsUsed?: number
}

/* ------------------------- member / marketing ------------------------- */
export interface MemberVO {
  id: number
  userId?: number
  memberNo?: string
  levelId?: number
  levelName?: string
  levelCode?: string
  discountRate?: number | string
  balance?: number | string
  giftBalance?: number | string
  points?: number
  totalRecharge?: number | string
  totalConsume?: number | string
  totalSessions?: number
  status?: number
  joinAt?: string
  nickname?: string
}

export interface MemberLevelVO {
  id: number
  code: string
  name: string
  levelOrder?: number
  discountRate?: number | string
  upgradeAmount?: number | string
  pointsRate?: number | string
  icon?: string | null
  benefits?: string | null
}

export interface RechargeRuleVO {
  id: number
  name: string
  rechargeAmount?: number | string
  giftAmount?: number | string
  giftPoints?: number
  startAt?: string | null
  endAt?: string | null
  status?: number
  sort?: number
}

export interface BalanceFlowVO {
  id: number
  memberId?: number
  flowNo?: string
  flowType?: string
  amount?: number | string
  giftAmount?: number | string
  beforeBalance?: number | string
  afterBalance?: number | string
  bizType?: string | null
  remark?: string | null
  createdAt?: string
}

export interface PointsFlowVO {
  id: number
  memberId?: number
  flowNo?: string
  flowType?: string
  points?: number
  beforePoints?: number
  afterPoints?: number
  bizType?: string | null
  remark?: string | null
  createdAt?: string
}

export interface CouponTemplateVO {
  id: number
  name: string
  couponType?: string
  faceValue?: number | string
  discountRate?: number | string
  thresholdAmount?: number | string
  maxDiscount?: number | string
  scopeType?: string
  description?: string | null
  status?: number
}

export interface MemberCouponVO {
  id: number
  couponId?: number
  couponNo?: string
  name?: string
  couponType?: string
  faceValue?: number | string
  discountRate?: number | string
  thresholdAmount?: number | string
  maxDiscount?: number | string
  scopeType?: string
  scopeIds?: string | null
  status?: string
  source?: string
  receivedAt?: string
  expireAt?: string
  usedAt?: string | null
  orderId?: number | null
  description?: string | null
  /** 订单试算返回：本单是否可用 + 可省金额 */
  usable?: boolean
  discountAmount?: number | string
  unusableReason?: string | null
}

export interface RechargeParams {
  /** 储值规则 ID，与 amount 二选一 */
  ruleId?: number | null
  /** 自定义储值金额（元） */
  amount?: number
  payType?: string
}

/* ------------------------- community ------------------------- */
export interface ReviewVO {
  id: number
  orderId?: number
  sessionId?: number | null
  scriptId: number
  scriptName?: string
  scriptCover?: string | null
  dmId?: number | null
  dmName?: string
  userId?: number
  nickname?: string
  avatar?: string | null
  score: number
  dmScore?: number | null
  content?: string
  isSpoiler?: number | boolean
  images?: string | null
  likeCount?: number
  replyCount?: number
  status?: string
  liked?: boolean
  createdAt?: string
}

export interface ReviewCreateParams {
  orderId: number
  score: number
  dmScore?: number | null
  content: string
  isSpoiler: boolean
  images?: string
}

export interface ReviewQuery extends PageQuery {
  scriptId?: number
  dmId?: number
  status?: string
  onlySpoiler?: boolean
}

export interface ReviewSummaryVO {
  /** 后端 ReviewSummaryVO 实际字段：平均分与总评价数 */
  avgScore?: number | string
  totalCount?: number
  /** 评分分布：{"5": 12, "4": 3} 或 [{score,count}] */
  distribution?: Record<string, number> | Array<{ score: number; count: number }>
  dmAvgScore?: number | string
  spoilerCount?: number
}

export interface CarpoolVO {
  id: number
  postNo?: string
  userId?: number
  nickname?: string
  avatar?: string | null
  title: string
  content?: string
  scriptId?: number
  scriptName?: string
  scriptCover?: string | null
  playDate?: string
  timeSlotId?: number | null
  timeSlotName?: string
  needPlayers?: number
  contact?: string
  status?: string
  expireAt?: string | null
  viewCount?: number
  replyCount?: number
  topFlag?: number | boolean
  createdAt?: string
  replies?: CarpoolReplyVO[]
}

export interface CarpoolReplyVO {
  id: number
  postId?: number
  userId?: number
  nickname?: string
  avatar?: string | null
  content: string
  createdAt?: string
}

export interface CarpoolQuery extends PageQuery {
  status?: string
  scriptId?: number
  keyword?: string
  mine?: boolean | number
}

export interface RankingScriptVO {
  rank?: number
  scriptId?: number
  id?: number
  name?: string
  scriptName?: string
  cover?: string | null
  category?: string
  rating?: number | string
  heat?: number
  salesCount?: number
  playerCount?: number
  score?: number | string
  difficulty?: number
  price?: number | string
  durationMinutes?: number
}

export interface RankingDmVO {
  rank?: number
  dmId?: number
  id?: number
  stageName?: string
  name?: string
  avatar?: string | null
  level?: string
  rating?: number | string
  goodRate?: number | string
  totalSessions?: number
  totalPlayers?: number
  goodGenres?: string | null
  sessionPrice?: number | string
}

export interface DmVO {
  id: number
  userId?: number
  dmNo?: string
  stageName: string
  avatar?: string | null
  phone?: string | null
  gender?: number | null
  level?: string
  goodGenres?: string | null
  intro?: string | null
  sessionPrice?: number | string
  rating?: number | string
  ratingCount?: number
  totalSessions?: number
  totalPlayers?: number
  goodRate?: number | string
  workStatus?: string
}

/* ------------------------- system ------------------------- */
export interface MessageVO {
  id: number
  userId?: number
  msgType?: string
  title: string
  content?: string
  bizId?: number | null
  readFlag?: number | boolean
  createdAt?: string
}

/** 门店与客服联系方式 */
export interface ContactVO {
  storeName: string
  storePhone: string
  storeAddress: string
  storeHours: string
  servicePhone: string
  serviceWechat: string
  serviceHours: string
}

/* ------------------------- misc ------------------------- */
export interface TimeSlotVO {
  id: number
  code?: string
  name: string
  startTime?: string
  endTime?: string
  crossDay?: number | boolean
  sort?: number
  status?: number
}
