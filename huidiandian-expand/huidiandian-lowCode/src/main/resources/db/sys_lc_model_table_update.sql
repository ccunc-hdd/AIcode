-- 给低代码模型大表加入模块分类字段，关联 sys_category_tree 树
ALTER TABLE `sys_lc_model_table` 
ADD COLUMN `category_id` bigint(20) DEFAULT NULL COMMENT '所属模块分类ID(关联sys_category_tree.id)' AFTER `id`;
