-- 为 sys_lc_page_source 表添加页面描述字段
ALTER TABLE `sys_lc_page_source` ADD COLUMN `page_description` varchar(1000) DEFAULT NULL COMMENT '页面描述' AFTER `page_name`;
