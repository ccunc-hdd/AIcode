-- =============================================================================
-- 资源分配工作台配置：新增「业务功能版本」字段（幂等，可重复执行）
-- 适用库：主库 base-ry、子应用库 db_{appKey}（本平台每个子应用有独立库）
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h <host> -P <port> -uroot -p -D <库名> -e "source <本文件>"
-- 说明：
--   edition_type 取值 simple（简易版：仅生成分配表与分配工作台）/ full（完整版）；
--   MySQL 不支持 ADD COLUMN IF NOT EXISTS，此处用 information_schema 判断后动态执行。
-- =============================================================================

SET @stmt = IF(
    (SELECT COUNT(*) FROM information_schema.TABLES
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_lc_resource_alloc_config') = 1
    AND
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_lc_resource_alloc_config'
        AND COLUMN_NAME = 'edition_type') = 0,
    'ALTER TABLE `sys_lc_resource_alloc_config` ADD COLUMN `edition_type` varchar(16) NULL DEFAULT ''full'' COMMENT ''业务功能版本：simple简易版 full完整版'' AFTER `sub_model_id`',
    'SELECT 1'
);

PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 校验：应返回 edition_type 一行
SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'sys_lc_resource_alloc_config'
  AND COLUMN_NAME = 'edition_type';
