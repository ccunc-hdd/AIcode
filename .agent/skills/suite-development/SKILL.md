---
name: suite-development
description: 用于"套件开发"模式（支持全栈套件功能开发，后端业务逻辑使用 Groovy 脚本实现）。当用户提出"套件开发"、"进行套件开发"或在对话中涉及模块/页面的完整前后端套件构建时触发。本技能参考 vue-one-click-write 规范，最大的区别是"后端逻辑使用 Groovy 脚本而非 Java 代码"：当系统自带 API 或简单的 SysLcDataService SQL 无法满足需求时，AI 可自由且规范地编写 Groovy 后端脚本（利用 GroovyScriptExecutor 引擎动态编译执行，通过 SpringUtils 注入 JDBC 及各类 Service Bean 实现数据库操作与业务逻辑），Groovy 脚本开发需遵守安全沙箱白名单约束。同时支持单页与批量构建（解析 pageList.md），前端界面落盘（无自定义组件限制，可自由使用 Element Plus 及各类自定义组件包含 lc-* 组件），SQL 脚本自动执行落库，以及生成 lowCodeComponents/ 目录下的组件抽离思路文档。
---

# 套件开发 Skill 指引 (suite-development)

本 Skill 指导 AI 在套件开发环境下，进行**全栈套件功能编写与集成**，**后端业务逻辑使用 Groovy 脚本实现**。既支持使用低代码数据服务（`SysLcDataService`）和通用 CRUD 接口，也**完全开放与鼓励编写 Groovy 后端脚本**（通过平台 `GroovyScriptExecutor` 引擎动态编译执行，利用 `SpringUtils.getBean()` 获取 `JdbcTemplate`、`SysLcDataServiceService` 等 Spring Bean 完成数据库操作与业务逻辑），以满足复杂业务逻辑、数据建模、事务控制与接口拓展需求。

---

## 🚨 流程强制执行门禁（Mandatory Gates — 最高优先级，必须逐项通过）

> **[CRITICAL]** 以下门禁是**强制检查点**，AI **在进入每个步骤前必须先自检门禁是否通过，未通过则禁止进入下一阶段**。任何 IDE 工具必须严格按序执行，不得跳过。

| 门禁编号 | 触发时机 | 强制执行动作 | 未通过的阻断措施 |
|---|---|---|---|
| **G0** | 流程启动时 | ① 检查并读取 `pageList.md`；② 提取目标页面的**功能需求描述段落**（`功能需求说明`列内容） | **[STOP]** 立即终止并提示："⚠️ 未检测到 `pageList.md`！请先在项目根目录创建该文件" |
| **G1** | 涉及子应用页面时（查库前） | ① 连接**主应用数据库**查询 `sys_app` 表获取子应用列表；② 将子应用列表展示给用户；③ **等待用户明确选择/确认具体使用哪个子应用数据库后才继续** | **[STOP]** 禁止在用户未确认数据库前执行任何元数据查询或数据操作 |
| **G2** | 编写代码前 | ① **已从 `pageList.md` 中提取页面功能需求描述**（作为唯一需求来源）；② 已查询 `sys_lc_model_table` 和 `sys_lc_model_column` 获取元数据白名单 | **[STOP]** 禁止在未读取 pageList.md 需求前编写任何代码；**严禁参考、模仿或复制任何已有 Vue 页面结构** |
| **G3** | 生成 SQL 前 | ① 所有涉及的表名已通过 `sys_lc_model_table` 确认；② 所有字段名已通过 `sys_lc_model_column` 确认；③ 数据服务主键已生成为 18-19 位雪花 ID；④ **数据服务 `type` 字段已设为 `'2'`（自定义 SQL 查询，严禁 `'1'`）** | **[STOP]** 禁止使用未在元数据白名单中确认的表名/字段名；禁止 type 使用默认值 `'1'` |
| **G4** | 页面落盘后 | ① 数据服务 SQL 已自动执行写入数据库；② `lowCodeComponents/` 组件抽取思路 md 文档已生成 | **[STOP]** 禁止在 SQL 未入库前宣告"编写完成" |
| **G5** | 宣告完成前 | ① 已使用浏览器打开页面；② 测试全部通过（有失败项必须先修复再重测） | **[STOP]** 禁止在测试未全部通过前宣告"编写完成"或进入下一个页面 |

### 🔑 关键反模式（Anti-Patterns）— 以下行为绝对禁止

> **[CRITICAL — 最高优先级禁令]**

1. **❌ 禁止参考/模仿已有页面结构**：编写页面时，**严禁**读取、参考、模仿或复制项目中任何已有 Vue 页面（如工作门户、列表页、仪表板等）的 DOM 结构、布局方案和 CSS 样式。**`pageList.md` 中的 `功能需求说明` 列是本页面唯一的 UI 布局与功能需求的权威来源**。

2. **❌ 禁止在数据库未确认时查库**：涉及子应用页面时，必须在用户选择确认数据库实例后，才能连接并执行任何数据库查询操作。

3. **❌ 禁止跳过门禁**：上述 G0-G5 门禁均为强制检查点。每个门禁必须在进入下一阶段前显式确认通过，任何一步未通过都不得继续。

---

## 核心固定约定（Hard Constraints）

> **[GROOVY SANDBOX COMPLIANCE — 全程贯穿]** 本 Skill 下的所有 Groovy 后端脚本**必须在平台安全沙箱白名单约束内编写**。Groovy 脚本通过 `GroovyScriptExecutor` 引擎动态编译执行，受 `GroovySandboxConfig` 安全沙箱管控（白名单类、禁止反射/命令执行、30s 超时熔断）。可导入的白名单类包括：`java.lang.*`（基础类型）、`java.util.*`（集合类）、`com.huidiandian.common.utils.SpringUtils`（Spring Bean 获取）、`com.huidiandian.common.core.domain.AjaxResult`（响应封装）。**凡涉及 Groovy 脚本，即视为强制安全合规约束，不可选择性遵守。**

1. **后端逻辑使用 Groovy 脚本实现 (CRITICAL — 与 vue-one-click-write 的核心区别)**：
   * **后端自由扩展**：AI 不再局限于仅编写 SQL 数据服务。在业务逻辑复杂、涉及多表事务、特殊算法、三方对接或低代码 SQL 无法优雅实现时，**AI 拥有完全的权限编写 Groovy 后端脚本**（通过 `SpringUtils.getBean()` 获取 `JdbcTemplate`、`SysLcDataServiceService`、各类 Mapper 等 Spring Bean，在脚本中直接编写业务逻辑与数据库操作）。
   * **安全沙箱合规**：所有 Groovy 脚本必须遵守平台 `GroovySandboxConfig` 定义的安全沙箱白名单约束。禁止在脚本中使用 `System.`、`Runtime`、`ProcessBuilder`、`Class.forName`、`ClassLoader`、`java.lang.reflect`、`.getClass(`、`Class.class`、`shell`、`eval`、`GroovyShell` 等敏感关键字。
   * **脚本命名规范**：Groovy 脚本方法名使用 lowerCamelCase（如 `queryOrderList`、`createOrder`、`updateStatus`），变量名清晰见名知意，使用 `def` 声明变量。

2. **自定义组件抽离分析与 md 文档落盘（用于后续解耦规划）**：
   * **触发时机**：单个套件页面/功能编写完成或批量套件构建完成后。
   * **分析与汇总**：AI 自动审查生成的 Vue 页面代码，识别高通用复用价值的 UI 区块或交互逻辑。
   * **落盘路径**：**`lowCodeComponents/<page_code>_components_plan.md`**（仅生成思路设计 Markdown 文档，供后续演进参考，无需直接在代码库中实现自定义组件）。

3. **接口选用优先级与后端拓展原则**：
   * **优先级 1：系统自带 API / 既有后端接口**（如通用 CRUD `/lowCode/data/...`、字典、部门、附件等）。
   * **优先级 2：Groovy 后端脚本**（复杂业务、多表联动、定制逻辑时首选，通过 `SpringUtils.getBean()` 获取 Spring Bean 编写业务逻辑，由 `GroovyScriptExecutor` 引擎动态编译执行）。
   * **优先级 3：SysLcDataService SQL 数据服务**（简单统计、特定视图查询，依然可作为轻量数据服务补充）。

4. **前端文件路径与文件夹名称识别规则**：
   * 仅支持位于 `huidiandian-ui/src/views/pc/dynamic/` 路径下的 Vue 页面文件（格式：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`）。
   * `<folder_name>` 识别逻辑同 `vue-one-click-write`：普通表名直接为物理主表名；纯数字 ID 优先按 `category_id` 查 `sys_lc_model_table` 模型表。
   * 路径不符时中断提示："⚠️ 不支持当前文件路径！仅支持 `huidiandian-ui/src/views/pc/dynamic/` 路径下的低代码 Vue 页面文件。"

5. **表模型与字段校验及建表支持**：
   * 优先查库校验 `sys_lc_model_table` 和 `sys_lc_model_column` 字段白名单，禁止凭空臆想表名与字段名。
   * **后端扩展建表**：由于支持后端功能开发，若需要新增物理表，允许编写建表 SQL 并在数据库中创建，或更新 `sys_lc_model_table`/`sys_lc_model_column`。若全库不存在且未规划建表，则按规阻断并提示。

6. **需求描述文件 `pageList.md`**：
   * 默认检索读取项目根目录或工作区的 `pageList.md` 获取页面与套件需求段落；未检测到且未指定时中断提示。

7. **数据服务 SQL 及数据库同步自动执行**：
   * 若使用了 `SysLcDataService` 或脚本配置，保存至 `dataServiceSql/<page_code>.sql`。
   * SQL 中 `sys_lc_data_service` 主键 `id` 必须生成 18-19 位 64 位数字雪花 ID (Snowflake ID)，预置 idempotent 清除。
   * **[CRITICAL — 数据服务 type 字段强制使用 '2']** `sys_lc_data_service.type` 字段定义（`SysLcDataService.java` 注释）：**`'1'` = 基于模型配置，`'2'` = 自定义 SQL 查询**。一键编写/套件开发流程生成的全部是自定义 SQL 数据服务，**`type` 必须无条件填 `'2'`**。`'1'` 是数据库表的默认值，**绝对禁止不指定 type 字段依赖默认值插入**，这会导致数据服务类型识别错误、API 调用失败。
   * **[CRITICAL — 数据服务必须绑定 page_id]** 新增 `sys_lc_data_service` 记录时，**`page_id` 字段为必填项**，必须设置为当前页面在 `sys_lc_page_source` 表中对应记录的 `id` 值（根据 `page_code` 和 `terminal_type = 'pc'` 查询获取）。**严禁 `page_id` 为 NULL 或填入错误的无关页面 ID**。此字段是数据服务与页面的唯一关联纽带，缺失会导致数据服务无法在前端正确调用和权限校验。
   * **[CRITICAL — 必须包含取消注释的完整 vue_source UPDATE 语句]**：绝对禁止用 SQL 注释（如 `-- UPDATE sys_lc_page_source ...`）替代真实的更新！必须在 `.sql` 脚本中写入可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...', is_customized = '1', update_time = NOW() WHERE ...` 语句并自动执行。对于大体积 vue_source（>10KB），可改用 Python pymysql 脚本直接执行 UPDATE 替代 SQL 文件内嵌。
   * **[CRITICAL — 表/子查询别名命名避坑规则]**：绝对禁止使用以字母 `t` 结尾的单词作为表别名或子查询别名（如严禁使用 `latest`、`result`、`list` 等），推荐使用 `agg_row`、`sub_q`、`tbl` 等，避免触发引擎 `normalizeDataServiceSql` 正则误将前端入参改写。
   * 生成 SQL 后**必须由 AI 自动连接数据库执行**，无需用户手动复制。

8. **前端自定义组件无限制 (CRITICAL)**：
   * 前端组件使用没有任何限制，可自由选用 Element Plus、项目通用组件以及低代码 `lc-*` 自定义组件等任何组件。

9. **子应用数据库确认规则（CRITICAL — 第一道数据库门禁 G1，严禁跳过）**：
    * **[G1 门禁联动]** 当涉及修改子应用页面或查询子应用业务表数据时，**在任何数据库操作之前（包括元数据查询、表结构读取、数据服务 SQL 执行），必须先执行以下步骤**：
      1. 读取后端 `application.yml` 配置，获取**主应用数据库**连接信息。
      2. 连接**主应用数据库**，查询 `sys_app` 表获取所有可用的子应用列表及其数据库配置信息。
      3. **将子应用列表完整展示给用户**，明确列出每个子应用的名称、数据库类型和连接信息。
      4. **等待用户明确用文字回复选择**具体使用哪个子应用数据库。用户未确认前，不得执行任何下一步操作。
    * **[STOP GATE]** 只有用户明确回复确认了具体数据库后，才能使用该数据库的连接信息执行后续的元数据查询、数据服务 SQL 构建和后端代码开发。**严禁假设、猜测或使用默认数据库**。

10. **新建页面专属样式优化重写规则（仅新建页面执行）**：
    * 当页面所有业务功能（CRUD 接口交互、Groovy 脚本后端、表单、数据服务等）完全编写完成后，**仅针对新建页面（即生成前代码库中不存在该 Vue 文件）**，AI 必须结合页面需求说明，对前端样式进行精细化优化重写与视觉美化。
    * **[CRITICAL — 已有页面禁改样式]** 对于**已存在的旧页面（生成前文件已存在）**，在功能编写完成后，**绝对禁止重写或大幅改动原有样式**，保留已有页面的原始样式风格，避免破坏已有布局。

11. **待办事项与消息提醒特别说明（CRITICAL）**：
    * 当页面需求涉及"待办事项"或"消息提醒"功能时，AI 必须从系统消息表 **`sys_message`** 中查询相关数据，以数据列表形式在页面上展示。列表中的每条消息点击后，跳转至对应业务模块的业务数据表单页面。
    * **[CRITICAL — 仅查询展示，禁做业务操作]** 该功能的实现**仅限于数据查询与列表展示**，**绝对禁止**在页面中实现以下任何功能：
      - 消息的"已读/未读"状态标记或变更
      - 消息的"处理"、"办理"、"审批"等业务流程操作
      - 消息的删除、归档、撤回等数据变更操作
      - 任何与消息处理相关的状态流转逻辑
    * 其本质是一个**只读的消息数据汇总入口**，用户点击某条消息后，系统仅做路由跳转至对应业务表单页面，具体业务处理在目标页面中完成。

12. **页面间跳转目标必须来自数据库真实页面（CRITICAL）**：
    * 当页面中需要实现跳转到其他页面时（如点击列表行跳转详情、消息点击跳转业务表单、按钮跳转关联页等），**绝对禁止硬编码一个猜测的或不存在的目标路径**。
    * **[REQUIRED] 跳转前必须查询 `sys_lc_page_source`**：AI 必须先连接数据库查询 `sys_lc_page_source` 表，获取当前系统中真实存在的页面清单，并按以下优先级匹配合适的目标页面：
      1. **同 category_id 匹配**：优先匹配同一 `page_category`（即同一 `folder_name`）下的其他页面。
      2. **页面名称/功能匹配**：根据业务语义，匹配 `page_code` 或 `page_name` 中包含关联关键词（如目标模型表名、业务模块名）的页面。
      3. **表单/详情页匹配**：若需要跳转至业务数据表单，优先查找 `page_category` 下带 `_form`、`_detail` 后缀或 `page_name` 含"表单"、"详情"的页面。
    * **[EXCEPTION INTERRUPT] 找不到合适目标页面时**：若按上述优先级在 `sys_lc_page_source` 中匹配不到任何合适的页面，**必须中断并提示用户**："⚠️ 未找到合适的目标跳转页面！当前系统中不存在与 `xxx` 关联的页面，请确认目标页面是否已创建。"，**绝对禁止**退而求其次使用推测路径或硬编码占位路径。

13. **低代码模型表 INSERT 必须显式提供雪花 ID（CRITICAL）**：
    * 低代码平台所有模型表（即 `sys_lc_model_table` 中注册的表）的 `id` 列均为 `BIGINT` 类型，**不具有 `AUTO_INCREMENT` 属性**。每次执行 INSERT 时**必须显式提供 `id` 列的值**。
    * Groovy 脚本中通过 `SpringUtils.getBean()` 获取 `IdUtils` 生成 ID：
      ```groovy
      import com.huidiandian.common.utils.SpringUtils
      import com.huidiandian.common.utils.uuid.IdUtils
      
      def idUtils = SpringUtils.getBean(IdUtils)
      def snowflakeId = idUtils.getSnowflakeId()
      ```
    * **[CRITICAL — 漏写 id 必炸]** 若 INSERT 语句遗漏 `id` 列，MySQL 将抛出 `Field 'id' doesn't have a default value` 错误。这是实际开发中最容易踩的坑。
    * **不仅是 `sys_lc_data_service`**，所有对低代码模型表的 INSERT 操作（包括 `lc_*` 用户业务表的 Groovy JdbcTemplate INSERT）都需按此规则。
    * 示例：
      ```groovy
      def idUtils = SpringUtils.getBean(IdUtils)
      def insertSql = "INSERT INTO lc_xxx (id, column1, column2, ...) VALUES (?, ?, ?, ...)"
      jdbcTemplate.update(insertSql, idUtils.getSnowflakeId(), value1, value2, ...)
      ```

14. **物理表列名双重校验规则（CRITICAL — 元数据 ≠ 物理表）**：
    * **[REQUIRED] `sys_lc_model_column` 作为第一道校验**：先查询模型元数据中的 `column_name`、`column_comment`、`component_type` 了解字段的业务语义与前端展示意图。
    * **[REQUIRED] `SHOW FULL COLUMNS FROM <table>` 作为第二道校验**：模型元数据中的列名可能与物理表实际情况存在差异（如特殊字符列名 `course!`、VARCHAR 存储的关联字段 `student` 等），在编写 Groovy 脚本中的 JdbcTemplate SQL 或建表 DDL 之前，**必须用 `SHOW FULL COLUMNS` 或查询 `information_schema.COLUMNS` 确认物理表真实列名**。
    * **[CRITICAL — 禁止仅凭元数据写 SQL]** 绝对禁止仅凭 `sys_lc_model_column.column_name` 就编写 JdbcTemplate SQL 语句。物理表可能有模型元数据中不存在或命名不一致的列（如外键关联列 `category_id` 实际作为 `chapter_id` 使用），必须双重校验。
    * 使用 Python `pymysql` 脚本批量获取物理列名的高效模式：
      ```python
      import pymysql
      conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
      cur = conn.cursor()
      for tbl in ['lc_table1', 'lc_table2']:
          cur.execute(f'SHOW FULL COLUMNS FROM {tbl}')
          for row in cur.fetchall():
              print(f'{tbl}.{row[0]:30s} Type={row[1]:20s} Comment={row[8] or ""}')
      conn.close()
      ```
    * **[编码注意事项]** 在 Windows PowerShell 中执行 Python `pymysql` 查询中文注释时可能出现编码乱码。对于关键信息（如列名是否含特殊字符），应使用 `HEX(COLUMN_NAME)` 确认无误。

15. **Groovy 脚本中操作低代码动态表的标准模式**：
    * 当 Groovy 脚本需要操作低代码模型表（`lc_*` 业务表）时，**通过 `SpringUtils.getBean("jdbcTemplate")` 获取 `JdbcTemplate` 直接编写 SQL**，不必为每张动态表创建 MyBatis Mapper 接口和 XML 映射。
    * 获取方式：
      ```groovy
      import com.huidiandian.common.utils.SpringUtils
      import org.springframework.jdbc.core.JdbcTemplate
      
      def jdbcTemplate = SpringUtils.getBean("jdbcTemplate") as JdbcTemplate
      ```
    * **数据源自动切换**：得益于 `DynamicAppDataSourceInterceptor`，前端请求中的 `X-App-Id` Header 会自动切换到对应子应用数据库，Groovy 脚本中获取的 `JdbcTemplate` 无需手动使用 `DynamicDataSourceContextHolder.push()` 即可操作正确的子应用库。
    * **手动切换（仅跨库操作时需要）**：若需要同时操作主库和子应用库，使用 push/poll 模式：
      ```groovy
      import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder
      
      DynamicDataSourceContextHolder.push("MASTER") // 或子应用 appKey
      try {
          // 操作主库...
      } finally {
          DynamicDataSourceContextHolder.poll()
      }
      ```
    * **查询模式**：`jdbcTemplate.queryForList(sql, params...)` 返回 `List<Map<String, Object>>`（列表查询）、`jdbcTemplate.queryForObject(sql, Long.class, params...)` 返回标量值（聚合查询）。
    * **更新模式**：`jdbcTemplate.update(sql, params...)` 返回影响行数 `int`。
    * **类型转换**：低代码模型表的大多数字段存储为 `VARCHAR` 类型（包括 numeric 字段如 `totalDuration`、`completionPercent`），使用 `CAST(xxx AS SIGNED)` 在 SQL 中转换，或在 Groovy 层用 `(map["xxx"] as String).toInteger()` 安全转换。

16. **Groovy 脚本管理约定**：
    * 套件开发中编写的 Groovy 脚本统一落盘至 **`groovyScripts/<page_code>.groovy`** 目录下，便于后续维护与复用。
    * 每个 Groovy 脚本文件对应一个业务模块的完整后端逻辑，文件内按方法（action）组织（如 `queryList`、`saveRecord`、`deleteRecord` 等），与前端调用的 action 名称一一对应。
    * 前端通过平台现有的 `/lowCode/component/execute` 接口或低代码页面配置中的远程方法调用 Groovy 脚本执行引擎。
    * 若接口需允许匿名访问（学员端页面），在低代码页面配置中将对应 API 标记为匿名访问。

17. **临时文件清理规则**：
    * 开发过程中创建的临时 Python 脚本（如 `check_columns.py`、`check_cols2.py`）、临时 dump 文件（如 `temp_vue_source.vue`）在任务完成后**必须立即删除**，避免污染代码仓库。

---

## Groovy 后端脚本开发规范

> **[MANDATORY]** 以下所有规范为 Groovy 脚本开发的强制要求。AI 编写或修改任何 Groovy 脚本时，**必须逐条对照执行，不允许选择性忽略**。所有 Groovy 脚本运行在平台 `GroovyScriptExecutor` 安全沙箱中，受 `GroovySandboxConfig` 白名单约束。

当进行后端功能扩展时，严格执行以下标准：

### 1. 脚本结构与组织规范
* **脚本落盘**：每个业务模块一个 Groovy 脚本文件（落盘至 `groovyScripts/<page_code>.groovy`），通过 SQL 写入 `sys_lc_component.backend_script` 字段后由引擎加载执行。
* **类名约定**：Groovy 脚本顶层定义类，类名推荐 `<componentCode>Script`（如 `learning_centerScript`），编译后引擎通过 `invokeMethod(actionName, params)` 调用。
* **方法签名约定**：每个 action 方法接受 `Map<String, Object> params` 参数（前端 POST body 传参），返回值可为 `Map`、`List<Map>` 或 `AjaxResult`。
* **入口方法规范**：前端调用时 URL 中的 `{actionName}` 对应脚本中的方法名。方法命名使用 lowerCamelCase（如 `queryList`、`saveRecord`、`updateStatus`、`deleteRecord`）。
* **前端调用方式**：
  ```js
  // POST /api/lc/component/execute/{componentCode}/{actionName}
  import request from '@/utils/request'

  // 查询列表
  request({ url: '/api/lc/component/execute/learning_center/queryList', method: 'post', data: { pageNum: 1, pageSize: 10 } })

  // 保存记录
  request({ url: '/api/lc/component/execute/learning_center/saveRecord', method: 'post', data: { id: null, name: 'xxx' } })

  // 删除记录
  request({ url: '/api/lc/component/execute/learning_center/deleteRecord', method: 'post', data: { id: 123 } })
  ```
* **脚本模板示例**：
  ```groovy
  import com.huidiandian.common.utils.SpringUtils
  import com.huidiandian.common.utils.uuid.IdUtils
  import com.huidiandian.common.core.domain.AjaxResult
  import org.springframework.jdbc.core.JdbcTemplate

  class learning_centerScript {

      def jdbc = SpringUtils.getBean("jdbcTemplate") as JdbcTemplate
      def idUtils = SpringUtils.getBean(IdUtils)

      /**
       * 查询分页列表
       * @param params.pageNum  页码（默认1）
       * @param params.pageSize 每页条数（默认10）
       * @param params.keyword  搜索关键词（可选）
       * @return Map { total: Long, rows: List<Map> }
       */
      def queryList(Map<String, Object> params) {
          def keyword = params.keyword ? "%${params.keyword}%" : null
          def pageNum = (params.pageNum as Integer) ?: 1
          def pageSize = (params.pageSize as Integer) ?: 10
          def offset = (pageNum - 1) * pageSize

          def countSql = "SELECT COUNT(*) FROM lc_xxx WHERE 1=1"
          def dataSql = "SELECT * FROM lc_xxx WHERE 1=1"
          def countArgs = []
          def dataArgs = []

          if (keyword) {
              countSql += " AND name LIKE ?"
              dataSql += " AND name LIKE ?"
              countArgs << keyword
              dataArgs << keyword
          }

          def total = jdbc.queryForObject(countSql, Long, countArgs as Object[])
          dataSql += " ORDER BY create_time DESC LIMIT ${offset}, ${pageSize}"
          def rows = jdbc.queryForList(dataSql, dataArgs as Object[])

          return [total: total, rows: rows]
      }

      /**
       * 保存记录（新增或更新）
       * @param params.id   记录ID（更新时传入）
       * @param params.name 名称
       * @param params.xxx  其他字段...
       * @return Map { success: true, msg: "创建成功" }
       */
      def saveRecord(Map<String, Object> params) {
          if (params.id) {
              def sql = "UPDATE lc_xxx SET name = ?, update_time = NOW() WHERE id = ?"
              jdbc.update(sql, params.name, params.id as Long)
              return [success: true, msg: "更新成功"]
          } else {
              def sql = "INSERT INTO lc_xxx (id, name, create_time) VALUES (?, ?, NOW())"
              jdbc.update(sql, idUtils.getSnowflakeId(), params.name)
              return [success: true, msg: "创建成功"]
          }
      }

      /**
       * 删除记录
       * @param params.id 记录ID
       * @return Map { success: true, msg: "删除成功" }
       */
      def deleteRecord(Map<String, Object> params) {
          def sql = "DELETE FROM lc_xxx WHERE id = ?"
          jdbc.update(sql, params.id as Long)
          return [success: true, msg: "删除成功"]
      }
  }
  ```
* **脚本入库 SQL**（写入 `sys_lc_component` 表使其生效）：
  ```sql
  -- 幂等清理旧记录
  DELETE FROM sys_lc_component WHERE component_code = 'xxx_page_code';

  INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time)
  VALUES (
      雪花ID,
      'xxx_page_code',
      '页面中文名',
      'GROOVY',
      '-- 此处为完整 Groovy 脚本源码（注意转义单引号为两个单引号 ''）',
      'main',
      '0',
      NOW()
  );
  ```
  **注意**：`backend_script` 字段中 Groovy 源码的单引号需转义为 `''`（SQL 转义规则）。对于大体积脚本，推荐使用 Python pymysql 直接执行 UPDATE 避免 SQL 转义问题。

### 2. 安全沙箱约束与命名红线
* **白名单类导入限制**：Groovy 脚本只能导入 `GroovySandboxConfig` 中配置的白名单类，包括：
  - `java.lang.*`（Object、String、Integer、Long、Double、Float、Boolean、Byte、Character、Short、Exception、RuntimeException、Throwable）
  - `java.util.*`（Map、HashMap、List、ArrayList、Set、HashSet、Date、Collections、UUID）
  - `com.huidiandian.common.utils.SpringUtils`（Spring Bean 获取）
  - `com.huidiandian.common.core.domain.AjaxResult`（响应封装）
* **禁止使用的 Java 类**：不在白名单中的类无法导入，包括但不限于 `java.io.*`、`java.net.*`、`java.sql.*`、`javax.*`、`org.springframework.*`（除通过 `SpringUtils.getBean()` 获取实例外）。
* **[CRITICAL — 敏感关键字禁止]** 脚本中绝对禁止出现以下关键字（`preCheckScript` 会拦截）：`System.`、`Runtime`、`ProcessBuilder`、`Class.forName`、`ClassLoader`、`java.lang.reflect`、`.getClass(`、`Class.class`、`shell`、`eval`、`GroovyShell`。**触发任一关键字即被安全沙箱强行阻断**。
* **命名规范**：方法名 lowerCamelCase（如 `queryOrderList`、`saveRecord`），变量名 lowerCamelCase（如 `orderList`、`totalCount`），Groovy 内置关键字（`def`、`in`、`as`）释放使用。
* **注释规范**：每个方法前添加简要注释说明功能与参数，关键 SQL 前后添加行注释说明意图。

### 3. 关键 Spring Bean 与基础 API 速查

| Bean / 类 | import 路径 | 获取方式 | 用途 |
|---|---|---|---|
| `JdbcTemplate` | `org.springframework.jdbc.core.JdbcTemplate` | `SpringUtils.getBean("jdbcTemplate")` | 数据库操作（查询/更新） |
| `IdUtils` | `com.huidiandian.common.utils.uuid.IdUtils` | `SpringUtils.getBean(IdUtils)` | 雪花 ID 生成 `.getSnowflakeId()` |
| `AjaxResult` | `com.huidiandian.common.core.domain.AjaxResult` | 静态方法调用 | 响应封装 `.success()` / `.error()` |
| `DynamicDataSourceContextHolder` | `com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder` | 静态方法调用 | 数据源手动切换 `.push()` / `.poll()` |
| `SysLcDataServiceService` | `com.huidiandian.lowcode.service.ISysLcDataServiceService` | `SpringUtils.getBean("sysLcDataServiceService")` | 调用已有数据服务 SQL |
| 各类 Mapper | `com.huidiandian.*.mapper.XxxMapper` | `SpringUtils.getBean(XxxMapper)` | 调用系统固定表 Mapper |

---

## 核心工作流程

### 第一步：需求分析与架构选择（前后端分工）
1. 读取 `pageList.md` 或用户给定的套件需求。
2. 校验前端文件路径 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`。
3. **评估后端需求**：
   - 简单 CRUD / 查表 -> 使用低代码通用接口或 `SysLcDataService`。
   - 复杂套件业务 / 特殊计算 / 多表关联写操作 -> 设计并编写 Groovy 后端脚本（通过 `SpringUtils.getBean()` 获取 `JdbcTemplate` 等 Bean 编写业务逻辑，由 `GroovyScriptExecutor` 引擎执行）。

### 第二步：数据库元数据与模型构建
0. **确认子应用数据库（若涉及到子应用页面修改）**：
   * 在查询元数据与业务数据前，若当前页面为子应用页面，先读取项目 `application.yml` 配置的主应用数据库连接信息，连接主库查询 `sys_app` 表获取可选的子应用数据库列表，列出选项供用户选择并确认："请确认具体访问哪个子应用数据库？"。
1. **元数据校验（第一道）**：校验 `sys_lc_model_table` 和 `sys_lc_model_column`（注意 `sys_lc_model_column.table_id` FK 关联 `sys_lc_model_table.id`，而非 `table_name` 列）。
2. **物理表校验（第二道 — CRITICAL）**：使用 `SHOW FULL COLUMNS FROM <table>` 或查询 `information_schema.COLUMNS` 确认物理表真实列名、类型与注释，与元数据交叉验证。**绝对禁止跳过此步骤直接编写 JdbcTemplate SQL**。详见规则 14。
3. 若涉及新增套件专属物理表，先确认建表语句并自动运行 SQL 脚本建立物理表及模型元数据。

### 第三步：Groovy 后端脚本编写（若有，遵守安全沙箱白名单约束）
1. 根据物理表列名与元数据语义，确认脚本 SQL 中的正确列名。
2. 编写 Groovy 脚本（落盘至 `groovyScripts/<page_code>.groovy`），按 action 组织方法（`queryList`、`saveRecord`、`updateStatus`、`deleteRecord` 等）。
   * 通过 `SpringUtils.getBean("jdbcTemplate")` 获取 `JdbcTemplate` 操作数据库（详见规则 15）。
   * **所有 INSERT 语句必须包含 `id` 列并调用 `IdUtils.getSnowflakeId()`**（详见规则 13）。
   * 写操作使用 Groovy `try-catch` 配合 `JdbcTemplate` 事务回调，或获取 `PlatformTransactionManager` 手动控制事务。
3. 若需要操作系统固定表（`sys_*`），通过 `SpringUtils.getBean(XxxMapper)` 获取对应 Mapper 实例调用其方法。
4. 若 Groovy 脚本需作为独立 API 端点暴露，在低代码页面配置或 `sys_lc_component` 中注册脚本，前端通过 `/lowCode/component/execute` 接口调用。
5. 脚本编写完成后，无需重启服务（`GroovyScriptExecutor` 通过 MD5 对比自动感知脚本变更并热加载）。
6. **Groovy 脚本注册入库**（使其可通过 `/api/lc/component/execute` 调用）：
   * 将 Groovy 脚本源码写入 `sys_lc_component` 表的 `backend_script` 字段，设置 `backend_type = 'GROOVY'`、`component_code = <page_code>`。
   * 脚本入库 SQL（幂等，写入子应用库）：
     ```sql
     -- 幂等清理旧记录
     DELETE FROM sys_lc_component WHERE component_code = 'xxx_page_code';

     INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time)
     VALUES (
         雪花ID,
         'xxx_page_code',
         '页面中文名',
         'GROOVY',
         '-- 此处为完整 Groovy 脚本源码（注意 SQL 中单引号需转义为 ''）',
         'main',
         '0',
         NOW()
     );
     ```
   * **大体积脚本替代方案**：对于 >10KB 的 Groovy 源码，使用 Python pymysql 脚本直接 UPDATE 避免 SQL 单引号转义问题：
     ```python
     import pymysql
     conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
     cur = conn.cursor()
     with open('groovyScripts/xxx_page_code.groovy', 'r', encoding='utf-8') as f:
         script = f.read()
     # 确保 component_code 已存在，否则先 INSERT
     cur.execute('UPDATE sys_lc_component SET backend_script = %s, backend_type = %s, update_time = NOW() WHERE component_code = %s',
         (script, 'GROOVY', 'xxx_page_code'))
     if cur.rowcount == 0:
         from cuid import SnowflakeIdGenerator  # 或使用 IdUtils 对应逻辑
         cur.execute('INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())',
             (雪花ID, 'xxx_page_code', '页面名', 'GROOVY', script, 'main', '0'))
     conn.commit()
     conn.close()
     ```

### 第四步：低代码数据服务 SQL 补充（若有）
1. 若使用轻量 SQL 数据服务，按规范编写 `sys_lc_data_service` 插入脚本（表/子查询别名绝不以字母 `t` 结尾，如使用 `agg_row`、`sub_q` 等）。
2. 统一落盘至 `dataServiceSql/<page_code>.sql`，主键使用雪花 ID，具备幂等 `DELETE` 预置语句，且必须包含可直接执行的真实 `UPDATE sys_lc_page_source SET vue_source = '...'` 语句（严禁用 `--` 注释替代；大体积 vue_source 可用 Python pymysql 脚本替代）。
3. 自动连接数据库执行 SQL 脚本。

### 第五步：前端页面编写与样式优化
1. 在 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue` 编写前端界面。
2. 对接后端 API（无论是 Groovy 脚本接口 `/lowCode/component/execute` 还是低代码数据服务 `/lowCode/data/...`）。
3. 统一使用 `import request from '@/utils/request';`，具备响应式 `loading`、表单校验与下拉框动态加载，无硬编码数据。
4. **新建页面样式优化重写（仅限新建页面）**：功能逻辑编写完毕后，若该页面为新建页面（原文件不存在），根据需求对 `<style scoped>` 进行样式优化重写美化；若为已有页面修改，跳过此步骤，保持原有样式。

### 第六步：页面源码同步入库
1. 将完成的 Vue 源码写入数据库 `sys_lc_page_source.vue_source` 字段，同时设置 `is_customized = '1'`。
2. 对于大体积源码（>10KB），使用 Python pymysql 脚本执行 UPDATE：
   ```python
   import pymysql
   conn = pymysql.connect(host='...', port=3306, user='root', password='root', database='db_xxx', charset='utf8mb4')
   cur = conn.cursor()
   with open('path/to/page.vue', 'r', encoding='utf-8') as f:
       vue_source = f.read()
   cur.execute('UPDATE sys_lc_page_source SET vue_source = %s, is_customized = %s, update_time = NOW() WHERE page_code = %s',
       (vue_source, '1', 'page_code'))
   conn.commit()
   conn.close()
   ```

### 第七步：自定义组件抽取分析 md 落盘
1. 在 **`lowCodeComponents/<page_code>_components_plan.md`** 输出组件化设计思路文档（仅设计思路，不实现代码）。内容应包含：
   - 各组件名称、功能说明、可复用场景
   - 组件的 Props / Events / Slots 设计
   - 组件层级关系图
   - 实施建议与优先级排序

### 第八步：临时文件清理
1. 删除开发过程中创建的临时 Python 脚本、dump 文件等（如 `check_columns.py`、`temp_vue_source.vue`）。

### 第九步：自动化测试与验证 (BLOCKING)

> **[G5 GATE — REQUIRED]** 每个页面的代码与 SQL 落盘执行完成后，**必须立即启动浏览器测试**。

#### 浏览器测试 URL 构造规则（CRITICAL — 必须正确拼接子应用路径）

**情况 A：主应用页面（未触发 G1）**
- URL 直接使用 `pageList.md` 中该页面的 `文件访问网址` 列值。
- 格式：`http://localhost/dynamic/{categoryId}/{pageCode}`

**情况 B：子应用页面（G1 已通过）**
- URL 必须拼接子应用前缀：`http://localhost/app/{appKey}/dynamic/{categoryId}/{pageCode}`
- `{appKey}` = G1 步骤中用户选择的子应用在 `sys_app` 表中的 `app_key` 字段值（**严禁猜测**）

1. 使用 `browser_subagent` 打开上述正确构造的 URL，验证前端渲染、后端接口响应与完整 CRUD 操作。
2. 确认无报错、无白屏、无 500/404 错误后方可结束。

### 第十步：套件打包与 Groovy 脚本包含
> 当套件需要作为独立包上传到套件市场或在其他子应用中安装时，Groovy 后端脚本必须随套件一起打包。

1. **Groovy 脚本已在 `sys_lc_component` 表中**：按照第三步第 6 条，Groovy 脚本已写入 `sys_lc_component` 表。套件打包时需将此表相关记录一并包含。
2. **套件打包 SQL 输出**：在 `dataServiceSql/<suite_code>_component.sql` 中输出 `sys_lc_component` 的幂等 INSERT 语句：
   ```sql
   -- 套件 Groovy 后端脚本注册
   DELETE FROM sys_lc_component WHERE component_code = 'xxx_page_code';

   INSERT INTO sys_lc_component (id, component_code, component_name, backend_type, backend_script, owner_app, status, create_time)
   VALUES (
       雪花ID,
       'xxx_page_code',
       '页面中文名',
       'GROOVY',
       '-- 完整 Groovy 脚本源码',
       'main',
       '0',
       NOW()
   );
   ```
3. **套件市场打包约定**：若套件需上传到套件市场（通过 `SysSuiteController` API 或手动打包）：
   * `sys_lc_component` 表记录包含在元数据大 JSON 的 `sys_lc_component` 字段中（需 SuitePacker 扩展支持，或通过独立 SQL 脚本携带）。
   * 当前若 SuitePacker 尚未原生支持 `sys_lc_component` 打包，需通过 **独立 SQL 脚本**（`<suite_code>_component.sql`）在安装时手动执行注册。
   * 套件安装后，Groovy 脚本通过 `/api/lc/component/execute/{componentCode}/{action}` 即可在目标子应用中正常调用。
4. **跨子应用数据源兼容**：得益于 `DynamicAppDataSourceInterceptor`，Groovy 脚本中通过 `SpringUtils.getBean("jdbcTemplate")` 获取的 `JdbcTemplate` 会自动路由到当前请求的子应用数据源，无需硬编码数据库连接信息。
5. **[CRITICAL — Groovy 脚本表名重命名]** 套件打包时 `SuitePacker` 会对表名追加 `_${suiteCode}` 后缀（如 `lc_course` → `lc_course_learning`）。`SuiteNameHelper.replaceMetadataTableNames()` 会替换元数据大 JSON 中 `vue_source`、`execute_sql`、`route_path` 等所有已知文本字段中的表名，**但 `sys_lc_component` 表不在元数据大 JSON 中**，因此 `backend_script` 字段中的表名**不会被自动替换**。
   * **开发阶段最佳实践**：编写 Groovy 脚本时，若所在子应用的表名已符合 `_${suiteCode}` 后缀规范，则脚本中直接使用完整表名即可，打包时无需额外处理。
   * **独立 SQL 方式**：通过 `<suite_code>_component.sql` 携带 Groovy 脚本时，AI 必须在生成 SQL 之前对脚本源码执行表名替换。使用与 `SuiteNameHelper.safeReplaceTableNames()` 相同的逻辑：按旧表名→新表名映射，对 Groovy 源码中的 SQL 字符串做全局替换。
     ```python
     # 生成 component SQL 前，对 Groovy 脚本做表名替换
     import re
     
     table_name_mapping = {
         "lc_course": "lc_course_learning",
         "lc_chapter": "lc_chapter_learning",
     }
     # 按 key 长度降序排序（防子串冲突）
     sorted_keys = sorted(table_name_mapping.keys(), key=len, reverse=True)
     
     with open('groovyScripts/xxx.groovy', 'r', encoding='utf-8') as f:
         script = f.read()
     
     for old_name in sorted_keys:
         new_name = table_name_mapping[old_name]
         # 只替换作为完整标识符出现的表名（被引号包围的 SQL 标识符）
         script = re.sub(r'(?i)\b' + re.escape(old_name) + r'\b', new_name, script)
     
     # 再将替换后的 script 写入 sys_lc_component INSERT SQL
     ```
   * **未来 SuitePacker 原生支持时**：若 `sys_lc_component` 被纳入元数据大 JSON，需在 `SuiteNameHelper.replaceMetadataTableNames()` 中新增对 `backend_script` 字段的 `safeReplaceTableNames()` 调用。AI 编写 Groovy 脚本时无需特殊处理，引擎会自动完成替换。
   * **数据库 ID 替换**：套件打包时 ID 字段的值（雪花 ID）在开发库和安装库中不同，但 Groovy 脚本中不应硬编码任何数据库 ID 值（所有 ID 应通过 `IdUtils.getSnowflakeId()` 动态生成或从前端入参获取），因此 ID 替换**不影响 Groovy 脚本**。

---

## 检查清单 (Checklist)

### 门禁检查（Mandatory Gates）
- [ ] **[G0]** 是否成功读取 `pageList.md` 并提取了目标页面的 `功能需求说明` 列完整内容？
- [ ] **[G1]** 若为子应用页面，是否已查询主应用数据库 `sys_app` 表并将子应用列表展示给用户，且**等待用户明确确认了数据库后才继续**？
- [ ] **[G2]** 编写代码前，是否已确认 `pageList.md` 需求已读取且元数据白名单已查询？**是否未读取或参考任何已有 Vue 页面文件？**
- [ ] **[G3]** 生成 SQL 前，所有表名和字段名是否均已在元数据白名单中确认？数据服务 `type` 是否已设为 `'2'`？
- [ ] **[G4]** 数据服务 SQL 是否已自动执行写入数据库？`lowCodeComponents/` 组件思路文档是否已生成？
- [ ] **[G5]** 是否已完成浏览器测试且全部通过？

### 功能检查
- [ ] 是否正确理解"套件开发"模式：后端逻辑使用 Groovy 脚本实现，通过 `SpringUtils.getBean()` 获取 Spring Bean 编写业务逻辑？
- [ ] **[Groovy 安全沙箱合规 — 最高优先级]** 所有 Groovy 脚本是否遵守平台 `GroovySandboxConfig` 安全沙箱白名单约束？是否**未**使用任何禁止的敏感关键字（`System.`、`Runtime`、`ProcessBuilder`、`Class.forName`、`ClassLoader`、`java.lang.reflect`、`.getClass(`、`Class.class`、`shell`、`eval`、`GroovyShell`）？
- [ ] Groovy 脚本中是否使用 `SpringUtils.getBean()` 正确获取 Spring Bean（`JdbcTemplate`、`IdUtils` 等）？是否通过白名单类 `import` 而非全限定名引用？
- [ ] 前端路径是否符合 `huidiandian-ui/src/views/pc/dynamic/`？
- [ ] **[物理表双重校验]** 是否在编写 JdbcTemplate SQL 之前，不仅查询了 `sys_lc_model_column` 元数据，还用 `SHOW FULL COLUMNS` 确认了物理表的真实列名？（详见规则 14）
- [ ] **[INSERT 雪花 ID]** 所有对低代码模型表的 INSERT 语句是否都显式包含了 `id` 列并调用 `IdUtils.getSnowflakeId()`？（详见规则 13）
- [ ] **[JdbcTemplate 优先]** 对 `lc_*` 动态业务表的操作是否优先使用了 JdbcTemplate 而非创建专用 MyBatis Mapper？（详见规则 15）
- [ ] Groovy 脚本方法命名是否使用 lowerCamelCase？变量名是否见名知意？
- [ ] Groovy 脚本是否已落盘至 **`groovyScripts/<page_code>.groovy`**？（详见规则 16）
- [ ] **[Groovy 脚本入库]** Groovy 脚本是否已通过 SQL 写入 `sys_lc_component` 表（`backend_type = 'GROOVY'`），使其可通过 `/api/lc/component/execute/{componentCode}/{action}` 调用？大体积脚本是否使用了 Python pymysql 替代 SQL 单引号转义？
- [ ] **[套件打包含 Groovy]** 若需套件打包上传，是否已将 `sys_lc_component` 记录通过独立 SQL 脚本（`<suite_code>_component.sql`）包含在套件中？生成 SQL 前，是否已对 Groovy 脚本源码中的表名执行了重命名替换（匹配 `suiteCode` 追加的后缀）？
- [ ] **[Groovy 脚本数据源兼容]** Groovy 脚本中获取 `JdbcTemplate` 的方式是否正确（`SpringUtils.getBean("jdbcTemplate")`），无需手动切换数据源即可自动路由到目标子应用库？
- [ ] 是否在 **`lowCodeComponents/`** 目录下生成了 `<page_code>_components_plan.md` 自定义组件抽离思路文档？
- [ ] 针对使用到的 `SysLcDataService` SQL，是否落盘到 **`dataServiceSql/<page_code>.sql`** 并已自动执行入库？
- [ ] **[数据服务主键 ID]** 新增 `sys_lc_data_service` 记录的 `id` 是否使用 18-19 位雪花 ID？
- [ ] **[数据服务 type 字段 — 严禁默认 '1']** 所有自定义 SQL 数据服务记录的 `type` 是否已设置为 `'2'`？严禁使用默认值 `'1'`。
- [ ] **[数据服务绑定 page_id — 必填]** 新增的每条 `sys_lc_data_service` 记录，`page_id` 是否已设置为当前页面在 `sys_lc_page_source` 表中的 `id` 值？是否确认为非 NULL 且非错误页面 ID？
- [ ] **[页面源码 SQL 同步 — 严禁注释]** `dataServiceSql/<page_code>.sql` 中是否包含**可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...'` 真实语句**（严禁用 `--` 注释掉）？大体积源码是否使用了 Python pymysql 替代方案？
- [ ] **[SQL 别名避坑 — 严禁 t 结尾]** 所有数据服务 SQL 中的表/子查询别名是否均**未以字母 t 结尾**，避免触发引擎 `normalizeDataServiceSql` 正则误改写参数名？
- [ ] **[禁止参考已有页面 — 唯一需求来源]** 编写页面代码时，是否**未**读取、参考、模仿或复制任何已有 Vue 页面结构？所有 UI 布局是否严格基于 `pageList.md` 的 `功能需求说明` 独立设计？
- [ ] **[子应用数据库确认]** 若修改的是子应用页面，是否已通过查询主应用数据库 `sys_app` 表获取列表，将列表展示给用户，并**等待用户明确选择确认后才继续**？
- [ ] **[新建页面样式优化]** 页面功能编写完成后，若为新建页面，是否已根据页面需求对样式进行了优化重写？（已有页面是否保留了原有样式未做破坏性重写？）
- [ ] 字段名与表名是否均基于数据库真实结构或新增建表模型，无凭空臆想？
- [ ] **[待办事项/消息提醒 — 仅查询]** 涉及待办事项或消息提醒功能时，是否仅从 `sys_message` 表查询数据并以列表形式展示？是否**未**添加任何读/未读标记、处理、办理、审批、删除、归档等业务操作功能？
- [ ] **[页面跳转 — 查 sys_lc_page_source]** 页面中涉及跳转其他页面时，是否已查询 `sys_lc_page_source` 表获取真实页面清单进行匹配？是否**未**硬编码任何不存在或猜测的目标路径？找不到合适目标时是否已向用户提示？
- [ ] 前端 UI 组件使用是否符合需求（无自定义组件限制，可自由使用 Element Plus 及包含 `lc-*` 的各类自定义组件）？
- [ ] **[临时文件清理]** 开发过程中产生的临时 Python 脚本、dump 文件是否已全部删除？
- [ ] **[浏览器测试 URL 拼接 — G1 联动]** 若为子应用页面，测试 URL 是否已拼接 `/app/{appKey}/dynamic/...` 前缀？`appKey` 是否与 G1 中 `sys_app` 查询结果一致？
- [ ] 是否已进行浏览器端及接口功能验证？
