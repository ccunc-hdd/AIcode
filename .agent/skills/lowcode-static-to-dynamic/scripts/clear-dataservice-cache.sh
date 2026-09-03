#!/bin/bash
# ============================================================
# 低代码数据服务缓存清理脚本
# 用途：数据服务落库/更新后，清除 Spring Cache（@Cacheable lcDataServiceCode）
#       防止引擎执行缓存的旧 SQL
# 用法：
#   bash clear-dataservice-cache.sh cfuqr1 kcxx_workbench_info kcxx_list
#   bash clear-dataservice-cache.sh cfuqr1 all   # 清空该应用全部数据服务缓存
# ============================================================

# ============================================================
# 配置加载顺序（高优先 → 低优先）：
#   1. 环境变量（REDIS_CLI / REDIS_HOST / REDIS_PORT / REDIS_PASSWORD）
#   2. 本地配置文件（自动加载，路径见下）
#   3. 脚本内置默认值
#
# 本地配置文件（推荐每个开发者自己维护，不提交到 git）：
#   将 scripts/.redis-config.example 复制为 scripts/.redis-config，
#   修改其中地址/路径即可。示例：
#     REDIS_CLI="Z:/SSD_Work/DB/Redis-x64-5.0.14/redis-cli.exe"
#     REDIS_HOST="127.0.0.1"
#     REDIS_PORT="6379"
#     REDIS_PASSWORD=""
# ============================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# 加载本地配置文件。注意优先级：环境变量 > 本地配置 > 内置默认值。
# 因此先读取当前环境变量（如果已设置，则不再被配置文件覆盖），再 source 配置。
REDIS_CLI_ENV="${REDIS_CLI:-}"
REDIS_HOST_ENV="${REDIS_HOST:-}"
REDIS_PORT_ENV="${REDIS_PORT:-}"
REDIS_PASSWORD_ENV="${REDIS_PASSWORD:-}"

LOCAL_CONF="$SCRIPT_DIR/.redis-config"
if [ -f "$LOCAL_CONF" ]; then
  # shellcheck disable=SC1090
  # shellcheck disable=SC1091
  . "$LOCAL_CONF"
fi

# 环境变量优先于配置文件
[ -n "$REDIS_CLI_ENV" ] && REDIS_CLI="$REDIS_CLI_ENV"
[ -n "$REDIS_HOST_ENV" ] && REDIS_HOST="$REDIS_HOST_ENV"
[ -n "$REDIS_PORT_ENV" ] && REDIS_PORT="$REDIS_PORT_ENV"
[ -n "$REDIS_PASSWORD_ENV" ] && REDIS_PASSWORD="$REDIS_PASSWORD_ENV"

# 兜底默认值
REDIS_CLI="${REDIS_CLI:-redis-cli}"
REDIS_HOST="${REDIS_HOST:-127.0.0.1}"
REDIS_PORT="${REDIS_PORT:-6379}"
REDIS_PASSWORD="${REDIS_PASSWORD:-}"

APP_KEY="${1:?用法: clear-dataservice-cache.sh <appKey> <code...|all>}"
shift

# 组装 redis-cli 公共参数（有密码则带 -a）
REDIS_ARGS=(-h "$REDIS_HOST" -p "$REDIS_PORT")
if [ -n "$REDIS_PASSWORD" ]; then
  REDIS_ARGS+=(-a "$REDIS_PASSWORD")
fi

# 判断 redis-cli 是否可用（Linux 直接 command -v；Windows 绝对路径判断文件存在）
if [ ! -f "$REDIS_CLI" ]; then
  if ! command -v "$REDIS_CLI" >/dev/null 2>&1; then
    echo "❌ 未找到 redis-cli: $REDIS_CLI，请通过环境变量 REDIS_CLI 或本地配置文件 scripts/.redis-config 指定"
    echo "   （Linux 可 apt install redis-tools / yum install redis）"
    exit 1
  fi
fi

if [ "$1" = "all" ]; then
  echo "=== 清空应用 [$APP_KEY] 全部数据服务配置缓存 ==="
  "$REDIS_CLI" "${REDIS_ARGS[@]}" --scan --pattern "$APP_KEY:$APP_KEY:lcDataServiceCode::*" 2>/dev/null | while read -r key; do
    echo "  删除: $key"
    "$REDIS_CLI" "${REDIS_ARGS[@]}" del "$key" >/dev/null
  done
  echo "✅ 完成"
  exit 0
fi

echo "=== 清除应用 [$APP_KEY] 数据服务配置缓存 ==="
for code in "$@"; do
  key="$APP_KEY:$APP_KEY:lcDataServiceCode::$code"
  result=$("$REDIS_CLI" "${REDIS_ARGS[@]}" del "$key" 2>&1)
  if [ "$result" = "1" ]; then
    echo "  ✅ $code 已清除"
  else
    echo "  ⚠️  $code 无缓存或删除失败 ($result)"
  fi
done
echo "=== 完成 ==="
