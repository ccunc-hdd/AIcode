INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1, '系统管理', 0, 1, 'system', NULL, '', '', 1, 0, 'M', '0',
'0', '', 'system', 'admin', '2026-02-02 10:07:38', '', NULL, '系统管理目录', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2, '系统监控', 0, 2, 'monitor', NULL, '', '', 1, 0, 'M', '0',
'0', '', 'monitor', 'admin', '2026-02-02 10:07:38', '', NULL, '系统监控目录', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (3, '报表管理', 0, 3, 'jimu', NULL, '', '', 1, 0, 'M', '0',
'0', '', 'chart', 'admin', '2026-02-02 10:07:38', 'admin', '2026-02-04 09:57:45', '系统工具目录', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (5, '低代码', 0, 4, 'lowCode', NULL, NULL, 'lc_test_list', 1, 0, 'M',
'0', '0', '', 'code', 'admin', '2026-02-04 17:23:51', 'admin', '2026-02-12 14:53:21', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (100, '用户管理', 1, 1, 'user', 'system/user/index', '', '',
1, 0, 'C', '0', '0', 'system:user:list', 'user', 'admin', '2026-02-02 10:07:38', '', NULL, '用户管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (101, '角色管理', 1, 2, 'role', 'system/role/index', '', '',
1, 0, 'C', '0', '0', 'system:role:list', 'peoples', 'admin', '2026-02-02 10:07:38', '', NULL, '角色管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (102, '菜单管理', 1, 3, 'menu', 'system/menu/index', '', '',
1, 0, 'C', '0', '0', 'system:menu:list', 'tree-table', 'admin', '2026-02-02 10:07:38', '', NULL, '菜单管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (103, '部门管理', 1, 4, 'dept', 'system/dept/index', '', '',
1, 0, 'C', '0', '0', 'system:dept:list', 'tree', 'admin', '2026-02-02 10:07:38', '', NULL, '部门管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (104, '岗位管理', 1, 5, 'post', 'system/post/index', '', '',
1, 0, 'C', '0', '0', 'system:post:list', 'post', 'admin', '2026-02-02 10:07:38', '', NULL, '岗位管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (105, '字典管理', 1, 6, 'dict', 'system/dict/index', '', '',
1, 0, 'C', '0', '0', 'system:dict:list', 'dict', 'admin', '2026-02-02 10:07:38', 'admin', '2026-02-26 00:44:11',
'字典管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (106, '参数设置', 1, 7, 'config', 'system/config/index', '',
'', 1, 0, 'C', '0', '0', 'system:config:list', 'edit', 'admin', '2026-02-02 10:07:38', '', NULL, '参数设置菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (107, '通知公告', 1, 8, 'noticeList', 'system/notice/index',
'', '', 1, 0, 'C', '0', '0', 'system:notice:list', 'message', 'admin', '2026-02-02 10:07:38', 'admin', '2026-02-26
00:46:06', '通知公告菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (108, '日志管理', 1, 9, 'log', '', '', '', 1, 0, 'M', '0',
'0', '', 'log', 'admin', '2026-02-02 10:07:38', '', NULL, '日志管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (109, '在线用户', 2, 1, 'online', 'monitor/online/index', '',
'', 1, 0, 'C', '0', '0', 'monitor:online:list', 'online', 'admin', '2026-02-02 10:07:38', '', NULL, '在线用户菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (110, '定时任务', 2, 2, 'job', 'monitor/job/index', '', '', 1,
0, 'C', '0', '0', 'monitor:job:list', 'job', 'admin', '2026-02-02 10:07:38', '', NULL, '定时任务菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (111, '数据监控', 2, 3, 'druid', 'monitor/druid/index', '',
'', 1, 0, 'C', '0', '0', 'monitor:druid:list', 'druid', 'admin', '2026-02-02 10:07:38', '', NULL, '数据监控菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (112, '服务监控', 2, 4, 'server', 'monitor/server/index', '',
'', 1, 0, 'C', '0', '0', 'monitor:server:list', 'server', 'admin', '2026-02-02 10:07:38', '', NULL, '服务监控菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (113, '缓存监控', 2, 5, 'cache', 'monitor/cache/index', '',
'', 1, 0, 'C', '0', '0', 'monitor:cache:list', 'redis', 'admin', '2026-02-02 10:07:38', '', NULL, '缓存监控菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (114, '缓存列表', 2, 6, 'cacheList', 'monitor/cache/list', '',
'', 1, 0, 'C', '0', '0', 'monitor:cache:list', 'redis-list', 'admin', '2026-02-02 10:07:38', '', NULL, '缓存列表菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (500, '操作日志', 108, 1, 'operlog', 'monitor/operlog/index',
'', '', 1, 0, 'C', '0', '0', 'monitor:operlog:list', 'form', 'admin', '2026-02-02 10:07:38', '', NULL, '操作日志菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (501, '登录日志', 108, 2, 'logininfor',
'monitor/logininfor/index', '', '', 1, 0, 'C', '0', '0', 'monitor:logininfor:list', 'logininfor', 'admin', '2026-02-02
10:07:38', '', NULL, '登录日志菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1000, '用户查询', 100, 1, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1001, '用户新增', 100, 2, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1002, '用户修改', 100, 3, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1003, '用户删除', 100, 4, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1004, '用户导出', 100, 5, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1005, '用户导入', 100, 6, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:import', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1006, '重置密码', 100, 7, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:user:resetPwd', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1007, '角色查询', 101, 1, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:role:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1008, '角色新增', 101, 2, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:role:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1009, '角色修改', 101, 3, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:role:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1010, '角色删除', 101, 4, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:role:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1011, '角色导出', 101, 5, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:role:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1012, '菜单查询', 102, 1, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:menu:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1013, '菜单新增', 102, 2, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:menu:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1014, '菜单修改', 102, 3, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:menu:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1015, '菜单删除', 102, 4, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:menu:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1016, '部门查询', 103, 1, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:dept:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1017, '部门新增', 103, 2, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:dept:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1018, '部门修改', 103, 3, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:dept:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1019, '部门删除', 103, 4, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:dept:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1020, '岗位查询', 104, 1, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:post:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1021, '岗位新增', 104, 2, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:post:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1022, '岗位修改', 104, 3, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:post:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1023, '岗位删除', 104, 4, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:post:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1024, '岗位导出', 104, 5, '', '', '', '', 1, 0, 'F', '0',
'0', 'system:post:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1025, '字典查询', 105, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:dict:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1026, '字典新增', 105, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:dict:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1027, '字典修改', 105, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:dict:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1028, '字典删除', 105, 4, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:dict:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1029, '字典导出', 105, 5, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:dict:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1030, '参数查询', 106, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:config:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1031, '参数新增', 106, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:config:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1032, '参数修改', 106, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:config:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1033, '参数删除', 106, 4, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:config:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1034, '参数导出', 106, 5, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:config:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1035, '公告查询', 107, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:notice:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1036, '公告新增', 107, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:notice:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1037, '公告修改', 107, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:notice:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1038, '公告删除', 107, 4, '#', '', '', '', 1, 0, 'F', '0',
'0', 'system:notice:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1039, '操作查询', 500, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:operlog:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1040, '操作删除', 500, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:operlog:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1041, '日志导出', 500, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:operlog:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1042, '登录查询', 501, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:logininfor:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1043, '登录删除', 501, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:logininfor:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1044, '日志导出', 501, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:logininfor:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1045, '账户解锁', 501, 4, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:logininfor:unlock', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1046, '在线查询', 109, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:online:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1047, '批量强退', 109, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:online:batchLogout', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1048, '单条强退', 109, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:online:forceLogout', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1049, '任务查询', 110, 1, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:job:query', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1050, '任务新增', 110, 2, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:job:add', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1051, '任务修改', 110, 3, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:job:edit', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1052, '任务删除', 110, 4, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:job:remove', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1053, '状态修改', 110, 5, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:job:changeStatus', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1054, '任务导出', 110, 6, '#', '', '', '', 1, 0, 'F', '0',
'0', 'monitor:job:export', '#', 'admin', '2026-02-02 10:07:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1106, '流程管理', 0, 50, 'flow', NULL, NULL, 'lc_test_list', 1, 0, 'M',
'0', '0', '', 'cascader', 'admin', '2023-04-11 11:02:28', 'admin', '2026-03-02 16:34:47', '', '0,2');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1107, '流程定义', 1106, 1, 'definition',
'flow/definition/index', NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'flow:definition:list', 'online', 'admin', '2023-04-11
13:06:38', 'admin', '2023-04-13 13:00:05', '流程定义菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1108, '流程定义查询', 1107, 1, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:query', '#', 'admin', '2023-04-11 13:06:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1109, '流程定义新增', 1107, 2, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:add', '#', 'admin', '2023-04-11 13:06:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1110, '流程设计', 1107, 3, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'flow:definition:design', '#', 'admin', '2023-04-11 13:06:38', 'admin', '2023-04-14 12:01:20', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1111, '流程定义修改', 1107, 4, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:edit', '#', 'admin', '2023-04-11 13:06:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1112, '流程定义删除', 1107, 5, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:remove', '#', 'admin', '2023-04-11 13:06:38', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1114, '跳转规则配置', 1107, 7, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:skip', '#', 'admin', '2023-04-13 01:11:24', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1115, '查看流程设计', 1107, 8, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:queryDesign', '#', 'admin', '2023-04-14 12:02:37', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1116, '发布', 1107, 9, '', NULL, NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'flow:definition:publish', '#', 'admin', '2023-04-14 17:03:57', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1117, '取消发布', 1107, 10, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:unPublish', '#', 'admin', '2023-04-14 23:05:27', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1118, '待办任务', 1106, 2, 'todo', 'flow/task/todo/index',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'flow:execute:toDoPage', 'guide', 'admin', '2023-04-17 17:21:21', 'admin', '2023-06-11
00:33:39', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1119, '办理', 1118, 2, '', NULL, NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'flow:execute:handle', '#', 'admin', '2023-04-22 16:03:38', 'admin', '2023-06-02 08:59:46', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1122, '已办任务', 1106, 3, '1', 'flow/task/done/index', NULL,
'', 1, 0, 'C', '0', '0', 'flow:execute:donePage', 'druid', 'admin', '2023-05-06 13:01:37', 'admin', '2023-06-02
08:59:50', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1123, '已办任务历史记录', 1122, 1, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:execute:doneList', '#', 'admin', '2023-06-02 13:12:11', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (1124, '导入流程定义', 1107, 11, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'flow:definition:importDefinition', '#', 'admin', '2023-06-04 23:52:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2000, '设计', 2001, 1, 'design', 'jimu/report/design',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'jimu:report:list', 'edit', 'admin', '2026-02-03 16:38:48', 'admin', '2026-02-12
15:13:18', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2001, '报表设计', 3, 1, 'report', NULL, NULL, 'lc_test_list', 1, 0, 'M',
'0', '0', NULL, 'build', 'admin', '2026-02-04 10:02:22', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2002, '预览报表', 2001, 2, 'view', 'jimu/report/view',
'{\"id\":\"864668240323870720\"}', '', 1, 0, 'C', '0', '0', '', 'server', 'admin', '2026-02-04 10:03:57', 'admin',
'2026-02-04 10:16:58', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2003, 'BI设计', 3, 2, 'bi', NULL, NULL, 'lc_test_list', 1, 0, 'M', '0',
'0', NULL, 'druid', 'admin', '2026-02-04 10:20:49', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2004, '大屏设计', 2003, 1, 'bidesign', 'jimu/bi/design',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'jimu:bi:list', 'edit', 'admin', '2026-02-04 10:22:54', 'admin', '2026-02-12 15:12:59',
'', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2005, '预览大屏', 2003, 2, 'viewbi', 'jimu/bi/view',
'{\"id\":\"1050259677357637632\"}', '', 1, 0, 'C', '0', '0', '', 'eye-open', 'admin', '2026-02-04 10:23:53', 'admin',
'2026-02-04 10:24:28', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2006, '抄送任务', 1106, 4, 'notice', 'flow/notice/index',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'flow:execute:copyPage', 'email', 'admin', '2024-06-27 09:18:06', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2007, '数据库测试链接', 2003, 1, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'drag:datasource:testConnection', '#', 'admin', '2026-02-04 11:22:51', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2008, '清空回收站', 2003, 2, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'drag:clear:recovery', '#', 'admin', '2026-02-04 11:25:11', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2009, 'sql解析', 2003, 3, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'drag:analysis:sql', '#', 'admin', '2026-02-04 11:25:57', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2010, '获取所有数据', 2003, 4, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'drag:design:getTotalData', '#', 'admin', '2026-02-04 11:26:36', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2012, '页面设计管理', 5, 1, 'lowCodeList', 'lowCode/list',
NULL, 'lc_test_list', 1, 0, 'C', '1', '0', 'lowcode:design:list', 'druid', 'admin', '2026-02-04 17:26:43', 'admin', '2026-03-05
15:28:27', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2039, '新增页面', 2012, 1, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:design:add', '#', 'admin', '2026-02-12 17:30:16', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2040, '修改页面', 2012, 2, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:design:edit', '#', 'admin', '2026-02-12 17:30:27', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2041, '删除页面', 2012, 3, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:design:remove', '#', 'admin', '2026-02-12 17:30:50', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2042, '设计页面', 2012, 4, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:design:design', '#', 'admin', '2026-02-12 17:31:13', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2043, '表单管理', 5, 2, 'modelList', 'lowCode/model/index',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'lowcode:model:list', 'excel', 'admin', '2026-02-23 00:05:43', 'admin', '2026-03-12
05:32:42', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2044, '数据类别管理', 1, 10, 'tree',
'system/categoryTree/index', NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'system:categoryTree:list', 'cascader', 'admin', '2026-02-25
21:26:38', 'admin', '2026-03-03 10:54:13', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2045, '节点查询', 2044, 1, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'system:categoryTree:query', '#', 'admin', '2026-02-25 21:27:19', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2046, '节点新增', 2044, 2, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'system:categoryTree:add', '#', 'admin', '2026-02-25 21:28:03', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2047, '节点修改', 2044, 3, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'system:categoryTree:edit', '#', 'admin', '2026-02-25 21:36:22', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2048, '节点删除', 2044, 4, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'system:categoryTree:remove', '#', 'admin', '2026-02-25 21:36:48', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2049, '文件管理', 1, 10, 'file', 'system/library/index',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', NULL, 'documentation', 'admin', '2026-02-26 15:22:35', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2050, '表单查询', 2043, 1, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:model:query', '#', 'admin', '2026-02-27 11:53:13', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2051, '表单新增', 2043, 2, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:model:add', '#', 'admin', '2026-02-27 11:53:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2052, '表单修改', 2043, 3, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:model:edit', '#', 'admin', '2026-02-27 11:53:50', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2053, '表单删除', 2043, 4, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:model:remove', '#', 'admin', '2026-02-27 11:54:05', 'admin', '2026-02-27 11:54:39', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2054, '字段查询', 2043, 5, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:column:query', '#', 'admin', '2026-02-27 11:54:28', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2055, '字段新增', 2043, 6, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:column:add', '#', 'admin', '2026-02-27 11:55:02', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2056, '字段编辑', 2043, 7, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:column:edit', '#', 'admin', '2026-02-27 11:55:24', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2057, '字段删除', 2043, 8, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:column:remove', '#', 'admin', '2026-02-27 11:55:43', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2058, 'AI辅助', 0, 5, 'ai', NULL, NULL, 'lc_test_list', 1, 0, 'M', '0',
'0', '', 'international', 'admin', '2026-03-02 13:07:06', 'admin', '2026-03-03 14:12:36', '', '0,1,2');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2059, '提示词管理', 2058, 1, 'prompt', 'ai/prompt/index',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'ai:prompt:list', 'dict', 'admin', '2026-03-02 13:10:12', 'admin', '2026-03-02 16:27:55',
'', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2060, '新增提示词', 2059, 1, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:prompt:add', '#', 'admin', '2026-03-02 13:11:51', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2061, '修改提示词', 2059, 2, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:prompt:edit', '#', 'admin', '2026-03-02 13:12:17', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2062, '删除提示词', 2059, 3, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:prompt:remove', '#', 'admin', '2026-03-02 13:12:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2063, '提示词查询', 2059, 4, '', NULL, NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:prompt:query', '#', 'admin', '2026-03-02 13:14:32', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2064, '提示词综合管理', 2058, 2, 'manage', 'ai/prompt/manage',
NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'ai:prompt:list', 'documentation', 'admin', '2026-03-02 14:44:58', 'admin', '2026-03-02
16:28:10', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2065, '数据服务', 5, 1, 'dataService',
'lowCode/dataService/index', NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'lowcode:dataService:list', 'code', 'admin', '2026-03-07
06:22:48', 'admin', '2026-03-07 07:41:58', '数据服务菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2066, '数据服务查询', 2065, 1, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dataService:query', '#', 'admin', '2026-03-07 06:22:48', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2067, '数据服务新增', 2065, 2, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dataService:add', '#', 'admin', '2026-03-07 06:22:48', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2068, '数据服务修改', 2065, 3, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dataService:edit', '#', 'admin', '2026-03-07 06:22:48', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2069, '数据服务删除', 2065, 4, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dataService:remove', '#', 'admin', '2026-03-07 06:22:48', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2070, '自定义页面管理', 5, 4, 'dynamicPage',
'lowCode/dynamicPage/index', NULL, 'lc_test_list', 1, 0, 'C', '1', '0', 'system:dynamicPage:list', 'clipboard', 'admin', '2026-03-08
14:50:25', 'admin', '2026-03-09 10:02:47', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2071, '动态页面查询', 2070, 1, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dynamicPage:query', '#', 'admin', '2026-03-09 10:06:32', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2072, '动态页面新增', 2070, 2, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dynamicPage:add', '#', 'admin', '2026-03-09 10:06:32', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2073, '动态页面发布', 2070, 3, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dynamicPage:publish', '#', 'admin', '2026-03-09 10:06:32', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2074, '动态页面回滚', 2070, 4, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'lowcode:dynamicPage:rollback', '#', 'admin', '2026-03-09 10:06:32', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2075, '开发助手', 2058, 1, 'assist', 'ai/assist/index', NULL,
'', 1, 0, 'C', '0', '0', 'ai:assist:list', 'people', 'admin', '2026-03-10 02:01:52', 'admin', '2026-03-10 02:02:10', '',
'0,1');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2076, '大模型配置', 2058, 2, 'modelConfig',
'ai/modelConfig/index', NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'ai:modelConfig:list', 'textarea', 'admin', '2026-03-11
08:16:28', 'admin', '2026-03-11 15:33:36', '模型配置菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2077, '模型配置查询', 2076, 1, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:modelConfig:query', '#', 'admin', '2026-03-11 08:16:28', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2078, '模型配置新增', 2076, 2, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:modelConfig:add', '#', 'admin', '2026-03-11 08:16:28', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2079, '模型配置修改', 2076, 3, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:modelConfig:edit', '#', 'admin', '2026-03-11 08:16:28', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2080, '模型配置删除', 2076, 4, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:modelConfig:remove', '#', 'admin', '2026-03-11 08:16:28', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2081, '模型配置导出', 2076, 5, '', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'ai:modelConfig:export', '#', 'admin', '2026-03-11 08:16:28', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2082, '子系统模块', 2058, 10, 'subsystem',
'lowCode/subsystem/index', NULL, 'lc_test_list', 1, 0, 'C', '1', '0', 'lowcode:subsystem:list', 'component', 'admin', '2026-03-11
15:23:01', 'admin', '2026-03-12 03:05:40', '子系统模块管理页面', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2083, '需求分析', 2058, 20, 'requirementAnalysis',
'ai/requirementAnalysis/index', NULL, 'lc_test_list', 1, 0, 'C', '1', '0', 'ai:requirementAnalysis:list', 'document', 'admin',
'2026-03-11 15:23:01', 'admin', '2026-03-11 15:25:11', '需求分析详情页', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2084, '修改需求分析', 2083, 1, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'1', '0', 'ai:requirementAnalysis:edit', '#', 'admin', '2026-03-11 15:23:01', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2085, '修改子系统模块', 2082, 1, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'1', '0', 'lowcode:subsystem:edit', '#', 'admin', '2026-03-11 15:24:21', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2086, '数据同步', 1, 100, 'sync', 'lowCode/sync/index', NULL,
'', 1, 0, 'C', '0', '0', 'lowCode:sync:list', 'enter', 'admin', '2026-03-20 07:43:34', 'admin', '2026-03-20 08:11:38',
'数据同步管理菜单', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2087, '同步查询', 2086, 1, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:query', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2088, '同步新增', 2086, 2, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:add', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2089, '同步修改', 2086, 3, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:edit', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2090, '同步删除', 2086, 4, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:remove', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2091, '执行同步', 2086, 5, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:execute', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2092, '日志列表', 2086, 6, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:log:list', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2093, '日志删除', 2086, 7, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowCode:sync:log:remove', '#', 'admin', '2026-03-20 07:43:34', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2100, '培训管理', 0, 10, 'training', NULL, NULL, 'lc_test_list', 1, 0,
'M', '0', '0', '', 'education', 'admin', '2026-03-30 11:40:59', 'admin', '2026-03-31 03:20:19', '', '0,3');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2101, '培训计划综合看板', 2100, 1, 'trainingDashboard',
'business/training/dashboard', NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'business:lcPxjhh:list', 'dashboard', 'admin', '2026-03-30
11:40:59', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2102, '培训计划查询', 2101, 1, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'business:lcPxjhh:list', '#', 'admin', '2026-03-30 11:40:59', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2103, '培训计划新增', 2101, 2, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'business:lcPxjhh:add', '#', 'admin', '2026-03-30 11:40:59', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2104, '培训计划修改', 2101, 3, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'business:lcPxjhh:edit', '#', 'admin', '2026-03-30 11:40:59', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2105, '培训计划删除', 2101, 4, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'business:lcPxjhh:remove', '#', 'admin', '2026-03-30 11:40:59', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2106, '培训计划导出', 2101, 5, '#', '', NULL, 'lc_test_list', 1, 0, 'F',
'0', '0', 'business:lcPxjhh:export', '#', 'admin', '2026-03-30 11:40:59', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2114, '日志查询', 2065, 5, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowcode:dataService:log:list', '#', 'admin', '2026-03-23 06:28:21', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (2115, '日志删除', 2065, 6, '#', '', NULL, 'lc_test_list', 1, 0, 'F', '0',
'0', 'lowcode:dataService:log:remove', '#', 'admin', '2026-03-23 06:28:21', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186709159162, '应用管理', 0, 10, 'app_manage', NULL,
NULL, 'lc_test_list', 1, 0, 'M', '0', '0', '', 'fas fa-globe', 'admin', '2026-03-31 07:29:33', 'admin', '2026-03-31 07:33:57',
'多应用管理总目录', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186767880131, '我的应用', 297271186709159162, 1,
'my_app', 'system/app/index', NULL, 'lc_test_list', 1, 0, 'C', '0', '0', 'system:app:list', 'list', 'admin', '2026-03-31 07:29:33',
'', NULL, '用户拥有的微应用列表', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186780461027, '应用查询', 297271186767880131, 1, '#',
'', NULL, 'lc_test_list', 1, 0, 'F', '0', '0', 'system:app:query', '#', 'admin', '2026-03-31 07:29:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186784655397, '应用新增', 297271186767880131, 2, '#',
'', NULL, 'lc_test_list', 1, 0, 'F', '0', '0', 'system:app:add', '#', 'admin', '2026-03-31 07:29:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186788847891, '应用修改', 297271186767880131, 3, '#',
'', NULL, 'lc_test_list', 1, 0, 'F', '0', '0', 'system:app:edit', '#', 'admin', '2026-03-31 07:29:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186797239535, '应用删除', 297271186767880131, 4, '#',
'', NULL, 'lc_test_list', 1, 0, 'F', '0', '0', 'system:app:remove', '#', 'admin', '2026-03-31 07:29:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (297271186801433973, '进入应用', 297271186767880131, 5, '#',
'', NULL, 'lc_test_list', 1, 0, 'F', '0', '0', 'system:app:enter', '#', 'admin', '2026-03-31 07:29:33', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (300865694499737600, '客户信息管理', 0, 1,
'lowcode_cat_297218501964337152', NULL, NULL, '', 1, 1, 'M', '0', '0', 'lowcode:cat:297218501964337152', 'tree-table',
'', '2026-04-10 05:32:51', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (300865694600400896, 'test', 300865694499737600, 1,
'lowcode_model_300865563570343936', NULL, NULL, '', 1, 1, 'M', '0', '0', 'lowcode:model:300865563570343936',
'component', '', '2026-04-10 05:32:51', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (300865694784950272, 'test - 列表页面', 300865694600400896, 1,
'/main/dynamic/lc_test/list', 'lowCode/dynamicPage/lc_test_list', NULL, 'lc_test_list', 1, 0, 'C', '0', '0',
'lowcode:page:300865563570343936:list', 'form', '', '2026-04-10 05:32:51', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (302326090297380864, '项目与任务协同', 0, 7,
'lowcode_cat_297218588773847040', NULL, NULL, '', 1, 1, 'M', '0', '0', 'lowcode:cat:297218588773847040', 'tree-table',
'', '2026-04-14 06:15:56', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (302326090360295424, '项目结算', 302326090297380864, 8,
'lowcode_model_301760433042362368', NULL, NULL, '', 1, 1, 'M', '0', '0', 'lowcode:model:301760433042362368',
'component', '', '2026-04-14 06:15:56', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (302326090444181504, '项目结算工作台', 302326090360295424, 1,
'/main/dynamic/lc_xmjs/xmjsgzt_1467_0', 'lowCode/dynamicPage/lc_xmjs_xmjsgzt_1467_0', NULL, 'lc_xmjs_xmjsgzt_1467_0', 1, 0, 'C', '0', '0',
'lowcode:page:301760433042362368:xmjsgzt_1467_0', 'form', '', '2026-04-14 06:15:56', '', '2026-04-14 08:08:02', '',
'0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (302996431260749824, '任务分配工作台', 302326090297380864, 1,
'/main/dynamic/lc_rwfp/rwfpgzt_938_0', 'lowCode/dynamicPage/lc_rwfp_rwfpgzt_938_0', NULL, 'lc_rwfp_rwfpgzt_938_0', 1, 0, 'C', '0', '0',
'lowcode:page:302789635543797760:rwfpgzt_938_0', 'form', '', '2026-04-16 02:39:38', '', '2026-04-17 03:27:38', '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (302997723660029952, '知识库与文档', 0, 1,
'lowcode_cat_301739880390725632', NULL, NULL, '', 1, 1, 'M', '0', '0', 'lowcode:cat:301739880390725632', 'tree-table',
'', '2026-04-16 02:44:46', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (302997724125597696, '管理员_知识库总览与配置', 302997723660029952,
1, '/main/dynamic/301739880390725632/gly_zskzlypz_6206_0', 'lowCode/dynamicPage/301739880390725632_gly_zskzlypz_6206_0', NULL, 'gly_zskzlypz_6206_0', 1, 0, 'C', '0',
'0', 'lowcode:page:gly_zskzlypz_6206_0', 'form', '', '2026-04-16 02:44:46', '', NULL, '', '0');
INSERT INTO `base-ry`.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`,
`route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`,
`update_by`, `update_time`, `remark`, `display_range`) VALUES (303172001726599168, '任务分配管理', 302326090297380864, 1,
'/main/dynamic/lc_rwfp/list', 'lowCode/dynamicPage/lc_rwfp_list', NULL, 'lc_rwfp_list', 1, 0, 'C', '0', '0',
'lowcode:page:302789635543797760:list', 'form', '', '2026-04-16 14:17:17', '', '2026-04-19 14:28:28', '', '0');