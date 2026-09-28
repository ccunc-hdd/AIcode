-- 通用工作门户业务阶段：主模块数据卡片列数（1=一行一个通栏，2=一行两个）
ALTER TABLE sys_lc_work_portal_biz_stage
    ADD COLUMN main_card_columns char(1) DEFAULT '2' COMMENT '主模块数据卡片列数：1一行一个 2一行两个' AFTER show_main_query;
