-- 将列表权限与详情查看权限拆分。
-- 历史配置按原 can_view 值初始化，保证升级后列表访问行为不变。
ALTER TABLE `sys_lc_model_role`
    ADD COLUMN `can_list` tinyint(1) NOT NULL DEFAULT 0 COMMENT '列表权限 (1:有 0:无)' AFTER `model_id`;

UPDATE `sys_lc_model_role`
SET `can_list` = `can_view`;
