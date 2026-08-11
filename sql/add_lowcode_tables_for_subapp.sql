-- 低代码系统表补丁：为子应用数据库补充套件安装所需的低代码核心表
-- 执行前请确认当前已连接到目标子应用数据库（如 db_gvvhij）

-- 1. 低代码模型表元数据
DROP TABLE IF EXISTS `sys_lc_model_table`;
CREATE TABLE IF NOT EXISTS `sys_lc_model_table` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '模型表ID',
  `category_id` bigint NULL DEFAULT NULL COMMENT '所属模块分类ID',
  `table_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '物理表名称',
  `module_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '业务模块名',
  `table_comment` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表描述',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '逻辑删除标识',
  `flow_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '绑定的流程编码',
  `is_workflow_enabled` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '是否启用工作流',
  `table_category` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'business' COMMENT '表类型',
  `order_num` int NULL DEFAULT NULL COMMENT '排序号',
  `tab_position` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'top' COMMENT '选项卡位置',
  `list_display_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'table' COMMENT '列表页展示形式',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_table_name`(`table_name` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '低代码模型表元数据' ROW_FORMAT = DYNAMIC;

-- 2. 低代码模型字段元数据
DROP TABLE IF EXISTS `sys_lc_model_column`;
CREATE TABLE IF NOT EXISTS `sys_lc_model_column` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '模型列ID',
  `table_id` bigint NOT NULL COMMENT '归属模型表ID',
  `column_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '列名称(物理字段名)',
  `column_comment` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '列描述(中文)',
  `column_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '物理字段类型',
  `component_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '前端表单组件类型',
  `is_required` tinyint(1) NULL DEFAULT 0 COMMENT '是否必填',
  `is_list` tinyint(1) NULL DEFAULT 1 COMMENT '是否列表显示',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `column_category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'business' COMMENT '字段类别',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '逻辑删除标识',
  `min_length` int NULL DEFAULT NULL COMMENT '最小长度',
  `max_length` int NULL DEFAULT NULL COMMENT '最大长度',
  `min_value` decimal(18, 4) NULL DEFAULT NULL COMMENT '最小值',
  `max_value` decimal(18, 4) NULL DEFAULT NULL COMMENT '最大值',
  `match_reg_exp` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '正则表达式',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序字段',
  `is_query` tinyint(1) NULL DEFAULT 0 COMMENT '是否显示查询',
  `is_insert` tinyint(1) NULL DEFAULT 1 COMMENT '是否添加页显示',
  `is_edit` tinyint(1) NULL DEFAULT 1 COMMENT '是否修改页显示',
  `is_detail` tinyint(1) NULL DEFAULT 1 COMMENT '是否查看页显示',
  `is_export` tinyint(1) NULL DEFAULT 1 COMMENT '是否作为导出列',
  `is_import` tinyint(1) NULL DEFAULT 1 COMMENT '是否作为导入列',
  `is_tree` tinyint(1) NULL DEFAULT 0 COMMENT '是否左树显示',
  `date_format` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '日期格式',
  `is_unique` tinyint(1) NULL DEFAULT 0 COMMENT '是否唯一',
  `relate` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '关联表名',
  `relate_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '相关字段类别',
  `select_limit` int NULL DEFAULT NULL COMMENT '选择数量限制',
  `relate_search` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '相关字段搜索条件',
  `span` int NULL DEFAULT 12 COMMENT '前端展示跨度(列宽)',
  `tab_display` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '选项卡显示',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_table_id`(`table_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '低代码模型字段元数据' ROW_FORMAT = DYNAMIC;

-- 3. 低代码页面注册表
DROP TABLE IF EXISTS `sys_lc_page_registry`;
CREATE TABLE IF NOT EXISTS `sys_lc_page_registry` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `page_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '页面编码',
  `route_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '路由访问路径',
  `current_version` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '当前版本',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `model_id` bigint NULL DEFAULT NULL COMMENT '关联模型ID',
  `terminal_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'pc' COMMENT '终端类型',
  `page_category` bigint NULL DEFAULT NULL COMMENT '页面分类',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `idx_route_path`(`route_path` ASC) USING BTREE,
  UNIQUE INDEX `idx_registry_unique_key`(`page_code` ASC, `terminal_type` ASC, `model_id` ASC) USING BTREE,
  UNIQUE INDEX `idx_page_code_terminal_model`(`page_code` ASC, `terminal_type` ASC, `model_id` ASC) USING BTREE,
  UNIQUE INDEX `idx_code_terminal_model`(`page_code` ASC, `terminal_type` ASC, `model_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '低代码-页面注册表' ROW_FORMAT = DYNAMIC;

-- 4. 低代码页面源码表（含 version 和 binding_json 扩展列）
DROP TABLE IF EXISTS `sys_lc_page_source`;
CREATE TABLE IF NOT EXISTS `sys_lc_page_source` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `page_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '页面编码',
  `page_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '页面名称',
  `page_description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '页面描述',
  `vue_source` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'Vue源码',
  `is_customized` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '是否已被子应用定制',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态',
  `model_id` bigint NULL DEFAULT NULL COMMENT '关联模型ID',
  `terminal_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '终端类型',
  `page_category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '页面类别',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '备注',
  `page_function_type` bigint NULL DEFAULT NULL COMMENT '页面功能类型',
  `page_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'dynamic' COMMENT '页面类别',
  `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本',
  `binding_json` LONGTEXT NULL COMMENT '静态转动态 binding 契约 JSON',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `idx_page_unique_key`(`page_code` ASC, `terminal_type` ASC, `model_id` ASC) USING BTREE,
  UNIQUE INDEX `idx_code_terminal_model`(`page_code` ASC, `terminal_type` ASC, `model_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '低代码-页面源码表' ROW_FORMAT = DYNAMIC;

-- 5. 低代码数据服务配置表
DROP TABLE IF EXISTS `sys_lc_data_service`;
CREATE TABLE IF NOT EXISTS `sys_lc_data_service` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '接口服务名称',
  `code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '服务编码',
  `type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '服务类型',
  `model_id` bigint NULL DEFAULT NULL COMMENT '关联的低代码模型表ID',
  `config_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '查询配置详情',
  `custom_sql` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '自定义SQL语句',
  `req_params_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '请求参数定义',
  `res_params_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '响应参数定义',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态',
  `is_cache` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '是否开启缓存',
  `cache_time` int NULL DEFAULT 60 COMMENT '缓存时长(秒)',
  `is_limit` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '是否开启限流',
  `limit_count` int NULL DEFAULT 100 COMMENT '限流次数',
  `limit_time` int NULL DEFAULT 60 COMMENT '限流时间窗口(秒)',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `page_id` bigint NULL DEFAULT NULL COMMENT '关联页面ID',
  `requirement_desc` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '功能需求说明',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '低代码数据服务配置表' ROW_FORMAT = DYNAMIC;