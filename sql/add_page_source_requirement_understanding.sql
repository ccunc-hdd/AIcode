-- 页面模板设计工作台：需求理解拆分字段
-- 执行库：各业务库（含 sys_lc_page_source 的库）

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_page_source'
    AND COLUMN_NAME = 'requirement_understanding'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `sys_lc_page_source`
     ADD COLUMN `requirement_understanding` longtext NULL COMMENT ''需求理解拆分'' AFTER `page_description`',
  'SELECT ''requirement_understanding already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
