-- 页面功能类型相关数据 - 逐条写入 sys_category_tree
-- 对应 base-ry_2026-03-30.sql 第 7797-7804 行数据

-- 为了防止主键冲突，先删除已存在的数据
DELETE FROM `sys_category_tree` WHERE `id` BETWEEN 2239 AND 2246;

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2239, 'page_func_type', 0, '0', '页面功能类型', 'page_func_root', 1, '0', NULL, 'admin', '2026-03-16 06:29:08', '', NULL);

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2240, 'page_func_type', 2239, '0,2239', '业务角色', 'business_role', 1, '0', NULL, 'admin', '2026-03-16 06:29:08', 'admin', '2026-03-16 14:31:52');

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2241, 'page_func_type', 2239, '0,2239', '数据可视化', 'data_visualization', 2, '0', NULL, 'admin', '2026-03-16 06:29:08', 'admin', '2026-03-16 14:32:53');

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2242, 'page_func_type', 2239, '0,2239', '流程审批', 'flow_audit', 3, '0', NULL, 'admin', '2026-03-16 06:29:08', 'admin', '2026-03-16 14:33:02');

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2243, 'page_func_type', 2239, '0,2239', '数据详情', 'data_detail', 4, '0', NULL, 'admin', '2026-03-16 06:29:08', 'admin', '2026-03-16 14:33:06');

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2244, 'page_func_type', 2239, '0,2239', '门户', 'portal', 5, '0', NULL, 'admin', '2026-03-16 06:29:08', 'admin', '2026-03-16 14:31:24');

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2245, 'page_func_type', 2239, '0,2239', '数据管理', 'manage', 0, '0', NULL, '', '2026-03-18 22:53:18', '', NULL);

INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2246, 'page_func_type', 2239, '0,2239', '工作台', 'workbench', 6, '0', NULL, 'admin', '2026-03-16 06:29:08', '', NULL);
