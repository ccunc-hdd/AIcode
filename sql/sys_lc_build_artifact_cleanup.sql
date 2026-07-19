-- 构建产物事务回滚补偿清理表
-- 当发布事务回滚后 DELETE /artifacts/{artifactId} 失败时写入，供后续重试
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
