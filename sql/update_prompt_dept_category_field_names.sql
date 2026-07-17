-- 一键编写：部门/分类树强制 JOIN + 查询条件只用白名单英文字段名
-- 源：doc/agent/write/prompt_write_w1_plan.text、prompt_write_w2_sql.text、prompt_write_w3_vue.text
-- W1=320000000000000020  W2=320000000000000021  W3=320000000000000022

-- W1：追加部门/级联关联与字段英文名红线摘要
UPDATE `ai_prompt`
SET `content` = CONCAT(
  `content`,
  CHAR(10), CHAR(10),
  '### 5.3 部门/级联/下拉/单选关联与字段英文名（CRITICAL）', CHAR(10),
  '1. 部门字段必须关联查询 sys_dept 取 dept_name；禁止业务表臆造 dept_name。', CHAR(10),
  '2. 级联/下拉/单选字段必须关联查询 sys_category_tree 取 node_name；category_type={表英文名}_{字段英文名}。', CHAR(10),
  '3. 所有查询条件键必须逐字使用附录 B 提供的字段英文名，禁止意译/拼音/想象生成英文名。'
),
`update_time` = NOW()
WHERE `id` = 320000000000000020
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%5.3 部门/级联/下拉/单选关联与字段英文名%';

-- W2：追加部门 JOIN 与条件英文字段名
UPDATE `ai_prompt`
SET `content` = CONCAT(
  `content`,
  CHAR(10), CHAR(10),
  '### 3.8 部门与分类树 JOIN + 查询条件英文字段名（CRITICAL）', CHAR(10),
  '1. 部门字段：LEFT JOIN sys_dept d ON d.dept_id = t.{附录B英文名}，SELECT d.dept_name；禁止 SELECT t.dept_name。', CHAR(10),
  '2. 级联/下拉/单选：LEFT JOIN sys_category_tree，ON node_value+category_type，SELECT node_name。', CHAR(10),
  '3. WHERE/ON 业务列必须逐字来自附录 B 英文字段名，禁止想象生成。', CHAR(10),
  '4. 系统表 sys_dept/sys_category_tree/sys_user 允许 JOIN（名称回填例外）。'
),
`update_time` = NOW()
WHERE `id` = 320000000000000021
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%3.8 部门与分类树 JOIN%';

-- W3：查询条件键必须用物理列英文名
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- 示例：`:default-query-params="{ status_ne: ''0'', score_gte: 60, create_time_end: ''2026-12-31'' }"`',
  CONCAT(
    '- 示例：`:default-query-params="{ status_ne: ''0'', score_gte: 60, create_time_end: ''2026-12-31'' }"`',
    CHAR(10),
    '- **⚠️ 条件键必须是附录/W1 提供的物理列英文名原样**，禁止按中文意译或拼音想象生成键名（如白名单是 `dept_id` 时禁止写成 `deptName`/`bumen`）。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000022
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%条件键必须是附录/W1 提供的物理列英文名原样%';
