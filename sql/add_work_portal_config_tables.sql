-- 通用工作门户配置表
DROP TABLE IF EXISTS `sys_lc_work_portal_stat_stage`;
DROP TABLE IF EXISTS `sys_lc_work_portal_biz_stage`;
DROP TABLE IF EXISTS `sys_lc_work_portal_config`;

CREATE TABLE `sys_lc_work_portal_config` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `portal_name` varchar(128) NOT NULL COMMENT '工作门户名称',
  `category_id` bigint(20) NOT NULL COMMENT '所属子系统分类ID',
  `main_model_id` bigint(20) NOT NULL COMMENT '主模块ID',
  `show_todo_msg` char(1) DEFAULT '1' COMMENT '待办消息：0不显示 1显示',
  `page_id` bigint(20) DEFAULT NULL COMMENT '生成的动态页面ID',
  `publish_status` char(1) DEFAULT '0' COMMENT '发布状态：0未生成 1已生成',
  `status` char(1) DEFAULT '0' COMMENT '状态：0正常 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作门户配置';

CREATE TABLE `sys_lc_work_portal_biz_stage` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `portal_config_id` bigint(20) NOT NULL COMMENT '门户配置ID',
  `stage_name` varchar(128) NOT NULL COMMENT '阶段名称',
  `show_main_pagination` char(1) DEFAULT '1' COMMENT '主模块分页：0不显示 1显示',
  `show_main_query` char(1) DEFAULT '1' COMMENT '主模块查询：0不显示 1显示',
  `sub_model_ids` varchar(2000) DEFAULT NULL COMMENT '子模块ID列表(JSON数组)',
  `sub_link_type` char(1) DEFAULT '0' COMMENT '子模块链接：0主模块数据 1子模块数据',
  `other_model_ids` varchar(2000) DEFAULT NULL COMMENT '其他模块ID列表(JSON数组)',
  `show_sub_badge` char(1) DEFAULT '0' COMMENT '子模块角标：0不显示 1显示',
  `show_progress_bar` char(1) DEFAULT '0' COMMENT '主模块进度条：0不显示 1显示',
  `workbench_page_id` bigint(20) DEFAULT NULL COMMENT '工作台页面ID',
  `order_num` int(11) DEFAULT 0 COMMENT '排序号',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  PRIMARY KEY (`id`),
  KEY `idx_portal_config_id` (`portal_config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作门户业务阶段配置';

CREATE TABLE `sys_lc_work_portal_stat_stage` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `portal_config_id` bigint(20) NOT NULL COMMENT '门户配置ID',
  `stage_name` varchar(128) NOT NULL COMMENT '名称',
  `order_num` int(11) NOT NULL DEFAULT 1 COMMENT '序号(正整数)',
  `stage_type` char(1) NOT NULL DEFAULT '1' COMMENT '类型：0页面 1图表',
  `page_id` bigint(20) DEFAULT NULL COMMENT '选择页面ID',
  `model_id` bigint(20) DEFAULT NULL COMMENT '选择模块ID',
  `field_id` bigint(20) DEFAULT NULL COMMENT '选择字段ID',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  PRIMARY KEY (`id`),
  KEY `idx_portal_config_id` (`portal_config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作门户统计分析阶段配置';

-- 菜单：通用工作门户配置（挂在低代码 ID=5 下）
DELETE FROM `sys_menu` WHERE `id` IN (290, 291, 292, 293, 294, 295);
INSERT INTO `sys_menu` VALUES (290, '通用工作门户配置', 5, 6, 'workPortal', 'lowCode/workPortal/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:workPortal:list', 'guide', 'admin', NOW(), 'admin', NOW(), '通用工作门户配置管理', '0');
INSERT INTO `sys_menu` VALUES (291, '门户配置查询', 290, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:query', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (292, '门户配置新增', 290, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:add', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (293, '门户配置修改', 290, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:edit', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (294, '门户配置删除', 290, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:remove', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (295, '门户页面生成', 290, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workPortal:generate', '#', 'admin', NOW(), '', NULL, '', '0');

-- 页面功能类型：工作台
INSERT INTO `sys_category_tree` (`id`, `category_type`, `parent_id`, `ancestors`, `node_name`, `node_value`, `order_num`, `status`, `ext_data`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES (2246, 'page_func_type', 2239, '0,2239', '工作台', 'workbench', 6, '0', NULL, 'admin', NOW(), '', NULL);
