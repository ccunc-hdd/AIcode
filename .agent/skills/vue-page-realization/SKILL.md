

---
name: vue-page-realization
description: Guides the AI to systematically implement all frontend and backend functions for a given Vue page. Focuses on parsing Vue models, auditing/reusing existing system APIs (e.g., depts, trees, generic CRUD), and generating high-quality, Alibaba Java standard compliant backend code (Entity, Controller, Service, Mapper, and XML) if no matching database models exist.
---

# Vue 页面物理全栈功能实现指南

本 Skill 旨在指导 AI 如何在接收到一个包含前端交互/Mock 数据的 Vue 页面后，系统化地分析其所有前端功能，并进行完整的高质量物理化后端与接口开发。

**核心思想**：开发必须是**物理化**的前后端全栈开发（即生成直接编译运行的 `.java` 和 `.vue` 物理文件，**严禁使用低代码平台在线编译/动态渲染**），必须保证原型样式与交互动效无损，支持标准 Maven 编译与 Vite 构建。

---

## 1. 核心 Skills 驱动工作流 (开发时强制链式触发)

在执行此任务时，你必须根据以下阶段主动调用平台内置的辅助开发 Skills：
1. **开发前设计 (Plan)**：调用 `writing-plans` 输出前后端集成开发设计方案。
2. **多代理分拆协作 (Subagent-driven)**：调用 `subagent-driven-development` 将任务拆分为独立的子任务，并按物理分阶段（模型层 -> 持久层 -> 业务层 -> 前端 API -> 前端页面）启动 Subagent 进行执行。
   - **双阶段规格匹配审核**：每个子任务完成后，后端阶段**必须**通过终端 Maven 构建命令（`mvn compile`）验证无编译异常后，方可启动前端开发阶段。
3. **安全调试 (Debug)**：开发或编译报错时，触发 `systematic-debugging` 进行根因排查。
4. **最终端到端验收 (Verification)**：在全案提交前，调用 `verification-before-completion` 进行最终部署自测。

---

## 2. 后端物理逻辑与模型开发规范 (Java 17 & Spring Boot 3.5.8)

所有新增的后端代码（POJO、Mapper 接口及 XML、Service、Controller）必须强制存放在 **`huidiandian-expand/huidiandian-business`** 模块中。

### 2.1 基础架构与命名空间对齐
- **[强约束] 基础包名**：一律使用 `com.huidiandian` 为前缀（如 `com.huidiandian.business.domain`），**绝对禁止**使用 `com.ruoyi`。
- **[强约束] 命名空间适配**：由于采用 Spring Boot 3.x 架构，所有涉及 Servlet 或 Servlet 拦截的包引用**必须统一使用 `jakarta.servlet`**（绝对禁止使用 `javax.servlet`）。

### 2.2 模型定义 (Entity / POJO)
- **表结构存在性验证与 DDL 提供**：若所需的 MySQL 数据库物理表已存在，AI 无需重复生成 `CREATE TABLE` 脚本；**若表结构不存在或需要新建/修改，AI 必须显式提供完整的、可直接执行的 `CREATE TABLE` SQL DDL 脚本**，并说明各字段对应的含义与主键设计，确保数据库端有相应的物理表支持，严禁在表结构不存在或不明确的情况下凭空捏造不存在的表或字段生成后端 XML。
- **强类型映射**：字段命名全面遵守驼峰风格（例如 `rwmc` 映射数据库列 `rwmc`；`task_name` 映射 `taskName`）。若环境对 Lombok 的支持未知，**优先手动编写完整的 Getter/Setter**，以确保编译一次性通过。

### 2.3 持久层映射 (MyBatis Mapper Interface & XML)
- XML 映射文件存放于 `huidiandian-business/src/main/resources/mapper/` 目录下。
- **[强约束] XML 符号转义 (防语法不兼容报错)**：
  - 在 XML 映射文件的 SQL 语句中，`<`、`>`、`<=`、`>=`、`&` 等比较或逻辑运算符**绝对禁止直接使用原生符号**，必须进行 XML 转义。
  - 特殊符号转义规则：
    - `<` 必须转义为 `&lt;`
    - `>` 必须转义为 `&gt;`
    - `<=` 必须转义为 `&lt;=`
    - `>=` 必须转义为 `&gt;=`
    - `&` 必须转义为 `&amp;`
    - 或者使用 `<![CDATA[ ... ]]>` 语法块将包含比较符的 SQL 条件包裹起来。
- **[强约束] 严格字段精简准则 (防 Unknown Column 报错)**：
  - XML 中的字段映射与 SQL 插入/更新列表，**必须严格限定在数据库实际存在的物理字段内**！
  - **严禁盲目臆测审计字段**：如果用户提供的字段明细或模型列表中不包含 `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `del_flag` 等常见审计字段，**在编写 XML resultMap、SELECT 列、INSERT、UPDATE 语句时，绝对禁止将这些审计列塞入其中**。这能防止因数据库字段不存在导致运行时崩溃。

### 2.4 控制层规范 (Controller)
- 路由地址全小写或中划线。必须继承系统通用的 `BaseController`。
- 列表分页调用 `startPage()` 并返回封装 `TableDataInfo`。单条记录或成功消息返回 `AjaxResult`。

---

## 3. 前端物理业务开发规范 (Vue 3 SFC & Element Plus)

### 3.1 物理 API 模块化
- 彻底移除对动态低代码数据服务（如 `/api/lc/data-service`）的动态依赖。
- 在 `huidiandian-ui/src/api` 下按模块定义标准物理 API 请求函数，使用系统标准的 `request` 导入库调用。

### 3.2 组件开发与交互完整性
- **[强约束] 功能闭环标准按钮**：生成的前端物理 `.vue` 页面必须包含完整的逻辑链路，**绝对禁止仅做静态样式复刻**。必须完整集成：
  - **顶部检索操作区**：至少包含 `新增`、`导出`、`批量删除`、`导入模板` 标准按钮，以及带有模糊/多条件筛选的 `搜索`、`重置` 按钮及其联动清空函数。
  - **表格列表列**：除核心业务列外，表格右侧**必须包含操作列**，内置 `详情`、`修改`、`删除` 按钮，以及相关的流转或审批控制。
  - **权限指令覆盖**：对上述所有功能控制按钮，**必须强制应用** `v-hasPermi` 权限隔离指令。
  - **Composition API 规范**：使用 `<script setup>` 时，所有需要隐式或显式调用的 Vue 内置钩子（如 `ref`, `reactive`, `onMounted`, `getCurrentInstance` 等）**必须全部在头部显式 import**。
  - **[CRITICAL] Ref 属性访问强约束**：在 JavaScript 逻辑中读取或操作 ref 响应式变量时，**必须显式附带 `.value` 后缀**（严禁误写为 `.ref` 或遗漏导致前端取值失效）。
  - **[强约束] 远程数据源具体 ID 绑定**：当组件中集成了级联选择器 (`el-cascader`)、下拉选择 (`el-select`) 或树形下拉 (`el-tree-select`) 且关联了外部数据源或字典树时，其 `v-model` 绑定的表单字段值**必须强制设为具体 ID（如 Long 或 String 标识），绝对禁止直接绑定汉字显示名称**。

### 3.3 前端 API 调用与代理前缀约束 (Vite & Axios Proxy Base-URL)
- **Axios `request` 自动拼接基准路径**：由于项目的 `@/utils/request` 工具在初始化时已经通过 `baseURL` 自动拼接了环境变量中的 API 公共前缀（通常在开发环境由 Vite 代理配置为 `/dev-api`，即 `import.meta.env.VITE_APP_BASE_API`），所以在编写业务 API 模块时，**请求路径必须直接写具体的后端 Controller 路由（例如 `/business/lc-cg/list`），绝对禁止手动加上前缀（如 `/dev-api/business/lc-cg/list`）**，否则会造成双重拼接而导致 404 错误。
- **非 Axios 原生交互（如 `fetch`、`WebSocket`、原生下载/预览链接）处理规范**：对于跳过标准 `request` 拦截器的原生异步请求或静态资源/上传地址，**必须手动读取环境变量并拼接代理前缀**：
  ```javascript
  const baseURL = import.meta.env.VITE_APP_BASE_API || '';
  // 必须手动拼接公共前缀
  const response = await fetch(baseURL + '/business/lc-cg/stream-logs');
  ```
- **[CRITICAL] 绝对禁止硬编码主机域名**：代码中任何地方**绝对禁止**硬编码类似 `http://localhost:8080` 或特定服务器 IP 等主机名。所有请求必须一律使用相对路径，依托本地 Vite 开发服务器代理转发，确保生产环境无缝部署并防范 CORS 跨域错误。

---

## 4. 系统集成与菜单菜单持久化规范 (SQL)

在编写 `sys_menu` 插入脚本实现功能集成发布时，禁止硬编码 ID，必须采用动态推断模式：

1. **[强约束] 主键字段命名**：菜单主键字段**必须统一使用 `id`**（严禁误写为 `menu_id`）。
2. **路由名称翻译**：将菜单物理功能名称翻译并转换为 **小驼峰 (camelCase)** 格式。
3. **物理组件定位**：`component` 路径必须精准指向 `src/views` 目录下物理 `.vue` 文件的实际相对路径（例如 `views/business/lc_cg/index`）。
4. **权限标识规则**：遵循 `[模块名]:[功能名]:[操作类型]` 标准规范（例如 `business:lc_cg:list`）。
