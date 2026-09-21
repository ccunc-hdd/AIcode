-- 游客端自定义注册配置
-- 访问控制仅用 status：0正常（可匿名访问）1停用
CREATE TABLE IF NOT EXISTS sys_visitor_register_config (
  id                bigint        NOT NULL COMMENT '主键',
  config_name       varchar(100)  NOT NULL COMMENT '名称',
  page_code         varchar(64)   NOT NULL COMMENT '页面英文名，唯一，用于路由',
  need_audit        char(1)       NOT NULL DEFAULT '0' COMMENT '用户审核：0不需要 1需要',
  sms_enabled       char(1)       NOT NULL DEFAULT '0' COMMENT '手机验证码：0不启用 1启用',
  captcha_enabled   char(1)       NOT NULL DEFAULT '0' COMMENT '图形验证码：0不启用 1启用',
  agreement_text    mediumtext             COMMENT '用户注册协议',
  dept_id           bigint        NOT NULL COMMENT '默认部门',
  role_ids          varchar(500)  NOT NULL COMMENT '默认角色ID JSON数组',
  model_id          bigint                 COMMENT '关联资源模块(模型表)ID，仅1个主表',
  table_name        varchar(100)           COMMENT '冗余物理表名，便于回写查找',
  field_mapping     json                   COMMENT '字段映射 JSON',
  page_id           bigint                 COMMENT '生成的页面源码ID',
  status            char(1)       NOT NULL DEFAULT '0' COMMENT '0正常(可访问) 1停用',
  create_by         varchar(64)   DEFAULT '' COMMENT '创建者',
  create_time       datetime      DEFAULT NULL COMMENT '创建时间',
  update_by         varchar(64)   DEFAULT '' COMMENT '更新者',
  update_time       datetime      DEFAULT NULL COMMENT '更新时间',
  remark            varchar(500)  DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_page_code (page_code),
  KEY idx_table_name (table_name),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游客端自定义注册配置';

-- 若早期已建含 open_public 的表，执行以下迁移（可重复执行前请确认列存在）
-- ALTER TABLE sys_visitor_register_config DROP INDEX idx_open_public;
-- ALTER TABLE sys_visitor_register_config DROP COLUMN open_public;
-- ALTER TABLE sys_visitor_register_config ADD KEY idx_status (status);
