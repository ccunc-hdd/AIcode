-- 1. 为 sys_lc_component 表扩展自定义组件前后端核心字段与分发控制字段
ALTER TABLE `sys_lc_component`
    ADD COLUMN `backend_type` varchar(32) NOT NULL DEFAULT 'NONE' COMMENT '后端类型: SQL | GROOVY | NONE',
    ADD COLUMN `backend_script` longtext DEFAULT NULL COMMENT '后端 Groovy 脚本源码',
    ADD COLUMN `vue_content` longtext DEFAULT NULL COMMENT '前端 Vue 页面源码内容',
    ADD COLUMN `ddl_script` text DEFAULT NULL COMMENT '组件专属建表 DDL SQL',
    ADD COLUMN `owner_app` varchar(64) DEFAULT 'main' COMMENT '开发/上传该组件的源子应用ID',
    ADD COLUMN `is_market` char(1) DEFAULT '0' COMMENT '是否发布到组件市场: 0否 1是';

-- 2. 创建子应用低代码组件启用关系表，用于在多子应用/多数据库隔离架构下，管理市场组件的局部启用状态
CREATE TABLE IF NOT EXISTS `sys_lc_component_sub_app` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `component_code` varchar(64) NOT NULL COMMENT '组件编码',
    `sub_app_id` varchar(64) NOT NULL COMMENT '子应用ID',
    `status` char(1) DEFAULT '1' COMMENT '启用状态: 0禁用 1启用',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `ukey_app_comp` (`sub_app_id`, `component_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='子应用低代码组件启用关系表';
