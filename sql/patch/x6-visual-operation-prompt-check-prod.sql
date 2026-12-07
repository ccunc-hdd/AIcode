-- 跨库预检（5 个库）
SET NAMES utf8mb4;

-- ===================== base-ry =====================
SELECT 'base-ry/127' AS id, (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `base-ry`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== db_fs5s5c =====================
SELECT 'db_fs5s5c/127' AS id, (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `db_fs5s5c`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== db_elhk57 =====================
SELECT 'db_elhk57/127' AS id, (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `db_elhk57`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== db_u1aclg =====================
SELECT 'db_u1aclg/127' AS id, (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `db_u1aclg`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== db_y7y5wr =====================
SELECT 'db_y7y5wr/127' AS id, (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `db_y7y5wr`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');
