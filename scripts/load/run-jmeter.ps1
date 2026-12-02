<#
.SYNOPSIS
    一键运行 JMeter 下单压测，并生成 HTML 报告。
.EXAMPLE
    .\run-jmeter.ps1 -Threads 10 -RampUp 5 -Loops 1
    .\run-jmeter.ps1 -Threads 1000 -RampUp 60 -Loops 1
#>
param(
    [string]$JMeterHome = 'D:\User\Program Files\apache-jmeter-5.6.3',
    [string]$Plan = '',
    [string]$HostName = 'localhost',
    [int]$Port = 8080,
    [string]$Username = 'player01',
    [string]$Password = '123456',
    [int]$Threads = 10,
    [int]$RampUp = 5,
    [int]$Loops = 1,
    [switch]$SkipHealthCheck
)

$ErrorActionPreference = 'Stop'
$loadDir = $PSScriptRoot

if (-not $Plan) {
    $Plan = Join-Path $loadDir 'order-load.jmx'
}

$jmeterBat = Join-Path $JMeterHome 'bin\jmeter.bat'
if (-not (Test-Path -LiteralPath $jmeterBat)) {
    throw "未找到 JMeter：$jmeterBat"
}

$env:JAVA_HOME = 'C:\Program Files\BellSoft\LibericaJDK-17'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

if (-not $SkipHealthCheck) {
    try {
        $health = Invoke-RestMethod -Uri "http://$HostName`:$Port/actuator/health" -TimeoutSec 5
        if ($health.status -ne 'UP') {
            throw "后端健康检查失败：status=$($health.status)"
        }
        Write-Host "后端健康检查通过：$($health.status)" -ForegroundColor Green
    } catch {
        throw "后端不可用：$($_.Exception.Message)"
    }
}

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$resultDir = Join-Path $loadDir "results\jmeter-$stamp"
$jtl = Join-Path $resultDir 'result.jtl'
$reportDir = Join-Path $resultDir 'report'
New-Item -ItemType Directory -Force -Path $resultDir | Out-Null

Write-Host "`n开始 JMeter 压测" -ForegroundColor Cyan
Write-Host "  计划文件: $Plan" -ForegroundColor DarkGray
Write-Host "  线程数  : $Threads" -ForegroundColor DarkGray
Write-Host "  Ramp-Up : $RampUp 秒" -ForegroundColor DarkGray
Write-Host "  循环次数: $Loops" -ForegroundColor DarkGray
Write-Host "  结果目录: $resultDir`n" -ForegroundColor DarkGray

& $jmeterBat `
    -n `
    -t $Plan `
    -l $jtl `
    -e -o $reportDir `
    "-JbaseUrl=$HostName" `
    "-Jport=$Port" `
    "-Jusername=$Username" `
    "-Jpassword=$Password" `
    "-Jthreads=$Threads" `
    "-Jrampup=$RampUp" `
    "-Jloops=$Loops"

if ($LASTEXITCODE -ne 0) {
    throw "JMeter 压测失败，退出码 $LASTEXITCODE"
}

Write-Host "`n压测完成" -ForegroundColor Green
Write-Host "  JTL  : $jtl" -ForegroundColor Green
Write-Host ("  Report : " + (Join-Path $reportDir 'index.html')) -ForegroundColor Green
