#!/bin/bash
# ============================================================
# 低代码数据服务接口验证脚本
# 用途：POST 调用数据服务接口并格式化输出返回，验证 SQL 是否正确
# 用法：
#   bash test-dataservice.sh cfuqr1 kcxx_workbench_info '{"id":"341100313526276096"}'
#   bash test-dataservice.sh cfuqr1 kcxx_chapter_list '{"page":1,"perPage":5}'
# ============================================================

BASE_URL="${BASE_URL:-http://127.0.0.1:8080}"
APP_KEY="${1:?用法: test-dataservice.sh <appKey> <code> [jsonParams]}"
CODE="${2:?用法: test-dataservice.sh <appKey> <code> [jsonParams]}"
# 第3参数缺省为空 JSON（避免 ${3:-{}} 的 bash 花括号展开歧义）
if [ -n "${3:-}" ]; then
  PARAMS="$3"
else
  PARAMS='{}'
fi

echo "=== 调用数据服务 [$CODE] (app: $APP_KEY) ==="
printf '入参: %s\n' "$PARAMS"
echo ""
curl -s -X POST "$BASE_URL/api/lc/data-service/$CODE" \
  -H "Content-Type: application/json" \
  -H "X-App-Id: $APP_KEY" \
  -d "$PARAMS" | python -m json.tool 2>/dev/null || \
curl -s -X POST "$BASE_URL/api/lc/data-service/$CODE" \
  -H "Content-Type: application/json" \
  -H "X-App-Id: $APP_KEY" \
  -d "$PARAMS"

echo ""
echo "=== 完成 ==="
