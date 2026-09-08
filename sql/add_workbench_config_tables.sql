-- 通用工作台配置表
DROP TABLE IF EXISTS `sys_lc_workbench_biz_rule`;
  DROP TABLE IF EXISTS `sys_lc_workbench_category`;
DROP TABLE IF EXISTS `sys_lc_workbench_config`;

CREATE TABLE `sys_lc_workbench_config` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `workbench_name` varchar(128) NOT NULL COMMENT '工作台名称',
  `remark` varchar(1000) DEFAULT NULL COMMENT '备注',
  `main_model_id` bigint(20) NOT NULL COMMENT '主模块ID',
  `sub_model_ids` varchar(2000) DEFAULT NULL COMMENT '子模块ID列表(JSON数组)',
  `layout_style` varchar(32) NOT NULL DEFAULT 'top_left' COMMENT '样式方案：top_left顶部+左侧页签, top_top顶部+顶部页签, left左侧页签, top顶部页签',
  `category_enabled` char(1) DEFAULT '0' COMMENT '分类配置：0不启用 1启用',
  `left_model_id` bigint(20) DEFAULT NULL COMMENT '左侧数据列表子模块ID',
  `right_model_id` bigint(20) DEFAULT NULL COMMENT '右侧数据列表孙模块ID',
  `page_id` bigint(20) DEFAULT NULL COMMENT '生成的动态页面ID',
  `menu_id` bigint(20) DEFAULT NULL COMMENT '生成的菜单ID',
  `publish_status` char(1) DEFAULT '0' COMMENT '发布状态：0未生成 1已生成',
  `status` char(1) DEFAULT '0' COMMENT '状态：0正常 1停用',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作台配置';

CREATE TABLE `sys_lc_workbench_category` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `workbench_id` bigint(20) NOT NULL COMMENT '工作台配置ID',
  `category_name` varchar(128) NOT NULL COMMENT '分类名称',
  `sub_model_ids` varchar(2000) DEFAULT NULL COMMENT '分类下子模块ID列表(JSON数组)',
  `order_num` int(11) DEFAULT 0 COMMENT '排序号',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_workbench_id` (`workbench_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作台分类配置';

CREATE TABLE `sys_lc_workbench_biz_rule` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `workbench_id` bigint(20) NOT NULL COMMENT '工作台配置ID',
  `service_code` varchar(200) NOT NULL COMMENT '数据服务接口编码',
  `service_name` varchar(200) DEFAULT NULL COMMENT '接口名称(冗余)',
  `order_num` int(11) DEFAULT 0 COMMENT '排序号',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_workbench_id` (`workbench_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用工作台业务规则(数据服务接口)';

-- 菜单：通用工作台配置（挂在低代码 ID=5 下）
 
INSERT INTO `sys_menu` VALUES (300, '通用工作台', 5, 7, 'workbench', 'lowCode/workbench/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:workbench:list', 'dashboard', 'admin', NOW(), 'admin', NOW(), '通用工作台配置管理', '0');
INSERT INTO `sys_menu` VALUES (301, '工作台查询', 300, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workbench:query', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (302, '工作台新增', 300, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workbench:add', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (303, '工作台修改', 300, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workbench:edit', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (304, '工作台删除', 300, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workbench:remove', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (305, '工作台生成', 300, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:workbench:generate', '#', 'admin', NOW(), '', NULL, '', '0');
