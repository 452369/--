-- 压测数据清理：只删除 remark 以 loadtest- 开头的订单及其关联数据。
-- 执行前请确认当前库是测试库，且已经备份。

CREATE TEMPORARY TABLE tmp_loadtest_orders AS
SELECT id FROM od_order WHERE remark LIKE 'loadtest-%';

SELECT COUNT(*) AS loadtest_order_count FROM tmp_loadtest_orders;

DELETE FROM cm_review_like
WHERE review_id IN (
    SELECT r.id FROM cm_review r
    JOIN tmp_loadtest_orders o ON o.id = r.order_id
);

DELETE FROM cm_review
WHERE order_id IN (SELECT id FROM tmp_loadtest_orders);

DELETE FROM od_order_player
WHERE order_id IN (SELECT id FROM tmp_loadtest_orders);

DELETE FROM od_payment_record
WHERE order_id IN (SELECT id FROM tmp_loadtest_orders);

DELETE FROM od_refund_record
WHERE order_id IN (SELECT id FROM tmp_loadtest_orders);

DELETE FROM sys_message
WHERE msg_type IN ('ORDER_PAID', 'ORDER_REFUNDED')
  AND biz_id IN (SELECT id FROM tmp_loadtest_orders);

DELETE FROM od_order
WHERE id IN (SELECT id FROM tmp_loadtest_orders);

DROP TEMPORARY TABLE tmp_loadtest_orders;
