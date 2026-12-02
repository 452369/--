<#
.SYNOPSIS
    手工导入建表脚本与种子数据（用于 Flyway 社区版不支持的 MySQL 5.7）。

.DESCRIPTION
    Flyway Community Edition 9.x 起不再支持 MySQL 5.7（报 "Flyway Teams Edition or MySQL upgrade required"），
    而 Spring Boot 3.2 又要求 Flyway 9.x。因此在 MySQL 5.7 环境下改为手工导入一次，
    之后用 `scripts\start-local.ps1 -SkipFlyway` 启动。

    导入内容：
      V1__init_schema.sql  -> 33 张表
      V2__seed_data.sql    -> 角色权限 / 剧本 / DM / 拼局 / 订单 / 场次 / 统计样本

    ⚠️ V1 内含 DROP TABLE IF EXISTS，重复执行会清空并重新初始化该库。

.EXAMPLE
    .\scripts\import-local-schema.ps1
    .\scripts\import-local-schema.ps1 -DbUser root -DbPassword "你的密码" -DbName jubensha_store
#>
param(
    [string]$DbHost = "localhost",
    [int]$DbPort = 3306,
    [string]$DbName = "jubensha_store",
    [string]$DbUser = "jubensha",
    [string]$DbPassword = "juben123456",
    [string]$MysqlExe = "mysql"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$migration = Join-Path $root "backend\src\main\resources\db\migration"

if (-not (Get-Command $MysqlExe -ErrorAction SilentlyContinue)) {
    throw "找不到 mysql 客户端（$MysqlExe）。请把它加入 PATH，或用 -MysqlExe 指定完整路径。"
}

# 复制到纯 ASCII 临时目录，避免中文路径导致 mysql 客户端解析 source 失败
$tmp = Join-Path $env:TEMP "jbs-sql"
New-Item -ItemType Directory -Force -Path $tmp | Out-Null
Copy-Item (Join-Path $migration "V1__init_schema.sql") $tmp -Force
Copy-Item (Join-Path $migration "V2__seed_data.sql")     $tmp -Force
$v1 = (Join-Path $tmp "V1__init_schema.sql").Replace("\", "/")
$v2 = (Join-Path $tmp "V2__seed_data.sql").Replace("\", "/")

$env:MYSQL_PWD = $DbPassword
try {
    foreach ($pair in @(@{ n = "V1 建表脚本"; f = $v1 }, @{ n = "V2 种子数据"; f = $v2 })) {
        Write-Host ("导入 " + $pair.n + " ...") -ForegroundColor Yellow
        & $MysqlExe -h $DbHost -P $DbPort -u $DbUser --default-character-set=utf8mb4 $DbName -e "source $($pair.f)"
        if ($LASTEXITCODE -ne 0) { throw ("导入失败：" + $pair.n) }
    }

    Write-Host "校验结果：" -ForegroundColor Yellow
    & $MysqlExe -h $DbHost -P $DbPort -u $DbUser --default-character-set=utf8mb4 -N -e @"
select concat('表数量=', count(*)) from information_schema.tables where table_schema='$DbName';
select concat('剧本=', (select count(*) from $DbName.sc_script), ' 用户=', (select count(*) from $DbName.sys_user), ' DM=', (select count(*) from $DbName.dm_profile));
"@
    Write-Host "导入完成。接下来执行：  .\scripts\start-local.ps1 -SkipFlyway" -ForegroundColor Green
}
finally {
    Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
}
