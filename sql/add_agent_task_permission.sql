-- CLI Agent 任务权限（挂在低代码目录 ID=5）
-- 对应后端 @PreAuthorize("@ss.hasPermi('lowcode:agent:submit')")
-- 幂等：先删后插；执行后给目标角色勾选该按钮权限，admin（*:*:*）无需额外授权。

DELETE FROM sys_menu WHERE id = 1900000000000000201;
DELETE FROM sys_role_menu WHERE menu_id = 1900000000000000201;

INSERT INTO sys_menu (
    id, menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark, del_flag
) VALUES
    (1900000000000000201, 'CLI Agent 提交', 5, 23, '', NULL, NULL, '',
     1, 0, 'F', '0', '0', 'lowcode:agent:submit', '#',
     'admin', NOW(), 'admin', NOW(), '低代码页面 CLI Agent 提交/追问/答复/取消/订阅', '0');
