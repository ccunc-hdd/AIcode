-- Add module_name to sys_lc_model_table
ALTER TABLE sys_lc_model_table ADD COLUMN module_name VARCHAR(100) DEFAULT NULL COMMENT '业务模块名(例如: system)' AFTER table_name;
