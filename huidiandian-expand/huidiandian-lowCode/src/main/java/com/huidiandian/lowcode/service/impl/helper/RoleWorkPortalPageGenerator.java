package com.huidiandian.lowcode.service.impl.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcRoleWorkPortal;
import com.huidiandian.lowcode.domain.SysLcRoleWorkPortalStat;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.RoleWorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcRoleWorkPortalMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.system.service.ISysRoleService;

/**
 * 角色工作门户发布器：数据服务 + Vue 页面 + 「我的工作门户」菜单并赋权角色。
 *
 * <p>页面模板由前端 pc-role-work-portal.js 生成，后端不负责拼接 Vue 代码。</p>
 */
@Component
public class RoleWorkPortalPageGenerator {

    private static final String DIR_PERMS = "system:myWorkPortal:dir";
    private static final String[] CHART_TYPES = { "bar", "line", "pie" };

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private WorkPortalRelateHelper relateHelper;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private SysLcRoleWorkPortalMapper portalMapper;

    public Long generate(RoleWorkPortalConfigDTO config, String vueSource) throws Exception {
        return generate(config, vueSource, LowCodeConstants.TERMINAL_PC);
    }

    /**
     * 生成并发布角色工作门户页面。
     * <p>电脑版与手机版共用同一 pageCode（sys_lc_page_source 唯一键含 terminal_type），
     * 数据服务两端共用；手机版只换页面形态与路由前缀，且<b>不生成菜单</b>
     * （路由 /mobile/dynamic/role_portal/{pageCode}，手机用户经设备改写链路从 PC 菜单进入）。</p>
     *
     * @param terminalType pc 电脑版；mobile 手机版
     */
    public Long generate(RoleWorkPortalConfigDTO config, String vueSource, String terminalType) throws Exception {
        if (config == null || config.getId() == null) {
            throw new ServiceException("配置不存在");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("页面源码不能为空，请由前端生成器构建 vueSource 后提交");
        }
        JSONObject configJson = buildConfigJson(config);
        boolean mobile = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType);
        String resolvedTerminal = mobile ? LowCodeConstants.TERMINAL_MOBILE : LowCodeConstants.TERMINAL_PC;
        String pageCode = "rwp_" + config.getId();
        String servicePrefix = "api_rwp_" + config.getId();

        Long firstModelId = null;
        JSONArray mainModels = configJson.getJSONArray("mainModels");
        if (mainModels != null && !mainModels.isEmpty()) {
            firstModelId = mainModels.getJSONObject(0).getLong("id");
        }

        // 先落库页面，再创建数据服务并绑定 pageId（与通用工作门户一致）
        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getPortalName() + (mobile ? "（手机版）" : ""));
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(resolvedTerminal);
        pageSource.setModelId(firstModelId);
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL);
        pageSource.setPageType("list");
        pageSource.setPageDescription("角色工作门户：" + config.getPortalName() + (mobile ? "（手机版）" : ""));
        // 使用 data_detail 功能类型，避免 publishVersion 异步再挂一份自动菜单；
        // 菜单统一由本生成器挂到「我的工作门户」目录下（手机版不挂菜单）。
        if (mobile) {
            SysLcPageSource existing = selectPageSource(pageCode, resolvedTerminal, firstModelId);
            if (existing != null) {
                pageSource.setId(existing.getId());
            }
        } else if (config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        dynamicPageService.saveSource(pageSource);
        Long pageId = pageSource.getId();

        createDataServices(config, configJson, servicePrefix, pageId);
        bindPageIdToServices(servicePrefix, pageId, configJson);

        String routePath = (mobile ? "/mobile" : "") + "/dynamic/role_portal/" + pageCode;
        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setModelId(firstModelId);
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(pageCode, resolvedTerminal, firstModelId));
        publishDTO.setRoutePath(routePath);
        publishDTO.setTerminalType(resolvedTerminal);
        dynamicPageService.publishVersion(publishDTO);

        if (mobile) {
            // 手机版不生成菜单，也不回写配置表的电脑版页面/菜单 id
            return pageId;
        }

        Long dirMenuId = getOrCreateMyPortalDirectory();
        Long pageMenuId = createOrUpdatePortalMenu(config, routePath, dirMenuId, pageCode, firstModelId);
        assignMenusToRole(config.getRoleId(), dirMenuId, pageMenuId);

        SysLcRoleWorkPortal update = new SysLcRoleWorkPortal();
        update.setId(config.getId());
        update.setPageId(pageId);
        update.setMenuId(pageMenuId);
        update.setPublishStatus("1");
        portalMapper.update(update);
        config.setPageId(pageId);
        config.setMenuId(pageMenuId);

        return pageId;
    }

    /** 按（页面编码 + 终端 + 模型）查页面源码记录，用于手机版记录的更新而非重复新增 */
    private SysLcPageSource selectPageSource(String pageCode, String terminalType, Long modelId) {
        SysLcPageSource query = new SysLcPageSource();
        query.setPageCode(pageCode);
        query.setTerminalType(terminalType);
        query.setModelId(modelId);
        List<SysLcPageSource> list = dynamicPageService.selectSourceList(query);
        return (list == null || list.isEmpty()) ? null : list.get(0);
    }

    public JSONObject buildConfigJson(RoleWorkPortalConfigDTO config) {
        JSONObject root = new JSONObject();
        root.put("portalId", config.getId());
        root.put("roleId", config.getRoleId());
        root.put("portalName", config.getPortalName());
        root.put("servicePrefix", "api_rwp_" + config.getId());

        JSONArray quickMenus = new JSONArray();
        JSONArray quickIds = parseArray(config.getQuickMenuIds());
        for (int i = 0; i < quickIds.size(); i++) {
            Long menuId = quickIds.getLong(i);
            SysMenu menu = menuService.selectMenuById(menuId);
            if (menu == null) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("id", menu.getId());
            String menuName = menu.getMenuName();
            item.put("label", StringUtils.isNotEmpty(menuName) ? menuName : ("菜单" + menu.getId()));
            item.put("path", resolveFullMenuPath(menu));
            item.put("icon", StringUtils.isNotEmpty(menu.getIcon()) ? menu.getIcon() : "list");
            quickMenus.add(item);
        }
        root.put("quickMenus", quickMenus);
        root.put("quickCount", quickMenus.size());

        JSONArray mainModels = new JSONArray();
        JSONArray modelIds = parseArray(config.getMainModelIds());
        String prefix = "api_rwp_" + config.getId();
        for (int i = 0; i < modelIds.size() && i < 3; i++) {
            Long modelId = modelIds.getLong(i);
            SysLcModelTable model = modelService.getModelTableById(modelId);
            if (model == null) {
                continue;
            }
            JSONObject m = new JSONObject();
            m.put("id", model.getId());
            m.put("moduleName", model.getModuleName());
            m.put("tableName", model.getTableName());
            m.put("serviceCode", prefix + "_list_" + model.getTableName());
            m.put("listFields", relateHelper.buildListFields(model));
            m.put("formPath", "/dynamic/" + model.getTableName() + "/form");
            // 列表展示形式：与模块「列表页样式」一致，供前端按 pc-list-display 生成
            String listDisplayType = StringUtils.isNotEmpty(model.getListDisplayType())
                    ? model.getListDisplayType() : "table";
            m.put("listDisplayType", listDisplayType);
            m.put("displayImageField", model.getDisplayImageField());
            m.put("displayTimeField", model.getDisplayTimeField());
            m.put("displayEndTimeField", model.getDisplayEndTimeField());
            fillDisplayFieldMeta(m, model);
            mainModels.add(m);
        }
        root.put("mainModels", mainModels);

        JSONArray stats = new JSONArray();
        List<SysLcRoleWorkPortalStat> statList = config.getStats();
        if (statList != null) {
            int idx = 0;
            for (SysLcRoleWorkPortalStat stat : statList) {
                SysLcModelTable model = modelService.getModelTableById(stat.getModelId());
                if (model == null) {
                    continue;
                }
                JSONObject s = new JSONObject();
                s.put("id", stat.getId());
                s.put("name", stat.getName());
                s.put("remark", stat.getRemark());
                s.put("modelId", stat.getModelId());
                s.put("modelName", model.getModuleName());
                s.put("tableName", model.getTableName());
                s.put("statType", stat.getStatType());
                s.put("columnName", stat.getColumnName());
                s.put("orderNum", stat.getOrderNum());
                s.put("indicatorCode", prefix + "_ind_" + idx);
                s.put("chartCode", prefix + "_chart_" + idx);
                s.put("chartType", CHART_TYPES[idx % CHART_TYPES.length]);
                // 分类统计字段元数据：前端图表轴标签解析用
                if (StringUtils.isNotEmpty(stat.getColumnName())) {
                    List<SysLcModelColumn> cols = modelService.selectModelColumnList(model.getId());
                    if (cols != null) {
                        for (SysLcModelColumn col : cols) {
                            if (stat.getColumnName().equals(col.getColumnName())) {
                                s.put("componentType", col.getComponentType());
                                s.put("optionType", col.getOptionType());
                                s.put("options", col.getOptions());
                                break;
                            }
                        }
                    }
                }
                stats.add(s);
                idx++;
            }
        }
        root.put("stats", stats);
        return root;
    }

    private void createDataServices(RoleWorkPortalConfigDTO config, JSONObject configJson, String prefix,
            Long pageId) {
        JSONArray mainModels = configJson.getJSONArray("mainModels");
        if (mainModels != null) {
            for (int i = 0; i < mainModels.size(); i++) {
                JSONObject m = mainModels.getJSONObject(i);
                SysLcModelTable model = modelService.getModelTableById(m.getLong("id"));
                if (model == null) {
                    continue;
                }
                String sql = relateHelper.buildStandaloneListSql(model);
                String reqParams = relateHelper.buildStandaloneListReqParams(model);
                upsertDataService(m.getString("serviceCode"), "角色门户列表-" + model.getModuleName(),
                        sql, reqParams, model.getId(), pageId);
            }
        }

        JSONArray stats = configJson.getJSONArray("stats");
        if (stats == null) {
            return;
        }
        for (int i = 0; i < stats.size(); i++) {
            JSONObject s = stats.getJSONObject(i);
            String table = s.getString("tableName");
            String column = s.getString("columnName");
            String statType = s.getString("statType");
            Long modelId = s.getLong("modelId");

            String indSql;
            String chartSql;
            if ("number".equals(statType)) {
                indSql = "SELECT COALESCE(SUM(`" + column + "`), 0) AS value FROM `" + table
                        + "` WHERE del_flag = '0'";
                chartSql = "SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS name, "
                        + "COALESCE(SUM(`" + column + "`), 0) AS value FROM `" + table
                        + "` WHERE del_flag = '0' AND create_time >= DATE_SUB(CURDATE(), INTERVAL 9 DAY) "
                        + "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY name ASC";
            } else {
                // 分类统计：按字段取值分组；轴标签由前端用分类树/选项全集补齐
                indSql = "SELECT COUNT(1) AS value FROM `" + table + "` WHERE del_flag = '0'";
                chartSql = "SELECT CAST(t.`" + column + "` AS CHAR) AS name, COUNT(1) AS value FROM `"
                        + table + "` t WHERE t.del_flag = '0' AND t.`" + column + "` IS NOT NULL "
                        + "AND CAST(t.`" + column + "` AS CHAR) <> '' "
                        + "GROUP BY t.`" + column + "` ORDER BY value DESC";
            }
            upsertDataService(s.getString("indicatorCode"), "角色门户指标-" + s.getString("name"),
                    indSql, null, modelId, pageId);
            upsertDataService(s.getString("chartCode"), "角色门户图表-" + s.getString("name"),
                    chartSql, null, modelId, pageId);
        }
    }

    private void bindPageIdToServices(String prefix, Long pageId, JSONObject configJson) {
        JSONArray mainModels = configJson.getJSONArray("mainModels");
        if (mainModels != null) {
            for (int i = 0; i < mainModels.size(); i++) {
                String code = mainModels.getJSONObject(i).getString("serviceCode");
                updateServicePageId(code, pageId);
            }
        }
        JSONArray stats = configJson.getJSONArray("stats");
        if (stats != null) {
            for (int i = 0; i < stats.size(); i++) {
                JSONObject s = stats.getJSONObject(i);
                updateServicePageId(s.getString("indicatorCode"), pageId);
                updateServicePageId(s.getString("chartCode"), pageId);
            }
        }
    }

    private void updateServicePageId(String code, Long pageId) {
        if (StringUtils.isEmpty(code)) {
            return;
        }
        SysLcDataService existing = dataServiceMapper.selectSysLcDataServiceByCode(code);
        if (existing != null) {
            existing.setPageId(pageId);
            existing.setUpdateTime(new Date());
            dataServiceMapper.updateSysLcDataService(existing);
        }
    }

    private void upsertDataService(String code, String name, String sql, String reqParamsJson, Long modelId,
            Long pageId) {
        SysLcDataService existing = dataServiceMapper.selectSysLcDataServiceByCode(code);
        SysLcDataService service = existing != null ? existing : new SysLcDataService();
        if (existing == null) {
            service.setId(IdUtils.getSnowflakeId());
            service.setCreateTime(new Date());
        }
        service.setCode(code);
        service.setName(name);
        service.setType("2");
        service.setCustomSql(sql);
        service.setReqParamsJson(reqParamsJson);
        service.setStatus("0");
        service.setDelFlag("0");
        service.setModelId(modelId);
        service.setPageId(pageId);
        service.setUpdateTime(new Date());
        if (existing != null) {
            dataServiceMapper.updateSysLcDataService(service);
        } else {
            dataServiceMapper.insertSysLcDataService(service);
        }
    }

    private Long getOrCreateMyPortalDirectory() {
        SysMenu query = new SysMenu();
        query.setPerms(DIR_PERMS);
        List<SysMenu> list = menuService.selectMenuList(query, 1L);
        if (list != null) {
            for (SysMenu m : list) {
                if (DIR_PERMS.equals(m.getPerms())) {
                    return m.getId();
                }
            }
        }
        SysMenu menu = new SysMenu();
        menu.setMenuName("我的工作门户");
        menu.setParentId(0L);
        menu.setOrderNum(2);
        menu.setPath("my-work-portal");
        menu.setComponent(null);
        menu.setMenuType("M");
        menu.setVisible("0");
        menu.setStatus("0");
        menu.setPerms(DIR_PERMS);
        menu.setIcon("dashboard");
        menu.setIsFrame("1");
        menu.setIsCache("0");
        menu.setDisplayRange("0");
        menuService.insertMenu(menu);
        return menu.getId();
    }

    private Long createOrUpdatePortalMenu(RoleWorkPortalConfigDTO config, String routePath, Long parentId,
            String pageCode, Long modelId) {
        String perms = "lowcode:page:rwp:" + config.getId() + ":" + pageCode;
        SysMenu query = new SysMenu();
        query.setPerms(perms);
        List<SysMenu> list = menuService.selectMenuList(query, 1L);
        SysMenu menu = null;
        if (list != null) {
            for (SysMenu m : list) {
                if (perms.equals(m.getPerms())) {
                    menu = m;
                    break;
                }
            }
        }
        boolean isNew = menu == null;
        if (isNew) {
            menu = new SysMenu();
            menu.setMenuType("C");
            menu.setOrderNum(1);
            menu.setIcon("guide");
            menu.setIsFrame("1");
            menu.setIsCache("0");
            menu.setDisplayRange("0");
        }
        menu.setMenuName(config.getPortalName());
        menu.setParentId(parentId);
        menu.setPath(routePath);
        menu.setComponent("lowCode/dynamicPage/renderer");
        menu.setPerms(perms);
        menu.setStatus("0");
        menu.setVisible("0");
        if (isNew) {
            menuService.insertMenu(menu);
        } else {
            menuService.updateMenu(menu);
        }
        return menu.getId();
    }

    private void assignMenusToRole(Long roleId, Long dirMenuId, Long pageMenuId) {
        List<Long> existing = menuService.selectMenuListByRoleId(roleId);
        Set<Long> merged = new LinkedHashSet<>();
        if (existing != null) {
            merged.addAll(existing);
        }
        if (dirMenuId != null) {
            merged.add(dirMenuId);
        }
        if (pageMenuId != null) {
            merged.add(pageMenuId);
        }
        roleService.authRoleMenus(roleId, merged.toArray(new Long[0]));
    }

    /**
     * 解析菜单可跳转的完整路径。
     * 系统菜单 path 多为相对段（如 user），需拼接父目录（system）得到 /system/user；
     * 低代码菜单 path 常已是绝对路径（如 /dynamic/lc_xxx/list），直接使用。
     */
    private String resolveFullMenuPath(SysMenu menu) {
        if (menu == null || StringUtils.isEmpty(menu.getPath())) {
            return "";
        }
        String path = menu.getPath().trim();
        if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("//")) {
            return path;
        }
        if (path.startsWith("/")) {
            return appendMenuQuery(path.replaceAll("/{2,}", "/"), menu.getQuery());
        }

        List<String> segments = new ArrayList<>();
        segments.add(path);
        Long parentId = menu.getParentId();
        int guard = 0;
        while (parentId != null && parentId != 0L && guard++ < 20) {
            SysMenu parent = menuService.selectMenuById(parentId);
            if (parent == null || StringUtils.isEmpty(parent.getPath())) {
                break;
            }
            String parentPath = parent.getPath().trim();
            if (parentPath.startsWith("http://") || parentPath.startsWith("https://") || parentPath.startsWith("//")) {
                break;
            }
            if (parentPath.startsWith("/")) {
                segments.add(parentPath.replaceAll("^/+", ""));
                break;
            }
            segments.add(parentPath);
            parentId = parent.getParentId();
        }
        Collections.reverse(segments);
        String full = "/" + String.join("/", segments);
        full = full.replaceAll("/{2,}", "/");
        return appendMenuQuery(full, menu.getQuery());
    }

    /**
     * 补充列表展示所需的图片/时间字段组件类型，供前端按 pc-list-display 规则渲染。
     */
    private void fillDisplayFieldMeta(JSONObject m, SysLcModelTable model) {
        List<SysLcModelColumn> cols = modelService.selectModelColumnList(model.getId());
        if (cols == null || cols.isEmpty()) {
            return;
        }
        String imageField = model.getDisplayImageField();
        String timeField = model.getDisplayTimeField();
        for (SysLcModelColumn col : cols) {
            if (col == null || StringUtils.isEmpty(col.getColumnName())) {
                continue;
            }
            if (StringUtils.isNotEmpty(imageField) && imageField.equals(col.getColumnName())) {
                m.put("displayImageComponentType", col.getComponentType());
            }
            if (StringUtils.isNotEmpty(timeField) && timeField.equals(col.getColumnName())) {
                m.put("displayTimeComponentType", col.getComponentType());
            }
        }
    }

    private String appendMenuQuery(String path, String query) {
        if (StringUtils.isEmpty(query)) {
            return path;
        }
        String q = query.startsWith("?") ? query.substring(1) : query;
        if (StringUtils.isEmpty(q)) {
            return path;
        }
        return path + (path.contains("?") ? "&" : "?") + q;
    }

    private JSONArray parseArray(String json) {
        if (StringUtils.isEmpty(json)) {
            return new JSONArray();
        }
        try {
            return JSON.parseArray(json);
        } catch (Exception e) {
            return new JSONArray();
        }
    }
}
