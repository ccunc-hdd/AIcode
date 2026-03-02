-- ----------------------------
-- 1. 通用文件夹表
-- ----------------------------
DROP TABLE IF EXISTS `sys_folder`;
CREATE TABLE `sys_folder` (
  `id`           bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '文件夹ID',
  `parent_id`    bigint(20)   DEFAULT 0               COMMENT '父文件夹ID',
  `folder_name`  varchar(100) NOT NULL                COMMENT '文件夹名称',
  `model_id`     bigint(20)   DEFAULT NULL            COMMENT '关联模型ID',
  `create_by`    varchar(64)  DEFAULT ''              COMMENT '创建者',
  `create_time`  datetime     DEFAULT NULL            COMMENT '创建时间',
  `update_by`    varchar(64)  DEFAULT ''              COMMENT '更新者',
  `update_time`  datetime     DEFAULT NULL            COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用文件夹表';

-- ----------------------------
-- 2. 通用文件附件表
-- ----------------------------
DROP TABLE IF EXISTS `sys_file`;
CREATE TABLE `sys_file` (
  `id`            bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `original_name` varchar(255) DEFAULT ''              COMMENT '原始文件名',
  `file_path`     varchar(500) NOT NULL                COMMENT '文件物理路径',
  `file_size`     bigint(20)   DEFAULT 0               COMMENT '文件大小(字节)',
  `file_ext`      varchar(20)  DEFAULT ''              COMMENT '文件后缀',
  `folder_id`     bigint(20)   DEFAULT 0               COMMENT '所属文件夹ID',
  `model_id`      bigint(20)   DEFAULT NULL            COMMENT '关联业务模型ID',
  `record_id`     varchar(64)  DEFAULT NULL            COMMENT '关联业务记录ID',
  `module_name`   varchar(100) DEFAULT 'default'       COMMENT '所属模块名称',
  `status`        char(1)      DEFAULT '0'             COMMENT '状态（0临时 1正式）',
  `create_by`     varchar(64)  DEFAULT ''              COMMENT '创建者',
  `create_time`   datetime     DEFAULT NULL            COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_folder_id` (`folder_id`),
  KEY `idx_model_record` (`model_id`, `record_id`),
  KEY `idx_file_path` (`file_path`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用文件附件表';
