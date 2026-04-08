-- ----------------------------
-- 1. 应用信息表 (sys_app)
-- ----------------------------
DROP TABLE IF EXISTS sys_app;
CREATE TABLE sys_app (
  app_id           bigint(20)      NOT NULL                   COMMENT '应用ID',
  app_key          varchar(50)     NOT NULL                   COMMENT '应用唯一标识(如 app_a)',
  app_name         varchar(100)    NOT NULL                   COMMENT '应用名称',
  db_url           varchar(255)    NOT NULL                   COMMENT '数据库连接URL',
  db_username      varchar(50)     NOT NULL                   COMMENT '数据库用户名',
  db_password      varchar(100)    NOT NULL                   COMMENT '数据库密码',
  frontend_url     varchar(255)    DEFAULT ''                 COMMENT '专属前端地址(为空则使用默认)',
  status           char(1)         DEFAULT '0'                COMMENT '状态（0正常 1停用）',
  owner_id         bigint(20)      NOT NULL                   COMMENT '归属人(实施人员/超管)的ID',
  create_by        varchar(64)     DEFAULT ''                 COMMENT '创建者',
  create_time      datetime                                   COMMENT '创建时间',
  update_by        varchar(64)     DEFAULT ''                 COMMENT '更新者',
  update_time      datetime                                   COMMENT '更新时间',
  remark           varchar(500)    DEFAULT ''                 COMMENT '备注',
  PRIMARY KEY (app_id),
  UNIQUE KEY uk_app_key (app_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微应用信息表';

-- ----------------------------
-- 2. 应用配额/限制表 (sys_app_quota)
-- ----------------------------
DROP TABLE IF EXISTS sys_app_quota;
CREATE TABLE sys_app_quota (
  quota_id         bigint(20)      NOT NULL                   COMMENT '配额ID',
  app_id           bigint(20)      NOT NULL                   COMMENT '应用ID',
  max_tables       int(11)         DEFAULT 50                 COMMENT '低代码最大建表数',
  max_rows_per_table int(11)       DEFAULT 10000              COMMENT '单表最大记录数',
  max_users        int(11)         DEFAULT 100                COMMENT '用户数量上限',
  create_by        varchar(64)     DEFAULT ''                 COMMENT '创建者',
  create_time      datetime                                   COMMENT '创建时间',
  update_by        varchar(64)     DEFAULT ''                 COMMENT '更新者',
  update_time      datetime                                   COMMENT '更新时间',
  PRIMARY KEY (quota_id),
  UNIQUE KEY uk_app_id (app_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微应用配额限制表';
