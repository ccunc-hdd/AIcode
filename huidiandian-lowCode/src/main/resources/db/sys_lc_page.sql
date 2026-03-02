-- 低代码页面表
CREATE TABLE IF NOT EXISTS `sys_lc_page` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '页面ID',
  `page_name` VARCHAR(255) NOT NULL COMMENT '页面名称',
  `page_path` VARCHAR(255) NOT NULL COMMENT '页面路径',
  `page_code` VARCHAR(50) NOT NULL COMMENT '页面代码',
  `schema` TEXT COMMENT '页面配置',
  `status` INT(1) DEFAULT 1 COMMENT '状态：0禁用，1启用',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_page_code` (`page_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码页面表';

-- 低代码页面-物理表关联表
CREATE TABLE IF NOT EXISTS `sys_lc_page_table` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `form_id` VARCHAR(50) NOT NULL COMMENT 'Amis表单组件ID或KEY',
  `table_name` VARCHAR(255) NOT NULL COMMENT '物理表名',
  `is_main` TINYINT(1) DEFAULT 0 COMMENT '是否为主表',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_by` VARCHAR(50) COMMENT '创建人',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` VARCHAR(50) COMMENT '更新人',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_form_id` (`form_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码页面-物理表关联表';

-- ----------------------------
-- 字典类型表数据提取 (sys_dict_type)
-- ----------------------------
INSERT INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES ('支持的MySQL类型', 'lc_mysql_type', '0', 'admin', sysdate(), '', null, '低代码支持的MySQL字段类型映射');
INSERT INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES ('Amis组件类型映射', 'lc_amis_to_mysql_type', '0', 'admin', sysdate(), '', null, 'Amis组件类型到MySQL类型的映射');

-- ----------------------------
-- 字典数据表数据提取 (sys_dict_data)
-- ----------------------------
-- MySQL 类型映射数据
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (1, 'VARCHAR', 'VARCHAR(255)', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (2, 'INT', 'INT', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (3, 'BIGINT', 'BIGINT', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (4, 'TINYINT', 'TINYINT', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (5, 'DATETIME', 'DATETIME', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (6, 'DATE', 'DATE', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (7, 'TIME', 'TIME', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (8, 'DECIMAL', 'DECIMAL(10,2)', 'lc_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (9, 'TEXT', 'TEXT', 'lc_mysql_type', '0', 'admin', sysdate());

-- Amis 组件类型到 MySQL 类型映射数据
-- 基础文本类
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (1, 'input-text', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (2, 'textarea', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (3, 'input-rich-text', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (4, 'editor', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (5, 'diff-editor', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 数字类
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (6, 'input-number', 'INT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (7, 'input-rating', 'INT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 布尔/开关类
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (8, 'switch', 'TINYINT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (9, 'checkbox', 'TINYINT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 日期时间类
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (10, 'input-date', 'DATE', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (11, 'input-datetime', 'DATETIME', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (12, 'input-time', 'TIME', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (13, 'input-date-range', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 选择类
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (14, 'select', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (15, 'picker', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (16, 'radios', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (17, 'checkboxes', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (18, 'input-tree', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (19, 'chained-select', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (20, 'button-group-select', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (21, 'list-select', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (22, 'transfer-picker', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (23, 'tabs-transfer', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (24, 'transfer', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (25, 'input-city', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (26, 'nested-select', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 附件/媒体类
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (27, 'input-excel', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (28, 'input-image', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (29, 'input-file', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 特殊业务组件
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (30, 'input-color', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (31, 'input-repeat', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (32, 'input-range', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (33, 'input-signature', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (34, 'uuid', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (35, 'location-picker', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (36, 'input-kv', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (37, 'input-tag', 'VARCHAR', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
-- 复杂容器/子表单组件
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (38, 'combo', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES (39, 'input-sub-form', 'TEXT', 'lc_amis_to_mysql_type', '0', 'admin', sysdate());
