-- 1. 插入 AI 提示词类别 字典类型
INSERT INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`) 
VALUES ('AI提示词类别', 'ai_prompt_category', '0', 'admin', sysdate(), 'AI助手提示词分类');

-- 2. 插入 AI 提示词类别 字典数据
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `is_default`, `status`, `create_by`, `create_time`) VALUES
(1, '通用对话', 'general', 'ai_prompt_category', 'Y', '0', 'admin', sysdate()),
(2, '代码开发', 'code', 'ai_prompt_category', 'N', '0', 'admin', sysdate()),
(3, '文案创作', 'copywriting', 'ai_prompt_category', 'N', '0', 'admin', sysdate()),
(4, '语言翻译', 'translation', 'ai_prompt_category', 'N', '0', 'admin', sysdate()),
(5, '数据分析', 'data_analysis', 'ai_prompt_category', 'N', '0', 'admin', sysdate()),
(6, '角色扮演', 'roleplay', 'ai_prompt_category', 'N', '0', 'admin', sysdate()),
(7, '系统提示词', 'system', 'ai_prompt_category', 'N', '0', 'admin', sysdate()),
(8, '图片生成', 'image_gen', 'ai_prompt_category', 'N', '0', 'admin', sysdate());
