-- 数据服务配置表
CREATE TABLE IF NOT EXISTS `sys_lc_data_service` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) NOT NULL COMMENT '接口服务名称',
  `code` varchar(100) NOT NULL COMMENT '服务编码（唯一标识，用于API路径的/api/lc/data-service/{code}）',
  `type` char(1) NOT NULL COMMENT '服务类型（1:基于模型配置, 2:自定义SQL查询）',
  `model_id` bigint(20) DEFAULT NULL COMMENT '关联的低代码模型表ID（type=1时必填）',
  `config_json` text COMMENT '查询配置详情（JSON格式，例如筛选条件、返回列）',
  `custom_sql` text COMMENT '自定义SQL语句（type=2时必填）',
  `req_params_json` text COMMENT '请求参数定义（JSON格式描述）',
  `res_params_json` text COMMENT '响应参数定义（JSON格式描述）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `is_cache` char(1) DEFAULT '0' COMMENT '是否开启缓存 0否 1是',
  `cache_time` int(11) DEFAULT 60 COMMENT '缓存时长(秒)',
  `is_limit` char(1) DEFAULT '0' COMMENT '是否开启限流 0否 1是',
  `limit_count` int(11) DEFAULT 100 COMMENT '限流次数',
  `limit_time` int(11) DEFAULT 60 COMMENT '限流时间窗口(秒)',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码数据服务配置表';

-- 菜单SQL (可选：用于在系统中展示)
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('数据服务', 5, 1, 'dataService', 'lowCode/dataService/index', 1, 0, 'C', '0', '0', 'lowcode:dataService:list', 'code', 'admin', sysdate(), '', null, '数据服务菜单');

-- 按钮相关权限
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('数据服务查询', (select menu_id from (select menu_id from sys_menu where menu_name = '数据服务') t), 1,  '#', '', 1, 0, 'F', '0', '0', 'lowcode:dataService:query', '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('数据服务新增', (select menu_id from (select menu_id from sys_menu where menu_name = '数据服务') t), 2,  '#', '', 1, 0, 'F', '0', '0', 'lowcode:dataService:add', '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('数据服务修改', (select menu_id from (select menu_id from sys_menu where menu_name = '数据服务') t), 3,  '#', '', 1, 0, 'F', '0', '0', 'lowcode:dataService:edit', '#', 'admin', sysdate(), '', null, '');

insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
values('数据服务删除', (select menu_id from (select menu_id from sys_menu where menu_name = '数据服务') t), 4,  '#', '', 1, 0, 'F', '0', '0', 'lowcode:dataService:remove', '#', 'admin', sysdate(), '', null, '');
