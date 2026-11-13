-- ============================================================
-- 20261112 · 智能体需求记录 API + 页面关联伴随时调用（增量升级）
--
-- 适用：已部署的应用库 db_{appKey}
--   新应用由 sql/init.sql 初始化，已包含全部表与菜单，无需执行本文件。
--
-- 本次代码改动没有新增业务字段，本文件只做三件事：
--   1) 老应用补建 ai_agent_requirement / ai_agent_page_rel（若缺失）
--   2) ai_agent_page_rel 补 page_code / page_name 列与 idx_page_code 索引
--      （新增 GET /agent/pageRel/byPageCode/{pageCode} 需要按 page_code 查询）
--   3) 历史关联回填 page_code / page_name（从 sys_lc_page_source 取）
--
-- 幂等：CREATE TABLE IF NOT EXISTS + information_schema 判断 + 条件 UPDATE
-- 执行方式：mysql -u ... -p db_{appKey} < 20261112_ai_agent_requirement_and_page_rel.sql
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 智能体需求分析表（老应用缺失时补建；结构同 init.sql）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ai_agent_requirement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `agent_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '智能体名称（冗余）',
  `app_id` bigint NOT NULL COMMENT '所属应用系统ID',
  `subsystem_id` bigint NOT NULL COMMENT '所属子系统ID',
  `subsystem_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '子系统名称（冗余）',
  `module_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '关联模块名称',
  `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '关联页面名称',
  `is_key_page` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '0' COMMENT '是否重点页面关联（0否 1是）',
  `function_summary` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '智能体功能简介',
  `design_summary` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '智能体设计概要',
  `prompt_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '提示词设计概要',
  `skill_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'Skill技能设计概要',
  `mcp_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'MCP工具设计概要',
  `knowledge_summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '知识库文件设计概要',
  `requirement_doc_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '需求分析文档存储地址',
  `analysis_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT 'PENDING' COMMENT '分析状态：PENDING待分析 / ANALYZING分析中 / COMPLETED已完成 / FAILED失败',
  `source_doc_refs` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '参考的子系统需求文档列表（JSON）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_agent_id` (`agent_id`) USING BTREE,
  KEY `idx_app_subsystem` (`app_id`,`subsystem_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='智能体需求分析表';

-- ------------------------------------------------------------
-- 2. 智能体页面关联表（老应用缺失时补建；结构同 init.sql）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ai_agent_page_rel` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `agent_id` bigint NOT NULL COMMENT '关联智能体ID',
  `page_id` bigint NOT NULL COMMENT '关联页面ID',
  `page_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '页面编码（冗余）',
  `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '页面名称（冗余）',
  `app_id` bigint NOT NULL COMMENT '所属应用系统ID',
  `drawer_position` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT 'RIGHT' COMMENT '弹窗位置：RIGHT右侧 / LEFT左侧',
  `drawer_width` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '520px' COMMENT '抽屉宽度',
  `button_position` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT 'TOP_RIGHT' COMMENT '按钮位置：TOP_RIGHT / BOTTOM_RIGHT',
  `button_label` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '按钮显示名称',
  `button_icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '按钮图标',
  `enabled` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '1' COMMENT '是否启用伴随时调用（0否 1是）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_agent_page` (`agent_id`,`page_id`) USING BTREE,
  KEY `idx_page_id` (`page_id`) USING BTREE,
  KEY `idx_page_code` (`page_code`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='智能体页面关联表（伴随时调用）';

-- ------------------------------------------------------------
-- 3. 老版本 page_rel 补列 + 补索引（byPageCode 查询用）
-- ------------------------------------------------------------
DROP PROCEDURE IF EXISTS `sp_ai_agent_page_rel_upgrade`;
DELIMITER $$
CREATE PROCEDURE `sp_ai_agent_page_rel_upgrade`()
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_agent_page_rel' AND COLUMN_NAME = 'page_code'
  ) THEN
    ALTER TABLE `ai_agent_page_rel`
      ADD COLUMN `page_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '页面编码（冗余）' AFTER `page_id`;
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_agent_page_rel' AND COLUMN_NAME = 'page_name'
  ) THEN
    ALTER TABLE `ai_agent_page_rel`
      ADD COLUMN `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '页面名称（冗余）' AFTER `page_code`;
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_agent_page_rel' AND INDEX_NAME = 'idx_page_code'
  ) THEN
    ALTER TABLE `ai_agent_page_rel` ADD INDEX `idx_page_code` (`page_code`);
  END IF;
END$$
DELIMITER ;
CALL `sp_ai_agent_page_rel_upgrade`();
DROP PROCEDURE IF EXISTS `sp_ai_agent_page_rel_upgrade`;

-- ------------------------------------------------------------
-- 4. 历史关联回填 page_code / page_name
--    page_id 对应 sys_lc_page_source.id（PC 记录）
-- ------------------------------------------------------------
UPDATE `ai_agent_page_rel` r
JOIN `sys_lc_page_source` p ON p.`id` = r.`page_id`
SET r.`page_code` = p.`page_code`,
    r.`page_name` = IFNULL(NULLIF(r.`page_name`, ''), p.`page_name`)
WHERE r.`page_code` IS NULL OR r.`page_code` = '';

-- ------------------------------------------------------------
-- 5. 校验（执行后人工看一眼）
-- ------------------------------------------------------------
SELECT
  (SELECT COUNT(*) FROM `ai_agent_requirement`) AS requirement_rows,
  (SELECT COUNT(*) FROM `ai_agent_page_rel`) AS page_rel_rows,
  (SELECT COUNT(*) FROM `ai_agent_page_rel` WHERE `page_code` IS NULL OR `page_code` = '') AS page_code_missing;

-- 期望：page_code_missing = 0（若仍有，说明 page_id 对不上 sys_lc_page_source.id，需要人工核对）
