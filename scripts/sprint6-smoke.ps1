# Sprint 6 冒烟：SSE 流式对话、只读工具、参数校验、流式中断与状态不变
param([string]$BaseUrl = 'http://localhost:18080/api')
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
# Windows PowerShell 5.1 默认不加载 System.Net.Http，流式中断测试需要显式加载。
Add-Type -AssemblyName System.Net.Http

$base = $BaseUrl.TrimEnd('/')
$password = 'Trail1234'
$mysqlCommand = Get-Command mysql.exe -ErrorAction SilentlyContinue
$mysql = if ($mysqlCommand) { $mysqlCommand.Source } else { $null }
$dbPassword = $env:TRAILMATE_DB_PASSWORD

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
    param([string]$Method, [string]$Path, $Body, [string]$Token)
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
        $json = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
        return @{ ok = $true; status = [int]$resp.StatusCode; response = ($json | ConvertFrom-Json) }
    } catch {
        $status = $null
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        return @{ ok = $false; status = $status }
    }
}

function ConvertFrom-Sse {
    param([string]$Raw)
    $events = New-Object System.Collections.ArrayList
    foreach ($block in [regex]::Split($Raw, '\r?\n\r?\n')) {
        if ([string]::IsNullOrWhiteSpace($block)) { continue }
        $name = ''
        $dataLines = New-Object System.Collections.ArrayList
        foreach ($line in [regex]::Split($block, '\r?\n')) {
            if ($line.StartsWith('event:')) {
                $name = $line.Substring(6).Trim()
            } elseif ($line.StartsWith('data:')) {
                [void]$dataLines.Add($line.Substring(5).TrimStart())
            }
        }
        if ($dataLines.Count -eq 0) { continue }
        try {
            $payload = (($dataLines -join "`n") | ConvertFrom-Json)
        } catch {
            continue
        }
        [void]$events.Add([pscustomobject]@{ name = $name; data = $payload })
    }
    return @($events)
}

function Invoke-Sse {
    param([string]$Token, [string]$Message, [int]$TimeoutSec = 90)
    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    $body = [System.Text.Encoding]::UTF8.GetBytes((@{ message = $Message } | ConvertTo-Json))
    try {
        $resp = Invoke-WebRequest -Method POST -Uri "$base/ai/leader/stream" -Headers $headers `
            -ContentType 'application/json; charset=utf-8' -Body $body -UseBasicParsing -TimeoutSec $TimeoutSec
        $raw = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
        return @{ ok = $true; status = [int]$resp.StatusCode; raw = $raw; events = (ConvertFrom-Sse $raw) }
    } catch {
        $status = $null
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        return @{ ok = $false; status = $status; raw = ''; events = @() }
    }
}

function Get-SseEvent {
    param($Result, [string]$Name)
    return @($Result.events | Where-Object { $_.name -eq $Name })
}

function Get-Done {
    param($Result)
    return @(Get-SseEvent -Result $Result -Name 'done')[0]
}

function Get-Adventure {
    param([string]$Token, [long]$InstanceId)
    return (Invoke-Api -Method GET -Path "/adventures/$InstanceId" -Token $Token).response.data
}

$summary = [ordered]@{}

# 1. 未登录 SSE 请求返回 401
$anon = Invoke-Sse -Token '' -Message '你好'
$summary['未登录流式401'] = (-not $anon.ok -and $anon.status -eq 401)

# 2. 注册、建档、备齐装备并开始旅程
$username = 'sprint6_hiker_' + (Get-Random -Maximum 999999)
$register = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
    nickname = 'Sprint6 冒烟'
}
if (-not $register.ok) { throw "注册失败，HTTP $($register.status)" }
$token = $register.response.data.token
$userId = $register.response.data.user.id
$profile = Invoke-Api -Method POST -Path '/hikers/profile' -Token $token -Body @{
    experienceLevel = 'INTERMEDIATE'
    fitnessLevel    = 'MEDIUM'
    adventureStyle  = 'BALANCED'
    personality     = '谨慎稳健的 Sprint6 测试者'
}
$checklist = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
foreach ($item in @($checklist.response.data.items | Where-Object { $_.required -eq $true -and $_.prepared -eq $false })) {
    Invoke-Api -Method PUT -Path "/gear/checklist/$($item.gearItemId)" -Token $token -Body @{ prepared = $true } | Out-Null
}
$start = Invoke-Api -Method POST -Path '/adventures' -Token $token -Body @{
    sceneCode = 'haizigou'
    requestId = ([guid]::NewGuid().ToString())
}
if (-not $start.ok -or $start.response.code -ne 0) { throw "开始旅程失败：$($start.response.message)" }
$adventure = $start.response.data
$instanceId = [long]$adventure.instanceId
$before = @{
    status = $adventure.status
    version = $adventure.playerState.version
    energy = $adventure.playerState.energy
    time = $adventure.playerState.timeRemainingMin
    water = $adventure.playerState.waterUnits
    food = $adventure.playerState.foodUnits
}
$summary['注册建档与开始旅程'] = ($register.response.code -eq 0 -and $profile.response.code -eq 0 -and $adventure.status -eq 'ACTIVE')

# 3. AI 状态：兼容已配置与降级两种模式
$aiStatus = Invoke-Api -Method GET -Path '/ai/status' -Token $token
$aiAvailable = ($aiStatus.ok -and $aiStatus.response.data.available -eq $true)
Write-Output ("AI_MODE={0} MODEL={1}" -f $(if ($aiAvailable) { 'available' } else { 'degraded' }), $aiStatus.response.data.model)
$summary['AI状态读取'] = ($aiStatus.ok -and $aiStatus.response.code -eq 0)

# 4. 空问题与超长问题在流内被拒绝，不调用模型
$empty = Invoke-Sse -Token $token -Message '   ' -TimeoutSec 30
$emptyDone = Get-Done $empty
$summary['空问题安全拒绝'] = (
    $empty.ok -and $empty.status -eq 200 -and
    $emptyDone.data.degraded -eq $true -and
    [string]$emptyDone.data.error -match '不能为空' -and
    @(Get-SseEvent -Result $empty -Name 'delta').Count -eq 0 -and
    @(Get-SseEvent -Result $empty -Name 'tool').Count -eq 0
)

$long = Invoke-Sse -Token $token -Message ('a' * 501) -TimeoutSec 30
$longDone = Get-Done $long
$summary['超长问题安全拒绝'] = (
    $long.ok -and $long.status -eq 200 -and
    $longDone.data.degraded -eq $true -and
    [string]$longDone.data.error -match '500' -and
    @(Get-SseEvent -Result $long -Name 'delta').Count -eq 0
)

# 5. 正常流式：事件顺序、增量、工具与最终文本（可用模式要求真实工具调用）
$normal = Invoke-Sse -Token $token -Message '请查询我当前的旅程状态：体力、剩余时间、饮水和食物各是多少？接下来能做什么？' -TimeoutSec 90
$normalDone = Get-Done $normal
$normalDelta = @(Get-SseEvent -Result $normal -Name 'delta')
$normalTools = @(Get-SseEvent -Result $normal -Name 'tool')
$toolOk = @($normalTools | Where-Object { $_.data.ok -eq $true })
$firstEvent = if ($normal.events.Count -gt 0) { $normal.events[0].name } else { '' }
$lastEvent = if ($normal.events.Count -gt 0) { $normal.events[$normal.events.Count - 1].name } else { '' }
$summary['SSE事件顺序与最终回复'] = (
    $normal.ok -and $normal.status -eq 200 -and
    $firstEvent -eq 'meta' -and $lastEvent -eq 'done' -and
    -not [string]::IsNullOrWhiteSpace([string]$normalDone.data.reply) -and
    -not [string]::IsNullOrWhiteSpace([string]$normalDone.data.safetyTip) -and
    ($aiAvailable -or $normalDone.data.degraded -eq $true)
)
$summary['流式增量输出'] = ($normalDelta.Count -gt 0 -or -not $aiAvailable)
if ($aiAvailable) {
    $summary['只读工具被调用'] = ($toolOk.Count -gt 0)
} else {
    $summary['只读工具被调用'] = $true
}

# 6. 工具调用前后与流式完成后，游戏状态完全不变
$after = Get-Adventure -Token $token -InstanceId $instanceId
$summary['AI调用后游戏状态不变'] = (
    $after.status -eq $before.status -and
    $after.playerState.version -eq $before.version -and
    $after.playerState.energy -eq $before.energy -and
    $after.playerState.timeRemainingMin -eq $before.time -and
    $after.playerState.waterUnits -eq $before.water -and
    $after.playerState.foodUnits -eq $before.food
)

# 7. 客户端中途断开：读取少量 SSE 后主动断开，等待服务端取消
$interrupted = $false
$interruptError = ''
try {
    $client = New-Object System.Net.Http.HttpClient
    $client.Timeout = [TimeSpan]::FromSeconds(30)
    $client.DefaultRequestHeaders.Authorization =
        [System.Net.Http.Headers.AuthenticationHeaderValue]::new('Bearer', $token)
    $json = (@{ message = '请详细说明海子沟路线和当前状态，越详细越好。' } | ConvertTo-Json)
    $content = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, 'application/json')
    $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::Post, "$base/ai/leader/stream")
    $request.Content = $content
    $response = $client.SendAsync($request, [System.Net.Http.HttpCompletionOption]::ResponseHeadersRead).Result
    $stream = $response.Content.ReadAsStreamAsync().Result
    $reader = New-Object System.IO.StreamReader($stream, [System.Text.Encoding]::UTF8)
    for ($i = 0; $i -lt 6; $i++) { $null = $reader.ReadLine() }
    $reader.Dispose()
    $response.Dispose()
    $client.Dispose()
    $interrupted = $true
    Start-Sleep -Seconds 2
} catch {
    $interrupted = $false
    $interruptError = $_.Exception.Message
}
$afterInterrupt = Get-Adventure -Token $token -InstanceId $instanceId
if (-not $interrupted) { Write-Output ("INTERRUPT_DEBUG={0}" -f $interruptError) }
$summary['流式中断后状态不变'] = (
    $interrupted -and
    $afterInterrupt.status -eq $before.status -and
    $afterInterrupt.playerState.version -eq $before.version -and
    $afterInterrupt.playerState.energy -eq $before.energy
)

# 8. 用户隔离：他人旅程返回 404；他人流式问答不能看到本用户旅程事实
$usernameB = 'sprint6_other_' + (Get-Random -Maximum 999999)
$registerB = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $usernameB
    password = $password
    nickname = 'Sprint6 隔离用户'
}
$tokenB = $registerB.response.data.token
$otherView = Invoke-Api -Method GET -Path "/adventures/$instanceId" -Token $tokenB
$otherStream = Invoke-Sse -Token $tokenB -Message '请调用 getCurrentAdventureStatus 工具查询我的当前旅程状态。' -TimeoutSec 60
$otherDone = Get-Done $otherStream
$otherReply = [string]$otherDone.data.reply
$summary['他人旅程404'] = ($otherView.ok -and $otherView.response.code -eq 404)
$summary['他人无法读取本用户旅程'] = (
    -not $otherReply.Contains('沟口') -and
    -not $otherReply.Contains('100 / 100')
)

# 9. ai_call_log：本用户至少 4 次 LEADER_CHAT（空问题、超长、正常、中断）
$logCount = -1
$logBadStatus = -1
if ($mysql -and -not [string]::IsNullOrWhiteSpace($dbPassword)) {
    $query = "SELECT COUNT(*), SUM(CASE WHEN capability = 'LEADER_CHAT' AND status IN ('SUCCESS','DEGRADED','FAILED') THEN 0 ELSE 1 END) FROM trailmate.ai_call_log WHERE user_id = $userId;"
    $previousEap = $ErrorActionPreference
    $previousMysqlPwd = $env:MYSQL_PWD
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $dbPassword
    $row = (& $mysql --host=127.0.0.1 --port=3306 --user=root --skip-column-names --batch --execute="$query" 2>$null)
    $ErrorActionPreference = $previousEap
    if ($null -eq $previousMysqlPwd) {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    } else {
        $env:MYSQL_PWD = $previousMysqlPwd
    }
    $parts = ([string]$row).Trim() -split "`t"
    if ($parts.Count -ge 2) {
        $logCount = [int]$parts[0]
        $logBadStatus = [int]$parts[1]
    }
}
$summary['调用日志落库且能力正确'] = ($logCount -ge 4 -and $logBadStatus -eq 0)
Write-Output ("AI_LOG_COUNT={0} BAD_STATUS={1}" -f $logCount, $logBadStatus)

# 汇总
$failed = @($summary.Keys | Where-Object { -not $summary[$_] })
foreach ($key in $summary.Keys) {
    $mark = if ($summary[$key]) { 'PASS' } else { 'FAIL' }
    Write-Output ("[{0}] {1}" -f $key, $mark)
}
Write-Output ("SPRINT6_SMOKE_TOTAL={0} PASSED={1} FAILED={2}" -f $summary.Count, ($summary.Count - $failed.Count), $failed.Count)
if ($failed.Count -gt 0) {
    throw ("Sprint6 冒烟失败：{0}" -f ($failed -join ', '))
}
Write-Output 'SPRINT6_SMOKE_OK'
