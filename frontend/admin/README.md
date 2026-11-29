# 剧本杀门店预约系统 · 门店管理端 PC Web

技术栈：Vue 3.4+ / TypeScript / Vite 5 / Ant Design Vue 4 / ECharts 5 / Pinia / Vue Router 4 / Axios。

## 快速开始

```bash
pnpm install
pnpm dev        # 开发（默认 http://127.0.0.1:5174，/api 代理到 http://localhost:8080）
pnpm build      # vue-tsc --noEmit && vite build
pnpm preview    # 预览构建产物
```

演示账号：`admin` / `manager` / `staff01`，初始密码 `123456`。

## 目录结构

```
src/
├── api/            接口层：request.ts（axios 封装）+ 各业务模块 api（严格对齐 docs/03）
├── components/     公共组件：PageHeader / DataTable / SearchForm / StatusTag / MoneyText /
│                   StatCard / ChartCard / EmptyState / ErrorState / SkeletonTable / ConfirmModal / ScriptCover
├── composables/    usePagedTable：列表页分页/排序/筛选/四态统一逻辑
├── constants/      status.ts 状态字典、chart.ts 图表配色、resources.ts 时段与房间
├── directives/     perm.ts（v-perm 按钮级权限）
├── layouts/        BasicLayout / SideMenu / HeaderBar
├── router/         routes.ts（24 路由 + meta.perm）、guard.ts（登录 + 权限守卫）
├── stores/         user / app / dict / statistics
├── styles/         tokens.css（设计令牌）、antd-theme.ts（ConfigProvider 主题）、
│                   antd-override.css（CSS 层覆盖）、base.css、index.css
├── utils/          request 相关工具：feedback（Toast/确认弹窗）、format、csv、idem、storage、authEvents
└── views/          24 个业务页面
```

## 约定

- **统一响应**：`{ code, message, data, traceId, timestamp }`，`code !== 0` 由 axios 响应拦截器统一 Toast；
  `40100/40101` 清空本地 token 并跳登录，`40300` 提示无权限。
- **分页**：请求固定 `page`（从 1 开始）/ `size` / `sortBy` / `sortOrder`，响应 `{ records, total, page, size, pages }`。
- **幂等**：所有写请求（POST/PUT/PATCH/DELETE）自动附带 `X-Idem-Key`（未显式指定时生成 UUID）。
- **样式**：业务组件只使用 `tokens.css` 的设计令牌变量；组件库配色通过 `ConfigProvider` 主题令牌 + CSS 覆盖；
  图表色值集中在 `constants/chart.ts`。封面 `cover` 为 NULL 时使用 CSS 渐变 + 剧本名首字占位（`ScriptCover`）。

## 与 docs/03 的契约缺口（后端需补齐）

| 页面 | 前端调用的接口 | 说明 |
|------|----------------|------|
| 评价管理 | `PUT /reviews/{id}/status`、`DELETE /reviews/{id}` | docs/03 未定义评价审核/删除接口，按 RESTful 约定调用 |
| 拼车管理 | `DELETE /carpools/{id}` | docs/03 未定义帖子删除接口 |
| 场次/排班 | `GET /time-slots`、`GET /rooms` | 时段与房间字典暂无接口，前端按 `V2__seed_data.sql` 常量维护（`constants/resources.ts`） |
| 统计页 | `GET /statistics/overview` 的 `today/week/month` 结构 | 前端已做兼容归一化，字段缺失时降级显示 0 |
