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

-- 已有库升级（手工按需执行，非幂等）：
-- 1) 执行前请用 SHOW COLUMNS / information_schema 确认目标列与索引是否已存在；
-- 2) 已存在的 ADD COLUMN / ADD KEY 须手工删掉对应行后再执行，否则会报 Duplicate column/key；
-- 3) 本脚本不会自动跳过已存在对象。
-- ALTER TABLE ai_sql_gen_log
--   ADD COLUMN review_status varchar(16) NOT NULL DEFAULT 'pending' COMMENT 'pending|accepted|rejected' AFTER final_pass,
--   ADD COLUMN review_by varchar(64) DEFAULT NULL COMMENT '审核人' AFTER review_status,
--   ADD COLUMN review_time datetime DEFAULT NULL COMMENT '审核时间' AFTER review_by,
--   ADD COLUMN db_dialect varchar(32) DEFAULT NULL COMMENT '数据库方言' AFTER review_time,
--   ADD COLUMN schema_fingerprint varchar(64) DEFAULT NULL COMMENT 'Schema 指纹' AFTER db_dialect,
--   ADD KEY idx_golden_lookup (table_name, db_dialect, schema_fingerprint, final_pass, review_status, create_time);

-- Golden SQL / 质量看板 / 模板实验菜单（挂在低代码目录 ID=5）
DELETE FROM sys_menu
WHERE id IN (
    1900000000000000101, 1900000000000000102,
    1900000000000000111, 1900000000000000121
);

INSERT INTO sys_menu (
    id, menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark, del_flag
) VALUES
    (1900000000000000101, 'Golden SQL 日志', 5, 20, 'aiSqlGenLog',
     'lowCode/aiSqlGenLog/index', NULL, '', 1, 0, 'C', '0', '0',
     'lowcode:aiSqlGenLog:list', 'document-checked',
     'admin', NOW(), 'admin', NOW(), 'AI SQL 生成日志查看（不含页面审核操作）', '0'),
    (1900000000000000111, 'AI 质量看板', 5, 21, 'aiStepQuality',
     'lowCode/aiStepQuality/index', NULL, '', 1, 0, 'C', '0', '0',
     'lowcode:aiStepQuality:list', 'chart',
     'admin', NOW(), 'admin', NOW(), 'W1/W2/W3 质量遥测聚合与明细', '0'),
    (1900000000000000121, '模板出码实验', 5, 22, 'templateCodegenExperiment',
     'ai/templateCodegenExperiment/index', NULL, '', 1, 0, 'C', '0', '0',
     'ai:templateCodegenExperiment:list', 'experiment',
     'admin', NOW(), 'admin', NOW(), '确定性模板出码对照实验控制台（默认不接生产）', '0');
