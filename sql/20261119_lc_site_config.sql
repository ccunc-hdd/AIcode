-- =============================================================
-- 多站点：站点配置项扩展（已有 sys_lc_site 表的库执行本脚本）
-- 执行库：应用库 db_e86enb（X-App-Id: e86enb）
-- 内容：站点显示名称 / 站点图标 / 主题色 / 标语 / 首页横幅
-- 说明：新环境直接执行 20261119_lc_site.sql（建表已含上述列），无需本脚本
-- =============================================================

ALTER TABLE `sys_lc_site`
  ADD COLUMN `display_name` varchar(100) DEFAULT NULL COMMENT '站点显示名称（展示在头/底/首页，默认同站点名称）' AFTER `site_name`,
  ADD COLUMN `site_icon` varchar(500) DEFAULT NULL COMMENT '站点图标（logo 图片地址或系统文件ID）' AFTER `display_name`,
  ADD COLUMN `theme_color` varchar(20) DEFAULT '#1677ff' COMMENT '站点主题色（#RRGGBB，生成页面主色）' AFTER `site_icon`,
  ADD COLUMN `slogan` varchar(200) DEFAULT NULL COMMENT '站点标语（首页横幅副标题）' AFTER `theme_color`,
  ADD COLUMN `banner_image` varchar(500) DEFAULT NULL COMMENT '首页横幅背景图（图片地址或系统文件ID）' AFTER `slogan`;
