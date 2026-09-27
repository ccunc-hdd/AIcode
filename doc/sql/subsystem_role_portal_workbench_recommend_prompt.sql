-- =============================================================================
-- 开发助手「推荐页面」子系统行：按业务角色同时推荐通用工作门户 + 工作台（基本信息）
-- =============================================================================
-- 前端：huidiandian-ui/src/views/pc/ai/assist/components/RecommendPage.vue
--   按钮「门户工作台」 prompt id = 352010000000000004
-- 仅推荐并写入：名称、说明(remark)、主模块(mainModelId)
-- 依赖占位符（PromptVarsUtil）：
--   {web_info} {web_requirement} {target_node} {target_node_summary}
--   {target_node_requirement_response} {target_node_modules_with_ids}
--   {target_node_modules_columns_columnNames} {wp_existing_workbench_names}
-- =============================================================================

-- A. 字典标签
INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638472, 98, '子系统模块含ID', '{target_node_modules_with_ids}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '子系统下模块列表含真实 id'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{target_node_modules_with_ids}'
);

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638474, 100, '已有工作台名称', '{wp_existing_workbench_names}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '已存在的通用工作台名称，供按名跳过'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{wp_existing_workbench_names}'
);

-- B. 子系统业务角色 → 工作门户 + 工作台（仅基本信息）
INSERT INTO ai_prompt (id, title, category, output_type, description, content, status, remark, del_flag, prompt_mode)
SELECT 352010000000000004,
       '子系统业务角色推荐工作门户与工作台',
       'general',
       '0',
       '根据系统/子系统需求与模块推理业务角色，并为每角色推荐门户与工作台基本信息（名称、说明、主模块）',
       '1、背景情况。
系统：{web_info}
系统需求说明：
{web_requirement}

当前子系统：{target_node}
子系统简介：{target_node_summary}
子系统需求说明：
{target_node_requirement_response}

2、本子系统可选业务模块（mainModelId 必须从下列真实 id 中选择，禁止编造）：
{target_node_modules_with_ids}

3、本子系统模块字段（辅助理解业务，勿输出字段明细到结果）：
{target_node_modules_columns_columnNames}

4、已存在的工作台名称（同名须避免；前端也会按名跳过）：
{wp_existing_workbench_names}

5、任务要求。
（1）根据上述需求与模块，推理当前子系统应有的主要业务角色（2~6 个，不要包含超级管理员类角色）。
（2）为每个业务角色同时推荐 1 个通用工作门户 + 1 个通用工作台。
（3）命名必须规范：门户名 =「{角色名}工作门户」；工作台名 =「{角色名}工作台」。
（4）每个门户/工作台只输出三项基本信息：名称、说明(remark)、主模块(mainModelId)。不要输出业务阶段、左右列表、分类等详细配置。
（5）mainModelId 必须来自第 2 节；同一角色的门户与工作台建议使用同一主模块。
（6）仅返回标准 JSON，不要 Markdown 或解释。所有 id 写成 JSON 字符串。

6、输出格式示例：
{"items":[{"roleName":"审核员","portal":{"portalName":"审核员工作门户","remark":"面向审核员的工作入口","mainModelId":"模块id"},"workbench":{"workbenchName":"审核员工作台","remark":"面向审核员的工作台","mainModelId":"模块id"}}]}',
       '0',
       '开发助手推荐页面-子系统门户工作台按钮',
       '0',
       '0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM ai_prompt WHERE id = 352010000000000004
);

UPDATE ai_prompt
SET title = '子系统业务角色推荐工作门户与工作台',
    description = '根据系统/子系统需求与模块推理业务角色，并为每角色推荐门户与工作台基本信息（名称、说明、主模块）',
    content = '1、背景情况。
系统：{web_info}
系统需求说明：
{web_requirement}

当前子系统：{target_node}
子系统简介：{target_node_summary}
子系统需求说明：
{target_node_requirement_response}

2、本子系统可选业务模块（mainModelId 必须从下列真实 id 中选择，禁止编造）：
{target_node_modules_with_ids}

3、本子系统模块字段（辅助理解业务，勿输出字段明细到结果）：
{target_node_modules_columns_columnNames}

4、已存在的工作台名称（同名须避免；前端也会按名跳过）：
{wp_existing_workbench_names}

5、任务要求。
（1）根据上述需求与模块，推理当前子系统应有的主要业务角色（2~6 个，不要包含超级管理员类角色）。
（2）为每个业务角色同时推荐 1 个通用工作门户 + 1 个通用工作台。
（3）命名必须规范：门户名 =「{角色名}工作门户」；工作台名 =「{角色名}工作台」。
（4）每个门户/工作台只输出三项基本信息：名称、说明(remark)、主模块(mainModelId)。不要输出业务阶段、左右列表、分类等详细配置。
（5）mainModelId 必须来自第 2 节；同一角色的门户与工作台建议使用同一主模块。
（6）仅返回标准 JSON，不要 Markdown 或解释。所有 id 写成 JSON 字符串。

6、输出格式示例：
{"items":[{"roleName":"审核员","portal":{"portalName":"审核员工作门户","remark":"面向审核员的工作入口","mainModelId":"模块id"},"workbench":{"workbenchName":"审核员工作台","remark":"面向审核员的工作台","mainModelId":"模块id"}}]}',
    remark = '开发助手推荐页面-子系统门户工作台按钮',
    status = '0',
    del_flag = '0',
    prompt_mode = '0'
WHERE id = 352010000000000004;
 