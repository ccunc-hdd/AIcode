-- 低代码页面配置表
CREATE TABLE IF NOT EXISTS `low_code_page` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `page_name` VARCHAR(255) NOT NULL COMMENT '页面名称',
  `page_path` VARCHAR(255) NOT NULL COMMENT '页面路径',
  `schema` JSON COMMENT '页面配置JSON',
  `status` TINYINT DEFAULT 1 COMMENT '状态：1-启用，0-禁用',
  `create_by` VARCHAR(50) COMMENT '创建人',
  `create_time` DATETIME COMMENT '创建时间',
  `update_by` VARCHAR(50) COMMENT '更新人',
  `update_time` DATETIME COMMENT '更新时间',
  `remark` VARCHAR(500) COMMENT '备注',
  UNIQUE KEY `uk_page_path` (`page_path`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码页面配置表';

-- 插入示例数据
INSERT INTO `low_code_page` (`page_name`, `page_path`, `schema`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES
('示例页面', '/example', '{"type":"page","title":"示例页面","body":[{"type":"form","mode":"horizontal","body":[{"type":"text","name":"name","label":"姓名"},{"type":"text","name":"email","label":"邮箱"}]}]}', 1, 'admin', NOW(), 'admin', NOW(), '示例页面配置');
