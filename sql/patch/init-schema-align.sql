-- =============================================================================
-- 慧点点低代码平台 - 应用库结构对齐补丁
--
-- 用途：把「已有的应用库」（主应用库或任一子应用库）的结构对齐到当前平台版本。
--       新建应用时由 sql/init.sql 保证结构正确；本脚本用于修复此前已建好的库。
--
-- 修补内容：23 张表的 10 处列定义 + 27 处索引
--   · sys_lc_component 补 doc_content、order_num（组件文档功能依赖 doc_content）
--   · sys_lc_page_registry 等修正字段类型、补齐唯一索引
--
-- 特性：
--   1) 幂等 —— 通过 information_schema 判断，列/索引已存在则跳过，可重复执行
--   2) 容错 —— 表不存在（子应用库表更少）时整表跳过
--   3) 不改数据 —— 只做 DDL，不触碰任何业务数据
--
-- 执行方式（对每个需要修复的库分别执行）：
--   mysql -h<host> -P<port> -u<user> -p <库名> < init-schema-align.sql
-- 或者：
--   USE `目标库名`;  SOURCE /path/to/init-schema-align.sql;
--
-- 前置权限：需要 ALTER 权限；因使用存储过程，还需要 CREATE ROUTINE 权限。
-- =============================================================================

SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS `hdd_align_app_schema`;
DELIMITER $$
CREATE PROCEDURE `hdd_align_app_schema`()
BEGIN
  DECLARE v_db VARCHAR(64) DEFAULT DATABASE();

  -- ---------- flow_form ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'flow_form') THEN
    ALTER TABLE `flow_form` MODIFY COLUMN `id` bigint unsigned NOT NULL COMMENT '主键id';
  END IF;

  -- ---------- jimu_dict ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'jimu_dict') THEN
    ALTER TABLE `jimu_dict` MODIFY COLUMN `type` int(1) unsigned zerofill DEFAULT '0' COMMENT '字典类型0为string,1为number';
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'jimu_dict' AND index_name = 'uk_sd_dict_code') THEN
      ALTER TABLE `jimu_dict` ADD UNIQUE KEY `uk_sd_dict_code` (`dict_code`) USING BTREE;
    END IF;
  END IF;

  -- ---------- jimu_report ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'jimu_report') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'jimu_report' AND index_name = 'uniq_jmreport_code') THEN
      ALTER TABLE `jimu_report` ADD UNIQUE KEY `uniq_jmreport_code` (`code`) USING BTREE;
    END IF;
  END IF;

  -- ---------- jimu_report_map ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'jimu_report_map') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'jimu_report_map' AND index_name = 'uniq_jmreport_map_name') THEN
      ALTER TABLE `jimu_report_map` ADD UNIQUE KEY `uniq_jmreport_map_name` (`name`) USING BTREE;
    END IF;
  END IF;

  -- ---------- jimu_report_share ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'jimu_report_share') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'jimu_report_share' AND index_name = 'uniq_report_id') THEN
      ALTER TABLE `jimu_report_share` ADD UNIQUE KEY `uniq_report_id` (`report_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- lc_nrfb ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'lc_nrfb') THEN
    ALTER TABLE `lc_nrfb` MODIFY COLUMN `content` text COMMENT '正文内容';
  END IF;

  -- ---------- onl_drag_share ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'onl_drag_share') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'onl_drag_share' AND index_name = 'uniq_ods_drag_id') THEN
      ALTER TABLE `onl_drag_share` ADD UNIQUE KEY `uniq_ods_drag_id` (`drag_id`) USING BTREE COMMENT '仪表盘id唯一索引';
    END IF;
  END IF;

  -- ---------- sys_dict_type ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_dict_type') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_dict_type' AND index_name = 'dict_type') THEN
      ALTER TABLE `sys_dict_type` ADD UNIQUE KEY `dict_type` (`dict_type`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_component ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_component') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = v_db AND table_name = 'sys_lc_component' AND column_name = 'doc_content') THEN
      ALTER TABLE `sys_lc_component` ADD COLUMN `doc_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '组件使用详细说明 (Markdown格式)';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = v_db AND table_name = 'sys_lc_component' AND column_name = 'order_num') THEN
      ALTER TABLE `sys_lc_component` ADD COLUMN `order_num` int DEFAULT '0' COMMENT '排序';
    END IF;
    ALTER TABLE `sys_lc_component` MODIFY COLUMN `component_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '组件编码/标签名 (例如 LcForm)';
    ALTER TABLE `sys_lc_component` MODIFY COLUMN `category` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分类 (layout布局, basic基础, advanced高级, data数据)';
    ALTER TABLE `sys_lc_component` MODIFY COLUMN `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '图标样式';
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_component' AND index_name = 'uk_component_code') THEN
      ALTER TABLE `sys_lc_component` ADD UNIQUE KEY `uk_component_code` (`component_code`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_data_service ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_data_service') THEN
    ALTER TABLE `sys_lc_data_service` MODIFY COLUMN `requirement_desc` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '功能需求说明';
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = v_db AND table_name = 'sys_lc_data_service' AND column_name = 'version') THEN
      ALTER TABLE `sys_lc_data_service` ADD COLUMN `version` varchar(32) DEFAULT NULL COMMENT '配置版本' AFTER `del_flag`;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_data_service' AND index_name = 'uk_code') THEN
      ALTER TABLE `sys_lc_data_service` ADD UNIQUE KEY `uk_code` (`code`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_data_service_draft ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_data_service_draft') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_data_service_draft' AND index_name = 'uk_draft_pending_scope') THEN
      ALTER TABLE `sys_lc_data_service_draft` ADD UNIQUE KEY `uk_draft_pending_scope` (`pending_uniq`) USING BTREE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_data_service_draft' AND index_name = 'uk_draft_session_page_code_ver') THEN
      ALTER TABLE `sys_lc_data_service_draft` ADD UNIQUE KEY `uk_draft_session_page_code_ver` (`session_id`,`page_id`,`service_code`,`version_no`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_model_role ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_model_role') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_model_role' AND index_name = 'uk_role_model') THEN
      ALTER TABLE `sys_lc_model_role` ADD UNIQUE KEY `uk_role_model` (`role_id`,`model_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_model_table ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_model_table') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_model_table' AND index_name = 'uk_table_name') THEN
      ALTER TABLE `sys_lc_model_table` ADD UNIQUE KEY `uk_table_name` (`table_name`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_page_optimize_session ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_page_optimize_session') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_optimize_session' AND index_name = 'uk_optimize_session') THEN
      ALTER TABLE `sys_lc_page_optimize_session` ADD UNIQUE KEY `uk_optimize_session` (`session_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_page_registry ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_page_registry') THEN
    ALTER TABLE `sys_lc_page_registry` MODIFY COLUMN `page_category` bigint DEFAULT NULL COMMENT '页面分类';
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_registry' AND index_name = 'idx_code_terminal_model') THEN
      ALTER TABLE `sys_lc_page_registry` ADD UNIQUE KEY `idx_code_terminal_model` (`page_code`,`terminal_type`,`model_id`) USING BTREE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_registry' AND index_name = 'idx_page_code_terminal_model') THEN
      ALTER TABLE `sys_lc_page_registry` ADD UNIQUE KEY `idx_page_code_terminal_model` (`page_code`,`terminal_type`,`model_id`) USING BTREE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_registry' AND index_name = 'idx_registry_unique_key') THEN
      ALTER TABLE `sys_lc_page_registry` ADD UNIQUE KEY `idx_registry_unique_key` (`page_code`,`terminal_type`,`model_id`) USING BTREE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_registry' AND index_name = 'idx_route_path') THEN
      ALTER TABLE `sys_lc_page_registry` ADD UNIQUE KEY `idx_route_path` (`route_path`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_page_source ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_page_source') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_source' AND index_name = 'idx_code_terminal_model') THEN
      ALTER TABLE `sys_lc_page_source` ADD UNIQUE KEY `idx_code_terminal_model` (`page_code`,`terminal_type`,`model_id`) USING BTREE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_source' AND index_name = 'idx_page_unique_key') THEN
      ALTER TABLE `sys_lc_page_source` ADD UNIQUE KEY `idx_page_unique_key` (`page_code`,`terminal_type`,`model_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_page_version ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_page_version') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_version' AND index_name = 'idx_code_version_terminal_model') THEN
      ALTER TABLE `sys_lc_page_version` ADD UNIQUE KEY `idx_code_version_terminal_model` (`page_code`,`version_num`,`terminal_type`,`model_id`) USING BTREE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_page_version' AND index_name = 'idx_version_unique_key') THEN
      ALTER TABLE `sys_lc_page_version` ADD UNIQUE KEY `idx_version_unique_key` (`page_code`,`terminal_type`,`version_num`,`model_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_lc_role_work_portal ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_lc_role_work_portal') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_lc_role_work_portal' AND index_name = 'uk_role_id') THEN
      ALTER TABLE `sys_lc_role_work_portal` ADD UNIQUE KEY `uk_role_id` (`role_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_message_config ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_message_config') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_message_config' AND index_name = 'uk_config_key') THEN
      ALTER TABLE `sys_message_config` ADD UNIQUE KEY `uk_config_key` (`config_key`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_message_source ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_message_source') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_message_source' AND index_name = 'uk_user_source') THEN
      ALTER TABLE `sys_message_source` ADD UNIQUE KEY `uk_user_source` (`user_id`,`source_type`,`source_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_notice_read ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_notice_read') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_notice_read' AND index_name = 'uk_user_notice') THEN
      ALTER TABLE `sys_notice_read` ADD UNIQUE KEY `uk_user_notice` (`user_id`,`notice_id`) USING BTREE COMMENT '同一用户同一公告只记录一次';
    END IF;
  END IF;

  -- ---------- sys_user_portal_config ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_user_portal_config') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_user_portal_config' AND index_name = 'uk_user_id') THEN
      ALTER TABLE `sys_user_portal_config` ADD UNIQUE KEY `uk_user_id` (`user_id`) USING BTREE;
    END IF;
  END IF;

  -- ---------- sys_visitor_register_config ----------
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = v_db AND table_name = 'sys_visitor_register_config') THEN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema = v_db AND table_name = 'sys_visitor_register_config' AND index_name = 'uk_page_code') THEN
      ALTER TABLE `sys_visitor_register_config` ADD UNIQUE KEY `uk_page_code` (`page_code`) USING BTREE;
    END IF;
  END IF;

END$$
DELIMITER ;

CALL `hdd_align_app_schema`();
DROP PROCEDURE IF EXISTS `hdd_align_app_schema`;

-- 执行后可用以下语句核对（以主应用库为例）：
--   SELECT column_name FROM information_schema.columns
--    WHERE table_schema = DATABASE() AND table_name = 'sys_lc_component'
--      AND column_name IN ('doc_content','order_num');
