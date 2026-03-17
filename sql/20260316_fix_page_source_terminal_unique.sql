-- 1. 先将旧数据的终端类型补充完整（默认设为 pc），防止修改索引时发生冲突
UPDATE `sys_lc_page_source` SET `terminal_type` = 'pc' WHERE `terminal_type` IS NULL OR `terminal_type` = '';

-- 2. 修改唯一索引，从单纯的 page_code 改为 page_code + terminal_type 的组合唯一索引
ALTER TABLE `sys_lc_page_source` DROP INDEX `idx_page_code`;
ALTER TABLE `sys_lc_page_source` ADD UNIQUE INDEX `idx_page_code_terminal` (`page_code`, `terminal_type`);
