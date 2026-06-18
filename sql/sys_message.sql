-- =============================================
-- 消息系统数据库表结构 - 先删后建初始化脚本
-- 注意：会清空原有表数据，全新重建表结构
-- =============================================

-- 先删表（依赖顺序从子表到主表）
DROP TABLE IF EXISTS `sys_message_timeline`;
DROP TABLE IF EXISTS `sys_message_attachment`;
DROP TABLE IF EXISTS `sys_message_recipient`;
DROP TABLE IF EXISTS `sys_message_source`;
DROP TABLE IF EXISTS `sys_message`;
DROP TABLE IF EXISTS `sys_message_config`;

-- ------------------------------------
-- 消息配置表
-- ------------------------------------
CREATE TABLE `sys_message_config` (
                                      `id` BIGINT NOT NULL COMMENT '配置ID',
                                      `config_type` VARCHAR(50) NOT NULL COMMENT '配置类型（如：system/work/personal）',
                                      `config_name` VARCHAR(100) NOT NULL COMMENT '配置名称',
                                      `config_key` VARCHAR(100) NOT NULL COMMENT '配置键名',
                                      `config_value` VARCHAR(500) DEFAULT NULL COMMENT '配置值',
                                      `template_content` TEXT COMMENT '消息模板内容',
                                      `priority` VARCHAR(20) DEFAULT 'normal' COMMENT '默认优先级（normal/important/urgent）',
                                      `status` CHAR(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
                                      `sort` INT DEFAULT 0 COMMENT '排序',
                                      `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
                                      `create_by` VARCHAR(64) DEFAULT '' COMMENT '创建者',
                                      `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                                      `update_by` VARCHAR(64) DEFAULT '' COMMENT '更新者',
                                      `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
                                      PRIMARY KEY (`id`),
                                      UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息配置表';

-- ------------------------------------
-- 消息发送表
-- ------------------------------------
CREATE TABLE `sys_message` (
                               `id` BIGINT NOT NULL COMMENT '消息ID',
                               `message_type` VARCHAR(50) NOT NULL COMMENT '消息类型（system通知/work工作消息/personal个人消息）',
                               `subject` VARCHAR(200) NOT NULL COMMENT '消息主题',
                               `content` TEXT COMMENT '消息内容',
                               `summary` VARCHAR(500) DEFAULT NULL COMMENT '消息摘要',
                               `priority` VARCHAR(20) DEFAULT 'normal' COMMENT '优先级（normal普通/important重要/urgent紧急）',
                               `sender_id` BIGINT DEFAULT NULL COMMENT '发件人ID',
                               `sender_name` VARCHAR(100) DEFAULT NULL COMMENT '发件人姓名',
                               `sender_dept` VARCHAR(100) DEFAULT NULL COMMENT '发件人部门',
                               `folder` VARCHAR(20) DEFAULT 'inbox' COMMENT '所在文件夹（inbox收件箱/sent已发送/drafts草稿箱/trash垃圾箱）',
                               `original_folder` VARCHAR(20) DEFAULT NULL COMMENT '原始文件夹（移入垃圾箱前所在文件夹，用于恢复时还原）',
                               `is_starred` CHAR(1) DEFAULT '0' COMMENT '是否星标（0否1是）',
                               `is_read` CHAR(1) DEFAULT '0' COMMENT '是否已读（0否 1是）',
                               `read_time` DATETIME DEFAULT NULL COMMENT '阅读时间',
                               `need_reply` CHAR(1) DEFAULT '0' COMMENT '是否需要回复（0否 1是）',
                               `has_attachment` CHAR(1) DEFAULT '0' COMMENT '是否有附件（0否 1是）',
                               `status` VARCHAR(20) DEFAULT 'sent' COMMENT '发送状态（draft草稿/sent已发送/delivered已送达/read已阅读/failed发送失败）',
                               `deleter_id` BIGINT DEFAULT NULL COMMENT '删除人ID',
                               `deleter_name` VARCHAR(100) DEFAULT NULL COMMENT '删除人姓名',
                               `delete_time` DATETIME DEFAULT NULL COMMENT '删除时间',
                               `expire_date` DATETIME DEFAULT NULL COMMENT '过期日期（垃圾箱消息自动清理日期）',
                               `scheduled_send_time` DATETIME DEFAULT NULL COMMENT '定时发送时间（为空表示立即发送）',
                               `biz_type` VARCHAR(50) DEFAULT NULL COMMENT '业务类型（如workflow表示工作流消息）',
                               `biz_data` TEXT DEFAULT NULL COMMENT '业务数据JSON（存储工作流上下文等）',
                               `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
                               `create_by` VARCHAR(64) DEFAULT '' COMMENT '创建者',
                               `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                               `update_by` VARCHAR(64) DEFAULT '' COMMENT '更新者',
                               `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
                               PRIMARY KEY (`id`),
                               KEY `idx_sender_id` (`sender_id`),
                               KEY `idx_folder` (`folder`),
                               KEY `idx_is_read` (`is_read`),
                               KEY `idx_is_starred` (`is_starred`),
                               KEY `idx_create_time` (`create_time`),
                               KEY `idx_scheduled_send_time` (`scheduled_send_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息发送表';

-- ------------------------------------
-- 消息收件人表（内置is_starred字段，无需ALTER追加）
-- ------------------------------------
CREATE TABLE `sys_message_recipient` (
                                         `id` BIGINT NOT NULL COMMENT '收件人记录ID',
                                         `message_id` BIGINT NOT NULL COMMENT '消息ID',
                                         `recipient_id` BIGINT NOT NULL COMMENT '收件人ID',
                                         `recipient_name` VARCHAR(100) NOT NULL COMMENT '收件人姓名',
                                         `recipient_dept` VARCHAR(100) DEFAULT NULL COMMENT '收件人部门',
                                         `recipient_type` VARCHAR(20) DEFAULT 'user' COMMENT '收件人类型（user用户/role角色/department部门）',
                                         `is_read` CHAR(1) DEFAULT '0' COMMENT '是否已读（0否 1是）',
                                         `read_time` DATETIME DEFAULT NULL COMMENT '阅读时间',
                                         `is_starred` CHAR(1) DEFAULT '0' COMMENT '是否星标（0否 1是）',
                                         `status` VARCHAR(20) DEFAULT 'delivered' COMMENT '状态（delivered已送达/read已阅读/failed失败）',
                                         `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                                         PRIMARY KEY (`id`),
                                         KEY `idx_message_id` (`message_id`),
                                         KEY `idx_recipient_id` (`recipient_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息收件人表';

-- ------------------------------------
-- 消息附件表
-- ------------------------------------
CREATE TABLE `sys_message_attachment` (
                                          `id` BIGINT NOT NULL COMMENT '附件ID',
                                          `message_id` BIGINT NOT NULL COMMENT '消息ID',
                                          `file_name` VARCHAR(200) NOT NULL COMMENT '文件名',
                                          `file_path` VARCHAR(500) NOT NULL COMMENT '文件路径',
                                          `file_size` BIGINT DEFAULT NULL COMMENT '文件大小（字节）',
                                          `file_type` VARCHAR(50) DEFAULT NULL COMMENT '文件类型',
                                          `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                                          PRIMARY KEY (`id`),
                                          KEY `idx_message_id` (`message_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息附件表';

-- ------------------------------------
-- 消息轨迹表
-- ------------------------------------
CREATE TABLE `sys_message_timeline` (
                                        `id` BIGINT NOT NULL COMMENT '轨迹ID',
                                        `message_id` BIGINT NOT NULL COMMENT '消息ID',
                                        `operator_id` BIGINT DEFAULT NULL COMMENT '操作人ID',
                                        `operator_name` VARCHAR(100) DEFAULT NULL COMMENT '操作人姓名',
                                        `action` VARCHAR(50) NOT NULL COMMENT '操作类型（send发送/markRead标记已读/star星标/delete删除/restore恢复）',
                                        `action_desc` VARCHAR(200) DEFAULT NULL COMMENT '操作描述',
                                        `create_time` DATETIME DEFAULT NULL COMMENT '操作时间',
                                        PRIMARY KEY (`id`),
                                        KEY `idx_message_id` (`message_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息轨迹表';

-- ------------------------------------
-- 消息来源关注表
-- ------------------------------------
CREATE TABLE `sys_message_source` (
                                      `id` BIGINT NOT NULL COMMENT '来源ID',
                                      `user_id` BIGINT NOT NULL COMMENT '用户ID',
                                      `source_type` VARCHAR(50) NOT NULL COMMENT '来源类型（dept部门/user用户）',
                                      `source_id` BIGINT NOT NULL COMMENT '来源ID',
                                      `source_name` VARCHAR(100) NOT NULL COMMENT '来源名称',
                                      `status` CHAR(1) DEFAULT '0' COMMENT '状态（0关注 1取消关注）',
                                      `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                                      PRIMARY KEY (`id`),
                                      UNIQUE KEY `uk_user_source` (`user_id`, `source_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息来源关注表';

-- =============================================
-- 初始化基础配置数据
-- =============================================
INSERT IGNORE INTO `sys_message_config` (`id`, `config_type`, `config_name`, `config_key`, `config_value`, `priority`, `status`, `sort`) VALUES
(1, 'system', '系统通知', 'system', '系统通知', 'normal', '0', 1),
(2, 'work', '工作消息', 'work', '工作消息', 'important', '0', 2),
(3, 'personal', '个人消息', 'personal', '个人消息', 'normal', '0', 3);

-- 定时任务、菜单插入
INSERT INTO sys_job (job_id, job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
VALUES (1, '定时消息发送', 'DEFAULT', 'messageTask.sendScheduledMessages()', '0 */10 * * * ?', '0', '1', '0', 'admin', sysdate(), '每分钟扫描并发送到期的定时消息');

INSERT INTO `sys_menu` VALUES (115, '消息中心', 1, 9, 'messageCenter', 'system/notice/noticeList', '', '', 1, 0, 'C', '0', '0', 'system:notice:list', 'message', 'admin', '2026-06-11 00:00:00', 'admin', '2026-06-11 00:00:00', '消息中心', '0');
