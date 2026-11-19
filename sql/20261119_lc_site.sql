-- =============================================================
-- 多站点功能（先在 e86enb 应用中启用）
-- 执行库：应用库 db_e86enb（X-App-Id: e86enb）；主应用如需启用，在 base-ry 库同样执行
-- 内容：
--   1. 站点表 sys_lc_site（一个站点 = 一个单位 + 若干模块）
--   2. 系统管理菜单下「站点管理」及按钮权限
-- =============================================================

-- 1. 站点表
CREATE TABLE IF NOT EXISTS `sys_lc_site` (
  `id` bigint NOT NULL COMMENT '站点ID（雪花ID）',
  `site_code` varchar(50) NOT NULL COMMENT '站点编码（小写字母/数字/下划线，用于页面编码前缀）',
  `site_name` varchar(100) NOT NULL COMMENT '站点名称（管理端识别用）',
  `display_name` varchar(100) DEFAULT NULL COMMENT '站点显示名称（展示在头/底/首页，默认同站点名称）',
  `site_icon` varchar(500) DEFAULT NULL COMMENT '站点图标（logo 图片地址或系统文件ID）',
  `theme_color` varchar(20) DEFAULT '#1677ff' COMMENT '站点主题色（#RRGGBB，生成页面主色）',
  `slogan` varchar(200) DEFAULT NULL COMMENT '站点标语（首页横幅副标题）',
  `banner_image` varchar(500) DEFAULT NULL COMMENT '首页横幅背景图（图片地址或系统文件ID）',
  `unit_id` bigint NOT NULL COMMENT '所属单位ID（sys_dept.id，站点数据按该单位及子部门过滤）',
  `unit_name` varchar(100) DEFAULT NULL COMMENT '所属单位名称（冗余展示）',
  `model_ids` varchar(1000) NOT NULL COMMENT '所选模块ID（逗号分隔，sys_lc_model_table.id）',
  `gen_status` char(1) DEFAULT '0' COMMENT '生成状态（0未生成 1已生成）',
  `gen_time` datetime DEFAULT NULL COMMENT '最近一键生成时间',
  `home_page_code` varchar(64) DEFAULT NULL COMMENT '站点首页页面编码（预览地址使用）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '',
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT '',
  `update_time` datetime DEFAULT NULL,
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_site_code` (`site_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码站点表';

-- 2. 菜单：系统管理 → 站点管理
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`,
  `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
VALUES (2101190000000000001, '站点管理', 1, 12, 'site', 'system/site/index', 1, 0,
  'C', '0', '0', 'lowcode:site:list', 'monitor', 'admin', NOW(), '多站点管理：站点维护与一键生成')
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`),
  `parent_id` = VALUES(`parent_id`),
  `order_num` = VALUES(`order_num`),
  `path` = VALUES(`path`),
  `component` = VALUES(`component`),
  `menu_type` = VALUES(`menu_type`),
  `visible` = VALUES(`visible`),
  `status` = VALUES(`status`),
  `perms` = VALUES(`perms`),
  `icon` = VALUES(`icon`),
  `update_time` = NOW();

-- 3. 按钮权限：新增/修改/删除/一键生成
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`,
  `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
VALUES
  (2101190000000000002, '站点新增', 2101190000000000001, 1, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:add', '#', 'admin', NOW(), ''),
  (2101190000000000003, '站点修改', 2101190000000000001, 2, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:edit', '#', 'admin', NOW(), ''),
  (2101190000000000004, '站点删除', 2101190000000000001, 3, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:remove', '#', 'admin', NOW(), ''),
  (2101190000000000005, '站点一键生成', 2101190000000000001, 4, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:generate', '#', 'admin', NOW(), '')
ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`),
  `parent_id` = VALUES(`parent_id`),
  `order_num` = VALUES(`order_num`),
  `menu_type` = VALUES(`menu_type`),
  `visible` = VALUES(`visible`),
  `status` = VALUES(`status`),
  `perms` = VALUES(`perms`),
  `update_time` = NOW();
