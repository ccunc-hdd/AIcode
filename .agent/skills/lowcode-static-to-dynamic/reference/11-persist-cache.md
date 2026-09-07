## 十、落库 + 缓存清理（⚠️ 最容易踩的坑）

> **CLI Agent（配套 SKILL.md）**：Agent **只生成** `dataServiceSql/<page_code>.sql`，**禁止自行执行** `INSERT`/`UPDATE`/`DELETE` 写入 `sys_lc_data_service` / `sys_lc_page_source`；平台在 Agent 退出后统一落库、清 Redis 缓存、从 `.vue` 回写 `vue_source`。G4 须对每条 `custom_sql` 在目标库干跑（EXPLAIN/LIMIT 0）通过后再宣告完成。容器内无 redis-cli，**无需自行清缓存**。

### 10.1 数据服务落库（幂等 INSERT + UPDATE 兼容）

```sql
INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql,
  req_params_json, res_params_json, status, is_cache, cache_time, is_limit,
  limit_count, limit_time, del_flag, create_by, create_time, requirement_desc, remark)
SELECT {雪花ID}, '{名称}', '{编码}', '2', {页面ID}, '{SQL}', '{req_params_json}',
  '[]', '0', '0', 60, '0', 100, 60, '0', 'admin', NOW(), '{需求说明}', '{说明}'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code='{编码}');

UPDATE sys_lc_data_service SET custom_sql='{SQL}', req_params_json='{req_params_json}',
  requirement_desc='{需求说明}' WHERE code='{编码}';
```

### 10.2 ⚠️ 清除 Redis 数据服务缓存（已踩大坑！）

**直接 SQL 落库/UPDATE 不会清除 Spring Cache**。`@Cacheable(value="lcDataServiceCode")` 缓存了 `SysLcDataService` 对象（含 custom_sql），引擎一直执行**缓存的旧 SQL**，导致修改不生效、关联字段查不到。

**必须手动清除缓存**：

> ⚠️ **凭据安全**：Redis 有密码时**禁止**写成 `redis-cli -h xxx -p xxx -a 明文密码 del ...`——密码会暴露在命令回显、SSE 进度、修改清单 sqlScript、SQL 文件、文档中。**有密码的机器一律改用本小节末尾的脚本**（凭据在 `scripts/.redis-config`，命令本身不含密码）；确需直接命令时，密码通过环境变量 `REDIS_PASSWORD` 注入，禁止把密码写进命令。

```bash
# key 格式：{appKey}:{appKey}:lcDataServiceCode::{服务编码}
# 无密码环境可直接执行；有密码一律用环境变量 REDIS_PASSWORD（禁止 -a 明文）
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kcxx_workbench_info"
```

**⚠️ 禁止把多个 code 拼成单条命令（已踩大坑）**：Windows 命令行长度有限（约 8191 字符），code 一多、SQL/引号嵌套极易解析失败（如 `$codes = @('code1','code2',...)` 拼接 SQL 的单条大命令），导致 `Exec failed`、缓存残留、验证仍执行旧 SQL。**必须逐条 DEL 或循环执行**：

```powershell
# Windows PowerShell：循环逐条删除（推荐，code 多时安全）
$codes = @('kcxx_workbench_info', 'kczj_list', 'kcxxjd_stats_overview')
foreach ($code in $codes) {
  redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::$code"
}
```

```bash
# Linux / Git Bash：逐条 DEL（一条命令只删一个 code）
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kcxx_workbench_info"
redis-cli -h 127.0.0.1 -p 6379 del "cfuqr1:cfuqr1:lcDataServiceCode::kczj_list"
```

批量清理脚本（推荐，脚本内部本就逐个 code 单独 DEL，天然规避单命令超长，见 `scripts/clear-dataservice-cache.sh`）：
```bash
bash .agent/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh cfuqr1 kcxx_workbench_info kczj_list kcxxjd_stats_overview
# 或清空该应用全部数据服务缓存：
bash .agent/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh cfuqr1 all
```

> **Redis 连接配置**：脚本不写死任何环境。把 `scripts/.redis-config.example` 复制为 `scripts/.redis-config` 填你自己的地址/redis-cli 路径即可（该文件已被 git 忽略，不会提交）；也可用环境变量 `REDIS_CLI` / `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` 覆盖。**脚本方式凭据只在 `.redis-config` / 环境变量中，命令与输出均不含密码，是唯一推荐做法**（直接执行 `redis-cli -a 明文密码` 会把密码泄露到日志与产出物，禁止）。

**排查方法**（改了 SQL 不生效时）：
1. `redis-cli keys "*{appKey}*{code}*"` 看是否存在缓存
2. 新建一个测试服务对比（无缓存时返回正确）
3. 清除缓存后重新调用验证

### 10.3 验证数据服务接口

```bash
# 注意：必须带 X-App-Id 切到目标子系统库（appKey=cfuqr1 → db_cfuqr1）
curl -s -X POST "http://127.0.0.1:8080/api/lc/data-service/{编码}" \
  -H "Content-Type: application/json" -H "X-App-Id: cfuqr1" \
  -d '{"id":"341100313526276096"}'
```

> ⚠️ **凭据安全**：curl 等验证命令一律禁止携带账号密码（如 `-u 账号:密码`、URL 内嵌 `user:pass@`）；数据库命令行禁止 `-p密码` 明文写法，改用环境变量（如 `MYSQL_PWD`）注入。

**⚠️ 坑**：不带 `X-App-Id` 会走主库（base-ry），查不到子系统数据服务，报"未找到编码"。

---
