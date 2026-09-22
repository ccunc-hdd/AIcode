-- =============================================================================
-- 工作门户 / 工作台「AI 自动配置」一键种子脚本（可重复执行）
-- =============================================================================
-- 覆盖场景与前端常量对应关系：
--   1) 角色工作门户  ai_prompt.id = 352010000000000001
--      前端：huidiandian-ui/src/views/pc/system/role/workPortal.vue
--            ROLE_WORK_PORTAL_AUTO_CONFIG_PROMPT_ID
--   2) 通用工作门户  ai_prompt.id = 352010000000000002
--      前端：huidiandian-ui/src/views/pc/lowCode/workPortal/index.vue
--            WORK_PORTAL_AUTO_CONFIG_PROMPT_ID
--   3) 通用工作台    ai_prompt.id = 352010000000000003
--      前端：huidiandian-ui/src/views/pc/lowCode/workbench/index.vue
--            WORKBENCH_AUTO_CONFIG_PROMPT_ID
--
-- 依赖说明：
--   - 本脚本写入：字典类型 ai_prompt_tag + 本功能新增的 8 条字典数据 + 3 条提示词
--   - {web_info} 等更早的通用标签若环境已有则保留，本脚本不覆盖
--
-- 历史拆分文件（内容已并入本脚本，请只执行本文件）：
--   doc/sql/role_work_portal_auto_config_prompt.sql
--   doc/sql/work_portal_workbench_auto_config_prompt.sql
-- =============================================================================

-- #############################################################################
-- A. 数据字典：类型 + 占位符标签（sys_dict_type / sys_dict_data）
-- #############################################################################

-- A0. 字典类型「AI提示词标识」
INSERT INTO sys_dict_type (id, dict_name, dict_type, status, create_by, create_time, remark)
SELECT 111, 'AI提示词标识', 'ai_prompt_tag', '0', 'admin', NOW(), 'AI助手提示词占位符标识'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_type WHERE dict_type = 'ai_prompt_tag'
);

-- 统一 upsert：按 dict_value 判断是否已存在；存在则刷新标签/排序/状态
-- A1. 当前角色名称（角色门户 / 角色智配共用）
INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638464, 90, '当前角色名称', '{current_role_name}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '注入当前角色（名称+权限字符+职责备注），占位符 {current_role_name}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value IN ('{current_role_name}', 'current_role_name')
);
UPDATE sys_dict_data
SET dict_value = '{current_role_name}',
    dict_label = '当前角色名称',
    dict_sort = 90,
    list_class = 'primary',
    status = '0',
    remark = '注入当前角色（名称+权限字符+职责备注），占位符 {current_role_name}',
    update_by = 'admin',
    update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value IN ('{current_role_name}', 'current_role_name');

-- A2. 角色工作门户
INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638465, 91, '角色门户候选菜单', '{role_portal_menus}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '角色工作门户自动配置：按角色权限注入可选菜单页，占位符 {role_portal_menus}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_menus}'
);
UPDATE sys_dict_data
SET dict_label = '角色门户候选菜单', dict_sort = 91, list_class = 'primary', status = '0',
    remark = '角色工作门户自动配置：按角色权限注入可选菜单页，占位符 {role_portal_menus}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_menus}';

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638466, 92, '角色门户候选模块', '{role_portal_models}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '角色工作门户自动配置：按角色权限注入可选业务模块，占位符 {role_portal_models}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_models}'
);
UPDATE sys_dict_data
SET dict_label = '角色门户候选模块', dict_sort = 92, list_class = 'primary', status = '0',
    remark = '角色工作门户自动配置：按角色权限注入可选业务模块，占位符 {role_portal_models}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_models}';

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638467, 93, '角色门户候选字段', '{role_portal_model_fields}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '角色工作门户自动配置：注入候选模块的分类/数量统计字段，占位符 {role_portal_model_fields}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_model_fields}'
);
UPDATE sys_dict_data
SET dict_label = '角色门户候选字段', dict_sort = 93, list_class = 'primary', status = '0',
    remark = '角色工作门户自动配置：注入候选模块的分类/数量统计字段，占位符 {role_portal_model_fields}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_model_fields}';

-- A3. 通用工作门户 / 通用工作台
INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638468, 94, '低代码候选业务模块', '{lc_candidate_models}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '通用工作门户/工作台自动配置：注入可选业务模块，占位符 {lc_candidate_models}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{lc_candidate_models}'
);
UPDATE sys_dict_data
SET dict_label = '低代码候选业务模块', dict_sort = 94, list_class = 'primary', status = '0',
    remark = '通用工作门户/工作台自动配置：注入可选业务模块，占位符 {lc_candidate_models}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{lc_candidate_models}';

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638469, 95, '低代码关联子模块', '{lc_related_models}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '自动配置：按 moduleId 注入主模块关联子模块，占位符 {lc_related_models}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{lc_related_models}'
);
UPDATE sys_dict_data
SET dict_label = '低代码关联子模块', dict_sort = 95, list_class = 'primary', status = '0',
    remark = '自动配置：按 moduleId 注入主模块关联子模块，占位符 {lc_related_models}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{lc_related_models}';

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638470, 96, '低代码模块查询字段', '{lc_model_select_fields}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '自动配置：按 moduleId 注入可用于查询条件的选择类字段，占位符 {lc_model_select_fields}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{lc_model_select_fields}'
);
UPDATE sys_dict_data
SET dict_label = '低代码模块查询字段', dict_sort = 96, list_class = 'primary', status = '0',
    remark = '自动配置：按 moduleId 注入可用于查询条件的选择类字段，占位符 {lc_model_select_fields}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{lc_model_select_fields}';

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638471, 97, '工作台候选页面', '{wp_workbench_pages}', 'ai_prompt_tag', '', 'primary', 'N', '0', 'admin', NOW(), '通用工作门户自动配置：注入工作台页面，占位符 {wp_workbench_pages}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{wp_workbench_pages}'
);
UPDATE sys_dict_data
SET dict_label = '工作台候选页面', dict_sort = 97, list_class = 'primary', status = '0',
    remark = '通用工作门户自动配置：注入工作台页面，占位符 {wp_workbench_pages}',
    update_by = 'admin', update_time = NOW()
WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{wp_workbench_pages}';

-- #############################################################################
-- B. 提示词正文（ai_prompt）
-- #############################################################################

-- -----------------------------------------------------------------------------
-- B1. 角色工作门户自动配置（id = 352010000000000001）
-- -----------------------------------------------------------------------------
INSERT INTO ai_prompt (id, title, category, output_type, description, content, status, remark, del_flag, prompt_mode)
SELECT 352010000000000001,
       '角色工作门户自动配置',
       'general',
       '0',
       '根据角色职责推荐快捷菜单、主要模块与统计分析项',
       '1、背景情况。
{web_info}需要为角色配置通用工作门户。当前角色信息如下：
{current_role_name}。

2、候选范围（必须从下列真实 id 中选择，禁止编造）。
2.1 可选快捷菜单页（仅菜单页，不含目录/按钮）：
{role_portal_menus}

2.2 可选主要业务模块：
{role_portal_models}

2.3 可选统计分析字段：
{role_portal_model_fields}

3、推荐原则。
（1）结合角色名称、权限字符与职责，优先推荐与其日常工作最相关的菜单与模块。
（2）快捷菜单数量必须是 3、4、6、8、9 之一；主要模块数量必须是 1~3 个。
（3）统计分析项建议 2~6 个：category 对应分类统计字段，number 对应数量统计字段；modelId、columnName 必须来自候选列表。
（4）name 建议为「模块名+字段名」，remark 建议为「模块名+统计方式+字段名」。

4、具体提问。
请为 {web_info} 的上述角色推荐工作门户配置（快捷菜单、主要模块、统计分析项）。

5、格式要求。
仅返回标准 JSON 对象，不要任何描述性文字、Markdown 代码块或解释。
所有 id（quickMenuIds、mainModelIds、stats.modelId）必须写成 JSON 字符串（加双引号），禁止写成数字，以免精度丢失。
示例：
{"quickMenuIds":["菜单id"],"mainModelIds":["模块id"],"stats":[{"modelId":"模块id","statType":"category或number","columnName":"字段名","name":"名称","remark":"备注"}]}',
       '0',
       '角色工作门户配置页「自动配置」使用',
       '0',
       '0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM ai_prompt WHERE id = 352010000000000001
);

UPDATE ai_prompt
SET title = '角色工作门户自动配置',
    description = '根据角色职责推荐快捷菜单、主要模块与统计分析项',
    content = '1、背景情况。
{web_info}需要为角色配置通用工作门户。当前角色信息如下：
{current_role_name}。

2、候选范围（必须从下列真实 id 中选择，禁止编造）。
2.1 可选快捷菜单页（仅菜单页，不含目录/按钮）：
{role_portal_menus}

2.2 可选主要业务模块：
{role_portal_models}

2.3 可选统计分析字段：
{role_portal_model_fields}

3、推荐原则。
（1）结合角色名称、权限字符与职责，优先推荐与其日常工作最相关的菜单与模块。
（2）快捷菜单数量必须是 3、4、6、8、9 之一；主要模块数量必须是 1~3 个。
（3）统计分析项建议 2~6 个：category 对应分类统计字段，number 对应数量统计字段；modelId、columnName 必须来自候选列表。
（4）name 建议为「模块名+字段名」，remark 建议为「模块名+统计方式+字段名」。

4、具体提问。
请为 {web_info} 的上述角色推荐工作门户配置（快捷菜单、主要模块、统计分析项）。

5、格式要求。
仅返回标准 JSON 对象，不要任何描述性文字、Markdown 代码块或解释。
所有 id（quickMenuIds、mainModelIds、stats.modelId）必须写成 JSON 字符串（加双引号），禁止写成数字，以免精度丢失。
示例：
{"quickMenuIds":["菜单id"],"mainModelIds":["模块id"],"stats":[{"modelId":"模块id","statType":"category或number","columnName":"字段名","name":"名称","remark":"备注"}]}',
    remark = '角色工作门户配置页「自动配置」使用',
    status = '0',
    del_flag = '0',
    prompt_mode = '0'
WHERE id = 352010000000000001;

-- -----------------------------------------------------------------------------
-- B2. 通用工作门户自动配置（id = 352010000000000002）
-- -----------------------------------------------------------------------------
INSERT INTO ai_prompt (id, title, category, output_type, description, content, status, remark, del_flag, prompt_mode)
SELECT 352010000000000002,
       '通用工作门户自动配置',
       'general',
       '0',
       '根据业务模块推荐工作门户主模块与业务阶段配置',
       '1、背景情况。
{web_info}需要配置通用工作门户。

2、候选业务模块（必须从下列真实 id 中选择，禁止编造）：
{lc_candidate_models}

3、若请求已带主模块，其关联子模块与可选查询字段如下（可能为空）：
关联子模块：
{lc_related_models}
主模块可选查询字段（拼写 mainQueryCondition 时使用 t.字段名）：
{lc_model_select_fields}

4、可选工作台页面：
{wp_workbench_pages}

5、推荐原则。
（1）选择与门户主题最相关的主模块；可同时推荐 portalName、remark。
（2）若第 3 节关联子模块显示「未指定主模块」，本轮优先只确定 mainModelId（名称/备注可一并给出），bizStages 可先返回空数组，系统会带上主模块二次提问补全。
（3）若第 3 节已有关联子模块与查询字段，请完整输出 2~4 个业务阶段。
（4）mainQueryCondition 须为合法 SQL 条件片段，使用 t.字段名，字段尽量来自候选查询字段；无合适条件可返回空字符串。
（5）showMainPagination、showMainQuery 仅为 "0" 或 "1"；subLinkType 仅为 "0" 或 "1"。
（6）subModelIds 必须来自第 3 节关联子模块；otherModelIds 必须来自第 2 节候选业务模块（排除主模块与已选 subModelIds），有候选时每个阶段建议返回 1~2 个，禁止一律空数组。
（7）workbenchPageId 必须来自第 4 节工作台页面；有候选时每个阶段应尽量填写，禁止在有候选时一律返回 null。

6、格式要求。
仅返回标准 JSON 对象，不要 Markdown 或解释。所有 id 必须写成 JSON 字符串（加双引号）。
示例：
{"portalName":"门户名称","remark":"备注","mainModelId":"模块id","bizStages":[{"stageName":"阶段名","mainQueryCondition":"t.status = ''0''","showMainPagination":"1","showMainQuery":"1","subModelIds":["子模块id"],"subLinkType":"0","otherModelIds":["其他模块id"],"workbenchPageId":"工作台页面id","orderNum":0}]}',
       '0',
       '通用工作门户配置「自动配置」使用',
       '0',
       '0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM ai_prompt WHERE id = 352010000000000002
);

UPDATE ai_prompt
SET title = '通用工作门户自动配置',
    description = '根据业务模块推荐工作门户主模块与业务阶段配置',
    content = '1、背景情况。
{web_info}需要配置通用工作门户。

2、候选业务模块（必须从下列真实 id 中选择，禁止编造）：
{lc_candidate_models}

3、若请求已带主模块，其关联子模块与可选查询字段如下（可能为空）：
关联子模块：
{lc_related_models}
主模块可选查询字段（拼写 mainQueryCondition 时使用 t.字段名）：
{lc_model_select_fields}

4、可选工作台页面：
{wp_workbench_pages}

5、推荐原则。
（1）选择与门户主题最相关的主模块；可同时推荐 portalName、remark。
（2）若第 3 节关联子模块显示「未指定主模块」，本轮优先只确定 mainModelId（名称/备注可一并给出），bizStages 可先返回空数组，系统会带上主模块二次提问补全。
（3）若第 3 节已有关联子模块与查询字段，请完整输出 2~4 个业务阶段。
（4）mainQueryCondition 须为合法 SQL 条件片段，使用 t.字段名，字段尽量来自候选查询字段；无合适条件可返回空字符串。
（5）showMainPagination、showMainQuery 仅为 "0" 或 "1"；subLinkType 仅为 "0" 或 "1"。
（6）subModelIds 必须来自第 3 节关联子模块；otherModelIds 必须来自第 2 节候选业务模块（排除主模块与已选 subModelIds），有候选时每个阶段建议返回 1~2 个，禁止一律空数组。
（7）workbenchPageId 必须来自第 4 节工作台页面；有候选时每个阶段应尽量填写，禁止在有候选时一律返回 null。

6、格式要求。
仅返回标准 JSON 对象，不要 Markdown 或解释。所有 id 必须写成 JSON 字符串（加双引号）。
示例：
{"portalName":"门户名称","remark":"备注","mainModelId":"模块id","bizStages":[{"stageName":"阶段名","mainQueryCondition":"t.status = ''0''","showMainPagination":"1","showMainQuery":"1","subModelIds":["子模块id"],"subLinkType":"0","otherModelIds":["其他模块id"],"workbenchPageId":"工作台页面id","orderNum":0}]}',
    remark = '通用工作门户配置「自动配置」使用',
    status = '0',
    del_flag = '0',
    prompt_mode = '0'
WHERE id = 352010000000000002;

-- -----------------------------------------------------------------------------
-- B3. 通用工作台自动配置（id = 352010000000000003）
-- -----------------------------------------------------------------------------
INSERT INTO ai_prompt (id, title, category, output_type, description, content, status, remark, del_flag, prompt_mode)
SELECT 352010000000000003,
       '通用工作台自动配置',
       'general',
       '0',
       '根据业务模块推荐工作台主模块、左右列表与分类配置',
       '1、背景情况。
{web_info}需要配置通用工作台。

2、候选业务模块（必须从下列真实 id 中选择，禁止编造）：
{lc_candidate_models}

3、若请求已带主模块，其关联子/孙模块如下（可能为空，左右列表与分类子模块须从此选择）：
{lc_related_models}

4、推荐原则。
（1）选择与工作台主题最相关的主模块；可推荐 workbenchName、remark。
（2）若第 3 节关联子模块显示「未指定主模块」，本轮优先只确定 mainModelId（名称/备注/layoutStyle 可一并给出），leftModelId/categories 可为 null/[]，系统会带上主模块二次提问补全。
（3）若第 3 节已有关联子模块，请完整输出 layoutStyle、左右列表与分类。
（4）layoutStyle 只能是 top_left、top_top、left、top 之一。
（5）leftModelId 必须选自第 3 节「与主模块关联的子模块」。
（6）rightModelId 必须选自第 3 节中「该 leftModelId 的右侧候选」；有候选时禁止返回 null，且禁止选用其他左侧模块的兄弟模块；无候选才可为 null。
（7）categoryEnabled 为 "0" 或 "1"；启用时 categories 建议 1~4 个，且每个分类的 subModelIds 必须非空（至少 1 个），必须选自「与主模块关联的子模块」（与 leftModelId 同源），各分类互不重复，禁止使用右侧孙模块、禁止空数组。

5、格式要求。
仅返回标准 JSON 对象，不要 Markdown 或解释。所有 id 必须写成 JSON 字符串（加双引号）。
示例：
{"workbenchName":"工作台名称","remark":"备注","mainModelId":"模块id","layoutStyle":"top_left","categoryEnabled":"0","leftModelId":"子模块id","rightModelId":"孙模块id","categories":[{"categoryName":"分类名","orderNum":0,"subModelIds":["子模块id"]}]}',
       '0',
       '通用工作台配置「自动配置」使用',
       '0',
       '0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM ai_prompt WHERE id = 352010000000000003
);

UPDATE ai_prompt
SET title = '通用工作台自动配置',
    description = '根据业务模块推荐工作台主模块、左右列表与分类配置',
    content = '1、背景情况。
{web_info}需要配置通用工作台。

2、候选业务模块（必须从下列真实 id 中选择，禁止编造）：
{lc_candidate_models}

3、若请求已带主模块，其关联子/孙模块如下（可能为空，左右列表与分类子模块须从此选择）：
{lc_related_models}

4、推荐原则。
（1）选择与工作台主题最相关的主模块；可推荐 workbenchName、remark。
（2）若第 3 节关联子模块显示「未指定主模块」，本轮优先只确定 mainModelId（名称/备注/layoutStyle 可一并给出），leftModelId/categories 可为 null/[]，系统会带上主模块二次提问补全。
（3）若第 3 节已有关联子模块，请完整输出 layoutStyle、左右列表与分类。
（4）layoutStyle 只能是 top_left、top_top、left、top 之一。
（5）leftModelId 必须选自第 3 节「与主模块关联的子模块」。
（6）rightModelId 必须选自第 3 节中「该 leftModelId 的右侧候选」；有候选时禁止返回 null，且禁止选用其他左侧模块的兄弟模块；无候选才可为 null。
（7）categoryEnabled 为 "0" 或 "1"；启用时 categories 建议 1~4 个，且每个分类的 subModelIds 必须非空（至少 1 个），必须选自「与主模块关联的子模块」（与 leftModelId 同源），各分类互不重复，禁止使用右侧孙模块、禁止空数组。

5、格式要求。
仅返回标准 JSON 对象，不要 Markdown 或解释。所有 id 必须写成 JSON 字符串（加双引号）。
示例：
{"workbenchName":"工作台名称","remark":"备注","mainModelId":"模块id","layoutStyle":"top_left","categoryEnabled":"0","leftModelId":"子模块id","rightModelId":"孙模块id","categories":[{"categoryName":"分类名","orderNum":0,"subModelIds":["子模块id"]}]}',
    remark = '通用工作台配置「自动配置」使用',
    status = '0',
    del_flag = '0',
    prompt_mode = '0'
WHERE id = 352010000000000003;

-- #############################################################################
-- C. 执行结果核对（应各返回 1 / 8 / 3 行）
-- #############################################################################
SELECT dict_type, dict_name, status FROM sys_dict_type WHERE dict_type = 'ai_prompt_tag';

SELECT id, dict_sort, dict_label, dict_value, status
FROM sys_dict_data
WHERE dict_type = 'ai_prompt_tag'
  AND dict_value IN (
    '{current_role_name}',
    '{role_portal_menus}',
    '{role_portal_models}',
    '{role_portal_model_fields}',
    '{lc_candidate_models}',
    '{lc_related_models}',
    '{lc_model_select_fields}',
    '{wp_workbench_pages}'
  )
ORDER BY dict_sort;

SELECT id, title, status, del_flag
FROM ai_prompt
WHERE id IN (352010000000000001, 352010000000000002, 352010000000000003)
ORDER BY id;

