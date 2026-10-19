-- =============================================================================
-- 执行前预检：各提示词的锚点是否存在、是否已打过补丁
-- 用法：mysql -uroot -p<密码> -D <库名> < x6-visual-operation-prompt-check.sql
-- 期望：exists=1 表示可插入；patched=1 表示已打过补丁（无需重复）
-- =============================================================================

SELECT '127' AS id, (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=127 AND `content` LIKE '%3、具体提问：%') AS anchor_ok, (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=127 AND `content` LIKE '%lc-x6-designer%') AS patched
UNION ALL SELECT '129', (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=129 AND `content` LIKE '%## 9. SEO%'), (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=129 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '115', 1, (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=115 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '314685957855121408', 1, (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=314685957855121408 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305149983517184000', (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=305149983517184000 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '305151470142099456', (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%3、具体提问：%'), (SELECT COUNT(*) FROM `ai_prompt` WHERE `id`=305151470142099456 AND `content` LIKE '%lc-x6-designer%')
UNION ALL SELECT '合计', (SELECT COUNT(*) FROM `ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456)), (SELECT COUNT(*) FROM `ai_prompt` WHERE `id` IN (127,129,115,314685957855121408,305149983517184000,305151470142099456) AND `content` LIKE '%lc-x6-designer%');
