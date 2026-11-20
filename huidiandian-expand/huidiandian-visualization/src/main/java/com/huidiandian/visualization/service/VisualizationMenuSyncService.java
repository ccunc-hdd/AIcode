package com.huidiandian.visualization.service;

import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import com.huidiandian.visualization.domain.vo.VisualizationMenuSyncResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    public VisualizationMenuSyncService(JdbcTemplate jdbcTemplate,
                                       IModelMetadataAdapter modelMetadataAdapter) {
        this.jdbcTemplate = jdbcTemplate;
        this.modelMetadataAdapter = modelMetadataAdapter;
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
                menuId = IdUtils.getSnowflakeId();
                isNew = true;
                String insertSql = "INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, route_name, " +
                        "is_frame, is_cache, menu_type, visible, status, perms, icon, display_range, is_mobile, create_by, create_time) " +
                        "VALUES (?, ?, ?, 1, ?, ?, ?, '1', '0', 'C', '0', '0', ?, 'form', '0', '1', ?, NOW())";
                String perms = "visualization:page:" + pageCode;
                String routeName = "dynamic_" + tableName + "_" + pageCode;
                jdbcTemplate.update(insertSql, menuId, menuTitle, parentId, routePath, component, routeName, perms, username);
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

        // 6. 同步写入低代码动态页面表 sys_lc_page_source & sys_lc_page_registry
        syncLowCodeTables(moduleId, tableName, pageCode, menuTitle, routePath, sfcCode, username);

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

            // 2. 寻找或创建“可视化页面”分类目录
            List<Map<String, Object>> catList = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_menu WHERE menu_type = 'M' AND (menu_name = '可视化页面' OR path = 'visualization_pages') LIMIT 1"
            );
            if (!catList.isEmpty()) {
                return ((Number) catList.get(0).get("id")).longValue();
            }

            // 3. 在“低代码”（id=5）或根目录下创建“可视化页面”一级/二级目录
            Long parentId = 5L; // 优先挂在低代码下
            List<Map<String, Object>> lowcodeMenu = jdbcTemplate.queryForList("SELECT id FROM sys_menu WHERE id = 5 AND menu_type = 'M'");
            if (lowcodeMenu.isEmpty()) {
                parentId = 0L;
            }

            Long newCatId = IdUtils.getSnowflakeId();
            String catInsertSql = "INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, " +
                    "is_frame, is_cache, menu_type, visible, status, icon, display_range, is_mobile, create_by, create_time) " +
                    "VALUES (?, '可视化页面', ?, 90, 'visualization_pages', '', '1', '0', 'M', '0', '0', 'el-icon-Grid', '0', '1', 'admin', NOW())";
            jdbcTemplate.update(catInsertSql, newCatId, parentId);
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

    private void syncLowCodeTables(String moduleId, String tableName, String pageCode, String menuTitle, String routePath, String sfcCode, String username) {
        try {
            Long modIdVal = null;
            if (StringUtils.isNotEmpty(moduleId) && StringUtils.isNumeric(moduleId)) {
                modIdVal = Long.valueOf(moduleId);
            }

            // A. 同步 sys_lc_page_source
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

            // B. 同步 sys_lc_page_registry
            List<Map<String, Object>> regs = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_lc_page_registry WHERE route_path = ? OR page_code = ? LIMIT 1",
                    routePath, pageCode
            );
            if (!regs.isEmpty()) {
                Long regId = ((Number) regs.get(0).get("id")).longValue();
                jdbcTemplate.update(
                        "UPDATE sys_lc_page_registry SET route_path = ?, current_version = '1.0.0', update_by = ?, update_time = NOW() WHERE id = ?",
                        routePath, username, regId
                );
            } else {
                Long newRegId = IdUtils.getSnowflakeId();
                jdbcTemplate.update(
                        "INSERT INTO sys_lc_page_registry (id, page_code, route_path, current_version, status, terminal_type, model_id, create_by, create_time) " +
                                "VALUES (?, ?, ?, '1.0.0', '0', 'pc', ?, ?, NOW())",
                        newRegId, pageCode, routePath, modIdVal, username
                );
            }
        } catch (Exception e) {
            log.warn("同步更新 sys_lc_page_source/registry 异常: {}", e.getMessage());
        }
    }

    private void writePhysicalVueFile(String tableName, String pageCode, String sfcCode) {
        if (StringUtils.isEmpty(sfcCode)) {
            return;
        }
        try {
            // 智能查找前端 huidiandian-ui 目录
            File uiDir = null;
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
