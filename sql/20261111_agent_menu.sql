-- ==========================================
-- 智能体设计与应用模块菜单初始化
-- 父级：AI辅助（id=2058）
-- 说明：菜单ID固定，可重复执行（INSERT IGNORE）
-- ==========================================

-- 智能体列表（一级菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000100, '智能体列表', 2058, 208, 'agent', 'ai/agent/index', '', '', 1, 0, 'C', '0', '0', 'agent:list', 'ai', 'admin', '2026-11-11 15:08:33', '智能体设计与应用管理', '0', '1');

-- 运行监测（一级菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000200, '运行监测', 2058, 3, 'agent/monitor', 'ai/agent/monitor', '', '', 1, 0, 'C', '0', '0', 'agent:monitor', 'Monitor', 'admin', '2026-11-11 16:53:56', '智能体运行监测', '0', '1');

-- 按钮权限
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000101, '智能体查询', 2100401000000000100, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:query', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000102, '智能体新增', 2100401000000000100, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:add', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000103, '智能体修改', 2100401000000000100, 3, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:edit', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000104, '智能体删除', 2100401000000000100, 4, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:remove', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000105, '智能体构建', 2100401000000000100, 5, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:build', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000106, '智能体监测', 2100401000000000100, 6, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:monitor', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark, display_range, is_mobile)
VALUES (2100401000000000107, '智能体分析', 2100401000000000100, 7, '#', '', '', '', 1, 0, 'F', '0', '0', 'agent:analyze', '#', 'admin', '2026-11-11 15:08:33', '', '0', '1');

-- 超级管理员角色授权
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(1, 2100401000000000100),
(1, 2100401000000000101),
(1, 2100401000000000102),
(1, 2100401000000000103),
(1, 2100401000000000104),
(1, 2100401000000000105),
(1, 2100401000000000106),
(1, 2100401000000000107),
(1, 2100401000000000200);
