-- 静态转动态：sys_lc_page_source 乐观锁版本 + binding 契约 JSON
-- 兼容：MySQL 8.0+；幂等——列已存在则跳过
-- 执行前亦可用 SHOW COLUMNS FROM sys_lc_page_source 人工确认

SET @col_version := (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_lc_page_source'
      AND COLUMN_NAME = 'version'
);
SET @sql := IF(
    @col_version > 0,
    'SELECT ''skip: column version already exists'' AS info',
    'ALTER TABLE `sys_lc_page_source`
        ADD COLUMN `version` INT NOT NULL DEFAULT 1 COMMENT ''乐观锁版本，写回 vue_source 时 CAS +1'''
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_binding := (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_lc_page_source'
      AND COLUMN_NAME = 'binding_json'
);
SET @sql := IF(
    @col_binding > 0,
    'SELECT ''skip: column binding_json already exists'' AS info',
    'ALTER TABLE `sys_lc_page_source`
        ADD COLUMN `binding_json` LONGTEXT NULL COMMENT ''静态转动态 binding 契约 JSON'''
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
