# 一键编写数据服务缺失问题修复方案

## 问题描述

使用"一键编写"功能生成 `doc/form.vue` 后,访问页面提示:
```
未找到编码为[api_list_db_pool]的数据服务配置
```

实际只导入了1-2个数据服务,其他6个服务(`api_list_db_pool`, `api_list_tenant`, `api_list_tenant_quota`, `api_list_ops_task`, `api_list_backup_record`, `api_stats_platform_overview`)没有写入数据库。

## 根本原因分析

### 1. 当前流程设计缺陷

**一键编写流水线:**
```
W1 (组件编排) → W2 (统计/图表SQL) → W3 (Vue生成) → Persist (持久化)
```

**关键代码位置:**
- `LowcodeWritePipeline.java` line 68-80
- `LowcodeWriteSqlStepService.java` line 57
- `LowcodeWritePlanStepService.java` line 103-110

### 2. W2步骤的限制

**当前System Prompt (line 57):**
```java
String systemPrompt = "你是 MySQL DBA。仅为 api_stats_* / api_chart_* 服务编写 SELECT 查询。"
        + "禁止编写列表分页 SQL。输出 <sql_block> 围栏。";
```

**问题:**
- W2 **只处理** `api_stats_*` 和 `api_chart_*` 类型的服务
- **明确禁止**编写列表分页SQL (`api_list_*`)
- 但 `doc/form.vue` 中大量使用了 `api_list_*` 服务

### 3. 数据流断裂

```javascript
// doc/form.vue 中引用的服务
service-code="api_list_db_pool"              // ❌ 不被W2处理
service-code="api_list_tenant"               // ❌ 不被W2处理
service-code="api_list_tenant_quota"         // ❌ 不被W2处理
service-code="api_list_ops_task"             // ❌ 不被W2处理
service-code="api_list_backup_record"        // ❌ 不被W2处理
service-code="api_stats_platform_overview"   // ✅ 被W2处理
```

**执行流程:**
1. W1 生成 `mapping_json.services[]` 包含所有6个服务
2. W2 判断 `needsStatsChartSql()` 返回 `true` (因为services非空)
3. W2 **只为** `api_stats_platform_overview` 生成SQL
4. DataServiceStep 只解析出1个数据服务
5. Persist 只保存1个服务到数据库
6. **结果**: 其他5个 `api_list_*` 服务丢失!

## 解决方案

### 方案1: 扩展W2支持所有服务类型(✅ 推荐)

**修改目标:** 让W2步骤能够处理所有类型的自定义SQL服务,包括:
- `api_stats_*` - 统计指标
- `api_chart_*` - 图表数据
- `api_list_*` - 列表查询(自定义SQL)

**需要修改的文件:**

#### 1.1 修改 `LowcodeWriteSqlStepService.java`

```java
// 当前代码 (line 57):
String systemPrompt = "你是 MySQL DBA。仅为 api_stats_* / api_chart_* 服务编写 SELECT 查询。"
        + "禁止编写列表分页 SQL。输出 <sql_block> 围栏。";

// 修改为:
String systemPrompt = "你是 MySQL DBA。为以下类型的服务编写 SELECT 查询："
        + "- api_stats_*：统计指标（单行聚合）"
        + "- api_chart_*：图表数据（分组序列）"
        + "- api_list_*：列表查询（支持分页、筛选、排序）"
        + "输出 <sql_block> 围栏。";
```

#### 1.2 修改 Prompt 模板

更新 `doc/sql/agent_write/insert_prompts_agent_write.sql` 中的 W2 Prompt:

```text
# 【一键编写 Agent 专用】
> 步骤 W2/3：为 `api_stats_*` / `api_chart_*` / `api_list_*` 编写 SQL。

## 0. 成功标准
- 为 W1 规划的所有自定义SQL服务编写 SQL。
- 服务类型识别：
  - `api_stats_*`：统计指标，通常返回单行聚合数据
  - `api_chart_*`：图表数据，通常返回多行序列数据(GROUP BY)
  - `api_list_*`：列表查询，支持分页、筛选、排序
- 所有列名来自附录 B，禁止捏造字段。

## 2. SQL 规范

### 2.1 api_stats_* (统计指标)
- 通常使用 COUNT/SUM/AVG 等聚合函数
- 返回单行数据
- 示例：
```sql
SELECT COUNT(*) AS totalCount, SUM(amount) AS totalAmount
FROM lc_xxx t
WHERE t.del_flag = '0';
```

### 2.2 api_chart_* (图表数据)
- 通常需要 GROUP BY 维度列
- 返回多行序列数据
- 示例：
```sql
SELECT DATE(t.create_time) AS statDate, COUNT(*) AS count
FROM lc_xxx t
WHERE t.del_flag = '0'
GROUP BY DATE(t.create_time)
ORDER BY statDate;
```

### 2.3 api_list_* (列表查询) ⭐ 新增
- 支持分页参数：`:page`, `:perPage`
- 支持动态筛选：WHERE 条件使用占位符
- 支持排序：ORDER BY 子句
- **必须包含** `t.del_flag = '0'` 过滤逻辑删除
- 示例：
```sql
SELECT t.id, t.name, t.status, t.create_time
FROM lc_xxx t
WHERE t.del_flag = '0'
  AND (:name IS NULL OR t.name LIKE CONCAT('%', :name, '%'))
  AND (:status IS NULL OR t.status = :status)
ORDER BY t.create_time DESC
LIMIT :_limit OFFSET :_offset;
```

## 3. 自检清单
- [ ] 每个 serviceCode 与 W1 `services[]` 一一对应
- [ ] api_list_* 服务已添加分页支持(LIMIT/OFFSET)
- [ ] api_list_* 服务已添加动态筛选条件
- [ ] 所有物理列名在附录 B 中存在
```

#### 1.3 修改 `LowcodeWritePlanStepService.java`

```java
// 当前代码 (line 103-110):
public boolean needsStatsChartSql(String w1Result) {
    JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
    if (mapping == null) {
        return false;
    }
    JSONArray services = mapping.getJSONArray("services");
    return services != null && !services.isEmpty();
}

// 建议重命名为:
public boolean needsCustomSqlServices(String w1Result) {
    JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
    if (mapping == null) {
        return false;
    }
    JSONArray services = mapping.getJSONArray("services");
    if (services == null || services.isEmpty()) {
        return false;
    }
    
    // 检查是否有需要自定义SQL的服务
    for (int i = 0; i < services.size(); i++) {
        JSONObject service = services.getJSONObject(i);
        String code = service.getString("code");
        if (code != null && (
            code.startsWith("api_stats_") || 
            code.startsWith("api_chart_") || 
            code.startsWith("api_list_")
        )) {
            return true;
        }
    }
    return false;
}
```

### 方案2: 为 api_list_* 创建独立步骤(备选)

如果不想修改W2的逻辑,可以创建一个新的步骤 W2.5 专门处理 `api_list_*` 服务。

**优点:**
- 职责分离更清晰
- 不影响现有的 stats/chart 逻辑

**缺点:**
- 增加复杂度
- 需要额外的AI调用

### 方案3: 手动补充缺失的服务(临时方案)

在低代码管理后台手动创建缺失的5个数据服务。

**不推荐原因:**
- 违背"一键编写"的自动化初衷
- 每次重新生成都会覆盖

## 实施步骤

### Step 1: 备份现有数据
```sql
-- 备份当前的 ai_prompt 表
CREATE TABLE ai_prompt_backup_20260617 AS SELECT * FROM ai_prompt;
```

### Step 2: 更新 W2 Prompt
执行更新脚本:
```bash
mysql -u root -p your_database < sql/update_w2_support_all_service_types.sql
```

### Step 3: 修改 Java 代码
按照上述方案修改相关文件。

### Step 4: 测试验证
1. 重新对 `doc/form.vue` 执行"一键编写"
2. 检查生成的数据服务数量是否为6个
3. 访问页面验证所有服务都能正常加载

### Step 5: 回归测试
测试其他使用 stats/chart 的页面,确保没有破坏现有功能。

## 风险评估

| 风险项 | 概率 | 影响 | 缓解措施 |
|--------|------|------|----------|
| 修改W2影响现有stats/chart功能 | 中 | 高 | 充分测试,保留备份 |
| AI生成的api_list_* SQL质量不佳 | 高 | 中 | 增加校验规则,提供示例 |
| 分页参数处理错误 | 中 | 中 | 参考现有列表服务的实现 |
| 性能问题(复杂列表SQL) | 低 | 中 | 限制JOIN数量,添加索引提示 |

## 长期优化建议

1. **服务类型自动识别**: 根据W1的component类型自动推断需要的服务类型
2. **SQL模板库**: 为常见场景(pre-built templates)提供SQL模板
3. **智能分页**: 根据数据量自动选择分页策略
4. **缓存策略**: 为 api_stats_* 和 api_chart_* 添加Redis缓存
5. **监控告警**: 检测数据服务缺失并自动告警

## 总结

**核心问题:** W2步骤的设计初衷只处理 stats/chart,但实际业务中大量使用 api_list_* 自定义列表服务,导致这部分服务在生成过程中被遗漏。

**推荐方案:** 扩展W2支持所有服务类型,一次性解决根本问题。

**预期效果:** 
- ✅ 所有自定义SQL服务都能正确生成并保存到数据库
- ✅ 保持"一键编写"的自动化特性
- ✅ 减少手动配置工作量
