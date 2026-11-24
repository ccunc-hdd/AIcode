<#
.SYNOPSIS
    慧点点智能开发平台（base-ry）本地一键启动脚本

.DESCRIPTION
    统一启动本地开发所需的三个服务，并等待端口就绪：
      1. 低代码编译服务 (Node)   -> http://localhost:3000
      2. 后端主服务     (Java)   -> http://localhost:8080
      3. 前端管理后台   (Vite)   -> http://localhost:81

    每个服务在独立窗口运行，日志直接在该窗口查看；关闭窗口即停止对应服务。
    已在运行的端口会自动跳过，不会重复启动。

.PARAMETER Open
    所有服务就绪后，用默认浏览器打开 http://localhost:81/

.EXAMPLE
    .\start-dev.ps1
    仅启动三个服务

.EXAMPLE
    .\start-dev.ps1 -Open
    启动服务并在就绪后打开浏览器

.NOTES
    首次使用前若提示缺少依赖/产物，按提示执行一次：
      后端:      mvn -DskipTests clean package        (项目根目录)
      前端:      npm install                          (huidiandian-ui 目录)
      编译服务:  npm install                          (lowcode-build-service 目录)
#>
param(
    [switch]$Open
)

$ErrorActionPreference = 'Continue'

$root       = $PSScriptRoot
$backendJar = Join-Path $root 'huidiandian-admin\target\huidiandian-admin.jar'
$uiDir      = Join-Path $root 'huidiandian-ui'
$buildDir   = Join-Path $root 'lowcode-build-service'
$siteUrl    = 'http://localhost:81/'

function Test-PortBusy {
    param([int]$Port)
    return [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

function Wait-Port {
    param([int]$Port, [int]$TimeoutSec)
    $end = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $end) {
        if (Test-PortBusy -Port $Port) { return $true }
        Start-Sleep -Seconds 2
    }
    return $false
}

Write-Host ''
Write-Host '=========================================' -ForegroundColor Cyan
Write-Host '   慧点点智能开发平台 - 启动本地服务' -ForegroundColor Cyan
Write-Host '=========================================' -ForegroundColor Cyan

# ---------- 1. 低代码编译服务 (3000) ----------
if (Test-PortBusy -Port 3000) {
    Write-Host '[跳过] 编译服务已在运行        (3000)' -ForegroundColor Yellow
} elseif (-not (Test-Path (Join-Path $buildDir 'node_modules'))) {
    Write-Host '[错误] 编译服务依赖未安装，请先执行: cd lowcode-build-service; npm install' -ForegroundColor Red
} elseif (-not (Test-Path (Join-Path $buildDir 'server.js'))) {
    Write-Host '[错误] 未找到 lowcode-build-service\server.js' -ForegroundColor Red
} else {
    Start-Process -FilePath 'node' -ArgumentList 'server.js' -WorkingDirectory $buildDir
    Write-Host '[启动] 编译服务                (3000)' -ForegroundColor Green
}

function Get-JavaCommand {
    if ($env:JAVA_HOME_17 -and (Test-Path (Join-Path $env:JAVA_HOME_17 'bin\java.exe'))) {
        return (Join-Path $env:JAVA_HOME_17 'bin\java.exe')
    }
    $candidateDirs = @(
        'C:\Program Files\Microsoft\jdk-17*',
        'C:\Program Files\Eclipse Adoptium\jdk-17*',
        'C:\Program Files\Java\jdk-17*',
        'C:\Program Files\BellSoft\*-17*',
        'C:\Program Files\Zulu\*-17*',
        'C:\Program Files\Amazon Corretto\jdk17*'
    )
    foreach ($pat in $candidateDirs) {
        $matches = Get-ChildItem -Path $pat -ErrorAction SilentlyContinue | Sort-Object Name -Descending
        foreach ($m in $matches) {
            $exe = Join-Path $m.FullName 'bin\java.exe'
            if (Test-Path $exe) { return $exe }
        }
    }
    return 'java'
}

# ---------- 2. 后端主服务 (8080) ----------
if (Test-PortBusy -Port 8080) {
    Write-Host '[跳过] 后端服务已在运行        (8080)' -ForegroundColor Yellow
} elseif (-not (Test-Path $backendJar)) {
    Write-Host '[错误] 未找到后端产物，请先执行: mvn -DskipTests clean package' -ForegroundColor Red
} else {
    $javaExe = Get-JavaCommand
    Start-Process -FilePath $javaExe -ArgumentList '-Dfile.encoding=UTF-8', '-jar', $backendJar -WorkingDirectory $root
    Write-Host "[启动] 后端服务                (8080) 使用: $javaExe" -ForegroundColor Green
}

# ---------- 3. 前端 dev server (81) ----------
if (Test-PortBusy -Port 81) {
    Write-Host '[跳过] 前端服务已在运行        (81)' -ForegroundColor Yellow
} elseif (-not (Test-Path (Join-Path $uiDir 'node_modules'))) {
    Write-Host '[错误] 前端依赖未安装，请先执行: cd huidiandian-ui; npm install' -ForegroundColor Red
} else {
    Start-Process -FilePath 'npm.cmd' -ArgumentList 'run', 'dev' -WorkingDirectory $uiDir
    Write-Host '[启动] 前端服务                (81)' -ForegroundColor Green
}

# ---------- 等待就绪 ----------
Write-Host ''
Write-Host '等待服务端口就绪 ...' -ForegroundColor Cyan
$buildOk   = Wait-Port -Port 3000 -TimeoutSec 60
$backendOk = Wait-Port -Port 8080 -TimeoutSec 180
$uiOk      = Wait-Port -Port 81   -TimeoutSec 90

Write-Host ''
Write-Host '-----------------------------------------' -ForegroundColor Cyan
Write-Host ('  编译服务 3000 : ' + $(if ($buildOk) { '就绪' } else { '未就绪' }))
Write-Host ('  后端服务 8080 : ' + $(if ($backendOk) { '就绪' } else { '未就绪' }))
Write-Host ('  前端服务 81   : ' + $(if ($uiOk) { '就绪' } else { '未就绪' }))
Write-Host '-----------------------------------------' -ForegroundColor Cyan
Write-Host ''
Write-Host ('  访问地址 : ' + $siteUrl) -ForegroundColor Green
Write-Host  '  登录账号 : admin / admin123'
Write-Host ''
Write-Host '  提示: 各服务在独立窗口运行，关闭窗口即停止该服务。'
Write-Host ''

if ($Open) {
    if ($uiOk) {
        Start-Process $siteUrl
        Write-Host '已用默认浏览器打开系统。' -ForegroundColor Green
    } else {
        Write-Host '前端未就绪，跳过打开浏览器。' -ForegroundColor Yellow
    }
}
