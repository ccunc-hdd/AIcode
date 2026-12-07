## 十二、产出物清单（每次改造必须全套输出）

| 阶段/步骤 | 产出物 | 落库位置 |
| :--- | :--- | :--- |
| 第一阶段 | 数据服务接口清单（名称 + 功能说明） | `sys_lc_data_service`：`name`、`remark` |
| 第二步-第一步 | 功能需求说明 | `sys_lc_data_service.requirement_desc` |
| 第二步-第二步 | 相关模块（数据表清单） | `sys_lc_data_service.requirement_desc`（或 `remark`） |
| 第二步-第三步 | 相关字段清单 | `sys_lc_data_service.requirement_desc` |
| 第二步-第四步 | 关联条件说明 | `sys_lc_data_service.requirement_desc` |
| 第二步-第五步 | 完整 SQL | `sys_lc_data_service.custom_sql`（`sql_text`） |
| 第二步-第六步 | 页面改造代码（HTML + JS） | 前端文件 `vue_source` |
| 第二步-第七步 | 测试通过 | — |

**每次改造必须全套输出的文件**（一律写入输出目录 `{outputDir}/`，禁止写入 original（原 Git 仓库）目录）：
1. **数据服务落库 SQL**：`{outputDir}/sql/insert_{模型表}_{功能}_{动作}.sql`
   - INSERT（含 `WHERE NOT EXISTS` 幂等）+ UPDATE 兼容
   - 文件头注明"必须清除 Redis 缓存"的方式（脚本调用 `clear-dataservice-cache.sh`，凭据在 `.redis-config`，禁止明文密码命令）
2. **改造说明文档**：`{outputDir}/doc/{页面名称}改造说明.md`（结构见 11.4）
3. **接口定义 JSON**：`req_params_json` 完整字段
4. **自查清单**：未改后端/未改表结构/template骨架保留/字典value为节点ID/`IFNULL`判空/无自带LIMIT/ORDER BY确定列/`del_flag='0'`/清缓存（脚本方式）/产出物无明文账号密码/**每条查询 SQL 都有查询范围过滤维**（个人数据带用户、主体数据带主体 ID、子模块列表走中间表）/**先写后查与定时更新已同时产出写入接口与前端触发代码**

---
