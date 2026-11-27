# Sprint 2 冒烟：装备与行前准备
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$base = 'http://localhost:18080/api'
$username = 'gear_hiker_' + (Get-Random -Maximum 99999)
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

$summary = [ordered]@{}

# 1. 未登录访问清单应返回 401
$anon = Invoke-Api -Method GET -Path '/gear/checklist'
$summary['未登录拦截401'] = (-not $anon.ok -and $anon.status -eq 401)

# 2. 注册（自动登录）
$register = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
    nickname = '装备测试者'
}
if (-not $register.ok) { throw "注册失败，HTTP $($register.status)" }
$token = $register.response.data.token
$summary['注册返回令牌'] = ($register.response.code -eq 0 -and -not [string]::IsNullOrWhiteSpace($token))

# 3. 装备目录
$catalog = Invoke-Api -Method GET -Path '/gear/catalog' -Token $token
$summary['目录返回10项'] = ($catalog.ok -and $catalog.response.code -eq 0 -and $catalog.response.data.items.Count -eq 10)

# 4. 初始清单：全未准备，必需项缺失
$checklist = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
$items = $checklist.response.data.items
$initial = $checklist.response.data.summary
$summary['清单加载'] = ($checklist.ok -and $items.Count -eq 10)
$summary['初始未就绪'] = ($initial.ready -eq $false -and $initial.requiredTotal -eq 7 -and $initial.requiredMissing.Count -eq 7)

# 5. 更新一项准备状态
$firstMissing = $items | Where-Object { $_.required -eq $true -and $_.prepared -eq $false } | Select-Object -First 1
$updated = Invoke-Api -Method PUT -Path "/gear/checklist/$($firstMissing.gearItemId)" -Token $token -Body @{ prepared = $true }
$summary['单项更新生效'] = ($updated.ok -and $updated.response.data.summary.prepared -eq 1)

# 6. 重复提交幂等
$repeat = Invoke-Api -Method PUT -Path "/gear/checklist/$($firstMissing.gearItemId)" -Token $token -Body @{ prepared = $true }
$summary['重复更新幂等'] = ($repeat.ok -and $repeat.response.data.summary.prepared -eq 1)

# 7. 刷新后状态保留
$reloaded = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
$saved = $reloaded.response.data.items | Where-Object { $_.gearItemId -eq $firstMissing.gearItemId }
$summary['刷新后保留'] = ($reloaded.ok -and $saved.prepared -eq $true)

# 8. 准备全部必需项后 ready=true
foreach ($item in ($reloaded.response.data.items | Where-Object { $_.required -eq $true -and $_.prepared -eq $false })) {
    $result = Invoke-Api -Method PUT -Path "/gear/checklist/$($item.gearItemId)" -Token $token -Body @{ prepared = $true }
    if (-not $result.ok) { throw "更新必需装备失败：$($item.code)" }
}
$readyResp = Invoke-Api -Method GET -Path '/gear/checklist' -Token $token
$readySummary = $readyResp.response.data.summary
$summary['必需齐全就绪'] = ($readyResp.ok -and $readySummary.ready -eq $true -and $readySummary.requiredMissing.Count -eq 0)

# 9. 取消一项后 ready=false
$cancel = Invoke-Api -Method PUT -Path "/gear/checklist/$($firstMissing.gearItemId)" -Token $token -Body @{ prepared = $false }
$summary['取消后未就绪'] = ($cancel.ok -and $cancel.response.data.summary.ready -eq $false)

# 10. 非法 gearItemId 返回业务码 404
$invalid = Invoke-Api -Method PUT -Path '/gear/checklist/999999' -Token $token -Body @{ prepared = $true }
$summary['非法装备404'] = ($null -ne $invalid.response -and $invalid.response.code -eq 404)

# 11. 用户数据隔离：新账号初始为未准备
$username2 = 'gear_hiker2_' + (Get-Random -Maximum 99999)
$register2 = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username2
    password = $password
    nickname = '隔离测试者'
}
$checklist2 = Invoke-Api -Method GET -Path '/gear/checklist' -Token $register2.response.data.token
$summary['用户数据隔离'] = ($checklist2.ok -and $checklist2.response.data.summary.prepared -eq 0)

$summary['测试账号'] = $username
$failed = @($summary.Keys | Where-Object { $_ -ne '测试账号' -and $summary[$_] -ne $true })

$summary | ConvertTo-Json -Depth 6
if ($failed.Count -gt 0) {
    Write-Error "以下检查未通过: $($failed -join ', ')"
    exit 1
}
Write-Output 'SPRINT2_SMOKE_OK'
