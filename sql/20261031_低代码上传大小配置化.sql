-- ============================================================
-- 低代码附件上传大小配置化（sys_config）
-- ------------------------------------------------------------
-- 配置键：sys.lowcode.uploadMaxFileSize（单位 MB）
-- 作用域：低代码附件上传接口 /lowCode/file/upload/{tableName}
-- 生效方式：保存后写回 Redis 缓存，下一次上传即生效，无需重启或重新打包
-- 硬上限：该值须 <= spring.servlet.multipart.max-file-size
--         且 <= Nginx client_max_body_size，否则请求在容器/网关层即被拒绝
-- 执行范围：各应用实例对应的业务库（sys_config 所在库），多实例需逐台执行
-- ============================================================

INSERT INTO sys_config (id, config_name, config_key, config_value, config_type, create_by, create_time, update_by, update_time, remark)
SELECT '1791887000000000123', '低代码附件上传大小上限(MB)', 'sys.lowcode.uploadMaxFileSize', '500', 'Y', 'admin', '2026-10-31 10:00:00', '', NULL,
       '单位MB；修改后即时生效（Redis 缓存同步）；须不大于 spring.servlet.multipart.max-file-size 与 Nginx client_max_body_size，建议不超过 1000'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'sys.lowcode.uploadMaxFileSize');

-- ============================================================
-- 执行结果校验（只读，预期返回 1 行，值 500）
-- ============================================================
SELECT config_key, config_value, config_type, remark
FROM sys_config
WHERE config_key = 'sys.lowcode.uploadMaxFileSize';
