-- 低代码模块读写分离改造 DDL
-- 为主数据库 sys_app 表新增从库配置字段
-- 执行时间: 2026-05-11

ALTER TABLE `sys_app`
  ADD COLUMN `db_slave_url`      varchar(512) DEFAULT NULL COMMENT '微应用从数据库(读库) JDBC URL',
  ADD COLUMN `db_slave_username` varchar(128) DEFAULT NULL COMMENT '微应用从数据库用户名',
  ADD COLUMN `db_slave_password` varchar(128) DEFAULT NULL COMMENT '微应用从数据库密码';
