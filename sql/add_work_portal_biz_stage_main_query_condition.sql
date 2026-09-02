-- 业务阶段配置：主模块数据查询条件（手写 SQL 片段）
SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_work_portal_biz_stage'
    AND COLUMN_NAME = 'main_query_condition'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `sys_lc_work_portal_biz_stage`
     ADD COLUMN `main_query_condition` text NULL COMMENT ''主模块数据查询条件(手写SQL片段)'' AFTER `stage_name`',
  'SELECT ''main_query_condition already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
