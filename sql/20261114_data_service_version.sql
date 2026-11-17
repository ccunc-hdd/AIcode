-- ============================================================
-- 20261114 · 数据服务历史版本管理（增量升级）
--
-- 适用：已部署的应用库 db_{appKey}
--   新应用由 sql/init.sql 初始化，已包含版本表与 version 列，无需执行本文件。
--
-- 本次改动：
--   1) 新建 sys_lc_data_service_version（历史版本表）
--   2) sys_lc_data_service 增加 version 列（当前版本号）
--   3) 为现存服务回填 v1.0.0 基线版本
--
-- 幂等：CREATE TABLE IF NOT EXISTS + information_schema 判断 + NOT EXISTS 条件插入
-- 执行方式：mysql -u ... -p db_{appKey} < 20261114_data_service_version.sql
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 数据服务历史版本表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_lc_data_service_version` (
  `id` bigint NOT NULL COMMENT '雪花ID',
  `service_id` bigint NOT NULL COMMENT '数据服务ID（sys_lc_data_service.id）',
  `service_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '服务编码',
  `service_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '服务名称快照',
  `version_num` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '版本号，v1.0.N',
  `service_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '服务类型（1内置 2自定义SQL）',
  `model_id` bigint DEFAULT NULL COMMENT '关联模型ID',
  `page_id` bigint DEFAULT NULL COMMENT '绑定页面ID',
  `config_json` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '配置型服务的定义',
  `custom_sql` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '自定义SQL全文',
  `req_params_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '入参定义',
  `res_params_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '返回字段定义',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '0' COMMENT '状态（0正常 1已归档）',
  `change_summary` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '本次变更摘要',
  `source_version` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '若是回滚产生，记录来源版本号',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_code_version` (`service_code`,`version_num`) USING BTREE,
  KEY `idx_service` (`service_id`) USING BTREE,
  KEY `idx_code_time` (`service_code`,`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='数据服务历史版本表';

-- 服务编码长度与 sys_lc_data_service.code（varchar(100)）保持一致，兼容超长自动生成编码
ALTER TABLE `sys_lc_data_service_version`
  MODIFY COLUMN `service_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '服务编码';

-- ------------------------------------------------------------
-- 2. sys_lc_data_service 增加 version 列
-- ------------------------------------------------------------
DROP PROCEDURE IF EXISTS `sp_lc_data_service_version_upgrade`;
DELIMITER $$
CREATE PROCEDURE `sp_lc_data_service_version_upgrade`()
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_lc_data_service' AND COLUMN_NAME = 'version'
  ) THEN
    ALTER TABLE `sys_lc_data_service`
      ADD COLUMN `version` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT 'v1.0.0' COMMENT '当前版本号' AFTER `requirement_desc`;
  END IF;
END$$
DELIMITER ;
CALL `sp_lc_data_service_version_upgrade`();
DROP PROCEDURE IF EXISTS `sp_lc_data_service_version_upgrade`;

-- ------------------------------------------------------------
-- 3. 基线回填：为尚无版本记录的现存服务写入 v1.0.0
-- ------------------------------------------------------------
INSERT INTO `sys_lc_data_service_version`
(`id`, `service_id`, `service_code`, `service_name`, `version_num`, `service_type`,
 `model_id`, `page_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`,
 `status`, `change_summary`, `create_by`, `create_time`)
SELECT UUID_SHORT(), s.`id`, s.`code`, s.`name`, 'v1.0.0', s.`type`,
       s.`model_id`, s.`page_id`, s.`config_json`, s.`custom_sql`, s.`req_params_json`, s.`res_params_json`,
       '0', '基线导入', IFNULL(s.`create_by`, 'system'), IFNULL(s.`create_time`, NOW())
FROM `sys_lc_data_service` s
WHERE s.`del_flag` = '0'
  AND NOT EXISTS (
    SELECT 1 FROM `sys_lc_data_service_version` v WHERE v.`service_code` = s.`code`
  );

-- ------------------------------------------------------------
-- 4. 当前版本号置为 v1.0.0
-- ------------------------------------------------------------
UPDATE `sys_lc_data_service`
SET `version` = 'v1.0.0'
WHERE `version` IS NULL OR `version` = '';

-- ------------------------------------------------------------
-- 5. 校验（执行后人工看一眼）
-- ------------------------------------------------------------
SELECT
  (SELECT COUNT(*) FROM `sys_lc_data_service` WHERE `del_flag` = '0') AS service_rows,
  (SELECT COUNT(*) FROM `sys_lc_data_service_version`) AS version_rows,
  (SELECT COUNT(*) FROM `sys_lc_data_service` s
     WHERE s.`del_flag` = '0'
       AND NOT EXISTS (SELECT 1 FROM `sys_lc_data_service_version` v WHERE v.`service_code` = s.`code`)
  ) AS service_without_version;
