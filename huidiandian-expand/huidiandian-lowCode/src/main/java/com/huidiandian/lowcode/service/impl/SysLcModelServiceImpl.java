package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.PinyinUtils;

import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.system.service.ISysDictDataService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;

import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.lowcode.domain.vo.SysLcColumnVo;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class SysLcModelServiceImpl implements ISysLcModelService {

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    @Resource
    private SysLcPageSourceMapper sysLcPageSourceMapper;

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
    @Cacheable(value = "lcModelColumn", key = "#tableId")
    public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
        return sysLcModelColumnMapper.selectByTableId(tableId);
    }

    @Override
    public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable) {
        return sysLcModelTableMapper.selectListWithParam(sysLcModelTable);
    }

    @Override
    public List<SysLcModelColumn> selectModelColumnListWithParam(SysLcModelColumn sysLcModelColumn) {
        if (sysLcModelColumn.getTableId() == null && StringUtils.isNotEmpty(sysLcModelColumn.getTableName())) {
            SysLcModelTable table = sysLcModelTableMapper.selectByTableName(sysLcModelColumn.getTableName());
            if (table != null) {
                sysLcModelColumn.setTableId(table.getId());
            } else {
                return new ArrayList<>();
            }
        }
        return sysLcModelColumnMapper.selectListWithParam(sysLcModelColumn);
    }

    @Override
    @Cacheable(value = "lcModelTable", key = "#id")
    public SysLcModelTable getModelTableById(Long id) {
        return sysLcModelTableMapper.selectById(id);
    }

    @Override
    @Cacheable(value = "lcModelTableByName", key = "#tableName")
    public SysLcModelTable getModelTableByTableName(String tableName) {
        return sysLcModelTableMapper.selectByTableName(tableName);
    }

    @Override
    public SysLcModelColumn getModelColumnById(Long id) {
        return sysLcModelColumnMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"lcModelTable", "lcModelColumn", "lcModelTableByName"}, allEntries = true)
    public int insertModelTable(SysLcModelTable modelTable) {
        // 如果 tableName 为空，使用 moduleName 的首字母缩写
        if (StringUtils.isEmpty(modelTable.getTableName())) {
            if (StringUtils.isNotEmpty(modelTable.getModuleName())) {
                modelTable.setTableName("lc_" + PinyinUtils.getStrFirstSpell(modelTable.getModuleName().trim()));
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
        modelTable.setTableCategory("business");
        int rows = sysLcModelTableMapper.insertSysLcModelTable(modelTable);

        // 当模型表数据记录插入成功后，即得到新生成的主键 id
        Long tableId = modelTable.getId();

        // 1. 保留变量以便最后一步创建物理表
        String tableName = modelTable.getTableName();
        String tableComment = modelTable.getTableComment() != null ? modelTable.getTableComment() : "";

        // 2. 将这些默认字段的信息补充写入 sys_lc_model_column 字段模型维护表
        List<SysLcModelColumn> defaultColumns = new ArrayList<>();
        // tableId, name, comment, dbType, component, isRequired, category, sort,
        // isQuery, isList, isInsert, isEdit, isDetail, isExport, isImport
        defaultColumns.add(buildDefaultColumn(tableId, "id", "主键", "BIGINT", "input-number", 1, "default", 1, 0, 0, 0,
                0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "title", "标题", "VARCHAR(255)", "input", 0, "business", 2, 1, 1,
                1, 1, 1, 1, 1));
        defaultColumns.add(buildDefaultColumn(tableId, "summary", "摘要", "VARCHAR(1000)", "textarea", 0, "business", 3,
                0, 1, 1, 1, 1, 1, 1));
        SysLcModelColumn cagetoryColumn = buildDefaultColumn(tableId, "category_id", "类别", "BIGINT", "cascader", 0,
                "business", 4, 0, 1, 1, 1, 1, 1, 1);
        defaultColumns.add(cagetoryColumn);
        SysLcModelColumn attachmentColumn = buildDefaultColumn(tableId, "attachment", "附件", "VARCHAR(1000)", "upload",
                0, "business", 5, 0, 1, 1, 1, 1, 1, 1);
        defaultColumns.add(attachmentColumn);
        defaultColumns.add(buildDefaultColumn(tableId, "user_id", "创建者id", "BIGINT", "input-number", 0, "default", 6, 0,
                0, 0, 0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "dept_id", "创建者所在部门id", "BIGINT", "input-number", 0, "default",
                7, 0, 0, 0, 0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "unit_id", "创建者所在单位id", "BIGINT", "input-number", 0, "default",
                8, 0, 0, 0, 0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "create_time", "创建时间", "DATETIME", "date-picker", 0, "default",
                9, 0, 0, 0, 0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "update_time", "修改时间", "DATETIME", "date-picker", 0, "default",
                10, 0, 0, 0, 0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "audit_status", "数据审核状态", "VARCHAR(32)", "input", 0, "default",
                11, 0, 0, 0, 0, 0, 0, 0));
        defaultColumns.add(buildDefaultColumn(tableId, "del_flag", "逻辑删除标识", "CHAR(1)", "input", 0, "default", 12, 0, 0,
                0, 0, 0, 0, 0));

        for (SysLcModelColumn col : defaultColumns) {
            sysLcModelColumnMapper.insertSysLcModelColumn(col);
        }

        // 3. 自动生成配套的分类树数据
        initModelCategoryTree(modelTable, cagetoryColumn);

        // 4. 调用 Mapper 在 MySQL 物理数据库中真实创建一张数据表
        sysLcModelTableMapper.createPhysicalTable(tableName, tableComment);

        return rows;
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
    @CacheEvict(value = {"lcModelTable", "lcModelTableByName"}, allEntries = true)
    public int updateModelTable(SysLcModelTable modelTable) {
        // tableName 不允许被修改，清理掉防止前端越权传参
        modelTable.setTableName(null);
        return sysLcModelTableMapper.updateSysLcModelTable(modelTable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", key = "#modelColumn.tableId")
    public int insertModelColumn(SysLcModelColumn modelColumn) {
        // 0. 业务逻辑校验
        validateModelColumn(modelColumn);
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

        // 如果 columnType 为空，默认兜底类型
        if (StringUtils.isEmpty(modelColumn.getColumnType())) {
            modelColumn.setColumnType("VARCHAR(255)");
        }

        modelColumn.setCreateTime(DateUtils.getNowDate());
        // 选择类字段配置获取数据的接口
        if (LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(modelColumn.getComponentType())) {
            initModelCategoryTree(table, modelColumn);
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

        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", key = "#modelColumn.tableId")
    public int updateModelColumn(SysLcModelColumn modelColumn) {
        // 0. 业务逻辑校验
        validateModelColumn(modelColumn);
        int rows = sysLcModelColumnMapper.updateSysLcModelColumn(modelColumn);
        // 如果是选择类字段，同步更新分类树
        boolean hasOptionData = StringUtils.isNotEmpty(modelColumn.getOptions()) || StringUtils.isNotEmpty(modelColumn.getRelateSearch());
        if (hasOptionData && LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(modelColumn.getComponentType())) {
            syncCategoryTreeNodes(modelColumn);
        }
        return rows;
    }

    /**
     * 同步分类树节点：增量更新
     */
    private void syncCategoryTreeNodes(SysLcModelColumn modelColumn) {
        SysLcModelTable table = sysLcModelTableMapper.selectById(modelColumn.getTableId());
        if (table == null)
            return;

        String targetCategoryType = table.getTableName() + "_" + modelColumn.getColumnName();
        // 1. 查找根节点并修改名称为字段名
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(targetCategoryType);
        query.setParentId(null); // 此处视具体树结构而定，根据 init 方法，中间根节点 parentId 是 formNode.id
        // 我们通过 categoryType 筛选出一级节点（即 categoryType 为 表名_字段名 的节点中 parentId 较大的那个，或者直接查
        // parentId 关联）
        // 更稳妥的方式是：根据 categoryType 查出所有节点，parentId 为 0 的(非本类)排除，本类中 parentId 指向 formNode
        // 的是根
        List<SysCategoryTree> allNodes = categoryTreeService.selectSysCategoryTreeList(query);
        if (allNodes == null || allNodes.isEmpty())
            return;

        // 查找 parentId 极其 parentNode 的逻辑比较复杂，我们简单通过 categoryType 定位
        // 根据 initModelCategoryTree，typeNode 是根，其 nodeName 是 "字段名分类"
        SysCategoryTree typeNode = null;
        List<SysCategoryTree> subNodes = new ArrayList<>();

        // 找到没有被其他本类节点作为 parent 的可能不是好办法。
        // 直接找 ParentId 最小的那个作为 typeNode (根)
        for (SysCategoryTree node : allNodes) {
            boolean isRoot = true;
            for (SysCategoryTree other : allNodes) {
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
            String rawOptions = StringUtils.isNotEmpty(modelColumn.getOptions()) ? modelColumn.getOptions() : modelColumn.getRelateSearch();
            if (StringUtils.isEmpty(rawOptions)) {
                return;
            }
            String[] options = rawOptions.split(",");
            subNodes.sort((a, b) -> (a.getOrderNum() == null ? 0 : a.getOrderNum())
                    - (b.getOrderNum() == null ? 0 : b.getOrderNum()));

            for (int i = 0; i < options.length; i++) {
                String optName = options[i].trim();
                if (StringUtils.isEmpty(optName))
                    continue;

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
    @CacheEvict(value = {"lcModelTable", "lcModelColumn", "lcModelTableByName"}, allEntries = true)
    public int deleteModelTableById(Long id) {
        SysLcModelTable table = sysLcModelTableMapper.selectById(id);
        if (table != null && "system".equals(table.getTableCategory())) {
            throw new com.huidiandian.common.exception.ServiceException("系统模块不允许删除数据模型");
        }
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
    @CacheEvict(value = "lcModelColumn", allEntries = true)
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

        // 查找是否已存在“模块/表单名称”级分类节点，避免重复创建（同一个模型有多个下拉字段时极易出现）
        SysCategoryTree formNodeQuery = new SysCategoryTree();
        formNodeQuery.setNodeName(baseName);
        formNodeQuery.setCategoryType(moduleColumnType);
        formNodeQuery.setParentId(parentId);
        List<SysCategoryTree> existingFormNodes = categoryTreeService.selectSysCategoryTreeList(formNodeQuery);
        
        Long formNodeId;
        if (existingFormNodes != null && !existingFormNodes.isEmpty()) {
            formNodeId = existingFormNodes.get(0).getId();
        } else {
            SysCategoryTree formNode = new SysCategoryTree();
            formNode.setNodeName(baseName);
            formNode.setCategoryType(moduleColumnType);
            formNode.setParentId(parentId);
            formNode.setStatus("0");
            formNode.setOrderNum(0);
            categoryTreeService.insertSysCategoryTree(formNode);
            formNodeId = formNode.getId();
        }

        // 查找当前字段的数据字典根节点是否也已经生成（防重），避免重复产生字段组和默认数据
        String targetCategoryType = modelTable.getTableName() + "_" + modelColumn.getColumnName();
        SysCategoryTree typeNodeQuery = new SysCategoryTree();
        typeNodeQuery.setCategoryType(targetCategoryType);
        typeNodeQuery.setParentId(formNodeId);
        List<SysCategoryTree> existingTypeNodes = categoryTreeService.selectSysCategoryTreeList(typeNodeQuery);
        if (existingTypeNodes != null && !existingTypeNodes.isEmpty()) {
            return; // 说明已经正常拥有过了，直接退出初始化防止重复插入
        }

        // 在表单节点下创建一个“类别分类”中间节点
        SysCategoryTree typeNode = new SysCategoryTree();
        typeNode.setNodeName(modelColumn.getColumnComment() + "分类");
        typeNode.setCategoryType(targetCategoryType);
        typeNode.setParentId(formNodeId);
        typeNode.setStatus("0");
        typeNode.setOrderNum(0);
        categoryTreeService.insertSysCategoryTree(typeNode);

        // 在“类别分类”节点下创建分类数据
        String rawOptions = StringUtils.isNotEmpty(modelColumn.getOptions()) ? modelColumn.getOptions() : modelColumn.getRelateSearch();
        if (StringUtils.isNotEmpty(rawOptions)) {
            String[] options = rawOptions.split(",");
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
    public SysLcRelatedFieldConfigVo getRelatedFieldConfig(String tableName, String columnName) {
        SysLcModelColumn query = new SysLcModelColumn();
        query.setTableName(tableName);
        query.setColumnName(columnName);
        List<SysLcModelColumn> list = selectModelColumnListWithParam(query);
        if (list == null || list.isEmpty()) {
            return null;
        }

        SysLcModelColumn column = list.get(0);
        SysLcRelatedFieldConfigVo configVo = new SysLcRelatedFieldConfigVo();
        configVo.setColumnComment(column.getColumnComment());
        configVo.setDialogType(column.getRelateType());
        configVo.setRelate(column.getRelate());
        configVo.setSelectLimit(column.getSelectLimit());
        configVo.setRelateSearch(column.getRelateSearch());
        configVo.setOptions(column.getOptions());

        String relateTableName = column.getRelate();
        if (StringUtils.isEmpty(relateTableName)) {
            return configVo;
        }

        List<SysLcColumnVo> searchColumns = new ArrayList<>();
        List<SysLcColumnVo> listColumns = new ArrayList<>();
        String showColumnName = null;
        Map<String, SysLcModelColumn> fieldMetaMap = new java.util.LinkedHashMap<>();

        if ("multi_module".equals(column.getRelateType()) && relateTableName.contains(",")) {
            String[] tablesArray = relateTableName.split(",");
            int actualTableCount = 0;
            Map<String, Integer> fieldCountMap = new HashMap<>();
            Map<String, SysLcModelColumn> aggregatedMetaMap = new java.util.LinkedHashMap<>();
            
            for (String tbl : tablesArray) {
                tbl = tbl.trim();
                if (tbl.isEmpty()) continue;
                
                SysLcModelTable relateTableSearch = new SysLcModelTable();
                relateTableSearch.setTableName(tbl);
                List<SysLcModelTable> relateTables = selectModelTableListWithParam(relateTableSearch);
                if (relateTables == null || relateTables.isEmpty()) continue;
                
                actualTableCount++;
                SysLcModelColumn relateColumnQuery = new SysLcModelColumn();
                relateColumnQuery.setTableId(relateTables.get(0).getId());
                relateColumnQuery.setColumnCategory("business");
                List<SysLcModelColumn> relateColumns = selectModelColumnListWithParam(relateColumnQuery);
                if (relateColumns != null) {
                    for (SysLcModelColumn c : relateColumns) {
                        String name = c.getColumnName();
                        fieldCountMap.put(name, fieldCountMap.getOrDefault(name, 0) + 1);
                        
                        if (!aggregatedMetaMap.containsKey(name)) {
                            // 创建副本以便聚合属性
                            SysLcModelColumn copy = new SysLcModelColumn();
                            copy.setColumnName(c.getColumnName());
                            copy.setColumnComment(c.getColumnComment());
                            copy.setIsQuery(c.getIsQuery());
                            copy.setIsList(c.getIsList());
                            copy.setIsDetail(c.getIsDetail());
                            copy.setComponentType(c.getComponentType());
                            copy.setColumnType(c.getColumnType());
                            copy.setIsRequired(c.getIsRequired());
                            copy.setRelateSearch(c.getRelateSearch());
                            copy.setOptions(c.getOptions());
                            copy.setRelate(c.getRelate());
                            copy.setSelectLimit(c.getSelectLimit());
                            aggregatedMetaMap.put(name, copy);
                        } else {
                            SysLcModelColumn aggregate = aggregatedMetaMap.get(name);
                            if (Integer.valueOf(1).equals(c.getIsQuery())) aggregate.setIsQuery(1);
                            if (Integer.valueOf(1).equals(c.getIsList())) aggregate.setIsList(1);
                            if (Integer.valueOf(1).equals(c.getIsDetail())) aggregate.setIsDetail(1);
                        }
                    }
                }
            }
            // keep columns present in all found tables, preserving original order
            for (Map.Entry<String, SysLcModelColumn> entry : aggregatedMetaMap.entrySet()) {
                String name = entry.getKey();
                if (fieldCountMap.get(name) == actualTableCount && actualTableCount > 0) {
                    fieldMetaMap.put(name, entry.getValue());
                }
            }
        } else {
            SysLcModelTable relateTableSearch = new SysLcModelTable();
            relateTableSearch.setTableName(relateTableName);
            List<SysLcModelTable> relateTables = selectModelTableListWithParam(relateTableSearch);
            if (relateTables != null && !relateTables.isEmpty()) {
                SysLcModelTable relateTable = relateTables.get(0);
                configVo.setRelateTableId(relateTable.getId());

                SysLcModelColumn relateColumnQuery = new SysLcModelColumn();
                relateColumnQuery.setTableId(relateTable.getId());
                relateColumnQuery.setColumnCategory("business");
                List<SysLcModelColumn> relateColumns = selectModelColumnListWithParam(relateColumnQuery);
                if (relateColumns != null) {
                    for (SysLcModelColumn c : relateColumns) {
                        fieldMetaMap.put(c.getColumnName(), c);
                    }
                }
            }
        }

        // Unify the population of searchColumns, listColumns, and showColumnName
        for (SysLcModelColumn c : fieldMetaMap.values()) {
            if (showColumnName == null && Integer.valueOf(1).equals(c.getIsDetail())) {
                showColumnName = c.getColumnName();
            }
            if (Integer.valueOf(1).equals(c.getIsQuery())) {
                searchColumns.add(simplifyRelateColumn(c));
            }
            if (Integer.valueOf(1).equals(c.getIsList())) {
                listColumns.add(simplifyRelateColumn(c));
            }
        }

        if (showColumnName == null && !fieldMetaMap.isEmpty()) {
            showColumnName = fieldMetaMap.values().iterator().next().getColumnName();
        }

        // 兜底策略：如果没有任何字段标记为搜索或列表显示，默认取前几个基础字段
        if (searchColumns.isEmpty() && !fieldMetaMap.isEmpty()) {
            searchColumns.add(simplifyRelateColumn(fieldMetaMap.values().iterator().next()));
        }
        if (listColumns.isEmpty() && !fieldMetaMap.isEmpty()) {
            int count = 0;
            for (SysLcModelColumn c : fieldMetaMap.values()) {
                listColumns.add(simplifyRelateColumn(c));
                if (++count >= 3) break;
            }
        }

        configVo.setShowColumnName(showColumnName);
        configVo.setSearchColumns(searchColumns);
        configVo.setListColumns(listColumns);

        return configVo;
    }

    /**
     * 精简字段配置，只返回前端渲染所需的核心属性
     */
    private SysLcColumnVo simplifyRelateColumn(SysLcModelColumn column) {
        SysLcColumnVo vo = new SysLcColumnVo();
        vo.setColumnName(column.getColumnName());
        vo.setColumnComment(column.getColumnComment());
        vo.setHtmlType(column.getComponentType()); // 映射为前端组件识别的 htmlType
        vo.setColumnType(column.getColumnType());
        vo.setIsRequired(column.getIsRequired() != null ? column.getIsRequired().toString() : "0");
        vo.setRelateSearch(column.getRelateSearch());
        vo.setOptions(column.getOptions());
        vo.setRelate(column.getRelate());
        vo.setSelectLimit(column.getSelectLimit());
        
        // 自动识别数据项来源类型
        if (StringUtils.isNotEmpty(column.getRelate())) {
            vo.setOptionType("remote");
        } else if (StringUtils.isNotEmpty(column.getRelateSearch())) {
            vo.setOptionType("static");
        }
        
        return vo;
    }

    /**
     * 校验模型列配置的合法性
     */
    private void validateModelColumn(SysLcModelColumn modelColumn) {
        if ("input-relate".equals(modelColumn.getComponentType()) && 
            ("part_fill".equals(modelColumn.getRelateType()))) {
            if (StringUtils.isEmpty(modelColumn.getRelateSearch())) {
                throw new com.huidiandian.common.exception.ServiceException("部分填写或快速添加模式下，必须配置搜索条件（填写字段配置词）");
            }
        }
    }
}
