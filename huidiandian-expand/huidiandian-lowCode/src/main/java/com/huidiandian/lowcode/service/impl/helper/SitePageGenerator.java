package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcSite;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.helper.SuiteFileHelper;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 多站点：页面生成器
 * <p>
 * 「一键生成」为一个站点产出：
 * 1. 站点头部 / 底部 / 首页模板（page_category = 游客端模板分类，由 portal.vue 门户壳加载）；
 * 2. 各所选模块的站点列表页 / 查看页（绑定模型，挂在门户壳内容区）；
 * 3. 上述页面使用的数据服务（自定义 SQL，按站点单位及子部门过滤数据）；
 * 4. 页面源码写入 sys_lc_page_source 并尽力写一份本地 vue 文件（仅开发环境预览用，写入失败只记日志）。
 */
@Component
public class SitePageGenerator {

    private static final Logger log = LoggerFactory.getLogger(SitePageGenerator.class);

    /** 游客端模板页面分类（头部/底部/首页模板统一归属该分类） */
    private static final String TEMPLATE_CATEGORY_ID = "343400000000000001";

    /** 页面功能类型：自定义页面（与游客端模板一致） */
    private static final Long PAGE_FUNC_CUSTOM = 2244L;

    /** 终端：电脑端（本期站点仅电脑端） */
    private static final String TERMINAL_PC = "pc";

    /** 站点编码规则：小写字母开头，字母/数字/下划线，总长 2-21 */
    private static final String SITE_CODE_PATTERN = "[a-z][a-z0-9_]{1,20}";

    /** 页面编码最大长度（sys_lc_page_source.page_code varchar(64)） */
    private static final int PAGE_CODE_MAX_LENGTH = 64;

    /** 列表页展示字段上限 */
    private static final int LIST_COLUMN_LIMIT = 20;

    /** 摘要字段名关键字（按优先级） */
    private static final String[] SUMMARY_HINTS = {"summary", "desc", "intro", "content", "remark", "description"};

    /** 图片字段名后缀 */
    private static final String[] IMAGE_SUFFIXES = {"_image", "_img", "_pic", "_cover", "_photo", "_banner"};

    /** 系统列：不参与页面字段展示 */
    private static final Set<String> SYSTEM_COLUMNS = new HashSet<>(Arrays.asList(
            "id", "user_id", "dept_id", "unit_id", "create_by", "create_time", "update_by", "update_time", "del_flag"));

    @Autowired
    private SysLcModelTableMapper modelTableMapper;

    @Autowired
    private SysLcModelColumnMapper modelColumnMapper;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private ISysLcDataServiceService dataServiceService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 一键生成站点页面与数据服务
     *
     * @param site 站点（已持久化）
     * @return 生成结果：homePageCode / previewUrl / pages（页面清单）
     */
    public Map<String, Object> generate(SysLcSite site) throws Exception {
        // ===== 1. 基础校验 =====
        if (site == null) {
            throw new ServiceException("站点不存在");
        }
        String siteCode = site.getSiteCode();
        if (StringUtils.isEmpty(siteCode) || !siteCode.matches(SITE_CODE_PATTERN)) {
            throw new ServiceException("站点编码格式不正确（小写字母开头的字母/数字/下划线，长度 2-21 位）");
        }
        if (site.getUnitId() == null) {
            throw new ServiceException("请先为站点选择单位");
        }
        String unitName = resolveUnitName(site.getUnitId());
        if (unitName == null) {
            throw new ServiceException("所选单位不存在，请重新选择");
        }
        List<SysLcModelTable> modules = resolveModules(site.getModelIds());
        if (modules.isEmpty()) {
            throw new ServiceException("请先为站点选择模块");
        }
        // 首页「要闻资讯」点击进入查看页：站点未选择 lc_nrfb 时也补充生成其列表/查看页（不进入菜单与栏目）
        boolean nrfbSelected = false;
        for (SysLcModelTable model : modules) {
            if ("lc_nrfb".equalsIgnoreCase(model.getTableName())) {
                nrfbSelected = true;
                break;
            }
        }
        SysLcModelTable nrfbExtraModel = nrfbSelected ? null : resolveModelByTable("lc_nrfb");
        String siteName = StringUtils.isNotEmpty(site.getSiteName()) ? site.getSiteName().trim()
                : "站点" + siteCode;
        // 展示名称：默认同站点名称；主题色缺省与现有蓝色保持一致
        String siteDisplayName = StringUtils.isNotEmpty(site.getDisplayName()) ? site.getDisplayName().trim() : siteName;
        String themeColor = StringUtils.isNotEmpty(site.getThemeColor()) ? site.getThemeColor().trim() : "#1677ff";
        String siteIcon = StringUtils.isNotEmpty(site.getSiteIcon()) ? site.getSiteIcon().trim() : null;
        String slogan = StringUtils.isNotEmpty(site.getSlogan()) ? site.getSlogan().trim() : null;
        String bannerImage = StringUtils.isNotEmpty(site.getBannerImage()) ? site.getBannerImage().trim() : null;

        // ===== 2. 组装站点级模板变量 =====
        String headerCode = "site_" + siteCode + "_header";
        String footerCode = "site_" + siteCode + "_footer";
        String homeCode = "site_" + siteCode + "_home";
        checkPageCode(headerCode);
        checkPageCode(footerCode);
        checkPageCode(homeCode);

        List<Map<String, Object>> menuItems = new ArrayList<>();
        Map<String, Object> homeMenu = new LinkedHashMap<>();
        homeMenu.put("key", "home");
        homeMenu.put("label", "首页");
        menuItems.add(homeMenu);

        List<Map<String, Object>> homeModules = new ArrayList<>();
        List<SitePage> pages = new ArrayList<>();
        // lc_nrfb（内容发布）模块页面编码：首页资讯区块点击跳转使用（未选择该模块时由补充生成的页面提供）
        String nrfbViewPageCode = null;
        String nrfbListPageCode = null;

        // ===== 3. 逐模块：数据服务 + 列表页/查看页源码 =====
        List<SysLcModelTable> generationModules = new ArrayList<>(modules);
        if (nrfbExtraModel != null) {
            generationModules.add(nrfbExtraModel);
        }
        for (SysLcModelTable model : generationModules) {
            // 补充生成的 lc_nrfb 页面仅服务于首页资讯跳转，不出现在菜单与栏目中
            boolean menuVisible = model != nrfbExtraModel;
            String tableName = model.getTableName();
            if (StringUtils.isEmpty(tableName)) {
                continue;
            }
            String listPageCode = "site_" + siteCode + "_" + tableName + "_list";
            String viewPageCode = "site_" + siteCode + "_" + tableName + "_view";
            checkPageCode(listPageCode);
            checkPageCode(viewPageCode);
            if ("lc_nrfb".equalsIgnoreCase(tableName)) {
                nrfbViewPageCode = viewPageCode;
                nrfbListPageCode = listPageCode;
            }

            List<SysLcModelColumn> columns = resolveColumns(model);
            ModuleFields fields = resolveFields(model, columns);

            // ---- 数据服务（按站点单位过滤） ----
            String listService = "site_" + siteCode + "_" + tableName + "_list";
            String detailService = "site_" + siteCode + "_" + tableName + "_detail";
            saveDataService(listService, siteName + "-" + model.getModuleName() + "列表",
                    buildListSql(tableName, fields, site.getUnitId()),
                    buildReqParamsJson("keyword", "String"),
                    "站点[" + siteCode + "]模块[" + model.getModuleName() + "]列表数据（按单位过滤）");
            saveDataService(detailService, siteName + "-" + model.getModuleName() + "详情",
                    buildDetailSql(tableName, site.getUnitId()),
                    buildReqParamsJson("id", "Long"),
                    "站点[" + siteCode + "]模块[" + model.getModuleName() + "]详情数据（按单位过滤）");

            // ---- 菜单与首页模块定义 ----
            if (menuVisible) {
                Map<String, Object> menuItem = new LinkedHashMap<>();
                menuItem.put("key", tableName);
                menuItem.put("label", model.getModuleName());
                menuItem.put("tableName", tableName);
                menuItem.put("listPageCode", listPageCode);
                menuItems.add(menuItem);

                Map<String, Object> moduleDef = new LinkedHashMap<>();
                moduleDef.put("tableName", tableName);
                moduleDef.put("moduleName", model.getModuleName());
                moduleDef.put("listPageCode", listPageCode);
                moduleDef.put("viewPageCode", viewPageCode);
                moduleDef.put("listService", listService);
                moduleDef.put("titleField", fields.titleField);
                moduleDef.put("dateField", fields.dateField);
                moduleDef.put("summaryField", fields.summaryField);
                moduleDef.put("imageField", fields.imageField);
                homeModules.add(moduleDef);
            }

            // ---- 列表页源码 ----
            Map<String, String> listVars = new LinkedHashMap<>();
            listVars.put("SITE_CODE", siteCode);
            listVars.put("SITE_NAME_JSON", JSON.toJSONString(siteName));
            listVars.put("SITE_DISPLAY_NAME_JSON", JSON.toJSONString(siteDisplayName));
            listVars.put("THEME_COLOR_JSON", JSON.toJSONString(themeColor));
            listVars.put("MODULE_NAME", htmlEscape(model.getModuleName()));
            listVars.put("TABLE_NAME", tableName);
            listVars.put("LIST_SERVICE", listService);
            listVars.put("VIEW_PAGE_CODE", viewPageCode);
            listVars.put("TITLE_FIELD", nullToEmpty(fields.titleField));
            listVars.put("DATE_FIELD", nullToEmpty(fields.dateField));
            listVars.put("SUMMARY_FIELD", nullToEmpty(fields.summaryField));
            listVars.put("IMAGE_FIELD", nullToEmpty(fields.imageField));
            SitePage listPage = new SitePage();
            listPage.pageCode = listPageCode;
            listPage.pageName = siteName + "-" + model.getModuleName() + "列表";
            listPage.vueSource = fill(loadTemplate("list.tpl.vue"), listVars);
            listPage.modelId = model.getId();
            listPage.routePath = "/dynamic/" + tableName + "/" + listPageCode;
            listPage.categorySegment = tableName;
            listPage.pageDescription = "站点[" + siteCode + "]模块[" + model.getModuleName() + "]列表页";
            pages.add(listPage);

            // ---- 查看页源码 ----
            // 附件列存在时生成文件信息联查服务（文件名/大小，供查看页附件卡片展示与下载）
            String filesService = "";
            if (hasFileColumns(fields.detailFields)) {
                filesService = "site_" + siteCode + "_" + tableName + "_files";
                saveDataService(filesService, siteName + "-" + model.getModuleName() + "附件文件",
                        "SELECT id, original_name, file_ext, file_size FROM sys_file WHERE FIND_IN_SET(id, :ids)",
                        buildReqParamsJson("ids", "String"),
                        "站点[" + siteCode + "]模块[" + model.getModuleName() + "]附件文件信息（文件名/大小）");
            }
            Map<String, String> viewVars = new LinkedHashMap<>();
            viewVars.put("SITE_CODE", siteCode);
            viewVars.put("SITE_NAME_JSON", JSON.toJSONString(siteName));
            viewVars.put("SITE_DISPLAY_NAME_JSON", JSON.toJSONString(siteDisplayName));
            viewVars.put("THEME_COLOR_JSON", JSON.toJSONString(themeColor));
            viewVars.put("MODULE_NAME", htmlEscape(model.getModuleName()));
            viewVars.put("TABLE_NAME", tableName);
            viewVars.put("LIST_PAGE_CODE", listPageCode);
            viewVars.put("DETAIL_SERVICE", detailService);
            viewVars.put("DETAIL_FIELDS_JSON", JSON.toJSONString(fields.detailFields));
            viewVars.put("TITLE_FIELD", nullToEmpty(fields.titleField));
            viewVars.put("DATE_FIELD", nullToEmpty(fields.dateField));
            viewVars.put("LIST_FIELDS_JSON", JSON.toJSONString(fields.listFieldMetas));
            viewVars.put("FILE_SERVICE", filesService);
            SitePage viewPage = new SitePage();
            viewPage.pageCode = viewPageCode;
            viewPage.pageName = siteName + "-" + model.getModuleName() + "详情";
            viewPage.vueSource = fill(loadTemplate("view.tpl.vue"), viewVars);
            viewPage.modelId = model.getId();
            viewPage.routePath = "/dynamic/" + tableName + "/" + viewPageCode;
            viewPage.categorySegment = tableName;
            viewPage.pageDescription = "站点[" + siteCode + "]模块[" + model.getModuleName() + "]查看页";
            pages.add(viewPage);
        }

        // ===== 4. 站点级模板页源码（头/底/首页） =====
        // 首页资讯区块：lc_nrfb（内容发布）数据服务（展示站点单位的发布内容）
        Map<String, Object> nrfbSection = buildNrfbSection(siteCode, site.getUnitId(), siteName,
                nrfbViewPageCode, nrfbListPageCode);

        String categorySegment = "site_" + siteCode;
        Map<String, String> commonVars = new LinkedHashMap<>();
        commonVars.put("SITE_CODE", siteCode);
        commonVars.put("SITE_NAME_JSON", JSON.toJSONString(siteName));
        commonVars.put("SITE_DISPLAY_NAME_JSON", JSON.toJSONString(siteDisplayName));
        commonVars.put("SITE_ICON_JSON", JSON.toJSONString(siteIcon));
        commonVars.put("THEME_COLOR_JSON", JSON.toJSONString(themeColor));
        commonVars.put("SLOGAN_JSON", JSON.toJSONString(slogan));
        commonVars.put("BANNER_IMAGE_JSON", JSON.toJSONString(bannerImage));
        commonVars.put("UNIT_NAME_JSON", JSON.toJSONString(unitName));
        commonVars.put("MENUS_JSON", JSON.toJSONString(menuItems));
        commonVars.put("MODULES_JSON", JSON.toJSONString(homeModules));
        commonVars.put("NRFB_JSON", JSON.toJSONString(nrfbSection));

        SitePage headerPage = new SitePage();
        headerPage.pageCode = headerCode;
        headerPage.pageName = siteName + "站点头部";
        headerPage.vueSource = fill(loadTemplate("header.tpl.vue"), commonVars);
        headerPage.modelId = null;
        headerPage.routePath = "/dynamic/" + TEMPLATE_CATEGORY_ID + "/" + headerCode;
        headerPage.categorySegment = categorySegment;
        headerPage.pageCategory = Long.valueOf(TEMPLATE_CATEGORY_ID);
        headerPage.pageDescription = "站点[" + siteCode + "]头部模板";
        pages.add(headerPage);

        SitePage footerPage = new SitePage();
        footerPage.pageCode = footerCode;
        footerPage.pageName = siteName + "站点底部";
        footerPage.vueSource = fill(loadTemplate("footer.tpl.vue"), commonVars);
        footerPage.modelId = null;
        footerPage.routePath = "/dynamic/" + TEMPLATE_CATEGORY_ID + "/" + footerCode;
        footerPage.categorySegment = categorySegment;
        footerPage.pageCategory = Long.valueOf(TEMPLATE_CATEGORY_ID);
        footerPage.pageDescription = "站点[" + siteCode + "]底部模板";
        pages.add(footerPage);

        SitePage homePage = new SitePage();
        homePage.pageCode = homeCode;
        homePage.pageName = siteName + "站点首页";
        homePage.vueSource = fill(loadTemplate("home.tpl.vue"), commonVars);
        homePage.modelId = null;
        homePage.routePath = "/dynamic/" + TEMPLATE_CATEGORY_ID + "/" + homeCode;
        homePage.categorySegment = categorySegment;
        homePage.pageCategory = Long.valueOf(TEMPLATE_CATEGORY_ID);
        homePage.pageDescription = "站点[" + siteCode + "]首页模板";
        pages.add(homePage);

        // ===== 5. 保存页面源码 + 写本地文件（快） =====
        for (SitePage page : pages) {
            savePageSource(page);
            writeVueFile(page.categorySegment, page.pageCode, page.vueSource);
        }

        // ===== 6. 逐页编译发布（慢，每页约 10-30 秒） =====
        for (SitePage page : pages) {
            publishPage(page);
            log.info("[Site] 页面已生成并发布: code={}, route={}", page.pageCode, page.routePath);
        }

        // ===== 7. 返回生成结果 =====
        List<Map<String, Object>> pageList = new ArrayList<>();
        for (SitePage page : pages) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("pageCode", page.pageCode);
            item.put("pageName", page.pageName);
            item.put("routePath", page.routePath);
            pageList.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("homePageCode", homeCode);
        result.put("previewUrl", "/portal/site/" + siteCode);
        result.put("pageCount", pages.size());
        result.put("pages", pageList);
        log.info("[Site] 站点生成完成: siteCode={}, 页面数={}", siteCode, pages.size());
        return result;
    }

    /* ==================== 模块与字段解析 ==================== */

    /**
     * 解析所选模块：仅保留业务表存在 unit_id 字段的模型（保证数据可按单位过滤）
     */
    private List<SysLcModelTable> resolveModules(String modelIds) {
        List<SysLcModelTable> result = new ArrayList<>();
        if (StringUtils.isEmpty(modelIds)) {
            return result;
        }
        for (String part : modelIds.split(",")) {
            String idText = part == null ? "" : part.trim();
            if (idText.isEmpty()) {
                continue;
            }
            SysLcModelTable model;
            try {
                model = modelTableMapper.selectById(Long.valueOf(idText));
            } catch (NumberFormatException e) {
                continue;
            }
            if (model == null || StringUtils.isEmpty(model.getTableName())) {
                throw new ServiceException("所选模块不存在（ID: " + idText + "），请重新选择");
            }
            if (!hasColumn(model.getTableName(), "unit_id")) {
                throw new ServiceException("模块[" + model.getModuleName() + "]的业务表没有 unit_id 字段，无法按单位过滤数据");
            }
            result.add(model);
        }
        return result;
    }

    /**
     * 按物理表名解析低代码模型（用于补充生成站点内置页面，如首页资讯的查看页）
     */
    private SysLcModelTable resolveModelByTable(String tableName) {
        if (!hasTable(tableName) || !hasColumn(tableName, "unit_id")) {
            return null;
        }
        try {
            List<Long> ids = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_lc_model_table WHERE table_name = ? AND del_flag = '0' LIMIT 1",
                    Long.class, tableName);
            if (ids.isEmpty()) {
                return null;
            }
            return modelTableMapper.selectById(ids.get(0));
        } catch (Exception e) {
            log.warn("[Site] 解析内置页面模型失败: table={}, {}", tableName, e.getMessage());
            return null;
        }
    }

    /**
     * 读取模块字段元数据；元数据缺失时按物理表列兜底（保证页面可生成）
     */
    private List<SysLcModelColumn> resolveColumns(SysLcModelTable model) {
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(model.getId());
        if (columns != null && !columns.isEmpty()) {
            return columns;
        }
        List<SysLcModelColumn> result = new ArrayList<>();
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT COLUMN_NAME AS colName, COLUMN_COMMENT AS colLabel, DATA_TYPE AS dataType "
                            + "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = (SELECT DATABASE()) "
                            + "AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION",
                    model.getTableName());
            for (Map<String, Object> row : rows) {
                String name = row.get("colName") == null ? null : String.valueOf(row.get("colName"));
                if (StringUtils.isEmpty(name) || SYSTEM_COLUMNS.contains(name.toLowerCase())) {
                    continue;
                }
                SysLcModelColumn column = new SysLcModelColumn();
                column.setColumnName(name);
                column.setColumnComment(row.get("colLabel") == null ? name : String.valueOf(row.get("colLabel")));
                column.setColumnType(row.get("dataType") == null ? "varchar" : String.valueOf(row.get("dataType")));
                column.setIsList(1);
                column.setIsDetail(1);
                result.add(column);
            }
        } catch (Exception e) {
            log.warn("[Site] 读取模块物理表字段失败: table={}, {}", model.getTableName(), e.getMessage());
        }
        return result;
    }

    /**
     * 解析页面展示字段：标题 / 日期 / 摘要 / 图片 / 列表列 / 详情字段
     */
    private ModuleFields resolveFields(SysLcModelTable model, List<SysLcModelColumn> columns) {
        ModuleFields fields = new ModuleFields();
        List<SysLcModelColumn> biz = new ArrayList<>();
        if (columns != null) {
            for (SysLcModelColumn column : columns) {
                if (StringUtils.isEmpty(column.getColumnName())) {
                    continue;
                }
                if (SYSTEM_COLUMNS.contains(column.getColumnName().toLowerCase())) {
                    continue;
                }
                biz.add(column);
            }
        }
        String tableName = model.getTableName();

        // 标题字段
        fields.titleField = pickTitleField(biz);
        // 日期字段：模型配置优先，其次 create_time（物理表存在时）
        fields.dateField = pickDateField(model, biz, tableName);
        // 摘要字段
        fields.summaryField = pickSummaryField(biz, fields.titleField);
        // 图片字段：模型配置优先，其次组件类型/命名后缀
        fields.imageField = pickImageField(model, biz);

        // 列表列：is_list=1 的业务列（上限 20），并补齐标题/摘要/图片/业务日期字段
        List<String> listColumns = new ArrayList<>();
        for (SysLcModelColumn column : biz) {
            if (listColumns.size() >= LIST_COLUMN_LIMIT) {
                break;
            }
            if (Integer.valueOf(1).equals(column.getIsList())) {
                listColumns.add(column.getColumnName());
            }
        }
        addIfAbsent(listColumns, fields.titleField);
        addIfAbsent(listColumns, fields.summaryField);
        addIfAbsent(listColumns, fields.imageField);
        if (fields.dateField != null && !"create_time".equals(fields.dateField)) {
            addIfAbsent(listColumns, fields.dateField);
        }
        fields.listColumns = listColumns;

        // 详情字段：is_detail=1 的业务列（至少保证全部业务列可展示）
        List<Map<String, String>> detailFields = new ArrayList<>();
        for (SysLcModelColumn column : biz) {
            if (!Integer.valueOf(1).equals(column.getIsDetail()) && !isImageColumn(column)) {
                continue;
            }
            Map<String, String> item = new LinkedHashMap<>();
            item.put("name", column.getColumnName());
            item.put("label", StringUtils.isNotEmpty(column.getColumnComment())
                    ? column.getColumnComment() : column.getColumnName());
            item.put("componentType", column.getComponentType() == null ? "" : column.getComponentType());
            detailFields.add(item);
        }
        fields.detailFields = detailFields;

        // 查看页上区信息行：列表显示字段元数据（模板端过滤标题/日期/媒体/大文本后展示）
        List<Map<String, String>> listFieldMetas = new ArrayList<>();
        for (String columnName : listColumns) {
            for (SysLcModelColumn column : biz) {
                if (columnName.equals(column.getColumnName())) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("name", column.getColumnName());
                    item.put("label", StringUtils.isNotEmpty(column.getColumnComment())
                            ? column.getColumnComment() : column.getColumnName());
                    item.put("componentType", column.getComponentType() == null ? "" : column.getComponentType());
                    listFieldMetas.add(item);
                    break;
                }
            }
        }
        fields.listFieldMetas = listFieldMetas;
        return fields;
    }

    /**
     * 标题字段：title > *_name > name > 第一个字符串类型列
     */
    private String pickTitleField(List<SysLcModelColumn> biz) {
        for (SysLcModelColumn column : biz) {
            if ("title".equalsIgnoreCase(column.getColumnName())) {
                return column.getColumnName();
            }
        }
        for (SysLcModelColumn column : biz) {
            if (column.getColumnName().toLowerCase().endsWith("_name")) {
                return column.getColumnName();
            }
        }
        for (SysLcModelColumn column : biz) {
            if ("name".equalsIgnoreCase(column.getColumnName())) {
                return column.getColumnName();
            }
        }
        for (SysLcModelColumn column : biz) {
            if (Integer.valueOf(1).equals(column.getIsList()) && isStringColumn(column)) {
                return column.getColumnName();
            }
        }
        for (SysLcModelColumn column : biz) {
            if (isStringColumn(column)) {
                return column.getColumnName();
            }
        }
        return biz.isEmpty() ? null : biz.get(0).getColumnName();
    }

    /**
     * 日期字段：模型 displayTimeField 优先，其次 create_time
     */
    private String pickDateField(SysLcModelTable model, List<SysLcModelColumn> biz, String tableName) {
        String configured = model.getDisplayTimeField();
        if (StringUtils.isNotEmpty(configured)) {
            for (SysLcModelColumn column : biz) {
                if (configured.equalsIgnoreCase(column.getColumnName())) {
                    return column.getColumnName();
                }
            }
        }
        return hasColumn(tableName, "create_time") ? "create_time" : null;
    }

    /**
     * 摘要字段：按关键字命中第一个文本类型列（排除标题与图片列）
     */
    private String pickSummaryField(List<SysLcModelColumn> biz, String titleField) {
        for (String hint : SUMMARY_HINTS) {
            for (SysLcModelColumn column : biz) {
                String name = column.getColumnName().toLowerCase();
                if (name.equals(titleField == null ? null : titleField.toLowerCase())) {
                    continue;
                }
                if (isImageColumn(column)) {
                    continue;
                }
                if (name.contains(hint) && isStringColumn(column)) {
                    return column.getColumnName();
                }
            }
        }
        return null;
    }

    /**
     * 图片字段：模型 displayImageField 优先，其次组件类型，再次命名后缀
     */
    private String pickImageField(SysLcModelTable model, List<SysLcModelColumn> biz) {
        String configured = model.getDisplayImageField();
        if (StringUtils.isNotEmpty(configured)) {
            for (SysLcModelColumn column : biz) {
                if (configured.equalsIgnoreCase(column.getColumnName())) {
                    return column.getColumnName();
                }
            }
        }
        for (SysLcModelColumn column : biz) {
            if (isImageColumn(column)) {
                return column.getColumnName();
            }
        }
        for (SysLcModelColumn column : biz) {
            String name = column.getColumnName().toLowerCase();
            for (String suffix : IMAGE_SUFFIXES) {
                if (name.endsWith(suffix)) {
                    return column.getColumnName();
                }
            }
        }
        return null;
    }

    private boolean isImageColumn(SysLcModelColumn column) {
        String component = column.getComponentType() == null ? "" : column.getComponentType().toLowerCase();
        return component.contains("image") || component.contains("upload");
    }

    /**
     * 详情字段中是否存在附件类列（upload / upload-file / file）
     */
    private boolean hasFileColumns(List<Map<String, String>> detailFields) {
        if (detailFields == null || detailFields.isEmpty()) {
            return false;
        }
        for (Map<String, String> field : detailFields) {
            String component = field.get("componentType") == null ? "" : field.get("componentType").toLowerCase();
            if ("upload".equals(component) || "upload-file".equals(component) || "file".equals(component)) {
                return true;
            }
        }
        return false;
    }

    private boolean isStringColumn(SysLcModelColumn column) {
        String component = column.getComponentType() == null ? "" : column.getComponentType().toLowerCase();
        if ("input".equals(component) || "textarea".equals(component) || "editor".equals(component)) {
            return true;
        }
        String type = column.getColumnType() == null ? "" : column.getColumnType().toLowerCase();
        return type.contains("char") || type.contains("text") || (type.contains("varchar"));
    }

    /* ==================== 数据服务 ==================== */

    /**
     * 列表 SQL：所选单位及子部门可见数据；支持关键词（标题字段）检索；由执行引擎自动分页
     */
    private String buildListSql(String tableName, ModuleFields fields, Long unitId) {
        String timeColumn = hasColumn(tableName, "create_time") ? "create_time" : "id";
        StringBuilder select = new StringBuilder("id");
        for (String column : fields.listColumns) {
            select.append(", `").append(column).append("`");
        }
        if (!fields.listColumns.contains(timeColumn)) {
            select.append(", `").append(timeColumn).append("`");
        }
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(select).append(" FROM `").append(tableName).append("`");
        sql.append(" WHERE 1 = 1");
        if (hasColumn(tableName, "del_flag")) {
            sql.append(" AND del_flag = '0'");
        }
        sql.append(" AND unit_id IN (").append(buildUnitScopeSql(unitId)).append(")");
        if (fields.titleField != null) {
            sql.append(" AND (:keyword IS NULL OR :keyword = '' OR `").append(fields.titleField)
                    .append("` LIKE CONCAT('%', :keyword, '%'))");
        }
        sql.append(" ORDER BY `").append(timeColumn).append("` DESC");
        return sql.toString();
    }

    /**
     * 详情 SQL：按主键查询单条，仍按单位过滤（防止越权查看其他单位数据）
     */
    private String buildDetailSql(String tableName, Long unitId) {
        String delFlagCond = hasColumn(tableName, "del_flag") ? " AND del_flag = '0'" : "";
        return "SELECT * FROM `" + tableName + "` WHERE id = :id" + delFlagCond
                + " AND unit_id IN (" + buildUnitScopeSql(unitId) + ")";
    }

    /**
     * 首页资讯区块：基于 lc_nrfb（内容发布）物理表生成站点单位的资讯数据服务
     * <p>
     * 表不存在或缺少 unit_id 时返回 enabled=false（首页仅展示模块栏目）；
     * 站点未选择 lc_nrfb 模块时页面编码为空，首页卡片点击不跳转。
     *
     * @return {enabled, service, viewPageCode, listPageCode}
     */
    private Map<String, Object> buildNrfbSection(String siteCode, Long unitId, String siteName,
            String viewPageCode, String listPageCode) {
        Map<String, Object> section = new LinkedHashMap<>();
        section.put("enabled", false);
        section.put("service", null);
        section.put("viewPageCode", viewPageCode);
        section.put("listPageCode", listPageCode);
        if (!hasTable("lc_nrfb") || !hasColumn("lc_nrfb", "unit_id")) {
            return section;
        }
        List<String> columns = new ArrayList<>();
        for (String column : new String[]{"title", "subtitle", "summary", "cover_image", "publish_date",
                "category_id", "is_top", "view_count", "create_time"}) {
            if (hasColumn("lc_nrfb", column)) {
                columns.add(column);
            }
        }
        StringBuilder sql = new StringBuilder("SELECT id");
        for (String column : columns) {
            sql.append(", `").append(column).append("`");
        }
        sql.append(" FROM `lc_nrfb` WHERE 1 = 1");
        if (hasColumn("lc_nrfb", "del_flag")) {
            sql.append(" AND del_flag = '0'");
        }
        sql.append(" AND unit_id IN (").append(buildUnitScopeSql(unitId)).append(")");
        if (columns.contains("publish_date")) {
            sql.append(" ORDER BY `publish_date` DESC, `create_time` DESC");
        } else {
            sql.append(" ORDER BY `create_time` DESC");
        }
        String serviceCode = "site_" + siteCode + "_nrfb_home";
        saveDataService(serviceCode, siteName + "-内容发布资讯", sql.toString(), null,
                "站点[" + siteCode + "]首页内容发布资讯（按单位过滤）");
        section.put("enabled", true);
        section.put("service", serviceCode);
        return section;
    }

    /**
     * 单位数据范围 SQL：所选单位 + 递归子部门
     */
    private String buildUnitScopeSql(Long unitId) {
        return "WITH RECURSIVE dTree AS (SELECT id FROM sys_dept WHERE id = " + unitId
                + " UNION ALL SELECT d.id FROM sys_dept d JOIN dTree dt ON d.parent_id = dt.id)"
                + " SELECT id FROM dTree";
    }

    /**
     * 保存（或更新）数据服务
     */
    private void saveDataService(String code, String name, String sql, String reqParamsJson, String requirementDesc) {
        SysLcDataService exist = dataServiceService.selectSysLcDataServiceByCode(code);
        if (exist != null) {
            exist.setName(name);
            exist.setCustomSql(sql);
            exist.setReqParamsJson(reqParamsJson);
            exist.setRequirementDesc(requirementDesc);
            dataServiceService.updateSysLcDataService(exist);
            return;
        }
        SysLcDataService service = new SysLcDataService();
        service.setId(IdUtils.getSnowflakeId());
        service.setName(name);
        service.setCode(code);
        // 2 = 自定义 SQL
        service.setType("2");
        service.setCustomSql(sql);
        service.setReqParamsJson(reqParamsJson);
        service.setStatus("0");
        service.setIsCache("0");
        service.setCacheTime(60);
        service.setIsLimit("0");
        service.setLimitCount(100);
        service.setLimitTime(60);
        service.setDelFlag("0");
        service.setRequirementDesc(requirementDesc);
        dataServiceService.insertSysLcDataService(service);
    }

    private String buildReqParamsJson(String name, String type) {
        List<Map<String, Object>> params = new ArrayList<>();
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("type", type);
        item.put("required", false);
        params.add(item);
        return JSON.toJSONString(params);
    }

    /* ==================== 页面保存与发布 ==================== */

    /**
     * 保存（或更新）页面资源记录
     */
    private void savePageSource(SitePage page) {
        Date now = DateUtils.getNowDate();
        String username = SecurityUtils.getUsername();
        SysLcPageSource exist = pageSourceMapper.selectByPageCodeAndTerminal(page.pageCode, TERMINAL_PC,
                page.modelId);
        if (exist != null) {
            exist.setPageName(page.pageName);
            exist.setVueSource(page.vueSource);
            exist.setPageFunctionType(PAGE_FUNC_CUSTOM);
            exist.setPageType("dynamic");
            exist.setPageDescription(page.pageDescription);
            if (page.pageCategory != null) {
                exist.setPageCategory(page.pageCategory);
            }
            exist.setUpdateBy(username);
            exist.setUpdateTime(now);
            pageSourceMapper.update(exist);
            return;
        }
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCode(page.pageCode);
        source.setPageName(page.pageName);
        source.setVueSource(page.vueSource);
        source.setStatus("0");
        source.setModelId(page.modelId);
        source.setTerminalType(TERMINAL_PC);
        source.setPageCategory(page.pageCategory);
        source.setPageFunctionType(PAGE_FUNC_CUSTOM);
        source.setPageType("dynamic");
        source.setPageDescription(page.pageDescription);
        source.setCreateBy(username);
        source.setCreateTime(now);
        dynamicPageService.saveSource(source);
    }

    /**
     * 把页面源码写入前端工程（dynamicPageGuard 本地优先命中，便于开发环境即时预览）
     * <p>
     * 本地文件仅服务于开发环境预览，生产环境发布编译使用数据库中的源码；
     * 写入失败只记录日志，不阻断一键生成与后续发布。
     */
    private void writeVueFile(String categorySegment, String pageCode, String vueSource) {
        File dir = resolveDynamicPageDir(categorySegment);
        if (dir == null) {
            return;
        }
        File file = new File(dir, pageCode + ".vue");
        try {
            Files.write(file.toPath(), vueSource.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.warn("[Site] 本地预览文件写入失败（跳过，不影响生成发布）: code={}, file={}", pageCode,
                    file.getAbsolutePath(), e);
        } catch (RuntimeException e) {
            // 非 IO 异常多为代码缺陷，保留 error 级与堆栈，避免静默降级为 warn
            log.error("[Site] 本地预览文件写入异常: code={}, file={}", pageCode, file.getAbsolutePath(), e);
        }
    }

    /**
     * 解析前端动态页面目录：views/pc/dynamic/{分类段}
     *
     * @return 页面目录；无法创建时返回 null（调用方跳过本地文件写入）
     */
    private File resolveDynamicPageDir(String categorySegment) {
        String configuredRoot = SuiteFileHelper.getFrontendRootPath(jdbcTemplate);
        File root = new File(configuredRoot);
        if (!root.exists()) {
            File fallback = new File(System.getProperty("user.dir"), "huidiandian-ui/src/views/pc");
            log.warn("[Site] 前端根路径 {} 不存在，回退到 {}", configuredRoot, fallback.getAbsolutePath());
            root = fallback;
        }
        File dir = new File(root, "dynamic" + File.separator + categorySegment);
        if (!dir.exists() && !dir.mkdirs()) {
            log.warn("[Site] 创建前端页面目录失败，跳过本地文件写入: {}", dir.getAbsolutePath());
            return null;
        }
        return dir;
    }

    /**
     * 编译发布页面（跳过管理端菜单同步，站点页面统一由站点管理维护）
     */
    private void publishPage(SitePage page) throws Exception {
        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(page.pageCode);
        publishDTO.setModelId(page.modelId);
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(page.pageCode, TERMINAL_PC, page.modelId));
        publishDTO.setRoutePath(page.routePath);
        publishDTO.setTerminalType(TERMINAL_PC);
        publishDTO.setPageCategory(page.pageCategory == null ? null : String.valueOf(page.pageCategory));
        publishDTO.setSkipMenuSync(Boolean.TRUE);
        dynamicPageService.publishVersion(publishDTO);
    }

    /* ==================== 模板与工具 ==================== */

    /**
     * 读取站点页面模板（classpath:/templates/site/）
     */
    private String loadTemplate(String name) {
        try (InputStream in = new ClassPathResource("templates/site/" + name).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ServiceException("读取站点页面模板失败：" + name);
        }
    }

    /**
     * 占位符替换：@@KEY@@ -> value
     */
    private String fill(String template, Map<String, String> vars) {
        String result = template;
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            result = result.replace("@@" + entry.getKey() + "@@", entry.getValue() == null ? "" : entry.getValue());
        }
        return result;
    }

    private String resolveUnitName(Long unitId) {
        try {
            List<String> names = jdbcTemplate.queryForList(
                    "SELECT dept_name FROM sys_dept WHERE id = ? AND del_flag = '0'", String.class, unitId);
            return names.isEmpty() ? null : names.get(0);
        } catch (Exception e) {
            log.warn("[Site] 查询单位名称失败: unitId={}, {}", unitId, e.getMessage());
            return null;
        }
    }

    private boolean hasTable(String tableName) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM information_schema.TABLES WHERE TABLE_SCHEMA = (SELECT DATABASE()) "
                            + "AND TABLE_NAME = ?",
                    Integer.class, tableName);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasColumn(String tableName, String columnName) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = (SELECT DATABASE()) "
                            + "AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                    Integer.class, tableName, columnName);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void checkPageCode(String pageCode) {
        if (pageCode.length() > PAGE_CODE_MAX_LENGTH) {
            throw new ServiceException("页面编码超长（" + pageCode.length() + " > 64）：" + pageCode
                    + "，请缩短站点编码或模块表名");
        }
    }

    private void addIfAbsent(List<String> list, String value) {
        if (value != null && !list.contains(value)) {
            list.add(value);
        }
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * HTML 转义（模块名称展示在模板与 JS 常量中）
     */
    private String htmlEscape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /**
     * 待生成页面
     */
    private static class SitePage {
        /** 页面编码 */
        String pageCode;
        /** 页面名称 */
        String pageName;
        /** 页面源码 */
        String vueSource;
        /** 绑定模型ID（模板页为空） */
        Long modelId;
        /** 发布路由 */
        String routePath;
        /** 页面分类（模板页为游客端模板分类） */
        Long pageCategory;
        /** 本地文件目录段（列表/查看页为表名，模板页为 site_{code}） */
        String categorySegment;
        /** 页面说明 */
        String pageDescription;
    }

    /**
     * 模块展示字段解析结果
     */
    private static class ModuleFields {
        /** 标题字段 */
        String titleField;
        /** 日期字段 */
        String dateField;
        /** 摘要字段 */
        String summaryField;
        /** 图片字段 */
        String imageField;
        /** 列表页 SELECT 列 */
        List<String> listColumns = new ArrayList<>();
        /** 查看页展示字段 */
        List<Map<String, String>> detailFields = new ArrayList<>();
        /** 查看页上区信息行字段（列表显示字段元数据） */
        List<Map<String, String>> listFieldMetas = new ArrayList<>();
    }
}
