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
  `page_id` BIGINT(20) NOT NULL COMMENT '页面ID',
  `table_name` VARCHAR(255) NOT NULL COMMENT '物理表名',
  `table_alias` VARCHAR(50) COMMENT '表别名',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_page_id` (`page_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码页面-物理表关联表';
