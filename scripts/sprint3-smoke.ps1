# Sprint 3 冒烟：冒险引擎
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$base = 'http://localhost:18080/api'
$password = 'Trail1234'

# 等待后端就绪
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        Invoke-RestMethod -Uri "$base/system/health" -TimeoutSec 2 | Out-Null
        $ready = $true
        break
    } catch {
        Start-Sleep -Seconds 1
    }
}
if (-not $ready) { throw '后端未在预期时间内启动' }

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        $Body,
        [string]$Token
    )
    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    try {
        $params = @{
            Method      = $Method
            Uri         = "$base$Path"
            Headers     = $headers
            ContentType = 'application/json; charset=utf-8'
        }
        if ($null -ne $Body) { $params['Body'] = ($Body | ConvertTo-Json -Depth 5) }
        $resp = Invoke-RestMethod @params
        return @{ ok = $true; response = $resp }
    } catch {
        $status = $null
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        return @{ ok = $false; status = $status }
    }
}

function New-RequestId {
    return [guid]::NewGuid().ToString()
}

$summary = [ordered]@{}

# 1. 未登录访问旅程接口应返回 401
$anon = Invoke-Api -Method GET -Path '/adventures/active'
$summary['未登录拦截401'] = (-not $anon.ok -and $anon.status -eq 401)

# 2. 注册并建档
$username = 'adv_hiker_' + (Get-Random -Maximum 99999)
$register = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
    nickname = '冒险测试者'
}
if (-not $register.ok) { throw "注册失败，HTTP $($register.status)" }
$token = $register.response.data.token
$profile = Invoke-Api -Method POST -Path '/hikers/profile' -Token $token -Body @{
    experienceLevel = 'INTERMEDIATE'
    fitnessLevel    = 'MEDIUM'
    adventureStyle  = 'BALANCED'
    personality     = '谨慎稳健的冒烟测试者'
}
$summary['注册并建档'] = ($register.response.code -eq 0 -and -not [string]::IsNullOrWhiteSpace($token) -and $profile.response.code -eq 0)

# 3. 场景列表与详情
$scenes = Invoke-Api -Method GET -Path '/scenes' -Token $token
$summary['场景列表'] = ($scenes.ok -and $scenes.response.code -eq 0 -and $scenes.response.data.items.Count -eq 1 -and $scenes.response.data.items[0].code -eq 'haizigou')

$detail = Invoke-Api -Method GET -Path '/scenes/haizigou' -Token $token
$locations = @($detail.response.data.locations)
$goukou = $locations | Where-Object { $_.code -eq 'goukou' } | Select-Object -First 1
$guozhuangping = $locations | Where-Object { $_.code -eq 'guozhuangping' } | Select-Object -First 1
$xiniuhai = $locations | Where-Object { $_.code -eq 'xiniuhai' } | Select-Object -First 1
$summary['场景地点7个'] = ($detail.ok -and $locations.Count -eq 7)
$summary['起终点与安全提示'] = ($goukou.start -eq $true -and $xiniuhai.end -eq $true -and -not [string]::IsNullOrWhiteSpace($detail.response.data.safetyTip))

# 4. 装备未备齐时开始旅程应被阻断
$blocked = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
$summary['装备未齐阻断409'] = ($blocked.ok -and $blocked.response.code -eq 409)

# 5. 备齐全部必需装备
$checklist = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
foreach ($item in @($checklist.response.data.items | Where-Object { $_.required -eq $true -and $_.prepared -eq $false })) {
    $result = Invoke-Api -Method PUT -Path "/gear/checklist/$($item.gearItemId)" -Token $token -Body @{ prepared = $true }
    if (-not $result.ok) { throw "更新必需装备失败：$($item.code)" }
}
$checklist2 = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
$summary['装备备齐'] = ($checklist2.ok -and $checklist2.response.data.summary.ready -eq $true)

# 6. 开始旅程：初始状态
$start = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
if (-not $start.ok -or $start.response.code -ne 0) { throw "开始旅程失败：$($start.response.message)" }
$adv = $start.response.data
$instanceId = $adv.instanceId
$summary['开始旅程初始状态'] = (
    $adv.status -eq 'ACTIVE' -and
    $adv.currentLocation.code -eq 'goukou' -and
    $adv.playerState.energy -eq 100 -and
    $adv.playerState.timeRemainingMin -eq 480 -and
    $adv.playerState.waterUnits -eq 2 -and
    $adv.playerState.foodUnits -eq 2 -and
    $adv.playerState.version -eq 0 -and
    @($adv.availableActions | Where-Object { $_.type -eq 'MOVE' }).Count -ge 1
)

# 7. 重复开始旅程幂等
$again = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
$summary['重复开始幂等'] = ($again.ok -and $again.response.code -eq 0 -and $again.response.data.instanceId -eq $instanceId)

# 8. 当前活动旅程
$active = Invoke-Api -Method GET -Path '/adventures/active' -Token $token
$summary['当前旅程'] = ($active.ok -and $active.response.code -eq 0 -and $active.response.data.instanceId -eq $instanceId)

# 9. MOVE 到锅庄坪
$moveRequestId = New-RequestId
$move = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'MOVE'
    targetLocationId = $guozhuangping.id
    requestId       = $moveRequestId
    expectedVersion = 0
}
$moveAdv = $move.response.data.adventure
$summary['MOVE结算'] = (
    $move.ok -and $move.response.code -eq 0 -and
    $moveAdv.status -eq 'ACTIVE' -and
    $moveAdv.currentLocation.code -eq 'guozhuangping' -and
    $moveAdv.playerState.energy -eq 92 -and
    $moveAdv.playerState.timeRemainingMin -eq 450 -and
    $moveAdv.playerState.version -eq 1
)

# 10. 重复 requestId 返回首次结果，不重复结算
$duplicate = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'MOVE'
    targetLocationId = $guozhuangping.id
    requestId       = $moveRequestId
    expectedVersion = 0
}
$dupAdv = $duplicate.response.data.adventure
$summary['requestId幂等'] = (
    $duplicate.ok -and $duplicate.response.code -eq 0 -and
    $dupAdv.playerState.energy -eq 92 -and
    $dupAdv.playerState.version -eq 1 -and
    $duplicate.response.data.summary -eq $move.response.data.summary
)

# 11. 过期版本号返回 409
$stale = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'REST'
    requestId       = (New-RequestId)
    expectedVersion = 0
}
$summary['版本冲突409'] = ($stale.ok -and $stale.response.code -eq 409)

# 12. REST 恢复体力
$rest = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'REST'
    requestId       = (New-RequestId)
    expectedVersion = 1
}
$restAdv = $rest.response.data.adventure
$summary['REST结算'] = ($rest.ok -and $rest.response.code -eq 0 -and $restAdv.playerState.energy -eq 100 -and $restAdv.playerState.timeRemainingMin -eq 430 -and $restAdv.playerState.version -eq 2)

# 13. DRINK 消耗饮水
$drink = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'DRINK'
    requestId       = (New-RequestId)
    expectedVersion = 2
}
$drinkAdv = $drink.response.data.adventure
$summary['DRINK结算'] = ($drink.ok -and $drink.response.code -eq 0 -and $drinkAdv.playerState.waterUnits -eq 1 -and $drinkAdv.playerState.energy -eq 100 -and $drinkAdv.playerState.timeRemainingMin -eq 428 -and $drinkAdv.playerState.version -eq 3)

# 14. EXPLORE 当前地点一次
$explore = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = (New-RequestId)
    expectedVersion = 3
}
$exploreAdv = $explore.response.data.adventure
$summary['EXPLORE结算'] = ($explore.ok -and $explore.response.code -eq 0 -and $exploreAdv.playerState.energy -eq 90 -and $exploreAdv.playerState.timeRemainingMin -eq 413 -and $exploreAdv.playerState.version -eq 4 -and @($exploreAdv.availableActions | Where-Object { $_.type -eq 'EXPLORE' }).Count -eq 0)

# 15. 同一地点重复探索返回 409
$exploreAgain = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = (New-RequestId)
    expectedVersion = 4
}
$summary['重复探索409'] = ($exploreAgain.ok -and $exploreAgain.response.code -eq 409)

# 16. 日志分页倒序
$logs = Invoke-Api -Method GET -Path "/adventures/$instanceId/logs?page=1&pageSize=2" -Token $token
$summary['日志分页'] = (
    $logs.ok -and $logs.response.code -eq 0 -and
    $logs.response.data.total -ge 4 -and
    @($logs.response.data.items).Count -eq 2 -and
    $logs.response.data.items[0].actionType -eq 'EXPLORE' -and
    $logs.response.data.items[1].actionType -eq 'DRINK'
)

# 17. 暂停旅程
$pause = Invoke-Api -Method POST -Path "/adventures/$instanceId/pause" -Token $token
$summary['暂停'] = ($pause.ok -and $pause.response.code -eq 0 -and $pause.response.data.status -eq 'PAUSED')

# 18. 暂停后行动返回 409
$pausedAction = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'OBSERVE'
    requestId       = (New-RequestId)
    expectedVersion = $pause.response.data.playerState.version
}
$summary['暂停后行动409'] = ($pausedAction.ok -and $pausedAction.response.code -eq 409)

# 19. 继续旅程
$resume = Invoke-Api -Method POST -Path "/adventures/$instanceId/resume" -Token $token
$summary['继续'] = ($resume.ok -and $resume.response.code -eq 0 -and $resume.response.data.status -eq 'ACTIVE')

# 20. 安全结束并释放活动旅程
$end = Invoke-Api -Method POST -Path "/adventures/$instanceId/end" -Token $token -Body @{ reason = 'smoke_done' }
$summary['安全结束'] = ($end.ok -and $end.response.code -eq 0 -and $end.response.data.status -eq 'ABORTED' -and $end.response.data.endReason -eq 'smoke_done' -and @($end.response.data.availableActions).Count -eq 0)
$activeAfter = Invoke-Api -Method GET -Path '/adventures/active' -Token $token
$summary['结束后无活动'] = ($activeAfter.ok -and $null -eq $activeAfter.response.data)

# 21. 用户隔离：其他用户不可查看
$username2 = 'adv_hiker2_' + (Get-Random -Maximum 99999)
$register2 = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username2
    password = $password
    nickname = '隔离测试者'
}
$token2 = $register2.response.data.token
$otherView = Invoke-Api -Method GET -Path "/adventures/$instanceId" -Token $token2
$summary['用户隔离404'] = ($otherView.ok -and $otherView.response.code -eq 404)

# 22. 体力耗尽自动安全结束
$start2 = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
$instanceId2 = $start2.response.data.instanceId
$version2 = 0
$autoOk = $true
$lastAdv = $null
for ($i = 0; $i -lt 13; $i++) {
    $targetId = if ($i % 2 -eq 0) { $guozhuangping.id } else { $goukou.id }
    $step = Invoke-Api -Method POST -Path "/adventures/$instanceId2/actions" -Token $token -Body @{
        actionType      = 'MOVE'
        targetLocationId = $targetId
        requestId       = (New-RequestId)
        expectedVersion = $version2
    }
    if (-not $step.ok -or $step.response.code -ne 0) {
        $autoOk = $false
        break
    }
    $lastAdv = $step.response.data.adventure
    $version2 = $lastAdv.playerState.version
}
$summary['体力耗尽自动结束'] = (
    $autoOk -and $null -ne $lastAdv -and
    $lastAdv.status -eq 'ABORTED' -and
    $lastAdv.endReason -eq 'energy_exhausted' -and
    $lastAdv.playerState.energy -eq 0
)
$activeAfter2 = Invoke-Api -Method GET -Path '/adventures/active' -Token $token
$summary['自动结束无活动'] = ($activeAfter2.ok -and $null -eq $activeAfter2.response.data)

$summary['测试账号'] = $username
$failed = @($summary.Keys | Where-Object { $_ -ne '测试账号' -and $summary[$_] -ne $true })

$summary | ConvertTo-Json -Depth 6
if ($failed.Count -gt 0) {
    Write-Error "以下检查未通过: $($failed -join ', ')"
    exit 1
}
Write-Output 'SPRINT3_SMOKE_OK'
