---
name: vue-one-click-write-online
description: 用于「在线一键编写原生 Vue 页面」。触发词：@vue-one-click-write-online、在线一键编写。目标库必须写在提示词中（库名/app_key）；不读 pageList.md；默认快速模式。禁止 @/api/*、@/store/*，统一 request({ url })。确认库与需求后 G1→G0→G2→G3→G4→G5。路径 huidiandian-ui/src/views/pc/dynamic/；元数据以提示词【元数据已注入】为准；已有接口优先否则 SysLcDataService；落盘 Vue 与 dataServiceSql（仅数据服务，vue_source 由平台后处理）。细则见 SKILL-reference.md。
---

# 在线一键编写（core / 快速模式）

本文件是执行入口（约 150 行）。控件映射、接口全表、SQL 模板见 [SKILL-reference.md](SKILL-reference.md)，**按需 Read**，不要一上来通读。

**与本地版差异**：① 目标库由提示词声明，禁止列 `sys_app` 等人选；② 禁止读取 `pageList.md`。

## 快速模式（默认，不可关闭）

- **禁止**生成 `lowCodeComponents/<page_code>_components_plan.md`
- **禁止**新建页「样式优化重写」（原约束 11）
- **禁止**在 SQL 中写 `UPDATE ... vue_source`；只写 `.vue`，由 Java 后处理入库
- G5：容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证接口 200 即通过
- 提示词含【元数据已注入】时，**禁止再查库核对字段**；缺表/缺字段才允许补查一次

## 门禁 G1 → G0 → G2 → G3 → G4 → G5

| 门禁 | 动作 | 阻断 |
|---|---|---|
| **G1** 首步 | 从提示词解析并切换目标库/`app_key`；未声明则只问一次 | 未切库禁止一切后续 |
| **G0** | 从提示词提取需求与 `page_code`/路径；**不读 pageList.md** | 无需求则停 |
| **G2** | 字段白名单来自提示词【元数据已注入】或（仅缺项时）查 `sys_lc_model_table/column`；import 自检无 `@/api` `@/store` | 无白名单禁止写 Vue；禁止参考已有 Vue 页面 |
| **G3** | 仅清单覆盖不到的能力才写数据服务：`type='2'`、雪花 id、完整 `custom_sql`+`req_params_json`、真实 `page_id` | 禁止用数据服务重写已有接口 |
| **G4** | 落盘 `.vue`；有自定义 SQL 才写 `dataServiceSql/<page_code>.sql`（**不含 vue_source**）；不连库执行 | 无 `.vue` 禁止宣告完成 |
| **G5** | curl 验证列表/数据服务 200；失败先修再测 | 未通过禁止宣告完成 |

## 落盘路径

- Vue：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`
- SQL（可选）：`dataServiceSql/<page_code>.sql` — 仅 `INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`
- `<folder_name>`：提示词元数据中的 `page_category`（数字节点 ID 或表名）

## Import 约束（联邦编译）

**允许**：`vue`、`vue-router`、`echarts`、`element-plus`、`@element-plus/icons-vue`、`@/utils/request`  
**禁止**：`@/api/*`、`@/store/*`、`@/components/*`、`lc-*` 组件  

```js
import request from '@/utils/request'
await request({ url: '/getInfo', method: 'get' })
await request({ url: `/lowCode/modelRole/currentUserInfo/${modelId}`, method: 'get' })
await request({ url: `/lowCode/data/${tableName}/list`, method: 'get', params: queryParams })
```

落盘前：`vue_source` / `.vue` 中 `from '@/api/`、`from '@/store/` 出现次数必须为 0。

## 接口优先级

1. 提示词【元数据已注入】与 [SKILL-reference.md](SKILL-reference.md) **已有接口清单**能覆盖 → **只调用**，禁止写数据服务
2. 提示词给出的 url → 按 url 调用
3. 都没有（跨表统计/图表/复杂 JOIN）→ `POST /api/lc/data-service/${code}`，`type='2'`

常用已有接口：`/lowCode/data/${tableName}/list|{id}` CRUD、`/api/lowcode/page/customDetailPage`（数据详情路由）、`/system/categoryTree/tree`、`/system/dept/tree/list`、`/system/user/list`、`/getInfo`、`/lowCode/file/upload/${tableName}`、待办 `/flow/execute/toDoPage`、消息 `/system/message/inbox`（只读，禁止 markRead/approve）。全表与调用样例见 reference。

## 字段与控件

- 表名/字段名**只用来自白名单**，禁止臆想；白名单没有则停并提示
- 选项字段 `categoryType=表名_字段名`，展示 `item.label`、绑定 `item.id`；列表用 `getLabel`，禁止直接显示 id
- 控件类型按 `component_type` 对照 `pc-element.js`（Read reference 或该文件）
- 跳转：用元数据中的 `route_path`，禁止猜路径
- **添加 / 修改 / 查看**：`router.push` 到该模块**数据详情页**（元数据 `form_nav.data_detail`）；找不到则用系统默认 form（`form_nav.default_form` = `/dynamic/${tableName}/form`）。**禁止**再写独立 form dialog / 弹窗表单。当前页本身就是数据详情页时，表单写在本页，仍禁止 dialog。细则见 reference 约束 15
- 按钮权限：`GET /lowCode/modelRole/currentUserInfo/{modelId}` + `v-if`

## 工作流（Warm-Flow）

**判定**：提示词【元数据已注入】中 `module_comment` 含「是否已启用工作流：已启用」，或 `sys_lc_model_table.is_workflow_enabled = '1'` → 本模块**必须**接入审批流 UI。

**权威参考**：`huidiandian-ui/src/utils/sfc-generator/builder/pc-form.js`（详情页）、`pc-list.js`（列表页）。细则见 [SKILL-reference.md § 工作流](SKILL-reference.md#工作流warm-flow-审批流)。

**要点（CRITICAL）**：

- 使用平台全局组件 **`LcAuditRecord`**、**`LcFlowChart`**（`main.js` 已注册），**禁止** `import '@/components/*'`，**禁止** `<lc-form>` / 其他 `lc-*`
- 详情页查看态：`el-tabs`（基础信息 / 审核记录 / 流程图）+ 底部「提交审核 / 修改」+ 有待办时「审批通过 / 驳回」
- 列表页：`audit_status` 列 + 查询筛选项 + 行内/批量提审与审核跳转（`mode=audit`）
- **禁止** `el-timeline`、硬编码假审批记录冒充工作流
- 模块**未**启用工作流时，**禁止**强行加入上述 UI

## 数据服务 SQL（仅需要时）

幂等：按 `code` 落库，先 `INSERT ... SELECT 雪花ID ... WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code=?)`，再 `UPDATE sys_lc_data_service ... WHERE code=?`；**禁止** `DELETE + 固定 id INSERT`。  
必填：`id`(雪花/唯一 18-19 位数字)、`name`、`code`、`type='2'`、`page_id`、完整 `custom_sql`、覆盖全部 `:参数` 的 `req_params_json`。  
别名禁止以 `t` 结尾（勿用 `latest`/`result`/`list`）。业务表加 `del_flag='0'`，查询不写分页。完整模板见 reference。

## ⚡ 执行效率规则（减少 mysql 连接与探查轮次）

1. **G1 通过后锁定目标库**：后续所有 mysql 查询**只连目标库**（如 `db_cfuqr1`），禁止 `for db in base-ry db_cfuqr1` 双库循环探查。
2. **后端地址直接取环境变量**：`JAVA_BACKEND_URL`（如 `http://host.docker.internal:8080`）已注入，禁止探测端口、扫描配置文件、curl 测试多端口。G5 curl 直接用 `$JAVA_BACKEND_URL`。
3. **元数据合并查询（≤3 条 SQL）**：第三步元数据扫描必须合并为最多 3 条 mysql 命令：
   - **SQL-A**：页面配置 + 模型表列表 + 字段白名单（JOIN `sys_lc_page_source` + `sys_lc_model_table` + `sys_lc_model_column`）
   - **SQL-B**：选项枚举（`sys_category_tree` 批量 WHERE `category_type IN (...)`）
   - **SQL-C**（可选）：物理列结构 + 样例数据（`information_schema.COLUMNS` + `SELECT ... LIMIT 3`，多表用 UNION ALL）
   禁止逐表单独查结构、逐表单独查样例、逐字段单独查分类树。
4. **元数据收集完毕后立即写代码**：禁止"复验别名""复验 SQL 安全性"等中间确认步骤。SQL 别名规则在编写时一次遵守即可。
5. **Vue 和 dataServiceSql 可并行生成**：两者无依赖，构思完毕后连续落盘，禁止中间插入探查。

## 反模式

禁止参考已有 Vue；禁止未切库开工；禁止乱序门禁；禁止读 pageList.md；禁止用数据服务重写已有接口；禁止 SQL 内嵌完整 `vue_source`；模块已启用工作流时禁止假审批 UI / 禁止漏接 `LcAuditRecord`+`LcFlowChart`；禁止为添加/修改/查看自写 form dialog（须跳转数据详情页或系统默认 form）。
