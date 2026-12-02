<#
.SYNOPSIS
    一键运行后端下单压测。
.EXAMPLE
    .\run-load.ps1 -Script order-create.k6.js -MaxVUs 100
    .\run-load.ps1 -Script order-flow.k6.js -Quick
    .\run-load.ps1 -Script order-create.k6.js -BaseUrl http://localhost:8080 -MaxVUs 10000
#>
param(
    [ValidateSet('order-create.k6.js', 'order-flow.k6.js')]
    [string]$Script = 'order-create.k6.js',
    [string]$BaseUrl = 'http://localhost:8080',
    [int]$MaxVUs = 10000,
    [double]$ThinkTime = 0.5,
    [int]$Participants = 6,
    [string]$PayType = 'MOCK',
    [string]$ScriptId = '',
    [string]$Users = '',
    [switch]$Quick
)

$ErrorActionPreference = 'Stop'
$loadDir = $PSScriptRoot

$k6Cmd = Get-Command k6 -ErrorAction SilentlyContinue
$k6Candidate = 'C:\Program Files\k6\k6.exe'
if ($k6Cmd) {
    $k6Exe = $k6Cmd.Source
} elseif (Test-Path $k6Candidate) {
    $k6Exe = $k6Candidate
} else {
    throw "未找到 k6。请先安装：winget install --id GrafanaLabs.k6 -e"
}

try {
    $health = Invoke-RestMethod -Uri "$BaseUrl/actuator/health" -TimeoutSec 5
    if ($health.status -ne 'UP') {
        throw "后端健康检查失败：status=$($health.status)"
    }
    Write-Host "后端健康检查通过：$($health.status)" -ForegroundColor Green
} catch {
    throw "后端不可用：$($_.Exception.Message)"
}

$env:BASE_URL = $BaseUrl
$env:MAX_VUS = "$MaxVUs"
$env:THINK_TIME = "$ThinkTime"
$env:PARTICIPANTS = "$Participants"
$env:PAY_TYPE = $PayType
$env:QUICK = if ($Quick) { '1' } else { '0' }
if ($ScriptId) { $env:SCRIPT_ID = $ScriptId } else { Remove-Item Env:\SCRIPT_ID -ErrorAction SilentlyContinue }
if ($Users) { $env:USERS = $Users } else { Remove-Item Env:\USERS -ErrorAction SilentlyContinue }

$resultDir = Join-Path $loadDir ("results\" + (Get-Date -Format 'yyyyMMdd-HHmmss'))
New-Item -ItemType Directory -Force -Path $resultDir | Out-Null
$summary = Join-Path $resultDir 'summary.json'

Write-Host "`n开始压测：$Script" -ForegroundColor Cyan
Write-Host "  目标并发: $MaxVUs" -ForegroundColor DarkGray
Write-Host "  目标地址: $BaseUrl" -ForegroundColor DarkGray
Write-Host "  结果目录: $resultDir`n" -ForegroundColor DarkGray

Push-Location $loadDir
try {
    & $k6Exe run --summary-export=$summary $Script
    if ($LASTEXITCODE -ne 0) {
        throw "k6 压测失败，退出码 $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

Write-Host "`n压测完成，结果文件：$summary" -ForegroundColor Green
