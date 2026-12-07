-- 跨库预检（9 个库）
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

-- ===================== db_tutdrz =====================
SELECT 'db_tutdrz/127' AS id, (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `db_tutdrz`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== db_olx5va =====================
SELECT 'db_olx5va/127' AS id, (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `db_olx5va`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== mi_hdtest =====================
SELECT 'mi_hdtest/127' AS id, (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `mi_hdtest`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== nlqp2t =====================
SELECT 'nlqp2t/127' AS id, (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `nlqp2t`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== product =====================
SELECT 'product/127' AS id, (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `product`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== productw =====================
SELECT 'productw/127' AS id, (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `productw`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');

-- ===================== qiyepeixun =====================
SELECT 'qiyepeixun/127' AS id, (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `qiyepeixun`.`ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');
