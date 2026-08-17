-- 课程信息(lc_kcxx / modelId=337957171545378816) 角色权限与数据范围
-- app=cfuqr1 → db_cfuqr1
-- 角色：1超管 / 2普通角色 / 100领导 / 101员工 / 102游客

DELETE FROM sys_lc_model_role WHERE model_id = 337957171545378816;
DELETE FROM sys_lc_model_data_scope WHERE model_id = 337957171545378816;

-- 超管：全部操作
INSERT INTO sys_lc_model_role
(role_id, model_id, can_list, can_add, can_edit, can_view, can_delete, can_download, can_preview, can_import, can_export)
VALUES
(1, 337957171545378816, 1, 1, 1, 1, 1, 1, 1, 1, 1);

-- 领导：仅列表+详情查看
INSERT INTO sys_lc_model_role
(role_id, model_id, can_list, can_add, can_edit, can_view, can_delete, can_download, can_preview, can_import, can_export)
VALUES
(100, 337957171545378816, 1, 0, 0, 1, 0, 0, 0, 0, 0);

-- 员工：增删改查
INSERT INTO sys_lc_model_role
(role_id, model_id, can_list, can_add, can_edit, can_view, can_delete, can_download, can_preview, can_import, can_export)
VALUES
(101, 337957171545378816, 1, 1, 1, 1, 1, 0, 0, 1, 1);

-- 普通角色：仅列表，无详情/增删改
INSERT INTO sys_lc_model_role
(role_id, model_id, can_list, can_add, can_edit, can_view, can_delete, can_download, can_preview, can_import, can_export)
VALUES
(2, 337957171545378816, 1, 0, 0, 0, 0, 0, 0, 0, 0);

-- 数据范围：超管全部、领导/普通本单位、员工本人
INSERT INTO sys_lc_model_data_scope (role_id, model_id, data_scope) VALUES
(1, 337957171545378816, 'ALL'),
(100, 337957171545378816, 'UNIT'),
(101, 337957171545378816, 'SELF'),
(2, 337957171545378816, 'UNIT');
