-- 角色工作门户配置表
CREATE TABLE IF NOT EXISTS sys_lc_role_work_portal (
  id              bigint       NOT NULL COMMENT '主键',
  role_id         bigint       NOT NULL COMMENT '角色ID',
  portal_name     varchar(200) NOT NULL COMMENT '工作门户名称',
  remark          varchar(1000) DEFAULT NULL COMMENT '备注说明',
  quick_menu_ids  varchar(2000) DEFAULT NULL COMMENT '快捷菜单ID JSON数组',
  main_model_ids  varchar(500)  DEFAULT NULL COMMENT '主要模块ID JSON数组',
  page_id         bigint       DEFAULT NULL COMMENT '生成页面ID',
  menu_id         bigint       DEFAULT NULL COMMENT '生成菜单ID',
  publish_status  char(1)      DEFAULT '0' COMMENT '发布状态：0未生成 1已生成',
  status          char(1)      DEFAULT '0' COMMENT '状态：0正常 1停用',
  create_by       varchar(64)  DEFAULT '' COMMENT '创建者',
  create_time     datetime     DEFAULT NULL COMMENT '创建时间',
  update_by       varchar(64)  DEFAULT '' COMMENT '更新者',
  update_time     datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色工作门户配置';

CREATE TABLE IF NOT EXISTS sys_lc_role_work_portal_stat (
  id              bigint       NOT NULL COMMENT '主键',
  portal_id       bigint       NOT NULL COMMENT '门户配置ID',
  name            varchar(200) DEFAULT NULL COMMENT '统计分析名称',
  remark          varchar(500) DEFAULT NULL COMMENT '备注',
  model_id        bigint       DEFAULT NULL COMMENT '模块ID',
  stat_type       varchar(20)  DEFAULT NULL COMMENT '统计方式：category/number',
  column_name     varchar(100) DEFAULT NULL COMMENT '统计字段物理名',
  order_num       int          DEFAULT 0 COMMENT '排序',
  create_by       varchar(64)  DEFAULT '' COMMENT '创建者',
  create_time     datetime     DEFAULT NULL COMMENT '创建时间',
  update_by       varchar(64)  DEFAULT '' COMMENT '更新者',
  update_time     datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_portal_id (portal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色工作门户统计分析';
