-- =============================================================================
-- 慧点点 · 应用库结构通用同步脚本（全库动态遍历版）
-- -----------------------------------------------------------------------------
-- 用途：生产环境更新代码后执行本脚本，把「所有低代码应用库」的表结构/初始化数据
--       一次性对齐到当前版本，替代过去“硬编码库名 + 一次性”的补丁脚本。
--
-- 做法：
--   1. 通过 information_schema 自动发现所有含低代码核心表
--      （sys_lc_model_column / sys_lc_component）的库 —— 主库与全部子应用库自动纳入，
--      新建应用无需再手工登记库名；
--   2. 变更定义集中存放在 hdd_tools.schema_sync_step 清单表，逐库按清单执行：
--        table  —— 表不存在时建表（含 {{DB}} 占位符，自动替换为目标库）
--        column —— 表存在但列缺失时 ADD COLUMN
--        sql    —— 每库都执行的幂等语句（菜单、系统参数等）
--   3. 只做「补」不做「改/删」：不 DROP、不 MODIFY、不 DELETE 任何业务数据。
--
-- 执行方式（任选其一）：
--   CLI ：mysql -uroot -p -P3306 < sql/patch/schema-sync-all-dbs.sql
--   客户端：Navicat 等整段运行（需支持 DELIMITER）
--
-- 预演（只看计划不落库）：把文末 “CALL hdd_sync_all(0)” 改成 CALL hdd_sync_all(1);
-- 执行日志：hdd_tools.schema_sync_log（batch_id 区分每次运行）
--
-- 以后新增变更怎么加：
--   在文末“变更清单”区追加一行 INSERT ... ON DUPLICATE KEY UPDATE 即可，例如
--     ('column','sys_lc_xxx','new_col',"new_col varchar(64) DEFAULT '' COMMENT '新列'",'column:sys_lc_xxx:new_col',1,'#1234 需求'),
--   重跑脚本即可对所有库生效。enabled=0 可跳过某一步骤（重跑不会覆盖该值）。
-- =============================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `hdd_tools` DEFAULT CHARACTER SET utf8mb4;
USE `hdd_tools`;

-- -----------------------------------------------------------------------------
-- 0. 清单表与日志表（首次运行自动创建）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `schema_sync_step` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `step_type` VARCHAR(16) NOT NULL COMMENT 'table=缺表建表 / column=缺列加列 / sql=每库执行（须幂等）',
  `table_name` VARCHAR(64) DEFAULT NULL COMMENT '目标表名（table/column 必填）',
  `column_name` VARCHAR(64) DEFAULT NULL COMMENT '目标列名（column 必填）',
  `step_sql` LONGTEXT NOT NULL COMMENT 'SQL 片段；可用 {{DB}} 代表目标库名',
  `step_key` VARCHAR(160) NOT NULL COMMENT '步骤唯一标识',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用（重跑不会覆盖该值）',
  `note` VARCHAR(255) DEFAULT NULL COMMENT '变更说明',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_step_key` (`step_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用库结构同步变更清单';

CREATE TABLE IF NOT EXISTS `schema_sync_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `batch_id` VARCHAR(24) NOT NULL COMMENT '运行批次号（时间戳）',
  `run_at` DATETIME NOT NULL COMMENT '执行时间',
  `db_name` VARCHAR(64) NOT NULL COMMENT '目标库',
  `step_key` VARCHAR(160) NOT NULL COMMENT '步骤标识',
  `action` VARCHAR(32) NOT NULL COMMENT 'EXECUTED / DRY-RUN',
  `detail` VARCHAR(500) DEFAULT NULL COMMENT '实际执行的 SQL 摘要',
  PRIMARY KEY (`id`),
  KEY `idx_batch` (`batch_id`),
  KEY `idx_db` (`db_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用库结构同步执行日志';

DROP PROCEDURE IF EXISTS `hdd_sync_schema`;
DROP PROCEDURE IF EXISTS `hdd_sync_all`;

DELIMITER $$

-- -----------------------------------------------------------------------------
-- 1. 单库同步：按清单对齐一个库
-- -----------------------------------------------------------------------------
CREATE PROCEDURE `hdd_sync_schema`(
  IN p_schema VARCHAR(64),
  IN p_batch VARCHAR(24),
  IN p_dry_run TINYINT
)
BEGIN
  DECLARE v_done INT DEFAULT 0;
  DECLARE v_type VARCHAR(16);
  DECLARE v_table VARCHAR(64);
  DECLARE v_col VARCHAR(64);
  DECLARE v_sql LONGTEXT;
  DECLARE v_key VARCHAR(160);
  DECLARE v_tbl_exists INT DEFAULT 0;
  DECLARE v_col_exists INT DEFAULT 0;
  DECLARE v_stmt LONGTEXT;

  DECLARE cur CURSOR FOR
    SELECT `step_type`, `table_name`, `column_name`, `step_sql`, `step_key`
      FROM `hdd_tools`.`schema_sync_step`
     WHERE `enabled` = 1
     ORDER BY FIELD(`step_type`, 'table', 'column', 'sql'), `id`;
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_done = 1;

  OPEN cur;
  sync_loop: LOOP
    FETCH cur INTO v_type, v_table, v_col, v_sql, v_key;
    IF v_done = 1 THEN
      LEAVE sync_loop;
    END IF;

    SET v_stmt = NULL;

    IF v_type = 'table' THEN
      SELECT COUNT(*) INTO v_tbl_exists
        FROM information_schema.tables
       WHERE table_schema = p_schema AND table_name = v_table;
      IF v_tbl_exists = 0 THEN
        SET v_stmt = REPLACE(v_sql, '{{DB}}', CONCAT('`', p_schema, '`'));
      END IF;

    ELSEIF v_type = 'column' THEN
      SELECT COUNT(*) INTO v_tbl_exists
        FROM information_schema.tables
       WHERE table_schema = p_schema AND table_name = v_table;
      IF v_tbl_exists > 0 THEN
        SELECT COUNT(*) INTO v_col_exists
          FROM information_schema.columns
         WHERE table_schema = p_schema AND table_name = v_table AND column_name = v_col;
        IF v_col_exists = 0 THEN
          SET v_stmt = CONCAT('ALTER TABLE `', p_schema, '`.`', v_table, '` ADD COLUMN ', v_sql);
        END IF;
      END IF;

    ELSE
      -- sql：幂等语句；若清单指定了依赖表，表不存在则跳过
      IF v_table IS NULL THEN
        SET v_stmt = REPLACE(v_sql, '{{DB}}', CONCAT('`', p_schema, '`'));
      ELSE
        SELECT COUNT(*) INTO v_tbl_exists
          FROM information_schema.tables
         WHERE table_schema = p_schema AND table_name = v_table;
        IF v_tbl_exists > 0 THEN
          SET v_stmt = REPLACE(v_sql, '{{DB}}', CONCAT('`', p_schema, '`'));
        END IF;
      END IF;
    END IF;

    IF v_stmt IS NOT NULL THEN
      IF p_dry_run = 1 THEN
        INSERT INTO `hdd_tools`.`schema_sync_log`
          (`batch_id`, `run_at`, `db_name`, `step_key`, `action`, `detail`)
        VALUES (p_batch, NOW(), p_schema, v_key, 'DRY-RUN', LEFT(v_stmt, 480));
      ELSE
        -- 单个库单个步骤失败不影响其它库继续执行，错误写入日志
        BEGIN
          DECLARE EXIT HANDLER FOR SQLEXCEPTION
            INSERT INTO `hdd_tools`.`schema_sync_log`
              (`batch_id`, `run_at`, `db_name`, `step_key`, `action`, `detail`)
            VALUES (p_batch, NOW(), p_schema, v_key, 'ERROR', LEFT(v_stmt, 480));

          SET @hdd_stmt = v_stmt;
          PREPARE hdd_ps FROM @hdd_stmt;
          EXECUTE hdd_ps;
          DEALLOCATE PREPARE hdd_ps;
          INSERT INTO `hdd_tools`.`schema_sync_log`
            (`batch_id`, `run_at`, `db_name`, `step_key`, `action`, `detail`)
          VALUES (p_batch, NOW(), p_schema, v_key, 'EXECUTED', LEFT(v_stmt, 480));
        END;
      END IF;
    END IF;
  END LOOP;
  CLOSE cur;
END$$

-- -----------------------------------------------------------------------------
-- 2. 全库同步：自动发现目标库并逐库调用
-- -----------------------------------------------------------------------------
CREATE PROCEDURE `hdd_sync_all`(IN p_dry_run TINYINT)
BEGIN
  DECLARE v_done INT DEFAULT 0;
  DECLARE v_db VARCHAR(64);
  DECLARE v_batch VARCHAR(24);
  DECLARE v_count INT DEFAULT 0;

  -- 先物化库列表，避免游标读取 information_schema 时受后续 DDL 影响
  DROP TEMPORARY TABLE IF EXISTS `tmp_sync_db`;
  CREATE TEMPORARY TABLE `tmp_sync_db` (
    `db_name` VARCHAR(64) NOT NULL,
    PRIMARY KEY (`db_name`)
  ) ENGINE=InnoDB;

  INSERT INTO `tmp_sync_db` (`db_name`)
  SELECT DISTINCT t.`table_schema`
    FROM information_schema.tables t
   WHERE t.`table_schema` NOT IN ('mysql', 'information_schema', 'performance_schema', 'sys', 'hdd_tools', 'zz_schema_ref')
     AND t.`table_name` IN (SELECT DISTINCT `table_name` FROM `hdd_tools`.`schema_sync_step`
                              WHERE `enabled` = 1 AND `table_name` IS NOT NULL);

  SET v_batch = DATE_FORMAT(NOW(), '%Y%m%d%H%i%s');

  BLOCK2: BEGIN
    DECLARE cur CURSOR FOR SELECT `db_name` FROM `tmp_sync_db` ORDER BY `db_name`;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_done = 1;

    OPEN cur;
    db_loop: LOOP
      FETCH cur INTO v_db;
      IF v_done = 1 THEN
        LEAVE db_loop;
      END IF;
      CALL `hdd_sync_schema`(v_db, v_batch, p_dry_run);
    END LOOP;
    CLOSE cur;
  END BLOCK2;

  SELECT COUNT(*) INTO v_count FROM `tmp_sync_db`;
  SELECT v_batch AS batch_id, v_count AS target_db_count, p_dry_run AS dry_run;
END$$

DELIMITER ;

-- -----------------------------------------------------------------------------
-- 3. 变更清单（新增变更在此追加，重跑即对所有库生效）
--    格式：step_type, table_name, column_name, step_sql, step_key, enabled, note
-- -----------------------------------------------------------------------------
INSERT INTO `hdd_tools`.`schema_sync_step`
  (`step_type`, `table_name`, `column_name`, `step_sql`, `step_key`, `enabled`, `note`)
VALUES
-- 3.1 低代码上传限制配置化（2026-11-05）
('column', 'sys_lc_model_column', 'file_size',
 "file_size int DEFAULT '0' COMMENT '上传文件最大大小(MB)；0 表示无限制'",
 'column:sys_lc_model_column:file_size', 1, '低代码上传限制：单文件大小上限'),

('column', 'sys_lc_model_column', 'file_type',
 "file_type varchar(255) DEFAULT '' COMMENT '允许上传的文件扩展名(逗号分隔)；空串表示无限制'",
 'column:sys_lc_model_column:file_type', 1, '低代码上传限制：允许的扩展名'),

('column', 'sys_lc_model_column', 'file_total_size',
 "file_total_size int DEFAULT '0' COMMENT '所有文件合计最大大小(MB)；0 表示无限制'",
 'column:sys_lc_model_column:file_total_size', 1, '低代码上传限制：文件总大小上限'),

-- 3.2 组件文档功能（2026-11-19 结构对齐）
('column', 'sys_lc_component', 'doc_content',
 "doc_content text COMMENT '组件使用详细说明 (Markdown格式)'",
 'column:sys_lc_component:doc_content', 1, '组件文档：使用说明'),

('column', 'sys_lc_component', 'order_num',
 "order_num int DEFAULT '0' COMMENT '排序'",
 'column:sys_lc_component:order_num', 1, '组件排序'),

-- 3.3 多站点功能：站点表（2026-11-19）
('table', 'sys_lc_site', NULL,
 "CREATE TABLE IF NOT EXISTS {{DB}}.`sys_lc_site` (
  `id` bigint NOT NULL COMMENT '站点ID（雪花ID）',
  `site_code` varchar(50) NOT NULL COMMENT '站点编码（小写字母/数字/下划线，用于页面编码前缀）',
  `site_name` varchar(100) NOT NULL COMMENT '站点名称（管理端识别用）',
  `display_name` varchar(100) DEFAULT NULL COMMENT '站点显示名称（展示在头/底/首页，默认同站点名称）',
  `site_icon` varchar(500) DEFAULT NULL COMMENT '站点图标（logo 图片地址或系统文件ID）',
  `theme_color` varchar(20) DEFAULT '#1677ff' COMMENT '站点主题色（#RRGGBB，生成页面主色）',
  `slogan` varchar(200) DEFAULT NULL COMMENT '站点标语（首页横幅副标题）',
  `banner_image` varchar(500) DEFAULT NULL COMMENT '首页横幅背景图（图片地址或系统文件ID）',
  `unit_id` bigint NOT NULL COMMENT '所属单位ID（sys_dept.id，站点数据按该单位及子部门过滤）',
  `unit_name` varchar(100) DEFAULT NULL COMMENT '所属单位名称（冗余展示）',
  `model_ids` varchar(1000) NOT NULL COMMENT '所选模块ID（逗号分隔，sys_lc_model_table.id）',
  `gen_status` char(1) DEFAULT '0' COMMENT '生成状态（0未生成 1已生成）',
  `gen_time` datetime DEFAULT NULL COMMENT '最近一键生成时间',
  `home_page_code` varchar(64) DEFAULT NULL COMMENT '站点首页页面编码（预览地址使用）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_site_code` (`site_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='低代码站点表'",
 'table:sys_lc_site', 1, '多站点功能：站点表（不需要的应用可置 enabled=0）'),

-- 3.4 多站点功能：系统管理 → 站点管理菜单及按钮权限（幂等）
('sql', 'sys_menu', NULL,
 "INSERT INTO {{DB}}.`sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`,
   `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
 VALUES (2101190000000000001, '站点管理', 1, 12, 'site', 'system/site/index', 1, 0,
   'C', '0', '0', 'lowcode:site:list', 'monitor', 'admin', NOW(), '多站点管理：站点维护与一键生成'),
   (2101190000000000002, '站点新增', 2101190000000000001, 1, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:add', '#', 'admin', NOW(), ''),
   (2101190000000000003, '站点修改', 2101190000000000001, 2, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:edit', '#', 'admin', NOW(), ''),
   (2101190000000000004, '站点删除', 2101190000000000001, 3, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:remove', '#', 'admin', NOW(), ''),
   (2101190000000000005, '站点一键生成', 2101190000000000001, 4, '', NULL, 1, 0, 'F', '0', '0', 'lowcode:site:generate', '#', 'admin', NOW(), '')
 ON DUPLICATE KEY UPDATE
   `menu_name` = VALUES(`menu_name`), `parent_id` = VALUES(`parent_id`), `order_num` = VALUES(`order_num`),
   `path` = VALUES(`path`), `component` = VALUES(`component`), `menu_type` = VALUES(`menu_type`),
   `visible` = VALUES(`visible`), `status` = VALUES(`status`), `perms` = VALUES(`perms`),
   `icon` = VALUES(`icon`), `update_time` = NOW()",
 'sql:menu_sys_lc_site', 1, '多站点功能：站点管理菜单'),

-- 3.5 低代码文件上传参数（幂等，已存在则不重复插入）
('sql', 'sys_config', NULL,
 "INSERT INTO {{DB}}.`sys_config` (`id`, `config_name`, `config_key`, `config_value`, `config_type`,
   `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
 SELECT (SELECT IFNULL(MAX(`id`), 0) + 1 FROM {{DB}}.`sys_config`), '文件上传地址', 'sys.lowCode.uploadAction', '', 'Y',
   'admin', NOW(), '', NULL, '为空时回退到 application.yml 的 huidiandian.profile'
   FROM DUAL
  WHERE NOT EXISTS (SELECT 1 FROM {{DB}}.`sys_config` WHERE `config_key` = 'sys.lowCode.uploadAction')",
 'sql:config_upload_action', 1, '低代码文件上传地址参数'),

('sql', 'sys_config', NULL,
 "INSERT INTO {{DB}}.`sys_config` (`id`, `config_name`, `config_key`, `config_value`, `config_type`,
   `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
 SELECT (SELECT IFNULL(MAX(`id`), 0) + 1 FROM {{DB}}.`sys_config`), '文件格式黑名单', 'sys.lowCode.fileBlacklist',
   'exe,bat,cmd,com,pif,scr,vbs,wsf,jar,msi,dll,sys,ps1,sh', 'Y',
   'admin', NOW(), '', NULL, '危险文件格式黑名单，逗号分隔'
   FROM DUAL
  WHERE NOT EXISTS (SELECT 1 FROM {{DB}}.`sys_config` WHERE `config_key` = 'sys.lowCode.fileBlacklist')",
 'sql:config_file_blacklist', 1, '低代码危险文件格式黑名单参数'),

-- 3.6 AI 智能体对接字段（2026-11-20）
('column', 'ai_agent_build', 'octop_agent_slug',
 "octop_agent_slug varchar(64) DEFAULT NULL COMMENT 'OCTOP Agent slug'",
 'column:ai_agent_build:octop_agent_slug', 1, 'AI 智能体构建：OCTOP slug'),

('column', 'ai_agent_info', 'octop_agent_slug',
 "octop_agent_slug varchar(64) DEFAULT NULL COMMENT 'OCTOP Agent slug(字符串标识，API路由用)'",
 'column:ai_agent_info:octop_agent_slug', 1, 'AI 智能体：OCTOP slug'),

('column', 'ai_agent_monitor', 'agent_name',
 "agent_name varchar(100) DEFAULT NULL COMMENT '智能体名称'",
 'column:ai_agent_monitor:agent_name', 1, '智能体监测：名称'),

('column', 'ai_agent_monitor', 'octop_agent_slug',
 "octop_agent_slug varchar(64) DEFAULT NULL COMMENT 'OCTOP slug'",
 'column:ai_agent_monitor:octop_agent_slug', 1, '智能体监测：OCTOP slug'),

('column', 'ai_agent_monitor', 'octop_state',
 "octop_state varchar(30) DEFAULT NULL COMMENT 'OCTOP 返回的原始 state'",
 'column:ai_agent_monitor:octop_state', 1, '智能体监测：原始状态'),

('column', 'ai_agent_monitor', 'local_state',
 "local_state varchar(30) DEFAULT NULL COMMENT '映射后的本地状态'",
 'column:ai_agent_monitor:local_state', 1, '智能体监测：本地状态'),

('column', 'ai_agent_monitor', 'healthy',
 "healthy char(1) DEFAULT '1' COMMENT '健康状态 1=健康 0=异常'",
 'column:ai_agent_monitor:healthy', 1, '智能体监测：健康状态'),

('column', 'ai_agent_monitor', 'check_method',
 "check_method varchar(50) DEFAULT NULL COMMENT '检查方式 REST_STATUS/REST_NULL/SKELETON'",
 'column:ai_agent_monitor:check_method', 1, '智能体监测：检查方式'),

('column', 'ai_agent_monitor', 'monitor_time',
 "monitor_time datetime DEFAULT NULL COMMENT '本次监测时间'",
 'column:ai_agent_monitor:monitor_time', 1, '智能体监测：监测时间'),

-- 3.7 资源分配工作台：业务功能版本（2026-11-20）
('column', 'sys_lc_resource_alloc_config', 'edition_type',
 "edition_type varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'full' COMMENT '业务功能版本：simple简易版 full完整版'",
 'column:sys_lc_resource_alloc_config:edition_type', 1, '资源分配：简易版/完整版')
ON DUPLICATE KEY UPDATE
  `step_sql` = VALUES(`step_sql`),
  `table_name` = VALUES(`table_name`),
  `column_name` = VALUES(`column_name`),
  `note` = VALUES(`note`);

-- -----------------------------------------------------------------------------
-- 4. 执行（0 = 实际执行；1 = 预演，只写 DRY-RUN 日志不落库）
-- -----------------------------------------------------------------------------
CALL `hdd_tools`.`hdd_sync_all`(0);

-- -----------------------------------------------------------------------------
-- 5. 结果核验
-- -----------------------------------------------------------------------------
-- 5.1 仍缺失的列（正常应为 0 行）
SELECT x.db_name, x.table_name, x.column_name
  FROM (
        SELECT t.table_schema AS db_name, st.table_name, st.column_name
          FROM (SELECT DISTINCT t2.`table_schema`
                  FROM information_schema.tables t2
                 WHERE t2.`table_schema` NOT IN ('mysql', 'information_schema', 'performance_schema', 'sys', 'hdd_tools', 'zz_schema_ref')
                   AND t2.`table_name` IN (SELECT DISTINCT `table_name` FROM `hdd_tools`.`schema_sync_step`
                                            WHERE `enabled` = 1 AND `table_name` IS NOT NULL)) t
          CROSS JOIN (SELECT table_name, column_name
                        FROM `hdd_tools`.`schema_sync_step`
                       WHERE step_type = 'column' AND enabled = 1) st
       ) x
  LEFT JOIN information_schema.columns c
    ON c.table_schema = x.db_name AND c.table_name = x.table_name AND c.column_name = x.column_name
 WHERE c.column_name IS NULL
   AND EXISTS (SELECT 1 FROM information_schema.tables tb
                WHERE tb.table_schema = x.db_name AND tb.table_name = x.table_name)
 ORDER BY x.db_name, x.table_name, x.column_name;

-- 5.2 仍缺失的表（正常应为 0 行）
SELECT x.db_name, x.table_name
  FROM (
        SELECT t.table_schema AS db_name, st.table_name
          FROM (SELECT DISTINCT t2.`table_schema`
                  FROM information_schema.tables t2
                 WHERE t2.`table_schema` NOT IN ('mysql', 'information_schema', 'performance_schema', 'sys', 'hdd_tools', 'zz_schema_ref')
                   AND t2.`table_name` IN (SELECT DISTINCT `table_name` FROM `hdd_tools`.`schema_sync_step`
                                            WHERE `enabled` = 1 AND `table_name` IS NOT NULL)) t
          CROSS JOIN (SELECT table_name FROM `hdd_tools`.`schema_sync_step`
                       WHERE step_type = 'table' AND enabled = 1) st
       ) x
  LEFT JOIN information_schema.tables tb
    ON tb.table_schema = x.db_name AND tb.table_name = x.table_name
 WHERE tb.table_name IS NULL
 ORDER BY x.db_name, x.table_name;

-- 5.3 最近一次运行明细统计
SELECT `batch_id`, `action`, COUNT(*) AS step_count, COUNT(DISTINCT `db_name`) AS db_count
  FROM `hdd_tools`.`schema_sync_log`
 WHERE `batch_id` = (SELECT MAX(`batch_id`) FROM `hdd_tools`.`schema_sync_log`)
 GROUP BY `batch_id`, `action`;
