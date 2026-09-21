-- 自定义注册：关联已发布的低代码页面
ALTER TABLE sys_visitor_register_config
  ADD COLUMN   page_id bigint NULL COMMENT '生成的页面源码ID' AFTER field_mapping;

-- MySQL 8.0.29 以下无 IF NOT EXISTS，可改用下面兼容写法（列已存在会报错，可忽略）
-- ALTER TABLE sys_visitor_register_config ADD COLUMN page_id bigint NULL COMMENT '生成的页面源码ID' AFTER field_mapping;
