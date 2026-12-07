-- =============================================================================
-- 低代码套件模块初始化脚本（幂等，可重复执行）
-- 适用平台：慧点点 / hddiandian（sys_lc_* + sys_suite* 体系）
-- 内容：① 四张套件表  ② 套件菜单与权限点  ③ 超管角色菜单授权
--
-- ⚠️ 执行位置：**只在主应用库（即全平台统一的套件库）执行一次**。
--    子应用（db_{appKey}）**不需要**这四张表 —— 套件的打包与上架统一在主应用的
--    「低代码 → 套件管理」（/lowCode/suiteManage）完成，套件库全平台共享一份；
--    打包上架时会做**表名重名校验**，命中重名则由平台对表名与数据接口做映射改写。
--
-- 用法：mysql --host=<主库主机> -P<端口> -uroot -p <主应用库名> < suite_module_init.sql
--
-- 说明：
--   1. 建表语句取自仓库 `sql/base-ry.sql`（第 16636~16725 行），**不含其中的示例数据**；
--      `sql/init.sql`（后端 initSqlPath 指向的初始化脚本）中无这些表，执行本脚本即可补齐。
--   2. 本平台主键为 **bigint 雪花 ID**（未做 UUID 改造）：套件表 id 由后端
--      `IdUtils.getSnowflakeId()` 生成，不使用自增、不是 UUID。
--   3. 菜单 id 280~289 是本平台既有编号；目标库若已有同名权限点则**自动跳过**，
--      不会有重复菜单。
--   4. 前提：父菜单「低代码」（`sys_menu.id = 5`）必须已存在，否则请先建该一级菜单。
-- =============================================================================

-- -----------------------------------------------------------------------------
-- ① 四张套件表
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `sys_suite` (
  `id` bigint NOT NULL COMMENT '套件ID，雪花ID',
  `suite_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '套件唯一编码（例如: suite_attendance）',
  `suite_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '套件名称',
  `suite_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '套件类型：0混合型（统一格式）',
  `description` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '套件描述',
  `icon` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '展示图标',
  `owner_sub_app` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '套件的最初研发子应用ID',
  `visibility` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '可见范围：0公开，1私有，2白名单',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '套件状态：0草稿/待审核，1已发布，2下线',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标识：0正常，2删除',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uni_suite_code`(`suite_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '应用套件主表' ROW_FORMAT = DYNAMIC;

CREATE TABLE IF NOT EXISTS `sys_suite_allowed_apps` (
  `id` bigint NOT NULL COMMENT '主键ID，雪花ID',
  `suite_id` bigint NOT NULL COMMENT '关联套件ID',
  `sub_app_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '可见子应用ID',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uni_suite_app`(`suite_id` ASC, `sub_app_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '套件白名单允许访问的子应用表' ROW_FORMAT = DYNAMIC;

CREATE TABLE IF NOT EXISTS `sys_suite_sub_app` (
  `id` bigint NOT NULL COMMENT '安装ID，雪花ID',
  `sub_app_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '子应用唯一标识（对应动态数据源 Key / 租户ID）',
  `suite_id` bigint NOT NULL COMMENT '关联套件ID',
  `current_version` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '当前正在运行的版本号',
  `install_status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '安装状态：0未安装，1安装中，2已安装，3安装失败',
  `error_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '物理安装/执行SQL报错时的异常堆栈记录',
  `install_time` datetime NULL DEFAULT NULL COMMENT '首次安装成功时间',
  `update_time` datetime NULL DEFAULT NULL COMMENT '最近更新升级时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uni_sub_suite`(`sub_app_id` ASC, `suite_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '子应用套件关联安装表' ROW_FORMAT = DYNAMIC;

CREATE TABLE IF NOT EXISTS `sys_suite_version` (
  `id` bigint NOT NULL COMMENT '版本ID，雪花ID',
  `suite_id` bigint NOT NULL COMMENT '关联套件表ID',
  `version_num` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '版本号（规范使用语义化版本，如 v1.0.0）',
  `front_package_path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '源码物理文件：前端Vue源码包存储路径（OSS/本地路径）',
  `db_script_path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '数据库SQL脚本：包含表DDL的SQL存储路径（OSS/本地路径）',
  `metadata_path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '低代码元数据大JSON文件（含vue_source等大字段）的OSS/本地存储路径',
  `suite_metadata` varchar(2048) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '轻量结构描述（如模型ID、页面编码列表等）；不包含大文本内容',
  `dependencies` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '存储依赖的其他套件编码列表（JSON 数组格式）',
  `release_note` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '当前版本更新日志说明',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态：0正常可用，1已失效',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '发布人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uni_suite_ver`(`suite_id` ASC, `version_num` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '套件版本明细表' ROW_FORMAT = DYNAMIC;

-- -----------------------------------------------------------------------------
-- ② 套件菜单与权限点（挂在「低代码」菜单 id=5 下；已存在则跳过）
--    C = 菜单，F = 按钮权限
-- -----------------------------------------------------------------------------

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 280, '套件管理', 5, 4, 'suiteManage', 'lowCode/suite/manage/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:suite:manage', 'build', 'admin', NOW(), 'admin', NOW(), '应用套件管理后台', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:manage') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 281, '套件市场', 5, 5, 'suiteMarket', 'lowCode/suite/market/index', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:suite:market', 'shopping', 'admin', NOW(), 'admin', NOW(), '应用套件市场', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:market') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 282, '套件新增', 280, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:add', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:add') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 283, '套件修改', 280, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:edit', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:edit') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 284, '套件删除', 280, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:remove', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:remove') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 285, '套件发布', 280, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:publish', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:publish') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 286, '套件安装', 281, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:install', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:install') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 287, '套件升级', 281, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:upgrade', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:upgrade') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 288, '套件卸载', 281, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:uninstall', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:uninstall') t);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `display_range`, `is_mobile`)
SELECT 289, '功能重构', 281, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:refactor', '#', 'admin', NOW(), '', NULL, '', '0', '1'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'lowcode:suite:refactor') t);

-- -----------------------------------------------------------------------------
-- ③ 超管角色（role_id=1，role_key='admin'）菜单授权
--    说明：权限校验层面超管有 *:*:* 豁免，但**左侧菜单树是按 sys_role_menu 查的**，
--          不授权则「套件管理 / 套件市场」不会出现在菜单里。
--          其它角色请登录后在「系统管理 → 角色管理 → 分配菜单」里按需勾选。
-- -----------------------------------------------------------------------------

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, m.`id` FROM `sys_menu` m
WHERE m.`perms` LIKE 'lowcode:suite:%'
  AND EXISTS (SELECT 1 FROM (SELECT * FROM `sys_role` WHERE `id` = 1 AND `role_key` = 'admin') r);
