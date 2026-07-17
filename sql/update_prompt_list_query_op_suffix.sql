-- 内置 list 查询条件传参约定（col_ne/col_gt/col_gte/...）同步到一键编写 W1/W3 提示词
-- 源文件：doc/agent/write/prompt_write_w1_plan.text、prompt_write_w3_vue.text
-- 页面优化 classpath：prompts/optimize/data-sources.txt、system-prompt.txt（部署资源即可，无需本 SQL）
-- 智能编写/推荐数据服务：前端 DataServiceDialog / SmartWriteDataServiceDialog 已在生成提示词时追加边界说明

-- W1：在 defaultQueryParams 规划句后追加传参约定
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- 仅需固定默认过滤（如子表按主表 ID）时，在 `lc-list` 的 `defaultQueryParams` 中规划，不要规划独立查询区。',
  CONCAT(
    '- 仅需固定默认过滤（如子表按主表 ID）时，在 `lc-list` 的 `defaultQueryParams` 中规划，不要规划独立查询区。',
    CHAR(10),
    '- **内置 list 查询条件传参约定（CRITICAL）**：单表固定过滤优先 `defaultQueryParams` / `GET /lowCode/data/{table}/list`，用「物理列名+后缀」，**禁止**仅为这些条件新建自定义 SQL：',
    CHAR(10), '  - `col`：等值（远程选择类）或 `LIKE`（文本类）',
    CHAR(10), '  - `col_ne`：`<>`（值为数组时 `NOT IN`）',
    CHAR(10), '  - `col_gt` / `col_gte`（或 `col_start`）：`>` / `>=`',
    CHAR(10), '  - `col_lt` / `col_lte`（或 `col_end`）：`<` / `<=`',
    CHAR(10), '  - 示例：`defaultQueryParams: { "status_ne": "0", "score_gte": 60 }`；空字符串不参与过滤；键必须是模型物理列名。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000020
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%内置 list 查询条件传参约定%';

-- W3：在 default-query-params 正确做法后追加传参约定
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- 需要固定默认过滤：传 `:default-query-params="{ status: ''1'' }"` 或 W1 规划的 `defaultQueryParams`。',
  CONCAT(
    '- 需要固定默认过滤：传 `:default-query-params="{ status: ''1'' }"` 或 W1 规划的 `defaultQueryParams`。',
    CHAR(10),
    '- **内置 list 查询条件传参约定（CRITICAL）**：`default-query-params` / `GET /lowCode/data/{table}/list` 的 Query 支持「物理列名+后缀」，单表比较过滤优先用此约定，禁止为此新建自定义 SQL：',
    CHAR(10), '  - `col`：等值（远程选择类）或 `LIKE`（文本类）',
    CHAR(10), '  - `col_ne`：`<>`（数组 → `NOT IN`）',
    CHAR(10), '  - `col_gt` / `col_gte`（或 `col_start`）：`>` / `>=`',
    CHAR(10), '  - `col_lt` / `col_lte`（或 `col_end`）：`<` / `<=`',
    CHAR(10), '  - 示例：`:default-query-params="{ status_ne: ''0'', score_gte: 60, create_time_end: ''2026-12-31'' }"`'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000022
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%内置 list 查询条件传参约定%';

-- W2：自检清单追加「禁止为单表比较过滤写自定义 SQL」
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- [ ] 未编写列表分页查询 SQL（列表由 LcList 内置接口处理）。',
  CONCAT(
    '- [ ] 未编写列表分页查询 SQL（列表由 LcList 内置接口处理）。',
    CHAR(10),
    '- [ ] 未为单表等值/不等于/大于小于/区间过滤编写自定义 SQL（应使用 `defaultQueryParams` 或 `/lowCode/data/{table}/list` 的 `col_ne`/`col_gt`/`col_gte|col_start`/`col_lt`/`col_lte|col_end` 传参约定）。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000021
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%单表等值/不等于/大于小于/区间过滤%';
