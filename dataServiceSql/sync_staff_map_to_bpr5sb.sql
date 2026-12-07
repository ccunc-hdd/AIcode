-- ========================================================
-- 警告：在 119 服务器上，本脚本必须在子应用数据库 db_bpr5sb 中执行！
-- ========================================================
CREATE DATABASE IF NOT EXISTS db_bpr5sb DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE db_bpr5sb;

-- ========================================================
-- 网格人员一张图 全量同步脚本 (for app: bpr5sb / db_bpr5sb)
-- 生成时间: 2026-11-26
-- ========================================================
SET NAMES utf8mb4;

-- 1. 表结构: test_staff_geo
CREATE TABLE IF NOT EXISTS `test_staff_geo` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(64) NOT NULL COMMENT '姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系方式',
  `id_card` varchar(32) DEFAULT NULL COMMENT '身份证号',
  `district` varchar(64) DEFAULT NULL COMMENT '所属区县',
  `street` varchar(64) DEFAULT NULL COMMENT '所属镇街',
  `community` varchar(64) DEFAULT NULL COMMENT '所属社区/村',
  `grid_code` varchar(64) DEFAULT NULL COMMENT '网格编码',
  `category` varchar(32) DEFAULT NULL COMMENT '人员类别',
  `status` varchar(20) DEFAULT 'offline' COMMENT '在线状态（online/offline/patrol）',
  `avatar` varchar(255) DEFAULT NULL COMMENT '人员照片/现场头像',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `last_report_address` varchar(255) DEFAULT NULL COMMENT '最新上报地址',
  `last_report_time` datetime DEFAULT NULL COMMENT '最新上报时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='网格监管人员地理坐标信息表';

-- 插入数据: test_staff_geo (7 条)
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (1, '张三', '13800138001', '411602199001011234', '川汇区', '七一路街道', '文明社区', 'WG-CH-001', '重点青少年', 'online', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.648058', '33.626825', '周口市川汇区七一路88号', '2026-11-26 08:30:00', '重点人员巡检正常') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (2, '李四', '13800138002', '411602198802022345', '川汇区', '城北街道', '建设社区', 'WG-CH-002', '社区矫正', 'patrol', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.652134', '33.635123', '周口市川汇区建设大道102号', '2026-11-26 08:45:00', '巡逻打卡') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (3, '王五', '13800138003', '411626199203033456', '淮阳区', '城关回族镇', '东街社区', 'WG-HY-001', '重点信访', 'offline', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.887234', '33.732145', '周口市淮阳区太昊路66号', '2026-11-25 17:20:00', '离线待核查') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (4, '赵六', '13800138004', '411621199504044567', '扶沟县', '城关镇', '中心街社区', 'WG-FG-001', '涉案人员', 'online', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.395123', '34.062341', '周口市扶沟县文化路15号', '2026-11-26 08:50:00', '在线定位稳定') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (5, '孙七', '13800138005', '411622198705055678', '西华县', '西华营镇', '新兴社区', 'WG-XH-001', '普通人员', 'patrol', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.521345', '33.785412', '周口市西华县箕城路89号', '2026-11-26 08:15:00', '日常网格巡查') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (6, '周八', '13800138006', '411623199106066789', '商水县', '新城街道', '溵川社区', 'WG-SS-001', '重点青少年', 'online', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.612456', '33.535678', '周口市商水县行政路20号', '2026-11-26 08:55:00', '日常在岗') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);
INSERT INTO `test_staff_geo` (`id`, `name`, `phone`, `id_card`, `district`, `street`, `community`, `grid_code`, `category`, `status`, `avatar`, `longitude`, `latitude`, `last_report_address`, `last_report_time`, `remark`) VALUES (7, '钱九', '13800138007', '411602199307077890', '川汇区', '人和街道', '和谐社区', 'WG-CH-003', '社区矫正', 'offline', 'http://111.6.107.86:84/fileservice/upload/file/2025/09/11/20250911145628951934.jpg', '114.663124', '33.612456', '周口市川汇区八一大道55号', '2026-11-25 20:00:00', '例行请假') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `id_card` = VALUES(`id_card`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `category` = VALUES(`category`), `status` = VALUES(`status`), `avatar` = VALUES(`avatar`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`), `last_report_address` = VALUES(`last_report_address`), `last_report_time` = VALUES(`last_report_time`), `remark` = VALUES(`remark`);

-- 1. 表结构: test_staff_team
CREATE TABLE IF NOT EXISTS `test_staff_team` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(64) NOT NULL COMMENT '姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `duty` varchar(128) DEFAULT NULL COMMENT '单位职务',
  `role_type` varchar(64) DEFAULT NULL COMMENT '网格身份（网格长/社区民警/专职网格员/兼职网格员）',
  `district` varchar(64) DEFAULT NULL COMMENT '所属区县',
  `street` varchar(64) DEFAULT NULL COMMENT '所属街道',
  `community` varchar(64) DEFAULT NULL COMMENT '所属社区',
  `grid_code` varchar(64) DEFAULT NULL COMMENT '网格编码',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='一长一警两员队伍表';

-- 插入数据: test_staff_team (9 条)
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (1, '李明远', '13811112222', '七一路街道办事处副主任', '网格长', '川汇区', '七一路街道', '文明社区', 'WG-CH-001', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (2, '王建国', '13922223333', '川汇区七一路派出所民警', '社区民警', '川汇区', '七一路街道', '文明社区', 'WG-CH-001', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (3, '张晓丽', '13733334444', '文明社区网格化综合治理中心', '专职网格员', '川汇区', '七一路街道', '文明社区', 'WG-CH-001', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (4, '陈志强', '13644445555', '文明社区物业管理处主任', '兼职网格员', '川汇区', '七一路街道', '文明社区', 'WG-CH-001', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (5, '赵红军', '13855556666', '城北街道党工委委员', '网格长', '川汇区', '城北街道', '建设社区', 'WG-CH-002', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (6, '孙立新', '13966667777', '城北派出所警长', '社区民警', '川汇区', '城北街道', '建设社区', 'WG-CH-002', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (7, '周玉梅', '13777778888', '建设社区网格站', '专职网格员', '川汇区', '城北街道', '建设社区', 'WG-CH-002', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (8, '刘德水', '13688889999', '城关回族镇综治办主任', '网格长', '淮阳区', '城关回族镇', '东街社区', 'WG-HY-001', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);
INSERT INTO `test_staff_team` (`id`, `name`, `phone`, `duty`, `role_type`, `district`, `street`, `community`, `grid_code`, `create_time`) VALUES (9, '吴天祥', '13899990000', '淮阳区城关派出所民警', '社区民警', '淮阳区', '城关回族镇', '东街社区', 'WG-HY-001', '2026-11-26 02:36:52') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `phone` = VALUES(`phone`), `duty` = VALUES(`duty`), `role_type` = VALUES(`role_type`), `district` = VALUES(`district`), `street` = VALUES(`street`), `community` = VALUES(`community`), `grid_code` = VALUES(`grid_code`), `create_time` = VALUES(`create_time`);

-- 1. 表结构: test_staff_event
CREATE TABLE IF NOT EXISTS `test_staff_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `event_no` varchar(64) NOT NULL COMMENT '事件编号',
  `title` varchar(128) NOT NULL COMMENT '事件标题',
  `event_type` varchar(64) DEFAULT NULL COMMENT '事件类型（矛盾纠纷/市容环境/安全隐患/公共设施/重点人群）',
  `status` varchar(32) DEFAULT '受理' COMMENT '事件状态（受理/办结/结束）',
  `level` varchar(20) DEFAULT '一般' COMMENT '紧急程度（一般/紧急/特急）',
  `district` varchar(64) DEFAULT NULL COMMENT '所属区县',
  `street` varchar(64) DEFAULT NULL COMMENT '所属镇街',
  `address` varchar(255) DEFAULT NULL COMMENT '事发地址',
  `description` text COMMENT '事件描述',
  `reporter` varchar(64) DEFAULT NULL COMMENT '上报人员',
  `report_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '上报时间',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='网格事件表';

-- 插入数据: test_staff_event (5 条)
INSERT INTO `test_staff_event` (`id`, `event_no`, `title`, `event_type`, `status`, `level`, `district`, `street`, `address`, `description`, `reporter`, `report_time`, `longitude`, `latitude`) VALUES (1, 'SJ-20261126-001', '七一路文明小区下水道破损反水', '公共设施', '受理', '一般', '川汇区', '七一路街道', '周口市川汇区七一路88号院内', '小区2号楼前地下排污管道损坏，造成路面积水，影响居民正常通行。', '张晓丽', '2026-11-26 08:35:00', '114.649123', '33.627145') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `event_no` = VALUES(`event_no`), `title` = VALUES(`title`), `event_type` = VALUES(`event_type`), `status` = VALUES(`status`), `level` = VALUES(`level`), `district` = VALUES(`district`), `street` = VALUES(`street`), `address` = VALUES(`address`), `description` = VALUES(`description`), `reporter` = VALUES(`reporter`), `report_time` = VALUES(`report_time`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`);
INSERT INTO `test_staff_event` (`id`, `event_no`, `title`, `event_type`, `status`, `level`, `district`, `street`, `address`, `description`, `reporter`, `report_time`, `longitude`, `latitude`) VALUES (2, 'SJ-20261126-002', '建设大道临街商铺噪音纠纷协调', '矛盾纠纷', '办结', '一般', '川汇区', '城北街道', '周口市川汇区建设大道102号商铺', '早餐店外置喇叭促销产生噪音，经网格员上门协调，店主已关停喇叭并承诺规范经营。', '周玉梅', '2026-11-26 08:50:00', '114.653456', '33.636234') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `event_no` = VALUES(`event_no`), `title` = VALUES(`title`), `event_type` = VALUES(`event_type`), `status` = VALUES(`status`), `level` = VALUES(`level`), `district` = VALUES(`district`), `street` = VALUES(`street`), `address` = VALUES(`address`), `description` = VALUES(`description`), `reporter` = VALUES(`reporter`), `report_time` = VALUES(`report_time`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`);
INSERT INTO `test_staff_event` (`id`, `event_no`, `title`, `event_type`, `status`, `level`, `district`, `street`, `address`, `description`, `reporter`, `report_time`, `longitude`, `latitude`) VALUES (3, 'SJ-20261126-003', '太昊路重点信访人员诉求登记核实', '重点人群', '受理', '紧急', '淮阳区', '城关回族镇', '周口市淮阳区太昊路66号', '开展重点信访人员例行上门走访，收集关于老旧管网改造的建议诉求。', '王五', '2026-11-26 09:10:00', '114.888123', '33.733456') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `event_no` = VALUES(`event_no`), `title` = VALUES(`title`), `event_type` = VALUES(`event_type`), `status` = VALUES(`status`), `level` = VALUES(`level`), `district` = VALUES(`district`), `street` = VALUES(`street`), `address` = VALUES(`address`), `description` = VALUES(`description`), `reporter` = VALUES(`reporter`), `report_time` = VALUES(`report_time`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`);
INSERT INTO `test_staff_event` (`id`, `event_no`, `title`, `event_type`, `status`, `level`, `district`, `street`, `address`, `description`, `reporter`, `report_time`, `longitude`, `latitude`) VALUES (4, 'SJ-20261126-004', '文化路老旧小区飞线充电隐患巡查', '安全隐患', '结束', '一般', '扶沟县', '城关镇', '周口市扶沟县文化路15号', '巡查发现私拉乱接电线充电隐患，现场协助居民拔除插座并引导至集中充电棚。', '赵六', '2026-11-25 16:40:00', '114.396234', '34.063456') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `event_no` = VALUES(`event_no`), `title` = VALUES(`title`), `event_type` = VALUES(`event_type`), `status` = VALUES(`status`), `level` = VALUES(`level`), `district` = VALUES(`district`), `street` = VALUES(`street`), `address` = VALUES(`address`), `description` = VALUES(`description`), `reporter` = VALUES(`reporter`), `report_time` = VALUES(`report_time`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`);
INSERT INTO `test_staff_event` (`id`, `event_no`, `title`, `event_type`, `status`, `level`, `district`, `street`, `address`, `description`, `reporter`, `report_time`, `longitude`, `latitude`) VALUES (5, 'SJ-20261126-005', '商水溵川社区独居老人安全探访', '重点人群', '办结', '一般', '商水县', '新城街道', '周口市商水县行政路20号院', '入户走访独居老人，检查燃气及取暖用电安全，老人身体状况良好。', '周八', '2026-11-26 09:00:00', '114.613567', '33.536789') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `event_no` = VALUES(`event_no`), `title` = VALUES(`title`), `event_type` = VALUES(`event_type`), `status` = VALUES(`status`), `level` = VALUES(`level`), `district` = VALUES(`district`), `street` = VALUES(`street`), `address` = VALUES(`address`), `description` = VALUES(`description`), `reporter` = VALUES(`reporter`), `report_time` = VALUES(`report_time`), `longitude` = VALUES(`longitude`), `latitude` = VALUES(`latitude`);

-- 2. 数据服务: sys_lc_data_service (5 个)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `model_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `is_cache`, `cache_time`, `is_limit`, `limit_count`, `limit_time`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`, `page_id`, `requirement_desc`, `version`) VALUES (399100000000000007, '网格事件-区县分布统计', 'staff_geo_event_district_stat', '2', NULL, NULL, 'SELECT district, count(*) as total, sum(case when status=\'受理\' then 1 else 0 end) as shouli, sum(case when status=\'办结\' then 1 else 0 end) as banjie, sum(case when status=\'结束\' then 1 else 0 end) as jieshu FROM test_staff_event GROUP BY district', NULL, NULL, '0', '0', 60, '0', 100, 60, '', NULL, '', NULL, '0', '事件按区县与状态汇总统计服务', NULL, NULL, 'v1.0.0') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `code` = VALUES(`code`), `type` = VALUES(`type`), `model_id` = VALUES(`model_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `is_cache` = VALUES(`is_cache`), `cache_time` = VALUES(`cache_time`), `is_limit` = VALUES(`is_limit`), `limit_count` = VALUES(`limit_count`), `limit_time` = VALUES(`limit_time`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `del_flag` = VALUES(`del_flag`), `remark` = VALUES(`remark`), `page_id` = VALUES(`page_id`), `requirement_desc` = VALUES(`requirement_desc`), `version` = VALUES(`version`);
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `model_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `is_cache`, `cache_time`, `is_limit`, `limit_count`, `limit_time`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`, `page_id`, `requirement_desc`, `version`) VALUES (399100000000000006, '网格事件-今日事件列表', 'staff_geo_event_list', '2', NULL, NULL, 'SELECT id, event_no, title, event_type, status, level, district, street, address, description, reporter, DATE_FORMAT(report_time, \'%Y-%m-%d %H:%i:%s\') as report_time, longitude, latitude FROM test_staff_event WHERE (:district IS NULL OR :district = \'\' OR district = :district) AND (:status IS NULL OR :status = \'\' OR status = :status) AND (:event_type IS NULL OR :event_type = \'\' OR event_type = :event_type) ORDER BY report_time DESC', NULL, NULL, '0', '0', 60, '0', 100, 60, '', NULL, '', NULL, '0', '今日事件 Tab 列表与地图打点服务', NULL, NULL, 'v1.0.0') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `code` = VALUES(`code`), `type` = VALUES(`type`), `model_id` = VALUES(`model_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `is_cache` = VALUES(`is_cache`), `cache_time` = VALUES(`cache_time`), `is_limit` = VALUES(`is_limit`), `limit_count` = VALUES(`limit_count`), `limit_time` = VALUES(`limit_time`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `del_flag` = VALUES(`del_flag`), `remark` = VALUES(`remark`), `page_id` = VALUES(`page_id`), `requirement_desc` = VALUES(`requirement_desc`), `version` = VALUES(`version`);
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `model_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `is_cache`, `cache_time`, `is_limit`, `limit_count`, `limit_time`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`, `page_id`, `requirement_desc`, `version`) VALUES (399100000000000004, '网格人员-点位列表', 'staff_geo_list', '2', NULL, NULL, 'SELECT id, name, phone, id_card, district, street, community, grid_code, category, status, avatar, longitude, latitude, last_report_address, DATE_FORMAT(last_report_time, \'%Y-%m-%d %H:%i:%s\') as last_report_time, remark FROM test_staff_geo WHERE (:district IS NULL OR :district = \'\' OR district = :district) AND (:category IS NULL OR :category = \'\' OR category = :category) AND (:status IS NULL OR :status = \'\' OR status = :status) AND (:keyword IS NULL OR :keyword = \'\' OR name LIKE CONCAT(\'%\', :keyword, \'%\') OR phone LIKE CONCAT(\'%\', :keyword, \'%\') OR id_card LIKE CONCAT(\'%\', :keyword, \'%\')) ORDER BY id ASC', NULL, NULL, '0', '0', 60, '0', 100, 60, '', NULL, '', NULL, '0', '支撑网格人员地图打点渲染、区县筛选与关键字查询', NULL, NULL, 'v1.0.0') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `code` = VALUES(`code`), `type` = VALUES(`type`), `model_id` = VALUES(`model_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `is_cache` = VALUES(`is_cache`), `cache_time` = VALUES(`cache_time`), `is_limit` = VALUES(`is_limit`), `limit_count` = VALUES(`limit_count`), `limit_time` = VALUES(`limit_time`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `del_flag` = VALUES(`del_flag`), `remark` = VALUES(`remark`), `page_id` = VALUES(`page_id`), `requirement_desc` = VALUES(`requirement_desc`), `version` = VALUES(`version`);
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `model_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `is_cache`, `cache_time`, `is_limit`, `limit_count`, `limit_time`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`, `page_id`, `requirement_desc`, `version`) VALUES (399100000000000001, '网格人员-概况统计', 'staff_geo_stat_summary', '2', NULL, NULL, 'SELECT count(*) as syrk, sum(case when category in (\'重点青少年\', \'重点信访\', \'社区矫正\', \'涉案人员\') then 1 else 0 end) as zdry, 12 as zzjg, 15 as zdcs, 46 as syfw, 18 as czf, count(*) as grid_user_total, sum(case when status = \'online\' then 1 else 0 end) as grid_user_online, sum(case when status = \'offline\' then 1 else 0 end) as grid_user_offline, sum(case when status = \'patrol\' then 1 else 0 end) as grid_user_patrol, 1106 as today_events FROM test_staff_geo', NULL, NULL, '0', '0', 60, '0', 100, 60, '', NULL, '', NULL, '0', '1:1支撑一张图总体概况、辖区数据6项、网格力量2项及顶部胶囊指标统计', NULL, NULL, 'v1.0.0') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `code` = VALUES(`code`), `type` = VALUES(`type`), `model_id` = VALUES(`model_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `is_cache` = VALUES(`is_cache`), `cache_time` = VALUES(`cache_time`), `is_limit` = VALUES(`is_limit`), `limit_count` = VALUES(`limit_count`), `limit_time` = VALUES(`limit_time`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `del_flag` = VALUES(`del_flag`), `remark` = VALUES(`remark`), `page_id` = VALUES(`page_id`), `requirement_desc` = VALUES(`requirement_desc`), `version` = VALUES(`version`);
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `model_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `is_cache`, `cache_time`, `is_limit`, `limit_count`, `limit_time`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `remark`, `page_id`, `requirement_desc`, `version`) VALUES (399100000000000005, '网格队伍-一长一警两员', 'staff_geo_team_list', '2', NULL, NULL, 'SELECT id, name, phone, duty, role_type, district, street, community, grid_code FROM test_staff_team WHERE (:district IS NULL OR :district = \'\' OR district = :district) AND (:role_type IS NULL OR :role_type = \'\' OR role_type = :role_type) AND (:keyword IS NULL OR :keyword = \'\' OR name LIKE CONCAT(\'%\', :keyword, \'%\') OR phone LIKE CONCAT(\'%\', :keyword, \'%\')) ORDER BY id ASC', NULL, NULL, '0', '0', 60, '0', 100, 60, '', NULL, '', NULL, '0', '一长一警两员队伍弹窗表格列表服务', NULL, NULL, 'v1.0.0') ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `name` = VALUES(`name`), `code` = VALUES(`code`), `type` = VALUES(`type`), `model_id` = VALUES(`model_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `is_cache` = VALUES(`is_cache`), `cache_time` = VALUES(`cache_time`), `is_limit` = VALUES(`is_limit`), `limit_count` = VALUES(`limit_count`), `limit_time` = VALUES(`limit_time`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `del_flag` = VALUES(`del_flag`), `remark` = VALUES(`remark`), `page_id` = VALUES(`page_id`), `requirement_desc` = VALUES(`requirement_desc`), `version` = VALUES(`version`);

-- 数据服务版本: sys_lc_data_service_version (2 条)
INSERT INTO `sys_lc_data_service_version` (`id`, `service_id`, `service_code`, `service_name`, `version_num`, `service_type`, `model_id`, `page_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `change_summary`, `source_version`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (102180797133357060, 399100000000000001, 'staff_geo_stat_summary', '网格人员-概况统计', 'v1.0.0', '2', NULL, NULL, NULL, 'SELECT count(*) as syrk, sum(case when category in (\'重点青少年\', \'重点信访\', \'社区矫正\', \'涉案人员\') then 1 else 0 end) as zdry, 12 as zzjg, 15 as zdcs, 46 as syfw, 18 as czf, count(*) as grid_user_total, sum(case when status = \'online\' then 1 else 0 end) as grid_user_online, sum(case when status = \'offline\' then 1 else 0 end) as grid_user_offline, sum(case when status = \'patrol\' then 1 else 0 end) as grid_user_patrol, 1106 as today_events FROM test_staff_geo', NULL, NULL, '0', '基线导入', NULL, '', '2026-11-26 01:20:56', '', NULL, NULL) ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `service_id` = VALUES(`service_id`), `service_code` = VALUES(`service_code`), `service_name` = VALUES(`service_name`), `version_num` = VALUES(`version_num`), `service_type` = VALUES(`service_type`), `model_id` = VALUES(`model_id`), `page_id` = VALUES(`page_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `change_summary` = VALUES(`change_summary`), `source_version` = VALUES(`source_version`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `remark` = VALUES(`remark`);
INSERT INTO `sys_lc_data_service_version` (`id`, `service_id`, `service_code`, `service_name`, `version_num`, `service_type`, `model_id`, `page_id`, `config_json`, `custom_sql`, `req_params_json`, `res_params_json`, `status`, `change_summary`, `source_version`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (102180797133357061, 399100000000000004, 'staff_geo_list', '网格人员-点位列表', 'v1.0.0', '2', NULL, NULL, NULL, 'SELECT id, name, phone, id_card, district, street, community, grid_code, category, status, avatar, longitude, latitude, last_report_address, DATE_FORMAT(last_report_time, \'%Y-%m-%d %H:%i:%s\') as last_report_time, remark FROM test_staff_geo WHERE (:district IS NULL OR :district = \'\' OR district = :district) AND (:category IS NULL OR :category = \'\' OR category = :category) AND (:status IS NULL OR :status = \'\' OR status = :status) AND (:keyword IS NULL OR :keyword = \'\' OR name LIKE CONCAT(\'%\', :keyword, \'%\') OR phone LIKE CONCAT(\'%\', :keyword, \'%\') OR id_card LIKE CONCAT(\'%\', :keyword, \'%\')) ORDER BY id ASC', NULL, NULL, '0', '基线导入', NULL, '', '2026-11-26 01:20:56', '', NULL, NULL) ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `service_id` = VALUES(`service_id`), `service_code` = VALUES(`service_code`), `service_name` = VALUES(`service_name`), `version_num` = VALUES(`version_num`), `service_type` = VALUES(`service_type`), `model_id` = VALUES(`model_id`), `page_id` = VALUES(`page_id`), `config_json` = VALUES(`config_json`), `custom_sql` = VALUES(`custom_sql`), `req_params_json` = VALUES(`req_params_json`), `res_params_json` = VALUES(`res_params_json`), `status` = VALUES(`status`), `change_summary` = VALUES(`change_summary`), `source_version` = VALUES(`source_version`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `remark` = VALUES(`remark`);

-- 3. 页面源码: sys_lc_page_source
INSERT INTO `sys_lc_page_source` (`id`, `page_code`, `page_name`, `page_description`, `requirement_understanding`, `auto_demo_requirement`, `auto_demo_vue_source`, `vue_source`, `is_customized`, `status`, `model_id`, `terminal_type`, `page_category`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `page_function_type`, `page_type`, `version`, `binding_json`) VALUES (399100000000000002, 'test_staff_map', '网格人员一张图', NULL, NULL, NULL, NULL, '<template>
  <div class="gis-survey-page">
    <!-- 1. 全屏底图容器 -->
    <div id="staffAmapContainer" class="full-map-container"></div>

    <!-- 2. 左上角复合搜索条 -->
    <div class="top-search-bar">
      <el-select v-model="searchCategory" class="search-type-select" size="default">
        <el-option label="人口" value="person" />
        <el-option label="房屋" value="house" />
        <el-option label="事件" value="event" />
        <el-option label="企业" value="enterprise" />
      </el-select>
      <el-input
        v-model="searchKeyword"
        :placeholder="searchPlaceholder"
        clearable
        size="default"
        class="search-input"
        @keyup.enter="handleTopSearch"
      />
      <el-button type="primary" class="search-btn" :icon="Search" @click="handleTopSearch">
        搜索
      </el-button>
    </div>

    <!-- 3. 顶部中央悬浮双吊绳指标胶囊 -->
    <div class="top-center-capsule">
      <div class="capsule-lanyard left"></div>
      <div class="capsule-lanyard right"></div>
      <div class="capsule-box">
        <div class="capsule-item" @click="activeMainTab = \'event\'">
          <span class="capsule-label">今日事件数</span>
          <span class="capsule-val text-orange">{{ statSummary.today_events || 1106 }}</span>
        </div>
        <div class="capsule-divider"></div>
        <div class="capsule-item" @click="activeMainTab = \'staff\'">
          <span class="capsule-dot online-pulse"></span>
          <span class="capsule-label">在线网格力量</span>
          <span class="capsule-val text-green">{{ statSummary.grid_user_online || 3 }}</span>
          <span class="capsule-total">/ {{ statSummary.grid_user_total || 7 }}</span>
        </div>
      </div>
    </div>

    <!-- 4. 右上角导航栏与行政区划层级开关 -->
    <div class="top-right-bar">
      <div class="module-nav-pills">
        <div
          v-for="nav in navModules"
          :key="nav.key"
          class="nav-pill"
          :class="{ active: activeNav === nav.key }"
          @click="switchNav(nav.key)"
        >
          {{ nav.label }}
        </div>
      </div>

      <div class="district-level-pills">
        <div
          v-for="lvl in districtLevels"
          :key="lvl.key"
          class="level-pill"
          :class="{ active: activeDistrictLevel === lvl.key }"
          @click="switchDistrictLevel(lvl.key)"
        >
          {{ lvl.label }}
        </div>
      </div>
    </div>

    <!-- 5. 左侧主控制面板 -->
    <aside class="left-main-panel" :class="{ collapsed: isPanelCollapsed }">
      <div
        class="panel-collapse-trigger"
        @click="isPanelCollapsed = !isPanelCollapsed"
        :title="isPanelCollapsed ? \'展开面板\' : \'收起面板\'"
      >
        <el-icon><DArrowRight v-if="isPanelCollapsed" /><DArrowLeft v-else /></el-icon>
      </div>

      <div class="panel-inner" v-show="!isPanelCollapsed">
        <!-- 顶部二级 Tabs -->
        <div class="panel-tabs">
          <div
            class="tab-item"
            :class="{ active: activeMainTab === \'survey\' }"
            @click="activeMainTab = \'survey\'"
          >
            辖区概况
          </div>
          <div
            class="tab-item"
            :class="{ active: activeMainTab === \'event\' }"
            @click="activeMainTab = \'event\'"
          >
            今日事件
          </div>
          <div
            class="tab-item"
            :class="{ active: activeMainTab === \'staff\' }"
            @click="activeMainTab = \'staff\'"
          >
            在线网格员
          </div>
        </div>

        <!-- 四级行政区划筛选器 -->
        <div class="area-filter-box">
          <div class="filter-header">
            <span class="filter-title"><el-icon><Location /></el-icon> 地区范围：</span>
            <div class="filter-actions">
              <el-button link type="primary" size="small" @click="resetAreaFilter">清空</el-button>
              <el-button type="primary" size="small" @click="handleFilterQuery">查询</el-button>
            </div>
          </div>
          <div class="area-selects-grid">
            <el-select v-model="filterDistrict" placeholder="区县" clearable size="small" @change="handleDistrictChange">
              <el-option v-for="d in districtList" :key="d" :label="d" :value="d" />
            </el-select>
            <el-select v-model="filterStreet" placeholder="镇街" clearable size="small">
              <el-option v-for="s in streetList" :key="s" :label="s" :value="s" />
            </el-select>
            <el-select v-model="filterCommunity" placeholder="社区/村" clearable size="small">
              <el-option v-for="c in communityList" :key="c" :label="c" :value="c" />
            </el-select>
            <el-select v-model="filterGrid" placeholder="网格" clearable size="small">
              <el-option v-for="g in gridList" :key="g" :label="g" :value="g" />
            </el-select>
          </div>
        </div>

        <!-- Tab 1: 辖区概况 -->
        <div v-show="activeMainTab === \'survey\'" class="tab-content survey-tab">
          <div class="section-title">
            <span>辖区基础数据</span>
            <span class="sub-tip">点击卡片可外链或联动</span>
          </div>

          <div class="metrics-grid-2x3">
            <div class="metric-card" @click="onMetricClick(\'实有人口\')">
              <div class="m-icon icon-blue"><el-icon><User /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-blue">{{ formatNumber(statSummary.syrk || 8180251) }}</div>
                <div class="m-lbl">实有人口</div>
              </div>
            </div>
            <div class="metric-card" @click="onMetricClick(\'重点人员\')">
              <div class="m-icon icon-red"><el-icon><WarningFilled /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-danger">{{ formatNumber(statSummary.zdry || 780108) }}</div>
                <div class="m-lbl">重点人员</div>
              </div>
            </div>
            <div class="metric-card" @click="onMetricClick(\'组织机构\')">
              <div class="m-icon icon-purple"><el-icon><OfficeBuilding /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-purple">{{ formatNumber(statSummary.zzjg || 197676) }}</div>
                <div class="m-lbl">组织机构</div>
              </div>
            </div>
            <div class="metric-card" @click="onMetricClick(\'重点场所\')">
              <div class="m-icon icon-orange"><el-icon><Shop /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-orange">{{ formatNumber(statSummary.zdcs || 169) }}</div>
                <div class="m-lbl">重点场所</div>
              </div>
            </div>
            <div class="metric-card" @click="onMetricClick(\'实有房屋\')">
              <div class="m-icon icon-cyan"><el-icon><House /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-cyan">{{ formatNumber(statSummary.syfw || 460000) }}</div>
                <div class="m-lbl">实有房屋</div>
              </div>
            </div>
            <div class="metric-card" @click="onMetricClick(\'出租房\')">
              <div class="m-icon icon-amber"><el-icon><Key /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-amber">{{ formatNumber(statSummary.czf || 112000) }}</div>
                <div class="m-lbl">出租房</div>
              </div>
            </div>
          </div>

          <div class="section-title" style="margin-top: 14px;">
            <span>网格综合力量</span>
          </div>
          <div class="metrics-grid-1x2">
            <div class="metric-card staff-mcard">
              <div class="m-icon icon-navy"><el-icon><Avatar /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-navy">{{ formatNumber(statSummary.grid_user_total || 19225) }}</div>
                <div class="m-lbl">网格员总数</div>
              </div>
            </div>
            <div class="metric-card staff-mcard">
              <div class="m-icon icon-emerald"><el-icon><CircleCheckFilled /></el-icon></div>
              <div class="m-data">
                <div class="m-val text-success">{{ formatNumber(statSummary.grid_user_online || 18) }}</div>
                <div class="m-lbl">在线网格员</div>
              </div>
            </div>
          </div>

          <el-button type="primary" class="full-btn-team" :icon="UserFilled" @click="teamDialogVisible = true">
            一长一警两员队伍名录
          </el-button>
        </div>

        <!-- Tab 2: 今日事件 -->
        <div v-show="activeMainTab === \'event\'" class="tab-content event-tab">
          <div class="event-stats-bar">
            <div class="estat-item">
              <span class="estat-tag tag-blue">受理</span>
              <span class="estat-num">{{ eventSummary.shouli || 2 }}</span>
            </div>
            <div class="estat-item">
              <span class="estat-tag tag-green">办结</span>
              <span class="estat-num">{{ eventSummary.banjie || 2 }}</span>
            </div>
            <div class="estat-item">
              <span class="estat-tag tag-gray">结束</span>
              <span class="estat-num">{{ eventSummary.jieshu || 1 }}</span>
            </div>
          </div>

          <!-- 12区县统计宫格 -->
          <div class="district-event-grid">
            <div
              v-for="item in districtEventStats"
              :key="item.district"
              class="dist-cell"
              :class="{ active: filterDistrict === item.district }"
              @click="filterByDistrict(item.district)"
            >
              <div class="dname">{{ item.district }}</div>
              <div class="dcnt">{{ item.total }}件</div>
            </div>
          </div>

          <!-- 事件列表 -->
          <div class="event-list-box">
            <div class="list-heading">今日事件清单（{{ eventList.length }}）</div>
            <el-scrollbar max-height="calc(100vh - 460px)">
              <div
                v-for="ev in eventList"
                :key="ev.id"
                class="event-card-item"
                :class="{ active: currentEvent && currentEvent.id === ev.id }"
                @click="selectEvent(ev)"
              >
                <div class="ev-top">
                  <span class="ev-title text-ellipsis">{{ ev.title }}</span>
                  <el-tag size="small" :type="getEventStatusTag(ev.status)" effect="light">{{ ev.status }}</el-tag>
                </div>
                <div class="ev-meta">
                  <span class="ev-code">{{ ev.event_no }}</span>
                  <span class="ev-type">{{ ev.event_type }}</span>
                  <span class="ev-reporter">{{ ev.reporter }}</span>
                </div>
                <div class="ev-addr text-ellipsis"><el-icon><Location /></el-icon> {{ ev.address }}</div>
              </div>
              <el-empty v-if="eventList.length === 0" description="暂无符合条件的事件" />
            </el-scrollbar>
          </div>
        </div>

        <!-- Tab 3: 在线网格员 -->
        <div v-show="activeMainTab === \'staff\'" class="tab-content staff-tab">
          <div class="staff-filter-row">
            <el-radio-group v-model="staffStatusFilter" size="small" @change="fetchStaffList">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="online">在线</el-radio-button>
              <el-radio-button label="patrol">巡查</el-radio-button>
              <el-radio-button label="offline">离线</el-radio-button>
            </el-radio-group>
          </div>

          <div class="staff-list-box">
            <el-scrollbar max-height="calc(100vh - 360px)">
              <div
                v-for="st in staffList"
                :key="st.id"
                class="staff-card-item"
                :class="{ active: currentStaff && currentStaff.id === st.id }"
                @click="selectStaff(st)"
              >
                <div class="st-avatar-wrap">
                  <el-avatar :size="40" :src="st.avatar || defaultAvatar" />
                  <span class="st-status-badge" :class="st.status"></span>
                </div>
                <div class="st-main-info">
                  <div class="st-name-row">
                    <span class="st-name">{{ st.name }}</span>
                    <el-tag size="small" :type="getStatusTagType(st.status)">{{ getStatusText(st.status) }}</el-tag>
                    <el-tag size="small" type="warning" effect="plain" class="cat-tag">{{ st.category }}</el-tag>
                  </div>
                  <div class="st-sub-row">
                    <span><el-icon><Phone /></el-icon>{{ st.phone }}</span>
                    <span>{{ st.grid_code }}</span>
                  </div>
                  <div class="st-loc-row text-ellipsis">{{ st.last_report_address }}</div>
                </div>
              </div>
              <el-empty v-if="staffList.length === 0" description="暂无网格人员" />
            </el-scrollbar>
          </div>
        </div>
      </div>
    </aside>

    <!-- 6. 右下角悬浮地图操作栏 -->
    <div class="map-floating-toolbox">
      <el-button class="tool-btn" circle :icon="Plus" title="放大" @click="zoomIn" />
      <el-button class="tool-btn" circle :icon="Minus" title="缩小" @click="zoomOut" />
      <el-button class="tool-btn" circle :icon="Aim" title="周口复位" @click="resetMapCenter" />
      <el-button
        class="tool-btn"
        circle
        :icon="Grid"
        :type="isGridLayerVisible ? \'primary\' : \'default\'"
        title="网格辖区边界"
        @click="toggleGridLayer"
      />
      <el-button
        class="tool-btn"
        circle
        :icon="Picture"
        :type="isSatellite ? \'warning\' : \'default\'"
        title="2D/卫星底图切换"
        @click="toggleSatellite"
      />
      <el-button class="tool-btn" circle :icon="Refresh" title="刷新数据" @click="refreshAll" />
    </div>

    <!-- 7. 一长一警两员队伍名录弹窗 -->
    <el-dialog
      v-model="teamDialogVisible"
      title="周口市网格化基层治理队伍名录（一长一警两员）"
      width="920px"
      top="8vh"
      class="team-dialog"
      append-to-body
    >
      <div class="team-filter-bar">
        <el-input
          v-model="teamKeyword"
          placeholder="搜索姓名或联系电话"
          size="small"
          clearable
          style="width: 240px;"
          @keyup.enter="fetchTeamList"
        />
        <el-select v-model="teamRoleFilter" placeholder="网格身份" clearable size="small" style="width: 140px;">
          <el-option label="全部身份" value="" />
          <el-option label="网格长" value="网格长" />
          <el-option label="社区民警" value="社区民警" />
          <el-option label="专职网格员" value="专职网格员" />
          <el-option label="兼职网格员" value="兼职网格员" />
        </el-select>
        <el-button type="primary" size="small" @click="fetchTeamList">查询</el-button>
      </div>

      <el-table :data="teamList" border stripe size="small" style="width: 100%; margin-top: 12px;">
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="role_type" label="网格身份" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="getTeamRoleTag(row.role_type)">{{ row.role_type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="duty" label="单位职务" min-width="180" />
        <el-table-column prop="district" label="所属区县" width="100" />
        <el-table-column prop="street" label="所属镇街" width="120" />
        <el-table-column prop="grid_code" label="网格编码" width="120" />
      </el-table>
    </el-dialog>

    <!-- 8. 网格员档案详情抽屉 -->
    <el-drawer
      v-model="staffDrawerVisible"
      title="网格监管人员信息档案"
      size="440px"
      direction="rtl"
      destroy-on-close
    >
      <div v-if="currentStaff" class="staff-drawer-body">
        <div class="drawer-header-card">
          <el-avatar :size="56" :src="currentStaff.avatar || defaultAvatar" />
          <div class="dh-info">
            <div class="dh-name">{{ currentStaff.name }}</div>
            <div class="dh-tags">
              <el-tag size="small" :type="getStatusTagType(currentStaff.status)" effect="dark">
                {{ getStatusText(currentStaff.status) }}
              </el-tag>
              <el-tag size="small" type="danger" effect="plain">{{ currentStaff.category }}</el-tag>
            </div>
          </div>
        </div>

        <el-tabs v-model="staffTabActive" class="drawer-tabs">
          <el-tab-pane label="基本档案" name="base">
            <el-descriptions :column="1" border size="small" class="detail-desc">
              <el-descriptions-item label="联系电话">{{ currentStaff.phone }}</el-descriptions-item>
              <el-descriptions-item label="所属区县">{{ currentStaff.district }}</el-descriptions-item>
              <el-descriptions-item label="所属街道">{{ currentStaff.street }}</el-descriptions-item>
              <el-descriptions-item label="所属社区">{{ currentStaff.community }}</el-descriptions-item>
              <el-descriptions-item label="网格编号">{{ currentStaff.grid_code }}</el-descriptions-item>
              <el-descriptions-item label="最新定位">{{ currentStaff.longitude }}, {{ currentStaff.latitude }}</el-descriptions-item>
              <el-descriptions-item label="上报地址">{{ currentStaff.last_report_address }}</el-descriptions-item>
              <el-descriptions-item label="上报时间">{{ currentStaff.last_report_time }}</el-descriptions-item>
              <el-descriptions-item label="档案备注">{{ currentStaff.remark || \'-\' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <el-tab-pane label="工作日志与轨迹" name="work">
            <div class="work-metrics-grid">
              <div class="wmetric-card">
                <div class="wval">14次</div>
                <div class="wlbl">今日登录</div>
              </div>
              <div class="wmetric-card">
                <div class="wval">3件</div>
                <div class="wlbl">事件上报</div>
              </div>
              <div class="wmetric-card">
                <div class="wval">5.8h</div>
                <div class="wlbl">在线时长</div>
              </div>
              <div class="wmetric-card">
                <div class="wval">4.2km</div>
                <div class="wlbl">巡查里程</div>
              </div>
            </div>
            <div class="track-log-tip">
              <el-alert title="网格员巡检轨迹已与高德卫星定位实时同步" type="info" :closable="false" show-icon />
            </div>
          </el-tab-pane>
        </el-tabs>

        <div class="drawer-actions-bar">
          <el-button type="primary" :icon="Location" @click="focusOnMarker(currentStaff.longitude, currentStaff.latitude)">
            地图精准居中
          </el-button>
          <el-button @click="staffDrawerVisible = false">关闭</el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 9. 事件右侧详情悬浮卡片 -->
    <div v-if="currentEvent && eventCardVisible" class="event-floating-detail-card">
      <div class="ef-header">
        <span class="ef-title text-ellipsis">{{ currentEvent.title }}</span>
        <el-icon class="ef-close" @click="eventCardVisible = false"><Close /></el-icon>
      </div>
      <div class="ef-body">
        <div class="ef-status-row">
          <el-tag size="small" :type="getEventStatusTag(currentEvent.status)">{{ currentEvent.status }}</el-tag>
          <el-tag size="small" type="danger" effect="plain">{{ currentEvent.level }}</el-tag>
          <span class="ef-time">{{ currentEvent.report_time }}</span>
        </div>
        <div class="ef-row"><span class="k">事件编号：</span><span class="v">{{ currentEvent.event_no }}</span></div>
        <div class="ef-row"><span class="k">事件类型：</span><span class="v">{{ currentEvent.event_type }}</span></div>
        <div class="ef-row"><span class="k">上报人员：</span><span class="v">{{ currentEvent.reporter }}</span></div>
        <div class="ef-row"><span class="k">事发地址：</span><span class="v">{{ currentEvent.address }}</span></div>
        <div class="ef-desc"><span class="k">详情描述：</span>{{ currentEvent.description }}</div>
      </div>
      <div class="ef-footer">
        <el-button size="small" type="primary" @click="focusOnMarker(currentEvent.longitude, currentEvent.latitude)">
          定位事发地
        </el-button>
        <el-button size="small" @click="eventCardVisible = false">关闭卡片</el-button>
      </div>
    </div>
  </div>
</template>

<script setup name="GisSurveyStaffMap">
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from \'vue\'
import { ElMessage } from \'element-plus\'
import {
  Search,
  Location,
  User,
  WarningFilled,
  OfficeBuilding,
  Shop,
  House,
  Key,
  Avatar,
  CircleCheckFilled,
  UserFilled,
  Phone,
  Plus,
  Minus,
  Aim,
  Grid,
  Picture,
  Refresh,
  DArrowRight,
  DArrowLeft,
  Close
} from \'@element-plus/icons-vue\'
import request from \'@/utils/request\'
import { fetchMapConfig, loadMapSdk } from \'@/utils/mapConfig\'
const zkGeoData = {"county": [{"name": "城乡一体化示范区", "center": [114.762909902363, 33.6316704272278], "path": [[114.70945, 33.7112], [114.72685, 33.70886], [114.73763, 33.69789], [114.74653, 33.68445], [114.75272, 33.67495], [114.756, 33.66351], [114.76954, 33.6687], [114.77655, 33.67984], [114.78196, 33.68776], [114.7877, 33.69073], [114.79837, 33.68891], [114.80827, 33.68136], [114.81714, 33.67166], [114.8205, 33.66211], [114.81751, 33.65261], [114.82295, 33.63628], [114.83082, 33.62903], [114.84047, 33.6274], [114.84732, 33.62452], [114.85032, 33.61229], [114.84102, 33.60889], [114.83261, 33.60118], [114.82829, 33.58982], [114.8191, 33.58323], [114.8081, 33.58863], [114.8072, 33.57834], [114.78567, 33.57188], [114.75401, 33.58555], [114.71915, 33.59256], [114.6939, 33.61694], [114.66727, 33.62376], [114.67115, 33.64218], [114.69276, 33.65096], [114.70358, 33.65193], [114.71588, 33.66072], [114.72984, 33.6671], [114.73652, 33.67667], [114.7269, 33.69223], [114.71094, 33.68935], [114.7093, 33.70561], [114.70052, 33.71208], [114.70945, 33.7112]]}, {"name": "川汇区", "center": [114.648057737457, 33.6537478667148], "path": [[114.65074, 33.71645], [114.66081, 33.7017], [114.68049, 33.70763], [114.70003, 33.71223], [114.71098, 33.70441], [114.72124, 33.69456], [114.73471, 33.67867], [114.72758, 33.66742], [114.71299, 33.65328], [114.69525, 33.65169], [114.669, 33.64167], [114.67816, 33.62512], [114.68077, 33.61196], [114.66765, 33.60917], [114.64441, 33.60417], [114.61513, 33.59494], [114.6038, 33.58945], [114.59528, 33.58031], [114.58935, 33.58188], [114.58208, 33.58673], [114.57659, 33.59115], [114.58227, 33.59738], [114.58766, 33.60235], [114.58117, 33.60623], [114.58163, 33.62328], [114.60479, 33.63632], [114.58971, 33.65318], [114.59743, 33.66079], [114.5921, 33.66625], [114.58903, 33.67086], [114.58739, 33.67498], [114.58437, 33.68228], [114.58549, 33.69313], [114.59548, 33.69163], [114.60625, 33.68183], [114.61633, 33.68594], [114.63157, 33.68396], [114.63228, 33.69703], [114.64604, 33.69777], [114.64486, 33.70607], [114.64421, 33.71597], [114.65074, 33.71645]]}, {"name": "郸城县", "center": [115.289042037379, 33.6370590672152], "path": [[115.10321, 33.80734], [115.15703, 33.7912], [115.20157, 33.80588], [115.25727, 33.78594], [115.30709, 33.78567], [115.35385, 33.77558], [115.44203, 33.76197], [115.52034, 33.73079], [115.59075, 33.7256], [115.59283, 33.69865], [115.59571, 33.66952], [115.62365, 33.61699], [115.61274, 33.57818], [115.58781, 33.57944], [115.54706, 33.56548], [115.5032, 33.55867], [115.47639, 33.56129], [115.45526, 33.57149], [115.4073, 33.54476], [115.39991, 33.52066], [115.37085, 33.51737], [115.3437, 33.50422], [115.34274, 33.48634], [115.34247, 33.46935], [115.33639, 33.44615], [115.31136, 33.45205], [115.302, 33.42614], [115.23575, 33.44271], [115.19307, 33.46338], [115.16274, 33.50561], [115.1169, 33.52092], [115.07199, 33.52812], [115.05176, 33.57418], [115.03729, 33.61111], [115.01391, 33.64213], [115.01409, 33.67637], [115.02618, 33.70767], [115.04234, 33.74029], [115.06472, 33.75953], [115.07223, 33.78786], [115.09623, 33.8113], [115.10321, 33.80734]]}, {"name": "扶沟县", "center": [114.426255856874, 34.096511990924], "path": [[114.42754, 34.33773], [114.45377, 34.32748], [114.49352, 34.31144], [114.52041, 34.30473], [114.5495, 34.28789], [114.59017, 34.27411], [114.59984, 34.24119], [114.60634, 34.2047], [114.5981, 34.17862], [114.56052, 34.1703], [114.53424, 34.13976], [114.53855, 34.09776], [114.56289, 34.07777], [114.597, 34.04793], [114.58111, 34.02316], [114.58026, 33.98351], [114.59992, 33.96101], [114.55943, 33.95137], [114.53195, 33.95199], [114.5053, 33.93923], [114.48294, 33.9265], [114.48061, 33.89022], [114.44169, 33.88776], [114.41167, 33.87978], [114.37003, 33.86678], [114.3268, 33.85893], [114.31024, 33.8829], [114.29314, 33.95003], [114.3052, 33.99374], [114.2822, 34.0376], [114.25736, 34.07585], [114.2663, 34.10644], [114.27668, 34.1505], [114.27117, 34.19255], [114.26757, 34.2435], [114.28628, 34.27155], [114.33997, 34.25342], [114.38814, 34.24672], [114.43297, 34.27685], [114.41282, 34.3093], [114.4243, 34.33751], [114.42754, 34.33773]]}, {"name": "淮阳区", "center": [114.904094698436, 33.7143912921711], "path": [[115.03547, 33.92942], [115.07281, 33.91152], [115.06476, 33.87563], [115.07761, 33.8245], [115.0738, 33.78976], [115.06706, 33.76072], [115.04129, 33.74424], [115.03013, 33.71201], [115.01914, 33.68364], [115.01289, 33.65696], [115.03138, 33.62078], [115.05943, 33.59607], [115.05318, 33.54304], [115.05922, 33.50886], [115.06003, 33.47933], [115.03341, 33.44932], [114.98736, 33.41671], [114.89898, 33.45576], [114.86281, 33.5151], [114.80553, 33.57932], [114.83155, 33.59696], [114.84394, 33.62557], [114.81762, 33.65218], [114.80351, 33.68636], [114.77745, 33.6775], [114.74653, 33.68445], [114.69598, 33.71215], [114.65121, 33.71394], [114.64148, 33.75674], [114.70332, 33.76127], [114.7156, 33.81416], [114.70452, 33.87016], [114.7261, 33.91425], [114.7832, 33.9042], [114.82528, 33.90789], [114.85986, 33.91404], [114.8839, 33.9112], [114.93479, 33.91443], [114.96704, 33.90086], [115.00324, 33.91791], [115.03359, 33.92988], [115.03547, 33.92942]]}, {"name": "鹿邑县", "center": [115.372679859537, 33.8894298000342], "path": [[115.59524, 34.08542], [115.64, 34.07232], [115.64238, 34.04851], [115.61978, 34.03126], [115.60345, 34.01013], [115.57906, 33.99684], [115.57224, 33.96387], [115.55797, 33.93182], [115.54727, 33.90152], [115.55666, 33.87306], [115.61822, 33.88022], [115.63243, 33.84903], [115.61301, 33.81689], [115.59165, 33.78384], [115.56716, 33.76505], [115.59357, 33.73131], [115.53595, 33.7314], [115.45328, 33.75614], [115.36302, 33.77277], [115.31404, 33.7802], [115.27736, 33.78453], [115.22499, 33.80057], [115.18023, 33.7939], [115.13152, 33.79142], [115.07707, 33.83819], [115.06671, 33.87928], [115.06808, 33.91293], [115.06578, 33.93601], [115.10197, 33.95508], [115.15065, 33.94586], [115.20296, 33.97081], [115.22929, 33.98561], [115.24257, 34.01778], [115.28693, 34.01243], [115.32246, 34.00784], [115.38392, 34.00123], [115.45071, 33.99385], [115.49886, 34.01771], [115.53444, 34.03127], [115.53693, 34.08407], [115.59457, 34.08711], [115.59524, 34.08542]]}, {"name": "商水县", "center": [114.537254474155, 33.5150108362242], "path": [[114.27915, 33.73632], [114.37346, 33.6924], [114.4648, 33.6585], [114.55852, 33.61359], [114.58335, 33.58437], [114.62016, 33.58775], [114.66302, 33.56375], [114.68945, 33.56934], [114.71112, 33.54982], [114.75413, 33.54998], [114.75936, 33.52728], [114.7857, 33.50498], [114.80342, 33.54969], [114.8589, 33.53131], [114.84065, 33.48645], [114.81035, 33.46026], [114.79008, 33.43487], [114.78872, 33.402], [114.78817, 33.36503], [114.75711, 33.32357], [114.72768, 33.29954], [114.67948, 33.29969], [114.66465, 33.32784], [114.611, 33.3512], [114.57518, 33.37898], [114.55693, 33.42521], [114.48172, 33.42005], [114.45743, 33.43838], [114.43159, 33.4629], [114.39968, 33.46206], [114.36244, 33.44993], [114.3431, 33.45196], [114.32494, 33.47177], [114.30236, 33.48433], [114.27871, 33.4822], [114.2801, 33.52018], [114.28478, 33.56125], [114.26621, 33.60094], [114.25469, 33.63926], [114.26366, 33.68313], [114.26858, 33.74487], [114.27915, 33.73632]]}, {"name": "沈丘县", "center": [115.164403193281, 33.2912557313003], "path": [[115.0601, 33.52889], [115.11479, 33.52287], [115.16927, 33.49797], [115.20105, 33.44689], [115.27195, 33.4351], [115.32253, 33.40763], [115.30925, 33.37941], [115.33655, 33.3681], [115.3425, 33.33992], [115.35553, 33.32201], [115.34438, 33.30291], [115.33085, 33.2846], [115.32306, 33.24607], [115.31812, 33.2119], [115.2903, 33.18424], [115.29275, 33.16217], [115.28692, 33.14373], [115.27893, 33.13971], [115.26725, 33.14118], [115.25276, 33.13687], [115.23039, 33.12809], [115.19199, 33.12189], [115.16409, 33.10374], [115.15839, 33.0906], [115.13105, 33.08267], [115.09066, 33.08348], [115.05981, 33.08575], [115.03519, 33.08727], [115.00111, 33.10063], [114.98466, 33.11915], [114.96861, 33.14664], [115.00116, 33.18245], [115.04929, 33.16719], [115.05122, 33.19535], [115.05792, 33.23154], [115.04961, 33.31503], [115.06552, 33.34846], [115.04269, 33.38827], [115.04008, 33.45289], [115.05882, 33.49263], [115.05996, 33.53195], [115.0601, 33.52889]]}, {"name": "太康县", "center": [114.842617585862, 34.0922846681262], "path": [[114.82847, 34.28937], [114.88019, 34.26686], [114.9139, 34.28187], [114.95171, 34.26493], [114.98016, 34.25739], [115.00954, 34.2511], [115.04957, 34.2285], [115.10025, 34.20753], [115.12391, 34.17421], [115.11272, 34.12501], [115.11467, 34.06936], [115.10257, 34.02319], [115.06473, 33.99317], [115.05078, 33.95597], [115.06581, 33.93637], [115.04027, 33.92983], [115.0026, 33.92195], [114.97119, 33.89916], [114.94217, 33.91255], [114.89401, 33.91125], [114.86517, 33.91074], [114.83904, 33.90599], [114.78482, 33.89651], [114.73335, 33.91376], [114.68877, 33.94228], [114.66093, 33.96513], [114.60895, 33.96967], [114.57258, 34.00326], [114.59306, 34.0563], [114.54257, 34.0671], [114.53611, 34.12396], [114.54893, 34.17391], [114.58945, 34.17656], [114.60697, 34.20224], [114.60026, 34.24266], [114.64112, 34.25062], [114.69101, 34.24627], [114.7087, 34.22694], [114.75289, 34.23709], [114.78827, 34.2617], [114.82531, 34.28569], [114.82847, 34.28937]]}, {"name": "西华县", "center": [114.464797743952, 33.7891809657902], "path": [[114.62532, 33.98381], [114.67821, 33.96378], [114.68799, 33.93755], [114.71228, 33.90998], [114.70194, 33.87469], [114.71339, 33.83778], [114.71042, 33.80323], [114.70129, 33.76089], [114.66256, 33.76077], [114.64475, 33.72798], [114.63734, 33.70004], [114.5996, 33.68849], [114.58703, 33.67085], [114.60482, 33.63626], [114.53066, 33.61176], [114.45703, 33.66552], [114.37962, 33.67571], [114.31654, 33.71618], [114.25746, 33.73595], [114.18037, 33.68353], [114.1197, 33.65452], [114.09188, 33.69448], [114.10186, 33.73846], [114.11281, 33.76505], [114.13082, 33.79117], [114.15735, 33.80036], [114.18218, 33.80223], [114.20709, 33.8053], [114.2652, 33.77392], [114.30526, 33.78979], [114.31526, 33.83446], [114.32279, 33.86418], [114.35652, 33.86283], [114.40742, 33.8788], [114.44351, 33.88781], [114.48217, 33.89629], [114.48075, 33.937], [114.5067, 33.94892], [114.55225, 33.95591], [114.5836, 33.95798], [114.62144, 33.98504], [114.62532, 33.98381]]}, {"name": "项城市", "center": [114.880174330917, 33.2722347363053], "path": [[114.85922, 33.51122], [114.89786, 33.45677], [114.95958, 33.44326], [115.02891, 33.4036], [115.06345, 33.37092], [115.0452, 33.34122], [115.05826, 33.31296], [115.05788, 33.25502], [115.05609, 33.22023], [115.05102, 33.20137], [115.05616, 33.17318], [115.02509, 33.17102], [115.0003, 33.18216], [114.97495, 33.15505], [114.95909, 33.14548], [114.92723, 33.15497], [114.90322, 33.13849], [114.90003, 33.12035], [114.89183, 33.08478], [114.85665, 33.07966], [114.84605, 33.05206], [114.81194, 33.06185], [114.78429, 33.07133], [114.76583, 33.089], [114.73838, 33.10815], [114.71637, 33.13773], [114.69163, 33.17332], [114.68577, 33.189], [114.70692, 33.21396], [114.71952, 33.23695], [114.72484, 33.26621], [114.71513, 33.29713], [114.7456, 33.30281], [114.76835, 33.33408], [114.78815, 33.36516], [114.78832, 33.39668], [114.78204, 33.41702], [114.7955, 33.44435], [114.81108, 33.46014], [114.83297, 33.47643], [114.85401, 33.51121], [114.85922, 33.51122]]}, {"name": "经济开发区", "center": [114.726678013531, 33.5686801161591], "path": [[114.6897, 33.61823], [114.72192, 33.59068], [114.76378, 33.57739], [114.802, 33.57546], [114.82334, 33.55892], [114.81939, 33.55021], [114.80358, 33.54859], [114.7989, 33.53707], [114.79837, 33.52135], [114.78892, 33.50755], [114.7794, 33.50527], [114.77296, 33.50972], [114.76382, 33.51431], [114.7589, 33.52588], [114.76003, 33.53047], [114.75599, 33.53732], [114.76097, 33.54327], [114.75289, 33.55051], [114.74074, 33.54782], [114.72982, 33.55123], [114.72105, 33.5516], [114.70953, 33.55119], [114.70646, 33.55774], [114.69878, 33.56116], [114.69257, 33.56574], [114.68796, 33.57272], [114.67824, 33.57781], [114.6697, 33.56868], [114.66671, 33.5772], [114.66025, 33.57429], [114.65934, 33.56554], [114.64741, 33.57353], [114.63796, 33.57443], [114.62802, 33.58119], [114.6227, 33.58692], [114.61476, 33.59041], [114.62692, 33.59566], [114.65599, 33.60572], [114.67484, 33.60451], [114.68068, 33.61535], [114.6897, 33.61823]]}], "town": [{"name": "搬口街道", "center": [114.731188227254, 33.6564655420243], "path": [[114.70945, 33.7112], [114.72311, 33.70878], [114.73002, 33.6986], [114.74039, 33.69296], [114.74971, 33.68303], [114.75266, 33.67468], [114.75394, 33.66588], [114.76501, 33.65859], [114.76384, 33.64658], [114.75333, 33.64248], [114.74399, 33.63729], [114.74312, 33.62887], [114.73316, 33.62492], [114.73825, 33.61436], [114.74164, 33.60661], [114.7328, 33.6059], [114.72242, 33.61217], [114.71806, 33.6191], [114.71347, 33.62506], [114.70529, 33.63838], [114.69972, 33.64476], [114.70358, 33.65193], [114.71479, 33.65761], [114.72503, 33.66786], [114.73857, 33.67], [114.73239, 33.67856], [114.72685, 33.69329], [114.71595, 33.6907], [114.71094, 33.70123], [114.70646, 33.70814], [114.70414, 33.71237], [114.70945, 33.7112]]}, {"name": "文昌街道", "center": [114.699020850929, 33.6232003773901], "path": [[114.69651, 33.64774], [114.69984, 33.6427], [114.69972, 33.63997], [114.70478, 33.63826], [114.70613, 33.6322], [114.71148, 33.62794], [114.71576, 33.62278], [114.7208, 33.6194], [114.71571, 33.61942], [114.72198, 33.61847], [114.72175, 33.61347], [114.72218, 33.6101], [114.72963, 33.60706], [114.73138, 33.60147], [114.7309, 33.59594], [114.73055, 33.59167], [114.7293, 33.58936], [114.72402, 33.58945], [114.71489, 33.59822], [114.7073, 33.6074], [114.69835, 33.61478], [114.68758, 33.6188], [114.6792, 33.62485], [114.66956, 33.62454], [114.6644, 33.62587], [114.66593, 33.63357], [114.669, 33.64167], [114.67898, 33.64432], [114.6888, 33.64806], [114.69218, 33.65092], [114.69583, 33.65101], [114.69651, 33.64774]]}, {"name": "许湾乡", "center": [114.787475559119, 33.6237805836986], "path": [[114.78496, 33.69322], [114.79156, 33.69095], [114.80492, 33.68686], [114.81194, 33.67487], [114.8205, 33.66743], [114.8162, 33.65718], [114.82057, 33.64242], [114.82958, 33.63092], [114.83614, 33.62526], [114.84375, 33.62655], [114.85064, 33.61854], [114.84648, 33.61107], [114.83545, 33.60326], [114.8288, 33.59211], [114.82116, 33.58381], [114.81178, 33.58859], [114.80628, 33.58012], [114.79212, 33.57514], [114.75941, 33.58024], [114.72821, 33.58856], [114.73102, 33.59724], [114.74027, 33.60316], [114.73833, 33.61379], [114.73289, 33.62593], [114.74663, 33.63127], [114.74972, 33.64234], [114.76431, 33.64475], [114.76382, 33.66127], [114.77324, 33.67016], [114.7797, 33.68187], [114.78433, 33.69422], [114.78496, 33.69322]]}, {"name": "陈州街回族街道", "center": [114.644391314055, 33.61518739474], "path": [[114.64586, 33.62728], [114.64914, 33.62731], [114.64919, 33.62529], [114.64924, 33.62385], [114.6493, 33.62153], [114.64933, 33.61952], [114.64958, 33.61733], [114.64985, 33.61478], [114.65008, 33.61269], [114.65029, 33.61068], [114.65061, 33.60785], [114.65087, 33.60553], [114.6505, 33.60439], [114.6479, 33.60431], [114.64465, 33.60418], [114.64249, 33.60409], [114.64065, 33.60406], [114.63711, 33.60396], [114.63567, 33.60391], [114.63688, 33.60603], [114.63797, 33.60792], [114.63902, 33.60974], [114.64033, 33.61201], [114.64093, 33.61323], [114.64089, 33.61406], [114.64049, 33.61578], [114.63997, 33.61811], [114.63953, 33.62097], [114.63922, 33.6235], [114.63899, 33.62532], [114.63874, 33.62734], [114.63943, 33.62832], [114.64234, 33.62772], [114.64586, 33.62728]]}, {"name": "城北街道", "center": [114.655493628437, 33.6794579191888], "path": [[114.65074, 33.71645], [114.65767, 33.70875], [114.66107, 33.70145], [114.67096, 33.70477], [114.6837, 33.70799], [114.69161, 33.7085], [114.69075, 33.69975], [114.69535, 33.6887], [114.68676, 33.68294], [114.68357, 33.67423], [114.68867, 33.66162], [114.6831, 33.65368], [114.66505, 33.65296], [114.65037, 33.65352], [114.6376, 33.65414], [114.63258, 33.65228], [114.62277, 33.65534], [114.61962, 33.66406], [114.61561, 33.67267], [114.60949, 33.68043], [114.61444, 33.68604], [114.61871, 33.68521], [114.62626, 33.68377], [114.63221, 33.68971], [114.63188, 33.69644], [114.63707, 33.70003], [114.64617, 33.69777], [114.64862, 33.70076], [114.6436, 33.70638], [114.64118, 33.70967], [114.64769, 33.71664], [114.65074, 33.71645]]}, {"name": "城南街道", "center": [114.59847293971, 33.6052921584565], "path": [[114.5991, 33.61978], [114.59674, 33.61088], [114.60523, 33.61167], [114.61319, 33.61107], [114.62704, 33.60788], [114.62344, 33.59487], [114.61213, 33.59324], [114.60829, 33.59211], [114.60305, 33.58899], [114.5988, 33.58557], [114.59539, 33.58044], [114.59083, 33.57861], [114.58964, 33.58121], [114.58697, 33.583], [114.58333, 33.58427], [114.58206, 33.58753], [114.57919, 33.58787], [114.57719, 33.59112], [114.57578, 33.59325], [114.57956, 33.59717], [114.58232, 33.59917], [114.58667, 33.60156], [114.58792, 33.60398], [114.58704, 33.60524], [114.58119, 33.60607], [114.57845, 33.60879], [114.57808, 33.62099], [114.58831, 33.62713], [114.60033, 33.6318], [114.61009, 33.62699], [114.6037, 33.62257], [114.5991, 33.61978]]}, {"name": "荷花街道", "center": [114.621491955764, 33.617109100977], "path": [[114.63893, 33.62582], [114.63939, 33.62203], [114.64021, 33.61698], [114.64094, 33.61366], [114.64003, 33.61149], [114.63797, 33.60792], [114.63585, 33.60424], [114.63015, 33.60375], [114.62702, 33.60547], [114.62708, 33.61151], [114.62372, 33.61197], [114.61778, 33.61141], [114.61181, 33.61096], [114.61014, 33.61157], [114.60722, 33.61212], [114.60525, 33.61168], [114.60444, 33.61023], [114.60138, 33.61086], [114.5989, 33.61087], [114.59605, 33.61172], [114.59696, 33.61638], [114.59776, 33.61968], [114.59993, 33.62024], [114.60337, 33.62217], [114.60708, 33.62389], [114.61066, 33.62516], [114.61137, 33.62586], [114.61636, 33.62633], [114.62248, 33.62593], [114.6269, 33.62589], [114.632, 33.62708], [114.63753, 33.62854], [114.63878, 33.62694], [114.63893, 33.62582]]}, {"name": "华耀城街道", "center": [114.706353016042, 33.6782147408993], "path": [[114.69859, 33.71229], [114.70227, 33.70886], [114.70865, 33.70665], [114.71098, 33.70441], [114.7112, 33.6925], [114.71595, 33.69072], [114.72246, 33.69468], [114.72703, 33.68985], [114.73013, 33.68267], [114.73616, 33.67706], [114.73882, 33.67204], [114.73232, 33.66713], [114.72556, 33.66789], [114.71553, 33.66681], [114.71485, 33.65692], [114.70713, 33.65271], [114.70139, 33.65112], [114.69627, 33.65059], [114.69268, 33.6526], [114.69141, 33.65518], [114.68705, 33.65285], [114.68525, 33.6606], [114.68862, 33.66328], [114.68707, 33.67143], [114.68522, 33.67921], [114.68825, 33.68333], [114.69576, 33.68529], [114.69064, 33.69316], [114.69069, 33.70024], [114.69114, 33.70588], [114.69302, 33.71207], [114.69859, 33.71229]]}, {"name": "金海路街道", "center": [114.608602607616, 33.657292430875], "path": [[114.58946, 33.69414], [114.59359, 33.69278], [114.59757, 33.69084], [114.601, 33.68524], [114.60784, 33.67996], [114.61617, 33.6727], [114.61722, 33.66589], [114.62063, 33.65573], [114.62337, 33.64886], [114.62809, 33.6419], [114.63534, 33.63166], [114.62287, 33.62591], [114.60731, 33.6308], [114.60386, 33.64575], [114.59708, 33.65455], [114.59031, 33.65428], [114.59494, 33.65807], [114.59703, 33.66077], [114.59959, 33.66473], [114.59453, 33.66684], [114.59051, 33.66708], [114.59277, 33.66918], [114.58879, 33.67086], [114.58651, 33.67225], [114.58733, 33.6743], [114.58854, 33.67721], [114.59019, 33.67969], [114.5837, 33.68242], [114.58513, 33.6869], [114.58551, 33.69271], [114.58846, 33.69427], [114.58946, 33.69414]]}, {"name": "七一街道", "center": [114.664646342154, 33.6156833309294], "path": [[114.66581, 33.62374], [114.67132, 33.62532], [114.67719, 33.62526], [114.67808, 33.62321], [114.6762, 33.62012], [114.68008, 33.61773], [114.68139, 33.61749], [114.68077, 33.61564], [114.68164, 33.61442], [114.68099, 33.61271], [114.68283, 33.61129], [114.68221, 33.6077], [114.67907, 33.60562], [114.67793, 33.60484], [114.67589, 33.60394], [114.67364, 33.6053], [114.67063, 33.60816], [114.66866, 33.60724], [114.66703, 33.60742], [114.66494, 33.60681], [114.66336, 33.60615], [114.6595, 33.60584], [114.6516, 33.60556], [114.65033, 33.61028], [114.64986, 33.61458], [114.64936, 33.61937], [114.64925, 33.62333], [114.64915, 33.62686], [114.65419, 33.62739], [114.65898, 33.62633], [114.66371, 33.62423], [114.66581, 33.62374]]}, {"name": "人和街道", "center": [114.650848746524, 33.6330187123492], "path": [[114.66539, 33.6398], [114.66566, 33.63668], [114.66594, 33.63348], [114.66611, 33.63092], [114.66544, 33.62838], [114.6644, 33.62587], [114.66401, 33.62494], [114.66193, 33.62489], [114.65932, 33.62617], [114.65684, 33.62705], [114.65406, 33.62739], [114.65061, 33.62739], [114.64717, 33.62725], [114.64273, 33.62765], [114.63943, 33.62832], [114.63688, 33.62852], [114.63534, 33.63018], [114.63508, 33.63246], [114.63363, 33.63375], [114.63201, 33.63525], [114.63046, 33.63813], [114.63102, 33.63832], [114.63365, 33.63827], [114.63709, 33.63819], [114.63905, 33.63815], [114.64322, 33.63804], [114.64576, 33.63797], [114.6486, 33.63789], [114.65048, 33.63783], [114.65309, 33.63824], [114.65626, 33.63885], [114.65969, 33.63956], [114.66193, 33.64005], [114.6653, 33.64079], [114.66539, 33.6398]]}, {"name": "小桥街道", "center": [114.65341995993, 33.6469519751004], "path": [[114.6936, 33.65557], [114.69271, 33.65243], [114.69007, 33.64967], [114.68582, 33.64694], [114.67809, 33.64398], [114.67024, 33.64197], [114.66134, 33.63991], [114.65433, 33.63848], [114.64733, 33.63792], [114.63979, 33.63813], [114.63259, 33.63829], [114.62807, 33.64194], [114.62509, 33.64546], [114.62337, 33.64897], [114.62234, 33.65156], [114.62191, 33.65511], [114.62489, 33.65472], [114.62774, 33.65333], [114.63127, 33.65212], [114.63246, 33.65402], [114.63553, 33.6548], [114.63773, 33.65361], [114.64297, 33.65305], [114.64903, 33.65328], [114.65319, 33.65354], [114.65974, 33.65298], [114.66599, 33.65295], [114.67338, 33.65292], [114.68182, 33.65288], [114.68887, 33.65288], [114.69103, 33.65449], [114.6936, 33.65557]]}, {"name": "巴集乡", "center": [115.097100662391, 33.6136137166533], "path": [[115.09421, 33.65846], [115.10813, 33.65004], [115.12464, 33.63941], [115.12849, 33.63122], [115.14131, 33.62727], [115.14759, 33.61614], [115.15344, 33.60909], [115.15582, 33.59852], [115.15515, 33.59299], [115.15527, 33.58786], [115.14447, 33.58746], [115.13894, 33.58498], [115.13365, 33.57788], [115.12619, 33.56993], [115.11386, 33.57276], [115.09537, 33.57859], [115.08433, 33.58001], [115.07121, 33.5926], [115.05519, 33.59934], [115.04533, 33.61061], [115.03955, 33.61572], [115.03543, 33.62184], [115.02376, 33.61998], [115.02976, 33.62867], [115.03895, 33.63914], [115.05003, 33.63845], [115.06209, 33.6385], [115.07119, 33.6341], [115.0781, 33.64259], [115.0842, 33.65096], [115.09254, 33.65688], [115.09421, 33.65846]]}, {"name": "白马镇", "center": [115.540632398388, 33.6015076391897], "path": [[115.60311, 33.64731], [115.61943, 33.62772], [115.6332, 33.59803], [115.62848, 33.58593], [115.61234, 33.57633], [115.6052, 33.58218], [115.59512, 33.57987], [115.58003, 33.57903], [115.55893, 33.57803], [115.54716, 33.56533], [115.52742, 33.56921], [115.51464, 33.56159], [115.49919, 33.55935], [115.49469, 33.5679], [115.47811, 33.55977], [115.46778, 33.55901], [115.45986, 33.56377], [115.44833, 33.58488], [115.43802, 33.615], [115.45308, 33.61483], [115.46432, 33.60921], [115.48258, 33.60862], [115.49175, 33.60722], [115.49694, 33.61478], [115.50866, 33.62036], [115.5313, 33.63311], [115.54019, 33.64123], [115.55713, 33.64397], [115.5635, 33.64493], [115.57408, 33.64801], [115.59797, 33.64831], [115.60311, 33.64731]]}, {"name": "城郊乡", "center": [115.219864778038, 33.6579622208353], "path": [[115.24499, 33.62742], [115.24387, 33.62096], [115.24116, 33.62173], [115.23776, 33.61904], [115.23559, 33.61425], [115.23576, 33.61119], [115.23479, 33.60533], [115.23604, 33.60336], [115.23156, 33.59759], [115.22962, 33.5975], [115.22451, 33.59452], [115.21742, 33.5931], [115.21094, 33.59478], [115.20676, 33.59972], [115.19914, 33.59953], [115.19177, 33.60254], [115.18984, 33.60305], [115.18659, 33.60614], [115.18461, 33.60672], [115.18268, 33.61186], [115.17904, 33.61415], [115.1823, 33.62083], [115.18713, 33.6239], [115.19158, 33.62487], [115.20001, 33.62386], [115.20879, 33.62273], [115.21634, 33.61951], [115.22126, 33.619], [115.22683, 33.62237], [115.23202, 33.62782], [115.239, 33.63316], [115.24499, 33.62742]]}, {"name": "丁村乡", "center": [115.400319183948, 33.6128222041404], "path": [[115.36873, 33.68933], [115.397, 33.66888], [115.41134, 33.65559], [115.41804, 33.64107], [115.42582, 33.62543], [115.44296, 33.60565], [115.44845, 33.58472], [115.4512, 33.57113], [115.44242, 33.5643], [115.42034, 33.55917], [115.41955, 33.56352], [115.40845, 33.56071], [115.40233, 33.55693], [115.39891, 33.54935], [115.38719, 33.54525], [115.38251, 33.55717], [115.37896, 33.57002], [115.3868, 33.5734], [115.38705, 33.58153], [115.37675, 33.59022], [115.36873, 33.60331], [115.37531, 33.6141], [115.37604, 33.62315], [115.36813, 33.62446], [115.35482, 33.62893], [115.35462, 33.63861], [115.36264, 33.64377], [115.37062, 33.64647], [115.36433, 33.66033], [115.3656, 33.67446], [115.36707, 33.68932], [115.36873, 33.68933]]}, {"name": "东风乡", "center": [115.198414670487, 33.4924287539221], "path": [[115.17481, 33.53252], [115.19047, 33.52885], [115.19859, 33.52501], [115.20727, 33.51754], [115.21617, 33.52223], [115.22006, 33.51579], [115.23636, 33.51243], [115.23945, 33.49638], [115.22958, 33.48984], [115.22504, 33.48202], [115.22477, 33.46889], [115.2236, 33.46122], [115.23757, 33.45779], [115.2341, 33.4399], [115.22274, 33.44458], [115.21481, 33.44285], [115.20274, 33.44612], [115.19281, 33.45552], [115.18715, 33.4674], [115.18609, 33.47693], [115.16877, 33.47978], [115.17206, 33.4918], [115.16578, 33.50338], [115.15437, 33.50961], [115.15375, 33.51909], [115.14253, 33.51895], [115.14203, 33.53127], [115.14967, 33.53239], [115.1593, 33.53068], [115.16519, 33.53298], [115.17471, 33.53436], [115.17481, 33.53252]]}, {"name": "工业区街道", "center": [115.220914068002, 33.6432381408232], "path": [[115.22965, 33.66747], [115.23419, 33.66774], [115.24041, 33.66494], [115.23986, 33.66102], [115.23898, 33.66025], [115.2352, 33.65438], [115.22998, 33.64882], [115.23173, 33.64427], [115.23694, 33.6408], [115.23953, 33.63742], [115.23853, 33.63322], [115.23379, 33.62779], [115.23045, 33.62656], [115.22756, 33.6223], [115.22489, 33.6226], [115.22033, 33.61983], [115.21839, 33.61918], [115.21422, 33.61977], [115.20931, 33.62263], [115.20244, 33.62512], [115.20246, 33.62956], [115.20544, 33.63416], [115.20453, 33.63924], [115.20362, 33.64225], [115.20706, 33.64575], [115.20764, 33.6535], [115.20807, 33.65807], [115.21237, 33.66103], [115.2176, 33.66454], [115.2215, 33.66587], [115.22749, 33.66535], [115.22965, 33.66747]]}, {"name": "胡集乡", "center": [115.169230647141, 33.709626674896], "path": [[115.17848, 33.76175], [115.18798, 33.7558], [115.19647, 33.74629], [115.209, 33.736], [115.22713, 33.7286], [115.23828, 33.72076], [115.23525, 33.7134], [115.22224, 33.71654], [115.20904, 33.704], [115.2015, 33.69849], [115.19131, 33.69332], [115.19085, 33.68102], [115.17727, 33.67814], [115.17267, 33.66591], [115.16586, 33.65613], [115.14774, 33.66079], [115.13429, 33.66427], [115.12837, 33.67505], [115.13309, 33.68787], [115.12519, 33.6968], [115.11192, 33.69689], [115.1079, 33.70249], [115.11826, 33.70399], [115.1232, 33.71606], [115.1253, 33.72394], [115.13368, 33.72851], [115.14477, 33.7344], [115.1539, 33.7432], [115.16061, 33.74895], [115.17045, 33.75459], [115.17848, 33.76182], [115.17848, 33.76175]]}, {"name": "虎岗乡", "center": [115.301638386975, 33.7293804819169], "path": [[115.34942, 33.77688], [115.36525, 33.77162], [115.38113, 33.7593], [115.37064, 33.75696], [115.36415, 33.74898], [115.35336, 33.73848], [115.35428, 33.7315], [115.34837, 33.7234], [115.34099, 33.7165], [115.34412, 33.71048], [115.33508, 33.69981], [115.31376, 33.69286], [115.29074, 33.68822], [115.27116, 33.68781], [115.2515, 33.68325], [115.24706, 33.68371], [115.24293, 33.6929], [115.23868, 33.70744], [115.23988, 33.71858], [115.23827, 33.72928], [115.24038, 33.74005], [115.24536, 33.75124], [115.25282, 33.74323], [115.27025, 33.74486], [115.27612, 33.75585], [115.29192, 33.7586], [115.29783, 33.76736], [115.31129, 33.77244], [115.32989, 33.76909], [115.33841, 33.77269], [115.34718, 33.77777], [115.34942, 33.77688]]}], "community": [{"name": "搬口村", "center": [114.725768173988, 33.6576050396552], "path": [[114.72758, 33.6673], [114.72984, 33.6671], [114.7323, 33.66589], [114.73484, 33.66496], [114.73682, 33.66292], [114.73774, 33.66118], [114.73781, 33.65904], [114.73793, 33.65706], [114.73697, 33.65534], [114.73561, 33.65328], [114.73385, 33.65217], [114.73164, 33.64896], [114.73094, 33.64772], [114.7269, 33.64654], [114.72508, 33.64601], [114.72153, 33.64603], [114.71956, 33.64655], [114.71827, 33.64975], [114.71608, 33.65355], [114.7153, 33.65654], [114.71521, 33.65869], [114.71591, 33.66021], [114.71566, 33.66449], [114.71632, 33.66745], [114.71861, 33.66757], [114.72079, 33.66767], [114.72556, 33.66789], [114.7276, 33.66763], [114.72758, 33.6673]]}, {"name": "曾楼村", "center": [114.734062382758, 33.6381264872028], "path": [[114.73845, 33.64159], [114.73967, 33.63912], [114.74399, 33.63729], [114.74678, 33.63539], [114.74752, 33.63348], [114.74664, 33.63175], [114.74516, 33.63011], [114.74261, 33.62881], [114.7397, 33.62864], [114.73842, 33.62891], [114.73599, 33.62852], [114.73216, 33.62925], [114.7298, 33.63066], [114.73021, 33.63265], [114.72845, 33.63472], [114.72486, 33.63505], [114.72365, 33.63753], [114.72248, 33.64121], [114.72111, 33.64487], [114.72365, 33.64562], [114.72637, 33.64638], [114.73046, 33.64758], [114.73151, 33.64944], [114.7364, 33.64931], [114.73692, 33.64726], [114.73805, 33.64307], [114.73845, 33.64159]]}, {"name": "贾寨村", "center": [114.747882296126, 33.6743615813668], "path": [[114.75265, 33.67462], [114.7541, 33.67499], [114.75372, 33.6726], [114.75326, 33.6692], [114.75312, 33.66705], [114.7524, 33.6664], [114.74887, 33.66652], [114.74648, 33.6686], [114.74367, 33.66966], [114.7424, 33.6696], [114.74115, 33.67036], [114.73858, 33.6711], [114.73873, 33.67314], [114.73992, 33.67447], [114.74138, 33.67522], [114.74387, 33.67784], [114.7445, 33.67976], [114.74699, 33.68232], [114.74816, 33.68345], [114.75006, 33.68289], [114.75307, 33.68187], [114.75383, 33.68078], [114.7537, 33.68044], [114.753, 33.67771], [114.75295, 33.67585], [114.75265, 33.67463], [114.75265, 33.67462]]}, {"name": "梁寨村", "center": [114.738568999995, 33.6819351830202], "path": [[114.74441, 33.68622], [114.74574, 33.68486], [114.74821, 33.68366], [114.74777, 33.6831], [114.74613, 33.68143], [114.74423, 33.67949], [114.7439, 33.67721], [114.74138, 33.67522], [114.73929, 33.67638], [114.73616, 33.67706], [114.73438, 33.67865], [114.73182, 33.67854], [114.73028, 33.68042], [114.72999, 33.68318], [114.72789, 33.68314], [114.72886, 33.6845], [114.73009, 33.68454], [114.73136, 33.68458], [114.73396, 33.68465], [114.73546, 33.68811], [114.7379, 33.68645], [114.74061, 33.68642], [114.74052, 33.68766], [114.74121, 33.68878], [114.74385, 33.687], [114.74441, 33.68622]]}, {"name": "毛寨村", "center": [114.733098720255, 33.6922306181825], "path": [[114.73002, 33.6986], [114.7317, 33.69842], [114.73531, 33.69797], [114.73763, 33.69789], [114.73959, 33.69803], [114.74008, 33.69747], [114.74033, 33.69333], [114.74211, 33.69065], [114.74385, 33.68759], [114.74275, 33.6878], [114.74086, 33.68842], [114.74057, 33.68713], [114.73792, 33.68611], [114.73546, 33.68811], [114.73366, 33.68464], [114.73116, 33.68457], [114.7296, 33.68453], [114.7273, 33.68505], [114.72714, 33.68797], [114.72696, 33.69123], [114.7261, 33.69394], [114.72451, 33.69556], [114.72386, 33.69603], [114.72377, 33.69758], [114.72648, 33.69871], [114.72968, 33.70007], [114.73002, 33.6986]]}, {"name": "门庄村", "center": [114.717416270463, 33.6322152042065], "path": [[114.72338, 33.63838], [114.72487, 33.6357], [114.7269, 33.63522], [114.72978, 33.63348], [114.73025, 33.63163], [114.72875, 33.63036], [114.72499, 33.62919], [114.72331, 33.62723], [114.72509, 33.62446], [114.72292, 33.62355], [114.72102, 33.62271], [114.7183, 33.62228], [114.71616, 33.62262], [114.71356, 33.62461], [114.71256, 33.62816], [114.70946, 33.62841], [114.70796, 33.63178], [114.70614, 33.63281], [114.70617, 33.63603], [114.70689, 33.63862], [114.709, 33.63993], [114.71202, 33.63954], [114.71273, 33.63828], [114.71666, 33.63946], [114.71946, 33.6403], [114.72289, 33.63988], [114.72338, 33.63838]]}, {"name": "沈楼村", "center": [114.747103504632, 33.6629038216187], "path": [[114.74172, 33.66961], [114.74312, 33.66991], [114.74475, 33.6696], [114.74661, 33.66657], [114.74972, 33.66649], [114.75294, 33.66587], [114.7549, 33.66435], [114.75747, 33.66351], [114.76114, 33.66356], [114.76181, 33.66357], [114.76266, 33.66367], [114.76443, 33.65991], [114.76348, 33.65883], [114.7588, 33.65858], [114.75257, 33.65826], [114.74962, 33.65812], [114.74558, 33.65792], [114.7429, 33.65701], [114.73787, 33.65729], [114.73779, 33.65987], [114.7377, 33.66229], [114.73616, 33.66409], [114.73396, 33.66497], [114.73379, 33.66723], [114.73684, 33.66894], [114.73856, 33.66962], [114.74058, 33.67043], [114.74172, 33.66961]]}, {"name": "王祖庙村", "center": [114.730227729336, 33.6160922838411], "path": [[114.72995, 33.63017], [114.73262, 33.62773], [114.73211, 33.62432], [114.73364, 33.6198], [114.73593, 33.61721], [114.73871, 33.61449], [114.7391, 33.6136], [114.74045, 33.61174], [114.7425, 33.60811], [114.741, 33.60469], [114.73991, 33.6033], [114.7357, 33.60482], [114.73246, 33.60602], [114.72775, 33.60785], [114.72218, 33.6101], [114.72265, 33.61148], [114.72146, 33.61626], [114.72107, 33.61861], [114.71374, 33.6199], [114.72115, 33.61913], [114.71995, 33.61981], [114.7183, 33.62228], [114.72236, 33.6233], [114.72447, 33.62544], [114.72455, 33.62899], [114.7298, 33.63066], [114.72995, 33.63017]]}, {"name": "西赵村", "center": [114.716978084055, 33.702571450987], "path": [[114.70945, 33.7112], [114.71484, 33.7113], [114.7185, 33.71142], [114.72259, 33.7116], [114.72324, 33.70878], [114.72757, 33.70887], [114.72891, 33.70637], [114.73019, 33.70209], [114.72648, 33.69871], [114.72382, 33.69656], [114.72387, 33.69481], [114.72094, 33.69317], [114.718, 33.69054], [114.71321, 33.69001], [114.70967, 33.69014], [114.71057, 33.69466], [114.71123, 33.70063], [114.71074, 33.70439], [114.70937, 33.70553], [114.70886, 33.70653], [114.70714, 33.70788], [114.70404, 33.70859], [114.69939, 33.70959], [114.70106, 33.71213], [114.70413, 33.7123], [114.70775, 33.71193], [114.70945, 33.7112]]}, {"name": "杨寨村", "center": [114.749777887554, 33.6496193872286], "path": [[114.76481, 33.65649], [114.76223, 33.65461], [114.76266, 33.65169], [114.76315, 33.64845], [114.76404, 33.64532], [114.76356, 33.64253], [114.76121, 33.64246], [114.75789, 33.64202], [114.75334, 33.64244], [114.75139, 33.64245], [114.74973, 33.64221], [114.74793, 33.64095], [114.74652, 33.63819], [114.7425, 33.63924], [114.73873, 33.64055], [114.73728, 33.64598], [114.73671, 33.64805], [114.73413, 33.65001], [114.73499, 33.65323], [114.73783, 33.65546], [114.73847, 33.65708], [114.74313, 33.65773], [114.74886, 33.65807], [114.75327, 33.65829], [114.76177, 33.65873], [114.76487, 33.65893], [114.76481, 33.65649]]}, {"name": "张寨村", "center": [114.709530474537, 33.6455926589672], "path": [[114.7165, 33.65238], [114.71893, 33.64811], [114.71997, 33.64567], [114.72504, 33.646], [114.72197, 33.64519], [114.72175, 33.64237], [114.71825, 33.63995], [114.71545, 33.63911], [114.71197, 33.63809], [114.71074, 33.63994], [114.70773, 33.63909], [114.70529, 33.63838], [114.70284, 33.63863], [114.70029, 33.6392], [114.69935, 33.64094], [114.69832, 33.64216], [114.69971, 33.64496], [114.69735, 33.64617], [114.69699, 33.64907], [114.69956, 33.65011], [114.7014, 33.65098], [114.70409, 33.65212], [114.70577, 33.65171], [114.70811, 33.65227], [114.71232, 33.65308], [114.7165, 33.65238]]}, {"name": "北李庄", "center": [114.697710097096, 33.6352029830462], "path": [[114.7005, 33.63877], [114.70091, 33.63858], [114.70216, 33.63861], [114.70326, 33.63863], [114.7045, 33.63822], [114.70529, 33.63838], [114.7062, 33.63778], [114.70617, 33.63583], [114.70616, 33.6348], [114.70614, 33.63313], [114.70613, 33.6322], [114.70056, 33.62865], [114.69881, 33.62851], [114.69813, 33.62913], [114.6975, 33.62937], [114.69627, 33.63012], [114.69434, 33.6313], [114.6935, 33.63182], [114.69218, 33.63267], [114.69037, 33.63383], [114.68954, 33.63413], [114.68946, 33.63618], [114.68939, 33.63799], [114.6916, 33.6398], [114.69995, 33.63975], [114.7005, 33.63877]]}, {"name": "碧桂园社区", "center": [114.71243545677, 33.6150060181142], "path": [[114.71434, 33.61236], [114.71316, 33.61295], [114.70692, 33.61621], [114.70821, 33.61769], [114.70821, 33.61769], [114.70848, 33.61802], [114.70849, 33.61803], [114.70864, 33.61821], [114.70865, 33.61823], [114.70888, 33.61858], [114.71025, 33.61767], [114.71224, 33.6165], [114.71524, 33.61553], [114.71691, 33.61495], [114.71693, 33.61486], [114.71692, 33.61324], [114.71704, 33.61308], [114.71699, 33.61262], [114.71686, 33.61234], [114.71654, 33.61212], [114.71633, 33.61188], [114.71615, 33.61158], [114.71523, 33.61192], [114.71434, 33.61236]]}, {"name": "陈滩社区", "center": [114.724664932164, 33.5988653004152], "path": [[114.72963, 33.60706], [114.7317, 33.60542], [114.7315, 33.60285], [114.73134, 33.60094], [114.73106, 33.59776], [114.73094, 33.59638], [114.73074, 33.59503], [114.73067, 33.59318], [114.73054, 33.59148], [114.7304, 33.58957], [114.72937, 33.58936], [114.7285, 33.58931], [114.72805, 33.58802], [114.72294, 33.59006], [114.71873, 33.59288], [114.71587, 33.5966], [114.71567, 33.59904], [114.71963, 33.60017], [114.71962, 33.60189], [114.71896, 33.60379], [114.71877, 33.60512], [114.72078, 33.60562], [114.72102, 33.60789], [114.72095, 33.60937], [114.72213, 33.61014], [114.72458, 33.60907], [114.72777, 33.60785], [114.72963, 33.60706]]}, {"name": "郭埠口社区", "center": [114.713131697682, 33.6095354994151], "path": [[114.71288, 33.61929], [114.71367, 33.61857], [114.71704, 33.6169], [114.71968, 33.61461], [114.72089, 33.61329], [114.72208, 33.61105], [114.72097, 33.60966], [114.721, 33.60837], [114.72078, 33.60562], [114.71877, 33.60512], [114.719, 33.60369], [114.71916, 33.60126], [114.71789, 33.59968], [114.71456, 33.59876], [114.7119, 33.60233], [114.70817, 33.60649], [114.70517, 33.60998], [114.70311, 33.61272], [114.70303, 33.61452], [114.70285, 33.61656], [114.70472, 33.61677], [114.70615, 33.61731], [114.71523, 33.61192], [114.71524, 33.61553], [114.70934, 33.61922], [114.7123, 33.61962], [114.71288, 33.61929]]}, {"name": "建业社区", "center": [114.687269361043, 33.6247732115959], "path": [[114.69104, 33.62039], [114.69108, 33.62016], [114.69059, 33.62017], [114.68992, 33.62023], [114.68927, 33.62034], [114.68862, 33.62061], [114.68767, 33.62125], [114.68645, 33.62173], [114.68646, 33.6255], [114.68403, 33.62583], [114.68383, 33.62587], [114.68071, 33.62639], [114.68076, 33.62646], [114.68164, 33.62763], [114.68195, 33.62804], [114.68198, 33.62812], [114.68204, 33.62824], [114.68204, 33.62824], [114.68234, 33.62821], [114.68428, 33.62795], [114.68431, 33.62795], [114.6847, 33.6279], [114.68573, 33.62776], [114.68647, 33.62766], [114.6867, 33.62763], [114.68739, 33.62755], [114.68816, 33.62746], [114.68911, 33.62733], [114.68961, 33.62726], [114.68994, 33.62721], [114.69007, 33.6272], [114.69015, 33.62663], [114.69024, 33.62604], [114.69032, 33.62546], [114.6904, 33.62487], [114.69048, 33.62428], [114.69057, 33.62369], [114.69057, 33.62369], [114.69062, 33.62345], [114.69068, 33.62302], [114.69074, 33.62259], [114.69078, 33.62229], [114.69091, 33.62135], [114.69104, 33.62039]]}, {"name": "景园社区", "center": [114.672963969571, 33.6312635920166], "path": [[114.67166, 33.6331], [114.67237, 33.63308], [114.67239, 33.63308], [114.67245, 33.63308], [114.6728, 33.63307], [114.67284, 33.63307], [114.67446, 33.63302], [114.67452, 33.63302], [114.67591, 33.63298], [114.67681, 33.63295], [114.67781, 33.63293], [114.67875, 33.6329], [114.67894, 33.63289], [114.679, 33.63019], [114.67883, 33.62867], [114.6789, 33.62866], [114.67886, 33.62846], [114.67729, 33.62868], [114.67619, 33.629], [114.67394, 33.62941], [114.67364, 33.62946], [114.67181, 33.62967], [114.67112, 33.62976], [114.67038, 33.62985], [114.66863, 33.63007], [114.66614, 33.63039], [114.66614, 33.63047], [114.66611, 33.63092], [114.66608, 33.63137], [114.66604, 33.63198], [114.66599, 33.63259], [114.66596, 33.63302], [114.66596, 33.63302], [114.66595, 33.63328], [114.66666, 33.63326], [114.66737, 33.63324], [114.66809, 33.63322], [114.66865, 33.6332], [114.66884, 33.63319], [114.67045, 33.63314], [114.67094, 33.63312], [114.67166, 33.6331]]}, {"name": "康店", "center": [114.675162127534, 33.6272265110045], "path": [[114.67729, 33.62868], [114.6789, 33.62866], [114.68198, 33.62812], [114.68164, 33.62763], [114.68071, 33.62639], [114.6802, 33.62571], [114.68002, 33.62546], [114.67995, 33.62538], [114.67982, 33.62523], [114.67941, 33.62465], [114.67858, 33.62506], [114.67816, 33.62512], [114.67719, 33.62526], [114.67627, 33.62536], [114.67564, 33.62542], [114.67505, 33.6255], [114.67429, 33.62559], [114.67314, 33.62563], [114.67187, 33.62549], [114.67089, 33.62513], [114.67043, 33.62493], [114.66956, 33.62454], [114.67038, 33.62985], [114.67181, 33.62967], [114.67394, 33.62941], [114.67729, 33.62868]]}, {"name": "罗庄社区", "center": [114.669542526677, 33.637716760398], "path": [[114.67241, 33.63331], [114.67166, 33.6331], [114.67045, 33.63314], [114.66865, 33.6332], [114.66737, 33.63324], [114.66595, 33.63328], [114.66593, 33.63357], [114.66584, 33.63458], [114.66575, 33.63559], [114.66566, 33.63668], [114.66557, 33.63775], [114.66548, 33.63881], [114.66539, 33.6398], [114.6653, 33.64079], [114.66568, 33.64088], [114.66646, 33.64107], [114.66784, 33.64139], [114.6689, 33.64164], [114.66962, 33.64182], [114.67086, 33.64211], [114.67148, 33.64226], [114.67269, 33.64255], [114.67392, 33.64284], [114.67382, 33.6422], [114.67365, 33.6411], [114.67335, 33.63926], [114.67331, 33.63898], [114.6732, 33.63828], [114.673, 33.63704], [114.6728, 33.6358], [114.67261, 33.63456], [114.67241, 33.63331]]}, {"name": "吕庄社区", "center": [114.692875142516, 33.6482703672682], "path": [[114.69651, 33.64774], [114.69723, 33.64739], [114.69731, 33.64662], [114.69372, 33.64656], [114.69332, 33.64516], [114.68897, 33.64813], [114.68958, 33.64835], [114.69014, 33.64855], [114.69014, 33.64867], [114.69012, 33.64889], [114.69008, 33.64958], [114.69004, 33.65018], [114.69, 33.65078], [114.69038, 33.65082], [114.69087, 33.65084], [114.69139, 33.65087], [114.69218, 33.65092], [114.69276, 33.65096], [114.69289, 33.65145], [114.69305, 33.65147], [114.69337, 33.6515], [114.69391, 33.65155], [114.69422, 33.65158], [114.69451, 33.65161], [114.69469, 33.65162], [114.69485, 33.65164], [114.69564, 33.65174], [114.69583, 33.65103], [114.69584, 33.651], [114.69604, 33.65086], [114.69619, 33.65076], [114.69627, 33.65059], [114.69633, 33.64981], [114.69638, 33.64924], [114.69641, 33.64885], [114.69648, 33.64809], [114.69651, 33.64774]]}], "grid": [{"name": "孟营社区第一网格", "center": [114.686325885389, 33.6046387132677], "path": [[114.68969, 33.60006], [114.68923, 33.59991], [114.68866, 33.59908], [114.68826, 33.59902], [114.6861, 33.59927], [114.68552, 33.59941], [114.68487, 33.59962], [114.68383, 33.5995], [114.68357, 33.60011], [114.68218, 33.60071], [114.68141, 33.60211], [114.68129, 33.6028], [114.68047, 33.60293], [114.67828, 33.6033], [114.67796, 33.60414], [114.67843, 33.60485], [114.67881, 33.6049], [114.67898, 33.60547], [114.68081, 33.60643], [114.68332, 33.60714], [114.6845, 33.60851], [114.68545, 33.60937], [114.6879, 33.60951], [114.68869, 33.60955], [114.69142, 33.60971], [114.69134, 33.61029], [114.69129, 33.61065], [114.69206, 33.6112], [114.69213, 33.60548], [114.68969, 33.60006]]}, {"name": "黄滩社区第一网格", "center": [114.685119342223, 33.6154697121194], "path": [[114.69345, 33.61713], [114.69291, 33.61536], [114.69265, 33.61417], [114.69216, 33.61263], [114.69186, 33.61098], [114.69134, 33.61029], [114.69, 33.60963], [114.68749, 33.60949], [114.68448, 33.6091], [114.68211, 33.60681], [114.68237, 33.60866], [114.68274, 33.61073], [114.68074, 33.61183], [114.68113, 33.61301], [114.68164, 33.61442], [114.68058, 33.61502], [114.68112, 33.61669], [114.68139, 33.61749], [114.68051, 33.61758], [114.67892, 33.61824], [114.6762, 33.62012], [114.67701, 33.62144], [114.67865, 33.62415], [114.68057, 33.62351], [114.68327, 33.62031], [114.68674, 33.61896], [114.69097, 33.61787], [114.69345, 33.61713]]}, {"name": "康楼社区第一网格", "center": [114.682101238424, 33.5887850448365], "path": [[114.69108, 33.59325], [114.691, 33.59206], [114.68994, 33.5892], [114.68815, 33.58846], [114.685, 33.58817], [114.68387, 33.58764], [114.6831, 33.58654], [114.6807, 33.58589], [114.68111, 33.5853], [114.68112, 33.58288], [114.68113, 33.58041], [114.67932, 33.58062], [114.67896, 33.58329], [114.67687, 33.58396], [114.67483, 33.5845], [114.67405, 33.58547], [114.67407, 33.58882], [114.67556, 33.58896], [114.67848, 33.58985], [114.67849, 33.59208], [114.68066, 33.59292], [114.68159, 33.59324], [114.68365, 33.59268], [114.68628, 33.59268], [114.68714, 33.59429], [114.68956, 33.59403], [114.69074, 33.5934], [114.69108, 33.59325]]}, {"name": "郑洼社区第四网格", "center": [114.704730617768, 33.6051135675584], "path": [[114.70198, 33.60139], [114.69799, 33.60445], [114.69867, 33.60557], [114.69888, 33.60615], [114.69884, 33.60758], [114.69952, 33.6081], [114.69912, 33.60949], [114.69791, 33.61024], [114.69722, 33.61193], [114.69687, 33.61235], [114.69697, 33.6139], [114.69472, 33.61474], [114.69292, 33.61548], [114.69345, 33.61713], [114.69662, 33.61566], [114.69989, 33.61393], [114.7028, 33.61211], [114.70517, 33.60998], [114.70644, 33.60831], [114.70882, 33.60578], [114.71111, 33.60319], [114.71281, 33.60111], [114.71456, 33.59876], [114.71653, 33.59551], [114.71602, 33.59459], [114.71472, 33.5942], [114.70198, 33.60139]]}, {"name": "刘新庄社区第二网格", "center": [114.710735646699, 33.5810445994509], "path": [[114.70758, 33.58619], [114.70831, 33.58582], [114.70948, 33.58523], [114.71056, 33.58574], [114.71235, 33.58574], [114.7141, 33.58533], [114.7145, 33.58524], [114.71552, 33.58496], [114.7167, 33.5845], [114.71669, 33.58249], [114.71736, 33.58205], [114.71804, 33.58128], [114.71821, 33.5784], [114.70675, 33.57652], [114.70485, 33.57734], [114.70376, 33.57734], [114.70372, 33.5786], [114.70369, 33.57965], [114.70438, 33.5806], [114.70437, 33.58162], [114.70454, 33.58327], [114.70464, 33.5841], [114.70475, 33.58543], [114.70484, 33.58648], [114.70654, 33.58672], [114.70758, 33.58619]]}, {"name": "牛滩社区第一网格", "center": [114.719415775911, 33.5866145963755], "path": [[114.72414, 33.57849], [114.72329, 33.57937], [114.72226, 33.58003], [114.71838, 33.58004], [114.71796, 33.58192], [114.71669, 33.58256], [114.71552, 33.58477], [114.71414, 33.58492], [114.71235, 33.58574], [114.7104, 33.58477], [114.7078, 33.58607], [114.70863, 33.58851], [114.71102, 33.58844], [114.71144, 33.59087], [114.71244, 33.59192], [114.71447, 33.59318], [114.71578, 33.5945], [114.71692, 33.59489], [114.71999, 33.59193], [114.72402, 33.58945], [114.72822, 33.58795], [114.72919, 33.58693], [114.72907, 33.58535], [114.72835, 33.58364], [114.72761, 33.58278], [114.72749, 33.58068], [114.72647, 33.58053], [114.72483, 33.57981], [114.72414, 33.57849]]}, {"name": "姚滩社区第二网格", "center": [114.709154256324, 33.5617407323093], "path": [[114.71536, 33.55376], [114.70791, 33.55822], [114.70646, 33.55775], [114.70673, 33.55673], [114.70503, 33.55629], [114.7041, 33.55771], [114.70357, 33.55791], [114.70258, 33.55771], [114.70228, 33.55738], [114.70134, 33.55712], [114.70048, 33.55814], [114.70014, 33.55846], [114.69898, 33.55911], [114.69908, 33.56002], [114.69884, 33.56091], [114.69863, 33.56156], [114.70157, 33.56125], [114.70249, 33.56174], [114.70193, 33.56304], [114.70451, 33.56362], [114.70568, 33.56475], [114.7057, 33.5674], [114.70893, 33.56738], [114.71149, 33.56737], [114.71235, 33.56901], [114.71412, 33.57003], [114.71536, 33.55376]]}, {"name": "徐庄社区第一网格", "center": [114.683804889047, 33.5974444566252], "path": [[114.67589, 33.60394], [114.67828, 33.6033], [114.68125, 33.60281], [114.68154, 33.60099], [114.6836, 33.5995], [114.68487, 33.59962], [114.6861, 33.59927], [114.68864, 33.59904], [114.68937, 33.60019], [114.69147, 33.59932], [114.69187, 33.59724], [114.69134, 33.59613], [114.69114, 33.59403], [114.68969, 33.59404], [114.68764, 33.59423], [114.68628, 33.59268], [114.68354, 33.59269], [114.6812, 33.59358], [114.67959, 33.594], [114.67822, 33.59463], [114.67818, 33.59615], [114.6777, 33.59843], [114.67756, 33.60068], [114.67769, 33.60205], [114.67651, 33.60291], [114.67573, 33.60395], [114.67589, 33.60394]]}, {"name": "赵寨社区第二网格", "center": [114.693687625922, 33.5818682916702], "path": [[114.70472, 33.58514], [114.70462, 33.58397], [114.70437, 33.58162], [114.70438, 33.58023], [114.70372, 33.57862], [114.7039, 33.57734], [114.70237, 33.57741], [114.70032, 33.57846], [114.70035, 33.57685], [114.7024, 33.57595], [114.70063, 33.57646], [114.69983, 33.57677], [114.69775, 33.57745], [114.69574, 33.57864], [114.69368, 33.57923], [114.69379, 33.57818], [114.69216, 33.5775], [114.69072, 33.57791], [114.69052, 33.57907], [114.68794, 33.57877], [114.68727, 33.57902], [114.68683, 33.58016], [114.68334, 33.58019], [114.68113, 33.58041], [114.68112, 33.58288], [114.68111, 33.58496], [114.70472, 33.58514]]}, {"name": "麦仁店社区第一网格", "center": [114.685020489654, 33.5762232184357], "path": [[114.69216, 33.5775], [114.69142, 33.57621], [114.69106, 33.57512], [114.68965, 33.57371], [114.68949, 33.57231], [114.68813, 33.57197], [114.68799, 33.57227], [114.68798, 33.57247], [114.68777, 33.57316], [114.68654, 33.57318], [114.68627, 33.57183], [114.68415, 33.57177], [114.68338, 33.57179], [114.68266, 33.57217], [114.68266, 33.57249], [114.68175, 33.57323], [114.67987, 33.57349], [114.67924, 33.57539], [114.67961, 33.57676], [114.67968, 33.57915], [114.67984, 33.58039], [114.68285, 33.58042], [114.68439, 33.58019], [114.68685, 33.5801], [114.68727, 33.579], [114.68794, 33.57877], [114.69034, 33.57905], [114.69072, 33.57848], [114.69136, 33.57745], [114.69216, 33.5775]]}, {"name": "路庄社区第一网格", "center": [114.679555446299, 33.57470187358], "path": [[114.68266, 33.57249], [114.68226, 33.57291], [114.68181, 33.5729], [114.68099, 33.57287], [114.67942, 33.57282], [114.67858, 33.57284], [114.67862, 33.57327], [114.67878, 33.57355], [114.67874, 33.5739], [114.67866, 33.57481], [114.67857, 33.5758], [114.67851, 33.57637], [114.67848, 33.57679], [114.67841, 33.57754], [114.67863, 33.5771], [114.67863, 33.57666], [114.67878, 33.57664], [114.67878, 33.57708], [114.67911, 33.57741], [114.67941, 33.57741], [114.67962, 33.57785], [114.67961, 33.57668], [114.67945, 33.5762], [114.67916, 33.57504], [114.67931, 33.5739], [114.67995, 33.57346], [114.68047, 33.57345], [114.68181, 33.57322], [114.68275, 33.57306], [114.68266, 33.57249]]}, {"name": "南徐居委会第一网格", "center": [114.697590595486, 33.5739718260616], "path": [[114.7039, 33.57734], [114.70611, 33.5773], [114.70672, 33.57648], [114.70657, 33.57522], [114.70571, 33.57418], [114.70542, 33.57386], [114.70406, 33.57332], [114.70395, 33.57176], [114.70393, 33.57006], [114.68925, 33.57078], [114.68922, 33.57101], [114.68897, 33.57223], [114.68975, 33.57311], [114.69018, 33.57503], [114.69094, 33.57611], [114.6923, 33.57626], [114.69383, 33.57784], [114.69374, 33.57872], [114.69461, 33.57931], [114.69573, 33.5785], [114.69775, 33.57745], [114.69914, 33.577], [114.70045, 33.57653], [114.70156, 33.57609], [114.70182, 33.5767], [114.70034, 33.57728], [114.70075, 33.57847], [114.70237, 33.57741], [114.70367, 33.57701], [114.7039, 33.57734]]}, {"name": "孟营社区第二网格", "center": [114.694687205794, 33.6069766370162], "path": [[114.69652, 33.60371], [114.69647, 33.60136], [114.695, 33.60083], [114.69347, 33.59987], [114.69338, 33.59852], [114.6908, 33.59959], [114.68973, 33.60004], [114.69253, 33.6086], [114.69217, 33.61258], [114.6926, 33.61338], [114.69267, 33.61449], [114.6929, 33.61522], [114.69321, 33.61539], [114.69472, 33.61474], [114.69697, 33.61403], [114.69692, 33.61311], [114.69684, 33.6119], [114.6974, 33.6118], [114.69849, 33.60988], [114.69912, 33.60949], [114.70003, 33.60811], [114.69883, 33.60774], [114.69885, 33.60718], [114.69866, 33.60613], [114.69867, 33.6051], [114.69799, 33.60445], [114.69652, 33.60371]]}, {"name": "郑洼社区第一网格", "center": [114.698078050065, 33.5995825136323], "path": [[114.70198, 33.60139], [114.70061, 33.59555], [114.69339, 33.59867], [114.6934, 33.59877], [114.69341, 33.59891], [114.69344, 33.59939], [114.69347, 33.59987], [114.6935, 33.60035], [114.69354, 33.60082], [114.69354, 33.60083], [114.69427, 33.60083], [114.695, 33.60083], [114.69573, 33.60083], [114.69579, 33.60083], [114.69643, 33.60083], [114.69646, 33.60083], [114.69647, 33.60136], [114.69648, 33.60189], [114.69649, 33.60242], [114.6965, 33.60295], [114.69652, 33.60349], [114.69652, 33.60371], [114.70198, 33.60139]]}, {"name": "郑洼社区第二网格", "center": [114.70733465077, 33.5960131518194], "path": [[114.7146, 33.59389], [114.71457, 33.59369], [114.71457, 33.59368], [114.71447, 33.59318], [114.71438, 33.59269], [114.71382, 33.59272], [114.71326, 33.59276], [114.71271, 33.59279], [114.71257, 33.59235], [114.71257, 33.59233], [114.71257, 33.59233], [114.71244, 33.59192], [114.71231, 33.5915], [114.71231, 33.59149], [114.71223, 33.59125], [114.71158, 33.59143], [114.71152, 33.59115], [114.71148, 33.59098], [114.71148, 33.59098], [114.71144, 33.59087], [114.70061, 33.59555], [114.70198, 33.60139], [114.70779, 33.59869], [114.70876, 33.60037], [114.7146, 33.59389]]}, {"name": "郑洼社区第三网格", "center": [114.700211941253, 33.5927884661777], "path": [[114.69339, 33.59867], [114.7114, 33.59069], [114.71116, 33.58929], [114.71055, 33.58843], [114.70931, 33.58848], [114.70786, 33.58795], [114.70772, 33.58612], [114.70763, 33.58685], [114.70725, 33.58861], [114.70666, 33.58865], [114.70575, 33.58869], [114.70452, 33.58873], [114.70395, 33.58875], [114.70236, 33.58881], [114.70101, 33.589], [114.69979, 33.58946], [114.69774, 33.5903], [114.6959, 33.59108], [114.69442, 33.59172], [114.6929, 33.59238], [114.69128, 33.59304], [114.69108, 33.59325], [114.69121, 33.59471], [114.6913, 33.59552], [114.69137, 33.59671], [114.69185, 33.59692], [114.69187, 33.59724], [114.69203, 33.59835], [114.69213, 33.59904], [114.69339, 33.59867]]}, {"name": "赵寨社区第一网格", "center": [114.694742935143, 33.5877249202797], "path": [[114.70472, 33.58514], [114.68111, 33.58541], [114.6807, 33.58572], [114.68077, 33.5864], [114.68321, 33.58655], [114.68352, 33.58766], [114.68413, 33.5877], [114.685, 33.58817], [114.68789, 33.58813], [114.6883, 33.58887], [114.68941, 33.58922], [114.69078, 33.59021], [114.691, 33.59209], [114.69128, 33.59304], [114.69299, 33.59234], [114.69572, 33.59117], [114.69714, 33.59055], [114.69979, 33.58946], [114.70155, 33.58884], [114.70347, 33.58877], [114.70413, 33.58874], [114.70575, 33.58869], [114.70688, 33.58863], [114.70772, 33.588], [114.7072, 33.58638], [114.70607, 33.58694], [114.70483, 33.58635], [114.70472, 33.58514]]}, {"name": "南徐居委会第二网格", "center": [114.699200179665, 33.5665946868678], "path": [[114.68936, 33.56999], [114.70484, 33.57004], [114.70659, 33.56881], [114.70835, 33.56739], [114.7057, 33.5663], [114.70518, 33.5642], [114.7025, 33.56315], [114.70234, 33.56173], [114.70157, 33.56125], [114.69855, 33.56155], [114.69789, 33.56129], [114.69696, 33.56161], [114.69658, 33.563], [114.69644, 33.56306], [114.69545, 33.56262], [114.69527, 33.56296], [114.69477, 33.56434], [114.69432, 33.56585], [114.69361, 33.56565], [114.69268, 33.56536], [114.69241, 33.56643], [114.69219, 33.56742], [114.69205, 33.56788], [114.69178, 33.56841], [114.69079, 33.56825], [114.68949, 33.56905], [114.68936, 33.56999]]}, {"name": "刘新庄社区第一网格", "center": [114.721523698023, 33.5764292797335], "path": [[114.71725, 33.5764], [114.71811, 33.58005], [114.71928, 33.58004], [114.72028, 33.58004], [114.72226, 33.58003], [114.72329, 33.58001], [114.72329, 33.5799], [114.72329, 33.57926], [114.72328, 33.57853], [114.72372, 33.57849], [114.72418, 33.57799], [114.72419, 33.57783], [114.72425, 33.5773], [114.72427, 33.57708], [114.72431, 33.57643], [114.72485, 33.5764], [114.72594, 33.57639], [114.72599, 33.57515], [114.72602, 33.57417], [114.72605, 33.57324], [114.72561, 33.57325], [114.72483, 33.57325], [114.72328, 33.57327], [114.72328, 33.57299], [114.72326, 33.57296], [114.72213, 33.57297], [114.72107, 33.57328], [114.72062, 33.5733], [114.72016, 33.57364], [114.71932, 33.57396], [114.7193, 33.5739], [114.71868, 33.57493], [114.71788, 33.57639], [114.71725, 33.5764]]}, {"name": "刘新庄社区第三网格", "center": [114.711796324998, 33.5729132046924], "path": [[114.71725, 33.5764], [114.71782, 33.57494], [114.7178, 33.57405], [114.71779, 33.57332], [114.71704, 33.5733], [114.7159, 33.57332], [114.71551, 33.5733], [114.71551, 33.57296], [114.7155, 33.57211], [114.7155, 33.57107], [114.7155, 33.57003], [114.71541, 33.57003], [114.71532, 33.57003], [114.71412, 33.57003], [114.71412, 33.56957], [114.71355, 33.56911], [114.7125, 33.5691], [114.71215, 33.56888], [114.71215, 33.56836], [114.71215, 33.56742], [114.71149, 33.56737], [114.71016, 33.56738], [114.70899, 33.56738], [114.70897, 33.56738], [114.70892, 33.57146], [114.70546, 33.57385], [114.70558, 33.57385], [114.70572, 33.57385], [114.70571, 33.57433], [114.70646, 33.57435], [114.70657, 33.57519], [114.70659, 33.57543], [114.70666, 33.57594], [114.70672, 33.57646], [114.70675, 33.57648], [114.71725, 33.5764]]}, {"name": "刘新庄社区第四网格", "center": [114.706434090886, 33.5711318487747], "path": [[114.70542, 33.57386], [114.70892, 33.57146], [114.70893, 33.56738], [114.70888, 33.56738], [114.70835, 33.56739], [114.70835, 33.56745], [114.70833, 33.5679], [114.70832, 33.56834], [114.7083, 33.56879], [114.70773, 33.5688], [114.70772, 33.5688], [114.70716, 33.5688], [114.70659, 33.56881], [114.70662, 33.56942], [114.70665, 33.57004], [114.70665, 33.57004], [114.70642, 33.57004], [114.70609, 33.57004], [114.7058, 33.57004], [114.70532, 33.57004], [114.70484, 33.57004], [114.70476, 33.57004], [114.70476, 33.57004], [114.70437, 33.57005], [114.70399, 33.57006], [114.70393, 33.57006], [114.70393, 33.57007], [114.70394, 33.57017], [114.70394, 33.57053], [114.70395, 33.57099], [114.70395, 33.57146], [114.70395, 33.57176], [114.70387, 33.57177], [114.70387, 33.57227], [114.70387, 33.57277], [114.70387, 33.57328], [114.70387, 33.57329], [114.70406, 33.57332], [114.70406, 33.57333], [114.70404, 33.57388], [114.70452, 33.57387], [114.705, 33.57386], [114.70504, 33.57386], [114.70542, 33.57386]]}, {"name": "姚滩社区第三网格", "center": [114.718883708534, 33.5633605968734], "path": [[114.71536, 33.55376], [114.7155, 33.57055], [114.71551, 33.57329], [114.71779, 33.57331], [114.71825, 33.57494], [114.71931, 33.57396], [114.72016, 33.5733], [114.7216, 33.57298], [114.72325, 33.57237], [114.72289, 33.56999], [114.72228, 33.56766], [114.7213, 33.56653], [114.72053, 33.56473], [114.72075, 33.56337], [114.72167, 33.56313], [114.72252, 33.56297], [114.72303, 33.56157], [114.72239, 33.56069], [114.72131, 33.55968], [114.72163, 33.55877], [114.72212, 33.55824], [114.7231, 33.55717], [114.72344, 33.55581], [114.72146, 33.55543], [114.72081, 33.55325], [114.7206, 33.5523], [114.71548, 33.55368], [114.71536, 33.55376]]}, {"name": "姚滩社区第一网格", "center": [114.71297268557, 33.5525907083531], "path": [[114.71536, 33.55376], [114.72036, 33.5513], [114.72019, 33.55104], [114.71926, 33.55012], [114.71908, 33.55002], [114.71744, 33.54973], [114.716, 33.54972], [114.71483, 33.54887], [114.71434, 33.54888], [114.71368, 33.54946], [114.71237, 33.54958], [114.71112, 33.5498], [114.71113, 33.55003], [114.70981, 33.55039], [114.70965, 33.55115], [114.70898, 33.55133], [114.70866, 33.55169], [114.70857, 33.55182], [114.70824, 33.55187], [114.7083, 33.55333], [114.70754, 33.55353], [114.70746, 33.5543], [114.7072, 33.55509], [114.70701, 33.55583], [114.70926, 33.55608], [114.70906, 33.55712], [114.71211, 33.55583], [114.71536, 33.55376]]}, {"name": "毛楼社区第一网格", "center": [114.621335342442, 33.5911761583433], "path": [[114.6303, 33.59446], [114.62398, 33.58539], [114.62275, 33.58572], [114.62255, 33.58595], [114.6227, 33.58692], [114.62165, 33.58738], [114.61974, 33.58785], [114.61902, 33.58775], [114.61868, 33.58669], [114.61669, 33.58714], [114.61563, 33.58768], [114.61458, 33.5883], [114.61448, 33.58918], [114.61453, 33.58947], [114.61462, 33.58983], [114.61456, 33.59084], [114.61387, 33.59122], [114.61394, 33.59158], [114.61422, 33.59291], [114.61396, 33.59338], [114.61295, 33.59339], [114.61268, 33.59436], [114.61395, 33.59501], [114.6178, 33.59495], [114.62344, 33.59487], [114.6303, 33.59446]]}, {"name": "杨脑社区第二网格", "center": [114.640066737916, 33.5919352056913], "path": [[114.64949, 33.5946], [114.64939, 33.59286], [114.64749, 33.59279], [114.64514, 33.59284], [114.64515, 33.59191], [114.6459, 33.59015], [114.64685, 33.58816], [114.64496, 33.58817], [114.64443, 33.58928], [114.64219, 33.58925], [114.64047, 33.58841], [114.63828, 33.58785], [114.63741, 33.58718], [114.63673, 33.58581], [114.63658, 33.58697], [114.63648, 33.58714], [114.63634, 33.58809], [114.63592, 33.59024], [114.63544, 33.59182], [114.63503, 33.59235], [114.63334, 33.59216], [114.6324, 33.5921], [114.63163, 33.59217], [114.6314, 33.59338], [114.6314, 33.59436], [114.63053, 33.59485], [114.64949, 33.5946]]}]}

const defaultAvatar = \'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png\'

// 搜索栏状态
const searchCategory = ref(\'person\')
const searchKeyword = ref(\'\')
const searchPlaceholder = computed(() => {
  const map = {
    person: \'搜索姓名 / 身份证号 / 电话\',
    house: \'搜索房屋地址 / 门牌号\',
    event: \'搜索事件标题 / 编号\',
    enterprise: \'搜索企业名称 / 统一社会信用代码\'
  }
  return map[searchCategory.value] || \'请输入搜索关键词\'
})

// 导航栏
const navModules = [
  { key: \'control\', label: \'实时管控\' },
  { key: \'party\', label: \'党建引领\' },
  { key: \'event\', label: \'事件分析\' },
  { key: \'emergency\', label: \'应急管理\' },
  { key: \'staff\', label: \'人员监管\' }
]
const activeNav = ref(\'control\')

// 行政层级切换
const districtLevels = [
  { key: \'county\', label: \'区/县\' },
  { key: \'town\', label: \'镇/街\' },
  { key: \'community\', label: \'村/社区\' },
  { key: \'grid\', label: \'网格\' }
]
const activeDistrictLevel = ref(\'county\')

// 面板与 Tab
const isPanelCollapsed = ref(false)
const activeMainTab = ref(\'survey\')

// 行政区划选择
const districtList = [\'川汇区\', \'淮阳区\', \'扶沟县\', \'西华县\', \'商水县\', \'项城市\', \'郸城县\', \'沈丘县\', \'太康县\', \'鹿邑县\']
const streetList = [\'七一路街道\', \'城北街道\', \'城关回族镇\', \'城关镇\', \'西华营镇\', \'新城街道\', \'人和街道\']
const communityList = [\'文明社区\', \'建设社区\', \'东街社区\', \'中心街社区\', \'新兴社区\', \'溵川社区\', \'和谐社区\']
const gridList = [\'WG-CH-001\', \'WG-CH-002\', \'WG-HY-001\', \'WG-FG-001\', \'WG-XH-001\', \'WG-SS-001\', \'WG-CH-003\']

const filterDistrict = ref(\'\')
const filterStreet = ref(\'\')
const filterCommunity = ref(\'\')
const filterGrid = ref(\'\')

// 数据集
const statSummary = ref({})
const staffList = ref([])
const eventList = ref([])
const districtEventStats = ref([])
const eventSummary = ref({ shouli: 2, banjie: 2, jieshu: 1 })
const teamList = ref([])

// 弹窗与抽屉
const teamDialogVisible = ref(false)
const teamKeyword = ref(\'\')
const teamRoleFilter = ref(\'\')
const staffDrawerVisible = ref(false)
const staffTabActive = ref(\'base\')
const currentStaff = ref(null)
const currentEvent = ref(null)
const eventCardVisible = ref(false)
const staffStatusFilter = ref(\'\')

// 地图实例
let aMapInstance = null
let aMapObj = null
let staffMarkers = []
let eventMarkers = []
let polygonLayers = []
let labelMarkers = []
let currentWmsLayer = null
let staffCluster = null
let infoWindow = null
const isSatellite = ref(false)
const isGridLayerVisible = ref(false)

// 1. 获取概况统计
const fetchStatSummary = async () => {
  try {
    const res = await request({
      url: \'/api/lc/data-service/staff_geo_stat_summary\',
      method: \'post\',
      data: {}
    })
    if (res.code === 200 && res.data) {
      statSummary.value = Array.isArray(res.data) ? (res.data[0] || {}) : res.data
    }
  } catch (err) {
    console.warn(\'获取概况统计失败:\', err)
  }
}

// 2. 获取网格员列表
const fetchStaffList = async () => {
  try {
    const res = await request({
      url: \'/api/lc/data-service/staff_geo_list\',
      method: \'post\',
      data: {
        district: filterDistrict.value || null,
        status: staffStatusFilter.value || null,
        keyword: searchKeyword.value || null
      }
    })
    if (res.code === 200) {
      staffList.value = res.data || []
      renderStaffMarkers()
    }
  } catch (err) {
    console.warn(\'获取网格员列表失败:\', err)
  }
}

// 3. 获取今日事件列表
const fetchEventList = async () => {
  try {
    const res = await request({
      url: \'/api/lc/data-service/staff_geo_event_list\',
      method: \'post\',
      data: {
        district: filterDistrict.value || null
      }
    })
    if (res.code === 200) {
      eventList.value = res.data || []
      renderEventMarkers()
    }
  } catch (err) {
    console.warn(\'获取事件列表失败:\', err)
  }
}

// 4. 获取区县事件统计
const fetchDistrictEventStats = async () => {
  try {
    const res = await request({
      url: \'/api/lc/data-service/staff_geo_event_district_stat\',
      method: \'post\',
      data: {}
    })
    if (res.code === 200 && res.data) {
      districtEventStats.value = res.data
      let sl = 0, bj = 0, js = 0
      res.data.forEach(item => {
        sl += Number(item.shouli || 0)
        bj += Number(item.banjie || 0)
        js += Number(item.jieshu || 0)
      })
      eventSummary.value = { shouli: sl, banjie: bj, jieshu: js }
    }
  } catch (err) {
    console.warn(\'获取区县事件统计失败:\', err)
  }
}

// 5. 获取队伍列表
const fetchTeamList = async () => {
  try {
    const res = await request({
      url: \'/api/lc/data-service/staff_geo_team_list\',
      method: \'post\',
      data: {
        keyword: teamKeyword.value || null,
        role_type: teamRoleFilter.value || null
      }
    })
    if (res.code === 200) {
      teamList.value = res.data || []
    }
  } catch (err) {
    console.warn(\'获取队伍列表失败:\', err)
  }
}

const AMAP_DEFAULT_KEY = \'fe603eac4c93a787ab19d4aab5c0f6c3\'
const AMAP_DEFAULT_CODE = \'81c19128b6f08934e1efef5bece47eb0\'

const ensureAMapSdk = async () => {
  if (window.AMap) return window.AMap

  let key = AMAP_DEFAULT_KEY
  let securityJsCode = AMAP_DEFAULT_CODE
  try {
    const mapConfig = await fetchMapConfig(true)
    if (mapConfig?.amap?.key) key = mapConfig.amap.key
    if (mapConfig?.amap?.securityJsCode) securityJsCode = mapConfig.amap.securityJsCode
  } catch (e) {}

  window._AMapSecurityConfig = { securityJsCode }

  return new Promise((resolve, reject) => {
    if (window.AMap) return resolve(window.AMap)
    const existing = document.querySelector(\'script[src*="webapi.amap.com/maps"]\')
    if (existing && window.AMap) return resolve(window.AMap)

    const script = document.createElement(\'script\')
    script.type = \'text/javascript\'
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${key}&plugin=AMap.PlaceSearch,AMap.AutoComplete,AMap.Geocoder,AMap.DistrictSearch,AMap.MarkerCluster`
    script.onload = () => resolve(window.AMap)
    script.onerror = (e) => reject(e)
    document.head.appendChild(script)
  })
}

// 初始化高德地图
const initMap = async (retry = 0) => {
  await nextTick()
  const el = document.getElementById(\'staffAmapContainer\')
  if (!el) {
    if (retry < 10) setTimeout(() => initMap(retry + 1), 200)
    return
  }

  try {
    const AMap = await ensureAMapSdk()
    if (!AMap) {
      if (retry < 5) setTimeout(() => initMap(retry + 1), 300)
      return
    }
    aMapObj = AMap

    if (aMapInstance) {
      try { aMapInstance.destroy() } catch (e) {}
    }

    aMapInstance = new AMap.Map(\'staffAmapContainer\', {
      zoom: 11,
      center: [114.648742, 33.619953], // 周口市中心精准坐标
      viewMode: \'2D\',
      resizeEnable: true
    })

    infoWindow = new AMap.InfoWindow({
      offset: new AMap.Pixel(0, -32)
    })

    const onReady = () => {
      renderStaffMarkers()
      renderEventMarkers()
      drawDistrictPolygons()
    }

    aMapInstance.on(\'complete\', onReady)
    // 兜底延迟 300ms 强制绘制一次点位与多边形
    setTimeout(onReady, 300)
  } catch (err) {
    console.error(\'[AMap] 初始化异常:\', err)
  }
}

// 渲染人员标记
const renderStaffMarkers = () => {
  if (!aMapInstance || !aMapObj) return
  staffMarkers.forEach(m => aMapInstance.remove(m))
  staffMarkers = []
  if (staffCluster) {
    try { staffCluster.setMap(null) } catch (e) {}
    staffCluster = null
  }

  const validStaff = staffList.value.filter(item => item.longitude && item.latitude)
  const points = validStaff.map(item => ({
    lnglat: [Number(item.longitude), Number(item.latitude)],
    weight: 1,
    data: item
  }))

  const buildStaffMarker = (item) => {
    const isOnline = item.status === \'online\'
    const isPatrol = item.status === \'patrol\'
    const color = isOnline ? \'#10B981\' : (isPatrol ? \'#0984F9\' : \'#94A3B8\')

    const content = `
      <div style="display:flex;flex-direction:column;align-items:center;cursor:pointer;">
        <div style="background:#fff;border:1px solid ${color};color:${color};font-size:11px;font-weight:700;padding:2px 8px;border-radius:12px;box-shadow:0 2px 6px rgba(0,0,0,0.15);margin-bottom:3px;white-space:nowrap;">
          ${item.name}
        </div>
        <div style="width:14px;height:14px;border-radius:50%;background:${color};border:2px solid #fff;box-shadow:0 0 8px ${color};"></div>
      </div>
    `
    const marker = new aMapObj.Marker({
      position: [item.longitude, item.latitude],
      content,
      offset: new aMapObj.Pixel(-20, -36)
    })
    marker.on(\'click\', () => {
      selectStaff(item)
    })
    return marker
  }

  // 尝试使用 AMap.MarkerCluster
  const createCluster = () => {
    if (aMapObj.MarkerCluster && aMapInstance) {
      staffCluster = new aMapObj.MarkerCluster(aMapInstance, points, {
        gridSize: 60,
        maxZoom: 14,
        renderMarker: (ctx) => {
          const item = ctx.data[0]?.data
          if (!item) return
          const isOnline = item.status === \'online\'
          const isPatrol = item.status === \'patrol\'
          const color = isOnline ? \'#10B981\' : (isPatrol ? \'#0984F9\' : \'#94A3B8\')
          ctx.marker.setContent(`
            <div style="display:flex;flex-direction:column;align-items:center;cursor:pointer;">
              <div style="background:#fff;border:1px solid ${color};color:${color};font-size:11px;font-weight:700;padding:2px 8px;border-radius:12px;box-shadow:0 2px 6px rgba(0,0,0,0.15);margin-bottom:3px;white-space:nowrap;">
                ${item.name}
              </div>
              <div style="width:14px;height:14px;border-radius:50%;background:${color};border:2px solid #fff;box-shadow:0 0 8px ${color};"></div>
            </div>
          `)
          ctx.marker.setOffset(new aMapObj.Pixel(-20, -36))
          ctx.marker.on(\'click\', () => selectStaff(item))
        }
      })
    } else {
      // 备用：普通标注
      validStaff.forEach(item => {
        const marker = buildStaffMarker(item)
        marker.setMap(aMapInstance)
        staffMarkers.push(marker)
      })
    }
  }

  if (aMapObj.MarkerCluster) {
    createCluster()
  } else if (aMapObj.plugin) {
    aMapObj.plugin([\'AMap.MarkerCluster\'], () => {
      createCluster()
    })
  } else {
    validStaff.forEach(item => {
      const marker = buildStaffMarker(item)
      marker.setMap(aMapInstance)
      staffMarkers.push(marker)
    })
  }
}

// 渲染事件标记
const renderEventMarkers = () => {
  if (!aMapInstance || !aMapObj) return
  eventMarkers.forEach(m => aMapInstance.remove(m))
  eventMarkers = []

  eventList.value.forEach(ev => {
    if (!ev.longitude || !ev.latitude) return
    const content = `
      <div style="display:flex;flex-direction:column;align-items:center;cursor:pointer;">
        <div style="background:#EF4444;color:#fff;font-size:11px;font-weight:700;padding:2px 6px;border-radius:4px;box-shadow:0 2px 6px rgba(239,68,68,0.35);margin-bottom:2px;white-space:nowrap;">
          ⚠️ ${ev.title.substring(0, 8)}...
        </div>
        <div style="width:10px;height:10px;border-radius:50%;background:#EF4444;border:2px solid #fff;"></div>
      </div>
    `
    const marker = new aMapObj.Marker({
      position: [ev.longitude, ev.latitude],
      content,
      offset: new aMapObj.Pixel(-30, -32)
    })
    marker.on(\'click\', () => {
      selectEvent(ev)
    })
    marker.setMap(aMapInstance)
    eventMarkers.push(marker)
  })
}

// 绘制周口辖区各层级真实区域多边形边界与名称标注
const drawDistrictPolygons = () => {
  if (!aMapInstance || !aMapObj) return

  // 1. 清理已有矢量多边形与文字标注
  polygonLayers.forEach(p => aMapInstance.remove(p))
  polygonLayers = []
  labelMarkers.forEach(m => aMapInstance.remove(m))
  labelMarkers = []

  // 2. 联动切换 GeoServer 真实 WMS 切片图层
  if (currentWmsLayer) {
    try { aMapInstance.remove(currentWmsLayer) } catch (e) {}
    currentWmsLayer = null
  }
  const wmsLayerMap = {
    county: \'hescgis:county\',
    town: \'hescgis:street\',
    community: \'hescgis:ccommunity\',
    grid: \'hescgis:grid\'
  }
  const wmsLayerName = wmsLayerMap[activeDistrictLevel.value] || \'hescgis:county\'
  if (aMapObj.TileLayer && aMapObj.TileLayer.WMS) {
    try {
      currentWmsLayer = new aMapObj.TileLayer.WMS({
        url: \'http://111.6.107.86:82/geoserver/hescgis/wms\',
        blend: true,
        tileSize: 512,
        params: {
          SERVICE: \'WMS\',
          VERSION: \'1.1.1\',
          REQUEST: \'GetMap\',
          FORMAT: \'image/png\',
          TRANSPARENT: true,
          LAYERS: wmsLayerName,
          SRS: \'EPSG:3857\'
        },
        zIndex: 5
      })
      currentWmsLayer.setMap(aMapInstance)
    } catch (e) {
      console.warn(\'WMS layer init error:\', e)
    }
  }

  // 3. 绘制多层级矢量多边形范围覆盖
  const lvl = activeDistrictLevel.value
  const regionList = (zkGeoData && zkGeoData[lvl]) || []

  // 配色方案：网格层级（grid）1:1 对标用户截图绿色多边形
  const styleConfig = {
    county: {
      strokeColor: \'#0984F9\',
      strokeWeight: 2,
      strokeOpacity: 0.9,
      fillColor: \'#0984F9\',
      fillOpacity: 0.08,
      hoverFillOpacity: 0.22,
      badgeBg: \'rgba(9, 132, 249, 0.92)\',
      badgeColor: \'#ffffff\'
    },
    town: {
      strokeColor: \'#7C3AED\',
      strokeWeight: 2,
      strokeOpacity: 0.85,
      fillColor: \'#8B5CF6\',
      fillOpacity: 0.12,
      hoverFillOpacity: 0.28,
      badgeBg: \'rgba(124, 58, 237, 0.92)\',
      badgeColor: \'#ffffff\'
    },
    community: {
      strokeColor: \'#0284C7\',
      strokeWeight: 2,
      strokeOpacity: 0.85,
      fillColor: \'#38BDF8\',
      fillOpacity: 0.14,
      hoverFillOpacity: 0.30,
      badgeBg: \'rgba(2, 132, 199, 0.92)\',
      badgeColor: \'#ffffff\'
    },
    grid: {
      strokeColor: \'#16A34A\', // 翠绿色边框
      strokeWeight: 2,
      strokeOpacity: 0.95,
      fillColor: \'#86EFAC\',   // 浅绿色半透明填充（对标用户切图）
      fillOpacity: 0.32,
      hoverFillOpacity: 0.52,
      badgeBg: \'rgba(22, 163, 74, 0.92)\',
      badgeColor: \'#ffffff\'
    }
  }[lvl] || {
    strokeColor: \'#0984F9\',
    strokeWeight: 2,
    strokeOpacity: 0.9,
    fillColor: \'#0984F9\',
    fillOpacity: 0.1,
    hoverFillOpacity: 0.25,
    badgeBg: \'#0984F9\',
    badgeColor: \'#ffffff\'
  }

  regionList.forEach(item => {
    if (!item.path || !item.path.length) return

    // 绘制多边形
    const polygon = new aMapObj.Polygon({
      path: item.path,
      strokeColor: styleConfig.strokeColor,
      strokeWeight: styleConfig.strokeWeight,
      strokeOpacity: styleConfig.strokeOpacity,
      fillColor: styleConfig.fillColor,
      fillOpacity: styleConfig.fillOpacity,
      zIndex: 10,
      cursor: \'pointer\',
      bubble: true
    })

    // 悬停交互高亮
    polygon.on(\'mouseover\', () => {
      polygon.setOptions({
        fillOpacity: styleConfig.hoverFillOpacity,
        strokeWeight: styleConfig.strokeWeight + 1
      })
    })
    polygon.on(\'mouseout\', () => {
      polygon.setOptions({
        fillOpacity: styleConfig.fillOpacity,
        strokeWeight: styleConfig.strokeWeight
      })
    })

    // 点击平滑聚焦居中
    polygon.on(\'click\', () => {
      if (item.center && item.center[0] && item.center[1]) {
        aMapInstance.panTo(item.center)
      }
      ElMessage.info(`您查看了【${item.name}】(${districtLevels.find(d => d.key === lvl)?.label}) 范围`)
    })

    polygon.setMap(aMapInstance)
    polygonLayers.push(polygon)

    // 在中心点添加精美的区域名称注记徽标
    if (item.center && item.center[0] && item.center[1]) {
      const textMarker = new aMapObj.Marker({
        position: item.center,
        content: `
          <div style="
            background: ${styleConfig.badgeBg};
            color: ${styleConfig.badgeColor};
            font-size: 11px;
            font-weight: 600;
            padding: 2px 7px;
            border-radius: 10px;
            box-shadow: 0 2px 6px rgba(0,0,0,0.22);
            white-space: nowrap;
            pointer-events: none;
            border: 1px solid rgba(255,255,255,0.7);
          ">
            ${item.name}
          </div>
        `,
        offset: new aMapObj.Pixel(-24, -10),
        zIndex: 12
      })
      textMarker.setMap(aMapInstance)
      labelMarkers.push(textMarker)
    }
  })
}

// 交互操作
const switchNav = (key) => {
  activeNav.value = key
  if (key === \'control\') activeMainTab.value = \'survey\'
  if (key === \'event\') activeMainTab.value = \'event\'
  if (key === \'staff\') activeMainTab.value = \'staff\'
}

const switchDistrictLevel = (lvl) => {
  activeDistrictLevel.value = lvl
  isGridLayerVisible.value = (lvl === \'grid\' || lvl === \'community\')
  drawDistrictPolygons()
  ElMessage.success(`已切换至【${districtLevels.find(l => l.key === lvl)?.label}】层级视角`)
}

const handleTopSearch = () => {
  if (searchCategory.value === \'event\') {
    activeMainTab.value = \'event\'
    fetchEventList()
  } else {
    activeMainTab.value = \'staff\'
    fetchStaffList()
  }
}

const handleDistrictChange = (val) => {
  filterDistrict.value = val
  fetchStaffList()
  fetchEventList()
}

const filterByDistrict = (dist) => {
  filterDistrict.value = dist
  fetchStaffList()
  fetchEventList()
}

const resetAreaFilter = () => {
  filterDistrict.value = \'\'
  filterStreet.value = \'\'
  filterCommunity.value = \'\'
  filterGrid.value = \'\'
  searchKeyword.value = \'\'
  staffStatusFilter.value = \'\'
  fetchStaffList()
  fetchEventList()
}

const handleFilterQuery = () => {
  fetchStaffList()
  fetchEventList()
}

const selectStaff = (st) => {
  currentStaff.value = st
  staffDrawerVisible.value = true
  focusOnMarker(st.longitude, st.latitude, 15)
}

const selectEvent = (ev) => {
  currentEvent.value = ev
  eventCardVisible.value = true
  focusOnMarker(ev.longitude, ev.latitude, 16)
}

const focusOnMarker = (lng, lat, zoom = 15) => {
  if (aMapInstance && lng && lat) {
    aMapInstance.setZoomAndCenter(zoom, [lng, lat])
  }
}

// 工具栏方法
const zoomIn = () => aMapInstance && aMapInstance.zoomIn()
const zoomOut = () => aMapInstance && aMapInstance.zoomOut()
const resetMapCenter = () => {
  if (aMapInstance) {
    aMapInstance.setZoomAndCenter(11, [114.648742, 33.619953])
  }
}
const toggleGridLayer = () => {
  isGridLayerVisible.value = !isGridLayerVisible.value
  drawDistrictPolygons()
  ElMessage.info(isGridLayerVisible.value ? \'已开启网格图层叠加\' : \'已关闭网格图层\')
}
const toggleSatellite = () => {
  if (!aMapInstance || !aMapObj) return
  isSatellite.value = !isSatellite.value
  // 高德卫星图层
  if (isSatellite.value) {
    if (!aMapInstance._satLayer) {
      aMapInstance._satLayer = new aMapObj.TileLayer.Satellite()
    }
    aMapInstance.add(aMapInstance._satLayer)
    ElMessage.success(\'已切换为卫星影像底图\')
  } else {
    if (aMapInstance._satLayer) {
      aMapInstance.remove(aMapInstance._satLayer)
    }
    ElMessage.info(\'已切换为标准 2D 矢量底图\')
  }
}

const refreshAll = () => {
  fetchStatSummary()
  fetchStaffList()
  fetchEventList()
  fetchDistrictEventStats()
  ElMessage.success(\'数据已实时刷新\')
}

const onMetricClick = (label) => {
  ElMessage.info(`您点击了【${label}】模块，可联动展开分类详情或业务系统跳转`)
}

const formatNumber = (num) => {
  return Number(num).toLocaleString(\'zh-CN\')
}

const getStatusTagType = (status) => {
  if (status === \'online\') return \'success\'
  if (status === \'patrol\') return \'primary\'
  return \'info\'
}

const getStatusText = (status) => {
  if (status === \'online\') return \'在线\'
  if (status === \'patrol\') return \'巡查\'
  return \'离线\'
}

const getEventStatusTag = (st) => {
  if (st === \'受理\') return \'primary\'
  if (st === \'办结\') return \'success\'
  return \'info\'
}

const getTeamRoleTag = (role) => {
  if (role === \'网格长\') return \'danger\'
  if (role === \'社区民警\') return \'primary\'
  if (role === \'专职网格员\') return \'success\'
  return \'warning\'
}

let parentAppMain = null
let origPadding = \'\'
let origOverflow = \'\'

onMounted(() => {
  parentAppMain = document.querySelector(\'.app-main\')
  if (parentAppMain) {
    origPadding = parentAppMain.style.padding
    origOverflow = parentAppMain.style.overflow
    parentAppMain.style.padding = \'0px\'
    parentAppMain.style.overflow = \'hidden\'
  }
  refreshAll()
  fetchTeamList()
  initMap()
})

onBeforeUnmount(() => {
  if (parentAppMain) {
    try {
      parentAppMain.style.padding = origPadding
      parentAppMain.style.overflow = origOverflow
    } catch (e) {}
  }
  if (currentWmsLayer && aMapInstance) {
    try { aMapInstance.remove(currentWmsLayer) } catch (e) {}
    currentWmsLayer = null
  }
  if (aMapInstance) {
    try { aMapInstance.destroy() } catch (e) {}
    aMapInstance = null
  }
})
</script>

<style scoped>
.gis-survey-page {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background-color: #f0f2f5;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

/* 1. 地图全屏底图 */
.full-map-container {
  width: 100%;
  height: 100%;
  position: absolute;
  top: 0;
  left: 0;
  z-index: 1;
}

/* 2. 左上角复合搜索条 */
.top-search-bar {
  position: absolute;
  top: 16px;
  left: 16px;
  z-index: 25;
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  border: 1px solid #dcdfe6;
  padding: 4px;
  width: clamp(220px, 18vw, 320px);
}
.search-type-select {
  width: 72px;
}
.search-input {
  flex: 1;
}
.search-input :deep(.el-input__wrapper) {
  box-shadow: none !important;
}
.search-btn {
  background-color: #0984f9;
  border-color: #0984f9;
  border-radius: 6px;
  margin-left: 4px;
  padding: 8px 12px;
}

/* 3. 顶部中央悬浮双吊绳指标胶囊 */
.top-center-capsule {
  position: absolute;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 30;
  display: flex;
  flex-direction: column;
  align-items: center;
  white-space: nowrap;
}
.capsule-lanyard {
  width: 2px;
  height: 8px;
  background: #0984f9;
  position: absolute;
  top: -8px;
}
.capsule-lanyard.left { left: 40px; }
.capsule-lanyard.right { right: 40px; }

.capsule-box {
  display: flex;
  align-items: center;
  gap: 12px;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(8px);
  border: 1px solid #0984f9;
  border-radius: 20px;
  padding: 4px 14px;
  box-shadow: 0 4px 14px rgba(9, 132, 249, 0.25);
  cursor: pointer;
  transition: all 0.2s ease;
}
.capsule-box:hover {
  transform: scale(1.02);
}
.capsule-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}
.capsule-label {
  color: #475569;
  font-weight: 500;
}
.capsule-val {
  font-size: 15px;
  font-weight: 700;
}
.capsule-total {
  font-size: 11px;
  color: #94a3b8;
}
.capsule-divider {
  width: 1px;
  height: 16px;
  background: #cbd5e1;
}

/* 4. 右上角导航条 */
.top-right-nav {
  position: absolute;
  top: 16px;
  right: 16px;
  z-index: 25;
  display: flex;
  align-items: center;
  gap: 8px;
}
.nav-btn-group {
  display: flex;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  border: 1px solid #dcdfe6;
  overflow: hidden;
}
.nav-item {
  padding: 7px 12px;
  font-size: 13px;
  font-weight: 500;
  color: #334155;
  cursor: pointer;
  border-right: 1px solid #f1f5f9;
  transition: all 0.2s;
  white-space: nowrap;
}
.nav-item:last-child {
  border-right: none;
}
.nav-item:hover, .nav-item.active {
  background-color: #0984f9;
  color: #ffffff;
}

/* 响应式断点适配小屏（<= 1280px） */
@media screen and (max-width: 1280px) {
  .top-search-bar {
    width: 210px;
    padding: 2px 4px;
  }
  .search-type-select {
    width: 65px;
  }
  .nav-item {
    padding: 6px 8px;
    font-size: 12px;
  }
  .capsule-box {
    padding: 3px 10px;
    gap: 8px;
  }
  .capsule-label {
    font-size: 11px;
  }
}

/* 窄屏适配（<= 1100px）隐藏胶囊次要文字或自适应微调 */
@media screen and (max-width: 1100px) {
  .top-center-capsule {
    top: 64px;
    left: 16px;
    transform: none;
    z-index: 22;
  }
  .capsule-lanyard {
    display: none;
  }
}
.capsule-box:hover {
  transform: scale(1.02);
}
.capsule-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}
.capsule-label {
  color: #475569;
  font-weight: 500;
}
.capsule-val {
  font-size: 16px;
  font-weight: 700;
}
.capsule-total {
  font-size: 12px;
  color: #94a3b8;
}
.capsule-divider {
  width: 1px;
  height: 18px;
  background: #cbd5e1;
}
.online-pulse {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 rgba(16, 185, 129, 0.7);
  animation: pulse 1.8s infinite;
}
@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.7); }
  70% { box-shadow: 0 0 0 8px rgba(16, 185, 129, 0); }
  100% { box-shadow: 0 0 0 0 rgba(16, 185, 129, 0); }
}

/* 4. 右上角导航条与层级开关 */
.top-right-bar {
  position: absolute;
  top: 16px;
  right: 16px;
  z-index: 25;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
}
.module-nav-pills {
  display: flex;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(8px);
  border-radius: 8px;
  padding: 4px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  border: 1px solid #e2e8f0;
}
.nav-pill {
  padding: 6px 14px;
  font-size: 13px;
  font-weight: 600;
  color: #475569;
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s;
}
.nav-pill:hover {
  color: #0984f9;
}
.nav-pill.active {
  background: #0984f9;
  color: #ffffff;
}
.district-level-pills {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 24px;
  padding: 4px 6px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  border: 1px solid #dcdfe6;
}
.level-pill {
  padding: 5px 14px;
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  cursor: pointer;
  border-radius: 18px;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  user-select: none;
}
.level-pill:hover {
  color: #0284c7;
}
.level-pill.active {
  background: #e0f2fe;
  color: #0284c7;
  font-weight: 700;
}

/* 5. 左侧主控制面板 */
.left-main-panel {
  position: absolute;
  top: 76px;
  left: 16px;
  bottom: 20px;
  width: 420px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
  border-radius: 8px;
  box-shadow: 0 6px 24px rgba(0, 0, 0, 0.12);
  border: 1px solid #e2e8f0;
  z-index: 20;
  display: flex;
  flex-direction: column;
  transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.left-main-panel.collapsed {
  transform: translateX(calc(-100% - 18px));
  box-shadow: none;
  background: transparent;
  border-color: transparent;
}
.panel-collapse-trigger {
  position: absolute;
  top: 10px;
  right: -12px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #0984f9;
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(9, 132, 249, 0.4);
  z-index: 45;
  font-size: 12px;
  transition: all 0.2s ease;
  pointer-events: auto;
}
.left-main-panel.collapsed .panel-collapse-trigger {
  right: -32px;
  width: 32px;
  height: 48px;
  border-radius: 0 8px 8px 0;
  box-shadow: 2px 2px 8px rgba(0, 0, 0, 0.15);
}
.panel-inner {
  padding: 12px 14px;
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* Tabs */
.panel-tabs {
  display: flex;
  background: #f1f5f9;
  border-radius: 6px;
  padding: 3px;
  margin-bottom: 12px;
}
.tab-item {
  flex: 1;
  text-align: center;
  padding: 6px 0;
  font-size: 13px;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}
.tab-item.active {
  background: #ffffff;
  color: #0984f9;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

/* 地区筛选 */
.area-filter-box {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px;
  margin-bottom: 12px;
}
.filter-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.filter-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
  display: flex;
  align-items: center;
  gap: 4px;
}
.area-selects-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
}

/* 辖区概况卡片 */
.tab-content {
  flex: 1;
  overflow-y: auto;
}
.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 8px;
  border-left: 3px solid #0984f9;
  padding-left: 6px;
}
.sub-tip {
  font-size: 11px;
  color: #94a3b8;
  font-weight: normal;
}
.metrics-grid-2x3 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.metrics-grid-1x2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-bottom: 14px;
}
.metric-card {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 10px 12px;
  cursor: pointer;
  transition: all 0.2s;
}
.metric-card:hover {
  background: #f1f5f9;
  border-color: #cbd5e1;
  transform: translateY(-1px);
}
.m-icon {
  width: 36px;
  height: 36px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}
.icon-blue { background: #e0f2fe; color: #0284c7; }
.icon-red { background: #fee2e2; color: #ef4444; }
.icon-purple { background: #f3e8ff; color: #9333ea; }
.icon-orange { background: #ffedd5; color: #ea580c; }
.icon-cyan { background: #cffafe; color: #0891b2; }
.icon-amber { background: #fef3c7; color: #d97706; }
.icon-navy { background: #e2e8f0; color: #1e293b; }
.icon-emerald { background: #d1fae5; color: #059669; }

.m-data .m-val {
  font-size: 16px;
  font-weight: 700;
  line-height: 1.2;
}
.m-data .m-lbl {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}
.full-btn-team {
  width: 100%;
  background-color: #0984f9;
  border-color: #0984f9;
  padding: 10px 0;
  border-radius: 6px;
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(9, 132, 249, 0.3);
}

/* 事件 Tab */
.event-stats-bar {
  display: flex;
  justify-content: space-around;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 8px 0;
  margin-bottom: 10px;
}
.estat-item {
  display: flex;
  align-items: center;
  gap: 6px;
}
.estat-tag {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 4px;
  color: #fff;
}
.tag-blue { background: #0984f9; }
.tag-green { background: #10b981; }
.tag-gray { background: #94a3b8; }
.estat-num {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.district-event-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
  margin-bottom: 12px;
}
.dist-cell {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  padding: 6px 2px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
}
.dist-cell:hover, .dist-cell.active {
  background: #eff6ff;
  border-color: #0984f9;
  color: #0984f9;
}
.dist-cell .dname {
  font-size: 11px;
  color: #475569;
}
.dist-cell .dcnt {
  font-size: 13px;
  font-weight: 700;
  color: #0f172a;
}
.dist-cell.active .dname, .dist-cell.active .dcnt {
  color: #0984f9;
}

.event-card-item {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.event-card-item:hover, .event-card-item.active {
  background: #eff6ff;
  border-color: #0984f9;
}
.ev-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}
.ev-title {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
  max-width: 280px;
}
.ev-meta {
  display: flex;
  gap: 8px;
  font-size: 11px;
  color: #64748b;
  margin-bottom: 4px;
}
.ev-code {
  color: #0984f9;
}
.ev-addr {
  font-size: 11px;
  color: #94a3b8;
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 网格员 Tab */
.staff-filter-row {
  margin-bottom: 10px;
}
.staff-card-item {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.staff-card-item:hover, .staff-card-item.active {
  background: #eff6ff;
  border-color: #0984f9;
}
.st-avatar-wrap {
  position: relative;
}
.st-status-badge {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  border: 2px solid #fff;
}
.st-status-badge.online { background: #10b981; }
.st-status-badge.patrol { background: #0984f9; }
.st-status-badge.offline { background: #94a3b8; }

.st-main-info {
  flex: 1;
  min-width: 0;
}
.st-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 3px;
}
.st-name {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}
.st-sub-row {
  display: flex;
  gap: 12px;
  font-size: 11px;
  color: #64748b;
  margin-bottom: 2px;
}
.st-loc-row {
  font-size: 11px;
  color: #94a3b8;
}

/* 6. 右下角工具栏 */
.map-floating-toolbox {
  position: absolute;
  bottom: 24px;
  right: 24px;
  z-index: 25;
  display: flex;
  gap: 8px;
}
.tool-btn {
  background: #ffffff;
  border: 1px solid #dcdfe6;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  color: #334155;
  font-size: 15px;
}
.tool-btn:hover {
  color: #0984f9;
  border-color: #0984f9;
}

/* 7. 右侧事件详情悬浮卡片 */
.event-floating-detail-card {
  position: absolute;
  top: 72px;
  right: 16px;
  width: 360px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.16);
  border: 1px solid #e2e8f0;
  z-index: 28;
  overflow: hidden;
}
.ef-header {
  background: #0984f9;
  color: #ffffff;
  padding: 10px 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.ef-title {
  font-size: 14px;
  font-weight: 700;
  max-width: 300px;
}
.ef-close {
  cursor: pointer;
  font-size: 16px;
}
.ef-body {
  padding: 14px;
  font-size: 12px;
  color: #334155;
}
.ef-status-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.ef-time {
  font-size: 11px;
  color: #94a3b8;
  margin-left: auto;
}
.ef-row {
  margin-bottom: 6px;
  line-height: 1.5;
}
.ef-row .k {
  color: #64748b;
}
.ef-desc {
  margin-top: 8px;
  padding: 8px;
  background: #f8fafc;
  border-radius: 4px;
  line-height: 1.6;
}
.ef-footer {
  padding: 10px 14px;
  background: #f8fafc;
  border-top: 1px solid #f1f5f9;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 8. 抽屉内部 */
.staff-drawer-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.drawer-header-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 8px;
}
.dh-name {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 4px;
}
.dh-tags {
  display: flex;
  gap: 6px;
}
.work-metrics-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
}
.wmetric-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px;
  text-align: center;
}
.wval {
  font-size: 18px;
  font-weight: 700;
  color: #0984f9;
}
.wlbl {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}
.track-log-tip {
  margin-top: 14px;
}
.drawer-actions-bar {
  display: flex;
  gap: 10px;
  margin-top: 12px;
}

/* 工具样式 */
.text-ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.text-blue { color: #0284c7; }
.text-danger { color: #ef4444; }
.text-purple { color: #9333ea; }
.text-orange { color: #ea580c; }
.text-cyan { color: #0891b2; }
.text-amber { color: #d97706; }
.text-navy { color: #1e293b; }
.text-green { color: #10b981; }
</style>

<style>
/* 确保本动态地图页面所在的若依内容区完全贴边无留白、无滚动条 */
.app-main:has(.gis-survey-page) {
  padding: 0 !important;
  overflow: hidden !important;
}
.fixed-header + .app-main:has(.gis-survey-page) {
  margin-top: 34px !important;
}
</style>
', '0', '0', NULL, 'pc', NULL, 'admin', '2026-11-26 01:57:32', '', '2026-11-26 02:22:47', NULL, NULL, 'dynamic', 1, NULL) ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `page_code` = VALUES(`page_code`), `page_name` = VALUES(`page_name`), `page_description` = VALUES(`page_description`), `requirement_understanding` = VALUES(`requirement_understanding`), `auto_demo_requirement` = VALUES(`auto_demo_requirement`), `auto_demo_vue_source` = VALUES(`auto_demo_vue_source`), `vue_source` = VALUES(`vue_source`), `is_customized` = VALUES(`is_customized`), `status` = VALUES(`status`), `model_id` = VALUES(`model_id`), `terminal_type` = VALUES(`terminal_type`), `page_category` = VALUES(`page_category`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `remark` = VALUES(`remark`), `page_function_type` = VALUES(`page_function_type`), `page_type` = VALUES(`page_type`), `version` = VALUES(`version`), `binding_json` = VALUES(`binding_json`);

-- 4. 页面注册: sys_lc_page_registry (包含主应用与子应用双路由)
INSERT INTO `sys_lc_page_registry` (`id`, `page_code`, `route_path`, `current_version`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `model_id`, `terminal_type`, `page_category`) VALUES (399100000000000000, 'test_staff_map', '/dynamic/lc_grid_grev/test_staff_map', 'v1.0.18', '0', '', '2026-11-26 01:10:51', '', '2026-11-26 13:42:22', NULL, NULL, 'pc', NULL) ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `page_code` = VALUES(`page_code`), `route_path` = VALUES(`route_path`), `current_version` = VALUES(`current_version`), `status` = VALUES(`status`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `remark` = VALUES(`remark`), `model_id` = VALUES(`model_id`), `terminal_type` = VALUES(`terminal_type`), `page_category` = VALUES(`page_category`);
INSERT INTO `sys_lc_page_registry` (`id`, `page_code`, `route_path`, `current_version`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `model_id`, `terminal_type`, `page_category`) VALUES (399100000000001000, 'test_staff_map', '/app/bpr5sb/dynamic/lc_grid_grev/test_staff_map', 'v1.0.18', '0', '', '2026-11-26 01:10:51', '', '2026-11-26 13:42:22', NULL, NULL, 'pc', NULL) ON DUPLICATE KEY UPDATE `id` = VALUES(`id`), `page_code` = VALUES(`page_code`), `route_path` = VALUES(`route_path`), `current_version` = VALUES(`current_version`), `status` = VALUES(`status`), `create_by` = VALUES(`create_by`), `create_time` = VALUES(`create_time`), `update_by` = VALUES(`update_by`), `update_time` = VALUES(`update_time`), `remark` = VALUES(`remark`), `model_id` = VALUES(`model_id`), `terminal_type` = VALUES(`terminal_type`), `page_category` = VALUES(`page_category`);

-- 5. 页面菜单挂载: sys_menu (挂载至已有【社区网格事件管理系统】ID: 218 下)
-- 清理之前临时生成的【网格治理】独立目录
DELETE FROM sys_menu WHERE id = 399100000000000010;
DELETE FROM sys_role_menu WHERE menu_id = 399100000000000010;

-- 确定父级菜单ID：优先使用截图中的 218（社区网格事件管理系统）
SET @parent_id = (SELECT id FROM sys_menu WHERE id = 218 OR menu_name LIKE '%社区网格事件%' LIMIT 1);
SET @target_parent = IFNULL(@parent_id, 218);

-- 插入/更新【网格人员一张图】子菜单
INSERT INTO sys_menu (
  id, menu_name, parent_id, order_num, path, component, query, 
oute_name, 
  is_frame, is_cache, menu_type, isible, status, perms, icon, create_by, 
  create_time, 
emark, display_range, is_mobile
) VALUES (
  399100000000000011, '网格人员一张图', @target_parent, 1, '/dynamic/lc_grid_grev/test_staff_map', 
  'lowCode/dynamicPage/renderer', NULL, 'test_staff_map', 1, 0, 'C', '0', '0', 
  'lc_grid_grev:test_staff_map:list', 'chart', 'admin', NOW(), '网格人员一张图动态页面', '0', '1'
) ON DUPLICATE KEY UPDATE 
  menu_name = VALUES(menu_name), 
  parent_id = VALUES(parent_id), 
  order_num = VALUES(order_num), 
  path = VALUES(path), 
  component = VALUES(component), 
  icon = VALUES(icon),
  status = '0',
  isible = '0';

-- 为超级管理员(role_id=1)赋权
INSERT IGNORE INTO sys_role_menu (
ole_id, menu_id) VALUES (1, 399100000000000011);

-- ========================================================
-- 核心绑定: 将页面源码与路由全面绑定到 model_id = 382757541630840832
-- ========================================================
SET @target_model_id = 382757541630840832;
SET @target_cat_id = (SELECT category_id FROM sys_lc_model_table WHERE id = @target_model_id LIMIT 1);
SET @target_table_name = (SELECT 	able_name FROM sys_lc_model_table WHERE id = @target_model_id LIMIT 1);

UPDATE sys_lc_page_source 
SET model_id = @target_model_id, page_category = @target_cat_id 
WHERE page_code = 'test_staff_map';

UPDATE sys_lc_page_registry 
SET model_id = @target_model_id, page_category = @target_cat_id 
WHERE page_code = 'test_staff_map';
