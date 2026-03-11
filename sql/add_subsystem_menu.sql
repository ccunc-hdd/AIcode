-- 子系统模块编辑页菜单 SQL (基于用户最新配置)
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`)
VALUES ('2082', '子系统模块', '2058', '10', 'subsystem', 'lowCode/subsystem/index', NULL, '', '1', '0', 'C', '1', '0', 'lowcode:subsystem:list', 'component', 'admin', NOW(), 'admin', NOW(), '子系统模块管理页面', '0');

-- 添加修改权限 (使用用户指定的 menu_id 2082 作为 parent_id)
INSERT INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES ('修改子系统模块', 2082, 1, '#', '', 1, 0, 'F', '1', '0', 'lowcode:subsystem:edit', '#', 'admin', NOW(), '', NULL, '');
