SET NAMES utf8mb4;
USE `base-ry`;
-- ==============================================================================
-- 全套可视化组件数据服务标准化配置 SQL
-- 覆盖：图表组件、流程与规则组件、图谱与图分析组件、数据列表组件
-- ==============================================================================

-- 1. 图表类：雷达评估图服务 (chart_radar_eval_stat)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000001,
  '图表-雷达评估图服务',
  'chart_radar_eval_stat',
  '2',
  'SELECT \'技术研发\' AS name, 95 AS value, 100 AS max UNION ALL SELECT \'架构设计\' AS name, 90 AS value, 100 AS max UNION ALL SELECT \'AI工程化\' AS name, 88 AS value, 100 AS max UNION ALL SELECT \'团队协作\' AS name, 92 AS value, 100 AS max UNION ALL SELECT \'项目交付\' AS name, 86 AS value, 100 AS max',
  '0',
  '支撑雷达图组件多维能力评估'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 2. 图表类：分布散点图服务 (chart_scatter_sample_stat)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000002,
  '图表-分布散点图服务',
  'chart_scatter_sample_stat',
  '2',
  'SELECT 12.5 AS x, 85.2 AS y UNION ALL SELECT 15.0 AS x, 89.0 AS y UNION ALL SELECT 18.2 AS x, 92.5 AS y UNION ALL SELECT 22.0 AS x, 96.0 AS y UNION ALL SELECT 25.5 AS x, 104.2 AS y UNION ALL SELECT 28.0 AS x, 112.0 AS y UNION ALL SELECT 32.5 AS x, 125.8 AS y',
  '0',
  '支撑散点图组件样本相关性分布'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 3. 流程与规则类：工作流进度服务 (flow_audit_progress)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000003,
  '流程-工作流进度服务',
  'flow_audit_progress',
  '2',
  'SELECT \'提交申请\' AS name, \'done\' AS status, \'09:30\' AS time UNION ALL SELECT \'部门主管审核\' AS name, \'done\' AS status, \'10:45\' AS time UNION ALL SELECT \'财务总监复核\' AS name, \'active\' AS status, \'14:20\' AS time UNION ALL SELECT \'分管领导签发\' AS name, \'pending\' AS status, \'\' AS time UNION ALL SELECT \'办结归档\' AS name, \'pending\' AS status, \'\' AS time',
  '0',
  '支撑工作流进度组件步骤状态'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 4. 流程与规则类：审核待办列表服务 (flow_task_todo_list)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000004,
  '流程-审核待办列表服务',
  'flow_task_todo_list',
  '2',
  'SELECT 1 AS id, \'[采购审批] 2026年度AI服务器集群采购\' AS title, \'紧急\' AS badge, \'加急\' AS level, \'张主管\' AS user, \'10分钟前\' AS time UNION ALL SELECT 2 AS id, \'[权限申请] 低代码平台生产集群发布权限\' AS title, \'重点\' AS badge, \'加急\' AS level, \'李工\' AS user, \'35分钟前\' AS time UNION ALL SELECT 3 AS id, \'[请假审核] 前端架构师带薪休假3天\' AS title, \'一般\' AS badge, \'一般\' AS level, \'王工\' AS user, \'2小时前\' AS time UNION ALL SELECT 4 AS id, \'[合同签署] 智慧城市数字化运营框架协议\' AS title, \'重点\' AS badge, \'加急\' AS level, \'刘总\' AS user, \'4小时前\' AS time',
  '0',
  '支撑待办审批任务列表组件'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 5. 流程与规则类：业务规则服务 (flow_rule_check_stat)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000005,
  '规则-业务规则执行状态',
  'flow_rule_check_stat',
  '2',
  'SELECT \'表单数据与权限安全联动规则\' AS ruleName, \'pass\' AS status, \'系统规则引擎自动对表单提交参数进行白名单校验、权限过滤与流转策略判定全部通过。\' AS `desc`',
  '0',
  '支撑业务规则卡片执行状态'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 6. 流程与规则类：空间资源网格服务 (flow_space_resource_grid)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000006,
  '流程-空间资源网格服务',
  'flow_space_resource_grid',
  '2',
  'SELECT 1 AS id, \'工位 A-01\' AS name, \'occupied\' AS status, \'张架构\' AS user UNION ALL SELECT 2 AS id, \'工位 A-02\' AS name, \'occupied\' AS status, \'李前端\' AS user UNION ALL SELECT 3 AS id, \'工位 A-03\' AS name, \'free\' AS status, \'\' AS user UNION ALL SELECT 4 AS id, \'工位 A-04\' AS name, \'occupied\' AS status, \'王后端\' AS user UNION ALL SELECT 5 AS id, \'工位 B-01\' AS name, \'free\' AS status, \'\' AS user UNION ALL SELECT 6 AS id, \'工位 B-02\' AS name, \'occupied\' AS status, \'赵算法\' AS user UNION ALL SELECT 7 AS id, \'工位 B-03\' AS name, \'free\' AS status, \'\' AS user UNION ALL SELECT 8 AS id, \'工位 B-04\' AS name, \'occupied\' AS status, \'孙测试\' AS user',
  '0',
  '支撑空间网格资源占用视图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 7. 流程与规则类：时间资源排程服务 (flow_time_schedule_list)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000007,
  '流程-时间资源排程服务',
  'flow_time_schedule_list',
  '2',
  'SELECT 1 AS id, \'数字化底座版本发布晨会\' AS name, \'09:30 - 10:30\' AS timeRange, \'5%\' AS `left`, \'30%\' AS width UNION ALL SELECT 2 AS id, \'可视化组件数据服务对齐评审\' AS name, \'14:00 - 16:00\' AS timeRange, \'45%\' AS `left`, \'35%\' AS width UNION ALL SELECT 3 AS id, \'低代码引擎自动化集成演练\' AS name, \'16:30 - 18:00\' AS timeRange, \'75%\' AS `left`, \'20%\' AS width',
  '0',
  '支撑时间资源甘特排程视图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 8. 图谱类：组织架构树服务 (graph_org_tree_dept)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000008,
  '图谱-组织架构树服务',
  'graph_org_tree_dept',
  '2',
  'SELECT id, dept_name AS name, parent_id, leader AS subtitle, \'核心\' AS badge FROM sys_dept WHERE del_flag = \'0\' ORDER BY order_num ASC',
  '0',
  '支撑组织架构与层级树'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 9. 图谱类：数据血缘追溯服务 (graph_data_lineage_trace)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000009,
  '图谱-数据血缘追溯服务',
  'graph_data_lineage_trace',
  '2',
  'SELECT \'t_user\' AS source, \'sys_user\' AS source_name, \'table\' AS source_type, \'m_user\' AS target, \'系统用户模型\' AS target_name, \'model\' AS target_type, \'映射\' AS label UNION ALL SELECT \'m_user\' AS source, \'系统用户模型\' AS source_name, \'model\' AS source_type, \'s_user\' AS target, \'用户分页服务\' AS target_name, \'service\' AS target_type, \'依赖\' AS label UNION ALL SELECT \'s_user\' AS source, \'用户分页服务\' AS source_name, \'service\' AS source_type, \'p_user\' AS target, \'用户管理视图\' AS target_name, \'page\' AS target_type, \'消费\' AS label UNION ALL SELECT \'t_dept\' AS source, \'sys_dept\' AS source_name, \'table\' AS source_type, \'m_dept\' AS target, \'部门组织模型\' AS target_name, \'model\' AS target_type, \'映射\' AS label UNION ALL SELECT \'m_dept\' AS source, \'部门组织模型\' AS source_name, \'model\' AS source_type, \'s_dept\' AS target, \'部门树数据服务\' AS target_name, \'service\' AS target_type, \'依赖\' AS label UNION ALL SELECT \'s_dept\' AS source, \'部门树数据服务\' AS source_name, \'service\' AS source_type, \'p_user\' AS target, \'用户管理视图\' AS target_name, \'page\' AS target_type, \'关联\' AS label',
  '0',
  '支撑元数据与数据血缘影响面分析'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 10. 图谱类：关系网络图服务 (graph_relation_network)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000010,
  '图谱-实体关系网络服务',
  'graph_relation_network',
  '2',
  'SELECT \'c1\' AS source, \'惠点点集团\' AS source_name, \'company\' AS source_type, \'c2\' AS target, \'智造工业机器人\' AS target_name, \'company\' AS target_type, \'全资控股\' AS label UNION ALL SELECT \'c1\' AS source, \'惠点点集团\' AS source_name, \'company\' AS source_type, \'c3\' AS target, \'AI与数字技术实验室\' AS target_name, \'company\' AS target_type, \'实际控制\' AS label UNION ALL SELECT \'p1\' AS source, \'张总(董事长)\' AS source_name, \'person\' AS source_type, \'c1\' AS target, \'惠点点集团\' AS target_name, \'company\' AS target_type, \'法人代表\' AS label UNION ALL SELECT \'p2\' AS source, \'李总(CTO)\' AS source_name, \'person\' AS source_type, \'c3\' AS target, \'AI与数字技术实验室\' AS target_name, \'company\' AS target_type, \'首席科学家\' AS label',
  '0',
  '支撑实体关联网络拓扑分析'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 11. 图谱类：桑基流向分析服务 (graph_sankey_flow)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000011,
  '图谱-桑基流向分析服务',
  'graph_sankey_flow',
  '2',
  'SELECT \'总销售收入\' AS source, \'线上电商\' AS target, 720 AS value UNION ALL SELECT \'总销售收入\' AS source, \'线下直营\' AS target, 380 AS value UNION ALL SELECT \'线上电商\' AS source, \'产品毛利\' AS target, 450 AS value UNION ALL SELECT \'线上电商\' AS source, \'运营成本\' AS target, 270 AS value UNION ALL SELECT \'线下直营\' AS source, \'产品毛利\' AS target, 230 AS value UNION ALL SELECT \'线下直营\' AS source, \'门店租金\' AS target, 150 AS value UNION ALL SELECT \'产品毛利\' AS source, \'企业净利润\' AS target, 420 AS value UNION ALL SELECT \'产品毛利\' AS source, \'再投资资金\' AS target, 260 AS value',
  '0',
  '支撑业务与资金流向桑基图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 12. 图谱类：因果鱼骨分析服务 (graph_fishbone_causes)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000012,
  '图谱-因果鱼骨分析服务',
  'graph_fishbone_causes',
  '2',
  'SELECT \'系统高并发响应延迟突增\' AS problem, \'人员 (Man)\' AS category, \'压测参数配置过大\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'人员 (Man)\' AS category, \'慢SQL审核流程遗漏\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'方法 (Method)\' AS category, \'缺乏多级缓存预热策略\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'方法 (Method)\' AS category, \'数据库表锁粒度过粗\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'机器 (Machine)\' AS category, \'磁盘IOPS达到瓶颈上限\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'机器 (Machine)\' AS category, \'JVM GC停顿时间过长\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'环境 (Environment)\' AS category, \'跨可用区网络抖动延迟\' AS cause_item UNION ALL SELECT \'系统高并发响应延迟突增\' AS problem, \'环境 (Environment)\' AS category, \'突发秒杀流量峰值冲击\' AS cause_item',
  '0',
  '支撑质量根因追溯鱼骨图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 13. 图谱类：实体画像径向图服务 (graph_radial_tree_asset)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000013,
  '图谱-实体画像径向图服务',
  'graph_radial_tree_asset',
  '2',
  'SELECT 1 AS id, \'2026年度战略框架\' AS name, \'战略合作\' AS category UNION ALL SELECT 2 AS id, \'智慧园区二期工程\' AS name, \'战略合作\' AS category UNION ALL SELECT 3 AS id, \'已回款 4800 万元\' AS name, \'财务开票\' AS category UNION ALL SELECT 4 AS id, \'AAA 级授信认证\' AS name, \'财务开票\' AS category UNION ALL SELECT 5 AS id, \'张副总裁 (决策人)\' AS name, \'关键人脉\' AS category UNION ALL SELECT 6 AS id, \'李总工 (技术选型)\' AS name, \'关键人脉\' AS category',
  '0',
  '支撑360度实体画像同心圆图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 14. 图谱类：股权穿透聚类图服务 (graph_cluster_equity)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000014,
  '图谱-股权穿透聚类图服务',
  'graph_cluster_equity',
  '2',
  'SELECT \'1\' AS id, \'惠点点集团控股\' AS label, \'head\' AS cluster, 1 AS isCore, NULL AS source, 0 AS percent UNION ALL SELECT \'2\' AS id, \'金控未来投资\' AS label, \'finance\' AS cluster, 0 AS isCore, \'1\' AS source, 100 AS percent UNION ALL SELECT \'3\' AS id, \'智造机器人装备\' AS label, \'industry\' AS cluster, 0 AS isCore, \'1\' AS source, 72 AS percent UNION ALL SELECT \'4\' AS id, \'数智低代码实验室\' AS label, \'technology\' AS cluster, 0 AS isCore, \'1\' AS source, 100 AS percent UNION ALL SELECT \'5\' AS id, \'离岸数字供应链\' AS label, \'overseas\' AS cluster, 0 AS isCore, \'1\' AS source, 85 AS percent',
  '0',
  '支撑股权穿透与实体聚类图谱'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 15. 图谱类：推进流水线服务 (graph_pipeline_steps)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000015,
  '图谱-推进流水线状态服务',
  'graph_pipeline_steps',
  '2',
  'SELECT \'1\' AS id, \'01. 源码检测\' AS stage, \'Sonar 代码质量门禁扫描\' AS title, \'success\' AS status, \'45秒\' AS duration UNION ALL SELECT \'2\' AS id, \'02. 单元测试\' AS stage, \'Maven 自动化回归测试\' AS title, \'success\' AS status, \'2分10秒\' AS duration UNION ALL SELECT \'3\' AS id, \'03. 镜像打包\' AS stage, \'Docker 容器多架构构建\' AS title, \'success\' AS status, \'1分25秒\' AS duration UNION ALL SELECT \'4\' AS id, \'04. 安全巡检\' AS stage, \'依赖安全与容器漏洞排查\' AS title, \'running\' AS status, \'运行中 30s\' AS duration UNION ALL SELECT \'5\' AS id, \'05. 预发部署\' AS stage, \'K8s 生产模拟集群部署\' AS title, \'pending\' AS status, \'待触发\' AS duration',
  '0',
  '支撑业务推进交付流水线图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 16. 图谱类：干线飞线图服务 (graph_flyline_routes)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000016,
  '图谱-干线飞线调度服务',
  'graph_flyline_routes',
  '2',
  'SELECT \'北京总部\' AS from_name, 116.4074 AS from_lng, 39.9042 AS from_lat, \'上海中心\' AS to_name, 121.4737 AS to_lng, 31.2304 AS to_lat, 120 AS value UNION ALL SELECT \'北京总部\' AS from_name, 116.4074 AS from_lng, 39.9042 AS from_lat, \'深圳研发\' AS to_name, 114.0579 AS to_lng, 22.5431 AS to_lat, 95 AS value UNION ALL SELECT \'深圳研发\' AS from_name, 114.0579 AS from_lng, 22.5431 AS from_lat, \'成都中心\' AS to_name, 104.0668 AS to_lng, 30.5728 AS to_lat, 68 AS value',
  '0',
  '支撑供应链物流调度飞线图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 17. 图谱类：空间热力密度服务 (graph_space_heatmap)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000017,
  '图谱-空间热力密度服务',
  'graph_space_heatmap',
  '2',
  'SELECT 116.3974 AS lng, 39.9092 AS lat, 95 AS count UNION ALL SELECT 116.4174 AS lng, 39.9192 AS lat, 88 AS count UNION ALL SELECT 116.4674 AS lng, 39.9142 AS lat, 120 AS count UNION ALL SELECT 116.3104 AS lng, 39.9822 AS lat, 135 AS count UNION ALL SELECT 116.4864 AS lng, 39.9982 AS lat, 125 AS count',
  '0',
  '支撑城市空间业务热力密度图'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);

-- 18. 图谱类：S2 多维交叉透视表服务 (graph_pivot_sales)
INSERT INTO `sys_lc_data_service` (`id`, `name`, `code`, `type`, `custom_sql`, `status`, `remark`)
VALUES (
  399200000000000018,
  '图谱-多维交叉透视表服务',
  'graph_pivot_sales',
  '2',
  'SELECT \'北京市\' AS province, \'海淀区\' AS city, \'智能硬件\' AS category, 1250 AS sales, 380 AS profit UNION ALL SELECT \'北京市\' AS province, \'海淀区\' AS city, \'云原生服务\' AS category, 1820 AS sales, 720 AS profit UNION ALL SELECT \'上海市\' AS province, \'浦东新区\' AS city, \'智能硬件\' AS category, 1680 AS sales, 490 AS profit UNION ALL SELECT \'广东省\' AS province, \'深圳市\' AS city, \'云原生服务\' AS category, 1950 AS sales, 790 AS profit',
  '0',
  '支撑多维业务交叉分析指标透视表'
) ON DUPLICATE KEY UPDATE `custom_sql` = VALUES(`custom_sql`), `name` = VALUES(`name`);


DELETE FROM sys_visualization_template WHERE id = 'vis_all_components_demo';
INSERT INTO sys_visualization_template (id, template_id, module_id, name, is_pc, is_template, page_name, show_type, configs, create_by, remark)
VALUES ('vis_all_components_demo', 'vis_all_components_demo', 'visualization', '全景可视化组件矩阵看板', 1, 1, 'all_components_matrix', 1, '{"html": [{"id": "c_chart_bar", "nameDisplay": "部门人员柱状图", "displayType": "barchart", "x": 0, "y": 0, "w": 12, "h": 6, "span": 12, "title": "部门人员统计 (柱状图)", "dataConfig": {"type": "api", "url": "chart_dept_user_stat", "categoryField": "dept_name", "series": [{"field": "user_count", "name": "人员总数"}]}}, {"id": "c_chart_line", "nameDisplay": "部门人员折线图", "displayType": "linechart", "x": 12, "y": 0, "w": 12, "h": 6, "span": 12, "title": "人员增长趋势 (折线图)", "dataConfig": {"type": "api", "url": "chart_dept_user_stat", "categoryField": "dept_name", "series": [{"field": "user_count", "name": "人员统计"}]}}, {"id": "c_chart_pie", "nameDisplay": "部门分布饼图", "displayType": "piechart", "x": 0, "y": 6, "w": 8, "h": 6, "span": 8, "title": "人员分布 (饼图)", "dataConfig": {"type": "api", "url": "chart_dept_user_stat", "categoryField": "dept_name", "valueField": "user_count"}}, {"id": "c_chart_radar", "nameDisplay": "综合能力雷达图", "displayType": "radar", "x": 8, "y": 6, "w": 8, "h": 6, "span": 8, "title": "系统效能评估 (雷达图)", "dataConfig": {"type": "api", "url": "chart_radar_eval_stat", "categoryField": "dimension", "valueField": "score"}}, {"id": "c_chart_scatter", "nameDisplay": "绩效散点图", "displayType": "scatter", "x": 16, "y": 6, "w": 8, "h": 6, "span": 8, "title": "研发效率散点分布 (散点图)", "dataConfig": {"type": "api", "url": "chart_scatter_sample_stat", "xField": "x_val", "yField": "y_val"}}, {"id": "c_flow_audit", "nameDisplay": "发布审核流程", "displayType": "audit", "x": 0, "y": 12, "w": 12, "h": 5, "span": 12, "title": "版本发布工作流进度", "dataConfig": {"type": "api", "url": "flow_audit_progress"}}, {"id": "c_flow_task", "nameDisplay": "待办审批列表", "displayType": "task", "x": 12, "y": 12, "w": 12, "h": 5, "span": 12, "title": "待办审批任务", "dataConfig": {"type": "api", "url": "flow_task_todo_list"}}, {"id": "c_flow_rule", "nameDisplay": "业务校验规则", "displayType": "rule", "x": 0, "y": 17, "w": 8, "h": 5, "span": 8, "title": "数据质量校验规则", "dataConfig": {"type": "api", "url": "flow_rule_check_stat"}}, {"id": "c_flow_space", "nameDisplay": "机房机架空间", "displayType": "spaceResource", "x": 8, "y": 17, "w": 8, "h": 5, "span": 8, "title": "服务器机架负载网格", "dataConfig": {"type": "api", "url": "flow_space_resource_grid"}}, {"id": "c_flow_time", "nameDisplay": "系统运维排程", "displayType": "timeResource", "x": 16, "y": 17, "w": 8, "h": 5, "span": 8, "title": "运维巡检时间排程", "dataConfig": {"type": "api", "url": "flow_time_schedule_list"}}, {"id": "c_graph_orgtree", "nameDisplay": "组织架构树", "displayType": "orgtree", "x": 0, "y": 22, "w": 12, "h": 7, "span": 12, "title": "组织架构层级树 (G6)", "dataConfig": {"type": "api", "url": "graph_org_tree_dept"}}, {"id": "c_graph_lineage", "nameDisplay": "数据全链路血缘", "displayType": "datalineage", "x": 12, "y": 22, "w": 12, "h": 7, "span": 12, "title": "数据全链路血缘追踪 (G6)", "dataConfig": {"type": "api", "url": "graph_data_lineage_trace"}}, {"id": "c_graph_relation", "nameDisplay": "业务实体关系网", "displayType": "relationgraph", "x": 0, "y": 29, "w": 12, "h": 7, "span": 12, "title": "企业关联关系网络 (G6)", "dataConfig": {"type": "api", "url": "graph_relation_network"}}, {"id": "c_graph_sankey", "nameDisplay": "能源流向桑基图", "displayType": "sankey", "x": 12, "y": 29, "w": 12, "h": 7, "span": 12, "title": "能耗流转桑基图 (G2)", "dataConfig": {"type": "api", "url": "graph_sankey_flow"}}, {"id": "c_graph_fishbone", "nameDisplay": "故障因果鱼骨图", "displayType": "fishbone", "x": 0, "y": 36, "w": 12, "h": 7, "span": 12, "title": "系统异常因果分析鱼骨图 (G6)", "dataConfig": {"type": "api", "url": "graph_fishbone_causes"}}, {"id": "c_graph_radial", "nameDisplay": "数字资产辐射树", "displayType": "radialtree", "x": 12, "y": 36, "w": 12, "h": 7, "span": 12, "title": "核心资产辐射发散树 (G6)", "dataConfig": {"type": "api", "url": "graph_radial_tree_asset"}}, {"id": "c_graph_cluster", "nameDisplay": "股权穿透聚类图", "displayType": "clustergraph", "x": 0, "y": 43, "w": 12, "h": 7, "span": 12, "title": "集团控股股权穿透聚类 (G6)", "dataConfig": {"type": "api", "url": "graph_cluster_equity"}}, {"id": "c_graph_pipeline", "nameDisplay": "CI/CD发布流水线", "displayType": "pipeline", "x": 12, "y": 43, "w": 12, "h": 7, "span": 12, "title": "CI/CD自动化构建流水线 (X6)", "dataConfig": {"type": "api", "url": "graph_pipeline_steps"}}, {"id": "c_graph_flyline", "nameDisplay": "物流链路飞线图", "displayType": "flylinemap", "x": 0, "y": 50, "w": 12, "h": 7, "span": 12, "title": "全国供应链调度飞线图 (L7)", "dataConfig": {"type": "api", "url": "graph_flyline_routes"}}, {"id": "c_graph_heatmap", "nameDisplay": "网点空间热力图", "displayType": "heatmap", "x": 12, "y": 50, "w": 12, "h": 7, "span": 12, "title": "智慧网点客流空间热力图 (L7)", "dataConfig": {"type": "api", "url": "graph_space_heatmap"}}, {"id": "c_graph_pivotsheet", "nameDisplay": "销售多维透视表", "displayType": "pivotsheet", "x": 0, "y": 57, "w": 24, "h": 7, "span": 24, "title": "多区域多品类交叉透视分析表 (S2)", "dataConfig": {"type": "api", "url": "graph_pivot_sales"}}, {"id": "c_datalist_staff", "nameDisplay": "员工数据列表", "displayType": "datalist", "x": 0, "y": 64, "w": 24, "h": 7, "span": 24, "title": "全国分部技术人员多维信息列表 (DataList)", "dataConfig": {"type": "api", "url": "staff_geo_list", "viewMode": "table", "pageSize": 10}}], "form": []}', 'admin', '全套四大类可视化组件（图表、流程规则、AntV图谱矩阵、数据列表）测试与效果预览模板');
