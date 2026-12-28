# 心晴日记本机启动器。用 start.cmd 启动，兼容 Windows PowerShell 5.1。
[CmdletBinding()]
param(
    [switch]$NoAI,
    [switch]$CheckOnly,
    [switch]$SetKey,
    [switch]$ForgetKey,
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$mysqlHome = 'E:\'
$web = 'http://127.0.0.1:5173'
$keyPath = Join-Path $env:LOCALAPPDATA 'MoodDiary\flash.dpapi'

# 子服务启动前清除继承的密钥，稍后只为后端设置所需变量。
$sessionKey = $env:AI_API_KEY
foreach ($name in 'AI_API_KEY','JWT_SECRET','DB_PASSWORD','MYSQL_PWD') {
    Remove-Item "Env:$name" -ErrorAction SilentlyContinue
}

# 仅检查本机回环地址，避免占用其他程序的端口。
function Test-DiaryPort([int]$Port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $task = $client.ConnectAsync('127.0.0.1', $Port)
        return ($task.Wait(500) -and $client.Connected)
    } catch { return $false } finally { $client.Dispose() }
}

function Wait-DiaryPort([int]$Port, $Process) {
    for ($i = 0; $i -lt 60; $i++) {
        if (Test-DiaryPort $Port) { return }
        if ($Process.HasExited) { break }
        Start-Sleep -Milliseconds 500
    }
    throw "端口 $Port 未就绪，请查看对应服务窗口。"
}

# 只确认连接的是本机测试库，使用应用账号，密码不进入命令行。
function Test-DiaryDatabase {
    $env:MYSQL_PWD = (Get-Content -LiteralPath '.local/app' -Raw).Trim()
    try {
        $result = & (Join-Path $mysqlHome 'bin/mysql.exe') --no-defaults --connect-timeout=4 --host=127.0.0.1 -P23316 -udiary -NB mood_diary_test -e 'SELECT 1 FROM sys_user LIMIT 0; SELECT 1;'
        if ($LASTEXITCODE -ne 0 -or $result -ne '1') {
            throw '请检查 23316 上的 MySQL、测试库及 .local/app。'
        }
    } finally { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
}

# 不提供独立加密密钥，Windows PowerShell 使用当前账户的 DPAPI。
function Save-DiaryKey([string]$value) {
    $secret = ConvertTo-SecureString -String $value -AsPlainText -Force
    $temp = "$keyPath.$PID.tmp"
    try {
        $cipher = ConvertFrom-SecureString -SecureString $secret
        [void][IO.Directory]::CreateDirectory((Split-Path -Parent $keyPath))
        [IO.File]::WriteAllText($temp, $cipher, [Text.Encoding]::ASCII)
        if ([IO.File]::Exists($keyPath)) {
            [IO.File]::Replace($temp, $keyPath, "$temp.bak")
            [IO.File]::Delete("$temp.bak")
        } else {
            [IO.File]::Move($temp, $keyPath)
        }
        Write-Host 'Flash 密钥已加密保存在当前 Windows 账户下。'
    } catch {
        Write-Warning '未能保存本机密钥，请检查本地账户和目录权限。'
        return $false
    } finally {
        $secret.Dispose()
        if ([IO.File]::Exists($temp)) { [IO.File]::Delete($temp) }
    }
    return $true
}

function Get-DiaryKey {
    if (!(Test-Path -LiteralPath $keyPath -PathType Leaf)) { return '' }
    try {
        $secret = ConvertTo-SecureString -String ([IO.File]::ReadAllText($keyPath))
        try { return [Net.NetworkCredential]::new('', $secret).Password }
        finally { $secret.Dispose() }
    } catch {
        Write-Warning '当前 Windows 账户无法解密本机密钥，请重新输入。'
        return ''
    }
}

# 验证密钥时只查询模型列表，不发送日记、调用生成接口或打印响应正文。
function Read-DiaryKey([string]$value) {
    $entered = $false
    while ($true) {
        if ([string]::IsNullOrWhiteSpace($value)) {
            $hidden = Read-Host '粘贴本地 DeepSeek 密钥，验证后加密保存（直接回车跳过）' -AsSecureString
            $entered = $true
            try { $value = [Net.NetworkCredential]::new('', $hidden).Password }
            finally { $hidden.Dispose() }
        }
        $value = $value.Trim()
        if (!$value) { return '' }
        try {
            $models = Invoke-RestMethod -Uri 'https://api.deepseek.com/models' -Method Get -MaximumRedirection 0 -TimeoutSec 12 -Headers @{Authorization = "Bearer $value"}
            if ($models.data.id -contains 'deepseek-flash') {
                if ($entered) {
                    $saved = Save-DiaryKey $value
                    if (!$saved -and $SetKey) { return '' }
                }
                return $value
            }
            Write-Warning '当前账号的模型列表没有 deepseek-flash。不会切换到其他模型。'
        } catch {
            if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401) {
                Write-Warning '密钥认证失败（401），请重新粘贴有效密钥。'
            } else {
                Write-Warning '暂时无法验证模型列表，本次跳过 AI，已保存的密钥不变。'
                return ''
            }
        }
        $value = ''
    }
}

# 通过 Vite 代理读取公共标签，确认前端、后端和数据库均已就绪。
function Open-DiaryPage($Process) {
    $deadline = [DateTime]::UtcNow.AddSeconds(90)
    while ([DateTime]::UtcNow -lt $deadline -and !$Process.HasExited) {
        if (Test-DiaryPort 8080) {
            try {
                $response = Invoke-WebRequest -UseBasicParsing -Uri "$web/api/tags" -TimeoutSec 3
                if ($response.StatusCode -eq 200 -and $response.Content.TrimStart().StartsWith('[')) {
                    try { Start-Process -FilePath $web }
                    catch { Write-Warning "请手动打开 $web" }
                    return
                }
            } catch { } # 服务首次连接数据库时可能还没准备好。
        }
        Start-Sleep -Seconds 1
    }
    if (!$Process.HasExited) { Write-Warning "等待超时，请检查后端日志后手动打开 $web" }
}

try {
    $modes = @($NoAI,$CheckOnly,$SetKey,$ForgetKey) | Where-Object { $_ }
    if (@($modes).Count -gt 1) {
        throw '请单独使用 -NoAI、-CheckOnly、-SetKey 或 -ForgetKey。'
    }
    if ($ForgetKey) {
        if (Test-Path -LiteralPath $keyPath -PathType Leaf) { Remove-Item -LiteralPath $keyPath }
        Write-Host '本地已忘记密钥。不会撤销平台密钥或影响正在运行的后端。'
        exit 0
    }
    if ($SetKey) {
        if (!(Read-DiaryKey '')) { Write-Host '没有设置新密钥。'; exit 1 }
        Write-Host '下次启动后端时生效。'
        exit 0
    }
    foreach ($file in '.local/app','.local/data','backend/pom.xml','frontend/package.json','frontend/node_modules/.bin/vite.cmd','E:/bin/mysql.exe','E:/bin/mysqld.exe') {
        if (!(Test-Path -LiteralPath $file)) { throw "缺少 $file。请按 README 完成本机初始化。" }
    }
    foreach ($tool in 'npm.cmd','mvn.cmd','java.exe') {
        if (!(Get-Command $tool -ErrorAction SilentlyContinue)) { throw "找不到 $tool，请检查 PATH。" }
    }
    $dbUp = Test-DiaryPort 23316
    $webUp = Test-DiaryPort 5173
    $apiUp = Test-DiaryPort 8080
    Write-Host "端口监听状态  MySQL 23316=$dbUp  前端 5173=$webUp  后端 8080=$apiUp"
    if ($dbUp) { Test-DiaryDatabase }
    if ($webUp) {
        $page = Invoke-WebRequest -UseBasicParsing -Uri $web -TimeoutSec 5
        $html = [Text.Encoding]::UTF8.GetString($page.RawContentStream.ToArray())
        if ($html -notmatch '<title>心晴日记</title>') { throw '5173 已被其他页面占用，请先检查。' }
    }
    if ($CheckOnly) {
        Write-Host "本机已保存密钥：$(Test-Path -LiteralPath $keyPath -PathType Leaf)。未解密或联网验证密钥，未启动服务。"
        exit 0
    }
    if ($apiUp) {
        throw "8080 已被占用。若心晴日记已在运行，请打开 $web 。如需更换密钥，请在原后端窗口按 Ctrl+C 后重新启动。"
    }

    # 前端与数据库单独开窗口，便于用户分别查看日志和按 Ctrl+C 停止。
    if (!$dbUp) {
        $db = Start-Process -FilePath (Join-Path $mysqlHome 'bin/mysqld.exe') -WorkingDirectory (Join-Path $PSScriptRoot '.local') -ArgumentList '--no-defaults --basedir=E:/ --datadir=./data --console --bind-address=127.0.0.1 --port=23316 --mysqlx=OFF' -PassThru
        Wait-DiaryPort 23316 $db
        Test-DiaryDatabase
    }
    if (!$webUp) {
        $vite = Start-Process -FilePath $env:ComSpec -ArgumentList '/d /k npm.cmd run dev' -WorkingDirectory (Join-Path $PSScriptRoot 'frontend') -PassThru
        Wait-DiaryPort 5173 $vite
    }

    $env:AI_BASE_URL = 'https://api.deepseek.com'
    $env:AI_MODEL = 'deepseek-flash'
    if (!$NoAI) {
        $savedKey = Get-DiaryKey
        if (!$savedKey) { $savedKey = $sessionKey }
        $env:AI_API_KEY = Read-DiaryKey $savedKey
    }
    if ($env:AI_API_KEY) { Write-Host '已验证 DeepSeek Flash。' }
    else { Write-Host '本次不开启 AI，基础功能可用。' }

    $env:DB_USER = 'diary'
    $env:DB_NAME = 'mood_diary_test'
    $env:DB_PORT = '23316'
    $env:DB_PASSWORD = (Get-Content -LiteralPath '.local/app' -Raw).Trim()
    $env:SERVER_ADDRESS = '127.0.0.1'
    $env:SERVER_PORT = '8080'
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)

    Write-Host "本地地址 $web ，请在启动后重新登录。保留此窗口，按 Ctrl+C 停止后端。"
    Set-Location -LiteralPath (Join-Path $PSScriptRoot 'backend')
    # 日常启动使用本机已有依赖，避免每次启动都访问远程 Maven 仓库。
    $backend = Start-Process -FilePath $env:ComSpec -ArgumentList '/d /c mvn.cmd -o spring-boot:run' -WorkingDirectory (Join-Path $PSScriptRoot 'backend') -NoNewWindow -PassThru
    # 后端已继承所需变量，浏览器不应继承这些凭证。
    $sessionKey = $savedKey = $null
    foreach ($name in 'AI_API_KEY','JWT_SECRET','DB_PASSWORD') {
        Remove-Item "Env:$name" -ErrorAction SilentlyContinue
    }
    if (!$NoBrowser) { Open-DiaryPage $backend }
    $backend.WaitForExit()
    if ($backend.ExitCode -ne 0) { throw '后端启动失败，请查看上方的 Caused by。若缺少缓存依赖，请先按 README 手动联网启动一次。' }
} catch {
    Write-Host "启动器提示：$($_.Exception.Message)" -ForegroundColor Yellow
    exit 1
}
