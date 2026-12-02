<#
.SYNOPSIS
    生成「可直接运行」的发布包：jar + 两个前端 dist + SQL + 配置模板。
.EXAMPLE
    .\scripts\package-release.ps1
    .\scripts\package-release.ps1 -SkipBuild
#>
param(
    [string]$Version = "1.0.0",
    [switch]$SkipBuild,
    [switch]$NoZip
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$name = "jubensha-store-$Version"
$stage = Join-Path $root "dist\release\$name"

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

Write-Host "组装发布包 → $stage" -ForegroundColor Yellow

New-Item -ItemType Directory -Path (Join-Path $stage "app") -Force | Out-Null
Copy-Item $jar (Join-Path $stage "app\jubensha-store.jar")
New-Item -ItemType Directory -Path (Join-Path $stage "web\player") -Force | Out-Null
Copy-Item (Join-Path $playerDist "*") (Join-Path $stage "web\player") -Recurse
New-Item -ItemType Directory -Path (Join-Path $stage "web\admin") -Force | Out-Null
Copy-Item (Join-Path $adminDist "*") (Join-Path $stage "web\admin") -Recurse

New-Item -ItemType Directory -Path (Join-Path $stage "sql") -Force | Out-Null
$mig = Join-Path $root "backend\src\main\resources\db\migration"
Copy-Item (Join-Path $mig "V1__init_schema.sql") (Join-Path $stage "sql\01-schema.sql")
Copy-Item (Join-Path $mig "V2__seed_data.sql") (Join-Path $stage "sql\02-seed-data.sql")

New-Item -ItemType Directory -Path (Join-Path $stage "conf") -Force | Out-Null
Copy-Item (Join-Path $root "deploy\.env.example") (Join-Path $stage "conf\.env.example")
Copy-Item (Join-Path $root "deploy\nginx\nginx.conf.example") (Join-Path $stage "conf\nginx.conf")

New-Item -ItemType Directory -Path (Join-Path $stage "data\uploads") -Force | Out-Null
Copy-Item (Join-Path $root "data\uploads\*") (Join-Path $stage "data\uploads") -Recurse
New-Item -ItemType Directory -Path (Join-Path $stage "data\logs") -Force | Out-Null

New-Item -ItemType Directory -Path (Join-Path $stage "bin") -Force | Out-Null
$runPs1 = @'
param([int]$Port = 8080)
$ErrorActionPreference = "Stop"
$here = Split-Path -Parent $PSScriptRoot
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:APP_UPLOAD_DIR = Join-Path $here "data\uploads"
$env:LOG_DIR = Join-Path $here "data\logs"
java -jar (Join-Path $here "app\jubensha-store.jar") --server.port=$Port
'@
Set-Content -Path (Join-Path $stage "bin\start.ps1") -Value $runPs1 -Encoding UTF8

$runSh = @'
#!/usr/bin/env sh
set -e
cd "$(dirname "$0")/.."
export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-prod}"
export APP_UPLOAD_DIR="$(pwd)/data/uploads"
export LOG_DIR="$(pwd)/data/logs"
exec java -jar app/jubensha-store.jar --server.port="${SERVER_PORT:-8080}"
'@
Set-Content -Path (Join-Path $stage "bin\start.sh") -Value ($runSh -replace "`r`n", "`n") -Encoding ASCII

Copy-Item (Join-Path $root "docs\08-部署上线清单.md") (Join-Path $stage "部署说明.md")

$files = (Get-ChildItem $stage -Recurse -File | Measure-Object -Property Length -Sum)
Write-Host ("  文件数 {0}，体积 {1:N1} MB" -f $files.Count, ($files.Sum / 1MB)) -ForegroundColor DarkGray

if (-not $NoZip) {
    $zip = Join-Path $root "dist\release\$name.zip"
    if (Test-Path $zip) { Remove-Item $zip -Force }
    Compress-Archive -Path $stage -DestinationPath $zip -CompressionLevel Optimal
    Write-Host "已生成：$zip" -ForegroundColor Green
}

Write-Host "发布包目录：$stage" -ForegroundColor Green

exit 0
