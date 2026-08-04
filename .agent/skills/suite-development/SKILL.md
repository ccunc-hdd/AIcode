---
name: suite-development
description: 用于"套件开发"模式（支持全栈套件功能开发，不限制后端 Java 功能扩展）。当用户提出"套件开发"、"进行套件开发"或在对话中涉及模块/页面的完整前后端套件构建时触发。本技能参考 vue-one-click-write 规范，最大的区别是"不限制后端功能的开发"：当系统自带 API 或简单的 SysLcDataService SQL 无法满足需求时，AI 可自由且规范地编写与扩展后端 Java 代码（包括 Entity、Controller、Service、Mapper 及 XML 映射），后端开发需遵守《阿里巴巴 Java 开发手册》规范。同时支持单页与批量构建（解析 pageList.md），前端界面落盘（无自定义组件限制，可自由使用 Element Plus 及各类自定义组件包含 lc-* 组件），SQL 脚本自动执行落库，以及生成 lowCodeComponents/ 目录下的组件抽离思路文档。
---

# 套件开发 Skill 指引 (suite-development)

本 Skill 指导 AI 在套件开发环境下，进行**全栈套件功能编写与集成**，**不限制后端功能的开发**。既支持使用低代码数据服务（`SysLcDataService`）和通用 CRUD 接口，也**完全开放与鼓励自定义开发/修改后端 Java 服务代码**（Controller、Service、ServiceImpl、Mapper、Entity、VO/DTO 及 XML 映射文件），以满足复杂业务逻辑、数据建模、事务控制与接口拓展需求。

---

## 核心固定约定（Hard Constraints）

> **[ALIBABA COMPLIANCE — 全程贯穿]** 本 Skill 下的所有后端 Java 代码编写（Controller、Service、ServiceImpl、Mapper、Entity、VO、DTO）**必须从头到尾遵守《阿里巴巴 Java 开发手册》**。包括但不限于：编程规约（命名、常量、格式、OOP）、异常日志规约、数据库规约（建表、索引、SQL、ORM）、工程结构规约及安全规约。**凡涉及后端代码，即视为强制合规约束，不可选择性遵守。**

1. **不限制后端功能开发 (CRITICAL — 与 vue-one-click-write 的核心区别)**：
   * **后端自由扩展**：AI 不再局限于仅编写 SQL 数据服务。在业务逻辑复杂、涉及多表事务、特殊算法、三方对接或低代码 SQL 无法优雅实现时，**AI 拥有完全的权限直接创建或修改后端 Java 代码**（Controller, Service, ServiceImpl, Mapper, Entity/PO, DTO, VO 以及 MyBatis XML 文件）。
   * **《阿里巴巴 Java 开发手册》合规**：所有新增或修改的 Java 后端代码必须严格遵守《阿里巴巴 Java 开发手册》规范（包括包命名、类及方法命名、POJO/DTO/VO 规范、异常处理、日志记录、事务 `@Transactional` 控制等）。
   * **导包与类名规范**：统一在文件头部显式 `import` 所需类，在代码体中**使用简短类名（Simple Class Names）**。严禁在代码中到处写全限定类名（Fully Qualified Names），除非遇到同名类冲突。

2. **自定义组件抽离分析与 md 文档落盘（用于后续解耦规划）**：
   * **触发时机**：单个套件页面/功能编写完成或批量套件构建完成后。
   * **分析与汇总**：AI 自动审查生成的 Vue 页面代码，识别高通用复用价值的 UI 区块或交互逻辑。
   * **落盘路径**：**`lowCodeComponents/<page_code>_components_plan.md`**（仅生成思路设计 Markdown 文档，供后续演进参考，无需直接在代码库中实现自定义组件）。

3. **接口选用优先级与后端拓展原则**：
   * **优先级 1：系统自带 API / 既有后端接口**（如通用 CRUD `/lowCode/data/...`、字典、部门、附件等）。
   * **优先级 2：自定义后端 Java 服务扩展**（复杂业务、多表联动、定制逻辑时首选，按标准 Spring Boot / MyBatis 架构开发 Controller/Service/Mapper）。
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
   * **[CRITICAL — 必须包含取消注释的完整 vue_source UPDATE 语句]**：绝对禁止用 SQL 注释（如 `-- UPDATE sys_lc_page_source ...`）替代真实的更新！必须在 `.sql` 脚本中写入可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...', is_customized = '1', update_time = NOW() WHERE ...` 语句并自动执行。对于大体积 vue_source（>10KB），可改用 Python pymysql 脚本直接执行 UPDATE 替代 SQL 文件内嵌。
   * **[CRITICAL — 表/子查询别名命名避坑规则]**：绝对禁止使用以字母 `t` 结尾的单词作为表别名或子查询别名（如严禁使用 `latest`、`result`、`list` 等），推荐使用 `agg_row`、`sub_q`、`tbl` 等，避免触发引擎 `normalizeDataServiceSql` 正则误将前端入参改写。
   * 生成 SQL 后**必须由 AI 自动连接数据库执行**，无需用户手动复制。

8. **前端自定义组件无限制 (CRITICAL)**：
   * 前端组件使用没有任何限制，可自由选用 Element Plus、项目通用组件以及低代码 `lc-*` 自定义组件等任何组件。

9. **子应用数据库确认规则（CRITICAL — 查库前必确认）**：
   * 当涉及修改子应用页面或查询子应用业务表数据时，在查询数据库元数据/表结构之前，**必须主动与用户确认具体访问哪个子应用数据库**（数据源/库名/实例）。
   * 可通过读取后端 `application.yml` 配置的主应用数据库连接信息，**查询主应用数据库中的 `sys_app` 表**列出可选的子应用及其数据库配置信息，供用户选择与确认。
   * 明确数据库信息后，再连接对应的子应用数据库执行元数据校验与接口/数据服务开发。

10. **新建页面专属样式优化重写规则（仅新建页面执行）**：
    * 当页面所有业务功能（CRUD 接口交互、Java 后端、表单、数据服务等）完全编写完成后，**仅针对新建页面（即生成前代码库中不存在该 Vue 文件）**，AI 必须结合页面需求说明，对前端样式进行精细化优化重写与视觉美化。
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
    * 使用项目内置工具类生成 ID：**`com.huidiandian.common.utils.uuid.IdUtils.getSnowflakeId()`**。
    * **[CRITICAL — 漏写 id 必炸]** 若 INSERT 语句遗漏 `id` 列，MySQL 将抛出 `Field 'id' doesn't have a default value` 错误。这是实际开发中最容易踩的坑。
    * **不仅是 `sys_lc_data_service`**，所有对低代码模型表的 INSERT 操作（包括 `lc_*` 用户业务表的 ServiceImpl 中的 JdbcTemplate INSERT）都需按此规则。
    * 示例：
      ```java
      String insertSql = "INSERT INTO lc_xxx (id, column1, column2, ...) VALUES (?, ?, ?, ...)";
      jdbcTemplate.update(insertSql, IdUtils.getSnowflakeId(), value1, value2, ...);
      ```

14. **物理表列名双重校验规则（CRITICAL — 元数据 ≠ 物理表）**：
    * **[REQUIRED] `sys_lc_model_column` 作为第一道校验**：先查询模型元数据中的 `column_name`、`column_comment`、`component_type` 了解字段的业务语义与前端展示意图。
    * **[REQUIRED] `SHOW FULL COLUMNS FROM <table>` 作为第二道校验**：模型元数据中的列名可能与物理表实际情况存在差异（如特殊字符列名 `course!`、VARCHAR 存储的关联字段 `student` 等），在编写 ServiceImpl 的 JdbcTemplate SQL 或建表 DDL 之前，**必须用 `SHOW FULL COLUMNS` 或查询 `information_schema.COLUMNS` 确认物理表真实列名**。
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

15. **JdbcTemplate 操作低代码动态表的标准模式**：
    * 当自定义 Service 需要操作低代码模型表（`lc_*` 业务表）时，**优先使用 `JdbcTemplate` 直接编写 SQL**，不必为每张动态表创建 MyBatis Mapper 接口和 XML 映射。
    * 注入方式：`@Autowired private JdbcTemplate jdbcTemplate;`
    * **数据源自动切换**：得益于 `DynamicAppDataSourceInterceptor`，前端请求中的 `X-App-Id` Header 会自动切换到对应子应用数据库，自定义 Controller/Service 中的 `JdbcTemplate` 无需手动使用 `DynamicDataSourceContextHolder.push()` 即可操作正确的子应用库。
    * **手动切换（仅跨库操作时需要）**：若需要同时操作主库和子应用库，使用 push/poll 模式：
      ```java
      DynamicDataSourceContextHolder.push("MASTER"); // 或子应用 appKey
      try {
          // 操作主库...
      } finally {
          DynamicDataSourceContextHolder.poll();
      }
      ```
    * **查询模式**：`jdbcTemplate.queryForList(sql, params...)` 返回 `List<Map<String, Object>>`（列表查询）、`jdbcTemplate.queryForObject(sql, Long.class, params...)` 返回标量值（聚合查询）。
    * **更新模式**：`jdbcTemplate.update(sql, params...)` 返回影响行数 `int`。
    * **类型转换**：低代码模型表的大多数字段存储为 `VARCHAR` 类型（包括 numeric 字段如 `totalDuration`、`completionPercent`），使用 `CAST(xxx AS SIGNED)` 在 SQL 中转换，或在 Java 层用 `Integer.parseInt(String.valueOf(map.get("xxx")))` 安全转换。

16. **套件代码包路径约定**：
    * 所有套件开发新增的自定义代码统一放在 **`com.huidiandian.lowcode.suite`** 包下，与平台通用代码隔离。
    * Controller 放在 **`com.huidiandian.lowcode.suite.controller`** 包下，对应源码目录 `huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/suite/controller/`。
    * Service 接口放在 **`com.huidiandian.lowcode.suite.service`** 包下。
    * Service 实现放在 **`com.huidiandian.lowcode.suite.service.impl`** 包下。
    * 前端请求路由推荐使用 `/lowCode/<业务模块>/` 前缀（如 `/lowCode/learning/`），与现有低代码 Controller 保持一致。
    * 若接口需允许匿名访问（学员端页面），Controller 方法上加 `@Anonymous` 注解。

17. **临时文件清理规则**：
    * 开发过程中创建的临时 Python 脚本（如 `check_columns.py`、`check_cols2.py`）、临时 dump 文件（如 `temp_vue_source.vue`）在任务完成后**必须立即删除**，避免污染代码仓库。

---

## 后端 Java 代码开发规范（阿里巴巴 Java 标准）

> **[MANDATORY]** 以下所有规范均源自《阿里巴巴 Java 开发手册》强制要求。AI 编写或修改任何 Java 代码时，**必须逐条对照执行，不允许选择性忽略**。

当进行后端功能扩展时，严格执行以下标准：

### 1. 架构分层规范
* **Controller 层 (`com.huidiandian.lowcode.suite.controller`)**（遵守《阿里巴巴 Java 开发手册》）：
  - 继承 `BaseController`，使用 `@RestController`、`@RequestMapping`、`@PostMapping`/`@GetMapping`/`@PutMapping`/`@DeleteMapping`。
  - 仅负责 HTTP 参数校验、路由分发、响应封装（统一返回 `AjaxResult` 或 `TableDataInfo`）。
  - 通过 `getUserId()` / `getUsername()` 获取当前登录用户信息。
  - 不在 Controller 中编写业务逻辑，严格遵循"高内聚、低耦合"。
* **Service 层 (`com.huidiandian.lowcode.suite.service` & `impl`)**（遵守《阿里巴巴 Java 开发手册》）：
  - 编写接口与实现类隔离（接口名为 `XxxService`，实现类名为 `XxxServiceImpl`）。接口名**禁止加 `I` 前缀**（如 `IXxxService`），这是 C# 风格，不符合 Java 社区惯例。参见 [阿里巴巴 Java 手册 - 接口命名]("I"-prefix is C# convention)。
  - 负责核心业务逻辑、多表事务控制（`@Transactional(rollbackFor = Exception.class)`）。
  - 操作低代码模型表时优先使用 `JdbcTemplate`（见规则 15）。
  - 方法粒度适中，单一职责，避免"大而全"的服务方法。
* **Mapper 层（仅固定表需要）**（遵守《阿里巴巴 Java 开发手册》）：
  - 仅当操作的是系统固定表（如 `sys_*`）或需要复用现有 MyBatis 能力时创建 Mapper 接口与 XML。
  - 对 `lc_*` 动态业务表无需创建专用 Mapper，用 JdbcTemplate 即可。
  - Mapper XML 中的 SQL 语句禁止使用 `${}` 拼接参数（防 SQL 注入），统一使用 `#{}`。
* **Domain / PO / DTO / VO (`com.huidiandian.lowcode.domain.*`)**（遵守《阿里巴巴 Java 开发手册》）：
  - PO（BaseEntity 子类）、ReqDTO、RespVO 分离，严禁滥用全字段 PO 透传到前端。
  - 简单场景可返回 `Map<String, Object>` 避免过度创建类。
  - DTO/VO 类中禁止声明 `Map` 作为字段类型（防止接口契约不清）。

### 2. 编写风格与命名红线
* **类名导包**：所有的类使用 simple name，导包统一放在文件最上方。示例：
  ```java
  package com.huidiandian.lowcode.suite.service.impl;

  import java.util.List;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;
  import com.huidiandian.common.core.domain.entity.SysUser;
  import com.huidiandian.lowcode.mapper.XxxMapper;
  import com.huidiandian.lowcode.suite.service.XxxService;

  @Service
  public class XxxServiceImpl implements XxxService {
      @Autowired
      private XxxMapper xxxMapper;
      // ...
  }
  ```
  **严格禁用**：`com.huidiandian.common.core.domain.entity.SysUser user = new com.huidiandian.common.core.domain.entity.SysUser();`
* **命名**：类名 UpperCamelCase（如 `OrderSuiteService`），方法名/变量名 lowerCamelCase（如 `selectOrderList`），常量 UPPER_SNAKE_CASE。
* **[接口命名 — 禁止 I 前缀]**：Service 接口名**禁止使用 `I` 前缀**（如 `IXxxService`），正确做法是叫 `XxxService`，实现类叫 `XxxServiceImpl`。`I` 前缀是 C# 风格，不符合 Java 社区惯例。这是《阿里巴巴 Java 开发手册》的强制要求。
* **JavaDoc 注释**：类、接口方法必须说明功能与参数说明 `@param` / `@return`。

### 3. 关键工具类与基础类速查

| 类 | 路径 | 用途 |
|---|---|---|
| `BaseController` | `com.huidiandian.common.core.controller.BaseController` | 所有自定义 Controller 的基类 |
| `AjaxResult` | `com.huidiandian.common.core.domain.AjaxResult` | 标准 JSON 响应封装 |
| `TableDataInfo` | `com.huidiandian.common.core.page.TableDataInfo` | 分页查询响应封装 |
| `IdUtils` | `com.huidiandian.common.utils.uuid.IdUtils` | 雪花 ID 生成 `IdUtils.getSnowflakeId()` |
| `SecurityUtils` | `com.huidiandian.common.utils.SecurityUtils` | 获取当前登录用户 |
| `StringUtils` | `com.huidiandian.common.utils.StringUtils` | 字符串工具类 |
| `DynamicDataSourceContextHolder` | `com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder` | 数据源手动切换（push/poll） |
| `@Anonymous` | `com.huidiandian.common.annotation.Anonymous` | 标记接口允许匿名访问 |

---

## 核心工作流程

### 第一步：需求分析与架构选择（前后端分工）
1. 读取 `pageList.md` 或用户给定的套件需求。
2. 校验前端文件路径 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`。
3. **评估后端需求**：
   - 简单 CRUD / 查表 -> 使用低代码通用接口或 `SysLcDataService`。
   - 复杂套件业务 / 特殊计算 / 多表关联写操作 -> 设计并编写后端 Java 代码（Controller -> Service -> Mapper -> XML）。

### 第二步：数据库元数据与模型构建
0. **确认子应用数据库（若涉及到子应用页面修改）**：
   * 在查询元数据与业务数据前，若当前页面为子应用页面，先读取项目 `application.yml` 配置的主应用数据库连接信息，连接主库查询 `sys_app` 表获取可选的子应用数据库列表，列出选项供用户选择并确认："请确认具体访问哪个子应用数据库？"。
1. **元数据校验（第一道）**：校验 `sys_lc_model_table` 和 `sys_lc_model_column`（注意 `sys_lc_model_column.table_id` FK 关联 `sys_lc_model_table.id`，而非 `table_name` 列）。
2. **物理表校验（第二道 — CRITICAL）**：使用 `SHOW FULL COLUMNS FROM <table>` 或查询 `information_schema.COLUMNS` 确认物理表真实列名、类型与注释，与元数据交叉验证。**绝对禁止跳过此步骤直接编写 JdbcTemplate SQL**。详见规则 14。
3. 若涉及新增套件专属物理表或后端 Java 实体，先确认建表语句并自动运行 SQL 脚本建立物理表及模型元数据。

### 第三步：后端 Java 功能实现（若有，遵守《阿里巴巴 Java 开发手册》）
1. 根据物理表列名与元数据语义，确认 Service 层 SQL 的正确列名。
2. 编写 Service 接口（`XxxService`，禁止 `I` 前缀）及 ServiceImpl 实现类。
   * 操作低代码模型表时，直接 `@Autowired private JdbcTemplate jdbcTemplate`，无需创建 Mapper（详见规则 15）。
   * **所有 INSERT 语句必须包含 `id` 列并调用 `IdUtils.getSnowflakeId()`**（详见规则 13）。
   * 写操作添加 `@Transactional(rollbackFor = Exception.class)`。
3. 若需要操作系统固定表（`sys_*`），创建 Mapper 接口与对应的 Mapper XML。
4. 编写 Controller（继承 `BaseController`），提供标准 RESTful 接口，放在 `com.huidiandian.lowcode.suite.controller` 包下。
5. 编译/热加载或提示重启服务，确保后端 API 可被成功调用。

### 第四步：低代码数据服务 SQL 补充（若有）
1. 若使用轻量 SQL 数据服务，按规范编写 `sys_lc_data_service` 插入脚本（表/子查询别名绝不以字母 `t` 结尾，如使用 `agg_row`、`sub_q` 等）。
2. 统一落盘至 `dataServiceSql/<page_code>.sql`，主键使用雪花 ID，具备幂等 `DELETE` 预置语句，且必须包含可直接执行的真实 `UPDATE sys_lc_page_source SET vue_source = '...'` 语句（严禁用 `--` 注释替代；大体积 vue_source 可用 Python pymysql 脚本替代）。
3. 自动连接数据库执行 SQL 脚本。

### 第五步：前端页面编写与样式优化
1. 在 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue` 编写前端界面。
2. 对接后端 API（无论是自定义 Java Controller 接口 `/lowCode/...` 还是低代码数据服务 `/lowCode/...`）。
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
1. 使用 `browser_subagent` 或接口测试工具验证前端渲染、后端接口响应与完整 CRUD 操作。
2. 确认无报错、无白屏、无 500/404 错误后方可结束。

---

## 检查清单 (Checklist)

- [ ] 是否正确理解"套件开发"模式：后端功能开发不受限制，可规范编写 Java Controller/Service/Mapper/Entity？
- [ ] **[阿里巴巴 Java 规范全程合规 — 最高优先级]** 所有新增/修改的 Java 代码是否从头到尾严格遵守《阿里巴巴 Java 开发手册》？包括：命名风格（类名 UpperCamelCase、变量 lowerCamelCase、常量 UPPER_SNAKE_CASE、**Service 接口禁止 `I` 前缀**）、格式（缩进/大括号/空行/import 顺序）、OOP（单一职责/接口隔离）、数据库（建表三必备、索引规范）、异常处理（捕获不吞并、try-with-resources）、日志规范（使用 SLF4J 门面、禁止 `System.out`）、安全规范（防 SQL 注入、防 XSS）。（**这是 ITEM 0 — 所有其他检查项之前首先双重确认**）
- [ ] Java 代码中是否使用了简短类名 (Simple Class Names) 并在文件顶部统一 `import`？
- [ ] 前端路径是否符合 `huidiandian-ui/src/views/pc/dynamic/`？
- [ ] **[物理表双重校验]** 是否在编写 JdbcTemplate SQL 之前，不仅查询了 `sys_lc_model_column` 元数据，还用 `SHOW FULL COLUMNS` 确认了物理表的真实列名？（详见规则 14）
- [ ] **[INSERT 雪花 ID]** 所有对低代码模型表的 INSERT 语句是否都显式包含了 `id` 列并调用 `IdUtils.getSnowflakeId()`？（详见规则 13）
- [ ] **[JdbcTemplate 优先]** 对 `lc_*` 动态业务表的操作是否优先使用了 JdbcTemplate 而非创建专用 MyBatis Mapper？（详见规则 15）
- [ ] **[接口命名 — 禁止 I 前缀]** Service 接口名是否**未**使用 `I` 前缀（如 `IXxxService`）？正确示例：`LearningCenterService` + `LearningCenterServiceImpl`。
- [ ] Controller 是否放在了 `com.huidiandian.lowcode.suite.controller` 包下？（详见规则 16）
- [ ] 是否在 **`lowCodeComponents/`** 目录下生成了 `<page_code>_components_plan.md` 自定义组件抽离思路文档？
- [ ] 针对使用到的 `SysLcDataService` SQL，是否落盘到 **`dataServiceSql/<page_code>.sql`** 并已自动执行入库？
- [ ] **[页面源码 SQL 同步 — 严禁注释]** `dataServiceSql/<page_code>.sql` 中是否包含**可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...'` 真实语句**（严禁用 `--` 注释掉）？大体积源码是否使用了 Python pymysql 替代方案？
- [ ] **[SQL 别名避坑 — 严禁 t 结尾]** 所有数据服务 SQL 中的表/子查询别名是否均**未以字母 t 结尾**（如未出现 `latest`、`result`、`list` 等，已使用 `agg_row`、`sub_q` 等），避免触发引擎 `normalizeDataServiceSql` 正则误改写参数名？
- [ ] **[子应用数据库确认]** 若修改的是子应用页面，是否已通过读取 `application.yml` 查询主库 `sys_app` 表获取列表并与用户确认具体访问哪个子应用数据库？
- [ ] **[新建页面样式优化]** 页面功能编写完成后，若为新建页面，是否已根据页面需求对样式进行了优化重写？（已有页面是否保留了原有样式未做破坏性重写？）
- [ ] 字段名与表名是否均基于数据库真实结构或新增建表模型，无凭空臆想？
- [ ] **[待办事项/消息提醒 — 仅查询]** 涉及待办事项或消息提醒功能时，是否仅从 `sys_message` 表查询数据并以列表形式展示？是否**未**添加任何读/未读标记、处理、办理、审批、删除、归档等业务操作功能？
- [ ] **[页面跳转 — 查 sys_lc_page_source]** 页面中涉及跳转其他页面时，是否已查询 `sys_lc_page_source` 表获取真实页面清单进行匹配？是否**未**硬编码任何不存在或猜测的目标路径？找不到合适目标时是否已向用户提示？
- [ ] 前端 UI 组件使用是否符合需求（无自定义组件限制，可自由使用 Element Plus 及包含 `lc-*` 的各类自定义组件）？
- [ ] **[临时文件清理]** 开发过程中产生的临时 Python 脚本、dump 文件是否已全部删除？
- [ ] 是否已进行浏览器端及接口功能验证？
