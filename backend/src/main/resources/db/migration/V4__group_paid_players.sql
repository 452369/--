-- =============================================================================
-- V4: 拼局「报名即支付」改造
--   背景：原流程是满员后才给每个成员生成订单，成团→支付之间没有任何约束，
--         超时未付的成员既不释放名额，也让拼局永久卡在 PENDING_PAY。
--   改动：报名/发起时立即生成待支付订单；新增 paid_players 统计已付人数，
--         满员且全员已付才锁定场次。
-- =============================================================================
ALTER TABLE gp_group
    ADD COLUMN paid_players INT NOT NULL DEFAULT 0 COMMENT '已支付人数（名额锁定以支付为准）' AFTER current_players;

UPDATE gp_group g
SET g.paid_players = (SELECT COUNT(*)
                      FROM gp_group_member m
                      WHERE m.group_id = g.id
                        AND m.status = 'PAID'
                        AND m.deleted = 0);

INSERT INTO sys_config (config_key, config_value, config_name, config_group, value_type, editable, remark)
VALUES ('group.pay.mode', 'PREPAY', '拼局支付模式', 'GROUP', 'STRING', 1,
        'PREPAY=报名即付（默认）/ AFTER_FORMED=成团后付');
