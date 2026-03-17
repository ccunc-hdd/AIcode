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
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.PinyinUtils;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.huidiandian.common.core.domain.entity.SysDictData;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.system.service.ISysDictDataService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 低代码模型接口实现类
 */
@Service
public class SysLcModelServiceImpl implements ISysLcModelService {

    private static final Logger log = LoggerFactory.getLogger(SysLcModelServiceImpl.class);

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private RedisCache redisCache;

    @Resource
    private ISysCategoryTreeService categoryTreeService;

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
        // 如果 tableName 为空，使用 moduleName 的首字母缩写
        if (StringUtils.isEmpty(modelTable.getTableName())) {
            if (StringUtils.isNotEmpty(modelTable.getModuleName())) {
                modelTable.setTableName("lc_" +PinyinUtils.getStrFirstSpell(modelTable.getModuleName().trim()));
            } else {
                throw new com.huidiandian.common.exception.ServiceException("新增模型失败，模块名称或表名不能为空");
            }
        }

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
        // tableId, name, comment, dbType, component, isRequired, category, sort,
        // isQuery, isList, isInsert, isEdit, isDetail, isExport, isImport
        defaultColumns.add(buildDefaultColumn(tableId, "id", "主键",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 1, "default", 1, 0, 0, 0, 0, 0,
                0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "title", "标题",
                amisToMysqlMap.getOrDefault("input-text", "varchar(255)"), "input-text", 0, "business", 2, 1, 1, 1, 1,
                1, 1, 1));
        defaultColumns.add(buildDefaultColumn(tableId, "summary", "摘要",
                amisToMysqlMap.getOrDefault("textarea", "varchar(1000)"), "textarea", 0, "business", 3, 0, 1, 1, 1, 1,
                1, 1));
        SysLcModelColumn cagetoryColumn = buildDefaultColumn(tableId, "category_id", "类别",
                amisToMysqlMap.getOrDefault("nested-select", "bigint"), "nested-select", 0, "business", 4, 0, 1, 1, 1,
                1, 1, 1);
        cagetoryColumn.setSourceUrl("/system/categoryTree/tree?categoryType=" + modelTable.getTableName() + "_"
                + cagetoryColumn.getColumnName());
        defaultColumns.add(cagetoryColumn);
        SysLcModelColumn attachmentColumn = buildDefaultColumn(tableId, "attachment", "附件",
                amisToMysqlMap.getOrDefault("input-file", "varchar(1000)"), "input-file", 0, "business", 5, 0, 1, 1, 1,
                1, 1, 1);
        attachmentColumn.setSourceUrl("/lowCode/file/upload/" + tableId);
        defaultColumns.add(attachmentColumn);
        defaultColumns.add(buildDefaultColumn(tableId, "user_id", "创建者id",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 0, "default", 6, 0, 0, 0, 0, 0,
                0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "dept_id", "创建者所在部门id",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 0, "default", 7, 0, 0, 0, 0, 0,
                0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "unit_id", "创建者所在单位id",
                amisToMysqlMap.getOrDefault("input-number", "bigint"), "input-number", 0, "default", 8, 0, 0, 0, 0, 0,
                0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "create_time", "创建时间",
                amisToMysqlMap.getOrDefault("input-date", "date"), "input-date", 0, "default", 9, 0, 0, 0,
                0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "update_time", "修改时间",
                amisToMysqlMap.getOrDefault("input-date", "date"), "input-date", 0, "default", 10, 0, 0, 0,
                0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "audit_status", "数据审核状态",
                amisToMysqlMap.getOrDefault("input-text", "varchar(32)"), "input-text", 0, "default", 11, 0, 0, 0, 0, 0,
                0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "flow_key", "工作流key",
                amisToMysqlMap.getOrDefault("input-text", "varchar(128)"), "input-text", 0, "default", 12, 0, 0, 0, 0,
                0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "del_flag", "逻辑删除标识",
                amisToMysqlMap.getOrDefault("input-text", "char(1)"), "input-text", 0, "default", 13, 0, 0, 0, 0, 0, 0,
                0));

        for (SysLcModelColumn col : defaultColumns) {
            sysLcModelColumnMapper.insertSysLcModelColumn(col);
        }

        // 3. 自动生成配套的分类树数据
        initModelCategoryTree(modelTable, cagetoryColumn);

        // 4. 自动表单配置页。
        createFormPages(modelTable);

        // 5. 调用 Mapper 在 MySQL 物理数据库中真实创建一张数据表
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

    private void createFormPages(SysLcModelTable modelTable) {
        String baseName = (modelTable.getTableComment() == null || modelTable.getTableComment().isEmpty())
                ? modelTable.getTableName()
                : modelTable.getTableComment();

        try {
            SysLcPage formPage = new SysLcPage();
            formPage.setPageName(baseName + "表单");
            formPage.setPagePath(modelTable.getTableName() + "/form");
            formPage.setPageCode(modelTable.getTableName() + "_form");
            formPage.setPageType("form");
            formPage.setModelId(modelTable.getId());
            List<SysLcModelColumn> columns = sysLcModelColumnMapper.selectByTableId(modelTable.getId());
            List<Map<String, Object>> amisColumns = columns.stream()
                    .filter(c -> Integer.valueOf(1).equals(c.getIsInsert()))
                    .map(c -> convertColumnToAmisObject(c))
                    .collect(Collectors.toList());
            Map<String, Object> formPageSchema = AmisSchemaTemplates.getFormPageSchema(modelTable.getId(),
                    amisColumns);

            formPage.setSchema(JSON.toJSONString(formPageSchema));
            formPage.setStatus(0);
            formPage.setCreateTime(DateUtils.getNowDate());
            sysLcPageMapper.insert(formPage);

        } catch (Exception e) {
            throw new RuntimeException("生成默认页面失败", e);
        }
    }

    private SysLcModelColumn buildDefaultColumn(Long tableId, String columnName, String columnComment,
            String columnType, String componentType, int isRequired, String columnCategory, int sortOrder,
            int isQuery, int isList, int isInsert, int isEdit, int isDetail, int isExport, int isImport) {
        SysLcModelColumn col = new SysLcModelColumn();
        col.setTableId(tableId);
        col.setColumnName(columnName);
        col.setColumnComment(columnComment);
        col.setColumnType(columnType);
        col.setComponentType(componentType);
        col.setIsRequired(isRequired);
        col.setIsList(isList);
        col.setIsQuery(isQuery);
        col.setIsInsert(isInsert);
        col.setIsEdit(isEdit);
        col.setIsDetail(isDetail);
        col.setIsExport(isExport);
        col.setIsImport(isImport);
        col.setCreateTime(DateUtils.getNowDate());
        col.setColumnCategory(columnCategory);
        col.setSortOrder(sortOrder);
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

        if (modelColumn.getSortOrder() == null) {
            int maxOrder = sysLcModelColumnMapper.selectMaxSortOrder(modelColumn.getTableId());
            modelColumn.setSortOrder(maxOrder + 1);
        }

        // 如果 columnType 为空，根据 componentType 匹配对应的物理类型
        if (StringUtils.isEmpty(modelColumn.getColumnType())) {
            Map<String, String> typeMap = getAmisToMysqlTypeMap();
            String matchedType = typeMap.get(modelColumn.getComponentType());
            if (StringUtils.isNotEmpty(matchedType)) {
                modelColumn.setColumnType(matchedType);
            } else {
                // 默认兜底类型
                modelColumn.setColumnType("VARCHAR(255)");
            }
        }

        modelColumn.setCreateTime(DateUtils.getNowDate());
        // 选择类字段配置获取数据的接口
        if (AmisSchemaTemplates.REMOTE_DATA_COMPONENTS.contains(modelColumn.getComponentType())) {
            initModelCategoryTree(table, modelColumn);
            modelColumn.setSourceUrl("/system/categoryTree/tree?categoryType=" + table.getTableName() + "_"
                    + modelColumn.getColumnName());
        }
        int rows = sysLcModelColumnMapper.insertSysLcModelColumn(modelColumn);

        // 3. 执行物理加列操作 (DDL)
        // 同样注意：执行 DDL 会导致前面 insert 记录的隐式提交。
        // 在该方法中，insert 元数据与 add physical column 的一致性由 DDL 顺序保证。
        String columnType = modelColumn.getColumnType();
        if ("VARCHAR".equalsIgnoreCase(columnType)) {
            columnType = "VARCHAR(255)";
        }
        sysLcModelColumnMapper.addPhysicalColumn(table.getTableName(), modelColumn.getColumnName(),
                columnType, modelColumn.getColumnComment());

        // 4. 将新加的字段拼接到页面类别为form的页面配置项中
        syncColumnToPages(modelColumn);

        return rows;
    }

    /**
     * 将新加的列同步到与之关联的 'form' 类型页面的 schema 中
     */
    private void syncColumnToPages(SysLcModelColumn modelColumn) {
        SysLcPage queryPage = new SysLcPage();
        queryPage.setModelId(modelColumn.getTableId());
        queryPage.setPageType("form");
        List<SysLcPage> pages = sysLcPageMapper.selectList(queryPage);
        if (pages == null || pages.isEmpty()) {
            return;
        }
        String type = modelColumn.getComponentType();
        for (SysLcPage page : pages) {
            String schemaStr = page.getSchema();
            if (schemaStr == null || schemaStr.isEmpty()) {
                continue;
            }

            try {
                JSONObject schemaObj = JSON.parseObject(schemaStr);
                // 查找 body 节点。根据 AmisSchemaTemplates，form 页面通常是 { "type": "page", "body": [...]
                // }
                JSONArray body = schemaObj.getJSONArray("body");
                if (body != null) {
                    JSONObject newComp = new JSONObject();
                    newComp.put("type", modelColumn.getComponentType());
                    newComp.put("label", modelColumn.getColumnComment());
                    newComp.put("name", modelColumn.getColumnName());
                    newComp.put("id", AmisSchemaTemplates.id());
                    if (modelColumn.getIsRequired() != null && modelColumn.getIsRequired() == 1) {
                        newComp.put("required", true);
                    }

                    // 下列组件类型支持远程数据源配置
                    if (AmisSchemaTemplates.REMOTE_DATA_COMPONENTS.contains(type)) {

                        if (StringUtils.isNotEmpty(modelColumn.getSourceUrl())) {
                            newComp.put("source", AmisSchemaTemplates.fullApi(modelColumn.getSourceUrl(), "get"));
                        }
                        if (StringUtils.isNotEmpty(modelColumn.getLabelField())) {
                            newComp.put("labelField", modelColumn.getLabelField());
                        }
                        if (StringUtils.isNotEmpty(modelColumn.getValueField())) {
                            newComp.put("valueField", modelColumn.getValueField());
                        }
                    }

                    if (AmisSchemaTemplates.UPLOAD_COMPONENTS.contains(modelColumn.getComponentType())) {
                        newComp.put("receiver", AmisSchemaTemplates
                                .fullApi("/lowCode/file/upload/" + modelColumn.getTableId(), "post"));
                        newComp.put("uploadType", "fileReceptor");
                    }

                    if (AmisSchemaTemplates.DATE_FORMAT_COMPONENTS.contains(modelColumn.getComponentType())) {
                        newComp.put("valueFormat", modelColumn.getDateFormat());
                        newComp.put("valueFormat", modelColumn.getDateFormat());
                    }
                    body.add(newComp);
                    page.setSchema(JSON.toJSONString(schemaObj));
                    sysLcPageMapper.update(page);
                }
            } catch (Exception e) {
                log.error("同步字段到表单页面异常", e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateModelColumn(SysLcModelColumn modelColumn) {
        int rows = sysLcModelColumnMapper.updateSysLcModelColumn(modelColumn);
        // 如果是选择类字段，同步更新分类树
        if (StringUtils.isNotEmpty(modelColumn.getOptions()) && AmisSchemaTemplates.REMOTE_DATA_COMPONENTS.contains(modelColumn.getComponentType())) {
            syncCategoryTreeNodes(modelColumn);
        }
        return rows;
    }

    /**
     * 同步分类树节点：增量更新
     */
    private void syncCategoryTreeNodes(SysLcModelColumn modelColumn) {
        SysLcModelTable table = sysLcModelTableMapper.selectById(modelColumn.getTableId());
        if (table == null) return;

        String targetCategoryType = table.getTableName() + "_" + modelColumn.getColumnName();
        // 1. 查找根节点并修改名称为字段名
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(targetCategoryType);
        query.setParentId(null); // 此处视具体树结构而定，根据 init 方法，中间根节点 parentId 是 formNode.id
        // 我们通过 categoryType 筛选出一级节点（即 categoryType 为 表名_字段名 的节点中 parentId 较大的那个，或者直接查 parentId 关联）
        // 更稳妥的方式是：根据 categoryType 查出所有节点，parentId 为 0 的(非本类)排除，本类中 parentId 指向 formNode 的是根
        List<SysCategoryTree> allNodes = categoryTreeService.selectSysCategoryTreeList(query);
        if (allNodes == null || allNodes.isEmpty()) return;

        // 查找 parentId 极其 parentNode 的逻辑比较复杂，我们简单通过 categoryType 定位
        // 根据 initModelCategoryTree，typeNode 是根，其 nodeName 是 "字段名分类"
        SysCategoryTree typeNode = null;
        List<SysCategoryTree> subNodes = new ArrayList<>();
        
        // 找到没有被其他本类节点作为 parent 的可能不是好办法。
        // 直接找 ParentId 最小的那个作为 typeNode (根)
        for (SysCategoryTree node : allNodes) {
             boolean isRoot = true;
             for(SysCategoryTree other : allNodes) {
                 if (node.getParentId() != null && node.getParentId().equals(other.getId())) {
                     isRoot = false;
                     break;
                 }
             }
             if (isRoot) {
                 typeNode = node;
             } else {
                 subNodes.add(node);
             }
        }

        if (typeNode != null) {
            typeNode.setNodeName(modelColumn.getColumnComment() + "分类");
            categoryTreeService.updateSysCategoryTree(typeNode);

            // 2. 增量更新子节点
            String[] options = modelColumn.getOptions().split(",");
            subNodes.sort((a, b) -> (a.getOrderNum() == null ? 0 : a.getOrderNum()) - (b.getOrderNum() == null ? 0 : b.getOrderNum()));
            
            for (int i = 0; i < options.length; i++) {
                String optName = options[i].trim();
                if (StringUtils.isEmpty(optName)) continue;

                if (i < subNodes.size()) {
                    // 修改现有
                    SysCategoryTree existing = subNodes.get(i);
                    existing.setNodeName(optName);
                    categoryTreeService.updateSysCategoryTree(existing);
                } else {
                    // 新增
                    SysCategoryTree newNode = new SysCategoryTree();
                    newNode.setNodeName(optName);
                    newNode.setCategoryType(targetCategoryType);
                    newNode.setParentId(typeNode.getId());
                    newNode.setStatus("0");
                    newNode.setOrderNum(i + 1);
                    categoryTreeService.insertSysCategoryTree(newNode);
                }
            }
        }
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSaveModelColumn(List<SysLcModelColumn> columns) {
        if (columns == null || columns.isEmpty()) {
            return;
        }

        for (SysLcModelColumn column : columns) {
            if (column.getId() != null) {
                // 修改逻辑
                column.setUpdateTime(DateUtils.getNowDate());
                updateModelColumn(column);
            } else {
                // 新增逻辑
                // 如果列名为空，根据列注释生成拼音
                if (StringUtils.isEmpty(column.getColumnName())) {
                    if (StringUtils.isNotEmpty(column.getColumnComment())) {
                        column.setColumnName(PinyinUtils.getStrFirstSpell(column.getColumnComment().trim()));
                    } else {
                        continue;
                    }
                }
                insertModelColumn(column);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateModelColumnSort(List<SysLcModelColumn> columns) {
        if (columns == null || columns.isEmpty()) {
            return;
        }
        for (SysLcModelColumn column : columns) {
            SysLcModelColumn updateCol = new SysLcModelColumn();
            updateCol.setId(column.getId());
            updateCol.setSortOrder(column.getSortOrder());
            updateCol.setUpdateTime(DateUtils.getNowDate());
            sysLcModelColumnMapper.updateSysLcModelColumn(updateCol);
        }
    }

    @Override
    public void initModelCategoryTree(SysLcModelTable modelTable, SysLcModelColumn modelColumn) {
        String baseName = (modelTable.getModuleName() == null || modelTable.getModuleName().isEmpty())
                ? modelTable.getTableName()
                : modelTable.getModuleName();
        String moduleColumnType = "module_column_type";
        SysCategoryTree moduleParent = new SysCategoryTree();
        moduleParent.setCategoryType(moduleColumnType);
        List<SysCategoryTree> parents = categoryTreeService.selectSysCategoryTreeList(moduleParent);
        Long parentId = 0L;
        if (parents != null && !parents.isEmpty()) {
            parentId = parents.get(0).getId();
        }

        // 创建表单名称节点
        SysCategoryTree formNode = new SysCategoryTree();
        formNode.setNodeName(baseName);
        formNode.setCategoryType(moduleColumnType);
        formNode.setParentId(parentId);
        formNode.setStatus("0");
        formNode.setOrderNum(0);
        categoryTreeService.insertSysCategoryTree(formNode);

        // 在表单节点下创建一个“类别分类”中间节点
        String targetCategoryType = modelTable.getTableName() + "_" + modelColumn.getColumnName();
        SysCategoryTree typeNode = new SysCategoryTree();
        typeNode.setNodeName(modelColumn.getColumnComment() + "分类");
        typeNode.setCategoryType(targetCategoryType);
        typeNode.setParentId(formNode.getId());
        typeNode.setStatus("0");
        typeNode.setOrderNum(0);
        categoryTreeService.insertSysCategoryTree(typeNode);

        // 在“类别分类”节点下创建分类数据
        if (StringUtils.isNotEmpty(modelColumn.getOptions())) {
            String[] options = modelColumn.getOptions().split(",");
            for (int i = 0; i < options.length; i++) {
                String opt = options[i].trim();
                if (StringUtils.isEmpty(opt)) {
                    continue;
                }
                SysCategoryTree cat = new SysCategoryTree();
                cat.setNodeName(opt);
                cat.setCategoryType(targetCategoryType);
                cat.setParentId(typeNode.getId());
                cat.setStatus("0");
                cat.setOrderNum(i + 1);
                categoryTreeService.insertSysCategoryTree(cat);
            }
        } else {
            // 如果 options 为空，保留原有的两个空分类作为示例
            SysCategoryTree cat1 = new SysCategoryTree();
            cat1.setNodeName("分类1");
            cat1.setCategoryType(targetCategoryType);
            cat1.setParentId(typeNode.getId());
            cat1.setStatus("0");
            cat1.setOrderNum(1);
            categoryTreeService.insertSysCategoryTree(cat1);

            SysCategoryTree cat2 = new SysCategoryTree();
            cat2.setNodeName("分类2");
            cat2.setCategoryType(targetCategoryType);
            cat2.setParentId(typeNode.getId());
            cat2.setStatus("0");
            cat2.setOrderNum(2);
            categoryTreeService.insertSysCategoryTree(cat2);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void generateDefaultPages(Long modelId) {
        SysLcModelTable model = sysLcModelTableMapper.selectById(modelId);
        if (model == null) {
            throw new RuntimeException("模型不存在");
        }

        List<SysLcModelColumn> columns = sysLcModelColumnMapper.selectByTableId(modelId);
        String categoryType = model.getTableName() + "_category_id";

        // 定义要生成的页面类型
        Map<String, String> pageTypes = new HashMap<>();
        pageTypes.put("list", "列表");
        pageTypes.put("add", "新增");
        pageTypes.put("edit", "编辑");
        pageTypes.put("view", "详情");

        for (Map.Entry<String, String> entry : pageTypes.entrySet()) {
            String type = entry.getKey();
            String typeName = entry.getValue();

            // 生成 Schema
            Map<String, Object> schemaMap;
            List<Map<String, Object>> amisColumns;

            switch (type) {
                case "add":
                    amisColumns = columns.stream()
                            .filter(c -> Integer.valueOf(1).equals(c.getIsInsert())
                                    && "business".equals(c.getColumnCategory()))
                            .map(c -> convertColumnToAmisObject(c))
                            .collect(Collectors.toList());
                    schemaMap = AmisSchemaTemplates.getAddPageSchema(modelId, amisColumns);
                    break;
                case "edit":
                    amisColumns = columns.stream()
                            .filter(c -> Integer.valueOf(1).equals(c.getIsEdit())
                                    && "business".equals(c.getColumnCategory()))
                            .map(c -> convertColumnToAmisObject(c))
                            .collect(Collectors.toList());
                    schemaMap = AmisSchemaTemplates.getEditPageSchema(modelId, amisColumns);
                    break;
                case "view":
                    amisColumns = columns.stream()
                            .filter(c -> Integer.valueOf(1).equals(c.getIsDetail())
                                    && "business".equals(c.getColumnCategory()))
                            .map(c -> convertColumnToAmisObject(c))
                            .collect(Collectors.toList());
                    schemaMap = AmisSchemaTemplates.getViewPageSchema(modelId, amisColumns);
                    break;
                default:
                    // 列表页
                    List<Map<String, Object>> queryColumns = columns.stream()
                            .filter(c -> Integer.valueOf(1).equals(c.getIsQuery())
                                    && "business".equals(c.getColumnCategory())
                                    && !"category_id".equals(c.getColumnName()))
                            .map(c -> convertColumnToAmisObject(c))
                            .collect(Collectors.toList());
                    amisColumns = columns.stream()
                            .filter(c -> Integer.valueOf(1).equals(c.getIsList())
                                    && "business".equals(c.getColumnCategory()))
                            .map(c -> convertColumnToAmisObject(c))
                            .collect(Collectors.toList());
                    schemaMap = AmisSchemaTemplates.getListPageSchema(modelId, categoryType, queryColumns, amisColumns);
                    break;
            }

            String schemaJson = JSON.toJSONString(schemaMap);

            // 查找是否已有该类型的默认页面
            SysLcPage query = new SysLcPage();
            query.setModelId(modelId);
            query.setPageType(type);
            List<SysLcPage> existingPages = sysLcPageMapper.selectList(query);

            if (existingPages != null && !existingPages.isEmpty()) {
                // 更新现有页面
                SysLcPage page = existingPages.get(0);
                page.setSchema(schemaJson);
                page.setUpdateTime(DateUtils.getNowDate());
                sysLcPageMapper.update(page);
            } else {
                // 创建新页面
                SysLcPage page = new SysLcPage();
                page.setModelId(modelId);
                page.setPageType(type);
                page.setPageName(model.getTableComment() + typeName);
                page.setPagePath(model.getTableName() + "/" + type);
                page.setPageCode(model.getTableName() + "_" + type);
                page.setSchema(schemaJson);
                page.setStatus(1);
                page.setCreateTime(DateUtils.getNowDate());
                sysLcPageMapper.insert(page);
            }
        }

        // 清除缓存
        redisCache.deleteObject("lc:model:" + modelId);
    }

    /**
     * 将模型列转换为 AMIS 配置对象
     */
    private Map<String, Object> convertColumnToAmisObject(SysLcModelColumn col) {
        Map<String, Object> item = new HashMap<>();

        // 1. 基础映射
        item.put("name", col.getColumnName());
        item.put("label", col.getColumnComment());
        item.put("type", col.getComponentType());
        item.put("required", Integer.valueOf(1).equals(col.getIsRequired()));

        // 2. 业务逻辑增强：远程数据源
        if (AmisSchemaTemplates.REMOTE_DATA_COMPONENTS.contains(col.getComponentType())) {
            if (StringUtils.isNotEmpty(col.getSourceUrl())) {
                item.put("source", AmisSchemaTemplates.fullApi(col.getSourceUrl(), "get"));
            }
            if (StringUtils.isNotEmpty(col.getLabelField())) {
                item.put("labelField", col.getLabelField());
            }
            if (StringUtils.isNotEmpty(col.getValueField())) {
                item.put("valueField", col.getValueField());
            }
        }

        // 4. 处理日期格式
        if (StringUtils.isNotEmpty(col.getDateFormat())) {
            item.put("valueFormat", col.getDateFormat());
            item.put("displayFormat", col.getDateFormat());
        }

        // 5. 处理特殊接收者
        if ("input-file".equals(col.getComponentType()) || "input-image".equals(col.getComponentType())) {
            item.put("receiver", AmisSchemaTemplates.fullApi(col.getSourceUrl(), "post"));
            item.put("uploadType", "fileReceptor");
        }

        return item;
    }

    @Override
    public List<Map<String, Object>> selectModelColumnAmisList(SysLcModelColumn modelColumn) {
        List<SysLcModelColumn> list = sysLcModelColumnMapper.selectListWithParam(modelColumn);
        return list.stream()
                .map(c -> convertColumnToAmisObject(c))
                .collect(Collectors.toList());
    }
}
