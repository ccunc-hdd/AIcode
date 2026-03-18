-- Add page_id to sys_lc_data_service
ALTER TABLE sys_lc_data_service ADD COLUMN page_id BIGINT(20) DEFAULT NULL COMMENT '关联页面ID' AFTER model_id;
