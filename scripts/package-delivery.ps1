<#
.SYNOPSIS
    生成「毕设提交/答辩」交付包：源码 + 数据库 + 文档 + 可运行演示。
.EXAMPLE
    .\scripts\package-delivery.ps1
    .\scripts\package-delivery.ps1 -SkipBuild
#>
param(
    [string]$Version = "1.0.0",
    [switch]$SkipBuild,
    [switch]$NoZip
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$stamp = Get-Date -Format "yyyyMMdd"
$name = "剧本杀门店预约管理系统-v$Version-$stamp"
$stage = Join-Path $root "dist\delivery\$name"

$jar = Join-Path $root "backend\target\jubensha-store.jar"
$playerDist = Join-Path $root "frontend\player\dist"
$adminDist = Join-Path $root "frontend\admin\dist"

if (-not $SkipBuild -and (-not (Test-Path $jar) -or -not (Test-Path $playerDist) -or -not (Test-Path $adminDist))) {
    & (Join-Path $PSScriptRoot "build.ps1")
    if ($LASTEXITCODE -ne 0) { throw "构建失败，中止打包" }
}

if (-not (Test-Path $jar)) { throw "缺少 jar：请先执行 scripts\build.ps1" }
if (-not (Test-Path $playerDist)) { throw "缺少前端 dist：frontend\player\dist" }
if (-not (Test-Path $adminDist)) { throw "缺少前端 dist：frontend\admin\dist" }

if (Test-Path $stage) { Remove-Item $stage -Recurse -Force }
New-Item -ItemType Directory -Path $stage -Force | Out-Null

function Copy-Clean {
    param([string]$From, [string]$To, [string[]]$Exclude)
    if (-not (Test-Path $From)) { return }
    New-Item -ItemType Directory -Path $To -Force | Out-Null
    $xd = @()
    foreach ($e in $Exclude) { $xd += "/XD"; $xd += (Join-Path $From $e) }
    $rcArgs = @($From, $To, "/E", "/NFL", "/NDL", "/NJH", "/NJS", "/NP") + $xd
    $rcArgs += "/XF"; $rcArgs += "*.log"; $rcArgs += "*.log.gz"; $rcArgs += "*.tmp"; $rcArgs += ".env"; $rcArgs += ".env.local"
    & robocopy @rcArgs | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "复制失败：$From → $To (code $LASTEXITCODE)" }
}

Write-Host "组装交付包 → $stage" -ForegroundColor Yellow

$src = Join-Path $stage "01-源码"
Copy-Clean (Join-Path $root "backend") (Join-Path $src "backend") @("target", "logs", "uploads", "data")
Copy-Clean (Join-Path $root "frontend\player") (Join-Path $src "frontend\player") @("node_modules", "dist", "logs")
Copy-Clean (Join-Path $root "frontend\admin") (Join-Path $src "frontend\admin") @("node_modules", "dist", "logs")
Copy-Clean (Join-Path $root "deploy") (Join-Path $src "deploy") @()
Copy-Clean (Join-Path $root "scripts") (Join-Path $src "scripts") @()
Copy-Item (Join-Path $root "README.md") (Join-Path $src "README.md")
Copy-Item (Join-Path $root ".gitignore") (Join-Path $src ".gitignore")

$db = Join-Path $stage "02-数据库"
New-Item -ItemType Directory -Path $db -Force | Out-Null
$mig = Join-Path $root "backend\src\main\resources\db\migration"
Copy-Item (Join-Path $mig "V1__init_schema.sql") (Join-Path $db "01-schema.sql")
Copy-Item (Join-Path $mig "V2__seed_data.sql") (Join-Path $db "02-seed-data.sql")
Copy-Item (Join-Path $root "deploy\sql\reset-demo-data.sql") (Join-Path $db "03-reset-demo-data.sql")
# 完整迁移链（V1..V6）原样附上：手工建库必须按版本号顺序全部执行，
# 只跑 01-schema.sql 会缺 V3/V4/V5/V6 的结构变更（paid_players、checkin_code 等），启动即报字段不存在。
Copy-Clean $mig (Join-Path $db "migrations") @()
Copy-Clean (Join-Path $root "data\uploads") (Join-Path $db "uploads") @()

$doc = Join-Path $stage "03-文档"
Copy-Clean (Join-Path $root "docs") $doc @()

$demo = Join-Path $stage "04-演示"
New-Item -ItemType Directory -Path (Join-Path $demo "backend") -Force | Out-Null
Copy-Item $jar (Join-Path $demo "backend\jubensha-store.jar")
Copy-Clean $playerDist (Join-Path $demo "web\player") @()
Copy-Clean $adminDist (Join-Path $demo "web\admin") @()
Copy-Item (Join-Path $root "deploy\.env.example") (Join-Path $demo ".env.example")

$runPs1 = @'
param([int]$Port = 8080)
$ErrorActionPreference = "Stop"
$here = $PSScriptRoot
$env:SPRING_PROFILES_ACTIVE = "local"
$env:REDIS_ENABLED = "false"
$env:APP_UPLOAD_DIR = Join-Path $here "..\data\uploads"
$env:LOG_DIR = Join-Path $here "..\data\logs"
if (-not $env:DB_PASSWORD) { $env:DB_PASSWORD = "your-password" }
java -jar (Join-Path $here "backend\jubensha-store.jar") --server.port=$Port
'@
Set-Content -Path (Join-Path $demo "start.ps1") -Value $runPs1 -Encoding UTF8

$runSh = @'
#!/usr/bin/env sh
set -e
cd "$(dirname "$0")"
export SPRING_PROFILES_ACTIVE=local
export REDIS_ENABLED=false
export APP_UPLOAD_DIR="$(pwd)/../data/uploads"
export LOG_DIR="$(pwd)/../data/logs"
export DB_PASSWORD="${DB_PASSWORD:-your-password}"
exec java -jar backend/jubensha-store.jar --server.port="${SERVER_PORT:-8080}"
'@
Set-Content -Path (Join-Path $demo "start.sh") -Value ($runSh -replace "`r`n", "`n") -Encoding ASCII

Copy-Clean (Join-Path $root "data\uploads") (Join-Path $stage "data\uploads") @()

$readme = @"
# 剧本杀门店拼局与预约管理系统 · 交付说明

版本 v$Version ｜ 打包日期 $stamp

## 目录

| 目录 | 内容 |
|------|------|
| 01-源码 | backend(Spring Boot 3.2.5) · frontend/player(Vant4) · frontend/admin(AntD4) · deploy · scripts |
| 02-数据库 | 建表脚本 01-schema.sql · 种子数据 02-seed-data.sql · 演示数据清理 03-reset-demo-data.sql · uploads 封面/头像 |
| 03-文档 | 需求与架构、数据库设计、接口清单、前端设计、业务流程、测试用例、项目总结、部署清单 |
| 04-演示 | 已构建 jar + 两个前端 dist + 启动脚本 |
| data | 运行期上传目录与日志目录 |

## 快速运行（演示包）

1. 准备 MySQL 8（或 5.7），建库 jubensha_store
2. 导入 02-数据库/01-schema.sql 与 02-seed-data.sql
3. 把 02-数据库/uploads 的内容放到 data/uploads
4. 进入 04-演示，设置环境变量 DB_PASSWORD 后执行：

   Windows: .\start.ps1 -Port 8080
   Linux  : sh start.sh

5. 前端静态站点用任意静态服务器托管 web/player 与 web/admin，接口地址指向后端 8080

## 从源码构建

    cd 01-源码
    # 后端
    mvn -f backend/pom.xml clean package -DskipTests
    # 前端（需 Node 18+ 与 pnpm）
    cd frontend/player && pnpm install && pnpm build
    cd frontend/admin  && pnpm install && pnpm build

## 本地开发启动

    .\scripts\start-local.ps1          # 后端（无 Redis 模式，连本机 MySQL）
    .\scripts\start-frontends.ps1      # 两个前端 dev server

## 默认账号（初始密码均为 123456）

| 账号 | 角色 |
|------|------|
| admin | 超级管理员 |
| manager | 店长 |
| staff01 | 店员 |
| dm_chen 等 | DM |
| player01 ~ player16 | 玩家 |
"@
Set-Content -Path (Join-Path $stage "00-交付说明.md") -Value $readme -Encoding UTF8

$files = (Get-ChildItem $stage -Recurse -File | Measure-Object -Property Length -Sum)
Write-Host ("  文件数 {0}，体积 {1:N1} MB" -f $files.Count, ($files.Sum / 1MB)) -ForegroundColor DarkGray

if (-not $NoZip) {
    $zip = Join-Path $root "dist\delivery\$name.zip"
    if (Test-Path $zip) { Remove-Item $zip -Force }
    Compress-Archive -Path $stage -DestinationPath $zip -CompressionLevel Optimal
    Write-Host "已生成：$zip" -ForegroundColor Green
}

Write-Host "交付包目录：$stage" -ForegroundColor Green

exit 0
