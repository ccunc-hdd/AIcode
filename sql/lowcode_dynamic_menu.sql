-- 插入低代码动态页面菜单 (挂载在低代码目录下)
-- 假设低代码目录 parent_id 为 120 (需要根据实际情况调整，默认取一个存在的或者设为顶极目录=0)
INSERT INTO `sys_menu` VALUES (2230, '动态页面管理', 5, 2, 'dynamicPage', 'lowCode/dynamicPage/index', '', 1, 0, 'C', '0', '0', 'system:dynamicPage:list', 'system', 'admin', sysdate(), '', null, '动态Vue页面管理入口');
