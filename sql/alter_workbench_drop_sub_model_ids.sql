-- 通用工作台配置：移除顶部冗余「子模块」字段（改由分类配置 + 左侧数据列表推导）
ALTER TABLE `sys_lc_workbench_config` DROP COLUMN `sub_model_ids`;
