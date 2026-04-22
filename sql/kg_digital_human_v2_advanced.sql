
-- ----------------------------
-- 1. 知识点资源关联表 (支持挂载视频、课件、题目)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `kg_node_resource_ref` (
  `id` bigint NOT NULL COMMENT '主键',
  `node_id` bigint NOT NULL COMMENT '知识点ID',
  `resource_type` varchar(20) DEFAULT NULL COMMENT '资源类型(video, doc, exercise, link)',
  `resource_name` varchar(255) DEFAULT NULL COMMENT '资源名称',
  `resource_url` varchar(500) DEFAULT NULL COMMENT '资源地址/内容',
  `order_num` int DEFAULT '0' COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_node_id` (`node_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点资源关联表';

-- ----------------------------
-- 2. 创课工程表 (数字人视频剪辑工程)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_project` (
  `id` bigint NOT NULL COMMENT '主键',
  `project_name` varchar(100) NOT NULL COMMENT '工程名称',
  `node_id` bigint DEFAULT NULL COMMENT '关联知识点',
  `model_id` bigint DEFAULT NULL COMMENT '关联数字人形象',
  `video_config` json DEFAULT NULL COMMENT '全局配置(字幕、背景、分辨率)',
  `status` tinyint DEFAULT '0' COMMENT '状态(0-草稿, 1-合成中, 2-已完成, 3-失败)',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` char(1) DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数字人创课工程表';

-- ----------------------------
-- 3. 场景分镜表 (工程下的分段编辑)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_scene` (
  `id` bigint NOT NULL COMMENT '主键',
  `project_id` bigint NOT NULL COMMENT '工程ID',
  `scene_name` varchar(100) DEFAULT NULL COMMENT '场景名称',
  `content_text` text COMMENT '播报文本/脚本',
  `background_url` varchar(500) DEFAULT NULL COMMENT '背景图/视频地址',
  `audio_url` varchar(500) DEFAULT NULL COMMENT '驱动音频',
  `order_num` int DEFAULT '0' COMMENT '顺序',
  `style_config` json DEFAULT NULL COMMENT '单场景样式',
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='创课场景片段表';

-- ----------------------------
-- 4. 字段增补 (对原有表进行增强)
-- ----------------------------
-- 为节点表增加资源计数统计，方便前端直接显示“是否有资源”
ALTER TABLE `kg_node` ADD COLUMN `resource_count` int DEFAULT 0 COMMENT '挂载资源数量' AFTER `order_num`;
-- 为图谱增加复制来源记录
ALTER TABLE `kg_graph` ADD COLUMN `source_graph_id` bigint DEFAULT NULL COMMENT '复制来源图谱ID' AFTER `publish_status`;


-- ----------------------------
-- 5. 菜单权限增补 SQL (雪花ID版)
-- ----------------------------
-- 5.1 增加“复制图谱”按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000006, '图谱复制', 1800000000000000002, 3, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:copy', '#', 'admin', sysdate(), '知识图谱克隆权限');

-- 5.2 增加“资源管理”按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000007, '资源绑定', 1800000000000000002, 4, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:resource', '#', 'admin', sysdate(), '知识点资源绑定权限');

-- 5.3 增加“创课工程”按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000008, '视频渲染', 1800000000000000003, 1, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:render', '#', 'admin', sysdate(), '提交视频合成权限');
-- 创建知识点资源关联表
CREATE TABLE IF NOT EXISTS `kg_node_resource` (
  `id` bigint(20) NOT NULL  COMMENT 'ID',
  `node_id` bigint(20) NOT NULL COMMENT '知识节点ID',
  `resource_type` varchar(20) DEFAULT 'VIDEO' COMMENT '资源类型(VIDEO/IMAGE/PDF)',
  `resource_name` varchar(255) DEFAULT NULL COMMENT '资源名称',
  `resource_url` varchar(1000) DEFAULT NULL COMMENT '资源路径',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_node_id` (`node_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点资源关联表';
-- 1. 为 dh_model 表增加缺失的字段
ALTER TABLE `dh_model` ADD COLUMN `model_code` varchar(100) DEFAULT NULL COMMENT '厂商侧模型唯一ID' AFTER `model_name`;
ALTER TABLE `dh_model` ADD COLUMN `preview_url` varchar(500) DEFAULT NULL COMMENT '预览图/头像地址' AFTER `model_type`;

-- 2. (可选) 如果您之前有测试数据，可以运行以下命令迁移数据
UPDATE `dh_model` SET `model_code` = `provider_model_id` WHERE `model_code` IS NULL;
UPDATE `dh_model` SET `preview_url` = `avatar_url` WHERE `preview_url` IS NULL;

-- 3. 异步任务表增加任务名称字段
ALTER TABLE `kg_task` ADD COLUMN `task_name` varchar(200) DEFAULT NULL COMMENT '任务名称/工程名称' AFTER `task_type`;
