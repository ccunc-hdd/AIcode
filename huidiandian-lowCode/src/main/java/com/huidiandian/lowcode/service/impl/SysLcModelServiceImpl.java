package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.mapper.SysLcPageMapper;
import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.utils.AmisSchemaTemplates;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.common.utils.DateUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.huidiandian.common.core.domain.entity.SysDictData;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.system.service.ISysDictDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 低代码模型接口实现类
 */
@Service
public class SysLcModelServiceImpl implements ISysLcModelService {

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private RedisCache redisCache;

    @Resource
    private ISysDictDataService dictDataService;

    @Override
    public List<SysLcModelTable> selectModelTableList() {
        return sysLcModelTableMapper.selectList();
    }

    @Override
    public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
        return sysLcModelColumnMapper.selectByTableId(tableId);
    }

    @Override
    public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable) {
        return sysLcModelTableMapper.selectListWithParam(sysLcModelTable);
    }

    @Override
    public List<SysLcModelColumn> selectModelColumnListWithParam(SysLcModelColumn sysLcModelColumn) {
        return sysLcModelColumnMapper.selectListWithParam(sysLcModelColumn);
    }

    @Override
    public SysLcModelTable getModelTableById(Long id) {
        return sysLcModelTableMapper.selectById(id);
    }

    @Override
    public SysLcModelColumn getModelColumnById(Long id) {
        return sysLcModelColumnMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertModelTable(SysLcModelTable modelTable) {
        // 校验 tableName 是否存在
        SysLcModelTable existTable = sysLcModelTableMapper.selectByTableName(modelTable.getTableName());
        if (existTable != null) {
            throw new com.huidiandian.common.exception.ServiceException(
                    "新增模型 '" + modelTable.getTableName() + "' 失败，该表名已存在");
        }

        // 预校验物理表是否已经被占用 (防止 MySQL CREATE TABLE 触发隐式提交导致事务失效)
        int physicalExists = sysLcModelTableMapper.checkPhysicalTableExists(modelTable.getTableName());
        if (physicalExists > 0) {
            throw new com.huidiandian.common.exception.ServiceException(
                    "新增模型 '" + modelTable.getTableName() + "' 失败，数据库中已存在同名物理表，请更换表名");
        }

        modelTable.setCreateTime(DateUtils.getNowDate());
        int rows = sysLcModelTableMapper.insertSysLcModelTable(modelTable);

        // 当模型表数据记录插入成功后，即得到新生成的主键 id
        Long tableId = modelTable.getId();

        // 1. 保留变量以便最后一步创建物理表
        String tableName = modelTable.getTableName();
        String tableComment = modelTable.getTableComment() != null ? modelTable.getTableComment() : "";

        // 2. 将这些默认字段的信息补充写入 sys_lc_model_column 字段模型维护表
        Map<String, String> amisToMysqlMap = getAmisToMysqlTypeMap();

        List<SysLcModelColumn> defaultColumns = new ArrayList<>();
        defaultColumns.add(buildDefaultColumn(tableId, "id", "主键",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 1, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "title", "标题",
                amisToMysqlMap.getOrDefault("input-text", "varchar(255)"), "input-text", 0, "business"));
        defaultColumns.add(buildDefaultColumn(tableId, "summary", "摘要",
                amisToMysqlMap.getOrDefault("textarea", "varchar(1000)"), "textarea", 0, "business"));
        defaultColumns.add(buildDefaultColumn(tableId, "category_id", "类别",
                amisToMysqlMap.getOrDefault("nested-select", "bigint"), "nested-select", 0, "business"));
        defaultColumns.add(buildDefaultColumn(tableId, "attachment", "附件",
                amisToMysqlMap.getOrDefault("input-file", "varchar(1000)"), "input-file", 0, "business"));
        defaultColumns.add(buildDefaultColumn(tableId, "user_id", "创建者id",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "dept_id", "创建者所在部门id",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "unit_id", "创建者所在单位id",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "create_time", "创建时间",
                amisToMysqlMap.getOrDefault("input-datetime", "datetime"), "input-datetime", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "update_time", "修改时间",
                amisToMysqlMap.getOrDefault("input-datetime", "datetime"), "input-datetime", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "audit_status", "数据审核状态",
                amisToMysqlMap.getOrDefault("input-text", "varchar(32)"), "input-text", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "flow_key", "工作流key",
                amisToMysqlMap.getOrDefault("input-text", "varchar(128)"), "input-text", 0, "default"));
        defaultColumns.add(buildDefaultColumn(tableId, "del_flag", "逻辑删除标识",
                amisToMysqlMap.getOrDefault("input-text", "char(1)"), "input-text", 0, "default"));

        for (SysLcModelColumn col : defaultColumns) {
            sysLcModelColumnMapper.insertSysLcModelColumn(col);
        }

        // 3. 自动生成配套的 4 个默认页面：新增表单、修改表单、查看表单及列表页。
        createDefaultPages(modelTable.getTableName(), modelTable.getTableComment(), modelTable.getId());

        // 4. 调用 Mapper 在 MySQL 物理数据库中真实创建一张数据表
        // 这一步必须放在整个方法的最后执行！
        // 因为这是 DDL 语句，在 MySQL 中执行 DDL 会强制隐式提交当前的所有事务 (Implicit Commit)。
        // 放在最后，以确保前面所有的 DML 数据记录 (模型、字段、页面) 如果有报错能正常 rollback。
        sysLcModelTableMapper.createPhysicalTable(tableName, tableComment);

        return rows;
    }

    /**
     * 获取 AMIS 组件类型到 MySQL 类型映射
     */
    private Map<String, String> getAmisToMysqlTypeMap() {
        Map<String, String> map = new HashMap<>();
        SysDictData query = new SysDictData();
        query.setDictType("lc_amis_to_mysql_type");
        List<SysDictData> list = dictDataService.selectDictDataList(query);
        if (list != null) {
            for (SysDictData dict : list) {
                map.put(dict.getDictLabel(), dict.getDictValue());
            }
        }
        return map;
    }

    private void replaceJsonPlaceholder(JsonNode node, String key, String oldVal, String newVal) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            if (obj.has(key) && obj.get(key).isTextual() && oldVal.equals(obj.get(key).asText())) {
                obj.put(key, newVal);
            }
            obj.elements().forEachRemaining(child -> replaceJsonPlaceholder(child, key, oldVal, newVal));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> replaceJsonPlaceholder(child, key, oldVal, newVal));
        }
    }

    private void replaceViewInitApi(JsonNode node, String viewApi) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            if (obj.has("initApi") && obj.get("initApi").isObject()) {
                ObjectNode initApi = (ObjectNode) obj.get("initApi");
                if ("http://".equals(initApi.path("url").asText())) {
                    initApi.put("url", viewApi);
                    initApi.put("method", "get");
                }
            }
            obj.elements().forEachRemaining(child -> replaceViewInitApi(child, viewApi));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> replaceViewInitApi(child, viewApi));
        }
    }

    private void replaceActionAjax(JsonNode node, String deleteApi) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            if ("ajax".equals(obj.path("actionType").asText())) {
                obj.put("api", "delete:" + deleteApi);
            }
            obj.elements().forEachRemaining(child -> replaceActionAjax(child, deleteApi));
        } else if (node.isArray()) {
            node.elements().forEachRemaining(child -> replaceActionAjax(child, deleteApi));
        }
    }

    private void createDefaultPages(String tableName, String tableComment, Long modelId) {
        String baseName = (tableComment == null || tableComment.isEmpty()) ? tableName : tableComment;

        String addApi = "/lowCode/data/" + modelId;
        String editApi = "/lowCode/data/" + modelId + "/${id}";
        String viewApi = "/lowCode/data/" + modelId + "/${id}";
        String listApi = "/lowCode/data/" + modelId + "/list";
        String deleteApi = "/lowCode/data/" + modelId + "/${ids}";

        ObjectMapper mapper = new ObjectMapper();

        try {
            // 1. 新增表单
            SysLcPage addPage = new SysLcPage();
            addPage.setPageName(baseName + "新增表单");
            addPage.setPagePath(tableName + "/add");
            addPage.setPageCode(tableName + "_add");
            addPage.setPageType("form");
            addPage.setModelId(modelId);

            JsonNode addNode = mapper.valueToTree(AmisSchemaTemplates.ADD_FORM_SCHEMA_MAP);
            replaceJsonPlaceholder(addNode, "url", "http://", "post:" + addApi);
            replaceJsonPlaceholder(addNode, "receiver", "url", "/lowCode/file/upload/" + modelId);
            replaceJsonPlaceholder(addNode, "source", "url", "get:/lowCode/category/tree");

            addPage.setSchema(mapper.writeValueAsString(addNode));
            addPage.setStatus(1);
            addPage.setCreateTime(DateUtils.getNowDate());
            sysLcPageMapper.insert(addPage);

            // 2. 修改表单
            SysLcPage editPage = new SysLcPage();
            editPage.setPageName(baseName + "修改表单");
            editPage.setPagePath(tableName + "/edit");
            editPage.setPageCode(tableName + "_edit");
            editPage.setPageType("form");
            editPage.setModelId(modelId);

            JsonNode editNode = mapper.valueToTree(AmisSchemaTemplates.EDIT_FORM_SCHEMA_MAP);
            replaceJsonPlaceholder(editNode, "initApi", "http://", "get:" + viewApi);
            replaceJsonPlaceholder(editNode, "url", "http://", "put:" + editApi);
            replaceJsonPlaceholder(editNode, "receiver", "url", "/lowCode/file/upload/" + modelId);
            replaceJsonPlaceholder(editNode, "source", "url", "get:/lowCode/category/tree");

            editPage.setSchema(mapper.writeValueAsString(editNode));
            editPage.setStatus(1);
            editPage.setCreateTime(DateUtils.getNowDate());
            sysLcPageMapper.insert(editPage);

            // 3. 查看表单
            SysLcPage viewPage = new SysLcPage();
            viewPage.setPageName(baseName + "查看表单");
            viewPage.setPagePath(tableName + "/view");
            viewPage.setPageCode(tableName + "_view");
            viewPage.setPageType("form");
            viewPage.setModelId(modelId);

            JsonNode viewNode = mapper.valueToTree(AmisSchemaTemplates.VIEW_FORM_SCHEMA_MAP);
            replaceViewInitApi(viewNode, viewApi);
            replaceJsonPlaceholder(viewNode, "receiver", "url", "/lowCode/file/upload/" + modelId);
            replaceJsonPlaceholder(viewNode, "source", "url", "get:/lowCode/category/tree");

            viewPage.setSchema(mapper.writeValueAsString(viewNode));
            viewPage.setStatus(1);
            viewPage.setCreateTime(DateUtils.getNowDate());
            sysLcPageMapper.insert(viewPage);

            // 4. 列表页
            SysLcPage listPage = new SysLcPage();
            listPage.setPageName(baseName + "列表页");
            listPage.setPagePath(tableName + "/list");
            listPage.setPageCode(tableName + "_list");
            listPage.setPageType("list");
            listPage.setModelId(modelId);

            JsonNode listNode = mapper.valueToTree(AmisSchemaTemplates.LIST_PAGE_SCHEMA_MAP);
            replaceJsonPlaceholder(listNode, "url", "http://", "get:" + listApi);
            replaceActionAjax(listNode, deleteApi);
            replaceJsonPlaceholder(listNode, "source", "url", "get:/lowCode/category/tree");

            listPage.setSchema(mapper.writeValueAsString(listNode));
            listPage.setStatus(1);
            listPage.setCreateTime(DateUtils.getNowDate());
            sysLcPageMapper.insert(listPage);
        } catch (Exception e) {
            throw new RuntimeException("生成默认页面失败", e);
        }
    }

    private SysLcModelColumn buildDefaultColumn(Long tableId, String columnName, String columnComment,
            String columnType, String componentType, int isRequired, String columnCategory) {
        SysLcModelColumn col = new SysLcModelColumn();
        col.setTableId(tableId);
        col.setColumnName(columnName);
        col.setColumnComment(columnComment);
        col.setColumnType(columnType);
        col.setComponentType(componentType);
        col.setIsRequired(isRequired);
        col.setIsList(0);
        col.setIsQuery(0);
        col.setCreateTime(DateUtils.getNowDate());
        col.setColumnCategory(columnCategory);
        return col;
    }

    @Override
    public int updateModelTable(SysLcModelTable modelTable) {
        // tableName 不允许被修改，清理掉防止前端越权传参
        modelTable.setTableName(null);
        return sysLcModelTableMapper.updateSysLcModelTable(modelTable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertModelColumn(SysLcModelColumn modelColumn) {
        // 1. 获取模型表信息以拿到物理表名
        SysLcModelTable table = sysLcModelTableMapper.selectById(modelColumn.getTableId());
        if (table == null) {
            throw new com.huidiandian.common.exception.ServiceException("新增字段失败，关联的模型表不存在");
        }

        // 2. 校验列名冲突
        SysLcModelColumn existCol = sysLcModelColumnMapper.selectByTableIdAndColumnName(modelColumn.getTableId(),
                modelColumn.getColumnName());
        if (existCol != null) {
            throw new com.huidiandian.common.exception.ServiceException("新增字段失败，该表下已存在同名物理字段");
        }

        modelColumn.setCreateTime(DateUtils.getNowDate());
        int rows = sysLcModelColumnMapper.insertSysLcModelColumn(modelColumn);

        // 3. 执行物理加列操作 (DDL)
        // 同样注意：执行 DDL 会导致前面 insert 记录的隐式提交。
        // 在该方法中，insert 元数据与 add physical column 的一致性由 DDL 顺序保证。
        sysLcModelColumnMapper.addPhysicalColumn(table.getTableName(), modelColumn.getColumnName(),
                modelColumn.getColumnType(), modelColumn.getColumnComment());

        return rows;
    }

    @Override
    public int updateModelColumn(SysLcModelColumn modelColumn) {
        return sysLcModelColumnMapper.updateSysLcModelColumn(modelColumn);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteModelTableById(Long id) {
        // 逻辑删除模型表的同时联动逻辑删除它管理的所有字段定义
        List<SysLcModelColumn> columns = sysLcModelColumnMapper.selectByTableId(id);
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                sysLcModelColumnMapper.deleteById(col.getId());
            }
        }
        return sysLcModelTableMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteModelColumnById(Long id) {
        SysLcModelColumn modelColumn = sysLcModelColumnMapper.selectById(id);
        if (modelColumn == null) {
            return 0;
        }

        // 1. 权限校验：只能删除业务字段
        if ("default".equals(modelColumn.getColumnCategory())) {
            throw new com.huidiandian.common.exception.ServiceException("删除失败，系统默认字段不允许删除");
        }

        // 2. 逻辑删除元数据（不再执行物理 DDL 操作）
        return sysLcModelColumnMapper.deleteById(id);
    }
}
