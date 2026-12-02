-- =============================================================================
-- 本地免 Docker 初始化脚本（用 root 账号执行一次即可）
--   mysql -uroot -p < deploy/sql/init-local-db.sql
-- 作用：创建业务库 + 专用应用账号（后端使用该账号，无需 root）
-- 说明：表结构与初始数据**不需要**在这里导入，由后端启动时的 Flyway 自动执行
-- =============================================================================
CREATE DATABASE IF NOT EXISTS jubensha_store
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'jubensha'@'localhost' IDENTIFIED BY 'juben123456';
CREATE USER IF NOT EXISTS 'jubensha'@'%' IDENTIFIED BY 'juben123456';

GRANT ALL PRIVILEGES ON jubensha_store.* TO 'jubensha'@'localhost';
GRANT ALL PRIVILEGES ON jubensha_store.* TO 'jubensha'@'%';
FLUSH PRIVILEGES;
