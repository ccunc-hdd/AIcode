-- ============================================================
-- 低代码上传限制配置化 · 多库批量执行脚本
-- ------------------------------------------------------------
-- 适用库（21 个）：
--   db_xub918, db_nfrifj, db_hypb1c, db_olx5va, db_4qvppx, db_gvvhij,
--   db_a9cvs9, db_cfuqr1, db_eqey9d, db_nlqp2t, db_i184dz, db_2psy0o,
--   db_qzelkg, db_pkw3x2, db_dtrrt3, db_c794r6, db_ued659, db_erpoip,
--   db_kc77bx, db_ncecdb, db_e86enb
--
-- 变更内容（每个库各执行一遍）：
--   1. sys_lc_model_column 新增 file_size / file_type / file_total_size
--   2. sys_config 废弃 sys.lowcode.uploadMaxFileSize，
--      新增 sys.lowCode.uploadAction（文件上传地址）、
--      sys.lowCode.fileBlacklist（文件格式黑名单）
--   3. 修正 lc_nrfb 的 video_file / audio_file 组件类型
--
-- 幂等性：列已存在、配置已存在、表不存在时均自动跳过，可重复执行。
-- 执行方式：mysql -h localhost -P 3368 -u root -p < 本文件
--          或在 Navicat 中直接运行（需支持 DELIMITER）。
-- ============================================================

-- 过程建在任一存在的库中（若 db_xub918 不存在，改成第一个存在的库）
USE `db_xub918`;

DROP PROCEDURE IF EXISTS `_hc_lowcode_upload_patch`;

DELIMITER $$

CREATE PROCEDURE `_hc_lowcode_upload_patch`(IN p_schema VARCHAR(64))
BEGIN
    DECLARE v_has_col_table INT DEFAULT 0;
    DECLARE v_has_cfg_table INT DEFAULT 0;

    SELECT COUNT(*) INTO v_has_col_table
      FROM information_schema.tables
     WHERE table_schema = p_schema AND table_name = 'sys_lc_model_column';

    -- ---------- 1. 字段级上传限制三列 ----------
    IF v_has_col_table > 0 THEN

        IF (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = p_schema AND table_name = 'sys_lc_model_column'
               AND column_name = 'file_size') = 0 THEN
            SET @ddl = CONCAT('ALTER TABLE `', p_schema,
                '`.`sys_lc_model_column` ADD COLUMN `file_size` int DEFAULT ''0'' COMMENT ''上传文件最大大小(MB)；0 表示无限制''');
            PREPARE s1 FROM @ddl; EXECUTE s1; DEALLOCATE PREPARE s1;
        END IF;

        IF (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = p_schema AND table_name = 'sys_lc_model_column'
               AND column_name = 'file_type') = 0 THEN
            SET @ddl = CONCAT('ALTER TABLE `', p_schema,
                '`.`sys_lc_model_column` ADD COLUMN `file_type` varchar(255) DEFAULT '''' COMMENT ''允许上传的文件扩展名(逗号分隔)；空串表示无限制''');
            PREPARE s2 FROM @ddl; EXECUTE s2; DEALLOCATE PREPARE s2;
        END IF;

        IF (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = p_schema AND table_name = 'sys_lc_model_column'
               AND column_name = 'file_total_size') = 0 THEN
            SET @ddl = CONCAT('ALTER TABLE `', p_schema,
                '`.`sys_lc_model_column` ADD COLUMN `file_total_size` int DEFAULT ''0'' COMMENT ''所有文件合计最大大小(MB)；0 表示无限制''');
            PREPARE s3 FROM @ddl; EXECUTE s3; DEALLOCATE PREPARE s3;
        END IF;

        -- ---------- 3. 修正 lc_nrfb 上传组件类型 ----------
        SET @upd1 = CONCAT('UPDATE `', p_schema,
            '`.`sys_lc_model_column` SET `component_type` = ''video''',
            ' WHERE `id` = 349122185132118016 AND `column_name` = ''video_file''');
        PREPARE s4 FROM @upd1; EXECUTE s4; DEALLOCATE PREPARE s4;

        SET @upd2 = CONCAT('UPDATE `', p_schema,
            '`.`sys_lc_model_column` SET `component_type` = ''audio''',
            ' WHERE `id` = 349122185358610432 AND `column_name` = ''audio_file''');
        PREPARE s5 FROM @upd2; EXECUTE s5; DEALLOCATE PREPARE s5;

    END IF;

    -- ---------- 2. 系统参数 ----------
    SELECT COUNT(*) INTO v_has_cfg_table
      FROM information_schema.tables
     WHERE table_schema = p_schema AND table_name = 'sys_config';

    IF v_has_cfg_table > 0 THEN

        SET @del = CONCAT('DELETE FROM `', p_schema,
            '`.`sys_config` WHERE `config_key` IN (',
            '''sys.lowcode.uploadMaxFileSize'',',
            '''sys.lowCode.uploadAction'',',
            '''sys.lowCode.fileBlacklist'')');
        PREPARE s6 FROM @del; EXECUTE s6; DEALLOCATE PREPARE s6;

        SET @ins1 = CONCAT('INSERT INTO `', p_schema,
            '`.`sys_config` (`id`, `config_name`, `config_key`, `config_value`,',
            ' `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)',
            ' VALUES (2100401000000000011, ''文件上传地址'', ''sys.lowCode.uploadAction'', '''',',
            ' ''Y'', ''admin'', ''2026-11-05 00:00:00'', '''', NULL,',
            ' ''为空时回退到 application.yml 的 huidiandian.profile'')');
        PREPARE s7 FROM @ins1; EXECUTE s7; DEALLOCATE PREPARE s7;

        SET @ins2 = CONCAT('INSERT INTO `', p_schema,
            '`.`sys_config` (`id`, `config_name`, `config_key`, `config_value`,',
            ' `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)',
            ' VALUES (2100401000000000012, ''文件格式黑名单'', ''sys.lowCode.fileBlacklist'',',
            ' ''exe,bat,cmd,com,pif,scr,vbs,wsf,jar,msi,dll,sys,ps1,sh'',',
            ' ''Y'', ''admin'', ''2026-11-05 00:00:00'', '''', NULL,',
            ' ''危险文件格式黑名单，逗号分隔'')');
        PREPARE s8 FROM @ins2; EXECUTE s8; DEALLOCATE PREPARE s8;

    END IF;

END$$

DELIMITER ;

-- ---------- 逐库执行 ----------
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_xub918');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_nfrifj');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_hypb1c');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_olx5va');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_4qvppx');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_gvvhij');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_a9cvs9');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_cfuqr1');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_eqey9d');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_nlqp2t');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_i184dz');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_2psy0o');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_qzelkg');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_pkw3x2');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_dtrrt3');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_c794r6');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_ued659');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_erpoip');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_kc77bx');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_ncecdb');
CALL `db_xub918`.`_hc_lowcode_upload_patch`('db_e86enb');

DROP PROCEDURE `db_xub918`.`_hc_lowcode_upload_patch`;

-- ---------- 执行结果校验：每个库应有 3 列 ----------
SELECT table_schema AS db_name, COUNT(*) AS added_column_count
  FROM information_schema.columns
 WHERE table_name = 'sys_lc_model_column'
   AND column_name IN ('file_size', 'file_type', 'file_total_size')
   AND table_schema IN (
       'db_xub918', 'db_nfrifj', 'db_hypb1c', 'db_olx5va', 'db_4qvppx', 'db_gvvhij',
       'db_a9cvs9', 'db_cfuqr1', 'db_eqey9d', 'db_nlqp2t', 'db_i184dz', 'db_2psy0o',
       'db_qzelkg', 'db_pkw3x2', 'db_dtrrt3', 'db_c794r6', 'db_ued659', 'db_erpoip',
       'db_kc77bx', 'db_ncecdb', 'db_e86enb')
 GROUP BY table_schema
 ORDER BY table_schema;
