-- 知识图谱成员表 (共建功能)
CREATE TABLE IF NOT EXISTS `kg_graph_member` (
  `id` bigint NOT NULL COMMENT '主键',
  `graph_id` bigint NOT NULL COMMENT '图谱ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(64) DEFAULT NULL COMMENT '用户名',
  `role` varchar(20) DEFAULT 'EDITOR' COMMENT '角色(ADMIN=管理员, EDITOR=编辑者, VIEWER=观察者)',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_graph_id` (`graph_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识图谱共建成员表';

-- 知识图谱课程关联表 (支持一图多课)
CREATE TABLE IF NOT EXISTS `kg_graph_course` (
  `id` bigint NOT NULL COMMENT '主键',
  `graph_id` bigint NOT NULL COMMENT '图谱ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_graph_id` (`graph_id`),
  KEY `idx_course_id` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识图谱课程关联表';
-- 1. 清理可能存在的冲突 ID
DELETE FROM sys_menu WHERE id BETWEEN 1800000000000000001 AND 1800000000000000040;

-- 2. 创建主目录：智慧教学平台
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000001, '智慧教学', 0, 10, 'thirdParty', NULL, 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(), '智慧教学平台主目录');

-- 3. 子菜单：知识图谱 (工作台)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000002, '知识图谱', 1800000000000000001, 1, 'kg', 'thirdParty/kg/index', 1, 0, 'C', '0', '0', 'ai:kg:list', 'tree-table', 'admin', sysdate(), '知识图谱管理');

-- 4. 子菜单：知识图谱广场 (预览页)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000031, '知识图谱广场', 1800000000000000001, 6, 'kgSquare', 'thirdParty/kg/Square', 1, 0, 'C', '0', '0', 'ai:kg:square', 'collection', 'admin', sysdate(), '图谱展示广场');

-- 5. 按钮级权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES 
(1800000000000000005, '图谱新增', 1800000000000000002, 1, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:add', '#', 'admin', sysdate(), '新增'),
(1800000000000000020, '图谱导入', 1800000000000000002, 5, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:import', '#', 'admin', sysdate(), '导入'),
(1800000000000000021, '图谱导出', 1800000000000000002, 6, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:export', '#', 'admin', sysdate(), '导出'),
(1800000000000000022, '共建管理', 1800000000000000002, 7, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:member', '#', 'admin', sysdate(), '成员管理'),
(1800000000000000023, '发布设置', 1800000000000000002, 8, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:publish', '#', 'admin', sysdate(), '状态设置');

-- 6. 其他 V3 子菜单 (可选：数字教员与助手)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES 
(1800000000000000003, '数字教员', 1800000000000000001, 2, 'dh', 'thirdParty/dh/index', 1, 0, 'C', '0', '0', 'ai:dh:list', 'peoples', 'admin', sysdate(), '数字教员'),
(1800000000000000004, '智能助手', 1800000000000000001, 3, 'assist', 'thirdParty/assist/index', 1, 0, 'C', '0', '0', 'ai:assist:list', 'chat', 'admin', sysdate(), '智能助手');
ALTER TABLE `kg_node` 
ADD COLUMN `node_type` varchar(50) DEFAULT NULL COMMENT '节点类型' AFTER `update_time`;
-- ----------------------------
-- 1、数字人模板表
-- ----------------------------
DROP TABLE IF EXISTS `dh_template`;
CREATE TABLE `dh_template` (
  `id`            bigint(20)      NOT NULL COMMENT '模板ID',
  `template_name` varchar(100)    NOT NULL COMMENT '模板名称',
  `template_type` varchar(20)     NOT NULL COMMENT '模板类型 (background=背景, intro_outro=片头片尾)',
  `url`           varchar(500)    NOT NULL COMMENT '资源URL',
  `preview_url`   varchar(500)    DEFAULT NULL COMMENT '预览图URL',
  `status`        tinyint(1)      DEFAULT '1' COMMENT '状态 (0=禁用, 1=启用)',
  `del_flag`      char(1)         DEFAULT '0' COMMENT '删除标志 (0=代表存在 2=代表删除)',
  `create_by`     varchar(64)     DEFAULT '' COMMENT '创建者',
  `create_time`   datetime        DEFAULT NULL COMMENT '创建时间',
  `update_by`     varchar(64)     DEFAULT '' COMMENT '更新者',
  `update_time`   datetime        DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数字人背景及片头片尾模板表';
