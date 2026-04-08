-- ----------------------------
-- 0. 定义雪花 ID 生成函数（如果不存在）
-- ----------------------------
DROP FUNCTION IF EXISTS func_next_snowflake_id;
DELIMITER //
CREATE FUNCTION func_next_snowflake_id() RETURNS BIGINT(20) DETERMINISTIC
BEGIN
    -- 起始时间戳 (2024-01-01 00:00:00 UTC)
    DECLARE epoch BIGINT DEFAULT 1704067200000;
    DECLARE current_ms BIGINT;
    DECLARE worker_id BIGINT DEFAULT 1;
    DECLARE datacenter_id BIGINT DEFAULT 1;
    DECLARE sequence BIGINT;
    
    -- 获取当前毫秒级时间戳 (MySQL 5.6+ 支持微秒)
    SET current_ms = ROUND(UNIX_TIMESTAMP(NOW(6)) * 1000);
    
    -- 随机生成的序列号 (0-4095) 模拟并发
    SET sequence = FLOOR(RAND() * 4096);
    
    -- 组装雪花ID: (时间差 << 22) | (数据中心 << 17) | (机器 << 12) | 序列号
    RETURN ((current_ms - epoch) << 22) | (datacenter_id << 17) | (worker_id << 12) | sequence;
END //
DELIMITER ;

-- ----------------------------
-- 1. 清理旧数据（防止重复插入导致冲突）
-- ----------------------------
DELETE FROM sys_menu WHERE menu_name IN ('应用管理', '我的应用');
DELETE FROM sys_menu WHERE perms IN ('system:app:list', 'system:app:query', 'system:app:add', 'system:app:edit', 'system:app:remove', 'system:app:enter');

-- ----------------------------
-- 2. 创建一级目录：应用管理 (M级)
-- ----------------------------
SET @app_manage_id = func_next_snowflake_id();

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (@app_manage_id, '应用管理', 0, 10, 'app_manage', NULL, 1, 0, 'M', '0', '0', NULL, 'app', 'admin', sysdate(), '多应用管理总目录');

-- ----------------------------
-- 3. 创建二级菜单：我的应用 (C级)
-- ----------------------------
SET @my_app_id = func_next_snowflake_id();

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (@my_app_id, '我的应用', @app_manage_id, 1, 'my_app', 'system/app/index', 1, 0, 'C', '0', '0', 'system:app:list', 'list', 'admin', sysdate(), '用户拥有的微应用列表');

-- ----------------------------
-- 4. 创建三级按钮权限 (F级)
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (func_next_snowflake_id(), '应用查询', @my_app_id, 1, '#', '', 1, 0, 'F', '0', '0', 'system:app:query', '#', 'admin', sysdate(), '');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (func_next_snowflake_id(), '应用新增', @my_app_id, 2, '#', '', 1, 0, 'F', '0', '0', 'system:app:add', '#', 'admin', sysdate(), '');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (func_next_snowflake_id(), '应用修改', @my_app_id, 3, '#', '', 1, 0, 'F', '0', '0', 'system:app:edit', '#', 'admin', sysdate(), '');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (func_next_snowflake_id(), '应用删除', @my_app_id, 4, '#', '', 1, 0, 'F', '0', '0', 'system:app:remove', '#', 'admin', sysdate(), '');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (func_next_snowflake_id(), '进入应用', @my_app_id, 5, '#', '', 1, 0, 'F', '0', '0', 'system:app:enter', '#', 'admin', sysdate(), '');
