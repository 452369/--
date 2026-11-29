# 上线部署清单（Go-Live Checklist）

> 目标形态：一台 2C4G 云服务器跑 Docker（MySQL 8 / Redis 7 / 后端），Nginx 托管两个前端静态站点并反代 `/api`，全程 HTTPS。

## 0. 前置条件（缺一不可）

- [ ] 云服务器一台（2C4G 起步，Ubuntu 22.04 / Debian 12 均可）
- [ ] 域名一个，**完成 ICP 备案**（国内服务器硬要求，约 1-2 周）
- [ ] 两个三级域名解析到服务器 IP：`h5.example.com`（玩家端）、`admin.example.com`（管理端）
- [ ] 服务器装好 Docker + Docker Compose

## 1. 部署后端

```bash
# 服务器目录约定
/opt/jubensha/            # 项目根
├── .env                  # 从 scripts/deploy/.env.prod.example 复制修改
├── docker-compose.yml    # 仓库根的 compose 文件
├── backend/jubensha-store.jar
├── frontend/player/dist  # 玩家端构建产物
├── frontend/admin/dist   # 管理端构建产物
├── scripts/backup-db.sh
└── backups/ logs/
```

```bash
# 1.1 生成强密钥（.env 里 JWT_SECRET 用）
openssl rand -base64 48

# 1.2 本地构建后上传（或服务器上构建）
mvn -DskipTests package          # 得到 target/jubensha-store.jar
cd frontend/player && pnpm build # 得到 dist/
cd frontend/admin  && pnpm build

# 1.3 启动（compose 里 backend 用 SPRING_PROFILES_ACTIVE=prod）
docker compose up -d
docker compose ps        # 三个容器 healthy
```

prod 档已内置的安全基线（无需额外操作）：
- `JWT_SECRET` / `CORS_ORIGINS` 未配置会**直接启动失败**（fail-fast）
- Swagger / api-docs 关闭；actuator 只留 `/health` 且不展示细节
- Flyway 自动建库建表 + 基础种子（角色/权限/等级/储值规则模板）

## 2. 初始化数据（对外开放前）

```bash
# 2.1 清空演示数据（爬取剧本/假订单/假用户全清，只留 admin）
docker exec -i jbs-mysql mysql -uroot -p'<DB_PASSWORD>' jubensha_store < scripts/deploy/reset-demo-data.sql

# 2.2 【必做】立刻改掉 admin 的 123456
#     登录 https://admin.example.com -> 个人中心 -> 修改密码
# 2.3 按真实门店录入：房间、时段、剧本、DM、储值规则、优惠券
```

## 3. Nginx + HTTPS

```bash
sudo apt install nginx certbot python3-certbot-nginx
sudo cp scripts/deploy/nginx.conf.example /etc/nginx/sites-available/jubensha
# 把模板里的 example.com 换成真实域名、root 路径对齐后：
sudo ln -s /etc/nginx/sites-available/jubensha /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
# 签证书（自动改写 80->443 跳转）
sudo certbot --nginx -d h5.example.com -d admin.example.com
```

- 防火墙只开 `80 / 443 / 22`，**8080/3306/6379 不对公网**
- 证书 90 天有效，certbot 装好后自带自动续期 timer，`certbot renew --dry-run` 验证

## 4. 备份与守护

```bash
sudo chmod +x /opt/jubensha/scripts/backup-db.sh
crontab -e   # 加一行：
# 0 3 * * * /opt/jubensha/scripts/backup-db.sh >> /opt/jubensha/logs/backup.log 2>&1
```

- 进程守护：compose 已配 `restart: unless-stopped`，机器重启自动拉起
- 恢复演练：`gunzip < xxx.sql.gz | docker exec -i jbs-mysql mysql -uroot -p... jubensha_store`

## 5. 支付（当前形态：到店付）

- 线上不接任何支付通道；订单支付方式 = 到店支付，由门店在管理端确认收款
- 后续若办下营业执照：申请微信支付商户号 -> 拿到 `mchid + APIv3 证书密钥` -> 按 `PayService` 抽象接 JSAPI/Native，密钥只进服务器环境变量

## 6. 上线自检（全过才算完成）

- [ ] 手机流量（非 WiFi）访问 H5：首页可开、注册 -> 登录 -> 浏览剧本全通
- [ ] 浏览器地址栏是 `https://` 且无证书告警；http 访问 301 跳 https
- [ ] `https://admin.example.com/api/v3/api-docs` 返回 404（Swagger 已关）
- [ ] 注册接口连点 11 次，第 11 次返回「注册过于频繁」
- [ ] admin 用新密码登录；player01 等演示账号已无法登录
- [ ] 服务器 `ss -tlnp` 只有 22/80/443 对外
- [ ] 手动触发一次备份脚本，backups/ 里有当天的 .sql.gz
