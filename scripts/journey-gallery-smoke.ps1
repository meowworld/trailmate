# 路线相册冒烟：节点照片、到达点亮、探索状态与本地静态资源
param(
    [string]$BaseUrl = 'http://localhost:18080/api'
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$base = $BaseUrl.TrimEnd('/')
$password = 'Trail1234'
$repoRoot = if ($PSScriptRoot) { Split-Path -Parent $PSScriptRoot } else { (Get-Location).Path }
$webRoot = Join-Path $repoRoot 'trailmate-web'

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
            $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 6))
        }
        $resp = Invoke-WebRequest @params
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

$result = [ordered]@{}
$username = 'route_gallery_' + (Get-Random -Maximum 99999)
$register = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
    nickname = '路线相册测试者'
}
if (-not $register.ok) { throw "注册失败，HTTP $($register.status)" }
$token = $register.response.data.token

$profile = Invoke-Api -Method POST -Path '/hikers/profile' -Token $token -Body @{
    experienceLevel = 'INTERMEDIATE'
    fitnessLevel    = 'MEDIUM'
    adventureStyle  = 'BALANCED'
    personality     = '路线视觉冒烟测试者'
}
$checklist = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
foreach ($item in @($checklist.response.data.items | Where-Object { $_.required -eq $true -and $_.prepared -ne $true })) {
    Invoke-Api -Method PUT -Path "/gear/checklist/$($item.gearItemId)" -Token $token -Body @{ prepared = $true } | Out-Null
}
$checklist2 = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
$result['注册建档备装备'] = (
    $register.response.code -eq 0 -and
    $profile.response.code -eq 0 -and
    $checklist2.response.data.summary.ready -eq $true
)

$scene = Invoke-Api -Method GET -Path '/scenes/haizigou' -Token $token
$locations = @($scene.response.data.locations)
$allPhotoUrls = @($locations | ForEach-Object { $_.photos } | ForEach-Object { $_.imageUrl })
$allMotionUrls = @($locations | ForEach-Object { $_.photos } | Where-Object { $_.motionUrl } | ForEach-Object { $_.motionUrl })
$missingAssets = @(
    @($allPhotoUrls + $allMotionUrls) |
        Where-Object {
            $relative = $_.TrimStart('/').Replace('/', [IO.Path]::DirectorySeparatorChar)
            -not (Test-Path -LiteralPath (Join-Path $webRoot "public/$relative"))
        }
)
$result['场景7节点均配2至3图'] = (
    $locations.Count -eq 7 -and
    @($locations | Where-Object { @($_.photos).Count -lt 2 -or @($_.photos).Count -gt 3 }).Count -eq 0
)
$result['本地图片与动图文件齐全'] = ($allPhotoUrls.Count -eq 20 -and $allMotionUrls.Count -eq 10 -and $missingAssets.Count -eq 0)

$start = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = (New-RequestId)
}
if (-not $start.ok -or $start.response.code -ne 0) { throw "开始旅程失败：$($start.response.message)" }
$adv = $start.response.data
$instanceId = $adv.instanceId
$route0 = @($adv.routeNodes)
$current0 = $route0 | Where-Object { $_.current -eq $true } | Select-Object -First 1
$result['开始时仅起点点亮'] = (
    $route0.Count -eq 7 -and
    @($route0 | Where-Object { $_.visited -eq $true }).Count -eq 1 -and
    $current0.location.code -eq 'goukou'
)

$move = $adv.availableActions | Where-Object {
    $_.type -eq 'MOVE' -and $_.targetLocationName -eq '锅庄坪'
} | Select-Object -First 1
if (-not $move) { throw '未找到前往锅庄坪的移动行动' }
$moveResult = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType       = 'MOVE'
    targetLocationId = $move.targetLocationId
    requestId        = (New-RequestId)
    expectedVersion  = $adv.playerState.version
}
if (-not $moveResult.ok -or $moveResult.response.code -ne 0) {
    throw "移动失败：$($moveResult.response.message)"
}
$adv2 = $moveResult.response.data.adventure
$route2 = @($adv2.routeNodes)
$current2 = $route2 | Where-Object { $_.current -eq $true } | Select-Object -First 1
$result['移动到达后节点自动点亮'] = (
    $current2.location.code -eq 'guozhuangping' -and
    $current2.visited -eq $true -and
    @($route2 | Where-Object { $_.visited -eq $true }).Count -eq 2 -and
    @($current2.location.photos).Count -eq 3
)

$explore = Invoke-Api -Method POST -Path "/adventures/$instanceId/actions" -Token $token -Body @{
    actionType       = 'EXPLORE'
    requestId        = (New-RequestId)
    expectedVersion  = $adv2.playerState.version
}
if (-not $explore.ok -or $explore.response.code -ne 0) {
    throw "探索失败：$($explore.response.message)"
}
$adv3 = $explore.response.data.adventure
$current3 = @($adv3.routeNodes) | Where-Object { $_.current -eq $true } | Select-Object -First 1
$result['探索状态同步到路线'] = ($current3.explored -eq $true)

$journey = Invoke-Api -Method GET -Path "/adventures/$instanceId/summary" -Token $token
$visited = @($journey.response.data.visitedLocations)
$result['总结足迹保留相册'] = (
    $journey.response.code -eq 0 -and
    $visited.Count -eq 2 -and
    @($visited | Where-Object { @($_.photos).Count -lt 2 }).Count -eq 0
)

$result.GetEnumerator() | ForEach-Object {
    [pscustomobject]@{ Check = $_.Key; Passed = [bool]$_.Value }
} | Format-Table -AutoSize

$failed = @($result.GetEnumerator() | Where-Object { -not $_.Value })
if ($failed.Count -gt 0) {
    Write-Output "路径相册冒烟失败：$($failed.Key -join '、')"
    exit 1
}

Write-Output "测试账号：$username"
Write-Output 'JOURNEY_GALLERY_SMOKE_OK'
