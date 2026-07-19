-- 增量：将 pending 唯一键从 batch#code 升级为 session#page#batch#code，防跨会话碰撞
-- 兼容：MySQL 8.0+（修改生成列需先 DROP）
-- 适用：已按「旧版」multiversion 脚本建过 pending_uniq=batch#code 的环境
-- 说明：本脚本幂等——索引/列不存在则跳过；若已是 session#page#batch#code 作用域则无需再跑
--
-- 若你从未建过 uk_draft_pending_batch_code（例如直接执行了当前版
-- sys_lc_data_service_draft_alter_multiversion.sql，已含 uk_draft_pending_scope），
-- 可忽略本文件。

-- 1) 删除旧唯一索引（不存在则跳过）
SET @idx_exists := (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_lc_data_service_draft'
      AND INDEX_NAME = 'uk_draft_pending_batch_code'
);
SET @sql := IF(
    @idx_exists > 0,
    'ALTER TABLE `sys_lc_data_service_draft` DROP INDEX `uk_draft_pending_batch_code`',
    'SELECT ''skip: index uk_draft_pending_batch_code not found'' AS info'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) 删除旧生成列 pending_uniq（不存在则跳过）
SET @col_exists := (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_lc_data_service_draft'
      AND COLUMN_NAME = 'pending_uniq'
);
SET @sql := IF(
    @col_exists > 0,
    'ALTER TABLE `sys_lc_data_service_draft` DROP COLUMN `pending_uniq`',
    'SELECT ''skip: column pending_uniq not found'' AS info'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3) 若已存在新唯一键则跳过重建
SET @scope_idx := (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_lc_data_service_draft'
      AND INDEX_NAME = 'uk_draft_pending_scope'
);
SET @sql := IF(
    @scope_idx > 0,
    'SELECT ''skip: uk_draft_pending_scope already exists'' AS info',
    'ALTER TABLE `sys_lc_data_service_draft`
        ADD COLUMN `pending_uniq` varchar(256) GENERATED ALWAYS AS (
            IF(`status` = ''pending'', CONCAT(`session_id`, ''#'', `page_id`, ''#'', `batch_id`, ''#'', `service_code`), NULL)
        ) STORED COMMENT ''pending 唯一键：session#page#batch#code'' AFTER `status`,
        ADD UNIQUE KEY `uk_draft_pending_scope` (`pending_uniq`)'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
