## 十三、常见问题与避坑指南

| 问题现象 | 原因 | 解决方案 |
| :--- | :--- | :--- |
| 执行 SQL 报 `BadSqlGrammarException` | 动态参数传表名/字段名，或 ORDER BY 引用不存在的物理列 | 固定信息硬编码；排序改用确定存在的列（优先中间表字段） |
| 改了 SQL 不生效，返回旧结果 | Spring Cache 缓存旧 SQL | 清除 Redis `{appKey}:{appKey}:lcDataServiceCode::{code}` |
| 关联字段查不到（返回 null） | 相关字段走中间表，主表字段恒 NULL、被清空 | 从 `sys_lc_data_relation` 子查询关联（结构见 2.1.1） |
| 关联字段多选值错乱/顺序不对 | 中间表多行 `relate_id` 未按需汇总或未按 `sort_order` 排序 | 多选用 `GROUP_CONCAT(relate_id ORDER BY sort_order)` 汇总；查名称时 JOIN 目标表按 `sort_order` 排序 |
| 主模块详情页子模块列表为空 / 串数据 /「XX列表加载失败」 | 子模块列表 SQL 查了全表，未走 `sys_lc_data_relation` | 按 `02-overview.md` §1.1 CRITICAL：经中间表 `main_table`+`main_id`+`field_name`（或反向 `relate_table`+`relate_id`）过滤后再 JOIN 子表；追问时优先修该 SQL |
| 笔记/讨论/记录列表显示了别人或别的课程的数据 | SQL 只有 `del_flag='0'`，漏掉需求「查询范围」的过滤维 | 按 `10-frontend.md` §9.8 模板一补 `user_id`/主体 ID 条件与入参；前端参数缺失时不发请求 |
| 页面只会查、进度不动 / 进入页面没生成记录 | 业务规则只做了查询接口，漏数据处理类接口与前端触发 | 按 `10-frontend.md` §9.8 模板二（先写后查）、模板三（定时更新+封顶）补 INSERT/UPDATE 接口与 `setInterval`、停止条件 |
| 空查询返回 0 行 | 参数补 NULL 后 `:param=''` 为 NULL | 判空用 `IFNULL(:param,'')=''` |
| 分页错乱/`LIMIT NULL` 报错 | SQL 自带 LIMIT 与引擎冲突 | 查询 SQL 不写 LIMIT |
| 字典存中文/数字而非节点ID | 原页面硬编码选项值 | 从 `categoryTree/tree` 加载，value=节点ID |
| 清除绑定后界面不刷新 | 回显只在有值时赋值 | `loadCourseInfo` 无条件重置绑定状态 |
| 章节 `"0"` 显示为"是" | `"0"` 字符串是 truthy | 用 `isTrue()` 兼容函数判断 |
| 接口 404/未找到配置 | 未带 `X-App-Id` 走错库 | curl 带 `X-App-Id: {appKey}` |
| 前端调用接口返回 404 | 服务编码错误或缓存未刷新 | 核对 `code` 与前端 URL 一致；刷新数据服务缓存；重启后端 |
| 查询返回空数组 | 参数 `main_id` 不匹配，或中间表无关联数据 | 确认主记录存在；检查 `sys_lc_data_relation` 数据；查看后端日志 |
| 新增记录后列表不刷新 | 前端保存成功后未重新加载列表 | 在保存成功回调中重新调用列表查询接口 |
| 分页查询结果异常 | 引擎自动追加 `LIMIT/OFFSET` 时与自定义 SQL 冲突 | 自定义查询 SQL 中不要自带分页语句 |
| 需要新增字段/表 | 表结构未覆盖需求 | **停下，先询问确认**，获得同意后再执行，严禁擅自改结构 |
| SQL 入参失效/参数被误替换 | 表/子查询别名以字母 `t` 结尾（如 `latest`、`result`、`main_t`），或**表名本身以 `t` 结尾且裸用 `表名.列`**（如 `lc_report.xxx`），被引擎 `t.` 正则误判为物理列引用 | 别名禁止以 `t` 结尾，改用 `agg_row`、`sub_q`、`tbl`、`main_tbl`、`u`；表名以 `t` 结尾必须加不以 `t` 结尾的别名再引用 |
| 跳转目标 404/空白页 | 硬编码/臆造目标页面路径，系统无该页面 | 从 `sys_lc_page_source` 查询确认真实页面，匹配不到则中断提示用户 |
| 产出物/日志出现明文密码或连接串 | 执行命令直接携带 `-a`/`-p`/`-u` 明文凭据，或把本机配置连接串写进文档 | 凭据仅用于连接，禁止输出；清缓存一律用脚本（凭据在 `.redis-config`）；命令凭据改用环境变量 |

---
