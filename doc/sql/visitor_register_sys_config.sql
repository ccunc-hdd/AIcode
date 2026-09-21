-- 游客注册相关系统参数
-- 1) 开启注册：沿用已有 sys.account.registerUser（true/false），本脚本不重复插入
-- 2) 短信运营商账号：创蓝云智模板短信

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
  '创蓝云智短信：username/password 为 API 账号密码；templateId 为默认模板；signature 如【签名】可空；apiUrl 可空用默认'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_config WHERE config_key = 'sys.sms.account'
);

-- 兼容早期仅 username/password 的配置：补齐字段（保留已有键值）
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
