-- 选项类字段：显式数据源类型 + 文本选项内容
-- option_type: remote=远程分类树(sys_category_tree)，text=文本选项
ALTER TABLE `sys_lc_model_column`
  ADD COLUMN `option_type` varchar(20) DEFAULT NULL COMMENT '选项数据源类型：remote远程分类树 / text文本选项' AFTER `tab_display`,
  ADD COLUMN `options` text COMMENT '文本选项内容（option_type=text 时使用）' AFTER `option_type`;
