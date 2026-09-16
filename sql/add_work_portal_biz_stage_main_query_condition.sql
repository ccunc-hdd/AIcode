-- =============================================================================
-- 存量库升级：为业务阶段补充 main_query_condition
-- 全新安装请直接执行 add_work_portal_config_tables.sql（已包含该字段）
-- =============================================================================

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_work_portal_biz_stage'
    AND COLUMN_NAME = 'main_query_condition'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `sys_lc_work_portal_biz_stage`
     ADD COLUMN `main_query_condition` text NULL COMMENT ''主模块数据查询条件(手写SQL片段，如 status = ''''1'''')'' AFTER `stage_name`',
  'SELECT ''main_query_condition already exists'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
