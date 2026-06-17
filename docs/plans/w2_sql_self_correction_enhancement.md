# W2步骤SQL生成自纠错功能增强

## 功能概述

在一键编写W2步骤（统计/图表SQL生成）中增强了自纠错能力。当AI生成的SQL校验失败时，系统会将**错误信息**和**失败的SQL**一起反馈给AI，让AI进行修正并重试。

## 实现原理

### 原有机制
- ✅ 已有重试循环（最多3次）
- ❌ 只传递错误信息，不传递失败的SQL
- ❌ AI不知道具体哪条SQL出错

### 增强后的机制
- ✅ 重试循环（最多3次）
- ✅ 同时传递错误信息和失败的SQL
- ✅ AI可以看到具体的错误SQL并进行针对性修正
- ✅ 前端实时显示修正进度提示

## 代码变更

### 文件：LowcodeWriteSqlStepService.java

#### 1. 新增变量追踪失败的SQL

```java
int retry = 0;
String sqlErrorContext = "";
String lastFailedSql = "";  // 新增：记录失败的SQL
```

#### 2. 增强错误反馈内容

**修改前：**
```java
if (StringUtils.isNotEmpty(sqlErrorContext)) {
    prompt += "\n\n【上次 SQL Dry-run 失败，请修正】\n" + sqlErrorContext;
}
```

**修改后：**
```java
if (StringUtils.isNotEmpty(sqlErrorContext)) {
    prompt += "\n\n【上次 SQL Dry-run 失败，请根据以下错误信息修正】\n"
            + "错误信息：" + sqlErrorContext + "\n"
            + "失败的SQL：\n" + lastFailedSql + "\n"
            + "请仔细检查上述SQL，对照附录B的字段白名单，修正所有错误后重新输出。";
}
```

#### 3. 记录失败的SQL

```java
if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validationResult)) {
    sqlErrorContext = validationResult;  // 移除"SQL 校验失败："前缀，直接使用详细错误
    lastFailedSql = sql;                  // 记录失败的SQL
    allPass = false;
    break;
}
```

#### 4. 增强日志和用户提示

```java
if (!allPass) {
    log.warn("W2 SQL Dry-run 失败，重试 {}/{}: {}", retry, retryPolicy.getMaxRetry(), sqlErrorContext);
    sseHelper.sendProgress(ctx.getEmitter(), "warning", 
            "SQL校验失败，正在自动修正（第" + (retry + 1) + "次尝试）...");
    retry++;
    continue;
}
```

#### 5. 强化System Prompt

```java
String systemPrompt = "你是 MySQL DBA。仅为 api_stats_* / api_chart_* 服务编写 SELECT 查询。"
        + "禁止编写列表分页 SQL。输出 <sql_block> 围栏。"
        + "如果收到错误反馈，必须仔细对照附录B的字段白名单修正SQL，绝对禁止臆造不存在的列。";
```

## 工作流程

```
┌─────────────────────────────────────┐
│  第1次尝试：AI生成SQL                │
└──────────────┬──────────────────────┘
               │
               ▼
┌─────────────────────────────────────┐
│  SQL校验（物理列/表名/语法）         │
└──────────────┬──────────────────────┘
               │
        ┌──────┴──────┐
        │             │
      通过           失败
        │             │
        ▼             ▼
   返回SQL     ┌──────────────────────┐
               │ 记录错误信息+失败SQL   │
               │ 反馈给AI：            │
               │ - 错误详情            │
               │ - 失败的SQL原文       │
               │ - 修正要求            │
               └──────────┬───────────┘
                          │
                          ▼
               ┌──────────────────────┐
               │  第2次尝试：AI修正SQL  │
               └──────────┬───────────┘
                          │
                          ▼
               ┌──────────────────────┐
               │  SQL校验              │
               └──────────┬───────────┘
                          │
                   ┌──────┴──────┐
                   │             │
                 通过           失败
                   │             │
                   ▼             ▼
              返回SQL     ┌──────────────────┐
                          │  第3次尝试...      │
                          └────────┬─────────┘
                                   │
                            ┌──────┴──────┐
                            │             │
                          通过           失败
                            │             │
                            ▼             ▼
                       返回SQL      报错退出
```

## 典型应用场景

### 场景1：OFFSET语法错误（本次修复的问题）

**第1次尝试：**
```sql
SELECT t.user_name AS poolName
FROM sys_user t
WHERE 1=0
ORDER BY t.user_name OFFSET ''
```

**错误反馈：**
```
错误信息：You have an error in your SQL syntax... near 'OFFSET ''' at line 4
失败的SQL：
SELECT t.user_name AS poolName
FROM sys_user t
WHERE 1=0
ORDER BY t.user_name OFFSET ''
请仔细检查上述SQL，对照附录B的字段白名单，修正所有错误后重新输出。
```

**第2次尝试（AI修正后）：**
```sql
SELECT t.user_name AS poolName
FROM sys_user t
WHERE 1=0
ORDER BY t.user_name
```

### 场景2：字段不存在

**第1次尝试：**
```sql
SELECT t.cw_status AS status
FROM lc_nrfb t
WHERE t.del_flag = '0'
```

**错误反馈：**
```
错误信息：物理列校验失败：表 lc_nrfb 不存在以下列：cw_status。该表可用列：id, nrfb_no, audit_status, del_flag...
失败的SQL：
SELECT t.cw_status AS status
FROM lc_nrfb t
WHERE t.del_flag = '0'
请仔细检查上述SQL，对照附录B的字段白名单，修正所有错误后重新输出。
```

**第2次尝试（AI修正后）：**
```sql
SELECT '' AS status
FROM lc_nrfb t
WHERE t.del_flag = '0'
```

### 场景3：为列表查询错误生成SQL

**第1次尝试：**
```sql
SELECT t.id, t.name, t.create_time
FROM sys_user t
WHERE t.del_flag = '0'
LIMIT 10 OFFSET 0
```

**错误反馈：**
```
错误信息：安全规则拦截：包含禁止使用的敏感词 [limit]
失败的SQL：
SELECT t.id, t.name, t.create_time
FROM sys_user t
WHERE t.del_flag = '0'
LIMIT 10 OFFSET 0
请仔细检查上述SQL，对照附录B的字段白名单，修正所有错误后重新输出。
```

**第2次尝试（AI应该意识到这是列表查询，不应该生成）：**
- 如果W1没有规划stats/chart服务，这步根本不会执行
- 如果AI误判，会在多次重试后最终失败并报错

## 优势分析

### 1. 提高成功率
- AI可以看到具体的错误SQL，能更准确定位问题
- 明确的错误信息 + 失败SQL = 更精准的修正

### 2. 减少无效重试
- 原有机制：AI只知道"有错误"，但不知道错在哪
- 新机制：AI知道具体哪条SQL、什么错误，可以针对性修正

### 3. 改善用户体验
- 前端实时显示"正在自动修正（第X次尝试）..."
- 用户能看到系统在努力解决问题，而不是直接报错

### 4. 便于调试
- 日志中记录了每次重试的错误信息
- 可以追踪AI的修正过程

## 注意事项

### 1. 重试次数限制
- 默认最多3次重试（由 `LowcodeAgentRetryPolicy` 控制）
- 超过重试次数后会报错退出，避免无限循环

### 2. System Prompt的重要性
- 强化了"对照附录B字段白名单"的要求
- 明确禁止臆造不存在的列

### 3. 与Java层防御配合
- Java代码已增加OFFSET清理逻辑（`LowcodeSqlHelper.prepareExplainSql`）
- Prompt层增加CRITICAL警告
- 自纠错机制作为最后一道防线

### 4. 不适用于所有错误
- 如果W1规划错误（如为列表页面规划了api_list_*服务），自纠错无法解决
- 需要从根本上优化W1的判定逻辑

## 测试建议

### 单元测试
1. 模拟OFFSET语法错误，验证AI能否修正
2. 模拟字段不存在错误，验证AI能否用 `'' AS 列名` 替代
3. 模拟LIMIT/OFFSET分页语法，验证AI能否移除

### 集成测试
1. 创建包含统计指标卡的页面，执行一键编写
2. 创建包含图表的页面，执行一键编写
3. 创建混合页面（列表+统计+图表），执行一键编写
4. 检查后端日志，确认重试过程和修正结果

### 边界测试
1. 连续3次修正失败，验证是否正确报错
2. 验证前端SSE消息是否正确显示修正进度
3. 验证日志是否完整记录每次重试的错误信息

## 相关文件

- **核心代码**：`huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/LowcodeWriteSqlStepService.java`
- **SQL校验**：`huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/service/lowcode/helper/LowcodeSqlHelper.java`
- **Prompt定义**：`doc/sql/agent_write/insert_prompts_agent_write.sql`
- **相关修复**：`sql/fix_w2_offset_syntax.sql`

## 总结

本次增强通过**错误信息 + 失败SQL**的双重反馈机制，显著提升了W2步骤的自纠错能力。结合之前的Java层防御和Prompt约束，形成了三层防护体系：

1. **预防层**：Prompt中的CRITICAL警告，防止AI生成错误SQL
2. **防御层**：Java代码清理非法语法（如OFFSET）
3. **纠错层**：自纠错机制，让AI有机会修正错误

这种多层防护策略可以最大程度降低SQL生成失败的概率，提升一键编写功能的稳定性和用户体验。
