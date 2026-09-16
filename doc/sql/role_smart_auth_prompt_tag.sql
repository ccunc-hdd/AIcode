-- 角色智配权限：标识标签「当前角色名称」
INSERT INTO sys_dict_data (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT NULL, 90, '当前角色名称', 'current_role_name', 'ai_prompt_tag', '', '', 'N', '0', 'admin', NOW(), '角色智配权限场景注入当前角色名称，占位符 {current_role_name}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value = 'current_role_name'
);
