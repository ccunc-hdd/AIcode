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
import com.huidiandian.lowcode.domain.SysLcResourceAllocConfig;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 资源分配工作台：页面生成器
 * <p>
 * 「生成页面」的产物由三部分组成：
 * 1. 前端页面文件：写入 huidiandian-ui/src/views/pc/dynamic/{分类段}/{pageCode}.vue，
 * 由 dynamicPageGuard 本地命中，无需编译服务即可访问；
 * 2. 页面资源表记录：sys_lc_page_source（保存同一份 vueSource）；
 * 3. 页面所需数据接口：sys_lc_data_service（自定义 SQL 类型）。
 */
@Component
public class ResourceAllocPageGenerator {

    private static final Logger log = LoggerFactory.getLogger(ResourceAllocPageGenerator.class);

    /** 页面功能类型：工作台 */
    private static final Long PAGE_FUNC_WORKBENCH = 2246L;

    /** 页面功能类型：数据管理 */
    private static final Long PAGE_FUNC_MANAGE = 2245L;

    /** 页面功能类型：数据详情 */
    private static final Long PAGE_FUNC_DATA_DETAIL = 2243L;

    /** 终端：电脑端 */
    private static final String TERMINAL_PC = "pc";

    /** 终端：手机端 */
    private static final String TERMINAL_MOBILE = "mobile";

    /** 数据接口编码前缀 */
    private static final String SERVICE_PREFIX = "api_ra_";

    /** 分配表基础字段与系统字段（业务字段之外的列） */
    private static final Set<String> RESERVED_COLUMNS = new HashSet<>(Arrays.asList(
            "id", "resource_table", "resource_id", "sub_table", "sub_id", "user_id", "dept_id", "unit_id",
            "alloc_status", "alloc_time", "cancel_time", "create_by", "create_time", "update_by", "update_time",
            "del_flag"));

    /**
     * 「简易内容」组件类型：工作台顶部第二行展示的字段范围。
     * <p>对应：输入框、数字输入框、单选框、多选框、选择器、开关、评分、时间、时间区间、滑块、
     * 日期、日期区间、级联选择器、穿梭框、树形控件、树形选择。</p>
     */
    private static final Set<String> SIMPLE_COMPONENTS = new HashSet<>(Arrays.asList(
            "input", "input-number", "radio", "checkbox", "checkbox-group", "select",
            "switch", "rate", "slider",
            "time-picker", "time-select", "time-range",
            "date-picker", "date", "date-range", "daterange", "datetime-range",
            "cascader", "transfer", "tree", "tree-select"));

    /** 顶部第二行展示的简易内容字段数量 */
    private static final int SIMPLE_FIELD_LIMIT = 5;

    /**
     * 「选择类」组件类型：工作台顶部右侧展示的字段范围
     */
    private static final Set<String> SELECT_COMPONENTS = new HashSet<>(Arrays.asList(
            "select", "radio", "checkbox", "checkbox-group", "cascader", "tree-select", "transfer"));

    /** 顶部右侧展示的选择类字段数量 */
    private static final int SELECT_FIELD_LIMIT = 2;

    /**
     * 「富内容」组件类型：使用工作台主体区域展示字段内容的范围（只显示内容，不显示字段名）
     */
    private static final Set<String> RICH_COMPONENTS = new HashSet<>(Arrays.asList(
            "textarea", "editor", "upload", "image-upload", "audio", "video"));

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
     * 构建前端拼装 SFC 所需的上下文
     */
    public Map<String, Object> buildConfigJson(SysLcResourceAllocConfig config) {
        SysLcModelTable mainModel = requireModel(config.getMainModelId(), "资源模块");
        SysLcModelTable subModel = config.getSubModelId() == null ? null
                : modelTableMapper.selectById(config.getSubModelId());

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("configId", String.valueOf(config.getId()));
        json.put("configName", config.getConfigName());
        json.put("mainModelId", String.valueOf(mainModel.getId()));
        json.put("mainModelName", mainModel.getModuleName());
        json.put("mainTableName", mainModel.getTableName());
        // 顶部通栏展示字段：infoFields[0] 为标题字段，随后为选择类字段与简易内容字段；
        // selectFields 供顶部右侧展示，simpleFields 供顶部第二行展示。三者与主模块信息查询 SQL 同源，
        // 避免字段未出现在 SQL 中导致页面取不到值。
        List<Map<String, String>> simpleFields = resolveSimpleFields(mainModel);
        json.put("selectFields", resolveSelectFields(mainModel));
        json.put("simpleFields", simpleFields);
        json.put("infoFields", resolveInfoFields(mainModel, simpleFields));
        json.put("mainInfoFields", json.get("infoFields"));
        json.put("mainAllocTable", config.getMainAllocTable());
        json.put("subModelId", subModel == null ? null : String.valueOf(subModel.getId()));
        json.put("subModelName", subModel == null ? null : subModel.getModuleName());
        json.put("subTableName", subModel == null ? null : subModel.getTableName());
        json.put("subAllocTable", config.getSubAllocTable());
        json.put("detailButtonName", config.getDetailButtonName());
        json.put("usageButtonName", config.getUsageButtonName());
        json.put("detailPageId", config.getDetailPageId() == null ? null : String.valueOf(config.getDetailPageId()));
        json.put("usageWorkbenchPageId",
                config.getUsageWorkbenchPageId() == null ? null : String.valueOf(config.getUsageWorkbenchPageId()));
        json.put("servicePrefix", SERVICE_PREFIX + config.getId());
        json.put("pageCode", buildWorkbenchPageCode(config.getId()));
        json.put("myPageCode", buildMyListPageCode(config.getId()));
        json.put("categorySegment", mainModel.getTableName());
        json.put("detailPageRoute", resolvePageRoute(config.getDetailPageId()));
        json.put("usagePageRoute", resolvePageRoute(config.getUsageWorkbenchPageId()));
        json.put("imageField", resolveImageField(mainModel));
        json.put("businessFields", resolveBusinessFields(config.getMainAllocTable()));
        json.put("subInfoFields", subModel == null ? new ArrayList<>() : resolveInfoFields(subModel));
        json.put("subSimpleFields", subModel == null ? new ArrayList<>() : resolveSimpleFields(subModel));
        json.put("subRichFields", resolveRichFields(subModel));
        json.put("subBizFields", resolveBusinessFields(config.getSubAllocTable()));
        return json;
    }

    /**
     * 分配表业务字段清单（字段名 + 中文名），供"我的资源"卡片展示
     */
    private List<Map<String, String>> resolveBusinessFields(String tableName) {
        List<Map<String, String>> result = new ArrayList<>();
        if (tableName == null || tableName.trim().isEmpty()) {
            return result;
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT column_name AS colName, column_comment AS colLabel FROM information_schema.columns "
                            + "WHERE table_schema = (SELECT database()) AND table_name = ? ORDER BY ordinal_position",
                    tableName);
            for (Map<String, Object> row : rows) {
                String name = row.get("colName") == null ? null : String.valueOf(row.get("colName"));
                if (name == null || RESERVED_COLUMNS.contains(name.toLowerCase())) {
                    continue;
                }
                Map<String, String> item = new LinkedHashMap<>();
                item.put("name", name);
                item.put("label", row.get("colLabel") == null ? name : String.valueOf(row.get("colLabel")));
                result.add(item);
            }
        } catch (Exception e) {
            log.warn("[ResourceAlloc] 查询分配表业务字段清单失败: {}", e.getMessage());
        }
        return result;
    }

    /**
     * 解析页面资源对应的运行时路由（/dynamic/{分类段}/{pageCode}）
     */
    private String resolvePageRoute(Long pageId) {
        if (pageId == null) {
            return null;
        }
        SysLcPageSource page = pageSourceMapper.selectById(pageId);
        if (page == null || page.getPageCode() == null) {
            return null;
        }
        String segment = null;
        if (page.getModelId() != null) {
            SysLcModelTable model = modelTableMapper.selectById(page.getModelId());
            if (model != null) {
                segment = model.getTableName();
            }
        }
        if (segment == null || segment.trim().isEmpty()) {
            segment = page.getPageCategory() == null ? "common" : String.valueOf(page.getPageCategory());
        }
        return "/dynamic/" + segment + "/" + page.getPageCode();
    }

    /**
     * 解析主模块的图片字段（用于卡片左图右文布局）
     */
    private String resolveImageField(SysLcModelTable mainModel) {
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(mainModel.getId());
        if (columns == null) {
            return null;
        }
        for (SysLcModelColumn column : columns) {
            String componentType = column.getComponentType();
            if (column.getColumnName() != null && componentType != null && componentType.contains("image")) {
                return column.getColumnName();
            }
        }
        return null;
    }

    /**
     * 生成「资源分配工作台」页面
     *
     * @param config    配置
     * @param vueSource 前端拼装的 Vue SFC 源码
     * @return 页面ID
     */
    public Long generateWorkbenchPage(SysLcResourceAllocConfig config, String vueSource) throws Exception {
        return generateWorkbenchPage(config, vueSource, TERMINAL_PC);
    }

    /**
     * 生成「资源分配工作台」页面（支持电脑版 / 手机版）
     *
     * @param config       配置
     * @param vueSource    前端拼装的 Vue SFC 源码
     * @param terminalType 终端类型 pc / mobile
     * @return 页面ID
     */
    public Long generateWorkbenchPage(SysLcResourceAllocConfig config, String vueSource, String terminalType)
            throws Exception {
        String resolvedTerminal = TERMINAL_MOBILE.equals(terminalType) ? TERMINAL_MOBILE : TERMINAL_PC;
        boolean mobile = TERMINAL_MOBILE.equals(resolvedTerminal);
        if (vueSource == null || vueSource.trim().isEmpty()) {
            throw new ServiceException("页面源码为空，无法生成");
        }
        if (config.getMainAllocTable() == null || config.getMainAllocTable().trim().isEmpty()) {
            throw new ServiceException("请先生成分配表，再生成页面");
        }
        SysLcModelTable mainModel = requireModel(config.getMainModelId(), "资源模块");
        String pageCode = buildWorkbenchPageCode(config.getId());
        String pageName = buildWorkbenchPageName(config, mainModel) + (mobile ? "（手机版）" : "");

        createWorkbenchDataServices(config, mainModel);
        Long pageId = savePageSource(pageCode, pageName, vueSource, mainModel, PAGE_FUNC_WORKBENCH, "detail",
                "资源分配工作台页面：顶部通栏统计 + 左侧操作区 + 右侧用户分配列表", resolvedTerminal);
        writeVueFile(mainModel.getTableName(), pageCode, vueSource, resolvedTerminal);
        publishPage(mainModel, pageCode, resolvedTerminal);
        log.info("[ResourceAlloc] 分配工作台页面生成完成: pageCode={}, terminal={}, pageId={}", pageCode, resolvedTerminal,
                pageId);
        return pageId;
    }

    /**
     * 生成「我的资源列表」页面
     *
     * @param config    配置
     * @param vueSource 前端拼装的 Vue SFC 源码
     * @return 页面ID
     */
    public Long generateMyListPage(SysLcResourceAllocConfig config, String vueSource) throws Exception {
        return generateMyListPage(config, vueSource, TERMINAL_PC);
    }

    /**
     * 生成「我的资源列表」页面（支持电脑版 / 手机版）
     *
     * @param config       配置
     * @param vueSource    前端拼装的 Vue SFC 源码
     * @param terminalType 终端类型 pc / mobile
     * @return 页面ID
     */
    public Long generateMyListPage(SysLcResourceAllocConfig config, String vueSource, String terminalType)
            throws Exception {
        String resolvedTerminal = TERMINAL_MOBILE.equals(terminalType) ? TERMINAL_MOBILE : TERMINAL_PC;
        boolean mobile = TERMINAL_MOBILE.equals(resolvedTerminal);
        if (vueSource == null || vueSource.trim().isEmpty()) {
            throw new ServiceException("页面源码为空，无法生成");
        }
        if (config.getMainAllocTable() == null || config.getMainAllocTable().trim().isEmpty()) {
            throw new ServiceException("请先生成分配表，再生成页面");
        }
        SysLcModelTable mainModel = requireModel(config.getMainModelId(), "资源模块");
        String pageCode = buildMyListPageCode(config.getId());
        String pageName = "我的" + nullToEmpty(mainModel.getModuleName()) + (mobile ? "（手机版）" : "");

        createMyListDataService(config, mainModel);
        Long pageId = savePageSource(pageCode, pageName, vueSource, mainModel, PAGE_FUNC_MANAGE, "dynamic",
                "我的资源列表页：查询当前登录用户已分配的资源，卡片展示并提供详情与资源使用入口", resolvedTerminal);
        writeVueFile(mainModel.getTableName(), pageCode, vueSource, resolvedTerminal);
        publishPage(mainModel, pageCode, resolvedTerminal);
        log.info("[ResourceAlloc] 我的资源列表页生成完成: pageCode={}, terminal={}, pageId={}", pageCode, resolvedTerminal,
                pageId);
        return pageId;
    }

    /**
     * 组装数据接口请求参数定义 JSON
     */
    private String buildReqParams(Object... nameTypePairs) {
        List<Map<String, Object>> params = new ArrayList<>();
        for (int i = 0; i + 1 < nameTypePairs.length; i += 2) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", String.valueOf(nameTypePairs[i]));
            item.put("type", String.valueOf(nameTypePairs[i + 1]));
            item.put("required", false);
            params.add(item);
        }
        return JSON.toJSONString(params);
    }

    /**
     * 创建分配工作台页面所需的数据接口
     */
    private void createWorkbenchDataServices(SysLcResourceAllocConfig config, SysLcModelTable mainModel) {
        String prefix = SERVICE_PREFIX + config.getId();
        String mainAlloc = config.getMainAllocTable();
        String mainTable = mainModel.getTableName();
        String resourceId = "resourceId";

        // 1) 主模块基本信息（顶部通栏）
        String infoFields = resolveInfoFieldSql(mainModel);
        String mainInfoSql = "SELECT " + infoFields + " FROM `" + mainTable
                + "` k WHERE k.id = :resourceId AND k.del_flag = '0'";
        saveDataService(prefix + "_main_info", config.getConfigName() + "-主模块信息", mainInfoSql,
                buildReqParams(resourceId, "Long"), "资源分配工作台-主模块基本信息", null);

        // 2) 分配数量统计
        String statSql = "SELECT "
                + "IFNULL(SUM(CASE WHEN alloc_status = '1' THEN 1 ELSE 0 END), 0) AS allocatedCount, "
                + "IFNULL(SUM(CASE WHEN alloc_status = '2' THEN 1 ELSE 0 END), 0) AS cancelledCount "
                + "FROM `" + mainAlloc + "` WHERE resource_id = :resourceId AND del_flag = '0'";
        saveDataService(prefix + "_stat", config.getConfigName() + "-分配数量统计", statSql,
                buildReqParams(resourceId, "Long"), "资源分配工作台-分配数量统计", null);

        // 3) 用户列表（含分配状态与组合查询）
        String userListSql = "SELECT u.id AS userId, u.user_name AS userName, u.nick_name AS nickName, "
                + "u.phonenumber AS phonenumber, d.dept_name AS deptName, "
                + "(SELECT GROUP_CONCAT(r.role_name) FROM sys_user_role ur JOIN sys_role r ON r.id = ur.role_id "
                + " WHERE ur.user_id = u.id) AS roleName, "
                + "a.id AS allocId, a.alloc_time AS allocTime, a.cancel_time AS cancelTime, "
                + "CASE WHEN a.id IS NULL THEN '未分配' WHEN a.alloc_status = '1' THEN '已分配' "
                + "WHEN a.alloc_status = '2' THEN '已取消分配' ELSE '未分配' END AS allocStatus, "
                + "CASE WHEN a.id IS NULL THEN 'unallocated' WHEN a.alloc_status = '1' THEN 'allocated' "
                + "WHEN a.alloc_status = '2' THEN 'cancelled' ELSE 'unallocated' END AS allocStatusCode "
                + "FROM sys_user u "
                + "LEFT JOIN sys_dept d ON d.id = u.dept_id "
                + "LEFT JOIN `" + mainAlloc + "` a ON a.user_id = u.id AND a.resource_id = :resourceId AND a.del_flag = '0' "
                + "WHERE u.del_flag = '0' AND u.status = '0' "
                + "AND (IFNULL(:nickName, '') = '' OR u.nick_name LIKE CONCAT('%', :nickName, '%')) "
                + "AND (IFNULL(:userName, '') = '' OR u.user_name LIKE CONCAT('%', :userName, '%')) "
                + "AND (IFNULL(:phonenumber, '') = '' OR u.phonenumber LIKE CONCAT('%', :phonenumber, '%')) "
                + "AND (IFNULL(:deptName, '') = '' OR d.dept_name LIKE CONCAT('%', :deptName, '%')) "
                + "AND (IFNULL(:roleName, '') = '' OR EXISTS (SELECT 1 FROM sys_user_role ur2 JOIN sys_role r2 ON r2.id = ur2.role_id "
                + " WHERE ur2.user_id = u.id AND r2.role_name LIKE CONCAT('%', :roleName, '%'))) "
                + "AND (IFNULL(:allocStatus, '') = '' OR :allocStatus = 'all' "
                + " OR (:allocStatus = 'allocated' AND a.alloc_status = '1') "
                + " OR (:allocStatus = 'cancelled' AND a.alloc_status = '2') "
                + " OR (:allocStatus = 'unallocated' AND (a.id IS NULL OR a.alloc_status NOT IN ('1', '2')))) "
                + "ORDER BY u.id";
        saveDataService(prefix + "_user_list", config.getConfigName() + "-用户分配列表", userListSql,
                buildReqParams(resourceId, "Long", "nickName", "String", "userName", "String", "phonenumber", "String",
                        "deptName", "String", "roleName", "String", "allocStatus", "String"),
                "资源分配工作台-用户列表（含分配状态与组合查询）", null);

        // 4) 加入分配（已取消的恢复为已分配；不存在则新增）
        String joinSql = "UPDATE `" + mainAlloc + "` SET alloc_status = '1', alloc_time = NOW(), cancel_time = NULL, update_time = NOW() "
                + "WHERE resource_id = :resourceId AND user_id = :userId AND alloc_status = '2' AND del_flag = '0';"
                + "INSERT INTO `" + mainAlloc + "` (id, resource_table, resource_id, user_id, dept_id, unit_id, alloc_status, alloc_time, create_time, del_flag) "
                + "SELECT UUID_SHORT(), '" + mainTable + "', :resourceId, u.id, u.dept_id, u.unit_id, '1', NOW(), NOW(), '0' "
                + "FROM sys_user u WHERE u.id = :userId "
                + "AND NOT EXISTS (SELECT 1 FROM `" + mainAlloc + "` a WHERE a.user_id = :userId AND a.resource_id = :resourceId AND a.del_flag = '0')";
        saveDataService(prefix + "_join", config.getConfigName() + "-加入分配", joinSql,
                buildReqParams(resourceId, "Long", "userId", "Long"), "资源分配工作台-加入分配", null);

        // 5) 取消分配
        String cancelSql = "UPDATE `" + mainAlloc + "` SET alloc_status = '2', cancel_time = NOW(), update_time = NOW() "
                + "WHERE resource_id = :resourceId AND user_id = :userId AND alloc_status = '1' AND del_flag = '0'";
        saveDataService(prefix + "_cancel", config.getConfigName() + "-取消分配", cancelSql,
                buildReqParams(resourceId, "Long", "userId", "Long"), "资源分配工作台-取消分配", null);
    }

    /**
     * 创建「我的资源列表」数据接口
     */
    private void createMyListDataService(SysLcResourceAllocConfig config, SysLcModelTable mainModel) {
        String prefix = SERVICE_PREFIX + config.getId();
        String mainAlloc = config.getMainAllocTable();
        String mainTable = mainModel.getTableName();

        StringBuilder select = new StringBuilder();
        select.append("SELECT a.id AS allocId, a.resource_id AS resourceId, a.alloc_time AS allocTime, ");
        select.append("a.alloc_status AS allocStatus, ");
        for (String column : listBusinessColumns(mainAlloc)) {
            select.append("a.`").append(column).append("` AS `").append(column).append("`, ");
        }
        select.append(resolveInfoFieldSql(mainModel)).append(" ");
        select.append("FROM `").append(mainAlloc).append("` a ");
        select.append("INNER JOIN `").append(mainTable).append("` k ON k.id = a.resource_id AND k.del_flag = '0' ");
        select.append("WHERE a.user_id = :userId AND a.alloc_status = '1' AND a.del_flag = '0' ");
        select.append("ORDER BY a.alloc_time DESC");

        saveDataService(prefix + "_my_list", config.getConfigName() + "-我的资源列表", select.toString(),
                buildReqParams("userId", "Long"), "我的资源列表：当前用户已分配的资源（含分配表业务字段）", null);
    }

    /**
     * 查询分配表中的业务字段（排除基础字段与系统字段）
     */
    private List<String> listBusinessColumns(String tableName) {
        try {
            List<String> columns = jdbcTemplate.queryForList(
                    "SELECT column_name FROM information_schema.columns WHERE table_schema = (SELECT database()) "
                            + "AND table_name = ? ORDER BY ordinal_position",
                    String.class, tableName);
            List<String> result = new ArrayList<>();
            for (String column : columns) {
                if (column != null && !RESERVED_COLUMNS.contains(column.toLowerCase())) {
                    result.add(column);
                }
            }
            return result;
        } catch (Exception e) {
            log.warn("[ResourceAlloc] 查询分配表业务字段失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 保存（或更新）数据接口
     */
    private void saveDataService(String code, String name, String sql, String reqParamsJson, String requirementDesc,
            Long pageId) {
        SysLcDataService exist = dataServiceService.selectSysLcDataServiceByCode(code);
        if (exist != null) {
            exist.setName(name);
            exist.setCustomSql(sql);
            exist.setReqParamsJson(reqParamsJson);
            exist.setRequirementDesc(requirementDesc);
            dataServiceService.updateSysLcDataService(exist);
            log.info("[ResourceAlloc] 数据接口已更新: {}", code);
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
        service.setPageId(pageId);
        dataServiceService.insertSysLcDataService(service);
        log.info("[ResourceAlloc] 数据接口已创建: {}", code);
    }

    /**
     * 保存（或更新）页面资源记录
     */
    private Long savePageSource(String pageCode, String pageName, String vueSource, SysLcModelTable mainModel,
            Long pageFunctionType, String pageType, String description, String terminalType) {
        SysLcPageSource exist = pageSourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType, mainModel.getId());
        SysLcPageSource target;
        Long pageId;
        if (exist != null) {
            exist.setPageName(pageName);
            exist.setVueSource(vueSource);
            exist.setPageFunctionType(pageFunctionType);
            exist.setPageType(pageType);
            exist.setPageDescription(description);
            exist.setUpdateBy(SecurityUtils.getUsername());
            exist.setUpdateTime(DateUtils.getNowDate());
            pageSourceMapper.update(exist);
            target = exist;
            pageId = exist.getId();
        } else {
            SysLcPageSource source = new SysLcPageSource();
            source.setPageCode(pageCode);
            source.setPageName(pageName);
            source.setVueSource(vueSource);
            source.setStatus("0");
            source.setModelId(mainModel.getId());
            source.setTerminalType(terminalType);
            // 不设置 page_category：与平台通用工作台生成器保持一致。
            // 页面已绑定模型，动态路由段取模型表名；页面的 page_category 必须与
            // 路由注册表(sys_lc_page_registry)一致，否则工作门户的工作台入口解析不到路由。
            source.setPageFunctionType(pageFunctionType);
            source.setPageType(pageType);
            source.setPageDescription(description);
            source.setCreateBy(SecurityUtils.getUsername());
            source.setCreateTime(DateUtils.getNowDate());
            dynamicPageService.saveSource(source);
            target = source;
            pageId = source.getId();
        }
        syncMenu(target, mainModel, pageCode, terminalType);
        return pageId;
    }

    /**
     * 编译发布页面：把页面源码交给构建服务产出远程模块，并写入路由注册表。
     * <p>工作门户/工作台中的「工作台入口」按钮依赖注册路由（sys_lc_page_registry），
     * 未发布的页面拿不到路由，入口按钮不会渲染，因此生成后必须发布。</p>
     *
     * @param mainModel 主模块
     * @param pageCode  页面编码
     */
    private void publishPage(SysLcModelTable mainModel, String pageCode, String terminalType) throws Exception {
        boolean mobile = TERMINAL_MOBILE.equals(terminalType);
        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setModelId(mainModel.getId());
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(pageCode, terminalType, mainModel.getId()));
        publishDTO.setRoutePath((mobile ? "/mobile" : "") + "/dynamic/" + mainModel.getTableName() + "/" + pageCode);
        publishDTO.setTerminalType(terminalType);
        dynamicPageService.publishVersion(publishDTO);
        log.info("[ResourceAlloc] 页面已编译发布: {}", publishDTO.getRoutePath());
    }

    /**
     * 同步生成（或更新）页面菜单
     * <p>
     * 复用平台的菜单自动创建逻辑：按模型所属分类递归创建目录菜单，并把页面菜单挂到该目录下，
     * 菜单路径为 /dynamic/{模型表名}/{pageCode}，权限标识为 lowcode:page:{modelId}:{pageCode}。
     * 平台规则会跳过表单页与数据详情类页面（data_detail），这两类页面不生成菜单。
     *
     * @param source    页面资源记录
     * @param mainModel 主模块
     * @param pageCode  页面编码
     */
    private void syncMenu(SysLcPageSource source, SysLcModelTable mainModel, String pageCode, String terminalType) {
        if (source == null || !TERMINAL_PC.equals(terminalType)) {
            // 平台规则：仅电脑端页面自动创建菜单
            return;
        }
        String routePath = "/dynamic/" + mainModel.getTableName() + "/" + pageCode;
        try {
            dynamicPageService.autoCreateMenu(source, routePath, null);
            log.info("[ResourceAlloc] 页面菜单已同步: {} -> {}", source.getPageName(), routePath);
        } catch (Exception e) {
            log.warn("[ResourceAlloc] 页面菜单同步失败: {}", e.getMessage());
        }
    }

    /**
     * 把页面源码写入前端工程（dynamicPageGuard 会优先命中本地文件）
     */
    private void writeVueFile(String categorySegment, String pageCode, String vueSource, String terminalType) {
        File dir = resolveDynamicPageDir(categorySegment, terminalType);
        File file = new File(dir, pageCode + ".vue");
        try {
            Files.write(file.toPath(), vueSource.getBytes(StandardCharsets.UTF_8));
            log.info("[ResourceAlloc] 前端页面文件已写入: {}", file.getAbsolutePath());
        } catch (IOException e) {
            throw new ServiceException("写入前端页面文件失败: " + e.getMessage());
        }
    }

    /**
     * 解析前端动态页面目录：电脑版写 views/pc/dynamic，手机版写 views/mobile/dynamic
     */
    private File resolveDynamicPageDir(String categorySegment, String terminalType) {
        boolean mobile = TERMINAL_MOBILE.equals(terminalType);
        String configuredRoot = SuiteFileHelper.getFrontendRootPath(jdbcTemplate);
        File root = new File(configuredRoot);
        if (!root.exists()) {
            File fallback = new File(System.getProperty("user.dir"),
                    "huidiandian-ui/src/views/" + (mobile ? "mobile" : "pc"));
            log.warn("[ResourceAlloc] 前端根路径 {} 不存在，回退到 {}", configuredRoot, fallback.getAbsolutePath());
            root = fallback;
        } else if (mobile) {
            // 系统配置指向 .../views/pc，手机版需替换为同级 views/mobile
            File mobileRoot = root.getParentFile() == null ? null : new File(root.getParentFile(), "mobile");
            if (mobileRoot != null) {
                root = mobileRoot;
            }
        }
        File dir = new File(root, "dynamic" + File.separator + categorySegment);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new ServiceException("创建前端页面目录失败: " + dir.getAbsolutePath());
        }
        return dir;
    }

    /**
     * 主模块列表展示字段（用于顶部通栏与我的资源卡片）
     */
    private String resolveInfoFieldSql(SysLcModelTable mainModel) {
        List<Map<String, String>> fields = resolveInfoFields(mainModel, resolveSimpleFields(mainModel));
        StringBuilder sb = new StringBuilder();
        for (Map<String, String> field : fields) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append("k.`").append(field.get("name")).append("` AS `").append(field.get("name")).append("`");
        }
        if (sb.length() == 0) {
            sb.append("k.id AS id, k.title AS title");
        }
        return sb.toString();
    }

    /**
     * 主模块顶部展示字段名清单：第一位为标题字段，其后为简易内容字段
     */
    private List<Map<String, String>> resolveInfoFields(SysLcModelTable mainModel) {
        return resolveInfoFields(mainModel, resolveSimpleFields(mainModel));
    }

    /**
     * 主模块顶部展示字段名清单（标题字段 + 简易内容字段，按字段名去重）
     */
    private List<Map<String, String>> resolveInfoFields(SysLcModelTable mainModel,
            List<Map<String, String>> simpleFields) {
        List<Map<String, String>> fields = new ArrayList<>();
        Map<String, String> title = resolveTitleField(mainModel);
        if (title != null) {
            fields.add(title);
        }
        for (Map<String, String> item : resolveSelectFields(mainModel)) {
            if (!containsField(fields, item.get("name"))) {
                fields.add(item);
            }
        }
        for (Map<String, String> item : simpleFields) {
            if (!containsField(fields, item.get("name"))) {
                fields.add(item);
            }
        }
        return fields;
    }

    /**
     * 解析标题字段：优先物理名为 title 的字段，其次第一个列表展示字段
     */
    private Map<String, String> resolveTitleField(SysLcModelTable mainModel) {
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(mainModel.getId());
        if (columns == null || columns.isEmpty()) {
            return null;
        }
        SysLcModelColumn hit = null;
        for (SysLcModelColumn column : columns) {
            if ("title".equalsIgnoreCase(column.getColumnName())) {
                hit = column;
                break;
            }
        }
        if (hit == null) {
            for (SysLcModelColumn column : columns) {
                if (Integer.valueOf(1).equals(column.getIsList()) && StringUtils.isNotEmpty(column.getColumnName())) {
                    hit = column;
                    break;
                }
            }
        }
        return hit == null ? null : toFieldItem(hit);
    }

    /**
     * 主模块「简易内容」字段清单（最多 5 个），供工作台顶部第二行展示名称与内容
     */
    private List<Map<String, String>> resolveSimpleFields(SysLcModelTable mainModel) {
        List<Map<String, String>> fields = new ArrayList<>();
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(mainModel.getId());
        if (columns == null) {
            return fields;
        }
        // 标题字段由顶部第一行展示；选择类字段由顶部右侧展示，第二行均不再重复
        Map<String, String> title = resolveTitleField(mainModel);
        String titleName = title == null ? null : title.get("name");
        List<Map<String, String>> selectFields = resolveSelectFields(mainModel);
        for (SysLcModelColumn column : columns) {
            if (fields.size() >= SIMPLE_FIELD_LIMIT) {
                break;
            }
            if (StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            if (column.getColumnName().equals(titleName) || containsField(selectFields, column.getColumnName())) {
                continue;
            }
            String component = column.getComponentType() == null ? ""
                    : column.getComponentType().trim().toLowerCase();
            if (!SIMPLE_COMPONENTS.contains(component)) {
                continue;
            }
            if (RESERVED_COLUMNS.contains(column.getColumnName().toLowerCase())) {
                continue;
            }
            fields.add(toFieldItem(column));
        }
        return fields;
    }

    /**
     * 主模块「选择类」字段清单（最多 2 个），供工作台顶部右侧展示名称与内容
     */
    private List<Map<String, String>> resolveSelectFields(SysLcModelTable mainModel) {
        List<Map<String, String>> fields = new ArrayList<>();
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(mainModel.getId());
        if (columns == null) {
            return fields;
        }
        Map<String, String> title = resolveTitleField(mainModel);
        String titleName = title == null ? null : title.get("name");
        for (SysLcModelColumn column : columns) {
            if (fields.size() >= SELECT_FIELD_LIMIT) {
                break;
            }
            if (StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            if (column.getColumnName().equals(titleName)) {
                continue;
            }
            String component = column.getComponentType() == null ? ""
                    : column.getComponentType().trim().toLowerCase();
            if (!SELECT_COMPONENTS.contains(component)) {
                continue;
            }
            if (RESERVED_COLUMNS.contains(column.getColumnName().toLowerCase())) {
                continue;
            }
            fields.add(toFieldItem(column));
        }
        return fields;
    }

    /**
     * 判断字段清单中是否已包含指定字段名
     */
    private boolean containsField(List<Map<String, String>> fields, String columnName) {
        for (Map<String, String> field : fields) {
            if (field.get("name").equals(columnName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 字段元数据转展示项
     */
    private Map<String, String> toFieldItem(SysLcModelColumn column) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("name", column.getColumnName());
        item.put("label", StringUtils.isNotEmpty(column.getColumnComment())
                ? column.getColumnComment() : column.getColumnName());
        item.put("componentType", column.getComponentType() == null ? "" : column.getComponentType());
        return item;
    }

    /**
     * 模型「富内容」字段清单（多行文本、富文本、附件、音频、视频），供使用工作台主体区展示内容
     */
    private List<Map<String, String>> resolveRichFields(SysLcModelTable model) {
        List<Map<String, String>> fields = new ArrayList<>();
        if (model == null) {
            return fields;
        }
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(model.getId());
        if (columns == null) {
            return fields;
        }
        for (SysLcModelColumn column : columns) {
            if (StringUtils.isEmpty(column.getColumnName())) {
                continue;
            }
            String component = column.getComponentType() == null ? ""
                    : column.getComponentType().trim().toLowerCase();
            if (!RICH_COMPONENTS.contains(component)) {
                continue;
            }
            if (RESERVED_COLUMNS.contains(column.getColumnName().toLowerCase())) {
                continue;
            }
            fields.add(toFieldItem(column));
        }
        return fields;
    }

    /**
     * 生成「资源使用概况」页面（页面代码 + 数据接口）
     * <p>
     * 若配置中已选择详情页面，则更新该页面的源码与数据接口；否则新建页面记录。
     */
    public Long generateUsageOverviewPage(SysLcResourceAllocConfig config, String vueSource) throws Exception {
        return generateUsageOverviewPage(config, vueSource, TERMINAL_PC);
    }

    /**
     * 生成「资源使用概况」页面（页面代码 + 数据接口），支持电脑版 / 手机版
     * <p>
     * 电脑版：若配置中已选择详情页面，则更新该页面的源码与数据接口；否则新建页面记录。
     * 手机版：始终单独建页面记录（配置中保存的是电脑版页面 id）。
     */
    public Long generateUsageOverviewPage(SysLcResourceAllocConfig config, String vueSource, String terminalType)
            throws Exception {
        String resolvedTerminal = TERMINAL_MOBILE.equals(terminalType) ? TERMINAL_MOBILE : TERMINAL_PC;
        boolean mobile = TERMINAL_MOBILE.equals(resolvedTerminal);
        if (vueSource == null || vueSource.trim().isEmpty()) {
            throw new ServiceException("页面源码为空，无法生成");
        }
        SysLcModelTable mainModel = requireModel(config.getMainModelId(), "资源模块");
        SysLcModelTable subModel = config.getSubModelId() == null ? null
                : modelTableMapper.selectById(config.getSubModelId());
        createUsageDataServices(config, mainModel, subModel);

        Long targetId = mobile ? null : config.getDetailPageId();
        Long pageId;
        String pageCode;
        if (targetId != null && pageSourceMapper.selectById(targetId) != null) {
            SysLcPageSource exist = pageSourceMapper.selectById(targetId);
            pageCode = exist.getPageCode();
            exist.setVueSource(vueSource);
            exist.setPageFunctionType(PAGE_FUNC_DATA_DETAIL);
            exist.setPageType("dynamic");
            exist.setPageDescription("资源使用概况页面：关联查询资源主模块、子模块与两张分配表，展示使用过程与结果数据");
            exist.setUpdateBy(SecurityUtils.getUsername());
            exist.setUpdateTime(DateUtils.getNowDate());
            pageSourceMapper.update(exist);
            pageId = exist.getId();
            syncMenu(exist, mainModel, pageCode, resolvedTerminal);
        } else {
            pageCode = "zyfp_sygk_" + config.getId();
            pageId = savePageSource(pageCode, config.getConfigName() + "使用概况" + (mobile ? "（手机版）" : ""),
                    vueSource, mainModel, PAGE_FUNC_DATA_DETAIL, "dynamic",
                    "资源使用概况页面：关联查询资源主模块、子模块与两张分配表，展示使用过程与结果数据", resolvedTerminal);
        }
        writeVueFile(mainModel.getTableName(), pageCode, vueSource, resolvedTerminal);
        publishPage(mainModel, pageCode, resolvedTerminal);
        log.info("[ResourceAlloc] 资源使用概况页面生成完成: pageCode={}, terminal={}, pageId={}", pageCode,
                resolvedTerminal, pageId);
        return pageId;
    }

    /**
     * 生成「资源使用工作台」页面（页面代码 + 数据接口）
     */
    public Long generateUsageWorkbenchPage(SysLcResourceAllocConfig config, String vueSource) throws Exception {
        return generateUsageWorkbenchPage(config, vueSource, TERMINAL_PC);
    }

    /**
     * 生成「资源使用工作台」页面（页面代码 + 数据接口），支持电脑版 / 手机版
     */
    public Long generateUsageWorkbenchPage(SysLcResourceAllocConfig config, String vueSource, String terminalType)
            throws Exception {
        String resolvedTerminal = TERMINAL_MOBILE.equals(terminalType) ? TERMINAL_MOBILE : TERMINAL_PC;
        boolean mobile = TERMINAL_MOBILE.equals(resolvedTerminal);
        if (vueSource == null || vueSource.trim().isEmpty()) {
            throw new ServiceException("页面源码为空，无法生成");
        }
        SysLcModelTable mainModel = requireModel(config.getMainModelId(), "资源模块");
        SysLcModelTable subModel = config.getSubModelId() == null ? null
                : modelTableMapper.selectById(config.getSubModelId());
        createUsageDataServices(config, mainModel, subModel);

        Long targetId = mobile ? null : config.getUsageWorkbenchPageId();
        Long pageId;
        String pageCode;
        if (targetId != null && pageSourceMapper.selectById(targetId) != null) {
            SysLcPageSource exist = pageSourceMapper.selectById(targetId);
            pageCode = exist.getPageCode();
            exist.setVueSource(vueSource);
            exist.setPageFunctionType(PAGE_FUNC_WORKBENCH);
            exist.setPageType("dynamic");
            exist.setPageDescription("资源使用工作台页面：顶部通栏 + 左右两栏，进入时初始化子模块分配记录，每30秒回写使用时长与进度");
            exist.setUpdateBy(SecurityUtils.getUsername());
            exist.setUpdateTime(DateUtils.getNowDate());
            pageSourceMapper.update(exist);
            pageId = exist.getId();
            syncMenu(exist, mainModel, pageCode, resolvedTerminal);
        } else {
            pageCode = "zyfp_sygzt_" + config.getId();
            pageId = savePageSource(pageCode, config.getConfigName() + "使用工作台" + (mobile ? "（手机版）" : ""),
                    vueSource, mainModel, PAGE_FUNC_WORKBENCH, "dynamic",
                    "资源使用工作台页面：顶部通栏 + 左右两栏，进入时初始化子模块分配记录，每30秒回写使用时长与进度", resolvedTerminal);
        }
        writeVueFile(mainModel.getTableName(), pageCode, vueSource, resolvedTerminal);
        publishPage(mainModel, pageCode, resolvedTerminal);
        log.info("[ResourceAlloc] 资源使用工作台页面生成完成: pageCode={}, terminal={}, pageId={}", pageCode,
                resolvedTerminal, pageId);
        return pageId;
    }

    /**
     * 创建资源使用类页面所需的公共数据接口（概况页与工作台页共用）
     */
    private void createUsageDataServices(SysLcResourceAllocConfig config, SysLcModelTable mainModel,
            SysLcModelTable subModel) {
        String prefix = SERVICE_PREFIX + config.getId();
        String mainAlloc = config.getMainAllocTable();
        String mainTable = mainModel.getTableName();
        String subAlloc = config.getSubAllocTable();
        String subTable = subModel == null ? null : subModel.getTableName();
        String relateField = subTable == null ? null : resolveRelateField(mainModel, subTable);

        // 分配表业务字段（按中文注释语义解析）
        Map<String, String> mainBiz = resolveBizFieldMap(mainAlloc);
        Map<String, String> subBiz = resolveBizFieldMap(subAlloc);

        // 1) 主模块信息 + 主模块分配信息（当前用户）
        StringBuilder mainSql = new StringBuilder();
        mainSql.append("SELECT ").append(resolveInfoFieldSql(mainModel)).append(", ");
        mainSql.append("a.id AS allocId, a.alloc_status AS allocStatus, a.alloc_time AS allocTime, a.cancel_time AS cancelTime, ");
        mainSql.append("a.use_duration AS useDuration, a.use_start_time AS useStartTime, a.use_last_time AS useLastTime");
        mainSql.append(bizSelect("a", mainBiz));
        mainSql.append(" FROM `").append(mainAlloc).append("` a ");
        mainSql.append("INNER JOIN `").append(mainTable).append("` k ON k.id = a.resource_id AND k.del_flag = '0' ");
        mainSql.append("WHERE a.user_id = :userId AND a.resource_id = :resourceId AND a.del_flag = '0'");
        saveDataService(prefix + "_main_alloc_info", config.getConfigName() + "-主模块分配信息", mainSql.toString(),
                buildReqParams("userId", "Long", "resourceId", "Long"), "资源使用-主模块信息与主模块分配信息", null);

        if (subTable != null && relateField != null) {
            // 子模块标题、简易内容字段与富内容字段（按子模型字段元数据动态拼装）
            Map<String, String> subTitle = resolveTitleField(subModel);
            List<Map<String, String>> subSimple = resolveSimpleFields(subModel);
            List<Map<String, String>> subRich = resolveRichFields(subModel);

            // 2) 子模块列表 + 子模块分配信息
            StringBuilder subSql = new StringBuilder();
            subSql.append("SELECT z.id AS subId, ");
            subSql.append("z.`").append(subTitle == null ? "id" : subTitle.get("name"))
                    .append("` AS subTitle");
            for (Map<String, String> field : subSimple) {
                subSql.append(", z.`").append(field.get("name")).append("` AS `").append(field.get("name")).append("`");
            }
            for (Map<String, String> field : subRich) {
                subSql.append(", z.`").append(field.get("name")).append("` AS `").append(field.get("name")).append("`");
            }
            subSql.append(", sa.id AS subAllocId, sa.alloc_status AS subAllocStatus, sa.alloc_time AS subAllocTime, ");
            subSql.append("sa.use_duration AS useDuration, sa.use_start_time AS useStartTime, ");
            subSql.append("sa.use_last_time AS useLastTime, sa.session_start_time AS sessionStartTime, ");
            subSql.append("sa.session_end_time AS sessionEndTime");
            subSql.append(bizSelect("sa", subBiz));
            subSql.append(" FROM `").append(subTable).append("` z ");
            subSql.append("INNER JOIN sys_lc_data_relation r ON r.relate_table = '").append(subTable)
                    .append("' AND r.relate_id = z.id ");
            subSql.append("LEFT JOIN `").append(subAlloc).append("` sa ON sa.sub_id = z.id AND sa.user_id = :userId ")
                    .append("AND sa.resource_id = :resourceId AND sa.del_flag = '0' ");
            subSql.append("WHERE r.main_table = '").append(mainTable).append("' AND r.field_name = '").append(relateField)
                    .append("' AND r.main_id = :resourceId AND z.del_flag = '0' ");
            subSql.append("ORDER BY r.sort_order, z.id");
            saveDataService(prefix + "_sub_alloc_list", config.getConfigName() + "-子模块分配列表", subSql.toString(),
                    buildReqParams("userId", "Long", "resourceId", "Long"),
                    "资源使用-子模块列表与子模块分配信息", null);

            // 3) 使用情况统计（已完成/未完成子模块数与累计时长）
            String statusField = subBiz.get("status");
            StringBuilder statSql = new StringBuilder();
            statSql.append("SELECT COUNT(z.id) AS totalCount, ");
            statSql.append("IFNULL(SUM(CASE WHEN sa.id IS NULL THEN 0 ELSE 1 END), 0) AS allocatedCount, ");
            if (statusField != null) {
                statSql.append("IFNULL(SUM(CASE WHEN sa.`").append(statusField)
                        .append("` = '1' THEN 1 ELSE 0 END), 0) AS finishedCount, ");
                statSql.append("IFNULL(SUM(CASE WHEN sa.id IS NULL OR IFNULL(sa.`").append(statusField)
                        .append("`, '') <> '1' THEN 1 ELSE 0 END), 0) AS unfinishedCount, ");
            } else {
                statSql.append("0 AS finishedCount, COUNT(z.id) AS unfinishedCount, ");
            }
            String durationField = subBiz.get("duration");
            statSql.append("IFNULL(SUM(").append(durationField == null ? "0" : "sa.`" + durationField + "`")
                    .append("), 0) AS totalDuration ");
            statSql.append("FROM `").append(subTable).append("` z ");
            statSql.append("INNER JOIN sys_lc_data_relation r ON r.relate_table = '").append(subTable)
                    .append("' AND r.relate_id = z.id ");
            statSql.append("LEFT JOIN `").append(subAlloc).append("` sa ON sa.sub_id = z.id AND sa.user_id = :userId ")
                    .append("AND sa.resource_id = :resourceId AND sa.del_flag = '0' ");
            statSql.append("WHERE r.main_table = '").append(mainTable).append("' AND r.field_name = '").append(relateField)
                    .append("' AND r.main_id = :resourceId AND z.del_flag = '0'");
            saveDataService(prefix + "_usage_stat", config.getConfigName() + "-使用情况统计", statSql.toString(),
                    buildReqParams("userId", "Long", "resourceId", "Long"),
                    "资源使用-子模块完成情况统计", null);

            // 4) 初始化子模块分配记录（不存在才写入）
            StringBuilder initSql = new StringBuilder();
            initSql.append("INSERT INTO `").append(subAlloc)
                    .append("` (id, resource_table, resource_id, sub_table, sub_id, user_id, dept_id, unit_id, alloc_status, alloc_time, create_time, del_flag) ");
            initSql.append("SELECT UUID_SHORT(), '").append(mainTable).append("', :resourceId, '").append(subTable)
                    .append("', z.id, u.id, u.dept_id, u.unit_id, '1', NOW(), NOW(), '0' ");
            initSql.append("FROM `").append(subTable).append("` z ");
            initSql.append("INNER JOIN sys_lc_data_relation r ON r.relate_table = '").append(subTable)
                    .append("' AND r.relate_id = z.id ");
            initSql.append("INNER JOIN sys_user u ON u.id = :userId ");
            initSql.append("WHERE r.main_table = '").append(mainTable).append("' AND r.field_name = '").append(relateField)
                    .append("' AND r.main_id = :resourceId AND z.del_flag = '0' ");
            initSql.append("AND NOT EXISTS (SELECT 1 FROM `").append(subAlloc)
                    .append("` sa WHERE sa.sub_id = z.id AND sa.user_id = :userId AND sa.resource_id = :resourceId AND sa.del_flag = '0')");
            saveDataService(prefix + "_init_sub_alloc", config.getConfigName() + "-初始化子模块分配", initSql.toString(),
                    buildReqParams("userId", "Long", "resourceId", "Long"),
                    "资源使用-进入工作台时初始化子模块分配记录（不重复写入）", null);

            // 5) 回写使用时长与进度（子模块分配 + 主模块分配汇总）
            StringBuilder updSql = new StringBuilder();
            updSql.append("UPDATE `").append(subAlloc).append("` SET ");
            if (durationField != null) {
                updSql.append("`").append(durationField).append("` = :duration, ");
            }
            String progressField = subBiz.get("progress");
            if (progressField != null) {
                updSql.append("`").append(progressField).append("` = :progress, ");
            }
            String startField = subBiz.get("start");
            if (startField != null) {
                updSql.append("`").append(startField).append("` = IFNULL(`").append(startField).append("`, NOW()), ");
            }
            String lastField = subBiz.get("last");
            if (lastField != null) {
                updSql.append("`").append(lastField).append("` = NOW(), ");
            }
            // 分配表基础字段：使用时长、开始使用时间、最后使用时间、本次开始/结束时间
            updSql.append("`use_duration` = :duration, ");
            updSql.append("`use_start_time` = IFNULL(`use_start_time`, NOW()), ");
            updSql.append("`use_last_time` = NOW(), ");
            updSql.append("`session_start_time` = IFNULL(`session_start_time`, NOW()), ");
            updSql.append("`session_end_time` = NOW(), ");
            updSql.append("update_time = NOW() WHERE id = :subAllocId AND del_flag = '0';");
            updSql.append("UPDATE `").append(mainAlloc).append("` a SET ");
            String mainDuration = mainBiz.get("duration");
            if (mainDuration != null) {
                updSql.append("a.`").append(mainDuration).append("` = (SELECT IFNULL(SUM(sa2.`")
                        .append(durationField == null ? "id" : durationField)
                        .append("`), 0) FROM `").append(subAlloc)
                        .append("` sa2 WHERE sa2.resource_id = a.resource_id AND sa2.user_id = a.user_id AND sa2.del_flag = '0'), ");
            }
            String mainProgress = mainBiz.get("progress");
            if (mainProgress != null && statusField != null) {
                updSql.append("a.`").append(mainProgress).append("` = (SELECT IFNULL(ROUND(SUM(CASE WHEN sa3.`")
                        .append(statusField).append("` = '1' THEN 1 ELSE 0 END) * 100.0 / NULLIF(COUNT(sa3.id), 0), 2), 0) FROM `")
                        .append(subAlloc).append("` sa3 WHERE sa3.resource_id = a.resource_id AND sa3.user_id = a.user_id AND sa3.del_flag = '0'), ");
            }
            String mainLast = mainBiz.get("last");
            if (mainLast != null) {
                updSql.append("a.`").append(mainLast).append("` = NOW(), ");
            }
            // 主模块分配表基础字段：使用时长取子模块汇总，开始使用时间为首次、最后使用时间为当前
            updSql.append("a.`use_duration` = (SELECT IFNULL(SUM(sa4.`use_duration`), 0) FROM `").append(subAlloc)
                    .append("` sa4 WHERE sa4.resource_id = a.resource_id AND sa4.user_id = a.user_id AND sa4.del_flag = '0'), ");
            updSql.append("a.`use_start_time` = IFNULL(a.`use_start_time`, NOW()), ");
            updSql.append("a.`use_last_time` = NOW(), ");
            updSql.append("a.update_time = NOW() WHERE a.resource_id = :resourceId AND a.user_id = :userId AND a.del_flag = '0'");
            saveDataService(prefix + "_update_progress", config.getConfigName() + "-更新使用时长与进度", updSql.toString(),
                    buildReqParams("subAllocId", "Long", "userId", "Long", "resourceId", "Long", "duration", "Integer",
                            "progress", "BigDecimal"),
                    "资源使用-回写子模块使用时长与进度，并汇总回主模块分配表", null);
        }
    }

    /**
     * 组装分配表业务字段的 SELECT 片段
     */
    private String bizSelect(String alias, Map<String, String> bizFields) {
        if (bizFields.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String column : new LinkedHashSet<>(bizFields.values())) {
            sb.append(", ").append(alias).append(".`").append(column).append("` AS `").append(column).append("`");
        }
        return sb.toString();
    }

    /**
     * 按中文注释语义解析分配表业务字段：duration/progress/status/start/last
     */
    private Map<String, String> resolveBizFieldMap(String tableName) {
        Map<String, String> result = new LinkedHashMap<>();
        if (tableName == null || tableName.trim().isEmpty()) {
            return result;
        }
        List<Map<String, Object>> rows;
        try {
            rows = jdbcTemplate.queryForList(
                    "SELECT column_name AS colName, column_comment AS colLabel FROM information_schema.columns "
                            + "WHERE table_schema = (SELECT database()) AND table_name = ? ORDER BY ordinal_position",
                    tableName);
        } catch (Exception e) {
            log.warn("[ResourceAlloc] 解析分配表业务字段失败: {}", e.getMessage());
            return result;
        }
        for (Map<String, Object> row : rows) {
            String name = row.get("colName") == null ? null : String.valueOf(row.get("colName"));
            String label = row.get("colLabel") == null ? "" : String.valueOf(row.get("colLabel"));
            if (name == null || RESERVED_COLUMNS.contains(name.toLowerCase())) {
                continue;
            }
            if (!result.containsKey("duration") && label.contains("时长")) {
                result.put("duration", name);
            } else if (!result.containsKey("progress") && label.contains("进度")) {
                result.put("progress", name);
            } else if (!result.containsKey("status") && (label.contains("完成状态") || label.contains("结业状态"))) {
                result.put("status", name);
            } else if (!result.containsKey("start") && label.contains("开始")) {
                result.put("start", name);
            } else if (!result.containsKey("last") && (label.contains("最后") || label.contains("结束"))) {
                result.put("last", name);
            }
        }
        return result;
    }

    /**
     * 解析主模块中指向子模块的关联字段名（相关字段，存于 sys_lc_data_relation.field_name）
     */
    private String resolveRelateField(SysLcModelTable mainModel, String subTableName) {
        List<SysLcModelColumn> columns = modelColumnMapper.selectByTableId(mainModel.getId());
        if (columns == null) {
            return null;
        }
        for (SysLcModelColumn column : columns) {
            if (column.getRelate() == null) {
                continue;
            }
            String relate = column.getRelate().replace(" ", "");
            for (String part : relate.split(",")) {
                if (part.equalsIgnoreCase(subTableName)) {
                    return column.getColumnName();
                }
            }
        }
        return null;
    }

    private SysLcModelTable requireModel(Long modelId, String label) {
        if (modelId == null) {
            throw new ServiceException("请先选择" + label);
        }
        SysLcModelTable model = modelTableMapper.selectById(modelId);
        if (model == null) {
            throw new ServiceException(label + "不存在，请重新选择");
        }
        return model;
    }

    private String buildWorkbenchPageCode(Long configId) {
        return "zyfp_gzt_" + configId;
    }

    private String buildMyListPageCode(Long configId) {
        return "zyfp_my_" + configId;
    }

    private String buildWorkbenchPageName(SysLcResourceAllocConfig config, SysLcModelTable mainModel) {
        if (config.getConfigName() != null && !config.getConfigName().trim().isEmpty()) {
            return config.getConfigName().trim();
        }
        return mainModel.getModuleName() + "分配工作台";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
