-- 增量迁移：数据服务草稿多版本 / 批次 / base_json / session+page 作用域 pending 唯一
-- 兼容：MySQL 8.0+（使用窗口函数回填 version_no；生成列防双 pending）
-- 说明：若表已含 batch_id / version_no / base_json / pending_uniq，请勿重复执行本脚本；
--       若已按旧版（仅 batch#code）建过 pending_uniq，请改执行 sys_lc_data_service_draft_alter_pending_scope.sql。

ALTER TABLE `sys_lc_data_service_draft`
    ADD COLUMN `batch_id` varchar(64) NULL COMMENT '变更批次ID：页面优化每轮稳定；一键编写可用 sessionId' AFTER `page_id`,
    ADD COLUMN `version_no` int NULL COMMENT '同 session+page+service_code 递增版本号' AFTER `batch_id`,
    ADD COLUMN `base_json` mediumtext COMMENT '正式表当时快照JSON（新增为空）' AFTER `origin_sql`;

-- 历史行：缺省 batch 取 session_id；version 按创建时间递增
UPDATE `sys_lc_data_service_draft`
SET `batch_id` = `session_id`
WHERE `batch_id` IS NULL OR `batch_id` = '';

UPDATE `sys_lc_data_service_draft` d
INNER JOIN (
    SELECT `id`,
           ROW_NUMBER() OVER (
               PARTITION BY `session_id`, `page_id`, `service_code`
               ORDER BY `create_time` ASC, `id` ASC
           ) AS vn
    FROM `sys_lc_data_service_draft`
) t ON d.`id` = t.`id`
SET d.`version_no` = t.vn
WHERE d.`version_no` IS NULL;

ALTER TABLE `sys_lc_data_service_draft`
    MODIFY COLUMN `batch_id` varchar(64) NOT NULL COMMENT '变更批次ID：页面优化每轮稳定；一键编写可用 sessionId',
    MODIFY COLUMN `version_no` int NOT NULL COMMENT '同 session+page+service_code 递增版本号',
    ADD COLUMN `pending_uniq` varchar(256) GENERATED ALWAYS AS (
        IF(`status` = 'pending', CONCAT(`session_id`, '#', `page_id`, '#', `batch_id`, '#', `service_code`), NULL)
    ) STORED COMMENT 'pending 唯一键：session#page#batch#code' AFTER `status`,
    ADD UNIQUE KEY `uk_draft_pending_scope` (`pending_uniq`),
    ADD UNIQUE KEY `uk_draft_session_page_code_ver` (`session_id`, `page_id`, `service_code`, `version_no`),
    ADD KEY `idx_session_page_batch` (`session_id`, `page_id`, `batch_id`);
