-- ============================================================================
-- 资源分配表基础字段扩展
--
-- 主模块分配表增加 3 个：使用时长、开始使用时间、最后使用时间
-- 子模块分配表增加 5 个：上述 3 个 + 本次开始时间、本次结束时间
--
-- 说明：表名取自 sys_lc_resource_alloc_config（main_alloc_table / sub_alloc_table），
--       已存在的列会跳过，可重复执行（幂等）。
-- 执行库：各子应用库（如 db_fs5s5c）
-- ============================================================================

DROP PROCEDURE IF EXISTS `sp_add_resource_alloc_usage_columns`;
DELIMITER $$
CREATE PROCEDURE `sp_add_resource_alloc_usage_columns`()
BEGIN
  DECLARE done INT DEFAULT 0;
  DECLARE v_table VARCHAR(100);
  DECLARE v_is_sub INT;
  DECLARE cur CURSOR FOR
    SELECT `main_alloc_table`, 0 FROM `sys_lc_resource_alloc_config`
     WHERE `main_alloc_table` IS NOT NULL AND `main_alloc_table` <> ''
    UNION ALL
    SELECT `sub_alloc_table`, 1 FROM `sys_lc_resource_alloc_config`
     WHERE `sub_alloc_table` IS NOT NULL AND `sub_alloc_table` <> '';
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;

  OPEN cur;
  read_loop: LOOP
    FETCH cur INTO v_table, v_is_sub;
    IF done = 1 THEN
      LEAVE read_loop;
    END IF;

    IF EXISTS (SELECT 1 FROM `information_schema`.`tables`
                WHERE `table_schema` = DATABASE() AND `table_name` = v_table) THEN

      IF NOT EXISTS (SELECT 1 FROM `information_schema`.`columns`
                      WHERE `table_schema` = DATABASE() AND `table_name` = v_table
                        AND `column_name` = 'use_duration') THEN
        SET @s = CONCAT('ALTER TABLE `', v_table,
                        '` ADD COLUMN `use_duration` int NULL DEFAULT 0 COMMENT ''使用时长(秒)''');
        PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
      END IF;

      IF NOT EXISTS (SELECT 1 FROM `information_schema`.`columns`
                      WHERE `table_schema` = DATABASE() AND `table_name` = v_table
                        AND `column_name` = 'use_start_time') THEN
        SET @s = CONCAT('ALTER TABLE `', v_table,
                        '` ADD COLUMN `use_start_time` datetime NULL COMMENT ''开始使用时间''');
        PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
      END IF;

      IF NOT EXISTS (SELECT 1 FROM `information_schema`.`columns`
                      WHERE `table_schema` = DATABASE() AND `table_name` = v_table
                        AND `column_name` = 'use_last_time') THEN
        SET @s = CONCAT('ALTER TABLE `', v_table,
                        '` ADD COLUMN `use_last_time` datetime NULL COMMENT ''最后使用时间''');
        PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
      END IF;

      IF v_is_sub = 1 THEN
        IF NOT EXISTS (SELECT 1 FROM `information_schema`.`columns`
                        WHERE `table_schema` = DATABASE() AND `table_name` = v_table
                          AND `column_name` = 'session_start_time') THEN
          SET @s = CONCAT('ALTER TABLE `', v_table,
                          '` ADD COLUMN `session_start_time` datetime NULL COMMENT ''本次开始时间''');
          PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
        END IF;

        IF NOT EXISTS (SELECT 1 FROM `information_schema`.`columns`
                        WHERE `table_schema` = DATABASE() AND `table_name` = v_table
                          AND `column_name` = 'session_end_time') THEN
          SET @s = CONCAT('ALTER TABLE `', v_table,
                          '` ADD COLUMN `session_end_time` datetime NULL COMMENT ''本次结束时间''');
          PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
        END IF;
      END IF;

    END IF;
  END LOOP;
  CLOSE cur;
END$$
DELIMITER ;

CALL `sp_add_resource_alloc_usage_columns`();
DROP PROCEDURE IF EXISTS `sp_add_resource_alloc_usage_columns`;
