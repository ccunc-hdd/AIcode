-- 页面模板设计工作台：自动演示字段
-- 执行库：各业务库（含 sys_lc_page_source 的库）

-- 自动演示需求扩展
SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_page_source'
    AND COLUMN_NAME = 'auto_demo_requirement'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `sys_lc_page_source`
     ADD COLUMN `auto_demo_requirement` longtext NULL COMMENT ''自动演示需求扩展'' AFTER `page_description`',
  'SELECT ''auto_demo_requirement already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 自动演示代码开发
SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_lc_page_source'
    AND COLUMN_NAME = 'auto_demo_vue_source'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `sys_lc_page_source`
     ADD COLUMN `auto_demo_vue_source` longtext NULL COMMENT ''自动演示代码开发'' AFTER `auto_demo_requirement`',
  'SELECT ''auto_demo_vue_source already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
