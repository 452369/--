-- =============================================================================
-- 上线前清空演示数据（在 Flyway 建库+种子之后、对外开放之前执行一次）
--
-- 使用：mysql -u<用户> -p jubensha_store < reset-demo-data.sql
-- 警告：此脚本清空所有演示业务数据，只保留 admin 账号与等级/储值规则模板。
--       本地开发环境【不要】执行，否则演示数据全没。
-- =============================================================================

-- 0) 保险：确认连的是要上线的库（结果应只有一个且是目标库）
SELECT DATABASE();

SET FOREIGN_KEY_CHECKS = 0;

-- 1) 演示用户：只保留 admin(id=1)
DELETE FROM sys_user_role  WHERE user_id <> 1;
DELETE FROM sys_message    WHERE user_id <> 1;
DELETE FROM mk_member_coupon WHERE user_id <> 1;
DELETE FROM mm_member      WHERE user_id <> 1;
DELETE FROM sys_user       WHERE id <> 1;

-- 2) 演示业务数据
TRUNCATE TABLE od_order_player;
TRUNCATE TABLE od_payment_record;
TRUNCATE TABLE od_refund_record;
TRUNCATE TABLE od_order;
TRUNCATE TABLE gp_group_member;
TRUNCATE TABLE gp_group;
TRUNCATE TABLE cm_review_like;
TRUNCATE TABLE cm_review;
TRUNCATE TABLE cm_carpool_reply;
TRUNCATE TABLE cm_carpool_post;
TRUNCATE TABLE mm_balance_flow;
TRUNCATE TABLE mm_points_flow;
TRUNCATE TABLE dm_schedule;
TRUNCATE TABLE op_session;
TRUNCATE TABLE st_daily_stat;
TRUNCATE TABLE sys_oper_log;
TRUNCATE TABLE mk_coupon;
TRUNCATE TABLE mk_member_coupon;
TRUNCATE TABLE sys_message;

-- 3) 演示剧本（165CLUB 爬取 + 种子本）与状态流水：上线后由门店自己录入
TRUNCATE TABLE sc_script_status_record;
TRUNCATE TABLE sc_script;

-- 4) DM 档案：dm_* 是演示账号，档案随用户一起清
TRUNCATE TABLE dm_profile;

-- 5) 房间/时段：演示值清掉，门店按实际包间与营业时段录入
TRUNCATE TABLE op_room;
TRUNCATE TABLE op_time_slot;

-- 6) 主键归位（可选，避免新数据 ID 从大数开始）
ALTER TABLE sys_user   AUTO_INCREMENT = 2;
ALTER TABLE mm_member  AUTO_INCREMENT = 1;
ALTER TABLE sc_script  AUTO_INCREMENT = 1;
ALTER TABLE od_order   AUTO_INCREMENT = 1;

SET FOREIGN_KEY_CHECKS = 1;

-- 7) 自检：以下查询应全部为 0（admin 除外）
SELECT (SELECT COUNT(*) FROM sys_user)      AS users_should_be_1,
       (SELECT COUNT(*) FROM sc_script)     AS scripts_should_be_0,
       (SELECT COUNT(*) FROM od_order)      AS orders_should_be_0,
       (SELECT COUNT(*) FROM gp_group)      AS groups_should_be_0;

-- 8) 上线前最后一步（脚本外手工执行）：修改 admin 密码！
--    UPDATE sys_user SET password='<新BCrypt哈希>' WHERE id=1;
--    BCrypt 哈希可用管理端「个人中心-修改密码」或后端 BCryptPasswordEncoder 生成。
