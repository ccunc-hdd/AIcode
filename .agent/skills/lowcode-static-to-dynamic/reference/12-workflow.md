## 十一、页面改造工作内容与工作步骤

页面改造是指从在线低代码平台下载页面 Vue 文件后，在本地 IDE 环境中基于 AI 工具完成页面内容与功能开发的完整过程。页面改造与数据服务接口开发（第七章）配合执行：改造过程中先按"第一阶段 → 第二阶段"流程设计并落地数据服务接口，再完成前端页面改造。

### 11.1 第一步：从网站下载 Vue 文件

**工作内容**：
1. 在平台"页面管理/页面源码"中找到目标页面，导出下载 `*.vue` 文件；
2. 确认下载文件与页面详细设计说明一致（页面名称、页面编码对应）；
3. 记录页面信息：页面 ID（`sys_lc_page_source.id`）、页面编码（`page_code`）、页面名称、所属模型表，供后续开发与文档使用。

**规范**：
- 必须下载最新已发布的页面源码，禁止基于过期版本开发；
- 下载后检查文件完整性（应包含 `<template>`、`<script>`、`<style>` 三部分）；
- 保留下载的原始文件备份，便于改造前后对比。

### 11.2 第二步：放置 Vue 文件

**工作内容**：
- 目标目录：`huidiandian-ui/src/views/pc/dynamic/<folder_name>/<page_code>.vue`（CLI 工作区落盘路径；`<folder_name>` 见提示词 `page_category`）；
- 组织方式：按 `page_category` 建子目录（门户页 folder 可为 `page_code`），文件名为页面编码；
- 工作区已预置库中 `vue_source` 时，**在其基础上最小改动**，禁止从零重写、禁止参考其它页面结构。

### 11.3 第三步：使用 AI 工具开发页面

**工作内容**：
1. 向 AI 提供页面详细设计说明、页面所属子系统/模块、页面 Vue 文件、页面涉及的模型表/字段元数据；
2. AI 按照本规范流程执行：第一阶段分析数据服务接口 → 第二阶段（需求分析、选择模块、选择字段、设置关联条件、编写 SQL、调用数据服务接口、测试）完成页面功能开发；
3. 开发完成后人工复核关键逻辑与数据绑定。

**页面改造约束（红线）**：
- **仅前端改造、不动后端代码**：只修改前端 Vue 文件，**严禁修改任何后端 Java 代码**；复杂业务逻辑一律通过自定义数据服务接口（`sys_lc_data_service`）实现；
- **静态转动态（核心任务）**：下载的页面以 AI 生成的静态页面为主，改造的核心是**设计并落地自定义数据服务接口**，将页面中的硬编码数据、Mock 数据、静态数组替换为数据服务接口动态获取与处理，实现静态转动态；
- **页面展示结构保留**：页面 `<template>` 整体结构与组件骨架保留，不推翻页面布局；视觉样式（CSS/色值/圆角/阴影/间距/字体/渐变/动画/边框/留白）与页面展示排版结构（模块布局/卡片排布/分栏/组件顺序/表格表单展示形式/区块分割/弹窗布局/内容分组）可按需调整；
- **代码改动最小化**：不冗余重构 DOM 结构，仅调整排版结构与样式；
- **不动数据结构**：不新建表、不新建字段、不修改表结构；发现表结构问题先询问确认。

**AI 提示词要素**（开发提示词应包含）：
- 页面基本信息：页面编码、页面名称、所属子系统/模块、所属模型表；
- 页面详细设计说明原文；
- 页面功能点清单（本次改造要实现的功能）；
- **静态转动态要求**：识别页面中的硬编码/Mock 静态数据源，设计自定义数据服务接口并完成替换；
- 硬性约束：遵守本 skill 的开发流程、页面改造红线、SQL 编写规范。

### 11.4 第四步：生成页面改造说明文档

在输出目录 `{outputDir}/doc/` 下生成当前 Vue 页面的改造说明文档（`outputDir` 见任务文件字段，即 `{output-dir}/{main|appKey}`；**禁止写入 original（原 Git 仓库）目录**）。

**文档命名**：`{outputDir}/doc/<页面名称>改造说明.md`（如 `{outputDir}/doc/报送工作台改造说明.md`）。

**文档应包含的内容**：

| 章节 | 内容 |
| :--- | :--- |
| 页面基本信息 | 页面名称、页面编码、页面 ID、所属模块/模型表、数据库（appKey）、改造日期、改造人 |
| 改造内容概述 | 本次改造的页面功能点清单与改造目标（功能点 改造前→改造后） |
| 数据服务接口清单 | 新增/修改的接口（编码、名称、类型、功能说明），与页面功能点的对应关系 |
| 接口分析明细 | 每个接口的功能需求说明、相关模块、相关字段、关联条件、SQL 语句、参数 JSON |
| 静态转动态改动说明 | 识别并替换了哪些静态数据源，修改了哪些页面区域（HTML/JS），接口调用方式与示例代码 |
| 测试记录 | 测试结果、通过情况、遗留问题 |
| 需要执行的 SQL | 见第五步（含清缓存方式：脚本调用，禁明文密码） |

### 11.5 第五步：生成需要执行的 SQL 文件

**SQL 文件规范**：
- 保存位置：输出目录 `{outputDir}/sql/`（`outputDir` 见任务文件字段，即 `{output-dir}/{main|appKey}`；**禁止写入 original（原 Git 仓库）目录**）；
- 命名规则：`insert_<模型表名>_<功能>_<动作>.sql`，如 `insert_bxjgxcxxjdbsgzt_xttdqk_relate.sql`；
- 文件内容包含：
  1. 数据服务接口 INSERT 语句（`sys_lc_data_service`，字段：`id`、`name`、`code`、`type`、`page_id`、`custom_sql`、`req_params_json`、`res_params_json`、`status`、`create_time`、`remark` 等），推荐使用 `WHERE NOT EXISTS` 幂等写法；
  2. 接口已存在时执行 UPDATE 修正的兼容语句（按 `code` 更新 `custom_sql` 等）；
  3. 主键 `id` 写 18-19 位数字占位（可直接用 `page_id`），落库前由平台统一覆盖为服务端雪花 id；禁止 `SELECT UUID_SHORT()` 取号；
  4. 文件头部注释：接口用途、关联页面、调用方式；
  5. 注明"必须清除 Redis 缓存"的方式：优先写脚本调用 `bash .agent/skills/lowcode-static-to-dynamic/scripts/clear-dataservice-cache.sh {appKey} {code}`（凭据在 `.redis-config`，不暴露密码）；确需直接命令时按 10.2 逐条 DEL/循环写法、**禁止携带 `-a`/`-p` 明文密码**；
- 脚本可重复执行（含存在性判断或注释说明），执行前确认 `page_id` 已替换为实际页面 ID；
- 执行完成后需**清除 Redis 数据服务缓存**（见 10.2），前端方可正常调用。

**SQL 文件示例结构**：

```sql
-- 数据服务：查询报送进度关联的采购计划ID列表
-- 用途：bxjgndgzjhbsgzt_3432_0.vue 从中间表获取已关联的产品ID
-- 调用方式：POST /api/lc/data-service/bxjgndgzjhbsgzt_zycgjh_relate_query

INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `page_id`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `create_time`, `remark`) 
VALUES (
  323310373891608581,  -- id 占位，落库时由平台覆盖为服务端雪花 id
  '报送进度-查询产品关联关系', 
  'bxjgndgzjhbsgzt_zycgjh_relate_query', 
  '2', 
  323310373891608576,  -- ⚠️ 替换为实际 page_id
  'SELECT relate_id, field_name FROM sys_lc_data_relation WHERE main_table = ''lc_jcxxtbjd'' AND main_id = :main_id AND field_name = ''zycgjh''',
  '[{"name":"main_id","type":"Long","required":true,"description":"报送进度ID（lc_jcxxtbjd.id）"}]',
  '[]',
  '0',
  NOW(),
  '从中间表查询已关联的产品ID'
);

-- 接口已存在时：按 code 修正 SQL
UPDATE sys_lc_data_service SET
  custom_sql = 'SELECT relate_id, field_name FROM sys_lc_data_relation WHERE main_table = ''lc_jcxxtbjd'' AND main_id = :main_id AND field_name = ''zycgjh'''
WHERE code = 'bxjgndgzjhbsgzt_zycgjh_relate_query';
```

---
