-- 1. 知识图谱主表
CREATE TABLE IF NOT EXISTS `kg_graph` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `course_id` bigint DEFAULT NULL COMMENT '关联课程ID',
  `graph_name` varchar(200) NOT NULL COMMENT '图谱名称',
  `subject_code` varchar(50) DEFAULT NULL COMMENT '学科代码',
  `description` text COMMENT '图谱描述',
  `publish_status` tinyint DEFAULT '0' COMMENT '发布状态(0-未发布, 1-已发布)',
  `visibility` tinyint DEFAULT '1' COMMENT '可见范围(1-私有, 2-单位内, 3-公开)',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识图谱主表';

-- 2. 知识点节点表
CREATE TABLE IF NOT EXISTS `kg_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `graph_id` bigint NOT NULL COMMENT '所属图谱ID',
  `node_name` varchar(200) NOT NULL COMMENT '知识点名称',
  `description` text COMMENT '知识点描述(支持富文本)',
  `cognitive_dimension` varchar(50) DEFAULT NULL COMMENT '认知维度(记忆, 理解, 应用, 分析, 评价, 创造)',
  `teaching_goal` text COMMENT '教学目标',
  `parent_id` bigint DEFAULT '0' COMMENT '父节点ID(树形展示用)',
  `order_num` int DEFAULT '0' COMMENT '排序',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`id`),
  KEY `idx_graph_id` (`graph_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点节点表';

-- 3. 知识点关系表
CREATE TABLE IF NOT EXISTS `kg_relation` (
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

-- 4. 知识点资源关联表
CREATE TABLE IF NOT EXISTS `kg_node_resource_ref` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `node_id` bigint NOT NULL COMMENT '知识点ID',
  `resource_id` bigint NOT NULL COMMENT '资源ID(视频/课件/试题ID)',
  `resource_type` varchar(50) NOT NULL COMMENT '资源类型(video, ppt, question, activity)',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_node_resource` (`node_id`,`resource_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点资源关联表';

-- 5. 异步任务表
CREATE TABLE IF NOT EXISTS `kg_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `task_type` varchar(50) NOT NULL COMMENT '任务类型(import, extract, render, asr)',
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

-- 6. 数字形象模型表
CREATE TABLE IF NOT EXISTS `dh_model` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `model_name` varchar(200) NOT NULL COMMENT '模型名称',
  `avatar_url` varchar(500) DEFAULT NULL COMMENT '预览图/头像地址',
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


-- 1. 创建主目录：智慧教学平台 (Snowflake ID: 1800000000000000001)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000001, '智慧教学', 0, 10, 'thirdParty', NULL, 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(), '智慧教学平台主目录');

-- 2. 创建子菜单：知识图谱管理 (Snowflake ID: 1800000000000000002)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000002, '知识图谱', 1800000000000000001, 1, 'kg', 'thirdParty/kg/index', 1, 0, 'C', '0', '0', 'ai:kg:list', 'tree-table', 'admin', sysdate(), '知识图谱及节点管理');

-- 3. 创建子菜单：数字教员形象 (Snowflake ID: 1800000000000000003)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000003, '数字教员', 1800000000000000001, 2, 'dh', 'thirdParty/dh/index', 1, 0, 'C', '0', '0', 'ai:dh:list', 'peoples', 'admin', sysdate(), '数字人模型形象管理');

-- 4. 创建子菜单：AI 教学助手 (Snowflake ID: 1800000000000000004)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000004, '智能助手', 1800000000000000001, 3, 'assist', 'thirdParty/assist/index', 1, 0, 'C', '0', '0', 'ai:assist:list', 'chat', 'admin', sysdate(), 'RAG问答与任务监控中心');

-- 5. 权限按钮级（Snowflake ID: 1800000000000000005）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000005, '图谱新增', 1800000000000000002, 1, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:add', '#', 'admin', sysdate(), '知识图谱新增权限');
