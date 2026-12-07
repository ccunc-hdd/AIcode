#### 6.1 页面源码 UPDATE 已改由 Java 后处理（Agent 禁止再写）

> **[FORBIDDEN]** Agent **不得**在 `dataServiceSql/<page_code>.sql` 中写入 `UPDATE sys_lc_page_source SET vue_source`。  
> 只落盘本地 `.vue`；平台在任务收尾时读取该文件生成并执行 UPDATE。

#### 6.2 数据服务 INSERT 必须字段齐全且参数声明完整（CRITICAL）

> **[EXCEPTION]** 若本页全部数据点已由约束 2 已有接口覆盖、前端**未**调用 `/api/lc/data-service/`，则 **禁止** 为凑数而 INSERT 空/占位数据服务，也**不必**生成 SQL 文件。
>
> **[FORBIDDEN]** 一旦需要数据服务，`INSERT INTO sys_lc_data_service` 缺少下列任一必填列，或 `custom_sql` / `req_params_json` 为空/占位，均视为失败。

**强制完整 INSERT 列清单（缺一不可）**：

| 列名 | 强制值规则 |
|---|---|
| `id` | 任意 18-19 位数字占位（可直接用 `page_id`）；落库前由平台统一覆盖为服务端雪花 id，禁止查库避让已占用主键 |
| `name` | 中文服务名称，非空 |
| `code` | 全局唯一服务编码，与前端调用路径一致 |
| `type` | 固定 `'2'` |
| `page_id` | 当前页 `sys_lc_page_source.id`，非 NULL |
| `custom_sql` | **完整可执行 SQL 正文**（非空、非 `'TODO'`、非 `'SELECT 1'` 占位）；含全部业务逻辑 |
| `req_params_json` | **完整参数定义 JSON 数组**（见下）；`custom_sql` 中每个 `:参数名` 必须有对应项 |
| `res_params_json` | 可写 `'[]'` |
| `status` | `'0'` |
| `is_cache` | 建议 `'0'` |
| `is_limit` | 建议 `'0'` |
| `del_flag` | `'0'` |
| `create_by` | 如 `'admin'` |
| `create_time` | `NOW()` |
| `remark` | 一句话功能说明，建议非空 |

**`req_params_json` 强制规则**：
1. 格式必须为 JSON 数组，每项至少含：`name`、`type`、`required`、`description`。
2. 从 `custom_sql` 中提取全部 `:参数名`（如 `:main_id`、`:status`），**每个参数都必须声明**，禁止遗漏。
3. 若 SQL **确实无任何命名参数**，才允许 `req_params_json = '[]'`，并在注释中写明「本服务无入参」。
4. **严禁**：`req_params_json` 为 `NULL`、空字符串、`'{}'`、或 `'[]'` 却 SQL 里仍有 `:xxx`。

**参数定义示例**：
```json
[
  {"name": "main_id", "type": "Long", "required": true, "description": "主记录ID"},
  {"name": "status", "type": "String", "required": false, "description": "状态筛选，可空"}
]
```

**强制完整 INSERT + UPDATE 模板**：

```sql
INSERT INTO sys_lc_data_service (
  id, name, code, type, page_id,
  custom_sql, req_params_json, res_params_json,
  status, is_cache, is_limit, del_flag, create_by, create_time, remark
) SELECT
  317975196424343552,
  '统计概览',
  'api_stats_xxx',
  '2',
  317980000000000001,  -- 必须为真实 page_id
  'SELECT t.field_a, t.field_b
   FROM lc_xxx t
   WHERE t.del_flag = ''0''
     AND (IFNULL(:status, '''') = '''' OR t.status = :status)
   ORDER BY t.id DESC',
  '[{"name":"status","type":"String","required":false,"description":"状态筛选，可空"}]',
  '[]',
  '0', '0', '0', '0', 'admin', NOW(),
  '页面统计卡片数据'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_lc_data_service WHERE code = 'api_stats_xxx'
);

UPDATE sys_lc_data_service
SET
  name = '统计概览',
  type = '2',
  page_id = 317980000000000001,
  custom_sql = 'SELECT t.field_a, t.field_b
   FROM lc_xxx t
   WHERE t.del_flag = ''0''
     AND (IFNULL(:status, '''') = '''' OR t.status = :status)
   ORDER BY t.id DESC',
  req_params_json = '[{"name":"status","type":"String","required":false,"description":"状态筛选，可空"}]',
  res_params_json = '[]',
  status = '0',
  is_cache = '0',
  is_limit = '0',
  del_flag = '0',
  create_by = 'admin',
  remark = '页面统计卡片数据'
WHERE code = 'api_stats_xxx';
```

**写文件后自检（全部通过才算完成）**：
1. 每个前端调用的 `/api/lc/data-service/{code}` 都有对应 `INSERT ... WHERE NOT EXISTS(code)` + `UPDATE ... WHERE code`；
2. `custom_sql` 非空且包含真实 `SELECT`/`INSERT`/`UPDATE`/`DELETE` 业务语句；
3. `req_params_json` 中的 `name` 集合 **⊇** `custom_sql` 中全部 `:参数名`；
4. `type='2'` 且 `page_id` 为数字（非占位符 `<page_id>`，执行前必须已替换）；
5. SQL 字符串内单引号已按 `''` 转义，脚本可直接执行。

7. **数据服务 SQL 由平台落库（Agent 禁止自行执行落库脚本）**：
   * 任务提示词含「G4 平台落库」时，只生成并自检幂等 SQL 文件，**禁止自行执行** `INSERT`/`UPDATE`/`DELETE` **写入** `sys_lc_data_service` / `sys_lc_page_source`。平台在 Agent 退出后执行该文件，并从 `.vue` 回写 `vue_source`。
   * **[EXCEPTION — G4 custom_sql 干跑强制]**：落盘 `dataServiceSql` 后、宣告完成前，**必须**对每条 `custom_sql` **正文**在目标库做只读干跑（`EXPLAIN` / `LIMIT 0`），用于发现 `Unknown column` 等错误；**这不等于执行落库脚本**。
   * 无数据服务则不写 SQL 文件，G4 以落盘 `.vue` 为准。
   * 有数据服务时执行前必须通过 **6.2** 自检与 **G4 干跑**；`req_params_json` 与 `:参数` 不一致则先修复。

8. **支持使用除 `lc-*` 以外的自定义组件（仅禁用 `lc-*` 低代码自定义组件）**：
   * 页面 UI 控件可使用标准 Element Plus 组件及项目中除 `lc-*` 前缀以外的其他自定义组件。**绝对禁止引入或引用 `lc-*` 自定义低代码组件**。

9. **强制使用数据库实际表名与字段名，禁止臆想（CRITICAL — 最高优先级）**：
   * **核心原则**：所有表名来源于 `sys_lc_model_table.table_name`，所有字段名来源于 `sys_lc_model_column.column_name`（或提示词【元数据已注入】中的同名白名单）。**有已注入白名单时可跳过重复查库**；但**不得**因「已注入」而跳过对照审计，更不得基于需求描述或常识推测任何表名或字段名。
   * **[MANDATORY — G3 字段审计，写 custom_sql 前不可跳过]**：
     1. 起草 SQL 时先列出拟用表名集合、拟用物理列名集合（来自 `SELECT`/`WHERE`/`JOIN ON`/`ORDER BY`/`GROUP BY`/`HAVING`；**排除**查询结果别名、`AS` 后名称、`:命名参数`、聚合函数本身）。
     2. 对每一列确认：存在于**对应表**的白名单 `column_name` 中（多表 JOIN 时按所属表分别核对）。
     3. 任一项未命中 → **禁止落盘该 SQL**；缺项允许补查一次 `sys_lc_model_column`；仍无则中断并提示用户，**禁止用猜测列名顶替**。
     4. 常见臆造反例（白名单没有就绝对不能写）：`create_by`/`update_by`/`create_time`/`update_time`/`del_flag`/`status`/`tenant_id` 等「系统字段常识」——**一律以白名单为准**，有则用、无则不用。
   * **表单项（el-form）**：每一个 `el-form-item` 的 `prop`、`v-model` 绑定字段名，必须逐一与 `sys_lc_model_column` 查询结果核对，字段名零容差。
   * **列表列（el-table-column）**：每一个 `prop` 字段名必须出现在 `sys_lc_model_column` 查询结果中，禁止写驼峰映射或别名猜测。**选项类字段（select / radio / checkbox-group / cascader / tree-select）禁止直接展示存库 id，必须通过 `getLabel` 转成 `label` 文本（见 3.1.3）**。
   * **数据服务 SQL**：SQL 中涉及的所有物理列名和表名，必须来自已查到的 / 已注入的白名单记录，禁止凭经验拼写列名。
   * **[EXCEPTION INTERRUPT] 字段无法确认时**：若某需求描述中提到的字段在 `sys_lc_model_column`（或已注入白名单）中完全查不到对应记录，**必须停止该字段的编写，并在对话中提示用户**："⚠️ 字段 `xxx` 在模型列白名单中不存在，请确认字段名或在模型管理中补充该字段配置"，不得用猜测字段名替代。

10. **目标数据库由提示词直接声明（CRITICAL — G1 关卡，流程绝对首步）**：
    * **[MANDATORY HARD STOP — 收到指令后的第一个动作]**：AI **必须先从用户提示词解析目标数据库并完成切换**，再进行需求提取、元数据查询、写代码等后续步骤。
    * **[提示词声明优先]**：用户须在指令中写明目标库，例如：
      - `@vue-one-click-write-online，切换到数据库 xxx / app_key=cfuqr1，一键编写 kcsjzzgzt_6412_0 页面：……需求……`
      - 或明确给出 JDBC/连接名、库名、子应用标识中的任一可唯一定位信息。
    * **处理分支**：
      - **提示词已声明目标库**：记录库名/`app_key`/连接信息，**立即切换**到该库，日志：`[G1 关卡] 按提示词切换到目标库：…`，进入 G0。
      - **提示词未声明**：输出「`[G1 BLOCKING] 请在提示词中说明要切换到哪个数据库（库名或 app_key）`」，**仅问一次并等待**；未答复前禁止后续步骤。
    * **[FORBIDDEN]** **禁止**检测 `sys_app` 后列出数据库清单让用户再选（本 Skill 用提示词替代该交互）。**禁止**在未切换到提示词指定库时查询元数据或执行 SQL。

11. **新建页面样式优化重写（快速模式禁止）**：
    * **[FAST MODE]** **禁止**对新建页做「样式优化重写」。功能写完即止，用 Element Plus 默认观感即可。
    * 已有页面修改时同样禁止大幅改样式，仅对本次新增节点补最小必要 CSS。

12. **页面编写完成判定与接口验证（CRITICAL — G4 干跑 + G5）**：
    * **[G4 — custom_sql 干跑，有数据服务时强制]**：落盘后对每条 `custom_sql` 在目标库 `EXPLAIN`（或 `LIMIT 0`），`:参数` 先换占位字面量；能执行且无字段/语法错误即过；失败改 SQL 再测。**不得跳过**。
    * 容器内无浏览器时，用 `curl` 带 `X-App-Id` 验证列表/已有接口（G5）。
    * **须同时检查响应体**（禁止 `curl -o /dev/null` 只看 HTTP 码）：业务成功（如 `code == 200` / 约定成功码），且正文**不含** `Unknown column`、`不存在`、`bad SQL grammar` 等字段/SQL 错误。
    * **新写的数据服务尚未由平台落库**：G5 **不要**指望 curl `/api/lc/data-service/{新code}` 能验到刚写的 SQL；字段正确性以 **G4 干跑**为准。
    * HTTP 200 但响应体报字段不存在 → **视为 G5 失败**：回到白名单做字段审计，修正后重测。
    * **严禁**在 G4 干跑或 G5 验证失败时宣告完成；失败必须先修再测。

13. **表单字段控件映射与组件选择规范（CRITICAL — 参考 pc-element.js）**：
    * 编写表单项 (`el-form-item`) 时，AI 必须查阅 `sys_lc_model_column` 表中字段的 `component_type` (控件类型) 或字段物理类型，严格按照 `huidiandian-ui/src/utils/sfc-generator/mapping/pc-element.js` 中的策略规则匹配相应的 Element Plus 组件或项目自定义组件（如 `input`, `textarea`, `input-number`, `select`, `cascader`, `tree-select`, `radio`, `checkbox`, `checkbox-group`, `switch`, `date-picker`, `time-picker`, `time-select`, `rate`, `slider`, `color-picker`, `transfer`, `editor`, `code-editor`, `input-relate`, `image-upload`, `audio`, `video`, `upload`, `city-select`, `relate-dept`, `relate-user`, `map`, `remark` 等）。
    * **[CRITICAL — 富文本查看态]** `editor` / 富文本字段在查看/只读态**必须** `<div v-html="form.colName" class="editor-content-view"></div>`，**禁止** `{{ form.colName }}`（会原样显示 HTML 标签）。编辑态用全局 `<Editor>`（禁止 `import '@/components/*'`）。完整模板见 `09-form-components.md` §3.4。

14. **待办事项与消息提醒特别说明（CRITICAL）**：
    * 当页面需求涉及「待办事项」或「消息提醒」时，**必须调用已有接口做只读列表**，**禁止**再写 `SysLcDataService` 查 `sys_message` / 流程表：
      - 消息提醒：`GET /system/message/inbox`（列表）、`GET /system/message/stats`（数量）、`GET /system/message/{id}`（详情只读）
      - 流程待办/已办/抄送：`GET /flow/execute/toDoPage`、`/flow/execute/donePage`、`/flow/execute/copyPage`
    * 列表中每条记录点击后，按约束 15 从注册表取 `route_path` 跳转到对应业务表单页。
    * **[CRITICAL — 仅查询展示，禁做业务操作]** 该功能**仅限于只读展示 + 跳转**，**绝对禁止**调用或实现：
      - `/system/message/markRead`、`markAllRead`、`delete`、`trash`、`star`、`task/{id}/complete` 等写接口
      - `/api/lc/flow/approve`、`/api/lc/flow/reject`、转办/加签等办理接口
      - 任何已读标记、审批、删除、归档、撤回、状态流转
    * 其本质是**只读汇总入口**，具体业务处理在目标页面中完成。

15. **页面涉及的链接必须从数据库获取，禁止臆造（CRITICAL）**：
    * **适用范围**：编写页面时，凡会出现在 UI 或脚本中的**链接 / 跳转目标**一律适用——含但不限于 `router.push`、`router.replace`、`<router-link>`、`a[href]`、菜单/快捷入口、`window.open`、列表行点击、按钮「去办理/查看详情」、消息·待办点进业务页、面包屑外链、「返回列表」等。
    * **权威来源（只许这几类）**：① 提示词【元数据已注入】中的 `routes`、`form_nav`（`data_detail` / `data_list` / `default_form` / `default_list`）、`route_path`；② 目标库补查 `sys_lc_page_source` 定位页面后，取 `sys_lc_page_registry.route_path`；③ **本模块表单/列表系统兜底**（平台系统生成页，**不得中断、不得臆造其它路径**）：
      - 表单：`form_nav.default_form` = `/dynamic/${tableName}/form`
      - 列表：`form_nav.default_list` = `/dynamic/${tableName}/list`
      **除此以外不得发明任何路径字符串。**
    * 当页面中需要实现跳转到其他页面时（如点击列表行跳转详情、消息点击跳转业务表单、按钮跳转关联页等），**绝对禁止硬编码猜测路径**，也**禁止自行拼接** `/dynamic/{表名}/{pageCode}`（或同类猜测路径）后直接使用；**禁止**用「看起来像真实路由」的臆造字符串充当链接。唯一合法的「拼接」仅限上述系统兜底 `.../form` 与 `.../list`。
    * **[REQUIRED — 添加 / 修改 / 查看必须进数据详情页，禁止 form dialog]** 需求涉及「添加页 / 修改页 / 查看页」时，**一律路由跳转**，**禁止**在当前页再写一套 `el-dialog` + `el-form`（或抽屉）充当添加/修改/查看。优先级：
      1. 提示词【元数据已注入】`form_nav` 中该表的 `data_detail`（模块 `page_function_type=数据详情` 的 `route_path`）；
      2. 清单没有时补查：`sys_lc_page_source` 中同 `model_id`、`page_function_type` 为数据详情（字典 id 通常为 `2243` / `data_detail`），再取 `sys_lc_page_registry.route_path`；也可运行时 `GET /api/lowcode/page/customDetailPage?tableName=${tableName}&terminalType=pc`（用 `request`，禁止 `@/api/*`）；
      3. **仍找不到则使用系统默认 form 页**：`/dynamic/${tableName}/form`（`form_nav.default_form`）。**禁止**因此中断，也**禁止**退而自写弹窗表单。
      - `add`：`?mode=add`（无 id）
      - `edit` / `copy` / `view` / `audit`：`?id=${id}&mode=...`
      - 子应用前缀用本地 `getRoutePath`（`sessionStorage App-Id` → `/app/${appId}`），**禁止**把 `/app/{appKey}` 写进源码常量。
      - **当前正在编写的页面本身就是该模块数据详情页**时：表单写在本页（全页 `el-form`），仍**禁止**再用 dialog 包一层。
    * **[REQUIRED — 列表页路径同样有系统兜底]** 「返回列表 / 跳转数据管理列表」优先级：
      1. 提示词【元数据已注入】`form_nav` 中该表的 `data_list`（模块 `page_function_type=数据管理/manage`，字典 id 通常为 `2245` 的 `route_path`）；
      2. 清单没有时补查：`sys_lc_page_source` 中同 `model_id`、`page_function_type=manage`，再取 `sys_lc_page_registry.route_path`；
      3. **仍找不到则使用系统默认 list 页**：`/dynamic/${tableName}/list`（`form_nav.default_list`）。**禁止**因此中断，也**禁止**臆造其它列表路径。
    * **[REQUIRED — 其它页面跳转的路由来源]** 跳转到工作台/关联页等非「本模块表单/列表」目标时，优先用提示词【元数据已注入】中的 `routes`；清单没有的目标页才按下列顺序补查：
      1. **先查 `sys_lc_page_source` 定位目标页**：按 `terminal_type`（与当前页一致，通常 `pc`）匹配真实存在的页面；优先级为：
         - 同 `page_category`（同一目录/folder）下的其他页面；
         - `page_code` / `page_name` 含关联关键词（目标模型表名、业务模块名）的页面；
         - 表单/详情页：带 `_form`、`_detail` 后缀或名称含「表单」「详情」的页面。
      2. **再查 `sys_lc_page_registry.route_path` 取真实路由**：用上一步得到的 `page_code` + `terminal_type` +（`model_id` 或 `page_category`）查询注册表，**`route_path` 才是最终写入 `router.push` / `getRoutePath` / `link` 的地址**。
    * **[REQUIRED — 跳转写法]** 前端统一使用 `router.push(getRoutePath(routePath + '?id=' + id + '&mode=view'))` 等形式；子应用前缀由 `getRoutePath`/`getAppPath` 自动补全，**禁止**把 `/app/{appKey}` 写进注册表路径或硬编码进源码。
    * **[EXCEPTION]** 本模块表单找不到 `data_detail` 时**必须**回落 `/dynamic/${tableName}/form`；本模块列表找不到 `data_list` 时**必须**回落 `/dynamic/${tableName}/list`；均不得中断。
    * **[EXCEPTION INTERRUPT]** 其它类型跳转（非本模块表单/列表）若 `sys_lc_page_source` 匹配不到目标页，或匹配到了但 `sys_lc_page_registry` 无对应 `route_path`（页面未发布），**必须中断并提示用户**：「⚠️ 未找到合适的目标跳转页面 / 目标页尚未发布注册路由，请确认目标页面是否已创建并发布。」**绝对禁止**退而求其次使用推测路径。

```js
import { useRouter } from 'vue-router'
const router = useRouter()
const getRoutePath = (path) => {
  const appId = sessionStorage.getItem('App-Id')
  if (appId && !path.startsWith('/app/')) return `/app/${appId}${path}`
  return path
}
// dataDetailRoute 来自元数据 form_nav.data_detail；为（无）时用 default_form
const dataDetailRoute = '<form_nav.data_detail 或 default_form>'
// dataListRoute 来自元数据 form_nav.data_list；为（无）时用 default_list
const dataListRoute = '<form_nav.data_list 或 default_list>'
const openRecord = (mode, row) => {
  const q = mode === 'add' ? '?mode=add' : `?id=${row?.id}&mode=${mode}`
  router.push(getRoutePath(dataDetailRoute + q))
}
const backToList = () => {
  router.push(getRoutePath(dataListRoute))
}
```

16. **功能按钮权限必须按模型 id 查询角色模块权限（CRITICAL）**：
    * 页面上的新增 / 修改 / 删除 / 查看 / 导入 / 导出 / 下载 / 预览等功能按钮，**必须**按当前业务模块的 `model_id` 控制显隐，**绝对禁止**省略权限控制，也**禁止**用 `v-hasPermi` + `sys_menu.perms`（菜单权限）代替模块权限。
    * **[REQUIRED — 查角色模块权限，不查菜单]** 低代码业务按钮权限存储在 **`sys_lc_model_role`**（角色 × 模型），字段为：`can_add` / `can_edit` / `can_view` / `can_delete` / `can_download` / `can_preview` / `can_import` / `can_export`（1 有权 / 0 无权）。前端标准取法：
      1. 从当前页 `sys_lc_page_source.model_id`（或关联 `sys_lc_model_table.id`）取得 `modelId`；
      2. 调用接口：`GET /lowCode/modelRole/currentUserInfo/{modelId}`（**禁止** `import` 自 `@/api/lowCode/modelRole`，须用 `request` 直接调用，见约束 18 / 3.1.0）；
      3. 该接口会合并当前用户所有角色在该模型上的权限并返回 `canAdd` / `canEdit` / `canView` / `canDelete` / `canDownload` / `canPreview` / `canImport` / `canExport`。
    * **[REQUIRED — 写入 Vue]** 在 `onMounted`（或进入页时）拉取权限到 `ref`，按钮用 `v-if` 控制，例如：
      ```js
      import request from '@/utils/request'
      const modelPerm = ref({})
      const modelId = <来自页面 model_id，禁止手写猜测>
      onMounted(async () => {
        const res = await request({ url: `/lowCode/modelRole/currentUserInfo/${modelId}`, method: 'get' })
        modelPerm.value = res.data || res || {}
      })
      ```
      ```html
      <el-button v-if="modelPerm.canAdd === 1" @click="handleAdd">新增</el-button>
      <el-button v-if="modelPerm.canEdit === 1" @click="handleEdit">修改</el-button>
      <el-button v-if="modelPerm.canDelete === 1" @click="handleDelete">删除</el-button>
      ```
    * **[EXCEPTION]** 当前页无 `model_id`（纯门户/独立页、不绑定模型）时，可不拉模块权限；一旦页面操作具体业务模型数据，就必须按该模型的 `modelId` 拉取并控制按钮。
    * **[EXCEPTION INTERRUPT]** 若缺少 `modelId` 却需要增删改按钮，或接口返回异常导致无法判定权限，**必须暂停并提示用户**，**禁止**擅自放开全部按钮或改查 `sys_menu`。

---
