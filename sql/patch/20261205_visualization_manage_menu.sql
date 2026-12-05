-- ============================================================
-- 可视化页面管理菜单补丁脚本 (适用于主库与各微应用库)
-- 执行目标：主库及所有业务子库
-- 日期：2026-12-05
-- 说明：
--   1. “可视化页面”(visualization_pages) 为页面菜单，渲染可视化页面管理列表，
--      component 必须精确到 index，否则前端 loadView 无法匹配组件导致空白。
--   2. “独立可视化页面”(visualization_standalone) 同样为页面菜单，
--      仅展示未关联业务模型的页面，可单独新增并设计开发。
--   3. 未关联模块页面在线编译发布后的菜单，由后端自动创建
--      “可视化页面导航”(visualization_page_nav) 目录承载。
-- ============================================================

-- 1. 可视化页面管理（全量列表）
INSERT INTO `sys_menu` (
  `id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `icon`, `create_by`, `create_time`, `remark`
) VALUES (
  382084635275956224, '可视化页面', 5, 14, 'visualization_pages', 'visualization/list/index', 'VisualizationPages', 1, 0, 'C', '0', '0', 'el-icon-Grid', 'admin', NOW(), '可视化页面管理（分页列表/增删改查/设计开发）'
) ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`),
  `component` = VALUES(`component`),
  `route_name` = VALUES(`route_name`),
  `menu_type` = VALUES(`menu_type`),
  `visible` = VALUES(`visible`),
  `status` = VALUES(`status`),
  `remark` = VALUES(`remark`);

-- 2. 独立可视化页面管理（仅未关联业务模块的页面）
INSERT INTO `sys_menu` (
  `id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `icon`, `create_by`, `create_time`, `remark`
) VALUES (
  382084635275956225, '独立可视化页面', 5, 91, 'visualization_standalone', 'visualization/list/index', 'VisualizationStandalone', 1, 0, 'C', '0', '0', 'el-icon-Grid', 'admin', NOW(), '独立可视化页面管理（仅未关联业务模块的页面）'
) ON DUPLICATE KEY UPDATE
  `menu_name` = VALUES(`menu_name`),
  `component` = VALUES(`component`),
  `route_name` = VALUES(`route_name`),
  `menu_type` = VALUES(`menu_type`),
  `visible` = VALUES(`visible`),
  `status` = VALUES(`status`),
  `remark` = VALUES(`remark`);

-- 3. 为超级管理员角色授权
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1, 382084635275956224);
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1, 382084635275956225);
