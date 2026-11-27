# Sprint 4 冒烟：任务、事件、NPC 与旅程总结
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
            Method          = $Method
            Uri             = "$base$Path"
            Headers         = $headers
            ContentType     = 'application/json; charset=utf-8'
            UseBasicParsing = $true
        }
        if ($null -ne $Body) {
            $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 5))
        }
        $resp = Invoke-WebRequest @params
        # PowerShell 5.1 默认按 Latin-1 解码 JSON 响应，这里显式用 UTF-8 还原中文。
        $json = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
        return @{ ok = $true; response = ($json | ConvertFrom-Json) }
    } catch {
        $status = $null
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        return @{ ok = $false; status = $status }
    }
}

function New-RequestId {
    return [guid]::NewGuid().ToString()
}

function Find-Location {
    param($Locations, [string]$Code)
    return $Locations | Where-Object { $_.code -eq $Code } | Select-Object -First 1
}

$summary = [ordered]@{}

# 1. 未登录访问总结应返回 401
$anon = Invoke-Api -Method GET -Path '/adventures/1/summary'
$summary['未登录总结401'] = (-not $anon.ok -and $anon.status -eq 401)

# 2. 注册、建档、备齐装备
$username = 'mis_hiker_' + (Get-Random -Maximum 99999)
$register = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
    nickname = '任务事件测试者'
}
if (-not $register.ok) { throw "注册失败，HTTP $($register.status)" }
$token = $register.response.data.token
$profile = Invoke-Api -Method POST -Path '/hikers/profile' -Token $token -Body @{
    experienceLevel = 'INTERMEDIATE'
    fitnessLevel    = 'MEDIUM'
    adventureStyle  = 'BALANCED'
    personality     = '谨慎稳健的冒烟测试者'
}
$checklist = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
foreach ($item in @($checklist.response.data.items | Where-Object { $_.required -eq $true -and $_.prepared -eq $false })) {
    Invoke-Api -Method PUT -Path "/gear/checklist/$($item.gearItemId)" -Token $token -Body @{ prepared = $true } | Out-Null
}
$checklist2 = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
$summary['注册建档备装备'] = (
    $register.response.code -eq 0 -and
    $profile.response.code -eq 0 -and
    $checklist2.response.data.summary.ready -eq $true
)

# 3. 场景地点坐标
$detail = Invoke-Api -Method GET -Path '/scenes/haizigou' -Token $token
$locations = @($detail.response.data.locations)
$goukou = Find-Location $locations 'goukou'
$guozhuangping = Find-Location $locations 'guozhuangping'
$chaoshanping = Find-Location $locations 'chaoshanping'
$dajianbao = Find-Location $locations 'dajianbao'
$dahaizi = Find-Location $locations 'dahaizi'
$huahaizi = Find-Location $locations 'huahaizi'
$xiniuhai = Find-Location $locations 'xiniuhai'

# 4. 开始旅程：任务与 NPC 初始视图
$start = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
if (-not $start.ok -or $start.response.code -ne 0) { throw "开始旅程失败：$($start.response.message)" }
$adv = $start.response.data
$instanceId = $adv.instanceId
$missions0 = @($adv.missions)
$mainMission = $missions0 | Where-Object { $_.code -eq 'main_reach_end' } | Select-Object -First 1
$exploreMission = $missions0 | Where-Object { $_.code -eq 'explore_three' } | Select-Object -First 1
$summary['开始视图含任务'] = (
    $missions0.Count -eq 2 -and
    $mainMission.objectiveType -eq 'REACH_END' -and
    $mainMission.progress -eq 0 -and
    $mainMission.completed -eq $false -and
    $exploreMission.objectiveValue -eq 3 -and
    $exploreMission.progress -eq 0
)
$summary['起点NPC'] = (
    @($adv.currentNpcs).Count -eq 1 -and
    $adv.currentNpcs[0].code -eq 'npc_ranger_amu'
)
$summary['初始无事件'] = (@($adv.latestEvents).Count -eq 0)

# 5. 探索沟口：触发事件并对任务计数
$exploreRequestId = New-RequestId
$explore = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = $exploreRequestId
    expectedVersion = 0
}
$exploreAdv = $explore.response.data.adventure
$exploreMissionAfter = @($exploreAdv.missions) | Where-Object { $_.code -eq 'explore_three' } | Select-Object -First 1
$summary['探索触发事件'] = (
    $explore.ok -and $explore.response.code -eq 0 -and
    $explore.response.data.summary.Contains('触发见闻') -and
    @($exploreAdv.latestEvents).Count -eq 1 -and
    $exploreAdv.latestEvents[0].code -eq 'goukou_notice' -and
    $exploreAdv.latestEvents[0].locationName -eq '沟口' -and
    $exploreMissionAfter.progress -eq 1 -and
    $exploreAdv.playerState.energy -eq 90 -and
    $exploreAdv.playerState.timeRemainingMin -eq 465
)
$summary['重复探索409'] = (Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = (New-RequestId)
    expectedVersion = 1
}).response.code -eq 409

# 6. 重复 requestId 返回首次结果，事件不重复记录
$duplicate = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = $exploreRequestId
    expectedVersion = 0
}
$summary['requestId幂等不重复触发'] = (
    $duplicate.ok -and $duplicate.response.code -eq 0 -and
    @($duplicate.response.data.adventure.latestEvents).Count -eq 1
)

# 7. 移动到锅庄坪并探索：探索任务 2/3
$move1 = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType       = 'MOVE'
    targetLocationId = $guozhuangping.id
    requestId        = (New-RequestId)
    expectedVersion  = 1
}
$move1Adv = $move1.response.data.adventure
$explore2 = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = (New-RequestId)
    expectedVersion = $move1Adv.playerState.version
}
$explore2Adv = $explore2.response.data.adventure
$summary['锅庄坪探索'] = (
    $move1Adv.currentLocation.code -eq 'guozhuangping' -and
    $move1Adv.playerState.energy -eq 82 -and
    @($explore2Adv.latestEvents | Where-Object { $_.code -eq 'guozhuangping_wind' }).Count -eq 1 -and
    (@($explore2Adv.missions) | Where-Object { $_.code -eq 'explore_three' } | Select-Object -First 1).progress -eq 2
)

# 8. 到达朝山坪：ARRIVE 事件
$move2 = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType       = 'MOVE'
    targetLocationId = $chaoshanping.id
    requestId        = (New-RequestId)
    expectedVersion  = $explore2Adv.playerState.version
}
$move2Adv = $move2.response.data.adventure
$summary['ARRIVE事件'] = (
    $move2Adv.currentLocation.code -eq 'chaoshanping' -and
    @($move2Adv.latestEvents | Where-Object { $_.code -eq 'chaoshanping_platform' }).Count -eq 1 -and
    $move2.response.data.summary.Contains('观景台')
)

# 9. 探索朝山坪：探索任务 3/3 完成
$explore3 = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = (New-RequestId)
    expectedVersion = $move2Adv.playerState.version
}
$explore3Adv = $explore3.response.data.adventure
$exploreMissionDone = @($explore3Adv.missions) | Where-Object { $_.code -eq 'explore_three' } | Select-Object -First 1
$summary['探索任务完成'] = (
    $exploreMissionDone.progress -eq 3 -and
    $exploreMissionDone.completed -eq $true -and
    (@($explore3Adv.missions) | Where-Object { $_.code -eq 'main_reach_end' } | Select-Object -First 1).completed -eq $false
)

# 10. 休息补体力，然后走完主线
$rest = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType      = 'REST'
    requestId       = (New-RequestId)
    expectedVersion = $explore3Adv.playerState.version
}
$version = $rest.response.data.adventure.playerState.version

$route = @($dajianbao, $dahaizi, $huahaizi, $xiniuhai)
$lastAdv = $null
$routeOk = $true
foreach ($target in $route) {
    $step = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
        actionType       = 'MOVE'
        targetLocationId = $target.id
        requestId        = (New-RequestId)
        expectedVersion  = $version
    }
    if (-not $step.ok -or $step.response.code -ne 0) {
        $routeOk = $false
        break
    }
    $lastAdv = $step.response.data.adventure
    $version = $lastAdv.playerState.version
}
$summary['主线抵达终点'] = (
    $routeOk -and $null -ne $lastAdv -and
    $lastAdv.status -eq 'COMPLETED' -and
    $lastAdv.endReason -eq 'reached_end' -and
    $lastAdv.currentLocation.code -eq 'xiniuhai' -and
    $lastAdv.playerState.energy -eq 16 -and
    $lastAdv.playerState.version -eq 10 -and
    @($lastAdv.availableActions).Count -eq 0
)

# 11. 旅程总结：足迹、任务、事件与统计
$journey = Invoke-Api -Method GET -Path "/adventures/$instanceId/summary" -Token $token
$jm = $journey.response.data
$eventIds = @($jm.events | ForEach-Object { $_.eventId })
$mainDone = @($jm.missions) | Where-Object { $_.code -eq 'main_reach_end' } | Select-Object -First 1
$exploreDone = @($jm.missions) | Where-Object { $_.code -eq 'explore_three' } | Select-Object -First 1
$summary['总结接口'] = (
    $journey.ok -and $journey.response.code -eq 0 -and
    $jm.instanceId -eq $instanceId -and
    $jm.status -eq 'COMPLETED' -and
    $jm.endReason -eq 'reached_end' -and
    $jm.scene.code -eq 'haizigou' -and
    $jm.finalLocation.code -eq 'xiniuhai' -and
    @($jm.visitedLocations).Count -eq 7 -and
    $jm.exploredLocationCount -eq 3 -and
    $jm.durationMinutes -ge 0 -and
    $jm.endingNarrative.Contains('安全返程')
)
$summary['总结任务与事件'] = (
    $mainDone.completed -eq $true -and
    $mainDone.progress -eq 1 -and
    $exploreDone.completed -eq $true -and
    $exploreDone.progress -eq 3 -and
    @($jm.events).Count -eq 6 -and
    ($eventIds | Sort-Object -Unique).Count -eq $eventIds.Count -and
    @($jm.events | Where-Object { $_.code -eq 'xiniuhai_arrive' -and $_.locationName -eq '犀牛海' }).Count -eq 1
)
$summary['总结行动统计'] = (
    $jm.stats.actionCount -eq 10 -and
    $jm.stats.moveCount -eq 6 -and
    $jm.stats.restCount -eq 1 -and
    $jm.stats.exploreCount -eq 3 -and
    $jm.stats.observeCount -eq 0 -and
    $jm.stats.drinkCount -eq 0 -and
    $jm.stats.eatCount -eq 0
)

# 12. 用户隔离：他人不可查看总结
$username2 = 'mis_hiker2_' + (Get-Random -Maximum 99999)
$register2 = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username2
    password = $password
    nickname = '隔离测试者'
}
$token2 = $register2.response.data.token
$otherSummary = Invoke-Api -Method GET -Path "/adventures/$instanceId/summary" -Token $token2
$summary['总结用户隔离404'] = ($otherSummary.ok -and $otherSummary.response.code -eq 404)

# 13. 进行中的旅程可查看总结
$start2 = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
$instanceId2 = $start2.response.data.instanceId
$journey2 = Invoke-Api -Method GET -Path "/adventures/$instanceId2/summary" -Token $token
$summary['进行中总结'] = (
    $journey2.ok -and $journey2.response.code -eq 0 -and
    $journey2.response.data.status -eq 'ACTIVE' -and
    $null -eq $journey2.response.data.durationMinutes -and
    @($journey2.response.data.visitedLocations).Count -eq 1 -and
    @($journey2.response.data.events).Count -eq 0 -and
    (@($journey2.response.data.missions) | Where-Object { $_.code -eq 'main_reach_end' } | Select-Object -First 1).progress -eq 0
)

# 14. 新实例重新触发事件（每实例独立一次）
$explore4 = Invoke-Api -Method POST -Path "/adventures/$instanceId2/actions" -Token $token -Body @{
    actionType      = 'EXPLORE'
    requestId       = (New-RequestId)
    expectedVersion = 0
}
$summary['新实例事件独立'] = (
    $explore4.ok -and $explore4.response.code -eq 0 -and
    @($explore4.response.data.adventure.latestEvents).Count -eq 1
)

$summary['测试账号'] = $username
$failed = @($summary.Keys | Where-Object { $_ -ne '测试账号' -and $summary[$_] -ne $true })

$summary | ConvertTo-Json -Depth 6
if ($failed.Count -gt 0) {
    Write-Error "以下检查未通过: $($failed -join ', ')"
    exit 1
}
Write-Output 'SPRINT4_SMOKE_OK'
