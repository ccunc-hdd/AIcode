-- 通用工作台配置增补：分类开关、左右数据列表、分类子表
-- 适用于已执行过 add_workbench_config_tables.sql 的环境库

ALTER TABLE `sys_lc_workbench_config`
  ADD COLUMN `category_enabled` char(1) DEFAULT '0' COMMENT '分类配置：0不启用 1启用' AFTER `layout_style`,
  ADD COLUMN `left_model_id` bigint(20) DEFAULT NULL COMMENT '左侧数据列表子模块ID' AFTER `category_enabled`,
  ADD COLUMN `right_model_id` bigint(20) DEFAULT NULL COMMENT '右侧数据列表孙模块ID' AFTER `left_model_id`;

CREATE TABLE IF NOT EXISTS `sys_lc_workbench_category` (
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
