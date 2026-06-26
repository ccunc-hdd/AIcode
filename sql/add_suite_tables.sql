-- 1. 创建应用套件主表
DROP TABLE IF EXISTS `sys_suite`;
CREATE TABLE `sys_suite` (
  `id` bigint(20) NOT NULL COMMENT '套件ID，雪花ID',
  `suite_code` varchar(64) NOT NULL COMMENT '套件唯一编码（例如: suite_attendance）',
  `suite_name` varchar(128) NOT NULL COMMENT '套件名称',
  `suite_type` char(1) DEFAULT '0' COMMENT '套件类型：0混合型（统一格式）',
  `description` varchar(512) DEFAULT NULL COMMENT '套件描述',
  `icon` varchar(255) DEFAULT NULL COMMENT '展示图标',
  `owner_sub_app` varchar(64) DEFAULT NULL COMMENT '套件的最初研发子应用ID',
  `visibility` char(1) DEFAULT '0' COMMENT '可见范围：0公开，1私有，2白名单',
  `status` char(1) DEFAULT '0' COMMENT '套件状态：0草稿/待审核，1已发布，2下线',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标识：0正常，2删除',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_suite_code` (`suite_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用套件主表';

-- 2. 创建套件版本明细表
DROP TABLE IF EXISTS `sys_suite_version`;
CREATE TABLE `sys_suite_version` (
  `id` bigint(20) NOT NULL COMMENT '版本ID，雪花ID',
  `suite_id` bigint(20) NOT NULL COMMENT '关联套件表ID',
  `version_num` varchar(32) NOT NULL COMMENT '版本号（规范使用语义化版本，如 v1.0.0）',
  `front_package_path` varchar(512) DEFAULT NULL COMMENT '源码物理文件：前端Vue源码包存储路径（OSS/本地路径）',
  `db_script_path` varchar(512) NOT NULL COMMENT '数据库SQL脚本：包含表DDL的SQL存储路径（OSS/本地路径）',
  `metadata_path` varchar(512) DEFAULT NULL COMMENT '低代码元数据大JSON文件（含vue_source等大字段）的OSS/本地存储路径',
  `suite_metadata` varchar(2048) DEFAULT NULL COMMENT '轻量结构描述（如模型ID、页面编码列表等）；不包含大文本内容',
  `dependencies` varchar(512) DEFAULT NULL COMMENT '存储依赖的其他套件编码列表（JSON 数组格式，如 ["kq","salary"]）',
  `release_note` varchar(1024) DEFAULT NULL COMMENT '当前版本更新日志说明',
  `status` char(1) DEFAULT '0' COMMENT '状态：0正常可用，1已失效',
  `create_by` varchar(64) DEFAULT NULL COMMENT '发布人',
  `create_time` datetime DEFAULT NULL COMMENT '发布时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_suite_ver` (`suite_id`, `version_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套件版本明细表';

-- 3. 创建子应用套件关联安装表
DROP TABLE IF EXISTS `sys_suite_sub_app`;
CREATE TABLE `sys_suite_sub_app` (
  `id` bigint(20) NOT NULL COMMENT '安装ID，雪花ID',
  `sub_app_id` varchar(64) NOT NULL COMMENT '子应用唯一标识（对应动态数据源 Key / 租户ID）',
  `suite_id` bigint(20) NOT NULL COMMENT '关联套件ID',
  `current_version` varchar(32) NOT NULL COMMENT '当前正在运行的版本号',
  `install_status` char(1) DEFAULT '0' COMMENT '安装状态：0未安装，1安装中，2已安装，3安装失败',
  `error_message` text DEFAULT NULL COMMENT '物理安装/执行SQL报错时的异常堆栈记录',
  `install_time` datetime DEFAULT NULL COMMENT '首次安装成功时间',
  `update_time` datetime DEFAULT NULL COMMENT '最近更新升级时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_sub_suite` (`sub_app_id`, `suite_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='子应用套件关联安装表';

-- 4. 创建套件白名单允许访问的子应用表
DROP TABLE IF EXISTS `sys_suite_allowed_apps`;
CREATE TABLE `sys_suite_allowed_apps` (
  `id` bigint(20) NOT NULL COMMENT '主键ID，雪花ID',
  `suite_id` bigint(20) NOT NULL COMMENT '关联套件ID',
  `sub_app_id` varchar(64) NOT NULL COMMENT '可见子应用ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_suite_app` (`suite_id`, `sub_app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套件白名单允许访问的子应用表';

-- 5. 为 sys_lc_page_source 增加 is_customized 字段
-- 注意：如果该字段在运行SQL时已经存在，可能会报错，建议在Java中或者使用存储过程安全增加，这里提供增量SQL参考
-- ALTER TABLE `sys_lc_page_source` ADD COLUMN `is_customized` char(1) DEFAULT '0' COMMENT '是否已被子应用定制：0随套件升级覆盖，1已定制不自动覆盖' AFTER `vue_source`;

-- 6. 初始化菜单配置
DELETE FROM `sys_menu` WHERE `id` IN (2080, 2081, 2082, 2083, 2084, 2085, 2086, 2087, 2088, 2089);
-- (1) 套件管理 (挂在“低代码”(ID=5)下方，order_num=4)
INSERT INTO `sys_menu` VALUES (2080, '套件管理', 5, 4, 'suiteManage', 'lowCode/suite/manage/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:suite:manage', 'build', 'admin', NOW(), 'admin', NOW(), '应用套件管理后台', '0');
INSERT INTO `sys_menu` VALUES (2082, '套件新增', 2080, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:add', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2083, '套件修改', 2080, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:edit', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2084, '套件删除', 2080, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:remove', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2085, '套件发布', 2080, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:publish', '#', 'admin', NOW(), '', NULL, '', '0');

-- (2) 套件市场 (挂在“低代码”(ID=5)下方，order_num=5)
INSERT INTO `sys_menu` VALUES (2081, '套件市场', 5, 5, 'suiteMarket', 'lowCode/suite/market/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:suite:market', 'shopping', 'admin', NOW(), 'admin', NOW(), '应用套件市场', '0');
INSERT INTO `sys_menu` VALUES (2086, '套件安装', 2081, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:install', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2087, '套件升级', 2081, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:upgrade', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2088, '套件卸载', 2081, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:uninstall', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2089, '功能重构', 2081, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:refactor', '#', 'admin', NOW(), '', NULL, '', '0');
