-- 1. 插入"游客端"字典数据
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '游客端', '3', 'sys_menu_display_range', '', 'warning', 'N', '0', 'admin', sysdate(), '游客端');

-- 2. 更新菜单表显示范围字段注释
ALTER TABLE sys_menu MODIFY COLUMN display_range varchar(100) DEFAULT '0' COMMENT '显示范围（0管理端 1开发端 2用户端 3游客端）';
