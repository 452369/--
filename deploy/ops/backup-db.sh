#!/usr/bin/env bash
# =============================================================================
# 数据库每日备份（部署在服务器上，cron 每天凌晨 3 点执行）
#
#   crontab -e 添加：
#   0 3 * * * /opt/jubensha/deploy/ops/backup-db.sh >> /opt/jubensha/data/logs/backup.log 2>&1
#
# 保留最近 7 天，超期自动删除。
# =============================================================================
set -euo pipefail

BACKUP_DIR="/opt/jubensha/backups"
DB_NAME="jubensha_store"
DB_CONTAINER="jbs-mysql"
DB_USER="root"
# 从 .env 读取密码（避免明文写进脚本）
DB_PASSWORD="$(grep -E '^DB_PASSWORD=' /opt/jubensha/.env | cut -d= -f2-)"

mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d_%H%M%S)"
FILE="$BACKUP_DIR/${DB_NAME}_${STAMP}.sql.gz"

docker exec "$DB_CONTAINER" mysqldump -u"$DB_USER" -p"$DB_PASSWORD" \
  --single-transaction --routines --triggers "$DB_NAME" | gzip > "$FILE"

# 只留 7 天
find "$BACKUP_DIR" -name "${DB_NAME}_*.sql.gz" -mtime +7 -delete

echo "[$(date '+%F %T')] 备份完成: $FILE ($(du -h "$FILE" | cut -f1))"
