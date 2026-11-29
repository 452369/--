# 剧本杀门店预约系统 · 玩家端 H5（frontend/player）

移动优先（375px 设计，适配 320–768px）的沉浸式深色主题 H5，技术栈：
**Vue 3 + TypeScript + Vite 5 + Vant 4 + Pinia + Vue Router 4 + Axios**，全部使用 `<script setup lang="ts">`。

## 快速开始

```bash
pnpm install
pnpm dev        # 本地开发（默认 5174 端口，/api 代理到 http://localhost:8080）
pnpm build      # vue-tsc --noEmit && vite build
pnpm typecheck  # 仅类型检查
```

## 与后端的约定

- 统一前缀 `/api/v1`，Vite 已配置 `proxy: '/api' -> http://localhost:8080`。
- 统一响应 `{ code, message, data, traceId, timestamp }`：`code === 0` 时 axios 拦截器直接返回 `data`。
- 鉴权 `Authorization: Bearer <token>`；幂等写接口自动附加 `X-Idem-Key`（`uuid()`）。
- 错误码：`40100/40101` 清空 token 并跳登录；`40300` 提示无权限；其余弹出后端 `message`（1.5s 内相同文案去重）。

## 目录结构

```
src/
├── api/            axios 封装（http.ts）、契约类型（types.ts）、按模块拆分的接口
├── components/     公共组件（ScriptCard/GroupCard/DmCard/RankingCard/CouponCard/StatusTag/
│                   PriceText/SkeletonList/EmptyState/ErrorState/SpoilerBlock/SectionTitle/
│                   CountDown/NavBar + CoverPlaceholder/AvatarStack）
├── composables/    usePagedList（分页+无限滚动+筛选重载）、useAsync
├── directives/     v-perm 权限指令
├── layouts/        TabBarLayout（首页/拼局/社区/我的）
├── router/         路由表（22 条路由）+ 守卫（登录/角色/权限）
├── stores/         user / script / group / order / member / community
├── styles/         tokens.css（设计令牌）+ tokens-extended.css（透明度色阶与语义渐变）
│                   + theme-vant.css（Vant 主题覆盖）+ base.css（基础样式与动效）
├── utils/          auth / idem / toast / format / dict / cover / normalize
└── views/          22 个页面
```

## 设计令牌

- 所有业务组件只使用 CSS 变量，**不出现硬编码色值**（已用脚本校验为 0 处）。
- `tokens.css` 定义 docs/04 规定的色彩、圆角、间距、字号、动效、阴影令牌；
  `tokens-extended.css` 补充透明度色阶（`--c-brand-a55` 等）与语义渐变（`--g-member-card` 等）。
- `theme-vant.css` 把 Vant 4 的 CSS 变量全部映射到项目令牌，并对 Toast/Dialog/TabBar 等做细节覆盖。
- 可访问性：所有可交互元素保留 `:focus-visible` 焦点环（`--sh-glow`），状态标签同时用颜色 + 文案 + 圆点表达，
  剧透内容默认折叠，弹层支持 Esc 关闭（Vant 内置），并适配 `prefers-reduced-motion`。

## 构建说明

- `pnpm-workspace.yaml` 中通过 `allowBuilds`（pnpm 11）/ `onlyBuiltDependencies`（pnpm ≤10）批准
  `esbuild`、`vue-demi`、`@parcel/watcher` 的安装脚本，保证 `pnpm install` 正常退出。
- `types/components.d.ts` 由 `unplugin-vue-components` 生成（Vant 按需引入 + 业务组件自动注册），
  仓库内保留一份，确保 `vue-tsc --noEmit` 在首次构建时即可通过。
