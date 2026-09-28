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
import com.huidiandian.common.utils.sql.SqlDdlValidator;
import com.huidiandian.common.utils.uuid.IdUtils;

import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.system.service.ISysDictDataService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;

import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.lowcode.domain.vo.SysLcColumnVo;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.lowcode.dto.ModelDdlDTO;

@Service
public class SysLcModelServiceImpl implements ISysLcModelService {

    private static final Logger log = LoggerFactory.getLogger(SysLcModelServiceImpl.class);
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

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Autowired(required = false)
    private org.apache.rocketmq.spring.core.RocketMQTemplate rocketMQTemplate;

    @Value("${huidiandian.mq.modelDdlTopic:lc_model_ddl}")
    private String modelDdlTopic;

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
        if (sysLcModelColumn == null) {
            sysLcModelColumn = new SysLcModelColumn();
        }
        if (sysLcModelColumn.getDelFlag() == null) {
            sysLcModelColumn.setDelFlag("0");
        }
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
    @CacheEvict(value = { "lcModelTable", "lcModelColumn", "lcModelTableByName" }, allEntries = true)
    public int insertModelTable(SysLcModelTable modelTable) {
        if (StringUtils.isEmpty(modelTable.getTableName())) {
            if (StringUtils.isNotEmpty(modelTable.getModuleName())) {
                modelTable.setTableName("lc_" + PinyinUtils.getStrFirstSpell(modelTable.getModuleName().trim()));
            } else {
                throw new ServiceException("新增模型失败，模块名称或表名不能为空");
            }
        }

        SysLcModelTable existTable = sysLcModelTableMapper.selectByTableName(modelTable.getTableName());
        if (existTable != null) {
            throw new ServiceException("新增模型 '" + modelTable.getTableName() + "' 失败，该表名已存在");
        }

        int physicalExists = sysLcModelTableMapper.checkPhysicalTableExists(modelTable.getTableName());
        if (physicalExists > 0) {
            throw new ServiceException("新增模型 '" + modelTable.getTableName() + "' 失败，数据库中已存在同名物理表，请更换表名");
        }

        // 物理表名可能来自前端手工输入，执行 DDL 前必须校验
        SqlDdlValidator.validateIdentifier(modelTable.getTableName(), "物理表名");
        SqlDdlValidator.validateComment(modelTable.getTableComment(), "模型描述");

        // 展示配置默认值兜底（实体不再内置默认值，避免更新场景被其覆盖）
        if (StringUtils.isEmpty(modelTable.getTabPosition())) {
            modelTable.setTabPosition("top");
        }
        if (StringUtils.isEmpty(modelTable.getListDisplayType())) {
            modelTable.setListDisplayType("table");
        }
        if (StringUtils.isEmpty(modelTable.getMobileFormStyle())) {
            modelTable.setMobileFormStyle("single-plain");
        }

        modelTable.setId(IdUtils.getSnowflakeId());
        modelTable.setCreateTime(DateUtils.getNowDate());
        modelTable.setTableCategory("business");
        int rows = sysLcModelTableMapper.insertSysLcModelTable(modelTable);

        Long tableId = modelTable.getId();
        String tableName = modelTable.getTableName();
        String tableComment = modelTable.getTableComment() != null ? modelTable.getTableComment() : "";

        // 2. 将这些默认字段的信息补充写入 sys_lc_model_column 字段模型维护表
        List<SysLcModelColumn> defaultColumns = new ArrayList<>();

        // 核心必填业务字段
        defaultColumns.add(buildDefaultColumn(tableId, "id", "主键", "BIGINT", "input-number", 1, "default", 1, 0, 0, 0,
                0, 0, 0, 0, null));
        defaultColumns.add(buildDefaultColumn(tableId, "title", "标题", "VARCHAR(255)", "input", 0, "business", 2, 1, 1,
                1, 1, 1, 1, 1, null));
        defaultColumns.add(buildDefaultColumn(tableId, "summary", "摘要", "VARCHAR(1000)", "textarea", 0, "business", 3,
                0, 1, 1, 1, 1, 1, 1, null));

        SysLcModelColumn cagetoryColumn = buildDefaultColumn(tableId, "category_id", "类别", "BIGINT", "cascader", 0,
                "business", 4, 0, 1, 1, 1, 1, 1, 1, null);
        defaultColumns.add(cagetoryColumn);
        defaultColumns.add(buildDefaultColumn(tableId, "attachment", "附件", "TEXT", "upload", 0, "business", 5, 0, 1, 1,
                1, 1, 1, 1, null));

        // 审计与权限系统默认字段
        addSystemDefaultColumns(tableId, defaultColumns);

        for (SysLcModelColumn col : defaultColumns) {
            sysLcModelColumnMapper.insertSysLcModelColumn(col);
        }

        initModelCategoryTree(modelTable, cagetoryColumn);

        if (mqEnabled && rocketMQTemplate != null) {
            ModelDdlDTO dto = new ModelDdlDTO();
            dto.setDataSource(DynamicDataSourceContextHolder.getDataSourceType());
            try {
                dto.setUserId(SecurityUtils.getUserId());
                dto.setUsername(SecurityUtils.getUsername());
            } catch (Exception ignored) {}
            dto.setActionType("CREATE_TABLE");
            dto.setTableName(tableName);
            dto.setTableComment(tableComment);
            try {
                rocketMQTemplate.convertAndSend(modelDdlTopic, dto);
            } catch (Exception e) {
                executeCreateTableDdl(tableName, tableComment);
            }
        } else {
            executeCreateTableDdl(tableName, tableComment);
        }

        return rows;
    }

    /**
     * 批量添加系统默认字段（审计、权限控制等）
     */
    private void addSystemDefaultColumns(Long tableId, List<SysLcModelColumn> list) {
        list.add(buildDefaultColumn(tableId, "user_id", "创建者id", "BIGINT", "input-number", 0, "default", 6, 0, 0, 0, 0,
                0, 0, 0, null));
        list.add(buildDefaultColumn(tableId, "dept_id", "创建者所在部门id", "BIGINT", "input-number", 0, "default", 7, 0, 0, 0,
                0, 0, 0, 0, null));
        list.add(buildDefaultColumn(tableId, "unit_id", "创建者所在单位id", "BIGINT", "input-number", 0, "default", 8, 0, 0, 0,
                0, 0, 0, 0, null));
        list.add(buildDefaultColumn(tableId, "create_time", "创建时间", "DATETIME", "date-picker", 0, "default", 9, 0, 0, 0,
                0, 0, 0, 0, "YYYY-MM-DD HH:mm:ss"));
        list.add(buildDefaultColumn(tableId, "update_time", "修改时间", "DATETIME", "date-picker", 0, "default", 10, 0, 0,
                0, 0, 0, 0, 0, "YYYY-MM-DD HH:mm:ss"));
        list.add(buildDefaultColumn(tableId, "audit_status", "数据审核状态", "VARCHAR(32)", "input", 0, "default", 11, 0, 0,
                0, 0, 0, 0, 0, null));
        list.add(buildDefaultColumn(tableId, "del_flag", "逻辑删除标识", "CHAR(1)", "input", 0, "default", 12, 0, 0, 0, 0, 0,
                0, 0, null));
    }

    private SysLcModelColumn buildDefaultColumn(Long tableId, String columnName, String columnComment,
            String columnType, String componentType, int isRequired, String columnCategory, int sortOrder,
            int isQuery, int isList, int isInsert, int isEdit, int isDetail, int isExport, int isImport,
            String dateFormat) {
        SysLcModelColumn col = new SysLcModelColumn();
        col.setId(IdUtils.getSnowflakeId());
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
        col.setDateFormat(dateFormat);
        col.setCreateTime(DateUtils.getNowDate());
        col.setColumnCategory(columnCategory);
        col.setSortOrder(sortOrder);
        return col;
    }

    @Override
    @CacheEvict(value = { "lcModelTable", "lcModelTableByName" }, allEntries = true)
    public int updateModelTable(SysLcModelTable modelTable) {
        modelTable.setTableName(null);
        return sysLcModelTableMapper.updateSysLcModelTable(modelTable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", key = "#modelColumn.tableId")
    public int insertModelColumn(SysLcModelColumn modelColumn) {
        validateModelColumn(modelColumn);
        SysLcModelTable table = sysLcModelTableMapper.selectById(modelColumn.getTableId());
        if (table == null) {
            throw new ServiceException("新增字段失败，关联的模型表不存在");
        }

        // 如果是相关字段，且关联的模型表在系统中不存在，则自动创建该模型表
        if ("input-relate".equals(modelColumn.getComponentType()) && StringUtils.isNotEmpty(modelColumn.getRelate())) {
            String relateTableName = modelColumn.getRelate();
            SysLcModelTable relateTable = sysLcModelTableMapper.selectByTableName(relateTableName);
            if (relateTable == null) {
                SysLcModelTable newTable = new SysLcModelTable();
                newTable.setTableName(relateTableName);
                newTable.setModuleName(modelColumn.getColumnComment());
                newTable.setTableComment(modelColumn.getColumnComment());
                newTable.setCategoryId(table.getCategoryId());
                newTable.setCategoryType(table.getCategoryType());
                insertModelTable(newTable);
            }
        }

        SysLcModelColumn existCol = sysLcModelColumnMapper.selectByTableIdAndColumnName(modelColumn.getTableId(),
                modelColumn.getColumnName());
        if (existCol != null) {
            throw new ServiceException("新增字段失败，该表下已存在同名物理字段");
        }

        if (modelColumn.getSortOrder() == null) {
            int maxOrder = sysLcModelColumnMapper.selectMaxSortOrder(modelColumn.getTableId());
            modelColumn.setSortOrder(maxOrder + 1);
        }

        if (StringUtils.isEmpty(modelColumn.getColumnType())) {
            modelColumn.setColumnType("VARCHAR(255)");
        }

        // 选项类字段按数据源类型兜底纠正物理类型：optionType=text 存字面值，须用 VARCHAR
        normalizeColumnTypeByOptionType(modelColumn);

        // span 默认值为 12
        if (modelColumn.getSpan() == null || modelColumn.getSpan() == 0) {
            modelColumn.setSpan(12);
        }

        modelColumn.setId(IdUtils.getSnowflakeId());
        modelColumn.setCreateTime(DateUtils.getNowDate());
        // 远程数据源：初始化分类树；文本选项在入库后按 options 同步写入分类树
        if (LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(modelColumn.getComponentType())
                && LowCodeConstants.isRemoteOptionType(modelColumn.getOptionType())) {
            initModelCategoryTree(table, modelColumn);
        }
        int rows = sysLcModelColumnMapper.insertSysLcModelColumn(modelColumn);
        // 左树显示唯一性约束：新增字段 isTree=1 时清除同表其他字段的标记
        if (modelColumn.getIsTree() != null && modelColumn.getIsTree() == 1 && modelColumn.getTableId() != null) {
            clearOtherTreeFields(modelColumn);
        }
        // 文本选项：手动填写的 options 同步到 sys_category_tree
        syncTextOptionsToCategoryTreeIfNeeded(modelColumn);

        String columnType = modelColumn.getColumnType();
        String componentType = modelColumn.getComponentType();

        if ("VARCHAR".equalsIgnoreCase(columnType)) {
            columnType = "VARCHAR(255)";
        }

        if (mqEnabled && rocketMQTemplate != null) {
            ModelDdlDTO dto = new ModelDdlDTO();
            dto.setDataSource(DynamicDataSourceContextHolder.getDataSourceType());
            try {
                dto.setUserId(SecurityUtils.getUserId());
                dto.setUsername(SecurityUtils.getUsername());
            } catch (Exception ignored) {}
            dto.setActionType("ADD_COLUMN");
            dto.setTableName(table.getTableName());
            dto.setColumnName(modelColumn.getColumnName());
            dto.setColumnType(columnType);
            dto.setColumnComment(modelColumn.getColumnComment());
            try {
                rocketMQTemplate.convertAndSend(modelDdlTopic, dto);
            } catch (Exception e) {
                executeAddColumnDdl(table.getTableName(), modelColumn.getColumnName(), columnType, modelColumn.getColumnComment());
            }
        } else {
            executeAddColumnDdl(table.getTableName(), modelColumn.getColumnName(), columnType, modelColumn.getColumnComment());
        }

        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", key = "#modelColumn.tableId")
    public int updateModelColumn(SysLcModelColumn modelColumn) {
        validateModelColumn(modelColumn);
        // span 默认值为 12
        if (modelColumn.getSpan() == null || modelColumn.getSpan() == 0) {
            modelColumn.setSpan(12);
        }
        // 选项类字段按数据源类型兜底纠正物理类型：optionType=text 存字面值，须用 VARCHAR
        normalizeColumnTypeByOptionType(modelColumn);
        // 数据源/组件切换导致物理列类型变化时，先校验业务数据再 MODIFY COLUMN
        modifyPhysicalColumnTypeIfNeeded(modelColumn);
        int rows = sysLcModelColumnMapper.updateSysLcModelColumn(modelColumn);
        // 左树显示唯一性约束：同一模块仅允许一个字段 isTree=1
        if (modelColumn.getIsTree() != null && modelColumn.getIsTree() == 1 && modelColumn.getTableId() != null) {
            clearOtherTreeFields(modelColumn);
        }
        // 文本选项：手动填写的 options 同步到 sys_category_tree；远程节点仍由分类配置页维护
        syncTextOptionsToCategoryTreeIfNeeded(modelColumn);
        return rows;
    }

    /**
     * 选项类字段按数据源类型纠正物理类型：远程数据源组件 + optionType=text 时存文本字面值，须用 VARCHAR(255)。
     * 部分更新时组件/数据源字段可能缺失，从库中补齐后再判断。
     */
    private void normalizeColumnTypeByOptionType(SysLcModelColumn column) {
        if (column == null) {
            return;
        }
        String componentType = column.getComponentType();
        String optionType = column.getOptionType();
        if ((componentType == null || optionType == null) && column.getId() != null) {
            SysLcModelColumn existing = sysLcModelColumnMapper.selectById(column.getId());
            if (existing != null) {
                if (componentType == null) {
                    componentType = existing.getComponentType();
                }
                if (optionType == null) {
                    optionType = existing.getOptionType();
                }
            }
        }
        if (componentType != null && LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(componentType)
                && LowCodeConstants.OPTION_TYPE_TEXT.equals(optionType)) {
            column.setColumnType("VARCHAR(255)");
        }
    }

    /**
     * 当更新导致物理列类型变化时，先校验业务表该列是否已有数据：有数据则拒绝并提示清空，无数据则同步 MODIFY COLUMN。
     */
    private void modifyPhysicalColumnTypeIfNeeded(SysLcModelColumn modelColumn) {
        if (modelColumn.getId() == null || StringUtils.isEmpty(modelColumn.getColumnType())) {
            return;
        }
        SysLcModelColumn existing = sysLcModelColumnMapper.selectById(modelColumn.getId());
        if (existing == null) {
            return;
        }
        if (normalizeColumnType(modelColumn.getColumnType()).equals(normalizeColumnType(existing.getColumnType()))) {
            return;
        }
        Long tableId = modelColumn.getTableId() != null ? modelColumn.getTableId() : existing.getTableId();
        SysLcModelTable table = tableId != null ? sysLcModelTableMapper.selectById(tableId) : null;
        if (table == null || StringUtils.isEmpty(table.getTableName())) {
            return;
        }
        String columnName = StringUtils.isNotEmpty(modelColumn.getColumnName())
                ? modelColumn.getColumnName() : existing.getColumnName();
        if (StringUtils.isEmpty(columnName)) {
            return;
        }
        String comment = StringUtils.isNotEmpty(modelColumn.getColumnComment())
                ? modelColumn.getColumnComment() : existing.getColumnComment();
        // 拼接 DDL / 统计 SQL 前校验，防止 ${} 注入
        SqlDdlValidator.validateIdentifier(table.getTableName(), "物理表名");
        SqlDdlValidator.validateIdentifier(columnName, "字段物理名称");
        SqlDdlValidator.validateColumnType(modelColumn.getColumnType());
        SqlDdlValidator.validateComment(comment, "字段名称");
        int dataCount = sysLcModelColumnMapper.countColumnData(table.getTableName(), columnName);
        if (dataCount > 0) {
            String label = StringUtils.isNotEmpty(existing.getColumnComment())
                    ? existing.getColumnComment() : columnName;
            throw new ServiceException("字段【" + label + "】已存在 " + dataCount
                    + " 条数据，切换选项类型会变更字段类型，请先清空该字段数据后再操作");
        }
        sysLcModelColumnMapper.modifyPhysicalColumn(table.getTableName(), columnName,
                modelColumn.getColumnType(), comment == null ? "" : comment);
        log.info("[LC-DDL] operator={}, action=MODIFY_COLUMN, table={}, column={}, type={}, comment={}",
                resolveDdlOperator(), table.getTableName(), columnName, modelColumn.getColumnType(), comment);
    }

    /**
     * 归一化物理列类型用于比较：去空格、转大写，无长度的 VARCHAR 视为 VARCHAR(255)。
     */
    private static String normalizeColumnType(String columnType) {
        if (StringUtils.isEmpty(columnType)) {
            return "";
        }
        String type = columnType.trim().toUpperCase();
        if ("VARCHAR".equals(type)) {
            return "VARCHAR(255)";
        }
        return type;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = { "lcModelTable", "lcModelColumn", "lcModelTableByName" }, allEntries = true)
    public int deleteModelTableById(Long id) {
        return deleteModelTableById(id, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = { "lcModelTable", "lcModelColumn", "lcModelTableByName" }, allEntries = true)
    public int deleteModelTableById(Long id, Boolean isPhysical) {
        SysLcModelTable table = sysLcModelTableMapper.selectById(id);
        if (table != null && "system".equals(table.getTableCategory())) {
            throw new ServiceException("系统模块不允许删除数据模型");
        }
        
        // 增加未停用/未删除页面子级校验
        int activePageCount = sysLcPageSourceMapper.countActiveByModelId(id);
        if (activePageCount > 0) {
            throw new ServiceException("该模块下方有未删除的页面，不能直接删除，请先删除下方的页面");
        }

        // 逻辑删除分支：仅更新 del_flag 为 '2'，保留物理数据表及配置
        if (!Boolean.TRUE.equals(isPhysical)) {
            return sysLcModelTableMapper.logicDeleteById(id);
        }

        // 物理删除分支：
        // 1、模型表中有数据不能物理删除
        if (table != null) {
            int physicalExists = sysLcModelTableMapper.checkPhysicalTableExists(table.getTableName());
            if (physicalExists > 0) {
                int dataCount = sysLcModelTableMapper.countPhysicalTableData(table.getTableName());
                if (dataCount > 0) {
                    throw new ServiceException("该模型表中有数据，不能物理删除");
                }
            }

            // 2、当前模型表被其他表关联了，不能物理删除，并提示哪些表关联了当前表
            List<String> relatedTableNames = sysLcModelColumnMapper.selectRelatedTableNames(table.getTableName());
            if (relatedTableNames != null && !relatedTableNames.isEmpty()) {
                throw new ServiceException("该模型表被以下模型关联，不能物理删除：" + String.join("、", relatedTableNames));
            }
        }

        List<SysLcModelColumn> columns = sysLcModelColumnMapper.selectByTableId(id);
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                sysLcModelColumnMapper.deleteById(col.getId());
            }
        }
        if (table != null) {
            String tableName = table.getTableName();
            if (mqEnabled && rocketMQTemplate != null) {
                ModelDdlDTO dto = new ModelDdlDTO();
                dto.setDataSource(DynamicDataSourceContextHolder.getDataSourceType());
                try {
                    dto.setUserId(SecurityUtils.getUserId());
                    dto.setUsername(SecurityUtils.getUsername());
                } catch (Exception ignored) {}
                dto.setActionType("DROP_TABLE");
                dto.setTableName(tableName);
                try {
                    rocketMQTemplate.convertAndSend(modelDdlTopic, dto);
                } catch (Exception e) {
                    sysLcModelTableMapper.dropPhysicalTable(tableName);
                }
            } else {
                sysLcModelTableMapper.dropPhysicalTable(tableName);
            }
        }

        return sysLcModelTableMapper.deleteById(id);
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", allEntries = true)
    public int deleteModelColumnById(Long id) {
        return deleteModelColumnById(id, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", allEntries = true)
    public int deleteModelColumnById(Long id, Boolean isPhysical) {
        SysLcModelColumn modelColumn = sysLcModelColumnMapper.selectById(id);
        if (modelColumn == null) {
            return 0;
        }

        if ("default".equals(modelColumn.getColumnCategory())) {
            throw new ServiceException("删除失败，系统默认字段不允许删除");
        }

        if (Boolean.TRUE.equals(isPhysical)) {
            SysLcModelTable table = sysLcModelTableMapper.selectById(modelColumn.getTableId());
            if (table != null) {
                int physicalExists = sysLcModelTableMapper.checkPhysicalTableExists(table.getTableName());
                if (physicalExists > 0) {
                    int dataCount = sysLcModelTableMapper.countPhysicalTableData(table.getTableName());
                    if (dataCount > 0) {
                        throw new ServiceException("当前数据表已有业务数据，如果需要物理删除数据表字段，请先清空数据表的数据。");
                    }
                }

                // 执行物理删除 DDL
                try {
                    SqlDdlValidator.validateIdentifier(table.getTableName(), "物理表名");
                    SqlDdlValidator.validateIdentifier(modelColumn.getColumnName(), "字段物理名称");
                    sysLcModelColumnMapper.dropPhysicalColumn(table.getTableName(), modelColumn.getColumnName());
                    log.info("[LC-DDL] operator={}, action=DROP_COLUMN, table={}, column={}",
                            resolveDdlOperator(), table.getTableName(), modelColumn.getColumnName());
                } catch (ServiceException e) {
                    throw e;
                } catch (Exception e) {
                    throw new ServiceException("在数据库中删除物理字段失败：" + e.getMessage());
                }
            }
        }

        return sysLcModelColumnMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", allEntries = true)
    public void batchSaveModelColumn(List<SysLcModelColumn> columns) {
        if (columns == null || columns.isEmpty()) {
            return;
        }

        for (SysLcModelColumn column : columns) {
            fillTextOptionsFromCategoryTreeIfNeeded(column);
            if (column.getId() != null) {
                column.setUpdateTime(DateUtils.getNowDate());
                updateModelColumn(column);
            } else {
                if (StringUtils.isEmpty(column.getColumnName())) {
                    if (StringUtils.isNotEmpty(column.getColumnComment())) {
                        column.setColumnName(PinyinUtils.getStrFirstSpell(column.getColumnComment().replaceAll("[\\s\\p{C}]", "")));
                    } else {
                        continue;
                    }
                }
                insertModelColumn(column);
            }
        }
    }

    /**
     * optionType=text 且已填写 options 时，将选项文本同步到 sys_category_tree。
     * 分类树不存在则先初始化，已存在则按顺序更新/追加子节点。
     */
    private void syncTextOptionsToCategoryTreeIfNeeded(SysLcModelColumn column) {
        if (column == null) {
            return;
        }
        String componentType = column.getComponentType();
        String optionType = column.getOptionType();
        String options = column.getOptions();
        Long tableId = column.getTableId();
        String columnName = column.getColumnName();
        String columnComment = column.getColumnComment();
        if ((componentType == null || optionType == null || options == null || tableId == null
                || StringUtils.isEmpty(columnName) || StringUtils.isEmpty(columnComment))
                && column.getId() != null) {
            SysLcModelColumn existing = sysLcModelColumnMapper.selectById(column.getId());
            if (existing != null) {
                if (componentType == null) {
                    componentType = existing.getComponentType();
                }
                if (optionType == null) {
                    optionType = existing.getOptionType();
                }
                if (options == null) {
                    options = existing.getOptions();
                }
                if (tableId == null) {
                    tableId = existing.getTableId();
                }
                if (StringUtils.isEmpty(columnName)) {
                    columnName = existing.getColumnName();
                }
                if (StringUtils.isEmpty(columnComment)) {
                    columnComment = existing.getColumnComment();
                }
            }
        }
        if (!LowCodeConstants.OPTION_TYPE_TEXT.equals(optionType)
                || componentType == null
                || !LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(componentType)
                || isOptionsBlank(options)
                || tableId == null
                || StringUtils.isEmpty(columnName)) {
            return;
        }
        SysLcModelTable table = sysLcModelTableMapper.selectById(tableId);
        if (table == null || StringUtils.isEmpty(table.getTableName())) {
            return;
        }
        SysLcModelColumn syncColumn = new SysLcModelColumn();
        syncColumn.setId(column.getId());
        syncColumn.setTableId(tableId);
        syncColumn.setColumnName(columnName);
        syncColumn.setColumnComment(columnComment);
        syncColumn.setComponentType(componentType);
        syncColumn.setOptionType(optionType);
        syncColumn.setOptions(options);

        String targetCategoryType = table.getTableName() + "_" + columnName;
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(targetCategoryType);
        List<SysCategoryTree> allNodes = categoryTreeService.selectSysCategoryTreeList(query);
        if (allNodes == null || allNodes.isEmpty()) {
            initModelCategoryTree(table, syncColumn);
            return;
        }
        syncCategoryTreeNodes(table, syncColumn, allNodes);
    }

    /**
     * 按 options 文本增量同步分类树子节点：通过节点名称判断，已存在则跳过，不存在则追加；不删除多余节点。
     */
    private void syncCategoryTreeNodes(SysLcModelTable table, SysLcModelColumn modelColumn,
            List<SysCategoryTree> allNodes) {
        if (allNodes == null || allNodes.isEmpty()) {
            return;
        }
        String targetCategoryType = table.getTableName() + "_" + modelColumn.getColumnName();
        SysCategoryTree typeNode = null;
        List<SysCategoryTree> subNodes = new ArrayList<>();
        Set<Long> idSet = allNodes.stream()
                .map(SysCategoryTree::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        for (SysCategoryTree node : allNodes) {
            if (node.getParentId() != null && idSet.contains(node.getParentId())) {
                subNodes.add(node);
            } else {
                typeNode = node;
            }
        }
        if (typeNode == null) {
            return;
        }
        if (StringUtils.isNotEmpty(modelColumn.getColumnComment())) {
            typeNode.setNodeName(modelColumn.getColumnComment() + "分类");
            categoryTreeService.updateSysCategoryTree(typeNode);
        }
        List<String> optionNames = parseOptionNodeNames(modelColumn.getOptions());
        if (optionNames.isEmpty()) {
            return;
        }
        Map<String, SysCategoryTree> existingByName = new HashMap<>();
        int maxOrder = 0;
        for (SysCategoryTree node : subNodes) {
            String name = node.getNodeName() == null ? "" : node.getNodeName().trim();
            if (StringUtils.isNotEmpty(name) && !existingByName.containsKey(name)) {
                existingByName.put(name, node);
            }
            int order = node.getOrderNum() == null ? 0 : node.getOrderNum();
            if (order > maxOrder) {
                maxOrder = order;
            }
        }
        for (String optName : optionNames) {
            if (existingByName.containsKey(optName)) {
                continue;
            }
            maxOrder++;
            SysCategoryTree newNode = new SysCategoryTree();
            newNode.setNodeName(optName);
            newNode.setCategoryType(targetCategoryType);
            newNode.setParentId(typeNode.getId());
            newNode.setStatus("0");
            newNode.setOrderNum(maxOrder);
            categoryTreeService.insertSysCategoryTree(newNode);
            existingByName.put(optName, newNode);
        }
    }

    /**
     * 解析文本选项为节点名列表：支持逗号分隔、值:标签，以及 JSON 数组。
     */
    private static List<String> parseOptionNodeNames(String rawOptions) {
        List<String> result = new ArrayList<>();
        if (isOptionsBlank(rawOptions)) {
            return result;
        }
        String trimmed = rawOptions.trim();
        if (trimmed.startsWith("[")) {
            try {
                JSONArray arr = JSON.parseArray(trimmed);
                if (arr != null) {
                    for (int i = 0; i < arr.size(); i++) {
                        Object item = arr.get(i);
                        if (item instanceof JSONObject) {
                            JSONObject obj = (JSONObject) item;
                            String id = firstNonEmpty(obj.getString("id"), obj.getString("value"));
                            String name = firstNonEmpty(obj.getString("name"), obj.getString("label"));
                            if (StringUtils.isNotEmpty(id) && StringUtils.isNotEmpty(name) && !id.equals(name)) {
                                result.add(id + ":" + name);
                            } else if (StringUtils.isNotEmpty(name)) {
                                result.add(name);
                            } else if (StringUtils.isNotEmpty(id)) {
                                result.add(id);
                            }
                        } else if (item != null) {
                            String s = String.valueOf(item).trim();
                            if (StringUtils.isNotEmpty(s)) {
                                result.add(s);
                            }
                        }
                    }
                    return result;
                }
            } catch (Exception ignored) {
                // 非合法 JSON 时回退逗号分隔
            }
        }
        String[] options = trimmed.split(",");
        for (String option : options) {
            String opt = option.trim();
            if (StringUtils.isNotEmpty(opt)) {
                result.add(opt);
            }
        }
        return result;
    }

    private static String firstNonEmpty(String a, String b) {
        if (StringUtils.isNotEmpty(a)) {
            return a;
        }
        return StringUtils.isNotEmpty(b) ? b : null;
    }

    /**
     * optionType=text 且 options 为空时，从远程分类树节点同步为文本选项（仅节点名，逗号分隔）。
     */
    private void fillTextOptionsFromCategoryTreeIfNeeded(SysLcModelColumn column) {
        if (column == null || !LowCodeConstants.OPTION_TYPE_TEXT.equals(column.getOptionType())) {
            return;
        }
        if (!isOptionsBlank(column.getOptions())) {
            return;
        }
        if (column.getComponentType() == null
                || !LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(column.getComponentType())) {
            return;
        }
        if (column.getTableId() == null && column.getId() != null) {
            SysLcModelColumn existing = sysLcModelColumnMapper.selectById(column.getId());
            if (existing != null) {
                column.setTableId(existing.getTableId());
                if (StringUtils.isEmpty(column.getColumnName())) {
                    column.setColumnName(existing.getColumnName());
                }
            }
        }
        if (column.getTableId() == null || StringUtils.isEmpty(column.getColumnName())) {
            return;
        }
        SysLcModelTable table = sysLcModelTableMapper.selectById(column.getTableId());
        if (table == null || StringUtils.isEmpty(table.getTableName())) {
            return;
        }
        String categoryType = table.getTableName() + "_" + column.getColumnName();
        String synced = loadOptionsTextByCategoryType(categoryType, column.getComponentType());
        if (StringUtils.isNotEmpty(synced)) {
            column.setOptions(synced);
        }
    }

    @Override
    @CacheEvict(value = "lcModelColumn", allEntries = true)
    public void syncTextOptionsFromCategoryTypeIfNeeded(String categoryType) {
        if (StringUtils.isEmpty(categoryType)) {
            return;
        }
        SysLcModelColumn column = findColumnByCategoryType(categoryType);
        if (column == null) {
            return;
        }
        if (!LowCodeConstants.OPTION_TYPE_TEXT.equals(column.getOptionType())) {
            return;
        }
        // 仅 options 为空时从分类树回填，避免覆盖用户手写的「通知公告,政策文件」等文本选项
        if (!isOptionsBlank(column.getOptions())) {
            return;
        }
        if (column.getComponentType() == null
                || !LowCodeConstants.REMOTE_DATA_COMPONENTS.contains(column.getComponentType())) {
            return;
        }
        // 字典保存在分类树：options 为空时回写（级联写 JSON 树，其它写扁平文本）
        String synced = loadOptionsTextByCategoryType(categoryType, column.getComponentType());
        if (StringUtils.isEmpty(synced)) {
            return;
        }
        // 仅更新 options 列，避免半成品对象把 select_limit/date_format/relate_type 等默认值列覆盖
        sysLcModelColumnMapper.updateOptionsById(column.getId(), synced, DateUtils.getNowDate());
    }

    /**
     * 按 categoryType（表名_字段名）定位模型字段；优先最长表名前缀匹配。
     */
    private SysLcModelColumn findColumnByCategoryType(String categoryType) {
        String[] parts = categoryType.split("_");
        if (parts.length < 2) {
            return null;
        }
        for (int i = parts.length - 1; i >= 1; i--) {
            StringBuilder tableSb = new StringBuilder(parts[0]);
            for (int j = 1; j < i; j++) {
                tableSb.append('_').append(parts[j]);
            }
            StringBuilder colSb = new StringBuilder(parts[i]);
            for (int j = i + 1; j < parts.length; j++) {
                colSb.append('_').append(parts[j]);
            }
            SysLcModelTable table = getModelTableByTableName(tableSb.toString());
            if (table == null) {
                continue;
            }
            SysLcModelColumn col = sysLcModelColumnMapper.selectByTableIdAndColumnName(
                    table.getId(), colSb.toString());
            if (col != null) {
                return col;
            }
        }
        return null;
    }

    private String loadOptionsTextByCategoryType(String categoryType) {
        return loadOptionsTextByCategoryType(categoryType, null);
    }

    private String loadOptionsTextByCategoryType(String categoryType, String componentType) {
        SysCategoryTree query = new SysCategoryTree();
        query.setCategoryType(categoryType);
        List<SysCategoryTree> allNodes = categoryTreeService.selectSysCategoryTreeList(query);
        if (allNodes == null || allNodes.isEmpty()) {
            return null;
        }
        if ("cascader".equals(componentType) || "tree-select".equals(componentType)) {
            return buildOptionsJsonTreeFromCategoryNodes(allNodes);
        }
        return buildOptionsFromCategoryNodes(allNodes);
    }

    /** options 为空或仅占位 [] 视为未配置文本选项 */
    private static boolean isOptionsBlank(String options) {
        if (StringUtils.isEmpty(options)) {
            return true;
        }
        return "[]".equals(options.trim());
    }

    /**
     * 将分类树叶子/子节点转为文本 options：节点名,节点名（跳过类型根节点，不含 id）。
     */
    private static String buildOptionsFromCategoryNodes(List<SysCategoryTree> allNodes) {
        Set<Long> idSet = allNodes.stream()
                .map(SysCategoryTree::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        List<SysCategoryTree> optionNodes = allNodes.stream()
                .filter(node -> node.getId() != null)
                .filter(node -> node.getParentId() != null && idSet.contains(node.getParentId()))
                .sorted(Comparator
                        .comparing((SysCategoryTree n) -> n.getOrderNum() == null ? 0 : n.getOrderNum())
                        .thenComparing(SysCategoryTree::getId))
                .collect(Collectors.toList());
        if (optionNodes.isEmpty()) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (SysCategoryTree node : optionNodes) {
            String name = StringUtils.isNotEmpty(node.getNodeName()) ? node.getNodeName().trim() : "";
            if (StringUtils.isEmpty(name)) {
                continue;
            }
            parts.add(name);
        }
        return parts.isEmpty() ? null : String.join(",", parts);
    }

    /**
     * 级联/树选文本选项：把分类树转为 JSON 数组（id/label/name 均为节点名，保留 children）。
     * 业务字段存文本字面值，不再存分类树数字 ID。
     */
    private static String buildOptionsJsonTreeFromCategoryNodes(List<SysCategoryTree> allNodes) {
        if (allNodes == null || allNodes.isEmpty()) {
            return null;
        }
        Set<Long> idSet = allNodes.stream()
                .map(SysCategoryTree::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, List<SysCategoryTree>> childrenMap = new HashMap<>();
        SysCategoryTree typeRoot = null;
        for (SysCategoryTree node : allNodes) {
            if (node.getId() == null) {
                continue;
            }
            Long parentId = node.getParentId();
            if (parentId != null && idSet.contains(parentId)) {
                childrenMap.computeIfAbsent(parentId, k -> new ArrayList<>()).add(node);
            } else {
                typeRoot = node;
            }
        }
        if (typeRoot == null || typeRoot.getId() == null) {
            return null;
        }
        List<SysCategoryTree> tops = childrenMap.getOrDefault(typeRoot.getId(), Collections.emptyList());
        if (tops.isEmpty()) {
            return null;
        }
        tops.sort(Comparator
                .comparing((SysCategoryTree n) -> n.getOrderNum() == null ? 0 : n.getOrderNum())
                .thenComparing(SysCategoryTree::getId));
        JSONArray arr = buildOptionJsonNodes(tops, childrenMap);
        return arr.isEmpty() ? null : arr.toJSONString();
    }

    private static JSONArray buildOptionJsonNodes(List<SysCategoryTree> nodes,
            Map<Long, List<SysCategoryTree>> childrenMap) {
        JSONArray arr = new JSONArray();
        if (nodes == null) {
            return arr;
        }
        for (SysCategoryTree node : nodes) {
            String name = StringUtils.isNotEmpty(node.getNodeName()) ? node.getNodeName().trim() : "";
            if (StringUtils.isEmpty(name)) {
                continue;
            }
            JSONObject obj = new JSONObject();
            obj.put("id", name);
            obj.put("label", name);
            obj.put("name", name);
            List<SysCategoryTree> children = childrenMap.getOrDefault(node.getId(), Collections.emptyList());
            if (!children.isEmpty()) {
                children.sort(Comparator
                        .comparing((SysCategoryTree n) -> n.getOrderNum() == null ? 0 : n.getOrderNum())
                        .thenComparing(SysCategoryTree::getId));
                JSONArray childArr = buildOptionJsonNodes(children, childrenMap);
                if (!childArr.isEmpty()) {
                    obj.put("children", childArr);
                }
            }
            arr.add(obj);
        }
        return arr;
    }

    /**
     * 左树显示唯一性：清除同一表下其他字段的 isTree 标记
     */
    private void clearOtherTreeFields(SysLcModelColumn modelColumn) {
        SysLcModelColumn query = new SysLcModelColumn();
        query.setTableId(modelColumn.getTableId());
        List<SysLcModelColumn> siblings = sysLcModelColumnMapper.selectListWithParam(query);
        if (siblings == null || siblings.isEmpty()) {
            return;
        }
        for (SysLcModelColumn sibling : siblings) {
            if (!sibling.getId().equals(modelColumn.getId()) && sibling.getIsTree() != null && sibling.getIsTree() == 1) {
                sibling.setIsTree(0);
                sibling.setUpdateTime(DateUtils.getNowDate());
                sysLcModelColumnMapper.updateSysLcModelColumn(sibling);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcModelColumn", allEntries = true)
    public void updateModelColumnSort(List<SysLcModelColumn> columns) {
        if (columns == null || columns.isEmpty()) {
            return;
        }
        for (SysLcModelColumn column : columns) {
            // 仅更新排序号，避免半成品对象（仅 id/sortOrder）携带的默认值字段把其他列覆盖
            sysLcModelColumnMapper.updateSortOrderById(column.getId(), column.getSortOrder(), DateUtils.getNowDate());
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

        String targetCategoryType = modelTable.getTableName() + "_" + modelColumn.getColumnName();
        SysCategoryTree typeNodeQuery = new SysCategoryTree();
        typeNodeQuery.setCategoryType(targetCategoryType);
        typeNodeQuery.setParentId(formNodeId);
        List<SysCategoryTree> existingTypeNodes = categoryTreeService.selectSysCategoryTreeList(typeNodeQuery);
        if (existingTypeNodes != null && !existingTypeNodes.isEmpty()) {
            return;
        }

        SysCategoryTree typeNode = new SysCategoryTree();
        typeNode.setNodeName(modelColumn.getColumnComment() + "分类");
        typeNode.setCategoryType(targetCategoryType);
        typeNode.setParentId(formNodeId);
        typeNode.setStatus("0");
        typeNode.setOrderNum(0);
        categoryTreeService.insertSysCategoryTree(typeNode);

        String rawOptions = StringUtils.isNotEmpty(modelColumn.getOptions()) ? modelColumn.getOptions()
                : modelColumn.getRelateSearch();
        List<String> optionNames = parseOptionNodeNames(rawOptions);
        if (!optionNames.isEmpty()) {
            for (int i = 0; i < optionNames.size(); i++) {
                SysCategoryTree cat = new SysCategoryTree();
                cat.setNodeName(optionNames.get(i));
                cat.setCategoryType(targetCategoryType);
                cat.setParentId(typeNode.getId());
                cat.setStatus("0");
                cat.setOrderNum(i + 1);
                categoryTreeService.insertSysCategoryTree(cat);
            }
        } else {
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
                if (tbl.isEmpty())
                    continue;

                // 精确匹配关联表，避免 like 模糊查询误命中同前缀的表（如 lc_xtsyqk vs lc_xtsyqkywlqr）
                SysLcModelTable relateTable = getModelTableByTableName(tbl);
                if (relateTable == null)
                    continue;

                actualTableCount++;
                SysLcModelColumn relateColumnQuery = new SysLcModelColumn();
                relateColumnQuery.setTableId(relateTable.getId());
                relateColumnQuery.setColumnCategory("business");
                List<SysLcModelColumn> relateColumns = selectModelColumnListWithParam(relateColumnQuery);
                if (relateColumns != null) {
                    for (SysLcModelColumn c : relateColumns) {
                        String name = c.getColumnName();
                        fieldCountMap.put(name, fieldCountMap.getOrDefault(name, 0) + 1);

                        if (!aggregatedMetaMap.containsKey(name)) {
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
                            if (Integer.valueOf(1).equals(c.getIsQuery()))
                                aggregate.setIsQuery(1);
                            if (Integer.valueOf(1).equals(c.getIsList()))
                                aggregate.setIsList(1);
                            if (Integer.valueOf(1).equals(c.getIsDetail()))
                                aggregate.setIsDetail(1);
                        }
                    }
                }
            }
            for (Map.Entry<String, SysLcModelColumn> entry : aggregatedMetaMap.entrySet()) {
                String name = entry.getKey();
                if (fieldCountMap.get(name) == actualTableCount && actualTableCount > 0) {
                    fieldMetaMap.put(name, entry.getValue());
                }
            }
        } else {
            // 精确匹配关联表，避免 like 模糊查询误命中同前缀的表（如 lc_xtsyqk vs lc_xtsyqkywlqr）
            SysLcModelTable relateTable = getModelTableByTableName(relateTableName);
            if (relateTable != null) {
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

        if (searchColumns.isEmpty() && !fieldMetaMap.isEmpty()) {
            searchColumns.add(simplifyRelateColumn(fieldMetaMap.values().iterator().next()));
        }
        if (listColumns.isEmpty() && !fieldMetaMap.isEmpty()) {
            int count = 0;
            for (SysLcModelColumn c : fieldMetaMap.values()) {
                listColumns.add(simplifyRelateColumn(c));
                if (++count >= 3)
                    break;
            }
        }

        configVo.setShowColumnName(showColumnName);
        configVo.setSearchColumns(searchColumns);
        configVo.setListColumns(listColumns);

        return configVo;
    }

    private SysLcColumnVo simplifyRelateColumn(SysLcModelColumn column) {
        SysLcColumnVo vo = new SysLcColumnVo();
        vo.setColumnName(column.getColumnName());
        vo.setColumnComment(column.getColumnComment());
        vo.setHtmlType(column.getComponentType());
        vo.setColumnType(column.getColumnType());
        vo.setIsRequired(column.getIsRequired() != null ? column.getIsRequired().toString() : "0");
        vo.setRelateSearch(column.getRelateSearch());
        vo.setOptions(column.getOptions());
        vo.setRelate(column.getRelate());
        vo.setSelectLimit(column.getSelectLimit());

        if (StringUtils.isNotEmpty(column.getRelate())) {
            vo.setOptionType("remote");
        } else if (StringUtils.isNotEmpty(column.getRelateSearch())) {
            vo.setOptionType("static");
        }

        return vo;
    }

    private void validateModelColumn(SysLcModelColumn modelColumn) {
        // ① 标识符与类型校验：防止 DDL 注入（${} 直接拼接）
        SqlDdlValidator.validateIdentifier(modelColumn.getColumnName(), "字段物理名称");
        SqlDdlValidator.validateColumnType(modelColumn.getColumnType());
        SqlDdlValidator.validateComment(modelColumn.getColumnComment(), "字段名称");

        // ② 关联字段业务校验（原有逻辑）
        if ("input-relate".equals(modelColumn.getComponentType()) &&
                ("part_fill".equals(modelColumn.getRelateType()))) {
            if (StringUtils.isEmpty(modelColumn.getRelateSearch())) {
                throw new ServiceException("部分填写或快速添加模式下，必须配置搜索条件（填写字段配置词）");
            }
        }
    }

    @Override
    public int countByCategoryId(Long categoryId) {
        return sysLcModelTableMapper.countByCategoryId(categoryId);
    }

    @Override
    public void executeCreateTableDdl(String tableName, String tableComment) {
        SqlDdlValidator.validateIdentifier(tableName, "物理表名");
        SqlDdlValidator.validateComment(tableComment, "模型描述");
        log.info("[LC-DDL] operator={}, action=CREATE_TABLE, table={}, comment={}",
                resolveDdlOperator(), tableName, tableComment);
        sysLcModelTableMapper.createPhysicalTable(tableName, tableComment);
    }

    @Override
    public void executeAddColumnDdl(String tableName, String columnName, String columnType, String columnComment) {
        SqlDdlValidator.validateColumnDdl(tableName, columnName, columnType, columnComment);
        log.info("[LC-DDL] operator={}, action=ADD_COLUMN, table={}, column={}, type={}, comment={}",
                resolveDdlOperator(), tableName, columnName, columnType, columnComment);
        sysLcModelColumnMapper.addPhysicalColumn(tableName, columnName, columnType, columnComment);
    }

    /**
     * 解析 DDL 操作人：HTTP 请求取登录用户；MQ 异步无登录上下文时记为 system。
     */
    private String resolveDdlOperator() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception e) {
            return "system";
        }
    }

    @Override
    public List<SysLcModelColumnSimpleVo> selectBusinessColumnSimpleList(String tableName) {
        SysLcModelTable modelTable = getModelTableByTableName(tableName);
        if (modelTable == null) {
            return new ArrayList<>();
        }

        List<SysLcModelColumn> columns = selectModelColumnList(modelTable.getId());

        List<SysLcModelColumnSimpleVo> result = new ArrayList<>();
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                if (!"business".equals(col.getColumnCategory())) {
                    continue;
                }
                SysLcModelColumnSimpleVo vo = new SysLcModelColumnSimpleVo();
                vo.setId(col.getId());
                vo.setColumnName(col.getColumnName());
                vo.setColumnComment(col.getColumnComment());
                vo.setComponentType(col.getComponentType());
                vo.setIsList(col.getIsList());
                vo.setIsQuery(col.getIsQuery());
                vo.setSortOrder(col.getSortOrder());
                vo.setOptions(col.getOptions());
                vo.setOptionType(col.getOptionType());
                vo.setIsRequired(col.getIsRequired());
                vo.setIsInsert(col.getIsInsert());
                vo.setIsEdit(col.getIsEdit());
                vo.setIsDetail(col.getIsDetail());
                vo.setDateFormat(col.getDateFormat());
                vo.setRelate(col.getRelate());
                vo.setRelateType(col.getRelateType());
                vo.setSelectLimit(col.getSelectLimit());
                vo.setAutoWrite(col.getAutoWrite());
                vo.setAutoWritePromptId(col.getAutoWritePromptId());
                result.add(vo);
            }
        }
        return result;
    }
}
