@echo off
chcp 65001 >nul

echo ============================================
echo 执行 W3 提示词更新 SQL
echo ============================================
echo.

set "SQL_FILE=%~dp0update_prompt_320000000000000022_w3_smart_component.sql"

if not exist "%SQL_FILE%" (
    echo 错误：SQL 文件不存在！
    echo 文件路径：%SQL_FILE%
    pause
    exit /b 1
)

echo 请输入数据库连接信息：
set /p DB_HOST=数据库主机地址（默认 localhost）：
if "%DB_HOST%"=="" set DB_HOST=localhost

set /p DB_PORT=数据库端口（默认 3306）：
if "%DB_PORT%"=="" set DB_PORT=3306

set /p DB_USER=数据库用户名：
if "%DB_USER%"=="" (
    echo 错误：用户名不能为空！
    pause
    exit /b 1
)

set /p DB_PASS=数据库密码：
set /p DB_NAME=数据库名称：
if "%DB_NAME%"=="" (
    echo 错误：数据库名称不能为空！
    pause
    exit /b 1
)

echo.
echo 正在连接数据库 %DB_HOST%:%DB_PORT%...
echo 数据库：%DB_NAME%
echo 用户名：%DB_USER%
echo.

mysql -h%DB_HOST% -P%DB_PORT% -u%DB_USER% -p%DB_PASS% %DB_NAME% < "%SQL_FILE%"

if %ERRORLEVEL% equ 0 (
    echo.
    echo ============================================
    echo 执行成功！
    echo W3 提示词已更新（ID: 320000000000000022）
    echo ============================================
) else (
    echo.
    echo ============================================
    echo 执行失败！请检查数据库连接信息。
    echo ============================================
)

pause