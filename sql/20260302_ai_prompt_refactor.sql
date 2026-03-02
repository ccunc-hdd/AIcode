-- 重命名主键字段 prompt_id 为 id
ALTER TABLE `ai_prompt` CHANGE COLUMN `prompt_id` `id` bigint NOT NULL AUTO_INCREMENT COMMENT '提示词ID';

-- 添加逻辑删除字段
ALTER TABLE `ai_prompt` ADD COLUMN `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）';
