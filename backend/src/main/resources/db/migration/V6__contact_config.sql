-- =============================================================================
-- V6: 门店联系方式配置（联系门店 / 联系客服面板）
--   背景：玩家端「联系门店 / 联系客服」面板需要门店名称、电话、地址、营业时间，
--         以及客服电话、微信、服务时间；这些属于可运营内容，放 sys_config 便于管理端热更新。
--   注意：这批配置原先被追加进 V2__seed_data.sql（已执行过的迁移不可修改，否则
--         Flyway validate-on-migrate 会因 checksum 不一致导致启动失败），故独立成 V6。
--   幂等：INSERT IGNORE + uk_config_key(config_key, deleted)，
--         已有同名配置的库（含管理员手工改过的值）不会被覆盖。
-- =============================================================================
INSERT IGNORE INTO sys_config (config_key, config_value, config_name, config_group, value_type, remark)
VALUES ('contact.store.name', '谜局剧本杀 · 观音桥店', '门店名称', 'CONTACT', 'STRING', '联系门店面板展示'),
       ('contact.store.phone', '023-6688 1234', '门店电话', 'CONTACT', 'STRING', 'tel: 拨号使用'),
       ('contact.store.address', '江北区观音桥步行街 8 号', '门店地址', 'CONTACT', 'STRING', '联系门店面板展示'),
       ('contact.store.hours', '10:00 - 次日 02:00', '营业时间', 'CONTACT', 'STRING', '联系门店面板展示'),
       ('contact.service.phone', '400-800-1234', '客服电话', 'CONTACT', 'STRING', '联系客服面板展示'),
       ('contact.service.wechat', 'miju_service', '客服微信', 'CONTACT', 'STRING', '联系客服面板展示'),
       ('contact.service.hours', '每日 10:00 - 22:00', '客服服务时间', 'CONTACT', 'STRING', '联系客服面板展示');
