package com.huidiandian.lowcode.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.ServletUtils;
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
import com.huidiandian.common.utils.file.FileTypeUtils;
import com.huidiandian.lowcode.service.ISysLcModelDataScopeService;

/**
 * 低代码动态数据表服务实现类
 */
@Service
public class SysLcDataServiceImpl implements ISysLcDataService {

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
     * 过滤出安全合法的字段键值对，防止 SQL 注入或传入未知字段报错
     */
    private Map<String, Object> filterValidColumns(Long modelId, Map<String, Object> data) {
        List<SysLcModelColumn> validColumns = sysLcModelColumnMapper.selectByTableId(modelId);
        Map<String, Object> safeData = new HashMap<>();

        for (SysLcModelColumn column : validColumns) {
            String columnName = column.getColumnName();
            if (data.containsKey(columnName)) {
                Object value = data.get(columnName);

                // 处理文件或图片组件可能传回的对象或对象列表格式 (Amis 组件特性)
                String compType = column.getComponentType();
                if ("input-file".equals(compType) || "input-image".equals(compType)) {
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
        }
        return safeData;
    }

    @Override
    public List<Map<String, Object>> selectList(Long modelId, Map<String, Object> queryParams) {
        String tableName = getTableName(modelId);

        // --- 添加数据范围过滤 (Data Scope) ---
        Long userId = SecurityUtils.getUserId();
        String dataScope = sysLcModelDataScopeService.getMergedDataScopeForUser(userId, modelId);

        if ("ALL".equals(dataScope) || SecurityUtils.isAdmin(userId) || SecurityUtils.getLoginUser().isDataAdmin()) {
            // 放行所有
        } else if ("UNIT".equals(dataScope)) {
            // 本单位：查询当前用户所属单位以及所有下级的数据，查不到查本人
            Long unitId = null;
            try {
                unitId = SecurityUtils.getLoginUser().getUnitId();
            } catch (Exception e) {
            }
            if (unitId != null) {
                queryParams.put("dataScopeSql",
                        " AND (unit_id = " + unitId + " OR unit_id IN ( SELECT dept_id FROM sys_dept WHERE find_in_set("
                                + unitId + " , ancestors) ))");
            } else {
                queryParams.put("user_id", userId);
            }
        } else if ("DEPT".equals(dataScope)) {
            // 本部门：查询当前用户所属部门以及所有下级的数据，查不到查本人
            Long deptId = null;
            try {
                deptId = SecurityUtils.getLoginUser().getDeptId();
            } catch (Exception e) {
            }
            if (deptId != null) {
                queryParams.put("dataScopeSql",
                        " AND (dept_id = " + deptId + " OR dept_id IN ( SELECT dept_id FROM sys_dept WHERE find_in_set("
                                + deptId + " , ancestors) ))");
            } else {
                queryParams.put("user_id", userId);
            }
        } else {
            // "SELF" 或没有配置/其他情况：默认查询本人添加的数据
            queryParams.put("user_id", userId);
        }

        // 过滤安全参数
        Map<String, Object> safeParams = filterValidColumns(modelId, queryParams);

        // Build column types map
        List<SysLcModelColumn> validColumns = sysLcModelColumnMapper.selectByTableId(modelId);
        Map<String, String> columnTypes = validColumns.stream()
                .collect(Collectors.toMap(SysLcModelColumn::getColumnName,
                        c -> c.getColumnType() != null ? c.getColumnType() : ""));

        List<Map<String, Object>> result = sysLcDataMapper.selectList(tableName, safeParams, columnTypes);
        if (result != null && !result.isEmpty()) {
            for (Map<String, Object> map : result) {
                processFileFields(modelId, map, validColumns);
            }
        }
        return result;
    }

    @Override
    public Map<String, Object> selectById(Long modelId, Long id) {
        String tableName = getTableName(modelId);
        Map<String, Object> result = sysLcDataMapper.selectById(tableName, id);
        if (result != null) {
            List<SysLcModelColumn> validColumns = sysLcModelColumnMapper.selectByTableId(modelId);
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
                        // skip
                    }
                }

                if (!fileList.isEmpty()) {
                    // 如果只有一个文件且原本存的就是单 ID，可以返回对象；
                    // 但为了兼容多选模式，且 Amis 普遍支持列表，直接存为列表更稳健
                    data.put(key, fileList.size() == 1 ? fileList.get(0) : fileList);
                }
            }
        }
    }

    @Override
    public int insertData(Long modelId, Map<String, Object> data) {
        String tableName = getTableName(modelId);
        Map<String, Object> safeData = filterValidColumns(modelId, data);

        // 自动注入系统预置字段
        try {
            LoginUser loginUser = SecurityUtils.getLoginUser();
            safeData.putIfAbsent("user_id", loginUser.getUserId());
            safeData.putIfAbsent("unit_id", loginUser.getUnitId());
            safeData.putIfAbsent("dept_id", loginUser.getDeptId());
        } catch (Exception e) {
            // 未登录或获取不到时不强求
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
        String tableName = getTableName(modelId);
        Map<String, Object> safeData = filterValidColumns(modelId, data);

        // 如果传了 id 就剔除，防止被 UPDATE 修改
        safeData.remove("id");
        safeData.put("update_time", DateUtils.getTime());

        if (safeData.isEmpty()) {
            return 0;
        }

        // 校验审核状态：审核中(1)或审核通过(2)的数据不可修改
        Map<String, Object> oldData = sysLcDataMapper.selectById(tableName, id);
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
        String tableName = getTableName(modelId);
        if (ids == null || ids.isEmpty()) {
            return 0;
        }

        String updateBy = null;
        try {
            updateBy = SecurityUtils.getUsername();
        } catch (Exception e) {
            // ignore
        }

        // 校验审核状态：选中的数据中存在审核中(1)或审核通过(2)的记录不可删除
        for (Long id : ids) {
            Map<String, Object> oldData = sysLcDataMapper.selectById(tableName, id);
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
}
