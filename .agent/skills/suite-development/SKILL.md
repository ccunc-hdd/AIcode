---
name: suite-development
description: 用于“套件开发”模式（支持全栈套件功能开发，不限制后端 Java 功能扩展）。当用户提出“套件开发”、“进行套件开发”或在对话中涉及模块/页面的完整前后端套件构建时触发。本技能参考 vue-one-click-write 规范，最大的区别是“不限制后端功能的开发”：当系统自带 API 或简单的 SysLcDataService SQL 无法满足需求时，AI 可自由且规范地编写与扩展后端 Java 代码（包括 Entity、Controller、Service、Mapper 及 XML 映射），后端开发需遵守《阿里巴巴 Java 开发手册》规范。同时支持单页与批量构建（解析 pageList.md），前端界面落盘（无自定义组件限制，可自由使用 Element Plus 及各类自定义组件包含 lc-* 组件），SQL 脚本自动执行落库，以及生成 lowCodeComponents/ 目录下的组件抽离思路文档。
---

# 套件开发 Skill 指引 (suite-development)

本 Skill 指导 AI 在套件开发环境下，进行**全栈套件功能编写与集成**，**不限制后端功能的开发**。既支持使用低代码数据服务（`SysLcDataService`）和通用 CRUD 接口，也**完全开放与鼓励自定义开发/修改后端 Java 服务代码**（Controller、Service、ServiceImpl、Mapper、Entity、VO/DTO 及 XML 映射文件），以满足复杂业务逻辑、数据建模、事务控制与接口拓展需求。

---

## 核心固定约定（Hard Constraints）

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
   * 路径不符时中断提示：“⚠️ 不支持当前文件路径！仅支持 `huidiandian-ui/src/views/pc/dynamic/` 路径下的低代码 Vue 页面文件。”

5. **表模型与字段校验及建表支持**：
   * 优先查库校验 `sys_lc_model_table` 和 `sys_lc_model_column` 字段白名单，禁止凭空臆想表名与字段名。
   * **后端扩展建表**：由于支持后端功能开发，若需要新增物理表，允许编写建表 SQL 并在数据库中创建，或更新 `sys_lc_model_table`/`sys_lc_model_column`。若全库不存在且未规划建表，则按规阻断并提示。

6. **需求描述文件 `pageList.md`**：
   * 默认检索读取项目根目录或工作区的 `pageList.md` 获取页面与套件需求段落；未检测到且未指定时中断提示。

7. **数据服务 SQL 及数据库同步自动执行**：
   * 若使用了 `SysLcDataService` 或脚本配置，保存至 `dataServiceSql/<page_code>.sql`。
   * SQL 中 `sys_lc_data_service` 主键 `id` 必须生成 18-19 位 64 位数字雪花 ID (Snowflake ID)，预置 idempotent 清除。
   * **[CRITICAL — 必须包含取消注释的完整 vue_source UPDATE 语句]**：绝对禁止用 SQL 注释（如 `-- UPDATE sys_lc_page_source ...`）替代真实的更新！必须在 `.sql` 脚本中写入可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...', is_customized = '1', update_time = NOW() WHERE ...` 语句并自动执行。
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

---

## 后端 Java 代码开发规范（阿里巴巴 Java 标准）

当进行后端功能扩展时，严格执行以下标准：

### 1. 架构分层规范
* **Controller 层 (`com.huidiandian.web.controller.*` 或对应模块 controller)**：
  - 仅负责 HTTP 参数校验、路由分发、响应封装（统一返回 `AjaxResult` 或 `TableDataInfo`）。
  - 使用 `@RestController`、`@RequestMapping`、`@PostMapping`/`@GetMapping`/`@PutMapping`/`@DeleteMapping`。
* **Service 层 (`com.huidiandian.system.service.*` & `impl.*`)**：
  - 编写接口与实现类隔离（`IXxxService` 与 `XxxServiceImpl`）。
  - 负责核心业务逻辑、多表事务控制（`@Transactional(rollbackFor = Exception.class)`）。
* **Mapper 层 (`com.huidiandian.system.mapper.*`)**：
  - MyBatis / MyBatis-Plus Mapper 接口与对应的 XML 文件（`src/main/resources/mapper/.../XxxMapper.xml`）。
* **Domain / PO / DTO / VO (`com.huidiandian.system.domain.*`)**：
  - PO（BaseEntity 子类）、ReqDTO、RespVO 分离，严禁滥用全字段 PO 透传到前端。

### 2. 编写风格与命名红线
* **类名导包**：所有的类使用 simple name，导包统一放在文件最上方。示例：
  ```java
  package com.huidiandian.system.service.impl;

  import java.util.List;
  import org.springframework.beans.factory.annotation.Autowired;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;
  import com.huidiandian.common.core.domain.entity.SysUser;
  import com.huidiandian.system.mapper.XxxMapper;
  import com.huidiandian.system.service.IXxxService;

  @Service
  public class XxxServiceImpl implements IXxxService {
      @Autowired
      private XxxMapper xxxMapper;
      // ...
  }
  ```
  **严格禁用**：`com.huidiandian.common.core.domain.entity.SysUser user = new com.huidiandian.common.core.domain.entity.SysUser();`
* **命名**：类名 UpperCamelCase（如 `OrderSuiteService`），方法名/变量名 lowerCamelCase（如 `selectOrderList`），常量 UPPER_SNAKE_CASE。
* **JavaDoc 注释**：类、接口方法必须说明功能与参数说明 `@param` / `@return`。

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
   * 在查询元数据与业务数据前，若当前页面为子应用页面，先读取项目 `application.yml` 配置的主应用数据库连接信息，连接主库查询 `sys_app` 表获取可选的子应用数据库列表，列出选项供用户选择并确认：“请确认具体访问哪个子应用数据库？”。
1. 校验 `sys_lc_model_table` 和 `sys_lc_model_column`。
2. 若涉及新增套件专属物理表或后端 Java 实体，先确认建表语句并自动运行 SQL 脚本建立物理表及模型元数据。

### 第三步：后端 Java 功能实现（若有）
1. 编写 Entity/PO/DTO/VO。
2. 编写 Mapper 接口与 Mapper XML。
3. 编写 Service 接口及 ServiceImpl 实现类（添加事务及业务校验）。
4. 编写 Controller 提供标准 RESTful 接口。
5. 编译/热加载或提示重启服务，确保后端 API 可被成功调用。

### 第四步：低代码数据服务 SQL 补充（若有）
1. 若使用轻量 SQL 数据服务，按规范编写 `sys_lc_data_service` 插入脚本（表/子查询别名绝不以字母 `t` 结尾，如使用 `agg_row`、`sub_q` 等）。
2. 统一落盘至 `dataServiceSql/<page_code>.sql`，主键使用雪花 ID，具备幂等 `DELETE` 预置语句，且必须包含可直接执行的真实 `UPDATE sys_lc_page_source SET vue_source = '...'` 语句（严禁用 `--` 注释替代）。
3. 自动连接数据库执行 SQL 脚本。

### 第五步：前端页面编写与样式优化
1. 在 `huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue` 编写前端界面。
2. 对接后端 API（无论是自定义 Java Controller 接口 `/system/suite/...` 还是低代码数据服务 `/lowCode/...`）。
3. 统一使用 `import request from '@/utils/request';`，具备响应式 `loading`、表单校验与下拉框动态加载，无硬编码。
4. **新建页面样式优化重写（仅限新建页面）**：功能逻辑编写完毕后，若该页面为新建页面（原文件不存在），根据需求对 `<style scoped>` 进行样式优化重写美化；若为已有页面修改，跳过此步骤，保持原有样式。

### 第六步：自定义组件抽取分析 md 落盘
1. 在 **`lowCodeComponents/<page_code>_components_plan.md`** 输出组件化设计思路文档（仅设计思路，不实现代码）。

### 第七步：自动化测试与验证 (BLOCKING)
1. 使用 `browser_subagent` 或接口测试工具验证前端渲染、后端接口响应与完整 CRUD 操作。
2. 确认无报错、无白屏、无 500/404 错误后方可结束。

---

## 检查清单 (Checklist)

- [ ] 是否正确理解“套件开发”模式：后端功能开发不受限制，可规范编写 Java Controller/Service/Mapper/Entity？
- [ ] 后端 Java 代码是否严格遵守《阿里巴巴 Java 开发手册》？
- [ ] Java 代码中是否使用了简短类名 (Simple Class Names) 并在文件顶部统一 `import`？
- [ ] 前端路径是否符合 `huidiandian-ui/src/views/pc/dynamic/`？
- [ ] 是否在 **`lowCodeComponents/`** 目录下生成了 `<page_code>_components_plan.md` 自定义组件抽离思路文档？
- [ ] 针对使用到的 `SysLcDataService` SQL，是否落盘到 **`dataServiceSql/<page_code>.sql`** 并已自动执行入库？
- [ ] **[页面源码 SQL 同步 — 严禁注释]** `dataServiceSql/<page_code>.sql` 中是否包含**可直接执行的 `UPDATE sys_lc_page_source SET vue_source = '...'` 真实语句**（严禁用 `--` 注释掉）？
- [ ] **[SQL 别名避坑 — 严禁 t 结尾]** 所有数据服务 SQL 中的表/子查询别名是否均**未以字母 t 结尾**（如未出现 `latest`、`result`、`list` 等，已使用 `agg_row`、`sub_q` 等），避免触发引擎 `normalizeDataServiceSql` 正则误改写参数名？
- [ ] **[子应用数据库确认]** 若修改的是子应用页面，是否已通过读取 `application.yml` 查询主库 `sys_app` 表获取列表并与用户确认具体访问哪个子应用数据库？
- [ ] **[新建页面样式优化]** 页面功能编写完成后，若为新建页面，是否已根据页面需求对样式进行了优化重写？（已有页面是否保留了原有样式未做破坏性重写？）
- [ ] 字段名与表名是否均基于数据库真实结构或新增建表模型，无凭空臆想？
- [ ] 前端 UI 组件使用是否符合需求（无自定义组件限制，可自由使用 Element Plus 及包含 `lc-*` 的各类自定义组件）？
- [ ] 是否已进行浏览器端及接口功能验证？
