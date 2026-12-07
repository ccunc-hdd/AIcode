-- ============================================================
-- 20261114 · 需求A：引用查询（Impact Query）索引表
--
-- 适用：已部署的应用库 db_{appKey} 与主库 base-ry
--   新应用由 sql/init.sql 初始化，已包含本表，无需执行本文件。
--
-- 幂等：CREATE TABLE IF NOT EXISTS
-- 执行方式：mysql -u ... -p db_{appKey} < 20261114_impact_ref_index.sql
-- ============================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `sys_lc_ref_index` (
  `id` bigint NOT NULL COMMENT '雪花ID',
  `object_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '被引用对象类型：model/column/data_service/page/menu/role/agent',
  `object_key` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '被引用对象标识：table / table.column / serviceCode / pageCode / menuId / roleKey / agentCode',
  `ref_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '引用方类型',
  `ref_key` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '引用方标识',
  `ref_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '引用方名称（冗余，便于展示）',
  `evidence` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '判定依据',
  `weak` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '0' COMMENT '是否弱引用（0否 1是）',
  `depth` int DEFAULT '1' COMMENT '引用深度（1直接 2间接）',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_ref` (`object_type`, `object_key`(100), `ref_type`, `ref_key`(100)) USING BTREE,
  KEY `idx_object` (`object_type`, `object_key`(100)) USING BTREE,
  KEY `idx_ref` (`ref_type`, `ref_key`(100)) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='低代码引用索引表';
