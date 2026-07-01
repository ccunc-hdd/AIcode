-- 示例自定义组件的专属数据库初始化 DDL 脚本
-- 当该组件在子应用/开发沙箱中被激活启用时，系统会自动在子应用库中执行此脚本。
CREATE TABLE IF NOT EXISTS `demo_custom_component_log` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `visitor_name` VARCHAR(100) DEFAULT NULL COMMENT '访问者名字',
  `visit_time` DATETIME DEFAULT NULL COMMENT '访问时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自定义组件日志记录表';
