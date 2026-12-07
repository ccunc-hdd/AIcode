-- ==========================================
-- 智能体设计与应用模块建表脚本
-- 日期：2026-11-11
-- 模块：ai-agent (huidiandian-ai)
-- ==========================================

-- ----------------------------
-- 智能体主表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_info`;
CREATE TABLE `ai_agent_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体名称',
  `agent_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体编码（唯一标识）',
  `agent_description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '智能体功能简介',
  `agent_category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '智能体类别（业务助手、数据分析、流程审批等）',
  `app_id` bigint NOT NULL COMMENT '所属应用系统ID',
  `subsystem_id` bigint NOT NULL COMMENT '所属子系统ID',
  `related_modules` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联模块（JSON数组）',
  `related_pages` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联页面（JSON数组，存储页面ID列表）',
  `is_key_page` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '是否重点页面关联的智能体（0否 1是）',
  `octop_agent_id` bigint NULL DEFAULT NULL COMMENT 'OCTOP系统中的智能体ID',
  `octop_agent_expert_id` bigint NULL DEFAULT NULL COMMENT 'OCTOP专家模板ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT草稿 / DESIGNED已设计 / BUILT已构建 / RUNNING运行中 / STOPPED已停止',
  `icon` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '智能体图标',
  `priority` int NULL DEFAULT 0 COMMENT '优先级',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_agent_code`(`agent_code` ASC) USING BTREE,
  INDEX `idx_app_subsystem`(`app_id` ASC, `subsystem_id` ASC) USING BTREE,
  INDEX `idx_octop_agent_id`(`octop_agent_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体主表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体需求分析表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_requirement`;
CREATE TABLE `ai_agent_requirement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `agent_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体名称（冗余）',
  `app_id` bigint NOT NULL COMMENT '所属应用系统ID',
  `subsystem_id` bigint NOT NULL COMMENT '所属子系统ID',
  `subsystem_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '子系统名称（冗余）',
  `module_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联模块名称',
  `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联页面名称',
  `is_key_page` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '是否重点页面关联（0否 1是）',
  `function_summary` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '智能体功能简介',
  `design_summary` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '智能体设计概要',
  `prompt_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '提示词设计概要',
  `skill_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'Skill技能设计概要',
  `mcp_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MCP工具设计概要',
  `knowledge_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '知识库文件设计概要',
  `requirement_doc_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '需求分析文档存储地址',
  `analysis_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'PENDING' COMMENT '分析状态：PENDING待分析 / ANALYZING分析中 / COMPLETED已完成 / FAILED失败',
  `source_doc_refs` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '参考的子系统需求文档列表（JSON）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_id`(`agent_id` ASC) USING BTREE,
  INDEX `idx_app_subsystem`(`app_id` ASC, `subsystem_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体需求分析表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体详细设计表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_design`;
CREATE TABLE `ai_agent_design` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `design_version` int NULL DEFAULT 1 COMMENT '设计版本号',
  `design_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'DRAFT' COMMENT '设计状态：DRAFT草稿 / PUBLISHED已发布',
  `prompt_role` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '角色设定（Persona）',
  `prompt_system` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '系统提示词（System Prompt）',
  `prompt_welcome` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '欢迎语',
  `prompt_quick_prompts` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '快捷提问列表（JSON数组）',
  `config_model` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '默认使用的模型',
  `config_mbti` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MBTI人格类型',
  `config_temperature` decimal(3, 2) NULL DEFAULT 0.70 COMMENT '温度参数',
  `config_max_tokens` int NULL DEFAULT 4096 COMMENT '最大Token数',
  `config_hitl_policy` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'ask' COMMENT '人机协作策略：ask需审批 / allow_all自动通过',
  `workspace_manifest` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'Workspace目录清单（JSON）',
  `workspace_soul_md` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'SOUL.md 内容',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_id_version`(`agent_id` ASC, `design_version` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体详细设计表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体Skill技能表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_skill`;
CREATE TABLE `ai_agent_skill` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `skill_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '技能名称',
  `skill_slug` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '技能标识（slug）',
  `skill_description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '技能说明',
  `skill_source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'CUSTOM' COMMENT '来源：BUILTIN内置 / CUSTOM自定义 / HUB市场安装',
  `skill_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'SKILL' COMMENT '类型：SKILL单个技能 / PACKAGE技能包',
  `skill_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'SKILL.md完整内容',
  `octop_skill_slug` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'OCTOP中的技能slug',
  `octop_package_id` bigint NULL DEFAULT NULL COMMENT 'OCTOP技能包ID',
  `enabled` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '是否启用（0否 1是）',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_id`(`agent_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体Skill技能表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体MCP工具表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_mcp`;
CREATE TABLE `ai_agent_mcp` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `mcp_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'MCP工具名称',
  `mcp_description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'MCP工具说明',
  `mcp_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'HTTP' COMMENT '传输类型：HTTP / STDIO / STREAMABLE_HTTP',
  `mcp_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'MCP服务地址',
  `mcp_command` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '启动命令（STDIO类型）',
  `mcp_args` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '启动参数（JSON数组）',
  `mcp_env` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '环境变量（JSON对象）',
  `mcp_tools` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'MCP提供的工具列表（JSON）',
  `backend_api_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联慧点点后端API路径前缀',
  `backend_api_methods` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联的HTTP方法（逗号分隔）',
  `auth_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'TOKEN' COMMENT '认证方式：TOKEN / NONE',
  `octop_mcp_server_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'OCTOP中注册的MCP Server名称',
  `enabled` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '是否启用（0否 1是）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_id`(`agent_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体MCP工具表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体知识库表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_knowledge`;
CREATE TABLE `ai_agent_knowledge` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `knowledge_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '知识库文件名称',
  `knowledge_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'MARKDOWN' COMMENT '文件类型：MARKDOWN / PDF / DOCX / TEXT / JSON',
  `knowledge_category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件分类：业务规则 / 操作手册 / 数据字典 / 接口文档',
  `knowledge_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '文件内容（文本类型存储实际内容）',
  `knowledge_file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件存储路径',
  `knowledge_file_size` bigint NULL DEFAULT 0 COMMENT '文件大小（字节）',
  `knowledge_file_hash` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文件SHA256哈希',
  `octop_knowledge_base_id` varchar(64) NULL DEFAULT NULL COMMENT 'OCTOP知识库ID（ULID字符串）',
  `octop_knowledge_doc_id` varchar(64) NULL DEFAULT NULL COMMENT 'OCTOP知识库文档ID（ULID字符串）',
  `octop_embedding_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'PENDING' COMMENT '向量化状态：PENDING / PROCESSING / COMPLETED / FAILED',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_id`(`agent_id` ASC) USING BTREE,
  INDEX `idx_octop_kb_id`(`octop_knowledge_base_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体知识库表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体构建记录表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_build`;
CREATE TABLE `ai_agent_build` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `build_version` int NULL DEFAULT 1 COMMENT '构建版本号',
  `build_trigger` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'MANUAL' COMMENT '触发方式：MANUAL手动 / AUTO自动',
  `build_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'PENDING' COMMENT '构建状态：PENDING / BUILDING / SUCCESS / FAILED / CANCELLED',
  `octop_agent_id` bigint NULL DEFAULT NULL COMMENT 'OCTOP智能体ID',
  `octop_agent_created` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT 'OCTOP智能体是否已创建',
  `octop_skills_configured` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '技能是否已配置',
  `octop_mcp_configured` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT 'MCP是否已配置',
  `octop_knowledge_uploaded` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '知识库是否已上传',
  `build_start_time` datetime NULL DEFAULT NULL COMMENT '构建开始时间',
  `build_end_time` datetime NULL DEFAULT NULL COMMENT '构建结束时间',
  `build_duration_ms` bigint NULL DEFAULT 0 COMMENT '构建耗时（毫秒）',
  `build_log` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '构建日志',
  `build_error_msg` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '错误信息',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_id`(`agent_id` ASC) USING BTREE,
  INDEX `idx_build_status`(`build_status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体构建记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体运行监测表
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_monitor`;
CREATE TABLE `ai_agent_monitor` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `octop_agent_id` bigint NOT NULL COMMENT 'OCTOP智能体ID',
  `agent_state` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'IDLE' COMMENT '运行状态：IDLE空闲 / ACTIVE运行中 / ERROR异常',
  `last_check_time` datetime NULL DEFAULT NULL COMMENT '最近一次检查时间',
  `last_error_msg` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '最近一次错误信息',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `total_calls` int NULL DEFAULT 0 COMMENT '当日总调用次数',
  `successful_calls` int NULL DEFAULT 0 COMMENT '当日成功调用次数',
  `failed_calls` int NULL DEFAULT 0 COMMENT '当日失败调用次数',
  `total_tokens_in` bigint NULL DEFAULT 0 COMMENT '当日输入Token总数',
  `total_tokens_out` bigint NULL DEFAULT 0 COMMENT '当日输出Token总数',
  `avg_response_ms` bigint NULL DEFAULT 0 COMMENT '当日平均响应时间（毫秒）',
  `tools_called_count` int NULL DEFAULT 0 COMMENT '当日MCP工具调用次数',
  `knowledge_hits_count` int NULL DEFAULT 0 COMMENT '当日知识库命中次数',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_agent_date`(`agent_id` ASC, `stat_date` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体运行监测表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 智能体页面关联表（伴随时调用）
-- ----------------------------
DROP TABLE IF EXISTS `ai_agent_page_rel`;
CREATE TABLE `ai_agent_page_rel` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `page_id` bigint NOT NULL COMMENT '关联页面ID',
  `page_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '页面编码（冗余）',
  `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '页面名称（冗余）',
  `app_id` bigint NOT NULL COMMENT '所属应用系统ID',
  `drawer_position` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'RIGHT' COMMENT '弹窗位置：RIGHT右侧 / LEFT左侧',
  `drawer_width` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '520px' COMMENT '抽屉宽度',
  `button_position` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'TOP_RIGHT' COMMENT '按钮位置：TOP_RIGHT / BOTTOM_RIGHT',
  `button_label` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '按钮显示名称',
  `button_icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '按钮图标',
  `enabled` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '是否启用伴随时调用（0否 1是）',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_agent_page`(`agent_id` ASC, `page_id` ASC) USING BTREE,
  INDEX `idx_page_id`(`page_id` ASC) USING BTREE,
  INDEX `idx_page_code`(`page_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '智能体页面关联表（伴随时调用）' ROW_FORMAT = DYNAMIC;
