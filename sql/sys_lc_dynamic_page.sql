-- ----------------------------
-- 1. 页面源码表 sys_lc_page_source
-- ----------------------------
DROP TABLE IF EXISTS `sys_lc_page_source`;
CREATE TABLE `sys_lc_page_source` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `page_code` varchar(64) NOT NULL COMMENT '页面编码',
  `page_name` varchar(64) NOT NULL COMMENT '页面名称',
  `vue_source` longtext NOT NULL COMMENT 'Vue源码',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_page_code` (`page_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码-页面源码表';

-- ----------------------------
-- 2. 页面版本表 sys_lc_page_version
-- ----------------------------
DROP TABLE IF EXISTS `sys_lc_page_version`;
CREATE TABLE `sys_lc_page_version` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `page_code` varchar(64) NOT NULL COMMENT '页面编码',
  `version_num` varchar(32) NOT NULL COMMENT '版本号',
  `module_path` varchar(255) NOT NULL COMMENT '模块相对路径',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1废弃）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_code_version` (`page_code`, `version_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码-页面版本表';

-- ----------------------------
-- 3. 页面注册表 sys_lc_page_registry
-- ----------------------------
DROP TABLE IF EXISTS `sys_lc_page_registry`;
CREATE TABLE `sys_lc_page_registry` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `page_code` varchar(64) NOT NULL COMMENT '页面编码',
  `route_path` varchar(255) NOT NULL COMMENT '路由访问路径',
  `current_version` varchar(32) NOT NULL COMMENT '当前版本',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_route_path` (`route_path`),
  UNIQUE KEY `idx_page_code` (`page_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码-页面注册表';

-- ----------------------------
-- 4. 灰度发布策略表 sys_lc_page_publish_strategy
-- ----------------------------
DROP TABLE IF EXISTS `sys_lc_page_publish_strategy`;
CREATE TABLE `sys_lc_page_publish_strategy` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `page_code` varchar(64) NOT NULL COMMENT '页面编码',
  `version_num` varchar(32) NOT NULL COMMENT '版本号',
  `rule_content` varchar(500) NOT NULL COMMENT '灰度发布规则（如：role=admin）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码-页面发布策略表';
