CREATE TABLE `sys_category_tree` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `category_type` varchar(50) NOT NULL COMMENT '类别编码(用于隔离不同维度的树，如 region, product_type)',
  `parent_id` bigint(20) DEFAULT '0' COMMENT '父级ID(0代表顶级节点)',
  `ancestors` varchar(255) DEFAULT '' COMMENT '祖级列表(逗号分隔，如 0,1,5)',
  `node_name` varchar(100) NOT NULL COMMENT '节点名称',
  `node_value` varchar(100) DEFAULT NULL COMMENT '节点值(供程序读取的关键value)',
  `order_num` int(4) DEFAULT '0' COMMENT '显示顺序',
  `status` char(1) DEFAULT '0' COMMENT '状态(0正常 1停用)',
  `ext_data` json DEFAULT NULL COMMENT '极高扩展性：特定树的额外属性可存在这个JSON里(例如商品树的logo图url)',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_type_parent` (`category_type`, `parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全局通用多类别树形明细表';
