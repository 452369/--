-- =============================================================================
-- V5: 订单核销码（入场凭证）
--   支付成功即生成 8 位核销码，玩家在订单详情出示二维码，门店扫码/输码核销。
--   与场次级「开台」区分：开台 = 整场开始；核销 = 单个玩家到场。
-- =============================================================================
ALTER TABLE od_order
    ADD COLUMN checkin_code VARCHAR(16) NULL COMMENT '核销码（支付成功后生成，8 位）' AFTER status,
    ADD COLUMN checked_in_at DATETIME NULL COMMENT '核销时间' AFTER checkin_code,
    ADD COLUMN checked_in_by BIGINT NULL COMMENT '核销操作人' AFTER checked_in_at;

-- 历史已支付订单补码（一次性回填，业务侧生成的是去掉易混字符的 8 位码）
UPDATE od_order
SET checkin_code = UPPER(SUBSTRING(MD5(CONCAT(order_no, id, RAND())), 1, 8))
WHERE status IN ('PAID', 'COMPLETED')
  AND checkin_code IS NULL;

CREATE UNIQUE INDEX uk_order_checkin_code ON od_order (checkin_code);
