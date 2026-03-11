-- 需求分析菜单 SQL
-- 假设上级菜单为“AI 助手”(id=3000)，请根据实际情况调整 parent_id

INSERT INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES ('需求分析', 2075, 20, 'requirementAnalysis', 'ai/requirementAnalysis/index', 1, 0, 'C', '1', '0', 'ai:requirementAnalysis:list', 'document', 'admin', NOW(), '', NULL, '需求分析详情页');

-- 如果需要查看具体的按钮权限
INSERT INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES ('修改需求分析', LAST_INSERT_ID(), 1, '#', '', 1, 0, 'F', '1', '0', 'ai:requirementAnalysis:edit', '#', 'admin', NOW(), '', NULL, '');
