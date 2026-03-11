-- 辅助规则表
CREATE TABLE `ai_auxiliary_rule` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `rule_content` longtext COMMENT '规则内容',
  `data_service_id` bigint(20) DEFAULT NULL COMMENT '关联数据服务ID',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='辅助规则表';

-- 初始化一条空数据
INSERT INTO `ai_auxiliary_rule` (id, create_time) VALUES (1, NOW());
