package com.huidiandian.lowcode.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.utils.AmisSchemaTemplates;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.mapper.SysLcDataMapper;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.service.ISysLcDataService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.huidiandian.file.service.ISysFileService;
import com.huidiandian.framework.aspectj.DataScopeAspect;
import com.huidiandian.common.utils.file.FileTypeUtils;
import com.huidiandian.lowcode.service.ISysLcModelDataScopeService;
import org.dromara.warm.flow.core.service.InsService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 低代码动态数据表服务实现类
 */
@Service
public class SysLcDataServiceImpl implements ISysLcDataService {

    private static final Logger log = LoggerFactory.getLogger(SysLcDataServiceImpl.class);

    @Autowired
    private SysLcDataMapper sysLcDataMapper;

    @Autowired
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Autowired
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    @Autowired
    private ISysFileService sysFileService;

    @Autowired
    private ISysLcModelDataScopeService sysLcModelDataScopeService;

    @Autowired(required = false)
    private InsService insService;

    /**
     * 获取安全的物理表名，如果不存在则报错防注入
     */
    private String getTableName(Long modelId) {
        SysLcModelTable table = sysLcModelTableMapper.selectById(modelId);
        if (table == null) {
            throw new ServiceException("模型不存在，ID: " + modelId);
        }
        return table.getTableName();
    }

    /**
     * 获取指定页面类型的所有合法字段
     */
    private List<SysLcModelColumn> getColumnsByPageType(Long modelId, String pageType) {
        List<SysLcModelColumn> validColumns = sysLcModelColumnMapper.selectByTableId(modelId);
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
     * 过滤出安全合法的字段键值对，防止 SQL 注入或传入未知字段报错
     */
    private Map<String, Object> filterValidColumns(Long modelId, Map<String, Object> data, String pageType) {
        List<SysLcModelColumn> validColumns = getColumnsByPageType(modelId, pageType);
        Map<String, Object> safeData = new HashMap<>();

        for (SysLcModelColumn column : validColumns) {
            String columnName = column.getColumnName();
            if (data.containsKey(columnName)) {
                Object value = data.get(columnName);

                // 处理文件或图片组件可能传回的对象或对象列表格式 (Amis 组件特性)
                String compType = column.getComponentType();
                if (AmisSchemaTemplates.UPLOAD_COMPONENTS.contains(compType)) {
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
                // 处理 Amis 日期/时间区间，其形式通常为起始和结束时间用逗号分隔，如 "2023-01-01,2023-12-31"
                String compType = column.getComponentType();
                if (AmisSchemaTemplates.DATE_FORMAT_COMPONENTS.contains(compType) && data.containsKey(columnName)) {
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

    @Override
    public List<Map<String, Object>> selectList(Long modelId, Map<String, Object> queryParams) {
        String tableName = getTableName(modelId);

        String dataScopeSql = buildDataScopeSql(modelId);
        if (StringUtils.isNotEmpty(dataScopeSql)) {
            queryParams.put("dataScopeSql", dataScopeSql);
        }

        // 过滤安全参数
        Map<String, Object> safeParams = filterValidColumns(modelId, queryParams, "list");

        // 构建是否支持模糊查询的 Map
        List<SysLcModelColumn> validColumns = getColumnsByPageType(modelId, "list");
        Map<String, Boolean> isFuzzyMap = validColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type == null || !AmisSchemaTemplates.REMOTE_DATA_COMPONENTS.contains(type);
                        }));

        // 构建包含区间数据的字段 Map（如 input-date-range），以便 Mapper 内做交集查询
        Map<String, Boolean> isRangeMap = validColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> {
                            String type = c.getComponentType();
                            return type != null && type.contains("-range");
                        }));

        List<Map<String, Object>> result = sysLcDataMapper.selectList(tableName, safeParams, isFuzzyMap, isRangeMap);
        if (result != null && !result.isEmpty()) {
            for (Map<String, Object> map : result) {
                processFileFields(modelId, map, validColumns);
            }
        }
        return result;
    }

    @Override
    public Map<String, Object> selectById(Long modelId, Long id) {
        checkDataScope(modelId, id);
        String tableName = getTableName(modelId);
        Map<String, Object> result = sysLcDataMapper.selectById(tableName, id);
        if (result != null) {
            List<SysLcModelColumn> validColumns = getColumnsByPageType(modelId, "detail");
            processFileFields(modelId, result, validColumns);
        }
        return result;
    }

    /**
     * 处理文件相关字段，将 ID 转换为 amis 兼容的对象结构
     */
    private void processFileFields(Long modelId, Map<String, Object> data, List<SysLcModelColumn> columns) {
        if (data == null || columns == null)
            return;

        for (SysLcModelColumn col : columns) {
            String componentType = col.getComponentType();
            if ("input-file".equals(componentType) || "input-image".equals(componentType)) {
                String key = col.getColumnName();
                Object val = data.get(key);
                if (val == null || StringUtils.isEmpty(val.toString())) {
                    continue;
                }

                String[] ids = val.toString().split(",");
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
                            String previewUrl = "/lowCode/file/preview?id=" + fileId + "&type=" + previewType + "&name="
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
                }
            }
        }
    }

    @Override
    public int insertData(Long modelId, Map<String, Object> data) {
        String tableName = getTableName(modelId);
        Map<String, Object> safeData = filterValidColumns(modelId, data, "insert");

        // 自动注入系统预置字段
        try {
            LoginUser loginUser = SecurityUtils.getLoginUser();
            safeData.putIfAbsent("user_id", loginUser.getUserId());
            safeData.putIfAbsent("unit_id", loginUser.getUnitId());
            safeData.putIfAbsent("dept_id", loginUser.getDeptId());
        } catch (Exception e) {
            log.debug("未登录或获取当前用户信息失败", e);
        }
        safeData.put("create_time", DateUtils.getTime());
        safeData.putIfAbsent("del_flag", "0");
        safeData.putIfAbsent("audit_status", "0");

        int rows = sysLcDataMapper.insertData(tableName, safeData);

        // 自动扫描并绑定附件
        if (rows > 0 && safeData.containsKey("id")) {
            String recordId = String.valueOf(safeData.get("id"));
            sysFileService.autoBindAttachments(modelId, recordId, data);
        }

        return rows;
    }

    @Override
    public int updateData(Long modelId, Long id, Map<String, Object> data) {
        checkDataScope(modelId, id);
        String tableName = getTableName(modelId);
        Map<String, Object> safeData = filterValidColumns(modelId, data, "edit");

        // 如果传了 id 就剔除，防止被 UPDATE 修改
        safeData.remove("id");
        safeData.put("update_time", DateUtils.getTime());

        if (safeData.isEmpty()) {
            return 0;
        }

        // 校验审核状态：审核中(1)或审核通过(2)的数据不可修改
        Map<String, Object> oldData = sysLcDataMapper.selectById(tableName, id);
        if (oldData == null) {
            throw new ServiceException("操作失败，数据不存在");
        }
        if (oldData != null) {
            Object status = oldData.get("audit_status");
            if ("1".equals(status) || "2".equals(status)) {
                throw new ServiceException("当前数据审核中或已通过，不可修改");
            }
        }

        int rows = sysLcDataMapper.updateData(tableName, id, safeData);

        // 自动扫描并绑定附件
        if (rows > 0) {
            sysFileService.autoBindAttachments(modelId, String.valueOf(id), data);
        }

        return rows;
    }

    @Override
    public int deleteDataByIds(Long modelId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }

        for (Long id : ids) {
            checkDataScope(modelId, id);
        }

        String tableName = getTableName(modelId);

        String updateBy = null;
        try {
            updateBy = SecurityUtils.getUsername();
        } catch (Exception e) {
            log.debug("获取当前操作人标识失败", e);
        }

        // 校验审核状态：选中的数据中存在审核中(1)或审核通过(2)的记录不可删除
        for (Long id : ids) {
            Map<String, Object> oldData = sysLcDataMapper.selectById(tableName, id);
            if (oldData == null) {
                throw new ServiceException("操作失败，部分数据不存在");
            }
            if (oldData != null) {
                Object status = oldData.get("audit_status");
                if ("1".equals(status) || "2".equals(status)) {
                    throw new ServiceException("选中的数据中存在审核中或已通过的记录，无法删除");
                }
            }
        }

        int rows = sysLcDataMapper.logicalDeleteDataByIds(tableName, ids, updateBy);

        // 逻辑删除记录后，解绑对应的附件
        if (rows > 0) {
            for (Long id : ids) {
                sysFileService.unbindByRecord(modelId, String.valueOf(id));
            }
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
        Long userId = SecurityUtils.getUserId();
        String dataScope = sysLcModelDataScopeService.getMergedDataScopeForUser(userId, modelId);

        if ("ALL".equals(dataScope) || SecurityUtils.isAdmin(userId) || SecurityUtils.getLoginUser().isDataAdmin()) {
            return "";
        } else if ("UNIT".equals(dataScope)) {
            Long unitId = null;
            try {
                unitId = SecurityUtils.getLoginUser().getUnitId();
            } catch (Exception e) {
                log.debug("获取单位ID失败", e);
            }
            if (unitId != null) {
                return " AND (unit_id = " + unitId + " OR unit_id IN ( SELECT dept_id FROM sys_dept WHERE find_in_set("
                        + unitId + " , ancestors) ))";
            } else {
                return " AND user_id = " + userId;
            }
        } else if ("DEPT".equals(dataScope)) {
            Long deptId = null;
            try {
                deptId = SecurityUtils.getLoginUser().getDeptId();
            } catch (Exception e) {
                log.debug("获取部门ID失败", e);
            }
            if (deptId != null) {
                return " AND (dept_id = " + deptId + " OR dept_id IN ( SELECT dept_id FROM sys_dept WHERE find_in_set("
                        + deptId + " , ancestors) ))";
            } else {
                return " AND user_id = " + userId;
            }
        } else if ("SELF".equals(dataScope)) {
            return " AND user_id = " + userId;
        } else {
            SysUser user = SecurityUtils.getLoginUser().getUser();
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
        if (SecurityUtils.isAdmin(SecurityUtils.getUserId()) || SecurityUtils.getLoginUser().isDataAdmin()) {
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
}
