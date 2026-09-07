-- 布局配置 JSON（含 Logo 路径等）可能超过原 varchar(500) 限制
ALTER TABLE `sys_config`
  MODIFY COLUMN `config_value` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '参数键值';
