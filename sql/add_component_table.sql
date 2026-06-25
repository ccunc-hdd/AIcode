-- 1. 创建组件管理元数据表
CREATE TABLE IF NOT EXISTS `sys_lc_component` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '组件ID',
  `component_name` varchar(100) NOT NULL COMMENT '组件中文名',
  `component_code` varchar(100) NOT NULL COMMENT '组件编码/标签名 (例如 LcForm)',
  `category` varchar(50) NOT NULL COMMENT '分类 (layout布局, basic基础, advanced高级, data数据)',
  `icon` varchar(100) DEFAULT NULL COMMENT '图标样式',
  `description` varchar(500) DEFAULT NULL COMMENT '组件简介',
  `doc_content` text DEFAULT NULL COMMENT '组件使用详细说明 (Markdown格式)',
  `status` char(1) DEFAULT '0' COMMENT '状态 (0正常 1停用)',
  `order_num` int DEFAULT '0' COMMENT '排序',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT '' COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_component_code` (`component_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码组件管理表';

-- 2. 插入菜单配置
-- (1) 组件管理 (管理后台) - 挂载到“低代码”(ID=5)下方，order_num=3
DELETE FROM `sys_menu` WHERE `id` IN (2070, 2072, 2073, 2074, 2075);
INSERT INTO `sys_menu` VALUES (2070, '组件管理', 5, 3, 'component', 'lowCode/component/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:component:list', 'code-solid', 'admin', NOW(), 'admin', NOW(), '组件管理管理端', '0');
INSERT INTO `sys_menu` VALUES (2072, '组件查询', 2070, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:component:query', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2073, '组件新增', 2070, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:component:add', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2074, '组件修改', 2070, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:component:edit', '#', 'admin', NOW(), '', NULL, '', '0');
INSERT INTO `sys_menu` VALUES (2075, '组件删除', 2070, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:component:remove', '#', 'admin', NOW(), '', NULL, '', '0');

-- (2) 组件查询 (实施展示端) - 挂载到“AI辅助”(ID=2058)下方，order_num=3
DELETE FROM `sys_menu` WHERE `id` IN (2071, 2076);
INSERT INTO `sys_menu` VALUES (2071, '组件查询', 2058, 3, 'componentQuery', 'ai/component/index', NULL, '', 1, 0, 'C', '0', '0', 'ai:component:list', 'search', 'admin', NOW(), 'admin', NOW(), '实施人员组件查询端', '0');
INSERT INTO `sys_menu` VALUES (2076, '组件查询按钮', 2071, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'ai:component:query', '#', 'admin', NOW(), '', NULL, '', '0');
