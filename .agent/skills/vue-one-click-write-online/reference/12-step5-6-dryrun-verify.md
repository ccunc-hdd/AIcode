### 第五步：文件落盘与 custom_sql 干跑（🚨 门禁 G4）

> **[G4 GATE]** 必须落盘 `.vue`。有自定义数据服务才写 SQL（不含 `vue_source`）。**禁止**样式优化重写，**禁止** `lowCodeComponents/`。**禁止**执行整段落库 `INSERT INTO sys_lc_data_service`（平台落库）。
>
> **有 `custom_sql` 时强制干跑**：对每条正文在目标库执行 `EXPLAIN`（推荐）或等价只读探测；**不看返回行，只要能执行且无 `Unknown column`/语法错**。失败 → 改 SQL → 重跑，禁止宣告完成。

1. 将 Vue 写到 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`。
2. 仅当需要数据服务时写 `dataServiceSql/<page_code>.sql`（`INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`），按 **6.2** 自检。
3. **`custom_sql` 干跑（每条必做）**：

```bash
# 从落盘文件取出 custom_sql 正文后：
# 1) 将每个 :paramName 换成占位字面量（时间/日期相关 → '2000-01-01 00:00:00'；其它 → 0 或 ''）
# 2) 在目标库执行（推荐 EXPLAIN；也可用 SELECT * FROM ( <sql> ) _dry LIMIT 0）
mysql -h"$MYSQL_HOST" -P"$MYSQL_PORT" -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$TARGET_DB" \
  -e "EXPLAIN SELECT t.id FROM lc_demo t WHERE t.id = 0 AND t.del_flag = '0'"
# 失败含 Unknown column / 语法错误 → 改 custom_sql 与 dataServiceSql 后重测
```

4. `vue_source` 由平台从 `.vue` 后处理回写。

---

### 第六步：接口验证（🚨 门禁 G5）

> **[G5 GATE]** 容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证列表 / **已有**接口。须检查 **HTTP + 响应体**（业务成功、无 Unknown column）。失败先修再测。  
> **新写数据服务以 G4 干跑为准**；平台尚未落库前，curl `/api/lc/data-service/{新code}` **不能**代替 G4。  
> **⚡ 效率要求**：后端地址直接取 `$JAVA_BACKEND_URL` 环境变量（已注入，如 `http://host.docker.internal:8080`），禁止探测端口、扫描配置文件、curl 试多端口。

```bash
# 保存响应体，禁止只看 http_code（适用于列表/已有接口；非新写未落库的数据服务）
RESP=$(curl -sS -H "X-App-Id: <app_key>" -H "Content-Type: application/json" \
  -X POST -d '{}' \
  "${JAVA_BACKEND_URL}/api/lc/data-service/<code>")
echo "$RESP"
# 失败判定：含 Unknown column / 字段不存在 / bad SQL → 回到 G3/G4 改 SQL 后重测
```

---
