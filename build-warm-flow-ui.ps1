# Warm-Flow UI 打包脚本
# 将打包后的文件复制到指定目录

$ErrorActionPreference = "Stop"

# 获取脚本所在目录
$scriptPath = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectRoot = Split-Path -Parent $scriptPath

# 设置路径
$warmFlowUiPath = Join-Path $projectRoot "warm-flow-ui"
$distPath = Join-Path $warmFlowUiPath "dist"
$targetStaticPath = Join-Path $projectRoot "huidiandian-admin\src\main\resources\static\warm-flow-ui"
$targetPath = Join-Path $projectRoot "huidiandian-admin\target\classes\static\warm-flow-ui"

Write-Host "========================================" -ForegroundColor Green
Write-Host "Warm-Flow UI 打包脚本" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green

# 1. 检查 warm-flow-ui 目录是否存在
if (-not (Test-Path $warmFlowUiPath)) {
    Write-Host "错误: warm-flow-ui 目录不存在: $warmFlowUiPath" -ForegroundColor Red
    exit 1
}

# 2. 进入 warm-flow-ui 目录并执行打包
Write-Host "`n[1/4] 开始打包 warm-flow-ui..." -ForegroundColor Cyan
Set-Location $warmFlowUiPath

# 检查 node_modules 是否存在
if (-not (Test-Path "node_modules")) {
    Write-Host "检测到 node_modules 不存在，正在安装依赖..." -ForegroundColor Yellow
    npm install
    if ($LASTEXITCODE -ne 0) {
        Write-Host "错误: npm install 失败" -ForegroundColor Red
        exit 1
    }
}

# 执行打包
Write-Host "执行 npm run build:prod..." -ForegroundColor Yellow
npm run build:prod
if ($LASTEXITCODE -ne 0) {
    Write-Host "错误: 打包失败" -ForegroundColor Red
    exit 1
}

# 3. 检查打包输出是否存在
if (-not (Test-Path $distPath)) {
    Write-Host "错误: 打包输出目录不存在: $distPath" -ForegroundColor Red
    exit 1
}

Write-Host "打包完成！输出目录: $distPath" -ForegroundColor Green

# 4. 清理目标目录
Write-Host "`n[2/4] 清理目标目录..." -ForegroundColor Cyan

if (Test-Path $targetStaticPath) {
    Write-Host "清理: $targetStaticPath" -ForegroundColor Yellow
    Remove-Item -Path "$targetStaticPath\*" -Recurse -Force
}

if (Test-Path $targetPath) {
    Write-Host "清理: $targetPath" -ForegroundColor Yellow
    Remove-Item -Path "$targetPath\*" -Recurse -Force
}

# 5. 创建目标目录
Write-Host "`n[3/4] 创建目标目录..." -ForegroundColor Cyan

if (-not (Test-Path $targetStaticPath)) {
    New-Item -ItemType Directory -Path $targetStaticPath -Force | Out-Null
    Write-Host "创建目录: $targetStaticPath" -ForegroundColor Yellow
}

if (-not (Test-Path $targetPath)) {
    New-Item -ItemType Directory -Path $targetPath -Force | Out-Null
    Write-Host "创建目录: $targetPath" -ForegroundColor Yellow
}

# 6. 复制打包文件到目标目录
Write-Host "`n[4/4] 复制打包文件到目标目录..." -ForegroundColor Cyan

Write-Host "复制到: $targetStaticPath" -ForegroundColor Yellow
Copy-Item -Path "$distPath\*" -Destination $targetStaticPath -Recurse -Force

Write-Host "复制到: $targetPath" -ForegroundColor Yellow
Copy-Item -Path "$distPath\*" -Destination $targetPath -Recurse -Force

Write-Host "`n========================================" -ForegroundColor Green
Write-Host "打包和部署完成！" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host "`n文件已复制到:" -ForegroundColor Cyan
Write-Host "  1. $targetStaticPath" -ForegroundColor White
Write-Host "  2. $targetPath" -ForegroundColor White
Write-Host "`n" -ForegroundColor White