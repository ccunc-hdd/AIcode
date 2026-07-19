-- =============================================================================
-- AI 一键编写 / 页面优化方案 SQL 汇总（all-in-one）
-- 来源方案：doc/oss_ai_lowcode_solution_comparison_report.md
-- 依赖：MySQL 8.0+（生成列、utf8mb4；部分增量脚本使用窗口函数）
--
-- 使用说明：
-- 1) 【全新环境】只执行「一、全新安装」整段即可（含菜单）。
-- 2) 【存量环境】按「二、增量升级」中与当前库状态匹配的小节执行；
--    执行前请用 SHOW COLUMNS / information_schema 确认对象是否已存在。
-- 3) 本文件是本方案唯一部署入口；各分拆脚本仅保留作历史/增量参考。
-- 4) 多应用存量环境必须对主库及每个子应用库分别执行；新建子应用应同步维护 init.sql。
-- =============================================================================

-- #############################################################################
-- 一、全新安装（推荐新库直接执行本段）
-- #############################################################################

-- -----------------------------------------------------------------------------
-- 1.1 Golden SQL 生成日志（ai_sql_gen_log）
-- 分拆脚本：sql/ai_sql_gen_log.sql
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_sql_gen_log (
    id                 bigint         NOT NULL COMMENT '雪花ID',
    template_id        bigint         COMMENT '页面模板ID',
    service_code       varchar(64)    COMMENT '数据服务 code',
    table_name         varchar(64)    COMMENT '主业务表名',
    error_type         varchar(32)    COMMENT 'column_not_exist/table_not_exist/syntax/timeout/none/unknown',
    sql_text           text           COMMENT '当次 SQL（失败为失败稿，成功为定稿）',
    error_msg          text           COMMENT 'validateSql 错误信息，成功可空',
    fixed_sql          text           COMMENT 'autoFix 后的 SQL（如有）',
    retry_count        int            COMMENT '重试次数',
    final_pass         tinyint        NOT NULL COMMENT '1通过 0放弃',
    review_status      varchar(16)    NOT NULL DEFAULT 'pending' COMMENT 'pending|accepted|rejected；默认 pending，绝不自动入选 Golden',
    review_by          varchar(64)    DEFAULT NULL COMMENT '审核人',
    review_time        datetime       DEFAULT NULL COMMENT '审核时间',
    db_dialect         varchar(32)    DEFAULT NULL COMMENT '数据库方言，如 mysql',
    schema_fingerprint varchar(64)    DEFAULT NULL COMMENT 'W1 确认表字段白名单规范化排序后哈希；空则不可入选',
    create_time        datetime       NOT NULL,
    PRIMARY KEY (id),
    KEY idx_table_pass (table_name, final_pass, create_time),
    KEY idx_golden_lookup (table_name, db_dialect, schema_fingerprint, final_pass, review_status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI数据服务SQL生成日志（成功+失败）；Golden 仅 review_status=accepted';

-- -----------------------------------------------------------------------------
-- 1.2 W1/W2/W3 步骤质量遥测（ai_lowcode_step_quality_log）
-- 分拆脚本：sql/ai_lowcode_step_quality_log.sql
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_lowcode_step_quality_log (
    id                      bigint         NOT NULL COMMENT '雪花ID',
    trace_id                varchar(64)    NOT NULL COMMENT '全链路追踪ID',
    template_id             bigint         COMMENT '页面模板ID',
    step_id                 varchar(8)     NOT NULL COMMENT 'W1/W2/W3',
    model                   varchar(64)    COMMENT 'LLM 模型名',
    prompt_id               varchar(32)    COMMENT '提示词ID',
    prompt_version          varchar(64)    COMMENT '原始模板内容 SHA-256',
    first_pass              tinyint        NOT NULL COMMENT '首次 attempt 是否通过：1是 0否',
    final_pass              tinyint        NOT NULL COMMENT '步骤最终是否成功：1是 0否',
    attempt_count           int            NOT NULL DEFAULT 0 COMMENT '真实重试次数',
    input_tokens            int            COMMENT '累计输入 token',
    output_tokens           int            COMMENT '累计输出 token',
    total_tokens            int            COMMENT '累计总 token',
    llm_elapsed_ms          bigint         COMMENT 'LLM 调用累计耗时(ms)',
    step_elapsed_ms         bigint         COMMENT '步骤总耗时(ms)',
    error_type              varchar(32)    COMMENT '失败错误分类',
    golden_sample_count     int            COMMENT 'W2 Golden SQL 样本数',
    schema_linking_enabled  tinyint        COMMENT 'W2 是否启用 Schema Linking：1是 0否',
    create_time             datetime       NOT NULL,
    PRIMARY KEY (id),
    KEY idx_trace_id (trace_id),
    KEY idx_step_model_prompt_time (step_id, model, prompt_version, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码 AI 步骤质量遥测日志';

-- -----------------------------------------------------------------------------
-- 1.3 数据服务草稿（sys_lc_data_service_draft，含多版本/批次/owner）
-- 分拆脚本：sql/sys_lc_data_service_draft.sql
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_lc_data_service_draft (
    id           bigint        NOT NULL COMMENT '雪花ID',
    session_id   varchar(64)   NOT NULL COMMENT 'AI会话ID，对应前端session',
    page_id      bigint        NOT NULL COMMENT '页面ID',
    batch_id     varchar(64)   NOT NULL COMMENT '变更批次ID：页面优化每轮稳定；一键编写可用 sessionId',
    version_no   int           NOT NULL COMMENT '同 session+page+service_code 递增版本号',
    service_code varchar(64)   NOT NULL COMMENT '服务码（与正式表code一致）',
    action       varchar(8)    NOT NULL COMMENT 'add|modify',
    draft_sql    text          COMMENT '草稿SQL',
    origin_sql   text          COMMENT '原始SQL（modify时记录）',
    base_json    mediumtext    COMMENT '正式表当时快照JSON（新增为空）',
    draft_json   mediumtext    COMMENT '完整服务配置快照JSON',
    status       varchar(16)   NOT NULL DEFAULT 'pending' COMMENT 'pending|accepted|rejected',
    pending_uniq varchar(256)  GENERATED ALWAYS AS (
        IF(status = 'pending', CONCAT(session_id, '#', page_id, '#', batch_id, '#', service_code), NULL)
    ) STORED COMMENT 'pending 唯一键：session#page#batch#code',
    create_by    varchar(64)   DEFAULT NULL COMMENT '创建者',
    owner_user_id bigint       DEFAULT NULL COMMENT '草稿所有者用户ID',
    create_time  datetime      NOT NULL COMMENT '创建时间',
    update_time  datetime      DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_draft_pending_scope (pending_uniq),
    UNIQUE KEY uk_draft_session_page_code_ver (session_id, page_id, service_code, version_no),
    KEY idx_session_page (session_id, page_id),
    KEY idx_session_page_batch (session_id, page_id, batch_id),
    KEY idx_session_page_code_status (session_id, page_id, service_code, status),
    KEY idx_draft_owner (owner_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI数据服务草稿暂存表';

-- -----------------------------------------------------------------------------
-- 1.4 页面优化会话归属（sys_lc_page_optimize_session）
-- 分拆脚本：sql/sys_lc_page_optimize_session.sql
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_lc_page_optimize_session (
    id              bigint       NOT NULL COMMENT '雪花ID',
    session_id      varchar(64)  NOT NULL COMMENT '前端 AI 会话 ID',
    page_id         bigint       NOT NULL COMMENT '页面 ID（templateId）',
    owner_user_id   bigint       NOT NULL COMMENT '会话所有者用户 ID',
    owner_username  varchar(64)  NOT NULL COMMENT '会话所有者用户名',
    create_time     datetime     NOT NULL COMMENT '创建时间',
    update_time     datetime     DEFAULT NULL COMMENT '更新时间',
    expire_time     datetime     DEFAULT NULL COMMENT '过期时间（可选）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_optimize_session (session_id),
    KEY idx_optimize_session_page (session_id, page_id),
    KEY idx_optimize_owner (owner_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='页面优化会话归属';

-- -----------------------------------------------------------------------------
-- 1.5 构建产物回滚补偿清理（sys_lc_build_artifact_cleanup）
-- 分拆脚本：sql/sys_lc_build_artifact_cleanup.sql
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_lc_build_artifact_cleanup (
    id           bigint       NOT NULL COMMENT '雪花ID',
    artifact_id  varchar(64)  NOT NULL COMMENT '构建产物 ID',
    module_path  varchar(512) DEFAULT NULL COMMENT '模块路径（便于排查）',
    status       varchar(16)  NOT NULL DEFAULT 'pending' COMMENT 'pending|done',
    retry_count  int          NOT NULL DEFAULT 0 COMMENT '重试次数',
    last_error   varchar(1000) DEFAULT NULL COMMENT '最近一次错误',
    create_time  datetime     NOT NULL COMMENT '创建时间',
    update_time  datetime     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_cleanup_status (status),
    KEY idx_cleanup_artifact (artifact_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='构建产物回滚补偿清理表';

-- -----------------------------------------------------------------------------
-- 1.6 运营菜单：Golden SQL 日志 / 质量看板 / 模板实验
-- 挂在低代码目录 parent_id=5；执行前确认本项目目录 ID 未调整
-- -----------------------------------------------------------------------------


INSERT INTO sys_menu (
    id, menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
) VALUES
    (1900000000000000101, 'Golden SQL 日志', 5, 20, 'aiSqlGenLog',
     'lowCode/aiSqlGenLog/index', NULL, '', 1, 0, 'C', '0', '0',
     'lowcode:aiSqlGenLog:list', 'document-checked',
     'admin', NOW(), 'admin', NOW(), 'AI SQL 生成日志查看（不含页面审核操作）'),
    (1900000000000000111, 'AI 质量看板', 5, 21, 'aiStepQuality',
     'lowCode/aiStepQuality/index', NULL, '', 1, 0, 'C', '0', '0',
     'lowcode:aiStepQuality:list', 'chart',
     'admin', NOW(), 'admin', NOW(), 'W1/W2/W3 质量遥测聚合与明细'),
    (1900000000000000121, '模板出码实验', 5, 22, 'templateCodegenExperiment',
     'ai/templateCodegenExperiment/index', NULL, '', 1, 0, 'C', '0', '0',
     'ai:templateCodegenExperiment:list', 'experiment',
     'admin', NOW(), 'admin', NOW(), '确定性模板出码对照实验控制台（默认不接生产）');


-- #############################################################################
-- 二、增量升级（仅存量库按需执行；全新安装可跳过本段）
-- #############################################################################

-- -----------------------------------------------------------------------------
-- 2.1 ai_sql_gen_log：补审核/方言/指纹列（非幂等，已存在则跳过）
-- 分拆脚本：sql/ai_sql_gen_log.sql 注释段
-- -----------------------------------------------------------------------------
-- ALTER TABLE ai_sql_gen_log
--   ADD COLUMN review_status varchar(16) NOT NULL DEFAULT 'pending' COMMENT 'pending|accepted|rejected' AFTER final_pass,
--   ADD COLUMN review_by varchar(64) DEFAULT NULL COMMENT '审核人' AFTER review_status,
--   ADD COLUMN review_time datetime DEFAULT NULL COMMENT '审核时间' AFTER review_by,
--   ADD COLUMN db_dialect varchar(32) DEFAULT NULL COMMENT '数据库方言' AFTER review_time,
--   ADD COLUMN schema_fingerprint varchar(64) DEFAULT NULL COMMENT 'Schema 指纹' AFTER db_dialect,
--   ADD KEY idx_golden_lookup (table_name, db_dialect, schema_fingerprint, final_pass, review_status, create_time);

-- -----------------------------------------------------------------------------
-- 2.2 草稿表：多版本 / 批次 / base_json / pending 唯一键
-- 分拆脚本：sql/sys_lc_data_service_draft_alter_multiversion.sql
-- 说明：若表已是完整新结构（含 batch_id/version_no/base_json/pending_uniq），勿重复执行
-- -----------------------------------------------------------------------------
-- ALTER TABLE `sys_lc_data_service_draft`
--     ADD COLUMN `batch_id` varchar(64) NULL COMMENT '变更批次ID' AFTER `page_id`,
--     ADD COLUMN `version_no` int NULL COMMENT '版本号' AFTER `batch_id`,
--     ADD COLUMN `base_json` mediumtext COMMENT '正式表当时快照JSON' AFTER `origin_sql`;
--
-- UPDATE `sys_lc_data_service_draft`
-- SET `batch_id` = `session_id`
-- WHERE `batch_id` IS NULL OR `batch_id` = '';
--
-- UPDATE `sys_lc_data_service_draft` d
-- INNER JOIN (
--     SELECT `id`,
--            ROW_NUMBER() OVER (
--                PARTITION BY `session_id`, `page_id`, `service_code`
--                ORDER BY `create_time` ASC, `id` ASC
--            ) AS vn
--     FROM `sys_lc_data_service_draft`
-- ) t ON d.`id` = t.`id`
-- SET d.`version_no` = t.vn
-- WHERE d.`version_no` IS NULL;
--
-- ALTER TABLE `sys_lc_data_service_draft`
--     MODIFY COLUMN `batch_id` varchar(64) NOT NULL COMMENT '变更批次ID',
--     MODIFY COLUMN `version_no` int NOT NULL COMMENT '版本号',
--     ADD COLUMN `pending_uniq` varchar(256) GENERATED ALWAYS AS (
--         IF(`status` = 'pending', CONCAT(`session_id`, '#', `page_id`, '#', `batch_id`, '#', `service_code`), NULL)
--     ) STORED COMMENT 'pending 唯一键：session#page#batch#code' AFTER `status`,
--     ADD UNIQUE KEY `uk_draft_pending_scope` (`pending_uniq`),
--     ADD UNIQUE KEY `uk_draft_session_page_code_ver` (`session_id`, `page_id`, `service_code`, `version_no`),
--     ADD KEY `idx_session_page_batch` (`session_id`, `page_id`, `batch_id`);

-- -----------------------------------------------------------------------------
-- 2.3 草稿表：pending 唯一键从 batch#code 升级为 session#page#batch#code
-- 分拆脚本：sql/sys_lc_data_service_draft_alter_pending_scope.sql
-- 适用：已按旧版 multiversion（pending_uniq=batch#code）建过库的环境
-- -----------------------------------------------------------------------------
-- SET @idx_exists := (
--     SELECT COUNT(1) FROM information_schema.STATISTICS
--     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_lc_data_service_draft'
--       AND INDEX_NAME = 'uk_draft_pending_batch_code'
-- );
-- SET @sql := IF(@idx_exists > 0,
--     'ALTER TABLE `sys_lc_data_service_draft` DROP INDEX `uk_draft_pending_batch_code`',
--     'SELECT ''skip: index uk_draft_pending_batch_code not found'' AS info');
-- PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
--
-- SET @col_exists := (
--     SELECT COUNT(1) FROM information_schema.COLUMNS
--     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_lc_data_service_draft'
--       AND COLUMN_NAME = 'pending_uniq'
-- );
-- SET @sql := IF(@col_exists > 0,
--     'ALTER TABLE `sys_lc_data_service_draft` DROP COLUMN `pending_uniq`',
--     'SELECT ''skip: column pending_uniq not found'' AS info');
-- PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
--
-- SET @scope_idx := (
--     SELECT COUNT(1) FROM information_schema.STATISTICS
--     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_lc_data_service_draft'
--       AND INDEX_NAME = 'uk_draft_pending_scope'
-- );
-- SET @sql := IF(@scope_idx > 0,
--     'SELECT ''skip: uk_draft_pending_scope already exists'' AS info',
--     'ALTER TABLE `sys_lc_data_service_draft`
--         ADD COLUMN `pending_uniq` varchar(256) GENERATED ALWAYS AS (
--             IF(`status` = ''pending'', CONCAT(`session_id`, ''#'', `page_id`, ''#'', `batch_id`, ''#'', `service_code`), NULL)
--         ) STORED COMMENT ''pending 唯一键：session#page#batch#code'' AFTER `status`,
--         ADD UNIQUE KEY `uk_draft_pending_scope` (`pending_uniq`)');
-- PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- -----------------------------------------------------------------------------
-- 2.4 草稿表：补 owner_user_id（非幂等，已存在则跳过）
-- 分拆脚本：sql/sys_lc_data_service_draft_alter_owner.sql
-- -----------------------------------------------------------------------------
-- ALTER TABLE sys_lc_data_service_draft
--     ADD COLUMN owner_user_id bigint DEFAULT NULL COMMENT '草稿所有者用户ID' AFTER create_by,
--     ADD KEY idx_draft_owner (owner_user_id);

-- =============================================================================
-- 分拆脚本对照表
-- =============================================================================
-- sql/ai_sql_gen_log.sql
-- sql/ai_lowcode_step_quality_log.sql
-- sql/sys_lc_data_service_draft.sql
-- sql/sys_lc_data_service_draft_alter_multiversion.sql
-- sql/sys_lc_data_service_draft_alter_pending_scope.sql
-- sql/sys_lc_data_service_draft_alter_owner.sql
-- sql/sys_lc_page_optimize_session.sql
-- sql/sys_lc_build_artifact_cleanup.sql
-- =============================================================================
