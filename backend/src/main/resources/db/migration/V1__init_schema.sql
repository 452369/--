-- =============================================================================
-- 剧本杀门店预约管理系统 - 数据库初始化脚本 (Flyway V1)
-- MySQL 8.0 / utf8mb4 / InnoDB
-- 约定：
--   1) 所有业务表均包含审计字段 created_at/updated_at/created_by/updated_by/deleted
--      deleted=0 表示未删除，MyBatis-Plus 逻辑删除
--   2) 金额单位：元，DECIMAL(10,2)；积分/储值流水均保留变更前后快照，禁止直接改余额
--   3) 需要并发控制的表带 version 字段（MyBatis-Plus 乐观锁 @Version）
--   4) 表前缀：sys 系统 / mm 会员 / mk 营销 / sc 剧本 / dm DM / gp 拼局 / od 订单 / op 运营场次 / cm 社区 / st 统计
-- =============================================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -----------------------------------------------------------------------------
-- 1. RBAC 权限体系
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(64)  NOT NULL COMMENT '登录账号',
  password      VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
  nickname      VARCHAR(64)  NOT NULL COMMENT '昵称',
  real_name     VARCHAR(64)           DEFAULT NULL COMMENT '真实姓名',
  phone         VARCHAR(20)           DEFAULT NULL COMMENT '手机号',
  email         VARCHAR(128)          DEFAULT NULL COMMENT '邮箱',
  avatar        VARCHAR(255)          DEFAULT NULL COMMENT '头像',
  gender        TINYINT      NOT NULL DEFAULT 0 COMMENT '性别 0未知 1男 2女',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 0禁用 1启用',
  last_login_at DATETIME              DEFAULT NULL COMMENT '最近登录时间',
  last_login_ip VARCHAR(64)           DEFAULT NULL COMMENT '最近登录IP',
  remark        VARCHAR(255)          DEFAULT NULL COMMENT '备注',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by    BIGINT                DEFAULT NULL,
  updated_by    BIGINT                DEFAULT NULL,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  version       INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username, deleted),
  KEY idx_user_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户（玩家/DM/店员/管理员统一账号）';

DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  code        VARCHAR(64) NOT NULL COMMENT '角色编码 PLAYER/DM/STAFF/MANAGER/ADMIN',
  name        VARCHAR(64) NOT NULL COMMENT '角色名称',
  description VARCHAR(255)         DEFAULT NULL,
  data_scope  TINYINT     NOT NULL DEFAULT 1 COMMENT '数据范围 1本人 2本门店 3全部',
  sort        INT         NOT NULL DEFAULT 0,
  status      TINYINT     NOT NULL DEFAULT 1,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by  BIGINT               DEFAULT NULL,
  updated_by  BIGINT               DEFAULT NULL,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

DROP TABLE IF EXISTS sys_permission;
CREATE TABLE sys_permission (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  parent_id  BIGINT      NOT NULL DEFAULT 0 COMMENT '父级ID',
  code       VARCHAR(128) NOT NULL COMMENT '权限标识 如 script:create',
  name       VARCHAR(64) NOT NULL COMMENT '权限名称',
  type       TINYINT     NOT NULL DEFAULT 3 COMMENT '1目录 2菜单 3按钮/接口',
  module     VARCHAR(32)          DEFAULT NULL COMMENT '所属模块',
  path       VARCHAR(255)         DEFAULT NULL COMMENT '前端路由/接口路径',
  icon       VARCHAR(64)          DEFAULT NULL,
  sort       INT         NOT NULL DEFAULT 0,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted    TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_perm_code (code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限';

DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
  id      BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_ur_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联';

DROP TABLE IF EXISTS sys_role_permission;
CREATE TABLE sys_role_permission (
  id            BIGINT NOT NULL AUTO_INCREMENT,
  role_id       BIGINT NOT NULL,
  permission_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联';

-- -----------------------------------------------------------------------------
-- 2. 门店基础资源：时段、房间
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS op_time_slot;
CREATE TABLE op_time_slot (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  code       VARCHAR(32) NOT NULL COMMENT '时段编码 AFTERNOON/EVENING/MIDNIGHT',
  name       VARCHAR(32) NOT NULL COMMENT '时段名称 如 下午场',
  start_time TIME        NOT NULL COMMENT '开始时间',
  end_time   TIME        NOT NULL COMMENT '结束时间（跨天时小于 start_time）',
  cross_day  TINYINT     NOT NULL DEFAULT 0 COMMENT '是否跨天',
  sort       INT         NOT NULL DEFAULT 0,
  status     TINYINT     NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted    TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_slot_code (code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营业时段';

DROP TABLE IF EXISTS op_room;
CREATE TABLE op_room (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  name       VARCHAR(64) NOT NULL COMMENT '房间名',
  capacity   INT         NOT NULL DEFAULT 8 COMMENT '容纳人数',
  room_type  VARCHAR(32) NOT NULL DEFAULT 'NORMAL' COMMENT '房间类型 NORMAL/IMMERSIVE/VIP',
  devices    VARCHAR(255)         DEFAULT NULL COMMENT '设备清单',
  status     TINYINT     NOT NULL DEFAULT 1 COMMENT '0停用 1启用 2维护中',
  remark     VARCHAR(255)         DEFAULT NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT               DEFAULT NULL,
  updated_by BIGINT               DEFAULT NULL,
  deleted    TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_room_name (name, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店房间/包间';

-- -----------------------------------------------------------------------------
-- 3. 剧本库
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS sc_script;
CREATE TABLE sc_script (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  code             VARCHAR(64)  NOT NULL COMMENT '剧本编号',
  name             VARCHAR(128) NOT NULL COMMENT '剧本名称',
  category         VARCHAR(32)  NOT NULL COMMENT '题材 EMOTION/HORROR/REASONING/JOYFUL/HEALING/MECHANISM/HISTORY',
  difficulty       TINYINT      NOT NULL DEFAULT 3 COMMENT '难度 1-5',
  min_players      INT          NOT NULL COMMENT '最少人数',
  max_players      INT          NOT NULL COMMENT '最多人数',
  duration_minutes INT          NOT NULL COMMENT '时长（分钟）',
  price            DECIMAL(10,2) NOT NULL COMMENT '单人价格',
  original_price   DECIMAL(10,2)          DEFAULT NULL COMMENT '划线价',
  cover            VARCHAR(255)          DEFAULT NULL COMMENT '封面图',
  images           VARCHAR(1000)         DEFAULT NULL COMMENT '轮播图，逗号分隔',
  tags             VARCHAR(255)          DEFAULT NULL COMMENT '标签，逗号分隔',
  author           VARCHAR(64)           DEFAULT NULL COMMENT '作者',
  publisher        VARCHAR(64)           DEFAULT NULL COMMENT '发行',
  intro            TEXT                   COMMENT '简介（列表页展示）',
  background       TEXT                   COMMENT '故事背景',
  status           VARCHAR(32)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/OFF_SHELF/ON_SHELF/MAINTAINING',
  stock            INT          NOT NULL DEFAULT 1 COMMENT '库存套数',
  heat             INT          NOT NULL DEFAULT 0 COMMENT '热度值',
  rating           DECIMAL(3,2) NOT NULL DEFAULT 0.00 COMMENT '平均评分',
  rating_count     INT          NOT NULL DEFAULT 0 COMMENT '评价数',
  sales_count      INT          NOT NULL DEFAULT 0 COMMENT '累计场次',
  player_count     INT          NOT NULL DEFAULT 0 COMMENT '累计人次',
  recommended      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否推荐位',
  publish_at       DATETIME              DEFAULT NULL COMMENT '上架时间',
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by       BIGINT                DEFAULT NULL,
  updated_by       BIGINT                DEFAULT NULL,
  deleted          TINYINT      NOT NULL DEFAULT 0,
  version          INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_script_code (code, deleted),
  KEY idx_script_status (status, deleted),
  KEY idx_script_category (category),
  KEY idx_script_price (price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='剧本';

DROP TABLE IF EXISTS sc_script_status_record;
CREATE TABLE sc_script_status_record (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  script_id     BIGINT      NOT NULL,
  record_type   VARCHAR(32) NOT NULL COMMENT 'PUBLISH/UNPUBLISH/DAMAGE/REPAIR/STOCK_CHANGE',
  before_status VARCHAR(32)          DEFAULT NULL,
  after_status  VARCHAR(32)          DEFAULT NULL,
  damage_level  TINYINT              DEFAULT NULL COMMENT '损坏等级 1轻微 2中等 3严重报废',
  quantity      INT         NOT NULL DEFAULT 1 COMMENT '涉及套数',
  cost          DECIMAL(10,2)        DEFAULT NULL COMMENT '维修费用',
  description   VARCHAR(500)         DEFAULT NULL,
  images        VARCHAR(1000)        DEFAULT NULL,
  handler_id    BIGINT               DEFAULT NULL COMMENT '登记人',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by    BIGINT               DEFAULT NULL,
  deleted       TINYINT     NOT NULL DEFAULT 0,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_ssr_script (script_id, record_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='剧本状态/损坏维修记录';

-- -----------------------------------------------------------------------------
-- 4. DM 档案与排班
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS dm_profile;
CREATE TABLE dm_profile (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  user_id         BIGINT      NOT NULL COMMENT '关联 sys_user',
  dm_no           VARCHAR(32) NOT NULL COMMENT 'DM 工号',
  stage_name      VARCHAR(64) NOT NULL COMMENT '艺名（对外展示）',
  avatar          VARCHAR(255)         DEFAULT NULL,
  phone           VARCHAR(20)          DEFAULT NULL,
  gender          TINYINT     NOT NULL DEFAULT 0,
  level           VARCHAR(32) NOT NULL DEFAULT 'JUNIOR' COMMENT 'JUNIOR/SENIOR/EXPERT/MASTER',
  good_genres     VARCHAR(255)         DEFAULT NULL COMMENT '擅长题材，逗号分隔',
  intro           TEXT                 COMMENT '简介',
  session_price   DECIMAL(10,2)        DEFAULT NULL COMMENT '单场带本费',
  rating          DECIMAL(3,2) NOT NULL DEFAULT 5.00 COMMENT '平均评分',
  rating_count    INT         NOT NULL DEFAULT 0,
  total_sessions  INT         NOT NULL DEFAULT 0 COMMENT '累计带本场次',
  total_players   INT         NOT NULL DEFAULT 0 COMMENT '累计服务人次',
  good_rate       DECIMAL(5,2) NOT NULL DEFAULT 100.00 COMMENT '好评率（%）',
  rest_minutes    INT         NOT NULL DEFAULT 30 COMMENT '场间休息间隔（分钟）',
  work_status     VARCHAR(32) NOT NULL DEFAULT 'ON_DUTY' COMMENT 'ON_DUTY/OFF_DUTY/LEAVE',
  entry_date      DATE                 DEFAULT NULL COMMENT '入职日期',
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by      BIGINT               DEFAULT NULL,
  updated_by      BIGINT               DEFAULT NULL,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  version         INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dm_user (user_id, deleted),
  UNIQUE KEY uk_dm_no (dm_no, deleted),
  KEY idx_dm_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DM 档案';

DROP TABLE IF EXISTS dm_schedule;
CREATE TABLE dm_schedule (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  dm_id         BIGINT      NOT NULL,
  schedule_date DATE        NOT NULL COMMENT '排班日期',
  time_slot_id  BIGINT      NOT NULL COMMENT '时段',
  start_time    DATETIME    NOT NULL COMMENT '实际开始时间（含日期）',
  end_time      DATETIME    NOT NULL COMMENT '实际结束时间（含日期，含休息间隔）',
  status        VARCHAR(32) NOT NULL DEFAULT 'FREE' COMMENT 'FREE空闲/ASSIGNED已排场/LEAVE请假/LOCKED锁定',
  session_id    BIGINT               DEFAULT NULL COMMENT '关联场次',
  source        VARCHAR(32) NOT NULL DEFAULT 'MANUAL' COMMENT 'AUTO自动匹配/MANUAL手动',
  remark        VARCHAR(255)         DEFAULT NULL,
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  deleted       TINYINT     NOT NULL DEFAULT 0,
  version       INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_schedule_slot (dm_id, schedule_date, time_slot_id, deleted),
  KEY idx_schedule_date (schedule_date, status),
  KEY idx_schedule_dm (dm_id, schedule_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DM 排班（同一 DM 同一日期同一时段唯一）';

-- -----------------------------------------------------------------------------
-- 5. 会员与营销
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS mm_member_level;
CREATE TABLE mm_member_level (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  code            VARCHAR(32) NOT NULL COMMENT '等级编码 NORMAL/SILVER/GOLD/DIAMOND',
  name            VARCHAR(32) NOT NULL COMMENT '等级名称',
  level_order     INT         NOT NULL DEFAULT 1,
  discount_rate   DECIMAL(4,2) NOT NULL DEFAULT 1.00 COMMENT '折扣率 0.95=95折',
  upgrade_amount  DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '升级所需累计消费',
  points_rate     DECIMAL(4,2) NOT NULL DEFAULT 1.00 COMMENT '积分倍率',
  icon            VARCHAR(255)         DEFAULT NULL,
  benefits        VARCHAR(500)         DEFAULT NULL COMMENT '权益说明',
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_level_code (code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员等级';

DROP TABLE IF EXISTS mm_member;
CREATE TABLE mm_member (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  user_id        BIGINT      NOT NULL COMMENT '关联 sys_user',
  member_no      VARCHAR(32) NOT NULL COMMENT '会员卡号',
  level_id       BIGINT      NOT NULL COMMENT '当前等级',
  balance        DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '储值余额（本金）',
  gift_balance   DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '赠送余额',
  points         INT         NOT NULL DEFAULT 0 COMMENT '可用积分',
  total_recharge DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计充值',
  total_consume  DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计消费（实付）',
  total_sessions INT         NOT NULL DEFAULT 0 COMMENT '累计到店场次（复购率口径）',
  status         TINYINT     NOT NULL DEFAULT 1 COMMENT '0冻结 1正常',
  join_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入会时间',
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by     BIGINT               DEFAULT NULL,
  updated_by     BIGINT               DEFAULT NULL,
  deleted        TINYINT     NOT NULL DEFAULT 0,
  version        INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_user (user_id, deleted),
  UNIQUE KEY uk_member_no (member_no, deleted),
  KEY idx_member_level (level_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员';

DROP TABLE IF EXISTS mm_balance_flow;
CREATE TABLE mm_balance_flow (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  member_id      BIGINT      NOT NULL,
  flow_no        VARCHAR(64) NOT NULL COMMENT '流水号',
  flow_type      VARCHAR(32) NOT NULL COMMENT 'RECHARGE/GIFT/CONSUME/REFUND/ADJUST/TRANSFER',
  amount         DECIMAL(10,2) NOT NULL COMMENT '本金变动（正增负减）',
  gift_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '赠送金变动',
  before_balance DECIMAL(10,2) NOT NULL,
  after_balance  DECIMAL(10,2) NOT NULL,
  biz_type       VARCHAR(32)          DEFAULT NULL COMMENT '业务类型 ORDER/RECHARGE/MANUAL',
  biz_id         BIGINT               DEFAULT NULL COMMENT '业务主键',
  remark         VARCHAR(255)         DEFAULT NULL,
  operator_id    BIGINT               DEFAULT NULL,
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted        TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_balance_flow_no (flow_no),
  KEY idx_balance_member (member_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='储值流水';

DROP TABLE IF EXISTS mm_points_flow;
CREATE TABLE mm_points_flow (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  member_id     BIGINT      NOT NULL,
  flow_no       VARCHAR(64) NOT NULL,
  flow_type     VARCHAR(32) NOT NULL COMMENT 'EARN/USE/EXPIRE/REFUND/ADJUST',
  points        INT         NOT NULL COMMENT '积分变动（正增负减）',
  before_points INT         NOT NULL,
  after_points  INT         NOT NULL,
  biz_type      VARCHAR(32)          DEFAULT NULL,
  biz_id        BIGINT               DEFAULT NULL,
  remark        VARCHAR(255)         DEFAULT NULL,
  operator_id   BIGINT               DEFAULT NULL,
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_points_flow_no (flow_no),
  KEY idx_points_member (member_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水';

DROP TABLE IF EXISTS mm_recharge_rule;
CREATE TABLE mm_recharge_rule (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  name            VARCHAR(64) NOT NULL COMMENT '规则名称',
  recharge_amount DECIMAL(10,2) NOT NULL COMMENT '充值金额',
  gift_amount     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '赠送金额',
  gift_points     INT         NOT NULL DEFAULT 0 COMMENT '赠送积分',
  start_at        DATETIME             DEFAULT NULL,
  end_at          DATETIME             DEFAULT NULL,
  status          TINYINT     NOT NULL DEFAULT 1,
  sort            INT         NOT NULL DEFAULT 0,
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by      BIGINT               DEFAULT NULL,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='储值赠额规则';

DROP TABLE IF EXISTS mk_coupon;
CREATE TABLE mk_coupon (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  name             VARCHAR(64) NOT NULL COMMENT '券名称',
  coupon_type      VARCHAR(32) NOT NULL COMMENT 'FULL_REDUCE满减/NEW_CUSTOMER新客/DISCOUNT折扣/CASH代金',
  face_value       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '面额（满减/代金）',
  discount_rate    DECIMAL(4,2)  NOT NULL DEFAULT 1.00 COMMENT '折扣率（折扣券）',
  threshold_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛（订单实付满）',
  max_discount     DECIMAL(10,2)          DEFAULT NULL COMMENT '折扣券最高优惠上限',
  total_count      INT         NOT NULL DEFAULT 0 COMMENT '发行总量，-1 不限',
  issued_count     INT         NOT NULL DEFAULT 0 COMMENT '已发放数量',
  per_user_limit   INT         NOT NULL DEFAULT 1 COMMENT '每人限领',
  valid_type       VARCHAR(16) NOT NULL DEFAULT 'FIXED' COMMENT 'FIXED固定区间/RELATIVE领取后N天',
  start_at         DATETIME             DEFAULT NULL,
  end_at           DATETIME             DEFAULT NULL,
  valid_days       INT                  DEFAULT NULL COMMENT 'RELATIVE 有效天数',
  scope_type       VARCHAR(16) NOT NULL DEFAULT 'ALL' COMMENT 'ALL/SCRIPT/CATEGORY',
  scope_ids        VARCHAR(500)         DEFAULT NULL COMMENT '适用范围ID，逗号分隔',
  stackable        TINYINT     NOT NULL DEFAULT 1 COMMENT '是否可与会员折扣叠加',
  description      VARCHAR(500)         DEFAULT NULL,
  status           TINYINT     NOT NULL DEFAULT 1 COMMENT '0停发 1发放中',
  created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by       BIGINT               DEFAULT NULL,
  updated_by       BIGINT               DEFAULT NULL,
  deleted          TINYINT     NOT NULL DEFAULT 0,
  version          INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_coupon_status (status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板';

DROP TABLE IF EXISTS mk_member_coupon;
CREATE TABLE mk_member_coupon (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  coupon_id       BIGINT      NOT NULL,
  user_id         BIGINT      NOT NULL,
  member_id       BIGINT               DEFAULT NULL,
  coupon_no       VARCHAR(64) NOT NULL COMMENT '券码',
  status          VARCHAR(16) NOT NULL DEFAULT 'UNUSED' COMMENT 'UNUSED/USED/EXPIRED/FROZEN',
  source          VARCHAR(16) NOT NULL DEFAULT 'RECEIVE' COMMENT 'RECEIVE领取/SYSTEM发放/EXCHANGE兑换',
  received_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expire_at       DATETIME    NOT NULL COMMENT '失效时间（发放时快照）',
  used_at         DATETIME             DEFAULT NULL,
  order_id        BIGINT               DEFAULT NULL COMMENT '核销订单',
  version         INT         NOT NULL DEFAULT 0,
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_coupon_no (coupon_no),
  KEY idx_mc_user (user_id, status),
  KEY idx_mc_coupon (coupon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员持有的优惠券';

-- -----------------------------------------------------------------------------
-- 6. 拼局
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS gp_group;
CREATE TABLE gp_group (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  group_no         VARCHAR(64) NOT NULL COMMENT '拼局编号',
  script_id        BIGINT      NOT NULL,
  initiator_id     BIGINT      NOT NULL COMMENT '发起人 user_id',
  group_date       DATE        NOT NULL COMMENT '开局日期',
  time_slot_id     BIGINT      NOT NULL,
  start_time       DATETIME    NOT NULL COMMENT '计划开始',
  end_time         DATETIME    NOT NULL COMMENT '计划结束',
  room_id          BIGINT               DEFAULT NULL,
  need_players     INT         NOT NULL COMMENT '目标人数（=剧本人数）',
  min_players      INT         NOT NULL COMMENT '最低成团人数',
  current_players  INT         NOT NULL DEFAULT 1 COMMENT '当前已报名',
  price_per_person DECIMAL(10,2) NOT NULL COMMENT '单人价格（下单时快照）',
  status           VARCHAR(32) NOT NULL DEFAULT 'WAITING_FORMING'
                   COMMENT 'WAITING_FORMING待成团/FORMED已成团/PENDING_PAY待支付/LOCKED已锁定/CANCELLED已取消/DISSOLVED已解散/COMPLETED已完成',
  auto_full_car    TINYINT     NOT NULL DEFAULT 1 COMMENT '未成团是否按配置转整车预约',
  deadline_at      DATETIME    NOT NULL COMMENT '拼局截止时间',
  formed_at        DATETIME             DEFAULT NULL COMMENT '成团时间',
  locked_at        DATETIME             DEFAULT NULL COMMENT '锁局时间',
  cancelled_at     DATETIME             DEFAULT NULL,
  cancel_reason    VARCHAR(255)         DEFAULT NULL,
  session_id       BIGINT               DEFAULT NULL COMMENT '成局后生成的场次',
  order_id         BIGINT               DEFAULT NULL COMMENT '整车/主订单',
  remark           VARCHAR(255)         DEFAULT NULL,
  version          INT         NOT NULL DEFAULT 0,
  created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by       BIGINT               DEFAULT NULL,
  updated_by       BIGINT               DEFAULT NULL,
  deleted          TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_group_no (group_no),
  KEY idx_group_status (status, deadline_at),
  KEY idx_group_script (script_id, group_date),
  KEY idx_group_initiator (initiator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼局';

DROP TABLE IF EXISTS gp_group_member;
CREATE TABLE gp_group_member (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  group_id     BIGINT      NOT NULL,
  user_id      BIGINT      NOT NULL,
  member_role  VARCHAR(16) NOT NULL DEFAULT 'MEMBER' COMMENT 'LEADER/MEMBER',
  status       VARCHAR(16) NOT NULL DEFAULT 'JOINED' COMMENT 'JOINED/QUIT/PAID/REFUNDED',
  order_id     BIGINT               DEFAULT NULL,
  seats        INT         NOT NULL DEFAULT 1,
  joined_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  quit_at      DATETIME             DEFAULT NULL,
  remark       VARCHAR(255)         DEFAULT NULL,
  version      INT         NOT NULL DEFAULT 0,
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by   BIGINT               DEFAULT NULL,
  deleted      TINYINT     NOT NULL DEFAULT 0,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_group_member (group_id, user_id, deleted),
  KEY idx_gm_user (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼局成员';

-- -----------------------------------------------------------------------------
-- 7. 订单与支付
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS od_order;
CREATE TABLE od_order (
  id                  BIGINT      NOT NULL AUTO_INCREMENT,
  order_no            VARCHAR(64) NOT NULL COMMENT '订单号',
  user_id             BIGINT      NOT NULL,
  member_id           BIGINT               DEFAULT NULL,
  order_type          VARCHAR(16) NOT NULL DEFAULT 'GROUP' COMMENT 'GROUP拼局/FULL_CAR整车/WALK_IN散客',
  group_id            BIGINT               DEFAULT NULL,
  script_id           BIGINT      NOT NULL,
  session_id          BIGINT               DEFAULT NULL,
  contact_name        VARCHAR(64) NOT NULL COMMENT '联系人',
  contact_phone       VARCHAR(20) NOT NULL COMMENT '联系电话',
  player_count        INT         NOT NULL COMMENT '人数',
  unit_price          DECIMAL(10,2) NOT NULL COMMENT '单价快照',
  total_amount        DECIMAL(10,2) NOT NULL COMMENT '原价金额',
  level_discount      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '会员等级优惠',
  coupon_amount       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠券优惠',
  points_deduct       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '积分抵扣',
  promotion_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠合计',
  pay_amount          DECIMAL(10,2) NOT NULL COMMENT '应付金额',
  paid_amount         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额',
  refund_amount       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '已退款金额',
  member_coupon_id    BIGINT               DEFAULT NULL COMMENT '使用的券',
  points_used         INT         NOT NULL DEFAULT 0 COMMENT '使用积分',
  points_earned       INT         NOT NULL DEFAULT 0 COMMENT '获得积分',
  status              VARCHAR(32) NOT NULL DEFAULT 'PENDING_PAY'
                      COMMENT 'PENDING_PAY待支付/PAID已支付/CANCELLED已取消/REFUNDED已退款/COMPLETED已完成',
  pay_type            VARCHAR(16)          DEFAULT NULL COMMENT 'BALANCE/WECHAT/ALIPAY/CASH/MOCK',
  pay_time            DATETIME             DEFAULT NULL,
  expire_at           DATETIME    NOT NULL COMMENT '支付超时时间',
  session_start_time  DATETIME             DEFAULT NULL COMMENT '场次开始时间快照（退款规则用）',
  cancel_reason       VARCHAR(255)         DEFAULT NULL,
  cancelled_at        DATETIME             DEFAULT NULL,
  finished_at         DATETIME             DEFAULT NULL,
  remark              VARCHAR(255)         DEFAULT NULL,
  version             INT         NOT NULL DEFAULT 0,
  created_at          DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at          DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by          BIGINT               DEFAULT NULL,
  updated_by          BIGINT               DEFAULT NULL,
  deleted             TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_user (user_id, status),
  KEY idx_order_status (status, expire_at),
  KEY idx_order_session (session_id),
  KEY idx_order_group (group_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单';

DROP TABLE IF EXISTS od_order_player;
CREATE TABLE od_order_player (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  order_id   BIGINT      NOT NULL,
  user_id    BIGINT               DEFAULT NULL COMMENT '平台用户，散客可为空',
  player_name VARCHAR(64) NOT NULL,
  phone      VARCHAR(20)          DEFAULT NULL,
  seat_no    VARCHAR(16)          DEFAULT NULL,
  is_leader  TINYINT     NOT NULL DEFAULT 0,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted    TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_op_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单玩家明细（座位）';

DROP TABLE IF EXISTS od_payment_record;
CREATE TABLE od_payment_record (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  payment_no      VARCHAR(64) NOT NULL COMMENT '支付流水号',
  order_id        BIGINT      NOT NULL,
  order_no        VARCHAR(64) NOT NULL,
  channel         VARCHAR(16) NOT NULL COMMENT 'BALANCE/WECHAT/ALIPAY/CASH/MOCK',
  amount          DECIMAL(10,2) NOT NULL,
  status          VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAIL/REFUNDED',
  idempotent_key  VARCHAR(128) NOT NULL COMMENT '幂等键（支付渠道回调号）',
  third_party_no  VARCHAR(128)         DEFAULT NULL,
  callback_body   TEXT                 COMMENT '回调原始报文',
  callback_at     DATETIME             DEFAULT NULL,
  fail_reason     VARCHAR(255)         DEFAULT NULL,
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_payment_no (payment_no),
  UNIQUE KEY uk_payment_idem (idempotent_key),
  KEY idx_payment_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录（幂等键唯一约束）';

DROP TABLE IF EXISTS od_refund_record;
CREATE TABLE od_refund_record (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  refund_no   VARCHAR(64) NOT NULL,
  order_id    BIGINT      NOT NULL,
  payment_id  BIGINT               DEFAULT NULL,
  amount      DECIMAL(10,2) NOT NULL,
  fee         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '违约金/手续费',
  reason      VARCHAR(255)         DEFAULT NULL,
  status      VARCHAR(16) NOT NULL DEFAULT 'SUCCESS' COMMENT 'PENDING/SUCCESS/FAIL',
  channel     VARCHAR(16) NOT NULL DEFAULT 'BALANCE',
  operator_id BIGINT               DEFAULT NULL,
  refunded_at DATETIME             DEFAULT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_refund_no (refund_no),
  KEY idx_refund_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款记录';

-- -----------------------------------------------------------------------------
-- 8. 场次
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS op_session;
CREATE TABLE op_session (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  session_no     VARCHAR(64) NOT NULL COMMENT '场次编号',
  script_id      BIGINT      NOT NULL,
  group_id       BIGINT               DEFAULT NULL,
  room_id        BIGINT               DEFAULT NULL,
  dm_id          BIGINT               DEFAULT NULL COMMENT '关联 DM',
  session_date   DATE        NOT NULL,
  time_slot_id   BIGINT      NOT NULL,
  start_time     DATETIME    NOT NULL,
  end_time       DATETIME    NOT NULL,
  seat_total     INT         NOT NULL COMMENT '总座位',
  seat_sold      INT         NOT NULL DEFAULT 0 COMMENT '已售座位',
  status         VARCHAR(32) NOT NULL DEFAULT 'CONFIRMED'
                 COMMENT 'CONFIRMED已确认/PLAYING进行中/FINISHED已完成/CANCELLED已取消',
  revenue_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '本场营业额（实付合计）',
  checked_in_at  DATETIME             DEFAULT NULL,
  finished_at    DATETIME             DEFAULT NULL,
  remark         VARCHAR(255)         DEFAULT NULL,
  version        INT         NOT NULL DEFAULT 0,
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by     BIGINT               DEFAULT NULL,
  updated_by     BIGINT               DEFAULT NULL,
  deleted        TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_session_no (session_no),
  KEY idx_session_date (session_date, status),
  KEY idx_session_dm (dm_id, session_date),
  KEY idx_session_script (script_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场次';

-- -----------------------------------------------------------------------------
-- 9. 社区
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS cm_review;
CREATE TABLE cm_review (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  order_id     BIGINT      NOT NULL COMMENT '必须来自已完成订单',
  session_id   BIGINT               DEFAULT NULL,
  script_id    BIGINT      NOT NULL,
  dm_id        BIGINT               DEFAULT NULL,
  user_id      BIGINT      NOT NULL,
  score        TINYINT     NOT NULL COMMENT '剧本评分 1-5',
  dm_score     TINYINT              DEFAULT NULL COMMENT 'DM 评分 1-5',
  content      TEXT        NOT NULL COMMENT '剧评内容',
  is_spoiler   TINYINT     NOT NULL DEFAULT 0 COMMENT '是否含剧透，默认折叠',
  images       VARCHAR(1000)         DEFAULT NULL,
  like_count   INT         NOT NULL DEFAULT 0,
  reply_count  INT         NOT NULL DEFAULT 0,
  status       VARCHAR(16) NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by   BIGINT               DEFAULT NULL,
  deleted      TINYINT     NOT NULL DEFAULT 0,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_order (order_id, deleted),
  KEY idx_review_script (script_id, status),
  KEY idx_review_user (user_id),
  KEY idx_review_dm (dm_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='剧本评价';

DROP TABLE IF EXISTS cm_review_like;
CREATE TABLE cm_review_like (
  id         BIGINT   NOT NULL AUTO_INCREMENT,
  review_id  BIGINT   NOT NULL,
  user_id    BIGINT   NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_like (review_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价点赞';

DROP TABLE IF EXISTS cm_carpool_post;
CREATE TABLE cm_carpool_post (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  post_no         VARCHAR(64) NOT NULL,
  user_id         BIGINT      NOT NULL COMMENT '发帖人',
  title           VARCHAR(128) NOT NULL,
  content         TEXT        NOT NULL,
  script_id       BIGINT               DEFAULT NULL COMMENT '目标剧本（可为空=随意）',
  play_date       DATE                 DEFAULT NULL,
  time_slot_id    BIGINT               DEFAULT NULL,
  need_players    INT         NOT NULL DEFAULT 1 COMMENT '还缺几人',
  contact         VARCHAR(128)         DEFAULT NULL COMMENT '联系方式',
  status          VARCHAR(16) NOT NULL DEFAULT 'RECRUITING' COMMENT 'RECRUITING招募中/FULL已满/CLOSED已关闭/CANCELLED已取消',
  expire_at       DATETIME             DEFAULT NULL,
  view_count      INT         NOT NULL DEFAULT 0,
  reply_count     INT         NOT NULL DEFAULT 0,
  top_flag        TINYINT     NOT NULL DEFAULT 0,
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by      BIGINT               DEFAULT NULL,
  deleted         TINYINT     NOT NULL DEFAULT 0,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_carpool_no (post_no),
  KEY idx_carpool_status (status, created_at),
  KEY idx_carpool_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼车广场帖子';

DROP TABLE IF EXISTS cm_carpool_reply;
CREATE TABLE cm_carpool_reply (
  id         BIGINT   NOT NULL AUTO_INCREMENT,
  post_id    BIGINT   NOT NULL,
  user_id    BIGINT   NOT NULL,
  content    VARCHAR(500) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted    TINYINT  NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_reply_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼车帖回复';

-- -----------------------------------------------------------------------------
-- 10. 系统与统计
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS sys_config;
CREATE TABLE sys_config (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  config_key   VARCHAR(64) NOT NULL,
  config_value VARCHAR(500) NOT NULL,
  config_name  VARCHAR(64) NOT NULL,
  config_group VARCHAR(32) NOT NULL DEFAULT 'COMMON',
  value_type   VARCHAR(16) NOT NULL DEFAULT 'STRING' COMMENT 'STRING/INT/BOOL/DECIMAL/JSON',
  editable     TINYINT     NOT NULL DEFAULT 1,
  remark       VARCHAR(255)         DEFAULT NULL,
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by   BIGINT               DEFAULT NULL,
  deleted      TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_key (config_key, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置（业务规则可配置项）';

DROP TABLE IF EXISTS sys_oper_log;
CREATE TABLE sys_oper_log (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  trace_id    VARCHAR(64)          DEFAULT NULL,
  user_id     BIGINT               DEFAULT NULL,
  username    VARCHAR(64)          DEFAULT NULL,
  module      VARCHAR(32)          DEFAULT NULL,
  operation   VARCHAR(128)         DEFAULT NULL,
  method      VARCHAR(255)         DEFAULT NULL,
  request_uri VARCHAR(255)         DEFAULT NULL,
  http_method VARCHAR(16)          DEFAULT NULL,
  params      TEXT                 COMMENT '脱敏后的请求参数',
  result_code INT                  DEFAULT NULL,
  duration_ms BIGINT               DEFAULT NULL,
  success     TINYINT     NOT NULL DEFAULT 1,
  error_msg   VARCHAR(1000)        DEFAULT NULL,
  ip          VARCHAR(64)          DEFAULT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_log_user (user_id),
  KEY idx_log_time (created_at),
  KEY idx_log_trace (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

DROP TABLE IF EXISTS sys_message;
CREATE TABLE sys_message (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      NOT NULL COMMENT '接收人',
  msg_type   VARCHAR(32) NOT NULL COMMENT 'GROUP_FORMED/GROUP_DISSOLVED/ORDER_PAID/SESSION_REMIND/COUPON_EXPIRE',
  title      VARCHAR(128) NOT NULL,
  content    VARCHAR(500) NOT NULL,
  biz_id     BIGINT               DEFAULT NULL,
  read_flag  TINYINT     NOT NULL DEFAULT 0,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted    TINYINT     NOT NULL DEFAULT 0,
  created_by    BIGINT               DEFAULT NULL,
  updated_by    BIGINT               DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_msg_user (user_id, read_flag, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';

DROP TABLE IF EXISTS st_daily_stat;
CREATE TABLE st_daily_stat (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  stat_date         DATE        NOT NULL COMMENT '统计日期',
  session_count     INT         NOT NULL DEFAULT 0 COMMENT '场次数',
  finished_count    INT         NOT NULL DEFAULT 0 COMMENT '已完成场次',
  seat_total        INT         NOT NULL DEFAULT 0 COMMENT '总座位',
  seat_sold         INT         NOT NULL DEFAULT 0 COMMENT '已售座位',
  occupancy_rate    DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '上座率%',
  order_count       INT         NOT NULL DEFAULT 0 COMMENT '订单数',
  paid_order_count  INT         NOT NULL DEFAULT 0,
  revenue           DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '营业额（实付-退款）',
  refund_amount     DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  new_member_count  INT         NOT NULL DEFAULT 0,
  consume_members   INT         NOT NULL DEFAULT 0 COMMENT '当日消费会员数',
  repeat_members    INT         NOT NULL DEFAULT 0 COMMENT '当日复购会员数（累计场次>1）',
  repeat_rate       DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '复购率%',
  created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日经营统计快照';

SET FOREIGN_KEY_CHECKS = 1;
