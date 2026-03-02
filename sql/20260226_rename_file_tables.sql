-- 1. 重命名文件夹表
ALTER TABLE `sys_lc_folder` RENAME TO `sys_folder`;
ALTER TABLE `sys_folder` CHANGE COLUMN `folder_name` `folder_name` varchar(100) NOT NULL COMMENT '文件夹名称';

-- 2. 重构文件表
ALTER TABLE `sys_lc_file` RENAME TO `sys_file`;
-- 之前为了兼容 lowCode 增加的字段这里保持，但命名已经去除了 lc
