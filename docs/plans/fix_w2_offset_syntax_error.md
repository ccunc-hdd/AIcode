# 修复一键编写W2步骤SQL生成OFFSET语法错误

## 问题描述

一键编写报错统计/图表 SQL 生成失败：
```
SQL 校验失败：You have an error in your SQL syntax; check the manual that corresponds to your MySQL server version for the right syntax to use near 'OFFSET ''' at line 12

Dry-run SQL: 
SELECT t.user_name AS poolName, t.nick_name AS driverClass, t.email AS jdbcUrl, 
       t.phonenumber AS username, '' AS maxActive, '' AS status, '' AS createTime 
FROM sys_user t 
WHERE 1=0 
ORDER BY t.user_name OFFSET ''
```

## 根本原因分析

### 1. AI生成了错误的SQL
- **错误现象**：AI为列表查询字段（`poolName`, `driverClass`, `jdbcUrl`, `username`等）生成了SQL
- **预期行为**：W2步骤应该仅为 `api_stats_*` / `api_chart_*` 服务编写SQL，列表查询应由LcList组件内置接口处理
- **可能原因**：
  - W1步骤可能错误地为列表页面规划了 `api_list_*` 服务
  - AI在W2步骤中误解了任务，尝试为列表字段生成SQL

### 2. 使用了非法的分页语法
- **错误语法**：`ORDER BY t.user_name OFFSET ''`
- **问题**：
  - MySQL不支持单独的 `OFFSET` 语法（必须配合 `LIMIT` 使用）
  - 即使支持，空字符串 `''` 作为OFFSET值也是非法的
  - 统计/图表SQL不应该包含任何分页语法

### 3. Java代码未清理OFFSET关键字
- 在 `LowcodeSqlHelper.prepareExplainSql()` 方法中，只处理了 `LIMIT` 关键字的清理
- 没有处理 `OFFSET` 关键字，导致非法的 `OFFSET ''` 传递到MySQL EXPLAIN执行时抛出语法错误

## 修复方案

### 修复1：Java代码层面 - 清理OFFSET关键字

**文件**：`huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/helper/LowcodeSqlHelper.java`

**修改位置**：`prepareExplainSql()` 方法（第423-427行）

**修改内容**：
```java
// 原有代码
explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+\\d+(\\s*,\\s*\\d+)?", "");
explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+''", "");

// 新增代码
explainSql = explainSql.replaceAll("(?i)\\bOFFSET\\b\\s+\\d+", "");
explainSql = explainSql.replaceAll("(?i)\\bOFFSET\\b\\s+''", "");
```

**作用**：在执行EXPLAIN之前，清理SQL中的 `OFFSET` 关键字及其参数，避免语法错误。

### 修复2：Prompt层面 - 强化约束规则

**文件**：`doc/sql/agent_write/insert_prompts_agent_write.sql`

#### 2.1 在成功标准中增加禁止列表SQL的警告

**修改位置**：W2 Prompt的"## 0. 成功标准"部分

**修改内容**：
```markdown
## 0. 成功标准
- 仅为 W1 规划的 `api_stats_*` / `api_chart_*` 服务编写 SQL。
- **⚠️ CRITICAL：绝对禁止为 api_list_* 或任何列表分页查询编写 SQL**。列表由 LcList 组件内置接口处理。
- 所有列名来自附录 B，禁止捏造字段。
- 图表/指标输出别名使用小驼峰（camelCase）。
```

#### 2.2 在统计类SQL规范中增加禁止分页语法的警告

**修改位置**：W2 Prompt的"### 2.3 统计类 SQL 规范"部分

**修改内容**：
```markdown
### 2.3 统计类 SQL 规范
- 指标卡（stats）：通常 `SELECT COUNT(*) AS totalNum` 或 `SUM(col) AS totalAmount`，返回单行。
- 图表（chart）：通常 `GROUP BY` 维度列，返回多行序列数据。
- 逻辑删除表加 `t.del_flag = ''0''`。
- **⚠️ CRITICAL：禁止使用 LIMIT / OFFSET 等分页语法**。统计/图表 SQL 必须返回完整结果集，由前端组件自行处理展示。
```

**作用**：通过CRITICAL级别的警告，明确告知AI：
1. 不要为列表查询生成SQL
2. 不要在统计/图表SQL中使用分页语法

### 修复3：数据库更新脚本

**文件**：`sql/fix_w2_offset_syntax.sql`

**作用**：将修复后的Prompt内容更新到数据库的 `ai_prompt` 表中。

**执行方式**：
```bash
mysql -u root -p database_name < sql/fix_w2_offset_syntax.sql
```

## 验证方法

### 1. 代码验证
重新编译并启动后端服务，确保 `LowcodeSqlHelper.java` 的修改已生效。

### 2. 功能验证
执行一键编写流程，测试以下场景：
- ✅ 纯列表页面（无stats/chart）：应跳过W2步骤
- ✅ 包含统计指标卡的页面：W2应仅生成COUNT/SUM等聚合SQL，无LIMIT/OFFSET
- ✅ 包含图表的页面：W2应仅生成GROUP BY查询SQL，无LIMIT/OFFSET
- ✅ 混合页面（列表+统计+图表）：W2应仅为stats/chart生成SQL，不为列表生成SQL

### 3. 日志验证
检查后端日志，确认：
- W2步骤生成的SQL不包含 `LIMIT` 或 `OFFSET` 关键字
- SQL校验通过，不再出现 "OFFSET ''" 语法错误

## 预防措施

### 1. W1步骤优化建议
检查 `LowcodeWritePlanStepService` 和 W1 Prompt，确保：
- 对于纯列表页面，不在 `services[]` 中规划任何服务
- 仅在确实需要自定义统计/图表时才规划 `api_stats_*` / `api_chart_*` 服务

### 2. 增强SQL校验
考虑在 `LowcodeSqlHelper.validateSql()` 中增加更严格的校验规则：
```java
// 检测是否包含LIMIT/OFFSET
if (sql.toLowerCase().matches(".*\\b(limit|offset)\\b.*")) {
    return "安全规则拦截：统计/图表SQL禁止使用分页语法";
}
```

### 3. AI训练数据优化
如果持续出现类似问题，可以考虑：
- 在Prompt中增加更多反面示例（什么不该做）
- 调整temperature参数，降低AI的自由度
- 增加重试时的错误反馈强度

## 相关文件清单

### 代码文件
- `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/helper/LowcodeSqlHelper.java`
- `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/LowcodeWriteSqlStepService.java`
- `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/LowcodeWritePipeline.java`

### Prompt文件
- `doc/sql/agent_write/insert_prompts_agent_write.sql`
- `doc/sql/agent_write/prompt_write_w2_sql.text`（如果使用外部文件）

### SQL脚本
- `sql/fix_w2_offset_syntax.sql`

### 参考文档
- `docs/plans/prevent_ai_generating_nonexistent_fields.md`
- `sql/update_w2_prompt_enhance_field_validation.sql`

## 总结

本次修复从三个层面解决了问题：
1. **防御性编程**：在Java代码中清理非法的OFFSET语法，防止语法错误
2. **明确约束**：在Prompt中增加CRITICAL级别的警告，防止AI生成错误的SQL
3. **数据库同步**：提供SQL脚本将修复后的Prompt更新到生产环境

这种多层防护的策略可以有效降低类似问题再次发生的概率。
