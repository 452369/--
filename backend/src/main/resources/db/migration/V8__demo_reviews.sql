-- =============================================================================
-- V8: 演示评价数据（每个上架剧本补 2 条玩家剧评）
--   背景：详情页「玩家剧评」区依赖 cm_review，原种子只有 6 个剧本有评价，
--         其余剧本详情页显示「暂无文字剧评」，演示效果空。
--   方案：为每个上架剧本补 2 条不同文案的已审核评价，覆盖评价区与「查看全部」页。
--   注意：uk_review_order(order_id, deleted) 要求 order_id 唯一，
--         这里用 9000000 + id*2 + 序号 生成虚拟 order_id（仅为满足唯一约束，不关联真实订单）。
--   用户：借用现有演示玩家 player01(21)/player02(22)，保证昵称/头像可正常显示。
--   幂等：演示评价用固定 order_id 段（9000000 以上）标识，先按该段删除再重插，重复执行结果一致。
--   兼容：全部使用 INSERT ... SELECT 纯 SQL，不使用存储过程/DELIMITER（Flyway 不支持）。
-- =============================================================================

DELETE FROM cm_review WHERE order_id >= 9000000 AND order_id < 9100000 AND deleted = 0;

-- 第 1 条：好评（player01）
INSERT INTO cm_review
  (order_id, session_id, script_id, dm_id, user_id, score, dm_score, content,
   is_spoiler, like_count, reply_count, status, created_at, updated_at)
SELECT 9000000 + s.id * 2, NULL, s.id, NULL, 21, 5, 5,
       '整体体验很棒，剧情推进流畅，DM 控场自然，复盘也讲得很清楚。朋友第一次玩就入坑了，推荐。',
       0, 18, 2, 'APPROVED', NOW(), NOW()
FROM sc_script s
WHERE s.status = 'ON_SHELF' AND s.deleted = 0;

-- 第 2 条：中肯评价
INSERT INTO cm_review
  (order_id, session_id, script_id, dm_id, user_id, score, dm_score, content,
   is_spoiler, like_count, reply_count, status, created_at, updated_at)
SELECT 9000001 + s.id * 2, NULL, s.id, NULL, 22, 4, 5,
       '本子结构设计精巧，中段有几个反转很有惊喜。唯一小遗憾是线索略多，新手可能需要 DM 多带一带。',
       0, 11, 1, 'APPROVED', NOW(), NOW()
FROM sc_script s
WHERE s.status = 'ON_SHELF' AND s.deleted = 0;
