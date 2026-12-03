# 剧本杀门店预约管理系统

> 基于 Spring Boot 3 + Vue 3 的前后端分离门店运营平台，覆盖 **剧本管理 — 拼局约本 — DM 排班 — 会员营销 — 玩家社区 — 经营统计** 六大业务闭环。

[![Java](https://img.shields.io/badge/Java-17-blue)]() [![Spring Boot](https://img.shields.io/badge/SpringBoot-3.2.5-green)]() [![MySQL](https://img.shields.io/badge/MySQL-8.0-orange)]() [![Vue](https://img.shields.io/badge/Vue-3.4-42b883)]()

---

## 1. 项目简介

玩家端解决「想玩本但凑不齐人、信息不透明」，门店端解决「DM 排班冲突、空场率高、会员复购弱、经营数据缺失」。系统通过以下三个机制形成业务闭环：

| 机制 | 实现位置 | 说明 |
|------|----------|------|
| 拼局成局状态机 | `com.jubensha.store.group.statemachine.GroupStateMachine` | 7 状态 13 条迁移，满员自动锁局、到期自动解散/转整车 |
| DM 时段冲突检测 | `com.jubensha.store.dm.service.DmScheduleConflictChecker` | 区间重叠算法 + 可配置休息间隔，支持跨天午夜场 |
| 积分与优惠券规则引擎 | `com.jubensha.store.order.service.settlement.SettlementEngine` | 策略模式串行计算，产出可解释的结算明细 |

---

## 2. 技术栈

**后端**：Spring Boot 3.2.5 · Java 17 · Maven · MyBatis-Plus 3.5.7 · MySQL 8.0 · Redis 7 · Spring Security 6 + JWT(jjwt 0.12) · SpringDoc OpenAPI 3 · Flyway · Lombok · MapStruct · JUnit 5 + Mockito

**前端**：Vue 3.4 + TypeScript + Vite 5；玩家端 H5 使用 Vant 4（沉浸式深色主题），管理端 PC 使用 Ant Design Vue 4 + ECharts 5（专业浅色主题）

**部署**：Docker Compose 一键启动 MySQL / Redis / 后端

---

## 3. 目录结构

```
.
├── backend/                          # Spring Boot 后端（纯源码，无运行期产物）
│   ├── src/main/java/com/jubensha/store/
│   │   ├── common/                   # 基础设施：Result/ErrorCode/异常/安全/状态机/锁/切面
│   │   ├── auth/    user/            # 认证、RBAC
│   │   ├── script/  group/           # 剧本库、拼局
│   │   ├── order/   session/         # 订单支付（含结算引擎）、场次
│   │   ├── dm/      member/          # DM 排班、会员储值积分
│   │   ├── marketing/ community/     # 优惠券、评价与拼车广场
│   │   ├── statistics/ system/       # 经营统计、系统配置与日志
│   │   └── JuBenShaApplication.java
│   ├── src/main/resources/
│   │   ├── application.yml           # 主配置（全部支持环境变量覆盖）
│   │   └── db/migration/             # Flyway：V1 建表、V2 种子数据、V3~V7 增量（权限/拼局支付/核销码/联系方式/品牌名）
│   ├── src/test/java/                # 核心业务单测
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── player/                       # 玩家端 H5（Vant）
│   └── admin/                        # 管理端 PC（Ant Design Vue + ECharts）
├── deploy/                           # 部署编排：只放"跑起来"需要的东西
│   ├── docker-compose.yml            # mysql + redis + backend
│   ├── .env.example · .env.prod.example
│   ├── nginx/nginx.conf.example
│   ├── sql/                          # 建库脚本、演示数据重置
│   └── ops/backup-db.sh
├── docs/                             # 交付文档 01~08
│   ├── assets/                       # 文档配图
│   └── archive/                      # 需求评审期资料
├── tools/                            # 开发期工具，不进任何交付包
│   ├── crawl/  loadtest/  screenshots/  db/  db-dumps/  verify/
├── data/                             # 运行期数据（git 忽略）
│   ├── uploads/                      # 头像 / 剧本封面
│   └── logs/
├── scripts/                          # 只保留可执行入口
│   ├── start-local.ps1               # 后端（无 Redis 模式）
│   ├── start-frontends.ps1           # 两个前端 dev server
│   ├── build.ps1                     # 全量构建
│   ├── package-release.ps1           # 产出可运行发布包
│   └── package-delivery.ps1          # 产出毕设交付包
├── dist/                             # 打包产物（git 忽略）
└── README.md
```

---

## 4. 快速开始

### 4.1 一键启动（推荐）

```bash
cp deploy/.env.example deploy/.env            # Windows: copy deploy\.env.example deploy\.env
docker compose -f deploy/docker-compose.yml up -d
docker compose -f deploy/docker-compose.yml logs -f backend
```

启动完成后：

| 地址 | 说明 |
|------|------|
| http://localhost:8080/swagger-ui.html | OpenAPI 接口文档（按模块分组） |
| http://localhost:8080/actuator/health | 健康检查 |
| localhost:3306 / localhost:6379 | MySQL / Redis |

Flyway 会自动按序执行 `V1__init_schema.sql`（33 张表）→ `V7__brand_name.sql`（角色权限、14 个剧本、4 名 DM、会员与流水、近 14 天统计样本，以及后续增量：玩家自助退款权限、拼局报名即付、订单核销码、门店联系方式、品牌名统一）。

### 4.2 无 Docker / 无 Redis（本机最快启动）

不需要 Docker，也不需要安装 Redis：项目内置了键值存储抽象 `KeyValueStore`，设置 `app.redis.enabled=false`（`local` 配置档已默认关闭）时自动切换为 **JVM 内存实现**——幂等、分布式锁、令牌黑名单、缓存的语义与 Redis 模式完全一致，仅不适用于多实例部署。

**第 1 步 · 准备数据库**（只需一次，会提示你输入 MySQL root 密码，密码不会经过本项目）

```powershell
cd "D:\User\Files\WorkeSpace\DSHarness\毕设"
Get-Content .\deploy\sql\init-local-db.sql -Raw | mysql -uroot -p
```

> PowerShell 不支持 `<` 输入重定向，所以必须用管道写法。
> 该脚本只创建库与专用账号（`jubensha / juben123456`），**33 张表与种子数据由 Flyway 在后端启动时自动执行**。

**第 2 步 · 启动后端**（Flyway 自动建表 + 导数据，日志出现 `Successfully applied 7 migrations` 即成功）

```powershell
.\scripts\start-local.ps1
```

> **⚠️ MySQL 5.7 用户必读**：Flyway 社区版 9.x 起**已不再支持 MySQL 5.7**
> （报错 `Flyway Teams Edition or MySQL upgrade required`），而 Spring Boot 3.2 又要求 Flyway 9.x。
> 若你本机只有 5.7，改用「手工导入一次 + 关闭 Flyway」：
>
> ```powershell
> .\tools\db\import-local-schema.ps1    # 导入 33 张表 + 种子数据（会重置该库）
> .\scripts\start-local.ps1 -SkipFlyway # 关闭 Flyway 启动
> ```
>
> 使用 MySQL 8.0 时**无需**以上步骤，` .\scripts\start-local.ps1 ` 会由 Flyway 自动迁移。

**第 3 步 · 启动前端**（两个独立窗口）

```powershell
.\scripts\start-frontends.ps1
```

| 地址 | 说明 |
|------|------|
| http://localhost:8080/swagger-ui.html | 接口文档（9 个模块分组） |
| http://localhost:5173 | 玩家端 H5 |
| http://localhost:5174 | 管理端 PC |

MySQL 账号/端口不同时：` .\scripts\start-local.ps1 -DbUser root -DbPassword "你的密码" -DbPort 3307 `。

| 模式 | 键值存储实现 | 适用场景 |
|------|--------------|----------|
| `local`（默认档关闭 Redis） | `InMemoryKeyValueStore` | 本地开发、单机部署、演示 |
| `dev` / `prod`（默认开启） | `RedisKeyValueStore` | 多实例部署（幂等与锁跨实例生效） |

### 4.3 本地开发（IDE 调试后端）

```bash
# 1) 只启动中间件
docker compose -f deploy/docker-compose.yml up -d mysql redis

# 2) 启动后端（需 JDK 17）
cd backend
mvn spring-boot:run            # 或 mvn clean package -DskipTests 后 java -jar target/jubensha-store.jar
```

Windows 用户可用 PowerShell 设置环境变量：

```powershell
$env:DB_HOST="localhost"; $env:DB_PASSWORD="你的数据库口令"; $env:REDIS_PASSWORD="你的Redis口令"
cd backend; mvn spring-boot:run
```

### 4.4 启动前端

```bash
# 玩家端 H5 -> http://localhost:5173
cd frontend/player && pnpm install && pnpm dev

# 管理端 PC -> http://localhost:5174
cd frontend/admin  && pnpm install && pnpm dev
```

两个前端均已配置 Vite 代理：`/api` -> `http://localhost:8080`，无需额外跨域配置。

### 4.5 默认账号（初始密码均为 `123456`，**上线前请立即修改**）

| 账号 | 角色 | 可用入口 |
|------|------|----------|
| `admin` | 超级管理员 | 管理端全部功能 |
| `manager` | 店长 | 管理端（除角色权限配置） |
| `staff01` | 店员 | 前台开台、核销、退款 |
| `dm_chen` / `dm_lin` / `dm_zhou` / `dm_su` | DM | 我的排班、场次核销 |
| `player01` ~ `player06` | 玩家 | 玩家端 H5 全部功能 |

---

## 5. 环境变量

完整清单见 `.env.example`。关键项：

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | localhost / 3306 / jubensha_store | MySQL 连接 |
| `DB_USERNAME` / `DB_PASSWORD` | root / **必填，无默认值** | 数据库账号；本地 `dev`/`local` 档保留开发默认值 |
| `REDIS_HOST` / `REDIS_PASSWORD` | localhost / **必填，无默认值** | Redis 连接；本地 `dev`/`local` 档可为空 |
| `REDIS_ENABLED` | true | `false` 时改用 JVM 内存实现，本地无需安装 Redis（`local` 档已默认关闭） |
| `JWT_SECRET` | **必填，无默认值** | **长度必须 ≥ 32 字节；本地档提供 dev-only 值，生产必须替换** |
| `JWT_EXPIRE_SECONDS` | 86400 | 令牌有效期（秒） |
| `CORS_ORIGINS` | **必填，无默认值** | 允许的前端来源（生产 compose 强制注入） |
| `PAY_CHANNEL` | **必填，无默认值（prod）** | 生产禁止 `mock`，本地默认 `mock` |
| `PAY_CALLBACK_SECRET` | **必填，无默认值（prod）** | 支付回调 HMAC-SHA256 验签密钥 |
| `SERVER_PORT` | 8080 | 后端端口 |

业务规则**不写在配置文件里**，而是落在 `sys_config` 表中，可在管理端「系统设置 → 参数配置」热更新（60 秒缓存，保存即失效）：

```
order.pay.timeout.minutes   订单支付超时（分钟）
order.cancel.free.hours     免费取消时间窗（小时）
order.cancel.fee.rate       超时取消费率
group.deadline.hours        拼局默认截止时长（小时）
group.min.players.rate      拼局最低成团比例
group.auto.full.car         未成团是否自动转整车预约
group.lock.advance.hours    开场前锁局提前量（小时）
dm.conflict.rest.minutes    DM 场间最小休息间隔（分钟）
member.points.rate          消费积分兑换比例
member.points.deduct.ratio  积分抵扣比例（积分/元）
member.points.deduct.max.rate 积分最高抵扣比例
member.level.upgrade.mode   会员升级口径（CONSUME/RECHARGE）
```

---

## 6. 统计口径（避免歧义，务必对齐）

| 指标 | 计算口径 | 数据来源 |
|------|----------|----------|
| **营业额** | 已支付订单的**实付金额合计 − 已退款金额**（退款订单按净额计入） | `od_order.paid_amount − refund_amount` |
| **上座率** | 已售座位 ÷ 总座位 × 100%（已取消场次**不计入**分子分母） | `op_session.seat_sold / seat_total` |
| **客单价** | 周期内实付总额 ÷ 已支付订单数 | `od_order` |
| **复购率** | 周期内消费会员中「累计到店场次 > 1」的人数 ÷ 周期内消费会员数 | `mm_member.total_sessions` |
| **热销剧本** | 周期内场次**营收降序**（非场次数），并列时按人次 | `op_session` 聚合 |
| **新增会员** | 周期内 `mm_member.join_at` 落在此区间的人数 | `mm_member` |
| **场次数** | 已生成的履约场次（不含已取消） | `op_session` |
| **拼局成团率** | 已成团/已锁定/已完成 ÷ 全部拼局 | `gp_group` |

> 「会员升级口径」与「复购率口径」可在 `sys_config` 中切换（`member.level.upgrade.mode` / `statistics.repeat.definition`）。

---

## 7. 核心业务规则

1. **拼局发起校验**：剧本必须为上架状态且有库存、人数在 `min_players ~ max_players` 区间、所选时段未被占满（按可用房间数判定）、同一玩家同一时段不可重复报名。
2. **满员自动锁局**：报名后 `current_players == need_players` 立即触发 `FORM_FULL → CREATE_ORDER`，生成场次并为每位成员生成一张待支付订单；全部支付完成后状态机流转到 `LOCKED`。
3. **到期未满员**：由 `group.auto.full.car` 决定转整车预约（发起人包下剩余名额）或自动解散并释放名额。
4. **订单状态**：`PENDING_PAY → PAID → COMPLETED`，以及 `CANCELLED / REFUNDED`。支付回调**三层幂等**：接口层 `@Idempotent` + Redis SETNX、存储层 `od_payment_record.idempotent_key` 唯一索引、业务层状态机前置校验。
5. **DM 排班冲突**：同一 DM 的两条排班满足 `newStart < existEnd + rest && newEnd + rest > existStart` 即判定冲突，返回 **50002** 并在 message 中给出冲突时段；数据库唯一索引 `(dm_id, schedule_date, time_slot_id)` 兜底。
6. **优惠券核销**：校验归属 → 状态 → 有效期 → 门槛（按原价）→ 适用范围（剧本/题材）→ 是否可与等级折扣叠加（不可叠加时自动取更优的一方，并在明细中说明）。
7. **积分与储值**：所有余额/积分变更**只能经过 `MemberService.increase/decrease/changePoints`**，每次变更写流水并保留变更前后快照；扣款优先扣赠送金（不可退），退款只退本金。
8. **评价**：必须关联**已完成订单**，且一个订单只能评价一次（数据库唯一索引兜底）；含剧透的剧评默认折叠，由前端 `SpoilerBlock` 组件处理。

---

## 8. 接口约定

- 统一前缀 `/api/v1`，RESTful 风格
- 统一响应：`{ code, message, data, traceId, timestamp }`，`code=0` 表示成功
- 统一分页请求：`page`(从 1 开始) / `size`(≤500，日历/排班矩阵类查询需要整周数据) / `sortBy` / `sortOrder`
- 统一分页响应：`{ records, total, page, size, pages }`
- 鉴权：`Authorization: Bearer <token>`
- 幂等：写接口（下单、支付、报名、领券、核销、储值、评价）需携带 `X-Idem-Key: <uuid>`
- 错误码集中定义于 `com.jubensha.store.common.enums.ErrorCode`，按模块分段（1xxxx 认证 / 2xxxx 剧本 / 3xxxx 拼局 / 4xxxx 订单 / 5xxxx DM / 6xxxx 会员 / 7xxxx 营销 / 8xxxx 社区 / 9xxxx 基础设施）

完整接口清单见 [docs/03-接口清单.md](docs/03-接口清单.md)，在线文档见 `/swagger-ui.html`。

---

## 9. 测试

```bash
cd backend
mvn test
```

当前共 **61 个测试全部通过**（57 个单元/切片测试 + 4 个上下文装配集成测试）：

| 测试类 | 用例数 | 覆盖点 |
|--------|--------|--------|
| `ApplicationContextTest` | 4 | Spring 容器完整装配、**无循环依赖**、Mapper/安全 Bean、15+ 控制器注册、OpenAPI 生成 |
| `GroupStateMachineTest` | 7 | 拼局状态流转、非法流转 30002、终态、可报名判定 |
| `OrderStateMachineTest` | 5 | 支付、重复支付拦截、超时关闭、退款、完成 |
| `DmScheduleConflictCheckerTest` | 7 | 区间重叠、休息间隔、跨天午夜场、冲突文案 |
| `SettlementEngineTest` | 12 | 会员折扣、券叠加/门槛/范围/已使用、积分上限与取整、应付下限 |
| `MemberServiceTest` | 9 | 赠送金优先扣减、余额不足 60002、积分流水、积分不足 60003 |
| `SecurityHardeningTest` | 7 | 令牌黑名单 fail-fast、公开路径越权、脱敏等安全基线 |
| `OrderRefundTest` | 2 | 退款违约金计算、实退金额边界 |
| `AuthLogoutTest` | 3 | 登出黑名单、重复登出幂等 |
| `ReviewPageTest` | 3 | 评价分页与剧透折叠 |
| `StatisticsRepeatTest` | 2 | 复购率口径（周期内 ≥2 单）|

> `ApplicationContextTest` 使用 H2（test scope 内存库）并关闭 Flyway，只验证 Bean 装配，不依赖 MySQL/Redis。
> 它在开发阶段实际拦截到一个缺陷：`OperLogService` 实现接口且带 `@Async` 时被 JDK 动态代理包装，导致按具体类型注入失败；已通过 `@EnableAsync(proxyTargetClass = true)` 统一为 CGLIB 代理修复。

详细测试用例与验收步骤见 [docs/06-测试用例与验收清单.md](docs/06-测试用例与验收清单.md)。

---

### 9.1 端到端冒烟测试（对着已启动的后端跑主流程）

```powershell
.\scripts\smoke-test.ps1
```

覆盖 25 项断言：健康检查 → 登录 → 剧本分页与筛选 → 可用时段 → 发起拼局 → **幂等重放拦截(90002)** →
结算试算（会员折扣 + 积分抵扣）→ 券包 → **评价规则(80001/80002)** → 店长结场 → 评价成功 →
经营概览/趋势/热销 → **DM 排班冲突(50002)** → 散客开台+派 DM+核销+结场 → 榜单。

> 实测环境：MySQL 5.7.30 + 关闭 Flyway + 内存键值实现（无 Redis、无 Docker），**25/25 全部通过**。

## 10. 可观测性与运维

- **链路追踪**：每个请求生成/透传 `X-Trace-Id`，写入 MDC 与响应头，日志格式 `... [%X{traceId}] ...`，可用 traceId 在「系统设置 → 操作日志」中检索完整链路。
- **操作日志**：`@OperLog` 注解 + AOP 异步落库，记录操作人、模块、入参（密码等敏感字段自动脱敏）、结果码与耗时。
- **缓存**：热门剧本（30s）、榜单（60s）、系统配置（60s）使用 Redis；列表接口强制分页。
- **分布式锁**：`DistributedLock` 基于 Redis SETNX + Lua 安全释放，用于并发占座、优惠券核销、订单支付。
- **健康检查**：`/actuator/health`（已接入 Docker healthcheck）。

---

## 11. 常见问题

**Q：`docker compose up` 后后端反复重启？**
A：多为 MySQL 尚未就绪。compose 已配置 `depends_on: condition: service_healthy`，若仍频繁重启，先 `docker compose logs mysql` 确认初始化完成，再 `docker compose restart backend`。

**Q：前端请求 401？**
A：令牌过期（默认 24 小时）或退出登录后令牌进入黑名单。前端拦截器会在收到 40100/40101 时清空本地令牌并跳转登录页。

**Q：如何重置数据库？**
A：`docker compose down -v` 删除数据卷后重新 `up`，Flyway 会重新执行 V1/V2。

**Q：Flyway 报 checksum 不匹配？**
A：已执行过的迁移脚本不可修改。请新增 `V8__xxx.sql` 进行增量变更，或按上一问重置数据库。

---

## 12. 交付物索引

| 交付物 | 位置 |
|--------|------|
| 需求澄清与架构说明 | [docs/01-需求澄清与架构.md](docs/01-需求澄清与架构.md) |
| 数据库设计说明与建表脚本 | [docs/02-数据库设计.md](docs/02-数据库设计.md) · [V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql) · [V2__seed_data.sql](backend/src/main/resources/db/migration/V2__seed_data.sql) |
| 后端完整工程 | [backend/](backend/) |
| 接口清单与 OpenAPI | [docs/03-接口清单.md](docs/03-接口清单.md) · `/swagger-ui.html` |
| 前端玩家端 / 管理端 | [frontend/player/](frontend/player/) · [frontend/admin/](frontend/admin/) |
| 核心业务流程说明 | [docs/05-核心业务流程.md](docs/05-核心业务流程.md) |
| 前端设计令牌与页面清单 | [docs/04-前端设计令牌与页面清单.md](docs/04-前端设计令牌与页面清单.md) |
| Docker Compose 与 README | [deploy/docker-compose.yml](deploy/docker-compose.yml) · 本文件 |
| 验收清单与测试用例 | [docs/06-测试用例与验收清单.md](docs/06-测试用例与验收清单.md) |
| 部署上线清单 | [docs/08-部署上线清单.md](docs/08-部署上线清单.md) |

---

## 13. 打包

仓库根即工作区根，所有产物统一落在 `dist/`（git 忽略）。

| 目标 | 命令 | 产出 |
|------|------|------|
| 全量构建 | `.\scripts\build.ps1` | `backend/target/jubensha-store.jar` + 两个前端 `dist/` |
| 毕设交付包 | `.\scripts\package-delivery.ps1` | `dist/delivery/…zip`：源码 + 数据库 + 文档 + 可运行演示 |
| 发布包（能跑） | `.\scripts\package-release.ps1` | `dist/release/…zip`：jar + 两个前端 dist + SQL + 启动脚本 |

打包边界（脚本已内置排除）：`backend/target`、`node_modules`、`frontend/*/dist`、`data/logs`、`*.log`、`tools/screenshots/out*`。运行期数据只从 `data/uploads` 单向拷入产物，不会反向污染源码树。
