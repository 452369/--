-- =============================================================================
-- V9: 退款申请单（用户申请 -> 门店审核 -> 通过后才真正退款）
--   背景：原退款接口点一下就立即执行退款，缺少门店确认环节；剧本杀的名额、
--         DM 排期、违约金规则都需要门店把关，不能纯自动。
--   方案：新增独立申请单表，订单主状态不动；申请期间订单仍为 PAID、名额不释放，
--         门店审核通过后复用原 refund() 执行退款。
--   并发控制：不设数据库唯一键（软删除多行会与 (order_id,deleted) 唯一键冲突），
--         完全由业务层 apply() 查 PENDING 状态 + 同步方法保证「一单同时只有一条待审申请」。
--         历史申请（撤回/拒绝/通过）保留为普通行，靠 status 区分，可重复申请。
-- =============================================================================
CREATE TABLE IF NOT EXISTS od_refund_request (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  order_id     BIGINT       NOT NULL COMMENT '订单ID',
  user_id      BIGINT       NOT NULL COMMENT '申请人',
  script_id    BIGINT                DEFAULT NULL COMMENT '剧本ID（冗余便于审核列表展示）',
  order_no     VARCHAR(64)           DEFAULT NULL COMMENT '订单号（冗余便于审核列表展示）',
  reason       VARCHAR(200) NOT NULL COMMENT '退款原因',
  amount       DECIMAL(10,2)         DEFAULT NULL COMMENT '申请时预估实退金额（快照）',
  fee          DECIMAL(10,2)         DEFAULT NULL COMMENT '申请时预估违约金（快照）',
  status       VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待审/APPROVED已通过/REJECTED已拒绝/CANCELLED已撤回',
  review_by    BIGINT                DEFAULT NULL COMMENT '审核人',
  review_at    DATETIME              DEFAULT NULL COMMENT '审核时间',
  review_note  VARCHAR(200)          DEFAULT NULL COMMENT '审核备注（拒绝原因）',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by   BIGINT                DEFAULT NULL,
  updated_by   BIGINT                DEFAULT NULL,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_order_status (order_id, status),
  KEY idx_status (status, created_at),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款申请单';
