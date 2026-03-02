-- 插入字典类型
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('菜单显示范围', 'sys_menu_display_range', '0', 'admin', sysdate(), '菜单显示范围列表');

-- 插入字典数据
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '管理端', '0', 'sys_menu_display_range', '', 'primary', 'Y', '0', 'admin', sysdate(), '管理端');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '开发端', '1', 'sys_menu_display_range', '', 'success', 'N', '0', 'admin', sysdate(), '开发端');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '用户端', '2', 'sys_menu_display_range', '', 'info', 'N', '0', 'admin', sysdate(), '用户端');
