-- 角色工作门户自动配置：提示词占位符标签 + 提示词正文
-- 提示词 ID：352010000000000001（与前端 workPortal.vue 常量保持一致）
-- 脚本可重复执行

-- ========== 1. 占位符标签 ==========
INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638465, 91, '角色门户候选菜单', '{role_portal_menus}', 'ai_prompt_tag', '', '', 'N', '0', 'admin', NOW(), '角色工作门户自动配置：按角色权限注入可选菜单页，占位符 {role_portal_menus}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_menus}'
);

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638466, 92, '角色门户候选模块', '{role_portal_models}', 'ai_prompt_tag', '', '', 'N', '0', 'admin', NOW(), '角色工作门户自动配置：按角色权限注入可选业务模块，占位符 {role_portal_models}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_models}'
);

INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638467, 93, '角色门户候选字段', '{role_portal_model_fields}', 'ai_prompt_tag', '', '', 'N', '0', 'admin', NOW(), '角色工作门户自动配置：注入候选模块的分类/数量统计字段，占位符 {role_portal_model_fields}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = '{role_portal_model_fields}'
);

-- ========== 2. 提示词 ==========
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
仅返回标准 JSON 对象，不要任何描述性文字、Markdown 代码块或解释：
{"quickMenuIds":[菜单id],"mainModelIds":[模块id],"stats":[{"modelId":模块id,"statType":"category或number","columnName":"字段名","name":"名称","remark":"备注"}]}',
       '0',
       '角色工作门户配置页「自动配置」使用',
       '0',
       '0'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM ai_prompt WHERE id = 352010000000000001
);

-- 若提示词已存在则同步更新正文（便于迭代）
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
仅返回标准 JSON 对象，不要任何描述性文字、Markdown 代码块或解释：
{"quickMenuIds":[菜单id],"mainModelIds":[模块id],"stats":[{"modelId":模块id,"statType":"category或number","columnName":"字段名","name":"名称","remark":"备注"}]}',
    remark = '角色工作门户配置页「自动配置」使用',
    status = '0',
    del_flag = '0',
    prompt_mode = '0'
WHERE id = 352010000000000001;
