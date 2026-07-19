-- AI 数据服务草稿暂存表（多版本 + 批次隔离 + Diff 快照）
-- 依赖：MySQL 8.0+（生成列、utf8mb4_0900_ai_ci；窗口函数仅用于增量迁移脚本）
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
    -- 仅 pending 行非空，保证同 session+page+batch+code 至多一条 pending（MySQL 允许多个 NULL）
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
