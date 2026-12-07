package com.huidiandian.visualization.service;

import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import com.huidiandian.visualization.domain.vo.VisualizationMenuSyncResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 可视化页面菜单与动态源码同步服务
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Service
public class VisualizationMenuSyncService {

    private static final Logger log = LoggerFactory.getLogger(VisualizationMenuSyncService.class);

    private final JdbcTemplate jdbcTemplate;
    private final IModelMetadataAdapter modelMetadataAdapter;
    private final ISysMenuService menuService;
    private SysLcDynamicPageService dynamicPageService;

    public VisualizationMenuSyncService(JdbcTemplate jdbcTemplate,
                                       IModelMetadataAdapter modelMetadataAdapter,
                                       ISysMenuService menuService) {
        this.jdbcTemplate = jdbcTemplate;
        this.modelMetadataAdapter = modelMetadataAdapter;
        this.menuService = menuService;
    }

    @Autowired(required = false)
    public void setDynamicPageService(SysLcDynamicPageService dynamicPageService) {
        this.dynamicPageService = dynamicPageService;
    }

    /**
     * 同步创建或更新页面菜单，并写入本地工程目录与低代码数据表
     *
     * @param template 可视化设计模板
     * @param sfcCode  编译好的 Vue 3 SFC 单文件代码
     * @return 同步结果 VO
     */
    @Transactional(rollbackFor = Exception.class)
    public VisualizationMenuSyncResultVO syncMenuAndPageSource(SysVisualizationTemplate template, String sfcCode) {
        VisualizationMenuSyncResultVO result = new VisualizationMenuSyncResultVO();
        if (template == null) {
            return result;
        }

        // 1. 规范化页面编码与名称
        String pageNameRaw = template.getPageName();
        if (StringUtils.isEmpty(pageNameRaw)) {
            pageNameRaw = "page_" + (template.getId() != null ? template.getId().substring(0, Math.min(8, template.getId().length())) : "new");
        }
        String pageCode = pageNameRaw.replace(".vue", "").trim();
        String menuTitle = StringUtils.isNotEmpty(template.getName()) ? template.getName().trim() : pageCode;

        // 2. 获取业务模型关联的物理表名
        String moduleId = template.getModuleId();
        String tableName = modelMetadataAdapter.getTableNameByModuleId(moduleId);
        if (StringUtils.isEmpty(tableName)) {
            tableName = "common";
        }

        // 3. 构造路由地址与组件地址
        String routePath = "/dynamic/" + tableName + "/" + pageCode;
        String component = "lowCode/dynamicPage/renderer";
        result.setRoutePath(routePath);
        result.setMenuName(menuTitle);
        result.setComponentPath(component);

        String username = "admin";
        try {
            username = SecurityUtils.getUsername();
        } catch (Exception ignored) {
        }

        // 4. 定位父级菜单目录
        Long parentId = resolveParentMenuId(moduleId, tableName, menuTitle);
        result.setParentId(parentId);

        // 5. 查询 sys_menu 是否已存在当前菜单（按 path 查询）
        Long menuId = null;
        boolean isNew = false;
        try {
            List<Map<String, Object>> existMenus = jdbcTemplate.queryForList(
                    "SELECT id, menu_name FROM sys_menu WHERE path = ? OR path = ? LIMIT 1",
                    routePath, routePath.startsWith("/") ? routePath.substring(1) : "/" + routePath
            );
            if (!existMenus.isEmpty()) {
                menuId = ((Number) existMenus.get(0).get("id")).longValue();
                // 更新现有菜单
                jdbcTemplate.update(
                        "UPDATE sys_menu SET menu_name = ?, parent_id = ?, visible = '0', status = '0', update_time = NOW(), update_by = ? WHERE id = ?",
                        menuTitle, parentId, username, menuId
                );
                log.info("同步更新可视化页面已有系统菜单: id={}, name={}, path={}", menuId, menuTitle, routePath);
            } else {
                // 插入新菜单
                isNew = true;
                String perms = "visualization:page:" + pageCode;
                String routeName = "dynamic_" + tableName + "_" + pageCode;
                if (routeName.length() > 50) {
                    routeName = routeName.substring(0, 50);
                }
                SysMenu menu = new SysMenu();
                menu.setMenuName(menuTitle);
                menu.setParentId(parentId);
                menu.setPath(routePath);
                menu.setComponent(component);
                menu.setRouteName(routeName);
                menu.setIsFrame("1");
                menu.setIsCache("0");
                menu.setMenuType("C");
                menu.setVisible("0");
                menu.setStatus("0");
                menu.setPerms(perms);
                menu.setIcon("form");
                menu.setDisplayRange("0");
                menu.setIsMobile("1");
                menu.setCreateBy(username);
                menuService.insertMenu(menu);
                menuId = menu.getId();
                log.info("同步新增可视化页面系统菜单: id={}, name={}, path={}", menuId, menuTitle, routePath);

                // 为超级管理员角色 (role_id = 1) 授权此菜单，保证即刻可见
                try {
                    jdbcTemplate.update("INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, ?)", menuId);
                } catch (Exception roleEx) {
                    log.debug("授予角色菜单权限忽略: {}", roleEx.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("同步写入 sys_menu 失败", e);
        }

        result.setMenuId(menuId);
        result.setNew(isNew);

        // 6. 同步写入低代码动态页面表 sys_lc_page_source & sys_lc_page_registry & sys_lc_page_version
        String newVersion = syncLowCodeTables(moduleId, tableName, pageCode, menuTitle, routePath, sfcCode, username);
        result.setCurrentVersion(newVersion);
        result.setSfcCode(sfcCode);

        // 7. 同步将编译后的 SFC 代码物理落盘至 huidiandian-ui/src/views/pc/dynamic/{tableName}/{pageCode}.vue
        writePhysicalVueFile(tableName, pageCode, sfcCode);

        return result;
    }

    private Long resolveParentMenuId(String moduleId, String tableName, String menuTitle) {
        try {
            // 1. 尝试寻找当前模块对应的业务目录菜单
            if (StringUtils.isNotEmpty(tableName) && !"common".equalsIgnoreCase(tableName)) {
                List<Map<String, Object>> list = jdbcTemplate.queryForList(
                        "SELECT id FROM sys_menu WHERE menu_type = 'M' AND (path = ? OR menu_name LIKE ?) LIMIT 1",
                        tableName, "%" + tableName + "%"
                );
                if (!list.isEmpty()) {
                    return ((Number) list.get(0).get("id")).longValue();
                }
            }
            if (StringUtils.isNotEmpty(moduleId)) {
                List<Map<String, Object>> list = jdbcTemplate.queryForList(
                        "SELECT id FROM sys_menu WHERE menu_type = 'M' AND path LIKE ? LIMIT 1",
                        "%" + moduleId + "%"
                );
                if (!list.isEmpty()) {
                    return ((Number) list.get(0).get("id")).longValue();
                }
            }

            // 2. 寻找或创建“可视化页面导航”分类目录（承载未关联模块页面编译发布后的菜单，独立页面管理入口已改为页面菜单）
            List<Map<String, Object>> catList = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_menu WHERE menu_type = 'M' AND (menu_name = '可视化页面导航' OR path = 'visualization_page_nav') LIMIT 1"
            );
            if (!catList.isEmpty()) {
                return ((Number) catList.get(0).get("id")).longValue();
            }

            // 3. 在“低代码”（id=5）或根目录下创建“可视化页面导航”一级/二级目录
            Long parentId = 5L; // 优先挂在低代码下
            List<Map<String, Object>> lowcodeMenu = jdbcTemplate.queryForList("SELECT id FROM sys_menu WHERE id = 5 AND menu_type = 'M'");
            if (lowcodeMenu.isEmpty()) {
                parentId = 0L;
            }

            SysMenu category = new SysMenu();
            category.setMenuName("可视化页面导航");
            category.setParentId(parentId);
            category.setOrderNum(92);
            category.setPath("visualization_page_nav");
            category.setComponent("");
            category.setIsFrame("1");
            category.setIsCache("0");
            category.setMenuType("M");
            category.setVisible("0");
            category.setStatus("0");
            category.setIcon("el-icon-Grid");
            category.setDisplayRange("0");
            category.setIsMobile("1");
            category.setCreateBy("admin");
            menuService.insertMenu(category);
            Long newCatId = category.getId();
            try {
                jdbcTemplate.update("INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, ?)", newCatId);
            } catch (Exception ignored) {
            }
            return newCatId;
        } catch (Exception e) {
            log.warn("解析/创建父级菜单目录异常: {}", e.getMessage());
            return 0L;
        }
    }

    private String syncLowCodeTables(String moduleId, String tableName, String pageCode, String menuTitle, String routePath, String sfcCode, String username) {
        String newVersion = "v1.0.0";
        try {
            Long modIdVal = null;
            if (StringUtils.isNotEmpty(moduleId) && StringUtils.isNumeric(moduleId)) {
                modIdVal = Long.valueOf(moduleId);
            }

            // 1. 先同步 sys_lc_page_source (保存最新设计源码，供编译发布读取)
            List<Map<String, Object>> sources = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_lc_page_source WHERE page_code = ? AND (terminal_type = 'pc' OR terminal_type IS NULL) LIMIT 1",
                    pageCode
            );
            if (!sources.isEmpty()) {
                Long sourceId = ((Number) sources.get(0).get("id")).longValue();
                jdbcTemplate.update(
                        "UPDATE sys_lc_page_source SET vue_source = ?, page_name = ?, model_id = ?, update_by = ?, update_time = NOW() WHERE id = ?",
                        sfcCode, menuTitle, modIdVal, username, sourceId
                );
            } else {
                Long newSourceId = IdUtils.getSnowflakeId();
                jdbcTemplate.update(
                        "INSERT INTO sys_lc_page_source (id, page_code, page_name, vue_source, model_id, terminal_type, page_type, version, create_by, create_time) " +
                                "VALUES (?, ?, ?, ?, ?, 'pc', 'dynamic', 1, ?, NOW())",
                        newSourceId, pageCode, menuTitle, sfcCode, modIdVal, username
                );
            }

            // 2. 尝试联动低代码构建服务进行不可变 ESM 打包发布 (生成真实的 remoteEntry.js 供生产环境加载)
            boolean publishedByBuildService = false;
            if (dynamicPageService != null) {
                try {
                    String nextVer = dynamicPageService.getNextVersion(pageCode, "pc", modIdVal);
                    if (StringUtils.isNotEmpty(nextVer)) {
                        newVersion = nextVer;
                    }
                    PagePublishDTO publishDTO = new PagePublishDTO();
                    publishDTO.setPageCode(pageCode);
                    publishDTO.setModelId(modIdVal);
                    publishDTO.setVersionNum(newVersion);
                    publishDTO.setRoutePath(routePath);
                    publishDTO.setTerminalType("pc");
                    dynamicPageService.publishVersion(publishDTO);
                    publishedByBuildService = true;
                    log.info("可视化页面 [{}] 联动低代码构建服务发布成功: {}", pageCode, newVersion);
                } catch (Exception pubEx) {
                    log.warn("可视化页面 [{}] 联动低代码构建发布异常（降级保留基础版本记录）: {}", pageCode, pubEx.getMessage());
                }
            }

            // 3. 若未通过构建服务发布（如本地开发环境未开启 :3000 构建服务），执行降级版本快照与路由注册
            if (!publishedByBuildService) {
                List<String> existVersions = jdbcTemplate.queryForList(
                        "SELECT version_num FROM sys_lc_page_version WHERE page_code = ? AND terminal_type = 'pc'",
                        String.class,
                        pageCode
                );
                newVersion = calculateNextVersion(existVersions);

                Long newVersionId = IdUtils.getSnowflakeId();
                jdbcTemplate.update(
                        "INSERT INTO sys_lc_page_version (id, page_code, version_num, module_path, status, terminal_type, model_id, vue_source, create_by, create_time, remark) " +
                                "VALUES (?, ?, ?, ?, '0', 'pc', ?, ?, ?, NOW(), '可视化设计器在线编译发布')",
                        newVersionId, pageCode, newVersion, routePath, modIdVal, sfcCode, username
                );
                log.info("可视化页面 [{}] 归档降级版本: {}, versionId={}", pageCode, newVersion, newVersionId);

                List<Map<String, Object>> regs = jdbcTemplate.queryForList(
                        "SELECT id FROM sys_lc_page_registry WHERE route_path = ? OR page_code = ? LIMIT 1",
                        routePath, pageCode
                );
                if (!regs.isEmpty()) {
                    Long regId = ((Number) regs.get(0).get("id")).longValue();
                    jdbcTemplate.update(
                            "UPDATE sys_lc_page_registry SET route_path = ?, current_version = ?, update_by = ?, update_time = NOW() WHERE id = ?",
                            routePath, newVersion, username, regId
                    );
                } else {
                    Long newRegId = IdUtils.getSnowflakeId();
                    jdbcTemplate.update(
                            "INSERT INTO sys_lc_page_registry (id, page_code, route_path, current_version, status, terminal_type, model_id, create_by, create_time) " +
                                    "VALUES (?, ?, ?, ?, '0', 'pc', ?, ?, NOW())",
                            newRegId, pageCode, routePath, newVersion, modIdVal, username
                    );
                }
            }

            // 4. 确保移动端路由同时注册，防止自适应或窄屏视口下访问 /mobile/dynamic/... 报未找到路由注册
            try {
                String mobileRoutePath = routePath.startsWith("/mobile") ? routePath : "/mobile" + routePath;
                List<Map<String, Object>> mobileRegs = jdbcTemplate.queryForList(
                        "SELECT id FROM sys_lc_page_registry WHERE route_path = ? LIMIT 1",
                        mobileRoutePath
                );
                if (!mobileRegs.isEmpty()) {
                    Long mRegId = ((Number) mobileRegs.get(0).get("id")).longValue();
                    jdbcTemplate.update(
                            "UPDATE sys_lc_page_registry SET current_version = ?, update_by = ?, update_time = NOW() WHERE id = ?",
                            newVersion, username, mRegId
                    );
                } else {
                    Long newMRegId = IdUtils.getSnowflakeId();
                    jdbcTemplate.update(
                            "INSERT INTO sys_lc_page_registry (id, page_code, route_path, current_version, status, terminal_type, model_id, create_by, create_time) " +
                                    "VALUES (?, ?, ?, ?, '0', 'mobile', ?, ?, NOW())",
                            newMRegId, pageCode, mobileRoutePath, newVersion, modIdVal, username
                    );
                }
            } catch (Exception mEx) {
                log.debug("同步移动端路由注册记录忽略: {}", mEx.getMessage());
            }
        } catch (Exception e) {
            log.warn("同步更新 sys_lc_page_source/registry/version 异常: {}", e.getMessage(), e);
        }
        return newVersion;
    }

    /**
     * 计算下一个语义版本号 (例如 v1.0.0 -> v1.0.1)
     */
    public static String calculateNextVersion(List<String> versions) {
        if (versions == null || versions.isEmpty()) {
            return "v1.0.0";
        }
        String latest = versions.stream()
                .filter(v -> v != null && v.matches("v?\\d+\\.\\d+\\.\\d+"))
                .max(VisualizationMenuSyncService::compareVersion)
                .orElse("v1.0.0");
        return incrementPatch(latest);
    }

    private static int compareVersion(String v1, String v2) {
        String[] parts1 = v1.replace("v", "").split("\\.");
        String[] parts2 = v2.replace("v", "").split("\\.");
        for (int i = 0; i < Math.min(parts1.length, parts2.length); i++) {
            int n1 = Integer.parseInt(parts1[i]);
            int n2 = Integer.parseInt(parts2[i]);
            if (n1 != n2) {
                return n1 - n2;
            }
        }
        return parts1.length - parts2.length;
    }

    private static String incrementPatch(String version) {
        String prefix = "v";
        String[] parts = version.replace("v", "").split("\\.");
        if (parts.length >= 3) {
            try {
                int patch = Integer.parseInt(parts[2]);
                return prefix + parts[0] + "." + parts[1] + "." + (patch + 1);
            } catch (Exception ignored) {
            }
        }
        return "v1.0.0";
    }

    public void writePhysicalVueFile(String tableName, String pageCode, String sfcCode) {
        if (StringUtils.isEmpty(sfcCode)) {
            return;
        }
        try {
            // 智能查找前端 huidiandian-ui 目录（优先探测生产服务器已知稳定路径）
            File uiDir = null;
            File[] knownDirs = new File[] {
                    new File("/data/hdd/huidiandian-ui/src/views/pc/dynamic"),
                    new File("/opt/huidiandian-ui/src/views/pc/dynamic")
            };
            for (File kd : knownDirs) {
                if (kd.exists() && kd.isDirectory()) {
                    uiDir = kd;
                    break;
                }
            }

            if (uiDir == null) {
                File current = new File(".").getCanonicalFile();
                for (int i = 0; i < 4; i++) {
                    File candidate = new File(current, "huidiandian-ui/src/views/pc/dynamic");
                    if (candidate.exists()) {
                        uiDir = candidate;
                        break;
                    }
                    if (current.getParentFile() == null) break;
                    current = current.getParentFile();
                }
            }

            if (uiDir != null) {
                File targetDir = new File(uiDir, tableName);
                if (!targetDir.exists()) {
                    targetDir.mkdirs();
                }
                File targetVue = new File(targetDir, pageCode + ".vue");
                try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(targetVue), StandardCharsets.UTF_8)) {
                    writer.write(sfcCode);
                    writer.flush();
                }
                log.info("SFC 单文件已落盘至前端源码目录: {}", targetVue.getAbsolutePath());
            }
        } catch (Exception e) {
            log.warn("物理落盘 Vue 文件异常: {}", e.getMessage());
        }
    }
}
