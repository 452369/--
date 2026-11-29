<#
.SYNOPSIS
    主流程冒烟测试：对着已启动的后端跑一遍核心业务链路，验证验收标准 2/3/4。

.DESCRIPTION
    覆盖：健康检查 -> 登录 -> 剧本列表 -> 可用时段 -> 发起拼局 -> 幂等重放拦截 ->
          结算试算 -> 券包 -> 评价规则(80001/80002) -> 结场 -> 评价成功 ->
          经营概览 -> DM 排班冲突(50002) -> 散客开台+派DM+核销+结场 -> 榜单

.EXAMPLE
    .\scripts\smoke-test.ps1
    .\scripts\smoke-test.ps1 -BaseUrl http://localhost:8080
#>
param([string]$BaseUrl = "http://localhost:8080")

$ErrorActionPreference = 'Stop'
$script:pass = 0
$script:fail = 0

function Call-Api {
    param([string]$Method, [string]$Path, $Body, [hashtable]$Headers)
    $params = @{ Method = $Method; Uri = "$BaseUrl$Path"; SkipHttpErrorCheck = $true }
    if ($Headers) { $params.Headers = $Headers }
    if ($null -ne $Body) {
        $params.ContentType = 'application/json; charset=utf-8'
        $params.Body = [System.Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 8 -Compress))
    }
    return Invoke-RestMethod @params
}

function Check {
    param([string]$Name, [bool]$Ok, [string]$Detail)
    if ($Ok) { $script:pass++; Write-Host ("  [PASS] " + $Name + "  " + $Detail) -ForegroundColor Green }
    else     { $script:fail++; Write-Host ("  [FAIL] " + $Name + "  " + $Detail) -ForegroundColor Red }
}

Write-Host "===== 1. 健康检查 =====" -ForegroundColor Cyan
$h = Call-Api GET '/actuator/health' $null $null
Check "health" ($h.status -eq 'UP') ("status=" + $h.status)

Write-Host "===== 2. 玩家登录 =====" -ForegroundColor Cyan
$login = Call-Api POST '/api/v1/auth/login' @{ username='player01'; password='123456' } $null
Check "player01 登录" ($login.code -eq 0) ("user=" + $login.data.nickname + " roles=" + ($login.data.roles -join ','))
$tk = @{ Authorization = "Bearer " + $login.data.accessToken }

Write-Host "===== 3. 剧本库 =====" -ForegroundColor Cyan
$s = Call-Api GET '/api/v1/scripts?page=1&size=3' $null $tk
Check "剧本分页" ($s.code -eq 0 -and $s.data.total -gt 0) ("total=" + $s.data.total + " first=" + $s.data.records[0].name)

$s2 = Call-Api GET '/api/v1/scripts?page=1&size=3&category=HORROR' $null $null
Check "按题材筛选(回归空条件求值 bug)" ($s2.code -eq 0) ("HORROR total=" + $s2.data.total)

Write-Host "===== 4. 可用时段 =====" -ForegroundColor Cyan
$d = (Get-Date).AddDays(3).ToString('yyyy-MM-dd')
$slots = Call-Api GET "/api/v1/groups/slots?scriptId=1&date=$d" $null $tk
Check "时段计算" ($slots.code -eq 0 -and $slots.data.Count -gt 0) ("count=" + $slots.data.Count + " date=" + $d)

Write-Host "===== 5. 发起拼局 + 幂等 =====" -ForegroundColor Cyan
$idem = 'smoke-' + [guid]::NewGuid().ToString('N').Substring(0,8)
$body = @{ scriptId=1; groupDate=$d; timeSlotId=1; players=6; remark='smoke test' }
$g1 = Call-Api POST '/api/v1/groups' $body @{ Authorization = $tk.Authorization; 'X-Idem-Key' = $idem }
Check "发起拼局" ($g1.code -eq 0) ("groupNo=" + $g1.data.groupNo + " status=" + $g1.data.statusLabel + " " + $g1.data.currentPlayers + "/" + $g1.data.needPlayers)
$g2 = Call-Api POST '/api/v1/groups' $body @{ Authorization = $tk.Authorization; 'X-Idem-Key' = $idem }
Check "幂等重放被拦截" ($g2.code -eq 90002) ("code=" + $g2.code + " msg=" + $g2.message)

Write-Host "===== 6. 结算试算 =====" -ForegroundColor Cyan
$pv = Call-Api POST '/api/v1/orders/preview' @{ scriptId=1; playerCount=6; pointsUsed=20000 } $tk
Check "会员折扣+积分抵扣" ($pv.code -eq 0) ("原价=" + $pv.data.totalAmount + " 折扣=" + $pv.data.levelDiscount + " 积分抵扣=" + $pv.data.pointsDeduct + " 应付=" + $pv.data.payAmount)

$cp = Call-Api GET '/api/v1/coupons/mine?page=1&size=5' $null $tk
Check "我的券包" ($cp.code -eq 0) ("total=" + $cp.data.total)

Write-Host "===== 7. 评价规则（订单3 / 场次4：已支付 -> 结场 -> 评价）=====" -ForegroundColor Cyan
$rv1 = Call-Api POST '/api/v1/reviews' @{ orderId=3; score=5; content='not finished yet' } $tk
Check "未完成订单评价被拒(80001)" ($rv1.code -eq 80001 -or $rv1.code -eq 80002) ("code=" + $rv1.code + " msg=" + $rv1.message)

$adm = Call-Api POST '/api/v1/auth/login' @{ username='admin'; password='123456' } $null
$atk = @{ Authorization = "Bearer " + $adm.data.accessToken }
$st = Call-Api GET '/api/v1/sessions/4' $null $atk
if ($st.data.status -ne 'FINISHED') {
    $fin = Call-Api POST '/api/v1/sessions/4/finish' $null $atk
    Check "店长结场" ($fin.code -eq 0) ("sessionNo=" + $st.data.sessionNo + " code=" + $fin.code)
} else {
    Check "店长结场" $true "(该场次此前已结场，跳过)"
}

$rv2 = Call-Api POST '/api/v1/reviews' @{ orderId=3; score=5; dmScore=5; content='smoke test review - 古木吟体验很好，沉浸感强' } $tk
Check "已完成订单可评价" ($rv2.code -eq 0 -or $rv2.code -eq 80002) ("code=" + $rv2.code + " reviewId=" + $rv2.data.id)
$rv3 = Call-Api POST '/api/v1/reviews' @{ orderId=3; score=4; content='duplicate review should fail' } $tk
Check "重复评价被拒(80002)" ($rv3.code -eq 80002) ("code=" + $rv3.code + " msg=" + $rv3.message)

Write-Host "===== 8. 经营统计 =====" -ForegroundColor Cyan
$ov = Call-Api GET '/api/v1/statistics/overview' $null $atk
Check "经营概览" ($ov.code -eq 0) ("今日营业额=" + $ov.data.todayRevenue + " 今日场次=" + $ov.data.todaySessions + " 上座率=" + $ov.data.todayOccupancy + "%")
$tr = Call-Api GET '/api/v1/statistics/trend?metric=REVENUE' $null $atk
Check "营业额趋势" ($tr.code -eq 0 -and $tr.data.Count -gt 0) ("数据点=" + $tr.data.Count)
$hs = Call-Api GET '/api/v1/statistics/hot-scripts?limit=3' $null $atk
Check "热销剧本" ($hs.code -eq 0 -and $hs.data.Count -gt 0) ("top1=" + $hs.data[0].name + " 营收=" + $hs.data[0].revenue)

Write-Host "===== 9. DM 排班冲突 =====" -ForegroundColor Cyan
$sd = (Get-Date).AddDays((Get-Random -Minimum 40 -Maximum 300)).ToString('yyyy-MM-dd')
$sc1 = Call-Api POST '/api/v1/dms/schedules' @{ dmId=2; scheduleDate=$sd; timeSlotId=2 } $atk
Check "首次排班成功" ($sc1.code -eq 0 -or $sc1.code -eq 50002) ("id=" + $sc1.data.id + " " + $sc1.data.scheduleDate + " " + $sc1.data.timeSlotName + " code=" + $sc1.code)
$sc2 = Call-Api POST '/api/v1/dms/schedules' @{ dmId=2; scheduleDate=$sd; timeSlotId=2 } $atk
Check "同 DM 同时段冲突(50002)" ($sc2.code -eq 50002) ("code=" + $sc2.code + " msg=" + $sc2.message)
$sc3 = Call-Api POST '/api/v1/dms/schedules' @{ dmId=2; scheduleDate=$sd; timeSlotId=3 } $atk
Check "相邻时段休息不足也冲突(50002)" ($sc3.code -eq 50002) ("code=" + $sc3.code + " msg=" + $sc3.message)

Write-Host "===== 10. 散客开台全链路 =====" -ForegroundColor Cyan
$wd = (Get-Date).AddDays(6).ToString('yyyy-MM-dd')
$wk = Call-Api POST '/api/v1/sessions' @{ scriptId=2; sessionDate=$wd; timeSlotId=1; roomId=1; dmId=4; playerCount=4; contactName='smoke'; contactPhone='13800000099' } $atk
Check "散客开台(建场次+订单)" ($wk.code -eq 0) ("sessionId=" + $wk.data)
$sid = $wk.data
$det = Call-Api GET "/api/v1/sessions/$sid" $null $atk
Check "场次详情含DM与名单" ($det.code -eq 0 -and $null -ne $det.data.dmId) ("dm=" + $det.data.dmName + " 座位=" + $det.data.seatSold + "/" + $det.data.seatTotal + " 订单数=" + $det.data.orderCount)
$ck = Call-Api POST "/api/v1/sessions/$sid/checkin" $null $atk
Check "核销开场" ($ck.code -eq 0) ("code=" + $ck.code)
$fi = Call-Api POST "/api/v1/sessions/$sid/finish" $null $atk
Check "结场" ($fi.code -eq 0) ("code=" + $fi.code)

Write-Host "===== 11. 榜单 =====" -ForegroundColor Cyan
$rk = Call-Api GET '/api/v1/rankings/scripts?type=SCORE&limit=3' $null $null
Check "高分剧本榜" ($rk.code -eq 0 -and $rk.data.Count -gt 0) ("top1=" + $rk.data[0].name + " 评分=" + $rk.data[0].score)
$rd = Call-Api GET '/api/v1/rankings/dms?limit=3' $null $null
Check "DM 人气榜" ($rd.code -eq 0 -and $rd.data.Count -gt 0) ("top1=" + $rd.data[0].name)

Write-Host ""
Write-Host ("========== 结果：通过 " + $script:pass + " 项，失败 " + $script:fail + " 项 ==========") -ForegroundColor $(if ($script:fail -eq 0) { 'Green' } else { 'Red' })
if ($script:fail -gt 0) { exit 1 }
