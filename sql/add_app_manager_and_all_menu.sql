-- 全部应用：负责人字段 + 菜单权限
-- 执行库：主库

-- 1. 负责人字段；删除不再使用的 create_by / update_by
ALTER TABLE `sys_app`
  ADD COLUMN `manager_ids` varchar(1000) DEFAULT NULL COMMENT '负责人用户ID，逗号分隔' AFTER `owner_id`,
  DROP COLUMN `create_by`,
  DROP COLUMN `update_by`;

-- 2. 菜单「全部应用」（挂在「应用管理」同级；找不到则挂系统管理 id=1）
SET @parent_id = (
  SELECT parent_id FROM sys_menu
  WHERE component = 'system/app/index' AND menu_type = 'C'
  ORDER BY id LIMIT 1
);
SET @parent_id = IFNULL(@parent_id, 1);

SET @order_num = (
  SELECT IFNULL(MAX(order_num), 0) + 1 FROM sys_menu WHERE parent_id = @parent_id
);

INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, is_frame, is_cache,
  menu_type, visible, status, perms, icon, create_by, create_time, remark
)
SELECT
  UUID_SHORT(), '全部应用', @parent_id, @order_num, 'appAll', 'system/app/all', 1, 0,
  'C', '0', '0', 'system:app:all', 'list', 'admin', NOW(), '查看并管理全部微应用'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_menu WHERE component = 'system/app/all'
);

SET @all_menu_id = (
  SELECT id FROM sys_menu WHERE component = 'system/app/all' ORDER BY id DESC LIMIT 1
);

INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, is_frame, is_cache,
  menu_type, visible, status, perms, icon, create_by, create_time, remark
)
SELECT UUID_SHORT(), '修改所有者', @all_menu_id, 1, '', NULL, 1, 0,
  'F', '0', '0', 'system:app:changeOwner', '#', 'admin', NOW(), ''
FROM DUAL
WHERE @all_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:app:changeOwner');

INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, is_frame, is_cache,
  menu_type, visible, status, perms, icon, create_by, create_time, remark
)
SELECT UUID_SHORT(), '修改负责人', @all_menu_id, 2, '', NULL, 1, 0,
  'F', '0', '0', 'system:app:changeManager', '#', 'admin', NOW(), ''
FROM DUAL
WHERE @all_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:app:changeManager');

-- 3. 给超级管理员角色授权（role_id = 1）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, m.id FROM sys_menu m
WHERE m.perms IN ('system:app:all', 'system:app:changeOwner', 'system:app:changeManager')
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 1 AND rm.menu_id = m.id
  );
