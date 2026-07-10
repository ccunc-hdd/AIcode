-- 一键编写：禁止 lc-list 外部重复查询体（需同步执行以更新 DB 中的 W1/W3 提示词）
-- 源文件：doc/agent/write/prompt_write_w1_plan.text、prompt_write_w3_vue.text
-- 若提示词由 insert_prompts_agent_write.sql 全量维护，请重新生成并执行该脚本。

-- W1：在「lc-list 与 lc-stats/native 判断边界」后追加列表查询内置规则（节选，完整内容见源文件）
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- 判断口诀：**能增删改查的行数据 → lc-list；只看不操作的聚合数字 → lc-stats 或 native**',
  CONCAT(
    '- 判断口诀：**能增删改查的行数据 → lc-list；只看不操作的聚合数字 → lc-stats 或 native**',
    CHAR(10), CHAR(10),
    '**⚠️ CRITICAL — 列表查询区由 lc-list 内置（禁止重复规划）**：',
    CHAR(10), '- 设计说明中的「筛选」「搜索」「查询条件」「按状态/日期过滤」等需求，**一律由 `lc-list` 内置查询面板承载**（根据模型 `isQuery` 字段自动渲染），**禁止**再规划 `native` 搜索栏。',
    CHAR(10), '- 仅当页面**完全没有** `lc-list`、且需要跨组件的全局过滤时，才可规划 `native` 自定义搜索栏。',
    CHAR(10), '- 仅需固定默认过滤（如子表按主表 ID）时，在 `lc-list` 的 `defaultQueryParams` 中规划，不要规划独立查询区。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000020
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%列表查询区由 lc-list 内置%';

-- W3：限定搜索过滤栏仅适用于无 lc-list 场景
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- **⚠️ 搜索过滤栏（Search Bar）自适应**：',
  '- **⚠️ 搜索过滤栏（Search Bar）自适应**（**仅适用于页面无 `<lc-list>` 的场景**；含 `lc-list` 时查询区由其内置，本节不适用）：'
),
`update_time` = NOW()
WHERE `id` = 320000000000000022
  AND `category` = 'agent_write'
  AND `content` LIKE '%搜索过滤栏（Search Bar）自适应**：%'
  AND `content` NOT LIKE '%仅适用于页面无 `<lc-list>`%';
