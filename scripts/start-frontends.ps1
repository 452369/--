<#
.SYNOPSIS
    同时启动玩家端 H5 与门店管理端 PC（两个独立进程窗口）。
.EXAMPLE
    .\start-frontends.ps1
#>
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

$player = Join-Path $root "frontend\player"
$admin  = Join-Path $root "frontend\admin"

foreach ($dir in @($player, $admin)) {
    if (-not (Test-Path (Join-Path $dir "node_modules"))) {
        Write-Host "首次运行，正在安装依赖：$dir" -ForegroundColor Yellow
        Push-Location $dir; pnpm install; Pop-Location
    }
}

Write-Host "启动玩家端 H5  -> http://localhost:5173" -ForegroundColor Cyan
Start-Process powershell -ArgumentList '-NoExit', '-Command', 'pnpm dev' -WorkingDirectory $player

Write-Host "启动管理端 PC  -> http://localhost:5174" -ForegroundColor Cyan
Start-Process powershell -ArgumentList '-NoExit', '-Command', 'pnpm dev --port 5174' -WorkingDirectory $admin
