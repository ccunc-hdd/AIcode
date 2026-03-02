-- ----------------------------
-- 1. 低代码文件夹表
-- ----------------------------
DROP TABLE IF EXISTS `sys_lc_folder`;
CREATE TABLE `sys_lc_folder` (
  `id`           bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '文件夹ID',
  `parent_id`    bigint(20)   DEFAULT 0               COMMENT '父文件夹ID',
  `folder_name`  varchar(100) NOT NULL                COMMENT '文件夹名称',
  `model_id`     bigint(20)   DEFAULT NULL            COMMENT '关联模型ID',
  `create_by`    varchar(64)  DEFAULT ''              COMMENT '创建者',
  `create_time`  datetime     DEFAULT NULL            COMMENT '创建时间',
  `update_by`    varchar(64)  DEFAULT ''              COMMENT '更新者',
  `update_time`  datetime     DEFAULT NULL            COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='低代码文件夹表';

-- ----------------------------
-- 2. 修改文件表增加文件夹关联字段
-- ----------------------------
ALTER TABLE `sys_lc_file` ADD COLUMN `folder_id` bigint(20) DEFAULT 0 COMMENT '所属文件夹ID' AFTER `file_ext`;
