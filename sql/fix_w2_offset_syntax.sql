-- 修复一键编写W2步骤的SQL生成问题
-- 问题：AI生成的统计/图表SQL包含非法的 OFFSET '' 语法
-- 根本原因：
-- 1. AI可能误解任务，为列表查询生成了SQL（应该由LcList内置接口处理）
-- 2. AI使用了错误的分页语法 OFFSET ''
-- 3. Java代码在EXPLAIN前未清理OFFSET关键字
-- 解决方案：
-- 1. 在LowcodeSqlHelper.prepareExplainSql中添加OFFSET清理逻辑（Java代码已修复）
-- 2. 在Prompt中明确禁止使用LIMIT/OFFSET分页语法
-- 3. 在Prompt中强化禁止为列表查询生成SQL的警告

-- 更新W2 Prompt内容，增加更强的约束说明
UPDATE `ai_prompt` 
SET `content` = REPLACE(
    `content`,
    '## 0. 成功标准\n- 仅为 W1 规划的 `api_stats_*` / `api_chart_*` 服务编写 SQL。\n- 所有列名来自附录 B，禁止捏造字段。',
    '## 0. 成功标准\n- 仅为 W1 规划的 `api_stats_*` / `api_chart_*` 服务编写 SQL。\n- **⚠️ CRITICAL：绝对禁止为 api_list_* 或任何列表分页查询编写 SQL**。列表由 LcList 组件内置接口处理。\n- 所有列名来自附录 B，禁止捏造字段。'
)
WHERE `id` = 320000000000000021 
  AND `category` = 'agent_write';

-- 再次更新，增加禁止LIMIT/OFFSET的说明
UPDATE `ai_prompt` 
SET `content` = REPLACE(
    `content`,
    '- 逻辑删除表加 `t.del_flag = ''''0''''`。\n\n## 3. 输出格式',
    '- 逻辑删除表加 `t.del_flag = ''''0''''`。\n- **⚠️ CRITICAL：禁止使用 LIMIT / OFFSET 等分页语法**。统计/图表 SQL 必须返回完整结果集，由前端组件自行处理展示。\n\n## 3. 输出格式'
)
WHERE `id` = 320000000000000021 
  AND `category` = 'agent_write';

-- 验证更新结果
SELECT `id`, `title`, LEFT(`content`, 800) AS content_preview
FROM `ai_prompt`
WHERE `id` = 320000000000000021;
