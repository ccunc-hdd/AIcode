-- 草稿表增加稳定所有者 userId（防御性 SQL 条件，配合 session-owner 门禁）
-- 依赖：已执行 sys_lc_data_service_draft.sql
ALTER TABLE sys_lc_data_service_draft
    ADD COLUMN owner_user_id bigint DEFAULT NULL COMMENT '草稿所有者用户ID' AFTER create_by,
    ADD KEY idx_draft_owner (owner_user_id);
