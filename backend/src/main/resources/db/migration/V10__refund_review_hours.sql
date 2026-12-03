-- =============================================================================
-- V10: 退款审核时限配置
--   背景：订单进入「退款中(REFUNDING)」后，用户端需要展示预计处理时间。
--         做成系统配置便于门店按实际情况调整（默认 48 小时）。
--   幂等：INSERT IGNORE + uk_config_key(config_key, deleted)，已有值不覆盖。
-- =============================================================================
INSERT IGNORE INTO sys_config (config_key, config_value, config_name, config_group, value_type, remark)
VALUES ('refund.review.hours', '48', '退款审核时限(小时)', 'ORDER', 'INT', '用户端展示「预计 X 小时内处理」，管理端可调整');
