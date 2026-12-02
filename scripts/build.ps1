<#
.SYNOPSIS
    构建全部产物：后端 jar + 两个前端 dist。
.EXAMPLE
    .\scripts\build.ps1
    .\scripts\build.ps1 -SkipFrontend
#>
param(
    [switch]$SkipTests,
    [switch]$SkipFrontend,
    [switch]$SkipInstall
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

$mvn = "mvn.cmd"
if (-not (Get-Command $mvn -ErrorAction SilentlyContinue)) {
    $mvn = "D:\apache-maven-3.9.9-bin\apache-maven-3.9.9\bin\mvn.cmd"
}

Write-Host "[1/2] 后端 mvn package ..." -ForegroundColor Yellow
$pom = Join-Path $root "backend\pom.xml"
$mvnArgs = @("-f", $pom, "-B", "clean", "package")
if ($SkipTests) { $mvnArgs += "-DskipTests" }
& $mvn @mvnArgs
if ($LASTEXITCODE -ne 0) { throw "后端构建失败" }

if (-not $SkipFrontend) {
    Write-Host "[2/2] 前端 pnpm build ..." -ForegroundColor Yellow
    foreach ($app in @("player", "admin")) {
        $dir = Join-Path $root "frontend\$app"
        if (-not $SkipInstall -and -not (Test-Path (Join-Path $dir "node_modules"))) {
            Write-Host "  安装依赖：$app" -ForegroundColor DarkGray
            Push-Location $dir
            try { pnpm install } finally { Pop-Location }
        }
        Write-Host "  构建：$app" -ForegroundColor DarkGray
        Push-Location $dir
        try { pnpm build; $code = $LASTEXITCODE } finally { Pop-Location }
        if ($code -ne 0) { throw "前端 $app 构建失败" }
    }
}

Write-Host ""
Write-Host "构建完成：" -ForegroundColor Green
Write-Host "  jar  : backend\target\jubensha-store.jar"
Write-Host "  web  : frontend\player\dist  /  frontend\admin\dist"
