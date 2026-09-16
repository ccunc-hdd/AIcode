-- =============================================================================
-- 通用工作门户：当前结构安装脚本（全新安装）
-- =============================================================================
-- 表：
--   sys_lc_work_portal_config     门户主配置
--   sys_lc_work_portal_biz_stage  业务阶段（含主模块查询条件、子/其他模块、工作台）
-- 已废弃（本脚本会清理）：
--   sys_lc_work_portal_stat_stage、show_todo_msg / show_sub_badge / show_progress_bar
-- 增量变更已并入本脚本：
--   add_work_portal_biz_stage_main_query_condition.sql（存量库升级仍可用）
--   remove_work_portal_unused_fields.sql（存量库升级仍可用）
-- 页面功能类型「门户」见 insert_sys_category_tree_page_func.sql / add_workbench_config_tables.sql
-- =============================================================================

-- 1. 清理旧表（含废弃的统计分析阶段表）
DROP TABLE IF EXISTS `sys_lc_work_portal_stat_stage`;
DROP TABLE IF EXISTS `sys_lc_work_portal_biz_stage`;
DROP TABLE IF EXISTS `sys_lc_work_portal_config`;

-- 2. 门户主配置
CREATE TABLE `sys_lc_work_portal_config` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `portal_name` varchar(128) NOT NULL COMMENT '工作门户名称',
  `category_id` bigint(20) NOT NULL COMMENT '所属子系统分类ID',
  `main_model_id` bigint(20) NOT NULL COMMENT '主模块ID',
  `page_id` bigint(20) DEFAULT NULL COMMENT '生成的动态页面ID',
  `publish_status` char(1) DEFAULT '0' COMMENT '发布状态：0未生成 1已生成',
  `status` char(1) DEFAULT '0' COMMENT '状态：0正常 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  PRIMARY KEY (`id`),
  KEY `idx_category_id` (`category_id`),
  KEY `idx_main_model_id` (`main_model_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作门户配置';

-- 3. 业务阶段配置
CREATE TABLE `sys_lc_work_portal_biz_stage` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `portal_config_id` bigint(20) NOT NULL COMMENT '门户配置ID',
  `stage_name` varchar(128) NOT NULL COMMENT '阶段名称',
  `main_query_condition` text DEFAULT NULL COMMENT '主模块数据查询条件(手写SQL片段，如 status = ''1'')',
  `show_main_pagination` char(1) DEFAULT '1' COMMENT '主模块分页：0不显示 1显示',
  `show_main_query` char(1) DEFAULT '1' COMMENT '主模块查询：0不显示 1显示',
  `sub_model_ids` varchar(2000) DEFAULT NULL COMMENT '子模块ID列表(JSON数组)',
  `sub_link_type` char(1) DEFAULT '0' COMMENT '子模块链接：0主模块数据(激活工作台页签) 1子模块数据(仅显示该页签)',
  `other_model_ids` varchar(2000) DEFAULT NULL COMMENT '其他模块ID列表(JSON数组)',
  `workbench_page_id` bigint(20) DEFAULT NULL COMMENT '工作台页面ID',
  `order_num` int(11) DEFAULT 0 COMMENT '排序号',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  PRIMARY KEY (`id`),
  KEY `idx_portal_config_id` (`portal_config_id`),
  KEY `idx_order_num` (`portal_config_id`, `order_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作门户业务阶段配置';

-- 4. 菜单：通用工作门户（挂在低代码 ID=5 下，order_num=6）
DELETE FROM `sys_role_menu` WHERE `menu_id` IN (290, 291, 292, 293, 294, 295);
DELETE FROM `sys_menu` WHERE `id` IN (290, 291, 292, 293, 294, 295);

INSERT INTO `sys_menu` (
  `id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`,
  `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`,
  `display_range`, `is_mobile`,
  `create_by`, `create_time`, `update_by`, `update_time`, `remark`
) VALUES
(290, '通用工作门户', 5, 6, 'workPortal', 'lowCode/workPortal/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:workPortal:list', 'guide', '0', '1', 'admin', NOW(), 'admin', NOW(), '通用工作门户配置管理'),
(291, '门户配置查询', 290, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:query', '#', '0', '1', 'admin', NOW(), '', NULL, ''),
(292, '门户配置新增', 290, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:add', '#', '0', '1', 'admin', NOW(), '', NULL, ''),
(293, '门户配置修改', 290, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:edit', '#', '0', '1', 'admin', NOW(), '', NULL, ''),
(294, '门户配置删除', 290, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:remove', '#', '0', '1', 'admin', NOW(), '', NULL, ''),
(295, '门户页面生成', 290, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:generate', '#', '0', '1', 'admin', NOW(), '', NULL, '');
