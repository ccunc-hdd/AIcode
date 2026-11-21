-- -------------------------------------------------------------
-- 补丁：为年度教育培训计划主表 lc_annual_plan_pl 增加项目负责人 leader_user 字段
-- 适用库：业务库 (db_fw80be 等)
-- 日期：2026-11-21
-- -------------------------------------------------------------

-- 1. 物理表增加 leader_user 列
SET @dbname = DATABASE();
SET @tablename = 'lc_annual_plan_pl';
SET @columnname = 'leader_user';
SET @preparedStatement = (SELECT IF(
  (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE
      TABLE_SCHEMA = @dbname
      AND TABLE_NAME = @tablename
      AND COLUMN_NAME = @columnname
  ) > 0,
  'SELECT 1',
  'ALTER TABLE `lc_annual_plan_pl` ADD COLUMN `leader_user` bigint DEFAULT NULL COMMENT \'项目负责人\';'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. 低代码模型字段元数据表 sys_lc_model_column 录入 leader_user 定义 (关联 sys_user 用户表)
INSERT INTO `sys_lc_model_column` (
  `id`, `table_id`, `column_name`, `column_comment`, `column_type`,
  `component_type`, `is_required`, `is_list`, `create_time`, `update_time`,
  `column_category`, `del_flag`, `sort_order`, `is_query`, `is_insert`,
  `is_edit`, `is_detail`, `is_export`, `is_import`, `is_tree`,
  `is_unique`, `relate`, `relate_type`, `select_limit`, `span`,
  `auto_write`, `file_size`, `file_type`, `file_total_size`
) VALUES (
  911822054062297089, 378130359344304128, 'leader_user', '项目负责人', 'bigint',
  'relate-user', 0, 1, NOW(), NOW(),
  'business', '0', 22, 1, 1,
  1, 1, 1, 0, 0,
  0, 'sys_user', 'select', 1, 24,
  0, 0, '', 0
) ON DUPLICATE KEY UPDATE
  `column_comment` = VALUES(`column_comment`),
  `component_type` = VALUES(`component_type`),
  `relate` = VALUES(`relate`),
  `relate_type` = VALUES(`relate_type`),
  `del_flag` = '0',
  `update_time` = NOW();
