-- 低代码模型表（元数据管理）
CREATE TABLE IF NOT EXISTS `sys_lc_model_table` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '模型表ID',
  `table_name` VARCHAR(100) NOT NULL COMMENT '物理表名称(如: gen_t_user)',
  `table_comment` VARCHAR(255) DEFAULT NULL COMMENT '表描述',
  `create_by` VARCHAR(64) DEFAULT '' COMMENT '创建者',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` VARCHAR(64) DEFAULT '' COMMENT '更新者',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_table_name` (`table_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码模型表元数据';

-- 低代码模型列（字段定义）
CREATE TABLE IF NOT EXISTS `sys_lc_model_column` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '模型列ID',
  `table_id` BIGINT(20) NOT NULL COMMENT '归属模型表ID',
  `column_name` VARCHAR(100) NOT NULL COMMENT '列名称(物理字段名)',
  `column_comment` VARCHAR(255) DEFAULT NULL COMMENT '列描述(中文)',
  `column_type` VARCHAR(100) NOT NULL COMMENT '物理字段类型(如: varchar(255))',
  `component_type` VARCHAR(100) NOT NULL COMMENT '前端表单组件类型(如: input-text)',
  `is_required` TINYINT(1) DEFAULT 0 COMMENT '是否必填（1是，0否）',
  `is_list` TINYINT(1) DEFAULT 1 COMMENT '是否列表显示（1是，0否）',
  `is_query` TINYINT(1) DEFAULT 0 COMMENT '是否查询字段（1是，0否）',
  `query_type` VARCHAR(50) DEFAULT 'EQ' COMMENT '查询方式（等于、不等于、大于、小于、范围）',
  `dict_type` VARCHAR(100) DEFAULT '' COMMENT '字典类型',
  `create_by` VARCHAR(64) DEFAULT '' COMMENT '创建者',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` VARCHAR(64) DEFAULT '' COMMENT '创建者',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_unique` TINYINT(1) DEFAULT 0 COMMENT '是否唯一（1是，0否）',
  PRIMARY KEY (`id`),
  KEY `idx_table_id` (`table_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码模型字段元数据';
