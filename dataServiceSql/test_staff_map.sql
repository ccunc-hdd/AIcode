-- ==============================================================================
-- 网格人员一张图（test_staff_map）全套 SQL 数据服务与页面元数据配置
-- ==============================================================================

-- 1. 概况指标统计服务 (code: staff_geo_stat_summary)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399100000000000001,
  '网格人员-概况统计',
  'staff_geo_stat_summary',
  '2',
  'SELECT count(*) as syrk, sum(case when category in (\'重点青少年\', \'重点信访\', \'社区矫正\', \'涉案人员\') then 1 else 0 end) as zdry, 12 as zzjg, 15 as zdcs, 46 as syfw, 18 as czf, count(*) as grid_user_total, sum(case when status = \'online\' then 1 else 0 end) as grid_user_online, sum(case when status = \'offline\' then 1 else 0 end) as grid_user_offline, sum(case when status = \'patrol\' then 1 else 0 end) as grid_user_patrol, 1106 as today_events FROM test_staff_geo',
  '0',
  '1:1支撑一张图总体概况、辖区数据6项、网格力量2项及顶部胶囊指标统计'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 2. 点位列表与检索服务 (code: staff_geo_list)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399100000000000004,
  '网格人员-点位列表',
  'staff_geo_list',
  '2',
  'SELECT id, name, phone, id_card, district, street, community, grid_code, category, status, avatar, longitude, latitude, last_report_address, DATE_FORMAT(last_report_time, \'%Y-%m-%d %H:%i:%s\') as last_report_time, remark FROM test_staff_geo WHERE (:district IS NULL OR :district = \'\' OR district = :district) AND (:category IS NULL OR :category = \'\' OR category = :category) AND (:status IS NULL OR :status = \'\' OR status = :status) AND (:keyword IS NULL OR :keyword = \'\' OR name LIKE CONCAT(\'%\', :keyword, \'%\') OR phone LIKE CONCAT(\'%\', :keyword, \'%\') OR id_card LIKE CONCAT(\'%\', :keyword, \'%\')) ORDER BY id ASC',
  '0',
  '支撑网格人员地图打点渲染、区县筛选与关键字查询'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 3. 页面注册与当前版本
UPDATE `sys_lc_page_registry` 
SET `current_version` = 'v1.0.8', `update_time` = NOW() 
WHERE `page_code` = 'test_staff_map';
