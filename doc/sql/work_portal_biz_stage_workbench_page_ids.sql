-- =============================================================================
-- 通用工作门户业务阶段：工作台支持多选
-- 新增 workbench_page_ids（JSON 数组，存放多个工作台页面ID），
-- 原 workbench_page_id 保留以兼容历史配置（读取时以多选列表为准，为空则回退旧字段）。
-- 适用库：主库 base-ry、各子应用库 db_{appKey}
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h <host> -P <port> -uroot -p -D <库名> -e "source <本文件>"
-- =============================================================================

ALTER TABLE `sys_lc_work_portal_biz_stage`
    ADD COLUMN `workbench_page_ids` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci
        NULL DEFAULT NULL COMMENT '工作台页面ID列表(JSON数组，支持多选，可配置多个工作台入口)' AFTER `workbench_page_id`;
