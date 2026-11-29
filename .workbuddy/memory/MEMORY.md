# 剧本杀门店预约管理系统（毕设）— 项目长期备忘

## 上线计划（2026-10-20 用户确认）
- 决定按 P0→P1→P2 全部整改上线；支付选型=微信支付（已向用户说明：个人付款码不能用于商户接入，需营业执照申请商户号 + APIv3 密钥，密钥由用户自己填，不能发给 AI）
- 通知渠道决策（短信 vs 砍文案）未定；支付未落地前建议先做「到店付」模式 + 支付接口抽象留位

## 环境与启动
- Windows 11；MySQL 5.7（root/452369，库 `jubensha_store`，无外键约束）
- 后端：Spring Boot 3.2.5 / Java 17 / MyBatis-Plus；前端：player(Vant4 深色, 5173) / admin(AntD4 浅色, 5174)
- JDK17 = `C:/Program Files/BellSoft/LibericaJDK-17`（PATH 里的 java 是 1.8，直接 `java -jar` 会 UnsupportedClassVersionError）
- 启动后端必须带：
  `SPRING_PROFILES_ACTIVE=local FLYWAY_ENABLED=false DB_USERNAME=root DB_PASSWORD=452369` + `--server.port=8080`
  （不传 DB_PASSWORD 默认 root123456 → Access denied；Flyway 9 不兼容 MySQL 5.7，必须关）
- Maven：`"/d/apache-maven-3.9.9-bin/apache-maven-3.9.9/bin/mvn.cmd" -f <pom> -DskipTests package`；改完 Java 立即编译并用时间戳/javap 确认 class 已更新
- 账号：admin / manager / staff01 / dm_chen… / player01~16，初始密码均为 123456

## 数据资产
- `sc_script`：source='SEED'（历史 14 条）/'165CLUB'（爬取真实数据）。**上架剧本 165 条全部真实**
  - 4 条种子剧本补了真实封面（backend/uploads/covers/seed-{id}.jpg）；其余 10 条站点搜不到 → OFF_SHELF（历史订单/场次/评价仍可读，`ScriptService.require()` 不过滤状态）
  - 封面统一存 `backend/uploads/covers/`，DB 用 `/api/v1/files/covers/x.jpg`（两端共用；玩家端 public 里没有这个目录）
- 爬虫脚本在 `scripts/crawl/`：crawl_165.py / build_sql.py / compress_covers.py / fill_seed_covers.py / gen_group_community.py
  - 165club 两套模板（老本"游戏人数/题材"，新本"人数/类型"），新模板无难度时长；封面靠站内搜索 `/search/?keyword=` 拿
- 演示数据：32 拼局 + 26 社区帖（gen_group_community.py --apply 可重建，幂等）
  - **必须满足**：`gp_group.current_players` == 有效成员数(JOINED/PAID)；状态配比 20 招募/7 成团/5 锁定；player01 只参与少数几局（否则广场全是「已报名」）

## 已知的关键坑（勿重复踩）
- **H5 返回键兜底**：`utils/navigation.ts` 装了哨兵守卫（启动 push 同 URL 哨兵 + popstate 判 `history.state.back==null` → 补哨兵并回首页）。判据别用「路由是否变化」——Vue Router 的 popstate 导航可能同步完成，afterEach 先于你的 handler 跑，会误判成栈底。NavBar 返回统一走 `goBack(router)`
- 前端发 `needPlayers`，后端 DTO 是 `players`（Jackson 静默忽略 → "请填写人数"）
- 评价/社区 VO 字段是 `userNickname/userAvatar`，前端要用 `utils/user.ts#userNameOf/toAvatarItem`，直接读 `nickname` 会显示「匿名玩家」
- Vant 按需引入会在运行时注入 `:root{--van-*}` 覆盖主题 → theme-vant.css 根变量必须用 `:root:root`
- 首页横轨 `scroll-snap-type:x mandatory` 会吃掉 padding-left，要配 `scroll-padding-left`
- Git Bash 调 node 传 `/groups` 会被转成 Windows 路径 → `MSYS_NO_PATHCONV=1`
- 截图/巡检脚本放 `C:/Users/wowud/.workbuddy/binaries/node/workspace/`（有 puppeteer-core，ESM 不认 NODE_PATH），CDP 走 9222
- MySQL 5.7 索引键长 767 限制：varchar(512) utf8mb4 不能建唯一索引
- 疑似列丢失先数 th/td 数量再下结论（1366 宽 < 列宽和，是视觉截断）

## 修改后的验证套路
1. 数据一致性 SQL：current_players vs 成员数、孤儿成员、重名剧本、悬空引用
2. 接口层：curl + 登录 token 抽查关键字段（roomName/members/userNickname）
3. 前端：`scripts/shots/shot.mjs` 截图 + `sweep.mjs` 全路由巡检（console error / 破图 / 骨架屏卡死）
4. 备份：改动前 `scripts/backup/` 里 mysqldump 相关表
