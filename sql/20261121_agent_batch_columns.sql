-- ============================================================================
-- PLAT-AGENT-BATCH-001 数据库迁移（幂等）
-- 范围：ai_agent_build 加 3 列，ai_agent_knowledge 加 1 列，原两列注释澄清。
-- 兼容：只加列、不改类型、不加锁；历史行新列留空（NULL）。
-- 执行：对每个含 ai_agent_build 的应用库（db_<appKey>）各执行一次；重复执行无害。
-- ============================================================================

DELIMITER $$

DROP PROCEDURE IF EXISTS add_col_if_missing$$
CREATE PROCEDURE add_col_if_missing(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_ddl TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @sql = p_ddl;
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$

DELIMITER ;

-- R2 / R5：构建记录新增结构化步骤与真实挂载标志
CALL add_col_if_missing('ai_agent_build', 'steps_json',
    'ALTER TABLE ai_agent_build ADD COLUMN steps_json TEXT NULL COMMENT ''构建结构化步骤(JSON):R2''');
CALL add_col_if_missing('ai_agent_build', 'octop_mcp_mounted',
    'ALTER TABLE ai_agent_build ADD COLUMN octop_mcp_mounted CHAR(1) NULL COMMENT ''OCTOP MCP 实际挂载结果(1已挂载 0未挂载):R5''');
CALL add_col_if_missing('ai_agent_build', 'octop_knowledge_mounted',
    'ALTER TABLE ai_agent_build ADD COLUMN octop_knowledge_mounted CHAR(1) NULL COMMENT ''OCTOP 知识库实际挂载结果(1已挂载 0未挂载):R5''');

-- R4：知识库复用策略
CALL add_col_if_missing('ai_agent_knowledge', 'reuse_policy',
    'ALTER TABLE ai_agent_knowledge ADD COLUMN reuse_policy VARCHAR(20) NULL DEFAULT ''reuse'' COMMENT ''知识库复用策略 reuse/overwrite/create:R4''');

-- R5：澄清原两列语义为「本地已配置」，与 mounted 列（OCTOP 真实挂载）区分
ALTER TABLE ai_agent_build MODIFY COLUMN octop_mcp_configured CHAR(1) DEFAULT NULL COMMENT '本地是否已配置MCP(1是 0否)';
ALTER TABLE ai_agent_build MODIFY COLUMN octop_knowledge_uploaded CHAR(1) DEFAULT NULL COMMENT '本地是否已配置知识库(1是 0否)';

DROP PROCEDURE IF EXISTS add_col_if_missing;
