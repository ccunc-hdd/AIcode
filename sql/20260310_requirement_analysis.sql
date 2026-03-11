-- ----------------------------
-- 需求分析表（全局唯一一条记录）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `ai_requirement_analysis`
(
    `id`                   bigint(20)    NOT NULL AUTO_INCREMENT COMMENT '主键ID（固定为1）',
    `project_name`         varchar(100)  DEFAULT NULL COMMENT '项目名称',
    `summary`              text          DEFAULT NULL COMMENT '系统功能简介（对应 {web_summary}）',
    `requirement_content`  longtext      DEFAULT NULL COMMENT '需求内容（富文本）',
    `response_content`     longtext      DEFAULT NULL COMMENT '需求响应说明（对应 {target_node_xqxy}）',
    `remark`               varchar(500)  DEFAULT NULL COMMENT '备注',
    `create_by`            varchar(64)   DEFAULT '' COMMENT '创建者',
    `create_time`          datetime      DEFAULT NULL COMMENT '创建时间',
    `update_by`            varchar(64)   DEFAULT '' COMMENT '更新者',
    `update_time`          datetime      DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 1
  DEFAULT CHARSET = utf8mb4
  COMMENT = '需求分析表';

-- 初始化唯一记录
INSERT IGNORE INTO `ai_requirement_analysis` (`id`, `project_name`, `summary`, `create_time`)
VALUES (1, NULL, NULL, NOW());
