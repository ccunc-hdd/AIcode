-- ============================================================================
-- 富文本(editor)字段类型修正：统一升级为 TEXT
--
-- 背景：富文本字段内容较长时提交报 "Data too long for column 'xxx'"
--       （历史数据中部分富文本字段被建成了 VARCHAR(255)）
--
-- 为什么用 TEXT 而不是 VARCHAR(6000)：
--   1. utf8mb4 下 VARCHAR(6000) 占 24000 字节，字段较多的表会直接报
--      "Row size too large"（InnoDB 单行上限 65535 字节），实测无法执行；
--   2. TEXT 为 65535 字节，utf8mb4 下约可存 21000 个中文字符，容量远大于 6000；
--   3. TEXT 只占行内约 9~12 字节指针，不参与行大小计算；
--   4. 原类型已是 TEXT/MEDIUMTEXT/LONGTEXT 的字段不受影响，不会被降级截断。
--
-- 生效范围：AI 助手「推荐字段 / 智能配置字段 / 生成模块字段」、可视化字段配置
--           (visualColumn)、字段管理(column) 三个入口共用字典
--           lc_component_to_mysql_type，改字典即可统一生效。
--
-- 执行库：各子应用库（字典与低代码元数据均在子库，如 db_fs5s5c）
-- 可重复执行（幂等）
-- ============================================================================

-- 1) 字典：富文本组件默认物理类型统一为 TEXT
UPDATE `sys_dict_data`
SET `dict_value` = 'TEXT'
WHERE `dict_type` = 'lc_component_to_mysql_type'
  AND `dict_label` = 'editor'
  AND UPPER(IFNULL(`dict_value`, '')) <> 'TEXT';

-- 2) 修正已有富文本字段的元数据类型（不影响已是 TEXT/MEDIUMTEXT/LONGTEXT 的记录）
UPDATE `sys_lc_model_column`
SET `column_type` = 'TEXT'
WHERE `component_type` = 'editor'
  AND `del_flag` = '0'
  AND UPPER(IFNULL(`column_type`, '')) NOT IN ('TEXT', 'MEDIUMTEXT', 'LONGTEXT');

-- 3) 同步物理列类型（逐字段 ALTER，保留原字段注释）
--    仅处理物理列真实存在、且当前仍是短字符类型（varchar/char/tinytext）的字段，
--    已是 text/mediumtext/longtext 的列不动，避免容量被降级。
DROP PROCEDURE IF EXISTS `sp_fix_rich_text_columns`;
DELIMITER $$
CREATE PROCEDURE `sp_fix_rich_text_columns`()
BEGIN
  DECLARE done INT DEFAULT 0;
  DECLARE v_table VARCHAR(128);
  DECLARE v_col VARCHAR(128);
  DECLARE v_comment VARCHAR(500);
  DECLARE cur CURSOR FOR
    SELECT t.`table_name`, m.`column_name`, IFNULL(m.`column_comment`, '')
    FROM `sys_lc_model_column` m
    JOIN `sys_lc_model_table` t ON t.`id` = m.`table_id`
    JOIN `information_schema`.`columns` c
         ON c.`table_schema` = DATABASE()
        AND c.`table_name` = t.`table_name`
        AND c.`column_name` = m.`column_name`
    WHERE m.`component_type` = 'editor'
      AND m.`del_flag` = '0'
      AND c.`data_type` IN ('varchar', 'char', 'tinytext');
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;
  OPEN cur;
  read_loop: LOOP
    FETCH cur INTO v_table, v_col, v_comment;
    IF done = 1 THEN
      LEAVE read_loop;
    END IF;
    SET @s = CONCAT('ALTER TABLE `', v_table, '` MODIFY COLUMN `', v_col,
                    '` TEXT COMMENT ''', REPLACE(v_comment, '''', ''''''), '''');
    PREPARE st FROM @s;
    EXECUTE st;
    DEALLOCATE PREPARE st;
  END LOOP;
  CLOSE cur;
END$$
DELIMITER ;

CALL `sp_fix_rich_text_columns`();
DROP PROCEDURE IF EXISTS `sp_fix_rich_text_columns`;
