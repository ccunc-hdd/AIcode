-- 自定义注册菜单（挂在「系统管理」下）
-- id 为雪花主键（表无自增），脚本可重复执行
-- 注意：门户基础配置 path 勿使用 index（会与首页路由名 Index 冲突导致页面空白），统一用 base

-- 兼容：若早期已写入 path=index，执行时自动纠正
UPDATE sys_menu
SET path = 'base',
    route_name = 'VisitorPortalConfig',
    update_time = NOW()
WHERE id = 2100401000000000007
  AND path = 'index';

-- 1) 目录：游客端配置
INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000001, '游客端配置', 1, 11, 'visitorConfig', NULL, '', '',
  '1', '0', 'M', '0', '0', '', 'peoples',
  'admin', NOW(), '游客端门户与注册相关配置', '0', '1'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_menu WHERE id = 2100401000000000001
)
AND NOT EXISTS (
  SELECT 1 FROM sys_menu WHERE parent_id = 1 AND path = 'visitorConfig' AND menu_type = 'M'
);

-- 若目录已按 path 存在但 id 不同，取已有目录 id
SET @visitor_cfg_dir_id = (
  SELECT id FROM sys_menu
  WHERE parent_id = 1 AND path = 'visitorConfig' AND menu_type = 'M'
  ORDER BY id
  LIMIT 1
);

-- 2) 菜单：自定义注册
INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000002, '自定义注册', @visitor_cfg_dir_id, 2, 'register',
  'system/visitorConfig/register', '', '',
  '1', '0', 'C', '0', '0', 'system:visitorRegister:list', 'user',
  'admin', NOW(), '自定义注册配置：pageCode 路由 /register/{pageCode}', '0', '1'
FROM DUAL
WHERE @visitor_cfg_dir_id IS NOT NULL
AND NOT EXISTS (
  SELECT 1 FROM sys_menu WHERE id = 2100401000000000002
)
AND NOT EXISTS (
  SELECT 1 FROM sys_menu
  WHERE parent_id = @visitor_cfg_dir_id AND path = 'register' AND menu_type = 'C'
);

SET @visitor_register_menu_id = (
  SELECT id FROM sys_menu
  WHERE parent_id = @visitor_cfg_dir_id AND path = 'register' AND menu_type = 'C'
  ORDER BY id
  LIMIT 1
);

-- 3) 按钮权限
INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000003, '注册配置查询', @visitor_register_menu_id, 1, '', '', '', '',
  '1', '0', 'F', '0', '0', 'system:visitorRegister:query', '#',
  'admin', NOW(), '', '0', '1'
FROM DUAL
WHERE @visitor_register_menu_id IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000003)
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = @visitor_register_menu_id AND perms = 'system:visitorRegister:query');

INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000004, '注册配置新增', @visitor_register_menu_id, 2, '', '', '', '',
  '1', '0', 'F', '0', '0', 'system:visitorRegister:add', '#',
  'admin', NOW(), '', '0', '1'
FROM DUAL
WHERE @visitor_register_menu_id IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000004)
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = @visitor_register_menu_id AND perms = 'system:visitorRegister:add');

INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000005, '注册配置修改', @visitor_register_menu_id, 3, '', '', '', '',
  '1', '0', 'F', '0', '0', 'system:visitorRegister:edit', '#',
  'admin', NOW(), '', '0', '1'
FROM DUAL
WHERE @visitor_register_menu_id IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000005)
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = @visitor_register_menu_id AND perms = 'system:visitorRegister:edit');

INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000006, '注册配置删除', @visitor_register_menu_id, 4, '', '', '', '',
  '1', '0', 'F', '0', '0', 'system:visitorRegister:remove', '#',
  'admin', NOW(), '', '0', '1'
FROM DUAL
WHERE @visitor_register_menu_id IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000006)
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = @visitor_register_menu_id AND perms = 'system:visitorRegister:remove');

-- 4) 可选：同步挂「门户基础配置」到同目录（页面 system/visitorConfig/index 已存在）
INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000007, '门户基础配置', @visitor_cfg_dir_id, 1, 'base',
  'system/visitorConfig/index', '', 'VisitorPortalConfig',
  '1', '0', 'C', '0', '0', 'system:visitorConfig:list', 'guide',
  'admin', NOW(), '游客端站点名称/Logo/头底模板等', '0', '1'
FROM DUAL
WHERE @visitor_cfg_dir_id IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000007)
AND NOT EXISTS (
  SELECT 1 FROM sys_menu
  WHERE parent_id = @visitor_cfg_dir_id AND path IN ('base', 'index') AND menu_type = 'C'
);
