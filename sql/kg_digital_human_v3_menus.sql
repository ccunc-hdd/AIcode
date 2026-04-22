-- =========================================================================
-- 智慧教学平台 V3 进阶功能点菜单与权限 SQL (基于已有菜单目录)
-- 适用范围：知识图谱导入导出、成员管理、数字人定制、音视频重制与智能剪辑工坊
-- 使用雪花 ID (Snowflake ID) 作为主键 id
-- 已避开 V1/V2 版本已占用的 001-008 范围
-- =========================================================================

-- 1. 知识图谱 (1800000000000000002) 的新增功能权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000020, '图谱导入', 1800000000000000002, 5, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:import', '#', 'admin', sysdate(), '知识图谱Excel/Xmind文件导入');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000021, '图谱导出', 1800000000000000002, 6, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:export', '#', 'admin', sysdate(), '知识图谱数据导出');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000022, '共建成员管理', 1800000000000000002, 7, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:member', '#', 'admin', sysdate(), '知识图谱共建权限分配');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000023, '图谱分享与发布', 1800000000000000002, 8, '#', '', 1, 0, 'F', '0', '0', 'ai:kg:publish', '#', 'admin', sysdate(), '知识图谱跨单位发布共享');


-- 2. 数字教员 (1800000000000000003) 的新增功能权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000024, '专属声纹定制', 1800000000000000003, 3, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:train', '#', 'admin', sysdate(), '提交声纹与数字形象克隆训练任务');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000025, '录播变身重制', 1800000000000000003, 4, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:remix', '#', 'admin', sysdate(), '发起原有视频分离人声及数字人重制任务');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000026, '智能文案生成', 1800000000000000003, 5, '#', '', 1, 0, 'F', '0', '0', 'ai:dh:script', '#', 'admin', sysdate(), '基于大模型生成分镜与播报脚本');


-- 3. 智能助手与剪辑工坊 (1800000000000000004) 的新增页面及按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000027, '音视频剪辑工坊', 1800000000000000001, 4, 'editor', 'thirdParty/assist/MediaEditorPanel', 1, 0, 'C', '1', '0', 'ai:assist:editor', 'video-camera', 'admin', sysdate(), '专业级多轨AI智能音视频编辑器');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000028, '智能课件挂载', 1800000000000000004, 2, '#', '', 1, 0, 'F', '0', '0', 'ai:assist:resource', '#', 'admin', sysdate(), '大模型推荐与智能挂载视频/PPT资源');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000029, '智能出题机', 1800000000000000004, 3, '#', '', 1, 0, 'F', '0', '0', 'ai:assist:exam', '#', 'admin', sysdate(), '调用大模型围绕知识点动态命题');


-- 4. 内容合规与安全审核 (系统级或平台级)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1800000000000000030, '内容安全审核', 1800000000000000001, 5, 'security', 'thirdParty/security/index', 1, 0, 'C', '0', '0', 'ai:security:audit', 'shield', 'admin', sysdate(), '调用阿里云 Green SDK 的合规与敏感词审计日志视图');
-- 知识图谱广场 (Square.vue) 菜单配置
-- id 使用雪花 ID 逻辑递增
INSERT INTO sys_menu (
    id, 
    menu_name, 
    parent_id, 
    order_num, 
    path, 
    component, 
    is_frame, 
    is_cache, 
    menu_type, 
    visible, 
    status, 
    perms, 
    icon, 
    create_by, 
    create_time, 
    remark
)
VALUES (
    1800000000000000031, 
    '知识图谱广场', 
    1800000000000000001, -- 挂载在三方能力大类下
    6, 
    'kgSquare', 
    'thirdParty/kg/Square', 
    1, 
    0, 
    'C',                -- 菜单类型：目录C
    '1',                -- 是否可见：是
    '0',                -- 状态：正常
    'ai:kg:square',     -- 权限标识
    'collection',       -- 图标
    'admin', 
    sysdate(), 
    '公开浏览已发布的精品知识图谱资产'
);
