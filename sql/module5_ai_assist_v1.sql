CREATE TABLE IF NOT EXISTS `at_editor_project` (
  `id` bigint(20) NOT NULL COMMENT '项目ID',
  `project_name` varchar(255) NOT NULL COMMENT '项目名称',
  `status` int(1) DEFAULT '0' COMMENT '状态(0草稿 1合成中 2已合成)',
  `duration` int(11) DEFAULT '0' COMMENT '总时长(ms)',
  `properties` json DEFAULT NULL COMMENT '扩展属性',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `create_by` varchar(64) DEFAULT '',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='音视频编辑工程表';

CREATE TABLE IF NOT EXISTS `at_editor_track` (
  `id` bigint(20) NOT NULL,
  `project_id` bigint(20) NOT NULL,
  `track_type` varchar(32) NOT NULL COMMENT 'video/audio/text',
  `track_name` varchar(64) DEFAULT NULL,
  `order_num` int(11) DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='编辑工程轨道表';

CREATE TABLE IF NOT EXISTS `at_editor_clip` (
  `id` bigint(20) NOT NULL,
  `track_id` bigint(20) NOT NULL,
  `project_id` bigint(20) NOT NULL,
  `clip_type` varchar(32) DEFAULT NULL,
  `clip_name` varchar(255) DEFAULT NULL,
  `file_url` varchar(500) DEFAULT NULL,
  `start_time` int(11) DEFAULT '0' COMMENT '在时间线上的起始时间(ms)',
  `duration` int(11) DEFAULT '0' COMMENT '持续时间(ms)',
  `offset_time` int(11) DEFAULT '0' COMMENT '在素材本身的偏移时间(ms)',
  `text_content` text COMMENT '字幕或文本内容',
  `extra_data` json DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='编辑工程片段表';

CREATE TABLE IF NOT EXISTS `at_transcript_segment` (
  `id` bigint(20) NOT NULL,
  `task_id` varchar(128) DEFAULT NULL COMMENT '转写任务ID',
  `file_url` varchar(500) DEFAULT NULL,
  `start_ms` int(11) DEFAULT '0',
  `end_ms` int(11) DEFAULT '0',
  `text` text,
  `speaker_id` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='音视频转写分段表';

CREATE TABLE IF NOT EXISTS `at_tag` (
  `id` bigint(20) NOT NULL,
  `media_url` varchar(500) DEFAULT NULL,
  `tag_name` varchar(64) NOT NULL,
  `tag_type` varchar(32) DEFAULT NULL COMMENT 'title/subtitle/speech/vision',
  `weight` int(11) DEFAULT '1',
  `start_ms` int(11) DEFAULT '0',
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='音视频智能标签表';
