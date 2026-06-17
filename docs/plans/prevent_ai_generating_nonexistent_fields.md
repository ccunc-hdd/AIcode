# 防止AI生成不存在字段的解决方案

## 问题描述

在使用"一键编写"功能生成统计/图表SQL时,AI可能会引用数据库中不存在的字段(如 `cw_status`),导致SQL校验失败。

错误示例:
```
物理列校验失败：表 lc_cgsqd 不存在以下列：cw_status。
该表在 sys_lc_model_column 中的可用列：attachment, audit_status, bz, ...
```

## 根本原因

1. AI在生成SQL时,虽然Prompt中提供了字段白名单(`{child_nodes_modules_columns_columnNames}`)
2. 但AI可能忽略白名单,根据自己的理解臆造字段名
3. SQL校验器(`LowcodeSqlHelper.validateSql`)会检查所有引用的列是否在 `sys_lc_model_column` 表中存在
4. 如果不存在则报错并要求AI重试

## 解决方案

### 方案1: 强化Prompt约束(✅ 已实施)

**执行步骤:**
```bash
# 在MySQL中执行更新脚本
mysql -u root -p your_database < sql/update_w2_prompt_enhance_field_validation.sql
```

**主要改进:**
1. ✅ 在"成功标准"中增加CRITICAL警告
2. ✅ 新增"2.4 字段白名单强制校验规则"章节
3. ✅ 提供明确的错误示例和正确做法
4. ✅ 强化自检清单,要求逐列检查

**关键提示词:**
```text
⚠️ CRITICAL：所有列名必须严格来自附录 B 的字段白名单，禁止捏造任何字段！
⚠️ 如果需要的列不在白名单中，必须使用 '' AS 列名 或 NULL AS 列名 替代，或直接删除该列。

常见错误示例（禁止）：
- ❌ `cw_status`（财务状态）- 如果白名单中没有此列
- ❌ `audit_status_name`（审核状态名称）- 如果白名单中只有 `audit_status`
- ❌ `dept_name`（部门名称）- 如果白名单中只有 `dept_id`

正确做法：
- ✅ 只使用白名单中的列，如 `audit_status`, `dept_id`, `create_time` 等
- ✅ 如果需要展示名称但只有ID列，保持ID列不变，不要JOIN其他表转换
```

### 方案2: 确保字段白名单准确(建议检查)

**检查步骤:**
```sql
-- 1. 查看 lc_cgsqd 表的模型配置
SELECT id, table_name, module_name 
FROM sys_lc_model_table 
WHERE table_name = 'lc_cgsqd';

-- 2. 假设查到 model_id = XXX,查看该表的所有列配置
SELECT column_name, column_comment, component_type
FROM sys_lc_model_column
WHERE model_id = XXX
ORDER BY order_num;

-- 3. 如果确实缺少 cw_status 字段,需要添加
-- 注意:只有当数据库表中真的有这个字段时才添加!
INSERT INTO sys_lc_model_column (
    model_id, column_name, column_comment, 
    component_type, column_category, order_num
) VALUES (
    XXX, 'cw_status', '财务状态', 
    'select', 'business', 100
);
```

### 方案3: 优化SQL校验器的错误提示(可选增强)

当前错误提示已经比较清晰,但可以进一步增强:

**文件位置:** `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/helper/LowcodeSqlHelper.java`

**当前实现(line 683-693):**
```java
private String validateTableColumnRefs(String tableName, String sql, List<String> unknown) {
    if (unknown == null || unknown.isEmpty()) {
        return null;
    }
    Set<String> allowed = modelTableRegistry.loadTableColumnsByName(tableName);
    return "物理列校验失败：表 " + tableName + " 不存在以下列：" + String.join(", ", unknown)
            + "。该表在 sys_lc_model_column 中的可用列："
            + modelTableRegistry.formatColumnHint(allowed, 40)
            + "。请对照附录 B 处理：如果是 SELECT 展示列，在 SQL 中必须改写为 '' AS 列名 或 NULL AS 列名，或者直接删除该列；"
            + "如果是 WHERE/ON/GROUP BY/ORDER BY 等条件列，则必须彻底从 SQL 中删除该过滤/排序/关联条件，绝对禁止引用不存在的列！"
            + "子表过滤请用外键列（如 gzjh_id），若展示列本身为物理列则禁止 JOIN 关联表做名称转换。";
}
```

**建议增强:**
```java
// 可以增加更具体的示例提示
+ "\n\n【示例】假设你需要'财务状态'但表中没有 cw_status 列："
+ "\n  ❌ 错误: SELECT t.cw_status FROM lc_cgsqd t"
+ "\n  ✅ 正确: SELECT '' AS cwStatus FROM lc_cgsqd t  (展示为空)"
+ "\n  ✅ 正确: 直接删除该列  (如果不重要)";
```

## 验证方法

### 1. 测试Prompt更新是否生效

```sql
-- 查看更新后的Prompt内容
SELECT id, title, LEFT(content, 500) as content_preview
FROM ai_prompt
WHERE id = 320000000000000021;
```

确认包含以下内容:
- ✅ "⚠️ CRITICAL" 警告
- ✅ "2.4 字段白名单强制校验规则" 章节
- ✅ 错误示例和正确做法

### 2. 测试一键编写流程

1. 选择一个页面进行"一键编写"
2. 在W1步骤规划包含stats/chart区块
3. 观察W2步骤生成的SQL
4. 检查是否还有引用不存在字段的情况

### 3. 监控日志

查看后端日志中的重试信息:
```
WARN LowcodeWriteSqlStepService - W2 SQL Dry-run 失败，重试 0: SQL 校验失败：物理列校验失败...
```

如果看到此类日志,说明AI仍在生成错误SQL,可能需要:
- 进一步优化Prompt
- 检查字段白名单是否完整
- 考虑增加AI温度参数调整

## 长期优化建议

### 1. 字段白名单质量提升

确保 `sys_lc_model_column` 表中的数据准确完整:
```sql
-- 定期检查未配置字段的表
SELECT t.table_name, t.module_name
FROM sys_lc_model_table t
LEFT JOIN sys_lc_model_column c ON t.id = c.model_id
WHERE c.id IS NULL;

-- 检查字段注释是否完整
SELECT t.table_name, c.column_name, c.column_comment
FROM sys_lc_model_column c
JOIN sys_lc_model_table t ON c.model_id = t.id
WHERE c.column_comment IS NULL OR c.column_comment = '';
```

### 2. AI模型调优

如果频繁出现字段臆造问题,可以考虑:
- 降低temperature参数(使AI更保守)
- 增加few-shot示例(提供更多正确/错误对比)
- 使用更强的AI模型

### 3. 前置校验增强

在调用AI之前,可以预先分析需求:
```java
// 伪代码示例
public String preValidateRequirements(String requirements, Set<String> availableColumns) {
    // 提取需求中提到的字段
    List<String> mentionedFields = extractFieldsFromRequirements(requirements);
    
    // 检查是否有字段不在白名单中
    List<String> missingFields = mentionedFields.stream()
        .filter(f -> !availableColumns.contains(f))
        .collect(Collectors.toList());
    
    if (!missingFields.isEmpty()) {
        log.warn("需求中提到但未配置的字段: {}", missingFields);
        // 可以提前提醒用户补充字段配置
    }
    
    return requirements;
}
```

## 总结

| 方案 | 优先级 | 难度 | 效果 |
|------|--------|------|------|
| 强化Prompt约束 | ⭐⭐⭐ 高 | 低 | 立即见效 |
| 确保字段白名单准确 | ⭐⭐⭐ 高 | 中 | 根本解决 |
| 优化错误提示 | ⭐⭐ 中 | 低 | 辅助作用 |
| AI模型调优 | ⭐ 低 | 高 | 长期优化 |

**推荐执行顺序:**
1. ✅ 立即执行方案1(已提供SQL脚本)
2. 🔍 检查并完善方案2(字段配置)
3. 📊 观察效果,必要时实施方案3、4
