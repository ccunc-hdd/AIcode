-- =============================================================================
-- 自定义注册（游客端）一键脚本（可重复执行）
-- 覆盖：配置表 DDL / 历史列迁移 / 用户待审核状态 / 菜单权限 / 短信系统参数
--
-- 使用说明：
--   1. 在目标库执行本文件即可（新库、已有库均可）
--   2. 旧拆分脚本已废弃，请勿再单独执行：
--        visitor_register_config.sql
--        visitor_register_page_id.sql
--        visitor_register_menu.sql
--        visitor_register_sys_config.sql
--        sys_user_status_pending.sql
--   3. 短信账号请在「系统参数」sys.sms.account 中按实际填写（本脚本仅插入占位，已存在则跳过）
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. 配置表 DDL（最终结构，含 page_id）
-- -----------------------------------------------------------------------------
-- 访问控制仅用 status：0正常（可匿名访问）1停用
-- need_audit=1 时注册用户写入 sys_user.status=2（待审核）
CREATE TABLE IF NOT EXISTS sys_visitor_register_config (
  id                bigint        NOT NULL COMMENT '主键',
  config_name       varchar(100)  NOT NULL COMMENT '名称',
  page_code         varchar(64)   NOT NULL COMMENT '页面英文名，唯一，用于路由 /register/{pageCode}',
  need_audit        char(1)       NOT NULL DEFAULT '0' COMMENT '用户审核：0不需要 1需要',
  sms_enabled       char(1)       NOT NULL DEFAULT '0' COMMENT '手机验证码：0不启用 1启用',
  captcha_enabled   char(1)       NOT NULL DEFAULT '0' COMMENT '图形验证码：0不启用 1启用',
  agreement_text    mediumtext             COMMENT '用户注册协议',
  dept_id           bigint        NOT NULL COMMENT '默认部门',
  role_ids          varchar(500)  NOT NULL COMMENT '默认角色ID JSON数组',
  model_id          bigint                 COMMENT '关联资源模块(模型表)ID，仅1个主表',
  table_name        varchar(100)           COMMENT '冗余物理表名，便于业务回写查找',
  field_mapping     json                   COMMENT '字段映射 JSON',
  page_id           bigint                 COMMENT '生成的页面源码ID',
  status            char(1)       NOT NULL DEFAULT '0' COMMENT '0正常(可访问) 1停用',
  create_by         varchar(64)   DEFAULT '' COMMENT '创建者',
  create_time       datetime      DEFAULT NULL COMMENT '创建时间',
  update_by         varchar(64)   DEFAULT '' COMMENT '更新者',
  update_time       datetime      DEFAULT NULL COMMENT '更新时间',
  remark            varchar(500)  DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_page_code (page_code),
  KEY idx_table_name (table_name),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游客端自定义注册配置';

-- -----------------------------------------------------------------------------
-- 2. 历史库迁移：补 page_id / 去掉早期 open_public / 补 idx_status
-- -----------------------------------------------------------------------------
-- 2.1 page_id
SET @vr_page_id_exists = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_visitor_register_config'
    AND COLUMN_NAME = 'page_id'
);
SET @vr_sql = IF(@vr_page_id_exists = 0,
  'ALTER TABLE sys_visitor_register_config ADD COLUMN page_id bigint NULL COMMENT ''生成的页面源码ID'' AFTER field_mapping',
  'SELECT 1');
PREPARE vr_stmt FROM @vr_sql;
EXECUTE vr_stmt;
DEALLOCATE PREPARE vr_stmt;

-- 2.2 早期 open_public 索引与列（存在才删）
SET @vr_idx_open = (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_visitor_register_config'
    AND INDEX_NAME = 'idx_open_public'
);
SET @vr_sql = IF(@vr_idx_open > 0,
  'ALTER TABLE sys_visitor_register_config DROP INDEX idx_open_public',
  'SELECT 1');
PREPARE vr_stmt FROM @vr_sql;
EXECUTE vr_stmt;
DEALLOCATE PREPARE vr_stmt;

SET @vr_col_open = (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_visitor_register_config'
    AND COLUMN_NAME = 'open_public'
);
SET @vr_sql = IF(@vr_col_open > 0,
  'ALTER TABLE sys_visitor_register_config DROP COLUMN open_public',
  'SELECT 1');
PREPARE vr_stmt FROM @vr_sql;
EXECUTE vr_stmt;
DEALLOCATE PREPARE vr_stmt;

-- 2.3 idx_status
SET @vr_idx_status = (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_visitor_register_config'
    AND INDEX_NAME = 'idx_status'
);
SET @vr_sql = IF(@vr_idx_status = 0,
  'ALTER TABLE sys_visitor_register_config ADD KEY idx_status (status)',
  'SELECT 1');
PREPARE vr_stmt FROM @vr_sql;
EXECUTE vr_stmt;
DEALLOCATE PREPARE vr_stmt;

-- -----------------------------------------------------------------------------
-- 3. 用户账号状态：0正常 1停用 2待审核
--    need_audit=1 注册时写 status=2；管理员在用户管理「通过」后改为 0
-- -----------------------------------------------------------------------------
ALTER TABLE sys_user
  MODIFY COLUMN status char(1) DEFAULT '0' COMMENT '账号状态（0正常 1停用 2待审核）';

-- -----------------------------------------------------------------------------
-- 4. 菜单（挂在「系统管理」下，雪花主键，可重复执行）
--    注意：门户基础配置 path 勿用 index（与首页路由名 Index 冲突），统一用 base
-- -----------------------------------------------------------------------------
UPDATE sys_menu
SET path = 'base',
    route_name = 'VisitorPortalConfig',
    update_time = NOW()
WHERE id = 2100401000000000007
  AND path = 'index';

-- 4.1 目录：游客端配置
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
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000001)
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 1 AND path = 'visitorConfig' AND menu_type = 'M');

SET @visitor_cfg_dir_id = (
  SELECT id FROM sys_menu
  WHERE parent_id = 1 AND path = 'visitorConfig' AND menu_type = 'M'
  ORDER BY id
  LIMIT 1
);

-- 4.2 菜单：自定义注册
INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, `query`, route_name,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, remark, display_range, is_mobile
)
SELECT
  2100401000000000002, '自定义注册', @visitor_cfg_dir_id, 2, 'register',
  'system/visitorConfig/register', '', 'VisitorRegisterConfig',
  '1', '0', 'C', '0', '0', 'system:visitorRegister:list', 'user',
  'admin', NOW(), '自定义注册配置：pageCode 路由 /register/{pageCode}', '0', '1'
FROM DUAL
WHERE @visitor_cfg_dir_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 2100401000000000002)
  AND NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE parent_id = @visitor_cfg_dir_id AND path = 'register' AND menu_type = 'C'
  );

-- 已存在时纠正 route_name，避免与门户网站下同 path=register 的菜单路由名冲突导致 404
UPDATE sys_menu
SET route_name = 'VisitorRegisterConfig',
    update_time = NOW()
WHERE id = 2100401000000000002
  AND (route_name IS NULL OR route_name = '' OR route_name = 'Register');

UPDATE sys_menu
SET route_name = 'PortalVisitorRegister',
    update_time = NOW()
WHERE id = 178877203173561605
  AND (route_name IS NULL OR route_name = '' OR route_name = 'Register');

SET @visitor_register_menu_id = (
  SELECT id FROM sys_menu
  WHERE parent_id = @visitor_cfg_dir_id AND path = 'register' AND menu_type = 'C'
  ORDER BY id
  LIMIT 1
);

-- 4.3 按钮权限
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

-- 4.4 可选：同目录挂「门户基础配置」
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

-- 4.5 角色菜单授权（否则非超管账号访问 /system/visitorConfig/register 会 404）
--     授权给：超级管理员(1) + 已拥有系统管理相关菜单的角色
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM (
  SELECT DISTINCT rm.role_id
  FROM sys_role_menu rm
  WHERE rm.menu_id IN (1, 100, 101)
  UNION SELECT 1
) r
JOIN (
  SELECT 2100401000000000001 AS menu_id UNION ALL
  SELECT 2100401000000000002 UNION ALL
  SELECT 2100401000000000003 UNION ALL
  SELECT 2100401000000000004 UNION ALL
  SELECT 2100401000000000005 UNION ALL
  SELECT 2100401000000000006 UNION ALL
  SELECT 2100401000000000007
) m
WHERE NOT EXISTS (
  SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = m.menu_id
);

-- -----------------------------------------------------------------------------
-- 5. 系统参数：短信运营商（创蓝云智模板短信）
--    开启注册仍沿用 sys.account.registerUser，本脚本不重复插入
--    已存在 sys.sms.account 则跳过插入；仅对缺 apiUrl 的旧 JSON 做补齐
-- -----------------------------------------------------------------------------
INSERT INTO sys_config (
  id, config_name, config_key, config_value, config_type,
  create_by, create_time, remark
)
SELECT
  2100401000000000010,
  '短信运营商-账号密码',
  'sys.sms.account',
  '{"username":"YZM5091246","password":"ukx6eW8Xw","templateId":"1022682027","signature":"北京苏柏亚科技有限公司","apiUrl":"https://smssh.253.com/msg/sms/v2/tpl/send"}',
  'Y',
  'admin',
  NOW(),
  '创蓝云智短信：username/password 为 API 账号密码；templateId 为默认模板；signature 如【签名】可空；apiUrl 可空用默认。请在系统参数中填写真实值。'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_config WHERE config_key = 'sys.sms.account'
);

UPDATE sys_config
SET config_value = JSON_SET(
      config_value,
      '$.templateId', IFNULL(JSON_UNQUOTE(JSON_EXTRACT(config_value, '$.templateId')), ''),
      '$.signature', IFNULL(JSON_UNQUOTE(JSON_EXTRACT(config_value, '$.signature')), ''),
      '$.apiUrl', IFNULL(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(config_value, '$.apiUrl')), ''),
                        'https://smssh.253.com/msg/sms/v2/tpl/send')
    ),
    remark = '创蓝云智短信：username/password 为 API 账号密码；templateId 为默认模板；signature 如【签名】可空；apiUrl 可空用默认',
    update_time = NOW()
WHERE config_key = 'sys.sms.account'
  AND JSON_VALID(config_value)
  AND JSON_EXTRACT(config_value, '$.apiUrl') IS NULL;
