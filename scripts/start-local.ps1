<#
.SYNOPSIS
    剧本杀门店预约管理系统 —— 无 Docker / 无 Redis 一键启动后端。

.DESCRIPTION
    1) 使用 local 配置档（app.redis.enabled=false，走 JVM 内存实现，无需安装 Redis）
    2) 直连本机 MySQL，Flyway 自动建表并导入种子数据
    3) 依赖：JDK 17 + Maven + 一个可连通的 MySQL（首次需先执行 deploy/sql/init-local-db.sql）

.EXAMPLE
    .\scripts\start-local.ps1
    .\scripts\start-local.ps1 -DbUser root -DbPassword "你的密码"
#>
param(
    [string]$DbHost = "localhost",
    [int]$DbPort = 3306,
    [string]$DbName = "jubensha_store",
    [string]$DbUser = "jubensha",
    [string]$DbPassword = "juben123456",
    [int]$ServerPort = 8080,
    [switch]$SkipFlyway
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

$env:SPRING_PROFILES_ACTIVE = "local"
$env:DB_HOST = $DbHost
$env:DB_PORT = "$DbPort"
$env:DB_NAME = $DbName
$env:DB_USERNAME = $DbUser
$env:DB_PASSWORD = $DbPassword
$env:SERVER_PORT = "$ServerPort"
$env:REDIS_ENABLED = "false"
# 运行期数据统一落在仓库根 data/，不污染 backend/
$env:APP_UPLOAD_DIR = Join-Path $root "data\uploads"
$env:LOG_DIR = Join-Path $root "data\logs"
# MySQL 5.7 用户：先跑 tools/db/import-local-schema.ps1 导入建表脚本，再用 -SkipFlyway 启动
$env:FLYWAY_ENABLED = if ($SkipFlyway) { "false" } else { "true" }

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " 剧本杀门店预约管理系统 · 本地启动（无 Docker / 无 Redis）" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " 配置档      : $env:SPRING_PROFILES_ACTIVE"
Write-Host " 数据库      : $DbUser@${DbHost}:${DbPort}/$DbName"
Write-Host " Redis       : 已关闭（使用 JVM 内存实现）"
Write-Host " Flyway      : $env:FLYWAY_ENABLED"
if ($SkipFlyway) { Write-Host "               (已跳过 Flyway：假定表结构已由 tools/db/import-local-schema.ps1 导入)" -ForegroundColor DarkGray }
Write-Host " 服务地址    : http://localhost:$ServerPort"
Write-Host " 接口文档    : http://localhost:$ServerPort/swagger-ui.html"
Write-Host "==========================================================" -ForegroundColor Cyan

# 连通性预检：连不上时给出明确指引，而不是让 Spring 抛一堆栈
Write-Host "`n[1/3] 检查数据库连通性 ..." -ForegroundColor Yellow
$probe = Test-NetConnection -ComputerName $DbHost -Port $DbPort -WarningAction SilentlyContinue
if (-not $probe.TcpTestSucceeded) {
    Write-Host "  × 无法连接 ${DbHost}:${DbPort}" -ForegroundColor Red
    Write-Host "    请确认 MySQL 已启动；首次使用请先执行：" -ForegroundColor Red
    Write-Host "      mysql -uroot -p < deploy\sql\init-local-db.sql" -ForegroundColor Red
    exit 1
}
Write-Host "  √ 端口可达" -ForegroundColor Green

Write-Host "`n[2/3] 准备后端 ..." -ForegroundColor Yellow
Push-Location (Join-Path $root "backend")
try {
    Write-Host "`n[3/3] 启动 Spring Boot（Ctrl+C 停止）..." -ForegroundColor Yellow
    if ($SkipFlyway) {
        Write-Host "  Flyway 已关闭，直接连接已有表结构`n"
    } else {
        Write-Host "  首次启动 Flyway 会执行 V1 建表(33 张) + V2 种子数据，请稍候`n"
    }
    mvn spring-boot:run
}
finally {
    Pop-Location
}
