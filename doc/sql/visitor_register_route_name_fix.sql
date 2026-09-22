-- 修复超管访问 /system/visitorConfig/register 404
-- 原因：存在两个 path=register 的菜单，route_name 都空，生成同名路由 Register 冲突
-- 执行后请重新登录

UPDATE sys_menu
SET route_name = 'VisitorRegisterConfig', update_time = NOW()
WHERE id = 2100401000000000002
  AND (route_name IS NULL OR route_name = '' OR route_name = 'Register');

UPDATE sys_menu
SET route_name = 'PortalVisitorRegister', update_time = NOW()
WHERE id = 178877203173561605
  AND (route_name IS NULL OR route_name = '' OR route_name = 'Register');
