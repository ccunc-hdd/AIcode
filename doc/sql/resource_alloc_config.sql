-- =============================================================================
-- 资源分配工作台配置：建表 + 菜单权限脚本（幂等，可重复执行）
-- 适用库：主库 base-ry、子应用库 db_{appKey}（本平台每个子应用有独立库）
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h <host> -P <port> -uroot -p -D <库名> -e "source <本文件>"
-- 说明：
--   1. 表名 sys_lc_resource_alloc_config，命名与通用工作台 sys_lc_workbench_config 对齐；
--   2. 菜单挂在「低代码」父菜单 id=5 下，号段 306~311（300~305 已被通用工作台占用）；
--   3. 菜单与授权均带存在性判断，重复执行不会产生重复数据。
-- =============================================================================

-- -----------------------------------------------------------------------------
-- ① 资源分配工作台配置表
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_lc_resource_alloc_config` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `config_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '名称',
  `main_model_id` bigint NOT NULL COMMENT '选择资源模块ID（关联sys_lc_model_table.id，只能选择一条）',
  `sub_model_id` bigint DEFAULT NULL COMMENT '选择子资源ID（资源模块关联的子模块，可为空）',
  `edition_type` varchar(16) DEFAULT 'full' COMMENT '业务功能版本：simple简易版 full完整版',
  `business_field_desc` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '业务字段说明（作为提示词交给AI生成分配表业务字段）',
  `detail_button_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '详情按钮名称',
  `detail_page_id` bigint DEFAULT NULL COMMENT '详情页面ID（关联sys_lc_page_source.id）',
  `usage_button_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '资源使用按钮名称',
  `usage_workbench_page_id` bigint DEFAULT NULL COMMENT '资源使用工作台页面ID（关联sys_lc_page_source.id）',
  `page_id` bigint DEFAULT NULL COMMENT '生成的分配工作台页面ID',
  `my_page_id` bigint DEFAULT NULL COMMENT '生成的我的资源列表页ID',
  `main_alloc_table` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '主模块分配表名',
  `sub_alloc_table` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '子模块分配表名',
  `publish_status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '0' COMMENT '生成状态：0未生成 1已生成',
  `remark` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_main_model_id` (`main_model_id`) USING BTREE,
  KEY `idx_sub_model_id` (`sub_model_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '资源分配工作台配置' ROW_FORMAT = DYNAMIC;

-- -----------------------------------------------------------------------------
-- ② 菜单与权限点（父菜单「低代码」id=5）
--    C = 菜单，F = 按钮权限
-- -----------------------------------------------------------------------------

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 306, '资源分配工作台', 5, 139, 'resourceAlloc', 'lowCode/resourceAlloc/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:resourceAlloc:list', 'dashboard', 'admin', NOW(), 'admin', NOW(), '资源分配工作台配置管理', '0', '0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:resourceAlloc:list') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 307, '配置查询', 306, 140, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:resourceAlloc:query', '#', 'admin', NOW(), '', NULL, '', '0', '0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:resourceAlloc:query') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 308, '配置新增', 306, 141, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:resourceAlloc:add', '#', 'admin', NOW(), '', NULL, '', '0', '0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:resourceAlloc:add') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 309, '配置修改', 306, 142, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:resourceAlloc:edit', '#', 'admin', NOW(), '', NULL, '', '0', '0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:resourceAlloc:edit') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 310, '配置删除', 306, 143, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:resourceAlloc:remove', '#', 'admin', NOW(), '', NULL, '', '0', '0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:resourceAlloc:remove') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 311, '页面生成', 306, 144, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:resourceAlloc:generate', '#', 'admin', NOW(), '', NULL, '', '0', '0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:resourceAlloc:generate') t);

-- -----------------------------------------------------------------------------
-- ③ 角色菜单授权（超管 id=1、员工 id=101；其它角色请在「角色管理」按需勾选）
--    说明：权限校验层面超管有 *:*:* 豁免，但左侧菜单树按 sys_role_menu 查询，
--          不授权则菜单可能不出现。
-- -----------------------------------------------------------------------------

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT r.id, m.id FROM `sys_role` r, `sys_menu` m
WHERE r.id IN (1, 101)
  AND m.id BETWEEN 306 AND 311;
