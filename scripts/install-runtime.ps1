# 在新电脑上安装项目需要的 Java、Node.js 和 Maven。
# 安装范围：JDK/Node 由 winget 处理，Maven 安装在当前用户目录。
$ErrorActionPreference = 'Stop'

function Refresh-Path {
    $env:Path = [Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' + [Environment]::GetEnvironmentVariable('Path', 'User')
}
function Find-Executable([string]$Name) {
    return [bool](Get-Command $Name -ErrorAction SilentlyContinue)
}
function Install-WithWinget([string]$Package) {
    if (-not (Find-Executable 'winget.exe')) { throw '找不到 winget。请安装或更新 Microsoft 商店中的“应用安装程序”，然后重试。' }
    & winget install --id $Package --exact --source winget --accept-source-agreements --accept-package-agreements
    if ($LASTEXITCODE -ne 0) { throw "安装 $Package 失败，请查看上方提示。" }
    Refresh-Path
}
try {
    [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
    Write-Host '正在检查 Java、Node.js 和 Maven。首次安装需要联网。' -ForegroundColor Cyan
    Refresh-Path

    $javaOk = $false
    if (Find-Executable 'javac.exe') {
        $javaText = (& javac -version 2>&1 | Out-String).Trim()
        if ($javaText -match 'javac\s+(\d+)') { $javaOk = [int]$Matches[1] -ge 17 }
    }
    if (-not $javaOk) {
        Write-Host '正在安装 JDK 17……'
        Install-WithWinget 'EclipseAdoptium.Temurin.17.JDK'
        $jdk = Get-ChildItem (Join-Path $env:ProgramFiles 'Eclipse Adoptium') -Directory -Filter 'jdk-17*' -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
        if ($jdk -and (Test-Path (Join-Path $jdk.FullName 'bin\javac.exe'))) {
            [Environment]::SetEnvironmentVariable('JAVA_HOME', $jdk.FullName, 'User')
            $env:JAVA_HOME = $jdk.FullName
            $env:Path = (Join-Path $jdk.FullName 'bin') + ';' + $env:Path
        }
    } else { Write-Host "已安装 Java：$javaText" }

    $nodeOk = $false
    if (Find-Executable 'node.exe') {
        $nodeText = & node --version
        if ($nodeText -match '^v(\d+)') { $nodeOk = [int]$Matches[1] -ge 20 }
    }
    if (-not $nodeOk) {
        Write-Host '正在安装 Node.js 长期支持版……'
        Install-WithWinget 'OpenJS.NodeJS.LTS'
    } else { Write-Host "已安装 Node.js：$nodeText" }

    if (-not (Find-Executable 'mvn.cmd')) {
        Write-Host '正在下载并校验 Maven……'
        $version = '3.10.2'
        $file = "apache-maven-$version-bin.zip"
        $archive = Join-Path $env:TEMP $file
        $base = "https://downloads.apache.org/maven/maven-3/$version/binaries/$file"
        Invoke-WebRequest -Uri $base -OutFile $archive
        $checksumText = (Invoke-WebRequest -Uri "$base.sha512" -UseBasicParsing).Content
        if ($checksumText -notmatch '(?i)\b[0-9a-f]{128}\b') { throw '无法读取 Maven 官方校验值。' }
        $expected = $Matches[0]
        if ((Get-FileHash -Path $archive -Algorithm SHA512).Hash -ne $expected) { throw 'Maven 文件校验失败，已停止安装。' }
        $tools = Join-Path $env:USERPROFILE 'tools'
        New-Item -ItemType Directory -Force -Path $tools | Out-Null
        Expand-Archive -Path $archive -DestinationPath $tools -Force
        $mavenBin = Join-Path $tools "apache-maven-$version\bin"
        $userPath = [Environment]::GetEnvironmentVariable('Path', 'User')
        if (($userPath -split ';') -notcontains $mavenBin) {
            [Environment]::SetEnvironmentVariable('Path', (($userPath.TrimEnd(';') + ';' + $mavenBin).TrimStart(';')), 'User')
        }
        $env:Path += ';' + $mavenBin
    } else { Write-Host '已找到 Maven。' }

    Write-Host "`n正在验证安装：" -ForegroundColor Cyan
    & javac -version
    if ($LASTEXITCODE -ne 0) { throw 'JDK 检查失败。' }
    & node --version
    if ($LASTEXITCODE -ne 0) { throw 'Node.js 检查失败。' }
    & npm.cmd --version
    if ($LASTEXITCODE -ne 0) { throw 'npm 检查失败。' }
    & mvn.cmd --version
    if ($LASTEXITCODE -ne 0) { throw 'Maven 检查失败，请检查 JAVA_HOME。' }
    Write-Host "`n环境准备完成！请重新打开终端，在项目文件夹运行 npm install，然后双击 启动系统.cmd。" -ForegroundColor Green
} catch {
    Write-Host "`n安装未完成：$($_.Exception.Message)" -ForegroundColor Red
    Write-Host '请截图此窗口中的提示，方便排查。'
    exit 1
}
