-- ============================================================
-- 可视化设计器初始化补丁脚本 (适用于主库与各微应用库)
-- 执行目标：base-ry 及各业务子库
-- 日期：2026-11-20
-- ============================================================

-- 1. 创建可视化页面设计模板表
CREATE TABLE IF NOT EXISTS `sys_visualization_template` (
  `id` varchar(64) NOT NULL COMMENT '主键ID',
  `template_id` varchar(64) DEFAULT NULL COMMENT '关联模板定义ID',
  `module_id` varchar(64) DEFAULT NULL COMMENT '关联业务模块/模型ID',
  `name` varchar(100) NOT NULL COMMENT '模板/页面设计名称',
  `is_pc` tinyint(1) DEFAULT '1' COMMENT '终端类型 (1: PC版, 0: 移动版)',
  `is_template` tinyint(1) DEFAULT '0' COMMENT '是否设为通用模板 (1: 是, 0: 否)',
  `page_name` varchar(100) DEFAULT NULL COMMENT '目标生成页面标识/路径',
  `show_type` tinyint(1) DEFAULT '1' COMMENT '页面类型 (1: 表单页面, 2: 展示页面)',
  `configs` longtext COMMENT '画布配置JSON (含html组件树、form全局配置、dynamicsComponentList)',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志 (0代表存在 2代表删除)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_module_id` (`module_id`),
  KEY `idx_page_name` (`page_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='可视化页面设计模板表';

-- 2. 自定义/预置可视化组件表
CREATE TABLE IF NOT EXISTS `sys_visualization_component` (
  `id` varchar(64) NOT NULL COMMENT '主键ID',
  `name` varchar(100) NOT NULL COMMENT '组件名称',
  `html` longtext COMMENT '组件预设HTML结构',
  `config` longtext COMMENT '组件默认Schema配置JSON',
  `type` varchar(32) DEFAULT '1' COMMENT '组件类别 (1: 基础型, 2: 业务型, 3: 自定义复合型)',
  `is_enabled` tinyint(1) DEFAULT '1' COMMENT '是否启用 (1: 是, 0: 否)',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志 (0代表存在 2代表删除)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='可视化设计器组件库表';

-- 3. 自定义组件高级配置与SQL表
CREATE TABLE IF NOT EXISTS `sys_visualization_component_config` (
  `id` varchar(64) NOT NULL COMMENT '主键ID/关联组件ID',
  `config` longtext COMMENT '高级属性配置JSON',
  `sql_content` longtext COMMENT '数据源SQL查询语句',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志 (0代表存在 2代表删除)',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='可视化组件高级配置与SQL表';

-- 4. 确保 sys_menu 中存在“可视化页面”一级/二级目录挂载点 (若表存在)
INSERT INTO `sys_menu` (
  `id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `icon`, `create_by`, `create_time`, `remark`
) VALUES (
  382084635275956224, '可视化页面', 5, 90, 'visualization_pages', '', 1, 0, 'M', '0', '0', 'el-icon-Grid', 'admin', NOW(), '在线编译可视化页面挂载目录'
) ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`), `path` = VALUES(`path`);

-- 5. 确保 sys_lc_data_service 中存在图表统计标准服务 (若表存在)
INSERT INTO `sys_lc_data_service` (
  `id`, `name`, `code`, `type`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `del_flag`, `create_by`, `create_time`, `remark`
) VALUES (
  382100000000000001,
  '部门人员分布统计服务',
  'chart_dept_user_stat',
  '2',
  'SELECT d.dept_name AS category, count(u.id) AS total_count FROM sys_dept d LEFT JOIN sys_user u ON d.id = u.dept_id AND u.del_flag = \'0\' WHERE d.del_flag = \'0\' GROUP BY d.id, d.dept_name ORDER BY total_count DESC LIMIT 8',
  '[]',
  '[{"name":"category","type":"string"},{"name":"total_count","type":"number"}]',
  '0',
  '0',
  'admin',
  NOW(),
  '用于图表统计分析：各部门人员数量分布'
) ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `custom_sql` = VALUES(`custom_sql`);
