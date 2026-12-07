-- 页面优化会话归属绑定（资源级鉴权）
-- 依赖：MySQL 8.0+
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
