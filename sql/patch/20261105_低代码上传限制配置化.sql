-- ----------------------------
-- 低代码上传限制配置化（已建库执行本脚本）
-- ----------------------------
ALTER TABLE `sys_lc_model_column`
  ADD COLUMN `file_size` int DEFAULT '0' COMMENT '上传文件最大大小(MB)；0 表示无限制' AFTER `auto_write_prompt_id`,
  ADD COLUMN `file_type` varchar(255) DEFAULT '' COMMENT '允许上传的文件扩展名(逗号分隔)；空串表示无限制' AFTER `file_size`,
  ADD COLUMN `file_total_size` int DEFAULT '0' COMMENT '所有文件合计最大大小(MB)；0 表示无限制' AFTER `file_type`;

-- 废弃旧的附件大小上限参数
DELETE FROM `sys_config` WHERE `config_key` = 'sys.lowcode.uploadMaxFileSize';

-- 新增上传根路径与文件格式黑名单参数
DELETE FROM `sys_config` WHERE `config_key` IN ('sys.lowCode.uploadAction', 'sys.lowCode.fileBlacklist');
INSERT INTO `sys_config` VALUES (2100401000000000011, '文件上传地址', 'sys.lowCode.uploadAction', '', 'Y', 'admin', '2026-11-05 00:00:00', '', NULL, '为空时回退到 application.yml 的 huidiandian.profile');
INSERT INTO `sys_config` VALUES (2100401000000000012, '文件格式黑名单', 'sys.lowCode.fileBlacklist', 'exe,bat,cmd,com,pif,scr,vbs,wsf,jar,msi,dll,sys,ps1,sh', 'Y', 'admin', '2026-11-05 00:00:00', '', NULL, '危险文件格式黑名单，逗号分隔');
