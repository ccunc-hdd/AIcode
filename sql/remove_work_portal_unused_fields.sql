-- =============================================================================
-- 存量库升级：移除通用工作门户中已废弃的字段与统计分析阶段表
-- 全新安装请直接执行 add_work_portal_config_tables.sql（不会创建这些字段/表）
-- =============================================================================

DROP TABLE IF EXISTS `sys_lc_work_portal_stat_stage`;

-- 主配置：待办消息
SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_work_portal_config'
    AND COLUMN_NAME = 'show_todo_msg'
);
SET @sql = IF(@col_exists > 0,
  'ALTER TABLE `sys_lc_work_portal_config` DROP COLUMN `show_todo_msg`',
  'SELECT ''show_todo_msg already removed'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 业务阶段：子模块角标
SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_work_portal_biz_stage'
    AND COLUMN_NAME = 'show_sub_badge'
);
SET @sql = IF(@col_exists > 0,
  'ALTER TABLE `sys_lc_work_portal_biz_stage` DROP COLUMN `show_sub_badge`',
  'SELECT ''show_sub_badge already removed'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 业务阶段：主模块进度条开关字段（页面进度条仍由子模块数量前端计算）
SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_work_portal_biz_stage'
    AND COLUMN_NAME = 'show_progress_bar'
);
SET @sql = IF(@col_exists > 0,
  'ALTER TABLE `sys_lc_work_portal_biz_stage` DROP COLUMN `show_progress_bar`',
  'SELECT ''show_progress_bar already removed'' AS msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
