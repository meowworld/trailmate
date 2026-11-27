# TrailMate Sprint 1 冒烟测试：健康检查 → 注册 → 未登录拦截 → 档案 CRUD → 重新登录 → 登出
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$base = 'http://localhost:18080/api'
$username = 'trail_hiker_' + (Get-Random -Maximum 99999)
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

# 1. 未登录访问档案应返回 401
$anon = Invoke-Api -Method GET -Path '/hikers/profile'
$summary['未登录拦截401'] = (-not $anon.ok -and $anon.status -eq 401)

# 2. 注册（自动登录）
$register = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
    nickname = '山野测试者'
}
if (-not $register.ok) { throw "注册失败，HTTP $($register.status)" }
$token = $register.response.data.token
$summary['注册返回令牌'] = ($register.response.code -eq 0 -and -not [string]::IsNullOrWhiteSpace($token))

# 3. 重复注册应被拒绝
$duplicate = Invoke-Api -Method POST -Path '/auth/register' -Body @{
    username = $username
    password = $password
}
$summary['重复用户名409'] = ($duplicate.response.code -eq 409)

# 4. 查询档案（尚未创建，data 为 null）
$profileBefore = Invoke-Api -Method GET -Path '/hikers/profile' -Token $token
$summary['初始档案为空'] = ($profileBefore.ok -and $null -eq $profileBefore.response.data)

# 5. 创建档案
$created = Invoke-Api -Method POST -Path '/hikers/profile' -Token $token -Body @{
    experienceLevel = 'BEGINNER'
    fitnessLevel    = 'MEDIUM'
    adventureStyle  = 'BALANCED'
    personality     = '谨慎的观察者'
}
$summary['创建档案成功'] = ($created.ok -and $created.response.data.profileCompleted -eq $true)

# 6. 更新档案
$updated = Invoke-Api -Method PUT -Path '/hikers/profile' -Token $token -Body @{
    experienceLevel = 'INTERMEDIATE'
    fitnessLevel    = 'HIGH'
    adventureStyle  = 'CHALLENGING'
    personality     = '挑战型徒步者'
}
$summary['更新档案成功'] = ($updated.ok -and $updated.response.data.adventureStyle -eq 'CHALLENGING')

# 7. 重新登录
$login = Invoke-Api -Method POST -Path '/auth/login' -Body @{ username = $username; password = $password }
$summary['密码登录成功'] = ($login.ok -and -not [string]::IsNullOrWhiteSpace($login.response.data.token))

# 8. 错误密码应返回 401
$badLogin = Invoke-Api -Method POST -Path '/auth/login' -Body @{ username = $username; password = 'WrongPass1' }
$summary['错误密码401'] = ($badLogin.response.code -eq 401)

# 9. 当前用户接口
$me = Invoke-Api -Method GET -Path '/auth/me' -Token $login.response.data.token
$summary['当前用户正确'] = ($me.ok -and $me.response.data.username -eq $username)

# 10. 登出后访问应失效
Invoke-Api -Method POST -Path '/auth/logout' -Token $login.response.data.token | Out-Null
$afterLogout = Invoke-Api -Method GET -Path '/auth/me' -Token $login.response.data.token
$summary['登出后失效401'] = (-not $afterLogout.ok -and $afterLogout.status -eq 401)

$summary['测试账号'] = $username
$failed = @($summary.Keys | Where-Object { $_ -ne '测试账号' -and $summary[$_] -ne $true })

$summary | ConvertTo-Json
if ($failed.Count -gt 0) {
    Write-Error "以下检查未通过: $($failed -join ', ')"
    exit 1
}
Write-Output 'SPRINT1_SMOKE_OK'
