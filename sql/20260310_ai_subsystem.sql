-- 子系统表
CREATE TABLE `ai_subsystem` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subsystem_name` varchar(100) NOT NULL COMMENT '子系统名称',
  `category_id` bigint(20) DEFAULT NULL COMMENT '类别ID（关联 sys_category_tree）',
  `project_requirement` longtext COMMENT '项目需求',
  `requirement_response` longtext COMMENT '需求响应',
  `functional_module` longtext COMMENT '功能模块',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='子系统表';
