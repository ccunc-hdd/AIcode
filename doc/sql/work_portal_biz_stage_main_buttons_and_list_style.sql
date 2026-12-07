-- 通用工作门户业务阶段：主模块按钮（多选）与主模块数据列表样式
-- main_buttons：JSON 数组，可选 add(添加)/edit(修改)/delete(删除)
-- main_list_style：card 卡片样式（默认，兼容历史数据） / table 表格样式
ALTER TABLE sys_lc_work_portal_biz_stage
    ADD COLUMN main_buttons varchar(200) DEFAULT NULL COMMENT '主模块按钮(JSON数组：add添加 edit修改 delete删除)' AFTER main_card_columns,
    ADD COLUMN main_list_style varchar(20) DEFAULT 'card' COMMENT '主模块数据列表样式：card卡片样式 table表格样式' AFTER main_buttons;
