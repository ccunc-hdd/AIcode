-- =========================================================================
-- 智慧教学与数字人平台 - 全量合并 SQL 脚本 (All-In-One)
-- 适用范围：知识图谱管理、共建共享、数字教员模型、AI 智能剪辑与文案工坊
-- 合并版本：v1 + v2 + v3 + v4 全量结构及菜单权限
-- =========================================================================

SET FOREIGN_KEY_CHECKS=0;

-- --------------------------------------------------------
-- 1. 核心表结构定义 (DDL)
-- --------------------------------------------------------

-- 1.1 知识图谱主表
DROP TABLE IF EXISTS `kg_graph`;
CREATE TABLE `kg_graph` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `course_id` bigint DEFAULT NULL COMMENT '关联课程ID',
  `graph_name` varchar(200) NOT NULL COMMENT '图谱名称',
  `subject_code` varchar(50) DEFAULT NULL COMMENT '学科代码',
  `description` text COMMENT '图谱描述',
  `publish_status` tinyint DEFAULT '0' COMMENT '发布状态(0-未发布, 1-已发布)',
  `source_graph_id` bigint DEFAULT NULL COMMENT '复制来源图谱ID',
  `visibility` tinyint DEFAULT '1' COMMENT '可见范围(1-私有, 2-单位内, 3-公开)',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识图谱主表';

-- 1.2 知识点节点表
DROP TABLE IF EXISTS `kg_node`;
CREATE TABLE `kg_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `graph_id` bigint NOT NULL COMMENT '所属图谱ID',
  `node_name` varchar(200) NOT NULL COMMENT '知识点名称',
  `description` text COMMENT '知识点描述(支持富文本)',
  `cognitive_dimension` varchar(50) DEFAULT NULL COMMENT '认知维度(记忆, 理解, 应用, 分析, 评价, 创造)',
  `teaching_goal` text COMMENT '教学目标',
  `parent_id` bigint DEFAULT '0' COMMENT '父节点ID(树形展示用)',
  `order_num` int DEFAULT '0' COMMENT '排序',
  `resource_count` int DEFAULT '0' COMMENT '挂载资源数量',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `node_type` varchar(50) DEFAULT NULL COMMENT '节点类型',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`),
  KEY `idx_graph_id` (`graph_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点节点表';

-- 1.3 知识点关系表
DROP TABLE IF EXISTS `kg_relation`;
CREATE TABLE `kg_relation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `graph_id` bigint NOT NULL COMMENT '所属图谱ID',
  `source_node_id` bigint NOT NULL COMMENT '起始节点ID',
  `target_node_id` bigint NOT NULL COMMENT '目标节点ID',
  `relation_type` varchar(50) NOT NULL COMMENT '关系类型(pre-前置, contain-包含, depend-依赖, parallel-并列)',
  `description` varchar(500) DEFAULT NULL COMMENT '关系描述',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_source_target` (`source_node_id`,`target_node_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点关系表';

-- 1.4 知识点资源关联表 (包含v1与v2高级版)
DROP TABLE IF EXISTS `kg_node_resource_ref`;
CREATE TABLE `kg_node_resource_ref` (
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

DROP TABLE IF EXISTS `kg_node_resource`;
CREATE TABLE `kg_node_resource` (
  `id` bigint(20) NOT NULL COMMENT 'ID',
  `node_id` bigint(20) NOT NULL COMMENT '知识节点ID',
  `resource_type` varchar(20) DEFAULT 'VIDEO' COMMENT '资源类型(VIDEO/IMAGE/PDF)',
  `resource_name` varchar(255) DEFAULT NULL COMMENT '资源名称',
  `resource_url` varchar(1000) DEFAULT NULL COMMENT '资源路径',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_node_id` (`node_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点资源关联表';

-- 1.5 异步任务管理表
DROP TABLE IF EXISTS `kg_task`;
CREATE TABLE `kg_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `task_type` varchar(50) NOT NULL COMMENT '任务类型(import, extract, render, asr)',
  `task_name` varchar(200) DEFAULT NULL COMMENT '任务名称/工程名称',
  `biz_id` varchar(100) DEFAULT NULL COMMENT '业务ID(如图谱ID或工程ID)',
  `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '任务状态(PENDING, RUNNING, SUCCESS, FAILED)',
  `progress` int DEFAULT '0' COMMENT '进度(0-100)',
  `input_params` text COMMENT '输入参数',
  `output_result` text COMMENT '输出结果/产物地址',
  `error_msg` text COMMENT '错误信息',
  `provider_task_id` varchar(100) DEFAULT NULL COMMENT '第三方厂商任务ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异步任务管理表';

-- 1.6 数字形象模型表
DROP TABLE IF EXISTS `dh_model`;
CREATE TABLE `dh_model` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `model_name` varchar(200) NOT NULL COMMENT '模型名称',
  `model_code` varchar(100) DEFAULT NULL COMMENT '厂商侧模型唯一ID',
  `avatar_url` varchar(500) DEFAULT NULL COMMENT '预览图/头像地址',
  `preview_url` varchar(500) DEFAULT NULL COMMENT '预览图/头像地址',
  `model_type` tinyint DEFAULT '1' COMMENT '模型类型(1-2D真人, 2-3D卡通)',
  `gender` tinyint DEFAULT '0' COMMENT '性别(0-未知, 1-男, 2-女)',
  `voice_id` varchar(100) DEFAULT NULL COMMENT '默认关联音色ID',
  `status` tinyint DEFAULT '1' COMMENT '状态(0-禁用, 1-启用, 2-训练中)',
  `provider` varchar(50) DEFAULT 'aliyun' COMMENT '厂商标识',
  `provider_model_id` varchar(100) DEFAULT NULL COMMENT '厂商侧模型唯一ID',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数字形象模型表';

-- 1.7 创课工程表 (数字人视频剪辑工程)
DROP TABLE IF EXISTS `dc_project`;
CREATE TABLE `dc_project` (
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

-- 1.8 场景分镜表 (工程下的分段编辑)
DROP TABLE IF EXISTS `dc_scene`;
CREATE TABLE `dc_scene` (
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

-- 1.9 知识图谱共建成员表
DROP TABLE IF EXISTS `kg_graph_member`;
CREATE TABLE `kg_graph_member` (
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

-- 1.10 知识图谱课程关联表 (一图多课)
DROP TABLE IF EXISTS `kg_graph_course`;
CREATE TABLE `kg_graph_course` (
  `id` bigint NOT NULL COMMENT '主键',
  `graph_id` bigint NOT NULL COMMENT '图谱ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_graph_id` (`graph_id`),
  KEY `idx_course_id` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识图谱课程关联表';

-- 1.11 数字人模板表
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


-- --------------------------------------------------------
-- 2. 菜单与权限数据配置 (DML)
-- --------------------------------------------------------

-- 2.1 清理原数字人与教学平台菜单 ID 段冲突数据 (1800000000000000001 - 1800000000000000040)
DELETE FROM sys_menu WHERE id BETWEEN 1800000000000000001 AND 1800000000000000040;

-- 2.2 创建主目录菜单：智慧教学 (id: 1800000000000000001)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000001, '智慧教学', 0, 10, 'thirdParty', NULL, 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(), '智慧教学平台主目录');

-- 2.3 子菜单定义
-- 2.3.1 知识图谱 (id: 1800000000000000002)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000002, '知识图谱', 1800000000000000001, 1, 'kg', 'thirdParty/kg/index', 1, 0, 'C', '0', '0', 'ai:kg:list', 'tree-table', 'admin', sysdate(), '知识图谱管理');

-- 2.3.2 数字教员 (id: 1800000000000000003)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000003, '数字教员', 1800000000000000001, 2, 'dh', 'thirdParty/dh/index', 1, 0, 'C', '0', '0', 'ai:dh:list', 'peoples', 'admin', sysdate(), '数字教员形象克隆及视频合成管理');

-- 2.3.3 智能助手 (id: 1800000000000000004)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000004, '智能助手', 1800000000000000001, 3, 'assist', 'thirdParty/assist/index', 1, 0, 'C', '0', '0', 'ai:assist:list', 'chat', 'admin', sysdate(), '大模型RAG对话及任务管理中心');

-- 2.3.4 音视频剪辑工坊 (id: 1800000000000000027)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000027, '音视频剪辑工坊', 1800000000000000001, 4, 'editor', 'thirdParty/assist/MediaEditorPanel', 1, 0, 'C', '1', '0', 'ai:assist:editor', 'video-camera', 'admin', sysdate(), '专业级多轨AI智能音视频编辑器');

-- 2.3.5 内容安全审核 (id: 1800000000000000030)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000030, '内容安全审核', 1800000000000000001, 5, 'security', 'thirdParty/security/index', 1, 0, 'C', '0', '0', 'ai:security:audit', 'shield', 'admin', sysdate(), '阿里云内容防黄合规安全审核日志面板');

-- 2.3.6 知识图谱广场 (id: 1800000000000000031)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000031, '知识图谱广场', 1800000000000000001, 6, 'kgSquare', 'thirdParty/kg/Square', 1, 0, 'C', '0', '0', 'ai:kg:square', 'collection', 'admin', sysdate(), '公开浏览已发布的精品知识图谱资产');


-- 2.4 按钮级细粒度权限按钮
-- 2.4.1 知识图谱 (id: 1800000000000000002) 的相关权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES 
(1800000000000000005, '图谱新增', 1800000000000000002, 1, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:add', '#', 'admin', sysdate(), '新增知识图谱'),
(1800000000000000006, '图谱复制', 1800000000000000002, 2, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:copy', '#', 'admin', sysdate(), '快速克隆/生成新图谱'),
(1800000000000000007, '资源绑定', 1800000000000000002, 3, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:resource', '#', 'admin', sysdate(), '知识节点附件资源文件挂载绑定'),
(1800000000000000020, '图谱导入', 1800000000000000002, 4, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:import', '#', 'admin', sysdate(), '一键导入Excel或XMind图谱文件'),
(1800000000000000021, '图谱导出', 1800000000000000002, 5, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:export', '#', 'admin', sysdate(), '图谱及节点关系批量数据导出'),
(1800000000000000022, '共建管理', 1800000000000000002, 6, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:member', '#', 'admin', sysdate(), '配置知识图谱协同共建团队成员'),
(1800000000000000023, '发布设置', 1800000000000000002, 7, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:publish', '#', 'admin', sysdate(), '一键跨单位发布图谱至广场共享');

-- 2.4.2 数字教员 (id: 1800000000000000003) 的相关权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES 
(1800000000000000008, '视频渲染', 1800000000000000003, 1, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:render', '#', 'admin', sysdate(), '提交数字人合成分镜及渲染工程'),
(1800000000000000024, '专属声纹定制', 1800000000000000003, 2, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:train', '#', 'admin', sysdate(), '数字教员专属声纹和形象深度定制克隆'),
(1800000000000000025, '录播变身重制', 1800000000000000003, 3, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:remix', '#', 'admin', sysdate(), '原有音视频中数字人形象快速替换与人声克隆重构'),
(1800000000000000026, '智能文案生成', 1800000000000000003, 4, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:script', '#', 'admin', sysdate(), '基于大模型AI生成播报剧本及大纲');

-- 2.4.3 智能助手 (id: 1800000000000000004) 的相关权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES 
(1800000000000000028, '智能课件挂载', 1800000000000000004, 1, '#', '', 1, 0, 'F', '0', '0', 'ai:assist:resource', '#', 'admin', sysdate(), '大模型驱动智能推荐挂载'),
(1800000000000000029, '智能出题机', 1800000000000000004, 2, '#', '', 1, 0, 'F', '0', '0', 'ai:assist:exam', '#', 'admin', sysdate(), '大模型围绕特定知识点自动命题和批改');

SET FOREIGN_KEY_CHECKS=1;
