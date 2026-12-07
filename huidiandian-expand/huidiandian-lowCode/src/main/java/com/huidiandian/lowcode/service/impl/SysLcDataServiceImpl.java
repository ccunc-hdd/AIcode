package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.util.LcQueryOpSupport;

import com.alibaba.fastjson2.JSON;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.core.text.Convert;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataRelation;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.mapper.SysLcDataMapper;
import com.huidiandian.lowcode.mapper.SysLcDataRelationMapper;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.framework.aspectj.DataScopeAspect;
import com.huidiandian.common.utils.file.FileTypeUtils;
import com.huidiandian.lowcode.service.ISysLcModelDataScopeService;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.domain.SysCategoryTree;

import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import cn.idev.excel.FastExcel;
import cn.idev.excel.context.AnalysisContext;
import cn.idev.excel.event.AnalysisEventListener;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import java.net.URLEncoder;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.huidiandian.lowcode.listener.ISysLcDataListener;
import com.huidiandian.lowcode.helper.RichTextImageTransferHelper;
import com.huidiandian.lowcode.helper.VisitorRegisterUserSyncHelper;
import jakarta.annotation.PostConstruct;

/**
 * 低代码动态数据表服务实现类
 */
@Service
public class SysLcDataServiceImpl implements ISysLcDataService {

    private static final Logger log = LoggerFactory.getLogger(SysLcDataServiceImpl.class);

    @Autowired(required = false)
    private List<ISysLcDataListener> listeners;

    @Autowired(required = false)
    private VisitorRegisterUserSyncHelper visitorRegisterUserSyncHelper;

    @Autowired
    private SysLcDataRelationMapper sysLcDataRelationMapper;

    private final Map<String, List<ISysLcDataListener>> listenerMap = new ConcurrentHashMap<>();

    /** 流程控制字段白名单配置键：按系统在参数配置中独立维护，逗号分隔；仅提交这些字段时走轻量更新通道（上架/下架/调整上架时间） */
    private static final String FLOW_CONTROL_FIELDS_CONFIG_KEY = "sys.lowcode.flowControlFields";

    @PostConstruct
    public void initListeners() {
        if (listeners != null) {
            for (ISysLcDataListener listener : listeners) {
                String tableName = listener.getTargetTableName();
                if (StringUtils.isNotEmpty(tableName)) {
                    listenerMap.computeIfAbsent(tableName.trim().toLowerCase(), k -> new ArrayList<>()).add(listener);
                }
            }
            log.info("已成功加载并初始化低代码动态数据生命周期监听器，共计 {} 个", listeners.size());
        }
    }

    private void triggerBeforeInsert(String tableName, Map<String, Object> data) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onBeforeInsert(data);
            }
        }
    }

    private void triggerAfterInsert(String tableName, Long id, Map<String, Object> data) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onAfterInsert(id, data);
            }
        }
    }

    private void triggerBeforeUpdate(String tableName, Long id, Map<String, Object> data) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onBeforeUpdate(id, data);
            }
        }
    }

    private void triggerAfterUpdate(String tableName, Long id, Map<String, Object> data) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onAfterUpdate(id, data);
            }
        }
    }

    private void triggerBeforeDelete(String tableName, List<Long> ids) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onBeforeDelete(ids);
            }
        }
    }

    private void triggerAfterDelete(String tableName, List<Long> ids) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onAfterDelete(ids);
            }
        }
    }

    private void triggerAfterQueryList(String tableName, List<Map<String, Object>> dataList) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onAfterQueryList(dataList);
            }
        }
    }

    private void triggerAfterQueryById(String tableName, Map<String, Object> data) {
        List<ISysLcDataListener> tableListeners = listenerMap.get(tableName.trim().toLowerCase());
        if (tableListeners != null) {
            for (ISysLcDataListener listener : tableListeners) {
                listener.onAfterQueryById(data);
            }
        }
    }

    @Autowired
    private SysLcDataMapper sysLcDataMapper;

    @Autowired
    private ISysFileService sysFileService;

    @Autowired
    private ISysLcModelDataScopeService sysLcModelDataScopeService;

    @Autowired
    private ISysLcModelRoleService sysLcModelRoleService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Autowired
    private ISysCategoryTreeService categoryTreeService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private RichTextImageTransferHelper richTextImageTransferHelper;

    /**
     * 获取安全的物理表名，如果不存在则报错防注入
     */
    @Override
    public String getTableName(Long modelId) {
        SysLcModelTable table = sysLcModelService.getModelTableById(modelId);
        if (table == null) {
            throw new ServiceException("模型不存在，ID: " + modelId);
        }
        return table.getTableName();
    }

    /**
     * 获取指定页面类型的所有合法字段
     */
    private List<SysLcModelColumn> getColumnsByPageType(Long modelId, String pageType) {
        List<SysLcModelColumn> validColumns = sysLcModelService.selectModelColumnList(modelId);
        if (StringUtils.isNotEmpty(pageType)) {
            return validColumns.stream().filter(col -> {
                if ("insert".equals(pageType)) {
                    return Integer.valueOf(1).equals(col.getIsInsert());
                } else if ("edit".equals(pageType)) {
                    return Integer.valueOf(1).equals(col.getIsEdit());
                } else if ("detail".equals(pageType)) {
                    return Integer.valueOf(1).equals(col.getIsDetail());
                } else if ("list".equals(pageType)) {
                    return Integer.valueOf(1).equals(col.getIsList());
                }
                return true;
            }).collect(Collectors.toList());
        }
        return validColumns;
    }

    /**
     * 列表查询条件字段：返回表的所有字段。
     */
    private List<SysLcModelColumn> getListQueryFilterColumns(Long modelId) {
        return sysLcModelService.selectModelColumnList(modelId);
    }

    /**
     * 补充特殊列表展示形式所需的展示字段。
     * 时间轴/日历/甘特图依赖 display_time_field（日历/甘特图可另配 display_end_time_field 按时间段展示），
     * 画廊/图文依赖 display_image_field，这些字段未勾选"列表显示"(isList) 时不会出现在 SELECT 列中，
     * 导致前端拿不到渲染数据。仅从本表合法字段集合中补充，防止 SQL 注入。
     */
    private List<SysLcModelColumn> mergeDisplayFields(List<SysLcModelColumn> listColumns,
            List<SysLcModelColumn> allColumns, SysLcModelTable table) {
        Set<String> displayFields = new HashSet<>();
        if (StringUtils.isNotEmpty(table.getDisplayTimeField())) {
            displayFields.add(table.getDisplayTimeField());
        }
        if (StringUtils.isNotEmpty(table.getDisplayEndTimeField())) {
            displayFields.add(table.getDisplayEndTimeField());
        }
        if (StringUtils.isNotEmpty(table.getDisplayImageField())) {
            displayFields.add(table.getDisplayImageField());
        }
        if (displayFields.isEmpty()) {
            return listColumns;
        }
        Set<String> existingNames = listColumns.stream().map(SysLcModelColumn::getColumnName)
                .collect(Collectors.toSet());
        List<SysLcModelColumn> result = new ArrayList<>(listColumns);
        for (SysLcModelColumn col : allColumns) {
            if (displayFields.contains(col.getColumnName()) && !existingNames.contains(col.getColumnName())) {
                result.add(col);
            }
        }
        return result;
    }

    /**
     * 过滤出安全合法的字段键值对，防止 SQL 注入或传入未知字段报错
     */
    private Map<String, Object> filterValidColumns(Long modelId, Map<String, Object> data, String pageType) {
        List<SysLcModelColumn> validColumns = getColumnsByPageType(modelId, pageType);
        Map<String, Object> safeData = new HashMap<>();

        for (SysLcModelColumn column : validColumns) {
            String columnName = column.getColumnName();
            if (data.containsKey(columnName)) {
                Object value = data.get(columnName);

                // 处理文件或图片组件可能传回的对象或对象列表格式
                String compType = column.getComponentType();
                if (LowCodeConstants.UPLOAD_COMPONENTS.contains(compType)) {

                    if (value instanceof List) {
                        List<?> valList = (List<?>) value;
                        value = valList.stream().map(item -> {
                            if (item instanceof Map) {
                                Map<?, ?> m = (Map<?, ?>) item;
                                return String.valueOf(m.get("id") != null ? m.get("id") : m.get("value"));
                            }
                            return String.valueOf(item);
                        }).filter(s -> !"null".equals(s)).collect(Collectors.joining(","));
                    } else if (value instanceof Map) {
                        Map<?, ?> valMap = (Map<?, ?>) value;
                        Object idValue = valMap.get("id") != null ? valMap.get("id") : valMap.get("value");
                        if (idValue != null) {
                            value = idValue;
                        }
                    }
                }
                safeData.put(columnName, value);
            }

            if ("list".equals(pageType)) {
                String compType = column.getComponentType();
                if (LowCodeConstants.DATE_FORMAT_COMPONENTS.contains(compType) && data.containsKey(columnName)) {

                    Object val = data.get(columnName);
                    if (val != null && val.toString().contains(",")) {
                        String[] parts = val.toString().split(",", -1);
                        if (parts.length >= 2) {
                            if (StringUtils.isNotEmpty(parts[0])) {
                                safeData.put(columnName + "_start", parts[0]);
                            }
                            if (StringUtils.isNotEmpty(parts[1])) {
                                safeData.put(columnName + "_end", parts[1]);
                            }
                        }
                        // 移除原包含逗号的值，避免被当作精确匹配条件查询
                        safeData.remove(columnName);
                    }
                }
            }
        }
        return safeData;
    }

    /**
     * 使用已加载的字段列表过滤数据（避免重复查询缓存）
     */
    private Map<String, Object> filterValidColumnsByList(List<SysLcModelColumn> validColumns,
            Map<String, Object> data) {
        Map<String, Object> safeData = new HashMap<>();

        for (SysLcModelColumn column : validColumns) {
            String columnName = column.getColumnName();
            if (data.containsKey(columnName)) {
                Object value = data.get(columnName);

                String compType = column.getComponentType();
                if (LowCodeConstants.UPLOAD_COMPONENTS.contains(compType)) {
                    if (value instanceof List) {
                        List<?> valList = (List<?>) value;
                        value = valList.stream().map(item -> {
                            if (item instanceof Map) {
                                Map<?, ?> m = (Map<?, ?>) item;
                                return String.valueOf(m.get("id") != null ? m.get("id") : m.get("value"));
                            }
                            return String.valueOf(item);
                        }).filter(s -> !"null".equals(s)).collect(Collectors.joining(","));
                    } else if (value instanceof Map) {
                        Map<?, ?> valMap = (Map<?, ?>) value;
                        Object idValue = valMap.get("id") != null ? valMap.get("id") : valMap.get("value");
                        if (idValue != null) {
                            value = idValue;
                        }
                    }
                }
                safeData.put(columnName, value);
            }

            // 日期区间字段特殊处理（列表查询时拆分范围）
            String compType = column.getComponentType();
            if (LowCodeConstants.DATE_FORMAT_COMPONENTS.contains(compType) && data.containsKey(columnName)) {
                Object val = data.get(columnName);
                if (val != null && val.toString().contains(",")) {
                    String[] parts = val.toString().split(",", -1);
                    if (parts.length >= 2) {
                        if (StringUtils.isNotEmpty(parts[0])) {
                            safeData.put(columnName + "_start", parts[0]);
                        }
                        if (StringUtils.isNotEmpty(parts[1])) {
                            safeData.put(columnName + "_end", parts[1]);
                        }
                    }
                    safeData.remove(columnName);
                }
            }

            // 透传比较运算符后缀参数：col_ne / col_gt / col_gte / col_lt / col_lte / col_start / col_end
            LcQueryOpSupport.putCompareOpParams(columnName, data, safeData);
        }
        return safeData;
    }

    /**
     * 对入库字段进行类型安全清洗：将 Map 或复杂对象集合自动转换为 JSON 字符串，防止 MyBatis 缺少 TypeHandler 报错
     */
    private void sanitizeSafeDataForSql(Map<String, Object> safeData) {
        if (safeData == null || safeData.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : safeData.entrySet()) {
            Object v = entry.getValue();
            if (v instanceof Map || (v instanceof Collection && !((Collection<?>) v).isEmpty()
                    && ((Collection<?>) v).iterator().next() instanceof Map)) {
                entry.setValue(JSON.toJSONString(v));
            }
        }
    }

    @Override
    public TableDataInfo selectList(String tableName, Map<String, Object> queryParams) {
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "list");

        String dataScopeSql = buildDataScopeSql(modelId);
        if (StringUtils.isNotEmpty(dataScopeSql)) {
            queryParams.put("dataScopeSql", dataScopeSql);
        }

        // 列表展示列与查询条件列分开：SELECT 用 isList，WHERE 用本表全部字段（不限 isQuery）
        List<SysLcModelColumn> listColumns = getColumnsByPageType(modelId, "list");
        List<SysLcModelColumn> filterColumns = getListQueryFilterColumns(modelId);
        // 特殊展示形式（时间轴/日历/甘特图的时间字段、画廊/图文的图片字段）即使未勾选"列表显示"也需返回
        listColumns = mergeDisplayFields(listColumns, filterColumns, table);

        Map<String, Object> safeParams = filterValidColumnsByList(filterColumns, queryParams);

        // 排除框架自带的分页参数
        for (String field : LowCodeConstants.PAGE_FIELDS) {
            safeParams.remove(field);
        }

        // 透传 ids 参数
        Object idsVal = queryParams.get("ids");
        if (StringUtils.isNotEmpty(idsVal != null ? idsVal.toString() : null)) {
            safeParams.put("ids", idsVal);
        }
        // 透传中间表关联查询参数
        Object relateMainTable = queryParams.get("relateMainTable");
        Object relateMainId = queryParams.get("relateMainId");
        Object relateFieldName = queryParams.get("relateFieldName");
        if (relateMainTable != null && relateMainId != null && relateFieldName != null) {
            safeParams.put("relateMainTable", relateMainTable.toString());
            safeParams.put("relateMainId", relateMainId);
            safeParams.put("relateFieldName", relateFieldName.toString());
        }
        if (queryParams.containsKey("dataScopeSql")) {
            safeParams.put("dataScopeSql", queryParams.get("dataScopeSql"));
        }
        // 如果开启了工作流，透传审批权限标识
        if ("1".equals(table.getIsWorkflowEnabled()) && queryParams.containsKey("audit_status")) {
            safeParams.put("audit_status", queryParams.get("audit_status"));
        }

        // 处理分类树查询参数，获取下级所有 ID
        handleCascaderParams(tableName, filterColumns, safeParams);

        // 构建辅助 Map (模糊查询、区间查询)
        Map<String, Boolean> isFuzzyMap = filterColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type == null || !LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(type);
                        }));

        Map<String, Boolean> isRangeMap = filterColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type != null && type.contains("-range");
                        }));

        // 获取总数
        long total = sysLcDataMapper.selectCount(table.getTableName(), safeParams, isFuzzyMap, isRangeMap);
        if (total == 0) {
            return new TableDataInfo(Collections.emptyList(), 0);
        }

        List<String> columnNames = listColumns.stream().map(SysLcModelColumn::getColumnName)
                .collect(Collectors.toList());
        if (!"system".equals(table.getTableCategory())) {
            for (String field : LowCodeConstants.SYSTEM_FIELDS) {
                if (!columnNames.contains(field)) {
                    columnNames.add(field);
                }
            }
        } else {
            columnNames.add("id");
        }

        // 物理分页参数准备：构造独立的查询 Map，避免污染 selectCount 的过滤条件
        int pageNum = Convert.toInt(queryParams.get("pageNum"), 1);
        int pageSize = Convert.toInt(queryParams.get("pageSize"), 10);
        Map<String, Object> pageParams = new HashMap<>(safeParams);
        pageParams.put("offset", (pageNum - 1) * pageSize);
        pageParams.put("limit", pageSize);

        // 数据库物理分页查询
        List<Map<String, Object>> pagedList = sysLcDataMapper.selectList(table.getTableName(), columnNames, pageParams,
                isFuzzyMap, isRangeMap);

        if (pagedList != null && !pagedList.isEmpty()) {
            Map<String, Map<Long, String>> preloadedRelations = preloadRelationsForList(table.getTableName(), pagedList,
                    listColumns);
            for (Map<String, Object> map : pagedList) {
                processFileFields(modelId, map, listColumns, preloadedRelations);
                formatDataForFrontend(modelId, map, listColumns, preloadedRelations);
            }
            triggerAfterQueryList(tableName, pagedList);
        }

        TableDataInfo rspData = new TableDataInfo();
        rspData.setMsg("查询成功");
        rspData.setRows(pagedList);
        rspData.setTotal(total);
        return rspData;
    }

    @Override
    public long selectCount(String tableName, Map<String, Object> queryParams) {
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "list");
        String dataScopeSql = buildDataScopeSql(modelId);
        if (StringUtils.isNotEmpty(dataScopeSql)) {
            queryParams.put("dataScopeSql", dataScopeSql);
        }
        List<SysLcModelColumn> filterColumns = getListQueryFilterColumns(modelId);
        Map<String, Object> safeParams = filterValidColumnsByList(filterColumns, queryParams);
        for (String field : LowCodeConstants.PAGE_FIELDS) {
            safeParams.remove(field);
        }
        if (queryParams.containsKey("dataScopeSql")) {
            safeParams.put("dataScopeSql", queryParams.get("dataScopeSql"));
        }

        handleCascaderParams(tableName, filterColumns, safeParams);
        Map<String, Boolean> isFuzzyMap = filterColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type == null || !LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(type);
                        }));
        Map<String, Boolean> isRangeMap = filterColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type != null && type.contains("-range");
                        }));
        return sysLcDataMapper.selectCount(table.getTableName(), safeParams, isFuzzyMap, isRangeMap);
    }

    @Override
    public Map<String, Object> selectById(String tableName, Long id) {
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "view");

        checkDataScope(modelId, id);

        List<SysLcModelColumn> validColumns = getColumnsByPageType(modelId, "detail");
        List<String> columnNames = validColumns.stream().map(SysLcModelColumn::getColumnName)
                .collect(Collectors.toList());
        // 如果是业务模块，确保包含所有系统保留字段
        if (!"system".equals(table.getTableCategory())) {
            for (String field : LowCodeConstants.SYSTEM_FIELDS) {
                if (!columnNames.contains(field)) {
                    columnNames.add(field);
                }
            }
        }
        Map<String, Object> result = sysLcDataMapper.selectById(table.getTableName(), id, null);
        if (result != null) {
            processFileFields(modelId, result, validColumns);
            formatDataForFrontend(modelId, result, validColumns);
            triggerAfterQueryById(tableName, result);
        }
        return result;
    }

    @Override
    public Map<String, Object> selectOne(String tableName, Map<String, Object> queryParams) {
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "view");

        String dataScopeSql = buildDataScopeSql(modelId);
        if (StringUtils.isNotEmpty(dataScopeSql)) {
            queryParams.put("dataScopeSql", dataScopeSql);
        }

        // 1. 获取所有字段定义，用于过滤和格式化安全查询参数，确保防 SQL 注入
        List<SysLcModelColumn> allColumns = getColumnsByPageType(modelId, null);
        Map<String, Object> safeParams = filterValidColumnsByList(allColumns, queryParams);

        // 排除框架自带的分页参数
        for (String field : LowCodeConstants.PAGE_FIELDS) {
            safeParams.remove(field);
        }

        if (queryParams.containsKey("dataScopeSql")) {
            safeParams.put("dataScopeSql", queryParams.get("dataScopeSql"));
        }

        // 处理 cascader 类型字段查询参数
        handleCascaderParams(tableName, allColumns, safeParams);

        // 构建辅助 Map (模糊查询、区间查询)
        Map<String, Boolean> isFuzzyMap = allColumns.stream()
                .filter(c -> StringUtils.isNotEmpty(c.getColumnName()))
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type == null || !LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(type);
                        }, (k1, k2) -> k1));

        Map<String, Boolean> isRangeMap = allColumns.stream()
                .filter(c -> StringUtils.isNotEmpty(c.getColumnName()))
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type != null && type.contains("-range");
                        }, (k1, k2) -> k1));

        // 2. 获取详情字段定义，作为 SELECT 字段
        List<SysLcModelColumn> detailColumns = getColumnsByPageType(modelId, "detail");
        List<String> columnNames = detailColumns.stream()
                .map(SysLcModelColumn::getColumnName)
                .filter(StringUtils::isNotEmpty)
                .collect(Collectors.toList());

        if (!"system".equals(table.getTableCategory())) {
            for (String field : LowCodeConstants.SYSTEM_FIELDS) {
                if (!columnNames.contains(field)) {
                    columnNames.add(field);
                }
            }
        } else {
            if (!columnNames.contains("id")) {
                columnNames.add("id");
            }
        }

        // 限制只查一条
        Map<String, Object> pageParams = new HashMap<>(safeParams);
        pageParams.put("offset", 0);
        pageParams.put("limit", 1);

        List<Map<String, Object>> resultList = sysLcDataMapper.selectList(table.getTableName(), columnNames, pageParams,
                isFuzzyMap, isRangeMap);

        if (resultList != null && !resultList.isEmpty()) {
            Map<String, Object> result = resultList.get(0);
            processFileFields(modelId, result, detailColumns);
            formatDataForFrontend(modelId, result, detailColumns);
            triggerAfterQueryById(tableName, result);
            return result;
        }

        return null;
    }

    private void processFileFields(Long modelId, Map<String, Object> data, List<SysLcModelColumn> columns) {
        processFileFields(modelId, data, columns, null);
    }

    private void processFileFields(Long modelId, Map<String, Object> data, List<SysLcModelColumn> columns, Map<String, Map<Long, String>> preloadedRelations) {
        if (data == null || columns == null)
            return;

        String tableName = getTableName(modelId);
        Long mainId = Convert.toLong(data.get("id"));

        for (SysLcModelColumn col : columns) {
            String componentType = col.getComponentType();
            if (LowCodeConstants.UPLOAD_COMPONENTS.contains(componentType)) {
                String key = col.getColumnName();
                String idsStr = null;

                // 1. 优先从预加载的缓存中获取
                if (preloadedRelations != null && preloadedRelations.containsKey(key) && mainId != null) {
                    idsStr = preloadedRelations.get(key).get(mainId);
                }

                // 2. 其次查询中间表
                if (idsStr == null && mainId != null) {
                    try {
                        List<SysLcDataRelation> relations = 
                            sysLcDataRelationMapper.selectRelations(tableName, mainId, key);
                        if (relations != null && !relations.isEmpty()) {
                            idsStr = relations.stream()
                                    .map(rel -> String.valueOf(rel.getRelateId()))
                                    .collect(Collectors.joining(","));
                        }
                    } catch (Exception e) {
                        log.error("查询文件关联关系异常, 表名: {}, 主键: {}, 字段: {}", tableName, mainId, key, e);
                    }
                }

                // 3. 双轨兜底兼容逻辑：如果中间表没有，读取主表物理列的值（兼容历史数据）
                if (idsStr == null) {
                    Object val = data.get(key);
                    if (val != null) {
                        idsStr = val.toString();
                    }
                }

                if (StringUtils.isEmpty(idsStr)) {
                    continue;
                }

                String[] ids = idsStr.split(",");
                List<Map<String, Object>> fileList = new java.util.ArrayList<>();

                for (String idStr : ids) {
                    if (StringUtils.isEmpty(idStr.trim()) || !StringUtils.isNumeric(idStr.trim())) {
                        continue;
                    }
                    try {
                        Long fileId = Long.parseLong(idStr.trim());
                        SysFileEntity file = sysFileService.selectById(fileId);
                        if (file != null) {
                            Map<String, Object> fileObj = new HashMap<>();
                            fileObj.put("value", fileId);
                            fileObj.put("id", fileId);
                            fileObj.put("name", file.getOriginalName());
                            fileObj.put("state", "uploaded");
                            String previewType = FileTypeUtils.getPreviewType(file.getFileExt());
                            String previewUrl = "/lowCode/preview/viewer?id=" + fileId + "&type=" + previewType
                                    + "&name="
                                    + file.getOriginalName();
                            fileObj.put("url", previewUrl);
                            fileList.add(fileObj);
                        }
                    } catch (Exception e) {
                        log.debug("解析附件信息异常, id: {}", idStr, e);
                    }
                }

                if (!fileList.isEmpty()) {
                    data.put(key, fileList);
                } else {
                    data.put(key, null);
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long insertData(String tableName, Map<String, Object> data) {
        if (data == null) {
            throw new ServiceException("提交数据不能为空");
        }
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "add");

        // 修正：添加数据仅获取勾选了 isInsert 的字段
        List<SysLcModelColumn> columns = getColumnsByPageType(modelId, "insert");

        // 提前提取反向关联绑定信息（LcRelateFormList 一对一添加子表记录时传入）
        String reverseMainTable = (String) data.remove("_relateMainTable");
        Object reverseMainIdObj = data.remove("_relateMainId");
        String reverseFieldName = (String) data.remove("_relateFieldName");
        Long reverseMainId = null;
        if (reverseMainIdObj instanceof Number) {
            reverseMainId = ((Number) reverseMainIdObj).longValue();
        } else if (reverseMainIdObj instanceof String && StringUtils.isNotEmpty((String) reverseMainIdObj)) {
            reverseMainId = Long.valueOf((String) reverseMainIdObj);
        }

        // 触发新增前置监听器
        triggerBeforeInsert(tableName, data);

        // 0. 处理相关字段的部分填写对象 (自动新增关联子记录)
        processRelatedFieldObjects(modelId, data, columns);

        // 1. 数据转换（去空格、日期格式化等）
        Map<String, Object> transformedData = transformData(modelId, data, columns);

        // 2. 过滤有效字段
        Map<String, Object> safeData = filterValidColumns(modelId, transformedData, "insert");

        // 3. 全空校验
        if (safeData.isEmpty()) {
            throw new ServiceException("提交的有效数据字段不能为空");
        }

        // 4. 数据校验（必填、唯一性、正则、范围等）
        validateData(modelId, null, safeData, columns);

        // 保存关系所需的数据备份
        Map<String, Object> relationsData = new HashMap<>(transformedData);

        // 清理安全数据中关联字段和文件上传字段的内容，使其在主表中存为null
        for (SysLcModelColumn col : columns) {
            if (isRelationOrUploadComponent(col.getComponentType())) {
                safeData.put(col.getColumnName(), null);
            }
        }

        // 自动注入系统预置字段
        try {
            LoginUser loginUser = SecurityUtils.getLoginUser();
            safeData.putIfAbsent("user_id", loginUser.getId());
            safeData.putIfAbsent("unit_id", loginUser.getUnitId());
            safeData.putIfAbsent("dept_id", loginUser.getDeptId());
        } catch (Exception e) {
            log.debug("未登录或获取当前用户信息失败", e);
        }
        safeData.put("create_time", DateUtils.getTime());
        safeData.putIfAbsent("del_flag", "0");
        safeData.putIfAbsent("audit_status", "0");

        Long generatedId = IdUtils.getSnowflakeId();
        safeData.put("id", generatedId);

        sanitizeSafeDataForSql(safeData);
        int rows = sysLcDataMapper.insertData(table.getTableName(), safeData);

        if (rows > 0) {
            // 保存关联关系到中间关系表中
            saveRelatedRelations(table.getTableName(), generatedId, relationsData, columns);

            // 反向关联绑定：当子表记录通过 LcRelateFormList 添加时，自动建立与主表的关系
            if (reverseMainId != null && StringUtils.isNotEmpty(reverseMainTable) 
                    && StringUtils.isNotEmpty(reverseFieldName)) {
                bindRelations(reverseMainTable, reverseMainId, reverseFieldName, tableName,
                        Collections.singletonList(generatedId));
            }

            String recordId = String.valueOf(generatedId);
            sysFileService.autoBindAttachments(modelId, recordId, data);

            // 触发新增后置监听器
            triggerAfterInsert(tableName, generatedId, safeData);
        }

        return generatedId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateData(String tableName, Long id, Map<String, Object> data) {
        if (data == null) {
            throw new ServiceException("提交数据不能为空");
        }
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "edit");

        checkDataScope(modelId, id);

        // 修正：修改数据仅获取勾选了 isEdit 的字段
        List<SysLcModelColumn> columns = getColumnsByPageType(modelId, "edit");

        // 上架/下架等流程控制字段的局部更新：仅提交白名单字段时走轻量通道（白名单读自当前系统的参数配置），
        // 审核中/已通过的数据也允许调整上下架状态，且不触发全量业务校验与关联/附件重建
        Set<String> flowControlFields = getFlowControlFields();
        if (isFlowControlFieldsOnly(data, flowControlFields)) {
            return updateFlowControlData(modelId, table.getTableName(), id, data, columns, flowControlFields);
        }

        // 触发修改前置监听器
        triggerBeforeUpdate(tableName, id, data);

        // 0. 处理相关字段的部分填写对象 (自动新增关联子记录)
        processRelatedFieldObjects(modelId, data, columns);

        // 1. 数据转换
        Map<String, Object> transformedData = transformData(modelId, data, columns);

        // 2. 过滤有效字段
        Map<String, Object> safeData = filterValidColumns(modelId, transformedData, "edit");

        // 如果传了 id 就剔除，防止被 UPDATE 修改
        safeData.remove("id");
        safeData.put("update_time", DateUtils.getTime());
        // 显式支持更新审核状态
        if (data.containsKey("audit_status")) {
            safeData.put("audit_status", data.get("audit_status"));
        }

        // 3. 数据校验（包括唯一性排除自身）
        validateData(modelId, id, safeData, columns);

        // 4. 校验审核状态：审核中(1)或审核通过(2)的数据不可修改（除非本次操作仅是为了修改审核状态）
        Map<String, Object> oldData = sysLcDataMapper.selectById(table.getTableName(), id, null);
        if (oldData == null) {
            throw new ServiceException("操作失败，数据不存在");
        }

        // 如果本次修改包含业务字段（不仅是 audit_status 和 update_time），则校验原始状态
        boolean isStatusOnly = safeData.size() == 2 && safeData.containsKey("audit_status")
                && safeData.containsKey("update_time");
        if (!isStatusOnly) {
            Object status = oldData.get("audit_status");
            if ("1".equals(status) || "2".equals(status)) {
                throw new ServiceException("当前数据审核中或已通过，不可修改业务内容");
            }
        }

        // 保存关系所需的数据备份
        Map<String, Object> relationsData = new HashMap<>(transformedData);

        // 清理安全数据中关联字段和文件上传字段的内容，使其在主表中被更新为null
        for (SysLcModelColumn col : columns) {
            if (isRelationOrUploadComponent(col.getComponentType())) {
                safeData.put(col.getColumnName(), null);
            }
        }

        sanitizeSafeDataForSql(safeData);
        int rows = sysLcDataMapper.updateData(table.getTableName(), id, safeData);

        // 自动扫描并绑定附件
        if (rows > 0) {
            // 保存关联关系到中间关系表中
            saveRelatedRelations(table.getTableName(), id, relationsData, columns);

            sysFileService.autoBindAttachments(modelId, String.valueOf(id), transformedData);

            // 触发修改后置监听器
            triggerAfterUpdate(tableName, id, safeData);

            // 自定义注册：业务表变更回写 sys_user
            if (visitorRegisterUserSyncHelper != null) {
                visitorRegisterUserSyncHelper.afterBizTableUpdate(table.getTableName(), id, safeData);
            }
        }

        return rows;
    }

    /**
     * 获取当前系统的流程控制字段白名单（读参数配置 sys.lowcode.flowControlFields，逗号分隔，按系统子库独立隔离）；
     * 未配置时返回空集，不启用轻量更新通道
     */
    private Set<String> getFlowControlFields() {
        String configValue = configService.selectConfigByKey(FLOW_CONTROL_FIELDS_CONFIG_KEY);
        if (StringUtils.isEmpty(configValue)) {
            return Collections.emptySet();
        }
        return Arrays.stream(configValue.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotEmpty)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    /**
     * 判断是否为流程控制字段的局部更新（除 id/update_time/audit_status 外仅包含白名单字段，且至少含一个流程字段）；
     * 白名单为空（当前系统未配置参数）时不启用轻量通道
     */
    private boolean isFlowControlFieldsOnly(Map<String, Object> data, Set<String> flowControlFields) {
        if (flowControlFields.isEmpty()) {
            return false;
        }
        boolean hasFlowField = false;
        for (String key : data.keySet()) {
            if ("id".equals(key) || "update_time".equals(key) || "audit_status".equals(key)) {
                continue;
            }
            if (!flowControlFields.contains(key)) {
                return false;
            }
            hasFlowField = true;
        }
        return hasFlowField;
    }

    /**
     * 流程控制字段局部更新：仅更新配置白名单字段（及显式 audit_status），
     * 跳过必填/唯一性校验、审核状态拦截、关联关系重建与附件绑定，避免清空未提交的业务字段
     */
    private int updateFlowControlData(Long modelId, String tableName, Long id, Map<String, Object> data,
            List<SysLcModelColumn> columns, Set<String> flowControlFields) {
        Map<String, Object> transformedData = transformData(modelId, data, columns);

        Map<String, Object> safeData = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
        for (SysLcModelColumn col : columns) {
            String columnName = col.getColumnName();
            if (flowControlFields.contains(columnName) && data.containsKey(columnName)) {
                safeData.put(columnName, transformedData.get(columnName));
            }
        }
        if (safeData.isEmpty()) {
            throw new ServiceException("提交数据不包含可更新的上架/下架字段");
        }
        // 显式支持同步更新审核状态（与主更新逻辑保持一致）
        if (data.containsKey("audit_status")) {
            safeData.put("audit_status", data.get("audit_status"));
        }
        safeData.put("update_time", DateUtils.getTime());

        sanitizeSafeDataForSql(safeData);
        triggerBeforeUpdate(tableName, id, data);
        int rows = sysLcDataMapper.updateData(tableName, id, safeData);
        if (rows > 0) {
            triggerAfterUpdate(tableName, id, safeData);
        }
        return rows;
    }

    /**
     * 处理相关字段的部分填写对象 (自动新增关联子记录并替换为新生成的ID)
     */
    @SuppressWarnings("unchecked")
    private void processRelatedFieldObjects(Long modelId, Map<String, Object> data, List<SysLcModelColumn> columns) {
        for (SysLcModelColumn col : columns) {
            String componentType = col.getComponentType();
            if ("input-relate".equals(componentType)) {
                String relateTable = col.getRelate();
                String columnName = col.getColumnName();
                Object val = data.get(columnName);
                if (val != null && StringUtils.isNotEmpty(relateTable)) {
                    if (val instanceof List) {
                        List<?> list = (List<?>) val;
                        List<Object> newList = new java.util.ArrayList<>();
                        for (Object item : list) {
                            if (item instanceof Map) {
                                Map<String, Object> mapItem = (Map<String, Object>) item;
                                Object mapId = mapItem.get("id");
                                if (mapId == null || StringUtils.isEmpty(mapId.toString())) {
                                    try {
                                        // 无 ID: 自动新增。注意这里插入使用的是关联表的 modelCode (由 relateTable 代表)
                                        Long newId = insertData(relateTable, mapItem);
                                        newList.add(newId);
                                    } catch (Exception e) {
                                        log.error("自动创建相关字段子记录失败，表名: {}, 数据: {}", relateTable, mapItem, e);
                                        throw new ServiceException(
                                                "关联数据 [" + col.getColumnComment() + "] 录入失败：" + e.getMessage());
                                    }
                                } else {
                                    // 有 ID: 仅提取 ID 用于主表属性绑定，不再执行子表原有数据的自动更新
                                    try {
                                        newList.add(Long.valueOf(mapId.toString()));
                                    } catch (Exception e) {
                                        newList.add(mapId);
                                    }
                                }
                            } else {
                                newList.add(item);
                            }
                        }
                        data.put(columnName, newList);
                    } else if (val instanceof Map) {
                        Map<String, Object> mapItem = (Map<String, Object>) val;
                        Object mapId = mapItem.get("id");
                        if (mapId == null || StringUtils.isEmpty(mapId.toString())) {
                            try {
                                Long newId = insertData(relateTable, mapItem);
                                data.put(columnName, newId);
                            } catch (Exception e) {
                                log.error("自动创建相关字段单记录失败，表名: {}, 数据: {}", relateTable, mapItem, e);
                                throw new ServiceException(
                                        "关联数据 [" + col.getColumnComment() + "] 录入失败：" + e.getMessage());
                            }
                        } else {
                            // 有 ID: 仅提取 ID 绑定，不执行更新
                            data.put(columnName, mapId);
                        }
                    }
                }
            }
        }
    }

    /**
     * 数据转换逻辑封装
     */
    private Map<String, Object> transformData(Long modelId, Map<String, Object> data, List<SysLcModelColumn> columns) {
        Map<String, Object> transformed = new HashMap<>(data);

        for (SysLcModelColumn col : columns) {
            String name = col.getColumnName();
            Object val = transformed.get(name);
            if (val == null)
                continue;

            // 1. 去空格
            if (val instanceof String) {
                val = ((String) val).trim();
                transformed.put(name, val);
            }

            // 2. 日期格式转换
            if (LowCodeConstants.DATE_FORMAT_COMPONENTS.contains(col.getComponentType())) {
                if (val instanceof String && StringUtils.isNotEmpty((String) val)) {
                    String format = col.getDateFormat();
                    Date dateVal = null;
                    if (StringUtils.isNotEmpty(format)) {
                        String javaFormat = format.replace("YYYY", "yyyy").replace("DD", "dd");
                        try {
                            dateVal = DateUtils.dateTime(javaFormat, (String) val);
                        } catch (Exception e) {
                            dateVal = DateUtils.parseDate(val);
                        }
                    } else {
                        dateVal = DateUtils.parseDate(val);
                    }
                    if (dateVal != null) {
                        val = dateVal;
                        transformed.put(name, val);
                    }
                }
            }

            // 3. 复杂集合/对象转为字符串或 JSON (如 cascader, checkbox-group, map 路线对象, 自定义对象等)
            if (val instanceof Map) {
                val = JSON.toJSONString(val);
                transformed.put(name, val);
            } else if (val instanceof List) {
                List<?> list = (List<?>) val;
                if (!list.isEmpty() && list.get(0) instanceof Map) {
                    val = JSON.toJSONString(list);
                } else {
                    val = list.stream()
                            .map(Object::toString)
                            .collect(Collectors.joining(","));
                }
                transformed.put(name, val);
            }

            // 4. 为空字符串的远程数据字段设置为 null (避免 SQL 插入报错)
            if (LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(col.getComponentType())) {
                if (val instanceof String && StringUtils.isEmpty((String) val)) {
                    val = null;
                    transformed.put(name, val);
                }
            }

            // 5. 富文本外链图片转存到本地，下载失败时保留原外链
            if ("editor".equals(col.getComponentType()) && val instanceof String) {
                String transferredHtml = richTextImageTransferHelper.transfer((String) val);
                if (!transferredHtml.equals(val)) {
                    val = transferredHtml;
                    transformed.put(name, val);
                }
            }
        }
        return transformed;
    }

    /**
     * 数据校验逻辑封装
     */
    private void validateData(Long modelId, Long currentId, Map<String, Object> safeData,
            List<SysLcModelColumn> columns) {
        String tableName = getTableName(modelId);

        for (SysLcModelColumn col : columns) {
            String name = col.getColumnName();
            Object val = safeData.get(name);
            String label = col.getColumnComment();
            String compType = col.getComponentType();

            // 1. 必填校验 (针对 safeData 中存在的键，如果必须存在则需额外逻辑)
            if (Integer.valueOf(1).equals(col.getIsRequired())) {
                if (val == null || StringUtils.isEmpty(val.toString())) {
                    throw new ServiceException("字段 [" + label + "] 不能为空");
                }
            }

            if (val == null || StringUtils.isEmpty(val.toString()))
                continue;

            // 2. 唯一性校验
            if (Integer.valueOf(1).equals(col.getIsUnique())) {
                String dataScopeSql = (currentId != null) ? " AND id != " + currentId : "";
                Integer count = sysLcDataMapper.checkDataScopeCount(tableName, null,
                        " AND `" + name + "` = '" + val + "'" + dataScopeSql);
                if (count != null && count > 0) {
                    throw new ServiceException("字段 [" + label + "] 的值 [" + val + "] 已存在");
                }
            }

            // 3. 长度校验与正则校验 (针对文本组件: input, textarea)
            if ("input".equals(compType) || "textarea".equals(compType)) {
                String strVal = val.toString();
                if (col.getMinLength() != null && strVal.length() < col.getMinLength()) {
                    throw new ServiceException("字段 [" + label + "] 长度不能小于 " + col.getMinLength());
                }
                if (col.getMaxLength() != null && strVal.length() > col.getMaxLength()) {
                    throw new ServiceException("字段 [" + label + "] 长度不能大于 " + col.getMaxLength());
                }
                if (StringUtils.isNotEmpty(col.getMatchRegExp()) && !strVal.matches(col.getMatchRegExp())) {
                    throw new ServiceException("字段 [" + label + "] 格式不正确");
                }
            }

            // 4. 数值范围校验 (针对数值组件)
            if ("input-number".equals(compType) || "slider".equals(compType) || "rate".equals(compType)) {
                try {
                    BigDecimal numVal = new BigDecimal(val.toString());
                    if (col.getMinimum() != null && numVal.compareTo(col.getMinimum()) < 0) {
                        throw new ServiceException("字段 [" + label + "] 不能小于 " + col.getMinimum());
                    }
                    if (col.getMaximum() != null && numVal.compareTo(col.getMaximum()) > 0) {
                        throw new ServiceException("字段 [" + label + "] 不能大于 " + col.getMaximum());
                    }
                } catch (Exception e) {
                    log.debug("字段 [{}] 数值格式化失败: {}", label, val);
                }
            }

            // 5. 数量限制校验 (针对附件、图片、相关字段)
            Integer limit = col.getSelectLimit();
            if (limit != null && limit > 0) {
                if (LowCodeConstants.UPLOAD_COMPONENTS.contains(compType) || "input-relate".equals(compType)) {
                    String strVal = val.toString();
                    if (StringUtils.isNotEmpty(strVal)) {
                        String[] items = strVal.split(",");
                        if (items.length > limit) {
                            throw new ServiceException("字段 [" + label + "] 的数量不能超过 " + limit);
                        }
                    }
                }
            }
        }
    }

    @Override
    public int deleteDataByIds(String tableName, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        Long modelId = table.getId();
        sysLcModelRoleService.checkModelPermission(modelId, "delete");

        for (Long id : ids) {
            checkDataScope(modelId, id);
        }

        // 校验审核状态：存在审核中(1)或审核通过(2)的记录不可删除（消除 N+1 循环查询）
        for (Long id : ids) {
            Map<String, Object> oldData = sysLcDataMapper.selectById(table.getTableName(), id, null);
            if (oldData == null) {
                throw new ServiceException("操作失败，部分数据不存在");
            }
            Object status = oldData.get("audit_status");
            if ("1".equals(status) || "2".equals(status)) {
                throw new ServiceException("选中的数据中存在审核中或已通过的记录，无法删除");
            }
        }

        // 触发删除前置监听器
        triggerBeforeDelete(tableName, ids);

        String updateBy = SecurityUtils.getUsername();
        int rows = sysLcDataMapper.logicalDeleteDataByIds(table.getTableName(), ids, updateBy);

        // 逻辑删除记录后，解绑对应的附件
        if (rows > 0) {
            for (Long id : ids) {
                sysFileService.unbindByRecord(modelId, String.valueOf(id));
            }
            // 清理关联表中的中间关系
            try {
                sysLcDataRelationMapper.deleteRelationsByMainIds(table.getTableName(), ids);
            } catch (Exception e) {
                log.error("物理删除关联中间表关系失败, 表名: {}, ids: {}", table.getTableName(), ids, e);
            }
            // 触发删除后置监听器
            triggerAfterDelete(tableName, ids);
        }

        return rows;
    }

    /**
     * 构建数据范围过滤 SQL
     *
     * @param modelId 模型ID
     * @return 过滤 SQL（可能包含 AND 开头）
     */
    private String buildDataScopeSql(Long modelId) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        Long userId = loginUser.getId();
        String dataScope = sysLcModelDataScopeService.getMergedDataScopeForUser(userId, modelId);

        if ("ALL".equals(dataScope) || SecurityUtils.isAdmin(userId) || loginUser.isDataAdmin()) {
            return "";
        } else if ("UNIT".equals(dataScope)) {
            Long unitId = loginUser.getUnitId();
            if (unitId != null) {
                return " AND (unit_id = " + unitId
                        + " OR unit_id IN ( WITH RECURSIVE dTree AS (SELECT id FROM sys_dept WHERE id = " + unitId
                        + " UNION ALL SELECT d.id FROM sys_dept d JOIN dTree dt ON d.parent_id = dt.id) SELECT id FROM dTree ))";
            } else {
                return " AND user_id = " + userId;
            }
        } else if ("DEPT".equals(dataScope)) {
            Long deptId = loginUser.getDeptId();
            if (deptId != null) {
                return " AND (dept_id = " + deptId
                        + " OR dept_id IN ( WITH RECURSIVE dTree AS (SELECT id FROM sys_dept WHERE id = " + deptId
                        + " UNION ALL SELECT d.id FROM sys_dept d JOIN dTree dt ON d.parent_id = dt.id) SELECT id FROM dTree ))";
            } else {
                return " AND user_id = " + userId;
            }
        } else if ("SELF".equals(dataScope)) {
            return " AND user_id = " + userId;
        } else {
            SysUser user = loginUser.getUser();
            if (user != null && !SecurityUtils.isAdmin(userId)) {
                return DataScopeAspect.dataScopeFilter(user, "", "", "");
            }
        }
        return "";
    }

    /**
     * 判断当前数据内容是否在操作权限范围内
     * 
     * @param modelId 模型ID
     * @param id      数据主键
     */
    private void checkDataScope(Long modelId, Long id) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (SecurityUtils.isAdmin(loginUser.getId()) || loginUser.isDataAdmin()) {
            return;
        }
        String dataScopeSql = buildDataScopeSql(modelId);
        String tableName = getTableName(modelId);

        // 使用专用的简单查询，只查 count，不做多余的字段解析和排序操作
        Integer count = sysLcDataMapper.checkDataScopeCount(tableName, id, dataScopeSql);
        if (count == null || count == 0) {
            throw new ServiceException("操作失败，数据不在权限范围内", 403);
        }
    }

    @Override
    public Long getModelIdByTableName(String tableName) {
        SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
        return table != null ? table.getId() : null;
    }

    @Override
    public int updateAuditStatus(Long modelId, Long id, String status) {
        String tableName = getTableName(modelId);
        // 固定 2 个字段，初始容量 4（2/0.75 向上取整到 2^2）避免扩容
        Map<String, Object> safeData = new HashMap<>(4);
        safeData.put("audit_status", status);
        safeData.put("update_time", DateUtils.getTime());

        return sysLcDataMapper.updateData(tableName, id, safeData);
    }

    /**
     * 将数据库数据格式化为前端组件可识别的格式 (反向转换)
     */
    private void formatDataForFrontend(Long modelId, Map<String, Object> result, List<SysLcModelColumn> columns) {
        formatDataForFrontend(modelId, result, columns, null);
    }

    private void formatDataForFrontend(Long modelId, Map<String, Object> result, List<SysLcModelColumn> columns,
            Map<String, Map<Long, String>> preloadedRelations) {
        if (result == null || columns == null)
            return;

        String tableName = getTableName(modelId);
        Long mainId = Convert.toLong(result.get("id"));

        for (SysLcModelColumn col : columns) {
            String name = col.getColumnName();
            String type = col.getComponentType();

            // 针对关联/上传字段的处理
            if (isRelationOrUploadComponent(type)) {
                String idsStr = null;
                // 1. 优先使用预加载的关系缓存
                if (preloadedRelations != null && preloadedRelations.containsKey(name) && mainId != null) {
                    idsStr = preloadedRelations.get(name).get(mainId);
                }

                // 2. 如果没有预加载，且 mainId 不为空，单独查询中间表
                if (idsStr == null && mainId != null) {
                    try {
                        List<SysLcDataRelation> relations = sysLcDataRelationMapper
                                .selectRelations(tableName, mainId, name);
                        if (relations != null && !relations.isEmpty()) {
                            idsStr = relations.stream()
                                    .map(rel -> {
                                        if (col.getRelate() != null && col.getRelate().contains(",")) {
                                            return rel.getRelateTable() + ":" + rel.getRelateId();
                                        }
                                        return String.valueOf(rel.getRelateId());
                                    })
                                    .collect(Collectors.joining(","));
                        }
                    } catch (Exception e) {
                        log.error("查询关联关系异常, 表名: {}, 主键: {}, 字段: {}", tableName, mainId, name, e);
                    }
                }

                // 3. 双轨兜底兼容逻辑：如果中间表没有数据，则尝试读取主表本身的历史逗号字符串
                if (idsStr == null) {
                    Object val = result.get(name);
                    if (val != null) {
                        idsStr = val.toString();
                    }
                }

                // 塞回结果集中，供前端及后续逻辑使用
                result.put(name, idsStr);
                continue;
            }

            Object val = result.get(name);
            if (val == null)
                continue;

            // 1. 逗号分隔字符串转列表 (针对多选/级联等组件)
            if (val instanceof String) {
                String strVal = (String) val;
                if ("checkbox-group".equals(type) || "transfer".equals(type)) {
                    if (StringUtils.isNotEmpty(strVal)) {
                        String[] split = strVal.split(",");
                        result.put(name, Arrays.asList(split));
                    } else {
                        result.put(name, Collections.emptyList());
                    }
                }
            }
        }
    }

    /**
     * 批量保存关联数据关系到中间表中
     */
    private void saveRelatedRelations(String tableName, Long mainId, Map<String, Object> transformedData,
            List<SysLcModelColumn> columns) {
        for (SysLcModelColumn col : columns) {
            if (isRelationOrUploadComponent(col.getComponentType())) {
                String columnName = col.getColumnName();
                Object val = transformedData.get(columnName);
                String relateTable = col.getRelate();

                // 首先清理该记录此关联字段原有的关系
                sysLcDataRelationMapper.deleteRelations(tableName, mainId, columnName);

                if (val != null && StringUtils.isNotEmpty(val.toString()) && StringUtils.isNotEmpty(relateTable)) {
                    String[] ids = val.toString().split(",");
                    List<SysLcDataRelation> relations = new ArrayList<>();
                    int sortOrder = 1;
                    for (String idStr : ids) {
                        if (StringUtils.isEmpty(idStr.trim())) {
                            continue;
                        }
                        try {
                            String actualRelateTable = relateTable;
                            Long actualRelateId = null;

                            // 兼容多表混合关联形式: 'table:id'
                            if (idStr.contains(":")) {
                                String[] parts = idStr.split(":", 2);
                                actualRelateTable = parts[0];
                                actualRelateId = Long.parseLong(parts[1]);
                            } else {
                                actualRelateId = Long.parseLong(idStr.trim());
                            }

                            SysLcDataRelation rel = new SysLcDataRelation();
                            rel.setId(IdUtils.getSnowflakeId());
                            rel.setMainTable(tableName);
                            rel.setMainId(mainId);
                            rel.setFieldName(columnName);
                            rel.setRelateTable(actualRelateTable);
                            rel.setRelateId(actualRelateId);
                            rel.setSortOrder(sortOrder++);
                            relations.add(rel);
                        } catch (Exception e) {
                            log.error("解析并保存关联数据关系时发生异常, 值: {}", idStr, e);
                        }
                    }
                    if (!relations.isEmpty()) {
                        sysLcDataRelationMapper.insertBatch(relations);
                    }
                }
            }
        }
    }

    /**
     * 批量查询并缓存关联数据以解决列表分页查询时的 N+1 慢 SQL 问题
     */
    private Map<String, Map<Long, String>> preloadRelationsForList(String tableName,
            List<Map<String, Object>> pagedList, List<SysLcModelColumn> columns) {
        Map<String, Map<Long, String>> preloadMap = new HashMap<>();
        List<Long> mainIds = pagedList.stream()
                .map(row -> Convert.toLong(row.get("id")))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (mainIds.isEmpty()) {
            return preloadMap;
        }

        for (SysLcModelColumn col : columns) {
            if ("input-relate".equals(col.getComponentType())) {
                String columnName = col.getColumnName();
                try {
                    List<SysLcDataRelation> relations = sysLcDataRelationMapper
                            .selectRelationsByMainIds(tableName, mainIds, columnName);

                    Map<Long, List<SysLcDataRelation>> grouped = relations.stream()
                            .collect(
                                    Collectors.groupingBy(SysLcDataRelation::getMainId));

                    Map<Long, String> idStringMap = new HashMap<>();
                    for (Map.Entry<Long, List<SysLcDataRelation>> entry : grouped
                            .entrySet()) {
                        String joinedIds = entry.getValue().stream()
                                .map(rel -> {
                                    if (col.getRelate() != null && col.getRelate().contains(",")) {
                                        return rel.getRelateTable() + ":" + rel.getRelateId();
                                    }
                                    return String.valueOf(rel.getRelateId());
                                })
                                .collect(Collectors.joining(","));
                        idStringMap.put(entry.getKey(), joinedIds);
                    }
                    preloadMap.put(columnName, idStringMap);
                } catch (Exception e) {
                    log.error("批量预加载关联关系异常, 表名: {}, 字段: {}", tableName, columnName, e);
                }
            }
        }
        return preloadMap;
    }

    @Override
    public TableDataInfo selectMultiList(String tableNames, Map<String, Object> queryParams) {
        int pageNum = Convert.toInt(queryParams.get("pageNum"), 1);
        int pageSize = Convert.toInt(queryParams.get("pageSize"), 10);

        List<Map<String, Object>> allResults = new java.util.ArrayList<>();

        Map<String, List<String>> tableIdMap = new HashMap<>();
        boolean hasIds = queryParams.containsKey("ids") && StringUtils.isNotEmpty(queryParams.get("ids").toString());
        if (hasIds) {
            String[] idArr = queryParams.get("ids").toString().split(",");
            for (String str : idArr) {
                if (str.contains(":")) {
                    String[] parts = str.split(":", 2);
                    tableIdMap.computeIfAbsent(parts[0], k -> new java.util.ArrayList<>()).add(parts[1]);
                } else {
                    String firstTable = tableNames.split(",")[0];
                    tableIdMap.computeIfAbsent(firstTable, k -> new java.util.ArrayList<>()).add(str);
                }
            }
        }

        String[] tNames = hasIds ? tableIdMap.keySet().toArray(new String[0]) : tableNames.split(",");

        for (String tbl : tNames) {
            Map<String, Object> copyParams = new HashMap<>(queryParams);
            copyParams.put("pageNum", 1);
            copyParams.put("pageSize", 1000000);

            if (hasIds) {
                List<String> idsForTable = tableIdMap.get(tbl);
                if (idsForTable == null || idsForTable.isEmpty()) {
                    continue;
                }
                copyParams.put("ids", String.join(",", idsForTable));
            }

            try {
                TableDataInfo tableData = selectList(tbl, copyParams);
                List<?> rows = tableData.getRows();
                if (rows != null) {
                    for (Object rowObj : rows) {
                        if (rowObj instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> rowMap = (Map<String, Object>) rowObj;
                            if (rowMap.get("id") != null) {
                                rowMap.put("id", tbl + ":" + rowMap.get("id"));
                            }
                            rowMap.put("_lc_table_name", tbl);
                            allResults.add(rowMap);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Query multi-module table {} failed or no permission: {}", tbl, e.getMessage());
            }
        }

        allResults.sort((a, b) -> {
            Date d1 = a.get("create_time") instanceof Date ? (Date) a.get("create_time") : null;
            Date d2 = b.get("create_time") instanceof Date ? (Date) b.get("create_time") : null;
            if (d1 != null && d2 != null) {
                return d2.compareTo(d1);
            }
            return 0;
        });

        int total = allResults.size();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<Map<String, Object>> pagedList = new java.util.ArrayList<>();
        if (fromIndex < total) {
            pagedList = allResults.subList(fromIndex, toIndex);
        }

        TableDataInfo rspData = new TableDataInfo();
        rspData.setMsg("查询成功");
        rspData.setRows(pagedList);
        rspData.setTotal(total);
        return rspData;
    }

    private boolean isCategoryTreeQueryComponent(String componentType) {
        return "cascader".equals(componentType)
                || "tree-select".equals(componentType)
                || "select".equals(componentType)
                || "radio".equals(componentType);
    }

    /**
     * 处理分类树绑定字段的查询参数，获取其下级所有子孙 ID
     */
    private void handleCascaderParams(String tableName, List<SysLcModelColumn> validColumns,
            Map<String, Object> safeParams) {
        if (safeParams == null || safeParams.isEmpty() || validColumns == null || validColumns.isEmpty()) {
            return;
        }
        for (SysLcModelColumn col : validColumns) {
            String componentType = col.getComponentType();
            if (isCategoryTreeQueryComponent(componentType)) {
                String colName = col.getColumnName();
                Object val = safeParams.get(colName);
                if (val != null && StringUtils.isNotEmpty(val.toString())) {
                    String valStr = val.toString().trim();
                    if (StringUtils.isNumeric(valStr)) {
                        try {
                            Long categoryId = Long.parseLong(valStr);
                            String targetCategoryType = tableName + "_" + colName;

                            SysCategoryTree query = new SysCategoryTree();
                            query.setCategoryType(targetCategoryType);
                            query.setStatus("0");
                            List<SysCategoryTree> allNodes = categoryTreeService.selectSysCategoryTreeList(query);

                            if (allNodes != null && !allNodes.isEmpty()) {
                                List<Long> resultIds = new java.util.ArrayList<>();
                                java.util.Set<Long> visited = new java.util.HashSet<>();
                                collectDescendantIds(categoryId, allNodes, resultIds, visited);

                                if (!resultIds.isEmpty()) {
                                    if (resultIds.size() == 1) {
                                        // 优化：只有一个ID时，降级为精确等值匹配，避免 IN 查询
                                        safeParams.put(colName, resultIds.get(0));
                                    } else if (resultIds.size() <= 200) {
                                        // 在合理阈值范围内，直接使用 IN 列表
                                        safeParams.put(colName, resultIds);
                                    } else {
                                        // 优化：如果下级分类过多（> 200），通过 WITH RECURSIVE 子查询在数据库执行，避免生成巨大的 IN 列表
                                        String cteSql = " AND ( `" + colName + "` IN ( "
                                                + "WITH RECURSIVE cte AS ( "
                                                + "SELECT id FROM sys_category_tree WHERE id = " + categoryId + " "
                                                + "UNION ALL "
                                                + "SELECT c.id FROM sys_category_tree c JOIN cte ON c.parent_id = cte.id"
                                                + ") SELECT id FROM cte"
                                                + " ) )";

                                        String dataScopeSql = safeParams.get("dataScopeSql") != null
                                                ? safeParams.get("dataScopeSql").toString()
                                                : "";
                                        dataScopeSql += cteSql;
                                        safeParams.put("dataScopeSql", dataScopeSql);
                                        // 移除原条件，防止冲突
                                        safeParams.remove(colName);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.error("处理级联组件字段查询下级所有ID失败, 表名: {}, 字段: {}, 值: {}", tableName, colName, val, e);
                        }
                    }
                }
            }
        }
    }

    /**
     * 递归收集所有的下级分类子孙 ID
     */
    private void collectDescendantIds(Long parentId, List<SysCategoryTree> allNodes, List<Long> resultIds,
            java.util.Set<Long> visited) {
        if (visited.contains(parentId)) {
            return;
        }
        visited.add(parentId);
        resultIds.add(parentId);
        for (SysCategoryTree node : allNodes) {
            if (node.getParentId() != null && node.getParentId().equals(parentId)) {
                collectDescendantIds(node.getId(), allNodes, resultIds, visited);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> insertDataBatch(String tableName, List<Map<String, Object>> dataList) {
        if (dataList == null || dataList.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = new java.util.ArrayList<>(dataList.size());
        for (Map<String, Object> data : dataList) {
            ids.add(insertData(tableName, data));
        }
        return ids;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateDataBatch(String tableName, List<Map<String, Object>> dataList) {
        if (dataList == null || dataList.isEmpty()) {
            return 0;
        }
        int totalRows = 0;
        for (Map<String, Object> data : dataList) {
            Object idVal = data.get("id");
            if (idVal == null || StringUtils.isEmpty(idVal.toString())) {
                throw new ServiceException("批量修改失败，部分数据缺少主键id");
            }
            Long id;
            try {
                id = Long.parseLong(idVal.toString());
            } catch (Exception e) {
                throw new ServiceException("批量修改失败，主键id格式不正确");
            }
            totalRows += updateData(tableName, id, data);
        }
        return totalRows;
    }

    @Override
    public void exportData(String tableName, Map<String, Object> queryParams, HttpServletResponse response) {
        try {
            SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
            if (table == null) {
                throw new ServiceException("模型不存在");
            }
            sysLcModelRoleService.checkModelPermission(table.getId(), "export");
            List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(table.getId())
                    .stream()
                    .filter(c -> Integer.valueOf(1).equals(c.getIsList()))
                    .sorted(Comparator.comparing(SysLcModelColumn::getSortOrder,
                            Comparator.nullsLast(Integer::compareTo)))
                    .collect(Collectors.toList());

            queryParams.put("pageNum", 1);
            queryParams.put("pageSize", 100000);
            TableDataInfo dataInfo = selectList(tableName, queryParams);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = (List<Map<String, Object>>) dataInfo.getRows();

            Map<String, Map<String, String>> transMap = buildTranslationMaps(tableName, columns, false);

            List<List<String>> head = columns.stream()
                    .map(c -> Collections.singletonList(resolveColumnHeaderLabel(c)))
                    .collect(Collectors.toList());

            List<List<Object>> dataRows = new ArrayList<>();
            for (Map<String, Object> row : list) {
                List<Object> rowData = new ArrayList<>();
                for (SysLcModelColumn col : columns) {
                    Object val = row.get(col.getColumnName());
                    if (transMap.containsKey(col.getColumnName()) && val != null) {
                        Map<String, String> m = transMap.get(col.getColumnName());
                        String strVal = String.valueOf(val);
                        if (strVal.contains(",")) {
                            rowData.add(Arrays.stream(strVal.split(","))
                                    .map(s -> m.getOrDefault(s.trim(), s))
                                    .collect(Collectors.joining(",")));
                        } else {
                            rowData.add(m.getOrDefault(strVal, strVal));
                        }
                    } else {
                        rowData.add(val);
                    }
                }
                dataRows.add(rowData);
            }

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder
                    .encode(table.getModuleName() != null ? table.getModuleName() : tableName, "UTF-8")
                    .replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
            FastExcel.write(response.getOutputStream()).head(head).sheet("数据").doWrite(dataRows);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("导出低代码数据失败", e);
            throw new ServiceException("导出失败: " + e.getMessage());
        }
    }

    @Override
    public void importTemplate(String tableName, HttpServletResponse response) {
        try {
            SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
            if (table == null) {
                throw new ServiceException("模型不存在");
            }
            sysLcModelRoleService.checkModelPermission(table.getId(), "import");
            List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(table.getId())
                    .stream()
                    .filter(c -> Integer.valueOf(1).equals(c.getIsList()))
                    .sorted(Comparator.comparing(SysLcModelColumn::getSortOrder,
                            Comparator.nullsLast(Integer::compareTo)))
                    .collect(Collectors.toList());

            List<List<String>> head = columns.stream()
                    .map(c -> Collections.singletonList(resolveColumnHeaderLabel(c)))
                    .collect(Collectors.toList());

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String moduleName = table.getModuleName() != null ? table.getModuleName() : tableName;
            String fileName = URLEncoder.encode(moduleName + "导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
            FastExcel.write(response.getOutputStream()).head(head).sheet("导入模板").doWrite(Collections.emptyList());
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("下载低代码导入模板失败", e);
            throw new ServiceException("下载导入模板失败: " + e.getMessage());
        }
    }

    @Override
    public AjaxResult importData(String tableName, MultipartFile file) {
        try {
            SysLcModelTable table = sysLcModelService.getModelTableByTableName(tableName);
            if (table == null) {
                throw new ServiceException("模型不存在");
            }
            sysLcModelRoleService.checkModelPermission(table.getId(), "import");
            List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(table.getId())
                    .stream()
                    .filter(c -> Integer.valueOf(1).equals(c.getIsList()))
                    .sorted(Comparator.comparing(SysLcModelColumn::getSortOrder,
                            Comparator.nullsLast(Integer::compareTo)))
                    .collect(Collectors.toList());

            // 列名（注释/字段名）→ 模块字段，导入时按 Excel 表头匹配，不再按列下标
            Map<String, SysLcModelColumn> labelToColumn = buildImportLabelToColumnMap(columns);

            Map<String, Map<String, String>> reverseTransMap = buildTranslationMaps(tableName, columns, true);
            List<Map<String, Object>> importList = new ArrayList<>();
            List<String> errorMessages = new ArrayList<>();
            Map<String, Set<String>> excelUniqueValues = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
            List<String> unmatchedHeaders = new ArrayList<>();
            // Excel 列下标 → 模块字段；表头解析后同步生成 columnName → 下标，避免逐行扫描
            Map<Integer, SysLcModelColumn> indexToColumn = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
            Map<String, Integer> columnNameToIndex = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);

            FastExcel.read(file.getInputStream(), new AnalysisEventListener<Map<Integer, String>>() {
                @Override
                public void invoke(Map<Integer, String> data, AnalysisContext context) {
                    int rowIndex = context.readRowHolder().getRowIndex() + 1;
                    if (rowIndex == 1) {
                        resolveImportHeaderMapping(data, labelToColumn, indexToColumn, unmatchedHeaders);
                        columnNameToIndex.clear();
                        for (Map.Entry<Integer, SysLcModelColumn> entry : indexToColumn.entrySet()) {
                            if (entry.getValue() != null && StringUtils.isNotEmpty(entry.getValue().getColumnName())) {
                                columnNameToIndex.put(entry.getValue().getColumnName(), entry.getKey());
                            }
                        }
                        return;
                    }
                    // 存在未匹配列时不再解析数据行
                    if (!unmatchedHeaders.isEmpty()) {
                        return;
                    }

                    Map<String, Object> row = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
                    StringBuilder rowError = new StringBuilder();

                    for (SysLcModelColumn col : columns) {
                        String columnName = col.getColumnName();
                        String columnLabel = resolveColumnHeaderLabel(col);
                        Integer excelIndex = columnNameToIndex.get(columnName);
                        // 模块有字段但 Excel 无对应列：该字段置空（不写入）
                        String cellVal = excelIndex == null ? null : data.get(excelIndex);

                        if (Integer.valueOf(1).equals(col.getIsRequired()) && StringUtils.isEmpty(cellVal)) {
                            rowError.append("字段 [").append(columnLabel).append("] 不能为空; ");
                        }

                        if (StringUtils.isEmpty(cellVal)) {
                            continue;
                        }

                        if (Integer.valueOf(1).equals(col.getIsUnique())) {
                            Set<String> values = excelUniqueValues.computeIfAbsent(columnName, k -> new HashSet<>());
                            if (values.contains(cellVal)) {
                                rowError.append("字段 [").append(columnLabel).append("] 在 Excel 中重复; ");
                            } else {
                                values.add(cellVal);
                                String checkSql = " AND `" + columnName + "` = '" + cellVal + "' AND del_flag = '0'";
                                Integer count = sysLcModelTableMapper.checkPhysicalTableExists(tableName) > 0
                                        ? sysLcDataMapper.checkDataScopeCount(tableName, null, checkSql)
                                        : 0;
                                if (count != null && count > 0) {
                                    rowError.append("字段 [").append(columnLabel).append("] 的值 [").append(cellVal)
                                            .append("] 在系统中已存在; ");
                                }
                            }
                        }

                        if (reverseTransMap.containsKey(columnName)) {
                            Map<String, String> m = reverseTransMap.get(columnName);
                            if (cellVal.contains(",")) {
                                row.put(columnName, Arrays.stream(cellVal.split(","))
                                        .map(s -> m.getOrDefault(s.trim(), s))
                                        .collect(Collectors.toList()));
                            } else {
                                row.put(columnName, m.getOrDefault(cellVal, cellVal));
                            }
                        } else {
                            row.put(columnName, cellVal);
                        }
                    }

                    if (rowError.length() > 0) {
                        errorMessages.add("第 " + rowIndex + " 行: " + rowError.toString());
                    } else if (!row.isEmpty()) {
                        importList.add(row);
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();

            if (!unmatchedHeaders.isEmpty()) {
                String cols = unmatchedHeaders.stream()
                        .map(h -> "【" + h + "】")
                        .collect(Collectors.joining("、"));
                return AjaxResult.error(cols + "在模块系统中没有找到对应的列，请修改之后再重新导入");
            }
            if (!errorMessages.isEmpty()) {
                return AjaxResult.error("导入校验失败，共 " + errorMessages.size() + " 处错误", errorMessages);
            }
            if (importList.isEmpty()) {
                return AjaxResult.error("导入数据为空");
            }

            insertDataBatch(tableName, importList);
            return AjaxResult.success("导入成功，共 " + importList.size() + " 条记录");
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("导入低代码数据失败", e);
            return AjaxResult.error("导入异常: " + e.getMessage());
        }
    }

    /**
     * 构建导入列名映射：同时支持字段注释与物理字段名。
     */
    private Map<String, SysLcModelColumn> buildImportLabelToColumnMap(List<SysLcModelColumn> columns) {
        Map<String, SysLcModelColumn> labelToColumn = new LinkedHashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
        for (SysLcModelColumn col : columns) {
            if (col == null) {
                continue;
            }
            putImportLabel(labelToColumn, col.getColumnComment(), col);
            putImportLabel(labelToColumn, col.getColumnName(), col);
        }
        return labelToColumn;
    }

    private void putImportLabel(Map<String, SysLcModelColumn> labelToColumn, String label, SysLcModelColumn col) {
        if (StringUtils.isEmpty(label)) {
            return;
        }
        labelToColumn.putIfAbsent(label.trim(), col);
    }

    /**
     * 解析 Excel 表头：每一列必须能映射到模块字段，否则收集未匹配列名。
     */
    private void resolveImportHeaderMapping(Map<Integer, String> headRow,
            Map<String, SysLcModelColumn> labelToColumn, Map<Integer, SysLcModelColumn> indexToColumn,
            List<String> unmatchedHeaders) {
        if (headRow == null || headRow.isEmpty()) {
            return;
        }
        for (Map.Entry<Integer, String> entry : headRow.entrySet()) {
            String header = entry.getValue();
            if (StringUtils.isEmpty(header)) {
                continue;
            }
            String trimmed = header.trim();
            SysLcModelColumn col = labelToColumn.get(trimmed);
            if (col == null) {
                unmatchedHeaders.add(trimmed);
            } else {
                indexToColumn.put(entry.getKey(), col);
            }
        }
    }

    private String resolveColumnHeaderLabel(SysLcModelColumn column) {
        if (column == null) {
            return "";
        }
        if (StringUtils.isNotEmpty(column.getColumnComment())) {
            return column.getColumnComment();
        }
        return column.getColumnName();
    }

    private Map<String, Map<String, String>> buildTranslationMaps(String tableName, List<SysLcModelColumn> columns,
            boolean reverse) {
        Map<String, Map<String, String>> fieldMaps = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
        for (SysLcModelColumn col : columns) {
            if (LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(col.getComponentType())) {
                String categoryType = tableName + "_" + col.getColumnName();
                SysCategoryTree query = new SysCategoryTree();
                query.setCategoryType(categoryType);
                query.setStatus("0");
                List<SysCategoryTree> nodes = categoryTreeService.selectSysCategoryTreeList(query);
                if (nodes != null && !nodes.isEmpty()) {
                    Map<String, String> map = new HashMap<>(LowCodeConstants.DEFAULT_CAPACITY);
                    for (SysCategoryTree node : nodes) {
                        String idStr = String.valueOf(node.getId());
                        String name = node.getNodeName();
                        if (reverse) {
                            map.put(name, idStr);
                        } else {
                            map.put(idStr, name);
                        }
                    }
                    fieldMaps.put(col.getColumnName(), map);
                }
            }
        }
        return fieldMaps;
    }

    private boolean isRelationOrUploadComponent(String type) {
        return LowCodeConstants.RELATION_COMPONENTS.contains(type);
    }

    @Override
    public List<SysLcDataRelation> selectRelations(String mainTable, Long mainId, String fieldName) {
        return sysLcDataRelationMapper.selectRelations(mainTable, mainId, fieldName);
    }

    @Override
    public Map<String, List<SysLcDataRelation>> selectRelationsBatch(String mainTable, Long mainId, List<String> fieldNames) {
        Map<String, List<SysLcDataRelation>> result = new HashMap<>();
        if (fieldNames == null || fieldNames.isEmpty()) {
            return result;
        }
        for (String fieldName : fieldNames) {
            result.put(fieldName, new ArrayList<>());
        }
        List<SysLcDataRelation> relations = sysLcDataRelationMapper.selectRelationsByFieldNames(mainTable, mainId, fieldNames);
        if (relations != null) {
            for (SysLcDataRelation relation : relations) {
                if (result.containsKey(relation.getFieldName())) {
                    result.get(relation.getFieldName()).add(relation);
                }
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindRelations(String mainTable, Long mainId, String fieldName, String relateTable, List<Long> relateIds) {
        if (mainId == null || StringUtils.isEmpty(mainTable) || StringUtils.isEmpty(fieldName) 
                || StringUtils.isEmpty(relateTable) || relateIds == null || relateIds.isEmpty()) {
            return;
        }
        
        List<SysLcDataRelation> existRelations = sysLcDataRelationMapper.selectRelations(mainTable, mainId, fieldName);
        List<Long> existRelateIds = new ArrayList<>();
        int maxSortOrder = 0;
        if (existRelations != null) {
            for (SysLcDataRelation rel : existRelations) {
                existRelateIds.add(rel.getRelateId());
                if (rel.getSortOrder() != null && rel.getSortOrder() > maxSortOrder) {
                    maxSortOrder = rel.getSortOrder();
                }
            }
        }

        List<SysLcDataRelation> newRelations = new ArrayList<>();
        int sortOrder = maxSortOrder + 1;
        for (Long relateId : relateIds) {
            if (relateId == null) {
                continue;
            }
            if (!existRelateIds.contains(relateId)) {
                SysLcDataRelation rel = new SysLcDataRelation();
                rel.setId(IdUtils.getSnowflakeId());
                rel.setMainTable(mainTable);
                rel.setMainId(mainId);
                rel.setFieldName(fieldName);
                rel.setRelateTable(relateTable);
                rel.setRelateId(relateId);
                rel.setSortOrder(sortOrder++);
                newRelations.add(rel);
            }
        }

        if (!newRelations.isEmpty()) {
            sysLcDataRelationMapper.insertBatch(newRelations);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindRelations(String mainTable, Long mainId, String fieldName, String relateTable, List<Long> relateIds) {
        if (mainId == null || StringUtils.isEmpty(mainTable) || StringUtils.isEmpty(fieldName) 
                || StringUtils.isEmpty(relateTable) || relateIds == null || relateIds.isEmpty()) {
            return;
        }
        for (Long relateId : relateIds) {
            if (relateId == null) {
                continue;
            }
            sysLcDataRelationMapper.deleteSingleRelation(mainTable, mainId, fieldName, relateTable, relateId);
        }
    }
}

