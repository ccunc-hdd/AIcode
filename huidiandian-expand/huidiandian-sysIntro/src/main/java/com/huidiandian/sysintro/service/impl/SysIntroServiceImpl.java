package com.huidiandian.sysintro.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.PinyinUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.sysintro.domain.dto.FieldGroupSaveDTO;
import com.huidiandian.sysintro.domain.dto.GenerateTestDataDTO;
import com.huidiandian.sysintro.domain.dto.WorkflowSaveDTO;
import com.huidiandian.sysintro.domain.vo.AutoConfigTabModuleVO;
import com.huidiandian.sysintro.domain.vo.AutoConfigTabResultVO;
import com.huidiandian.sysintro.domain.vo.FieldGroupSaveResultVO;
import com.huidiandian.sysintro.domain.vo.LeftTreeCheckVO;
import com.huidiandian.sysintro.domain.vo.LeftTreeConfigResultVO;
import com.huidiandian.sysintro.domain.vo.ListTrimCheckVO;
import com.huidiandian.sysintro.domain.vo.ListTrimFieldVO;
import com.huidiandian.sysintro.domain.vo.ListTrimResultVO;
import com.huidiandian.sysintro.domain.vo.ModuleFieldBriefVO;
import com.huidiandian.sysintro.domain.vo.ModuleFieldGroupCheckVO;
import com.huidiandian.sysintro.domain.vo.ModuleInfoVO;
import com.huidiandian.sysintro.domain.vo.ModuleRelateCheckVO;
import com.huidiandian.sysintro.domain.vo.ModuleRelateFieldVO;
import com.huidiandian.sysintro.domain.vo.ModuleWorkflowCheckVO;
import com.huidiandian.sysintro.domain.vo.WorkflowCheckResultVO;
import com.huidiandian.sysintro.domain.vo.WorkflowSaveResultVO;
import com.huidiandian.sysintro.mapper.SysIntroFlowMapper;
import com.huidiandian.sysintro.service.ISysIntroService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 系统介绍服务实现类
 * 
 * @author huidiandian
 */
@Service
public class SysIntroServiceImpl implements ISysIntroService {

    private static final Logger log = LoggerFactory.getLogger(SysIntroServiceImpl.class);

    @Autowired
    private ISysCategoryTreeService categoryTreeService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private ISysLcDataService dataService;

    @Autowired
    private SysIntroFlowMapper flowMapper;

    private static final String CATEGORY_TYPE_NODE = "module_type";

    /** 关联到业务模块字段的组件类型 */
    private static final String RELATE_COMPONENT_TYPE = "input-relate";

    /** 选项卡显示开启标记 */
    private static final String TAB_DISPLAY_ON = "1";

    /** 业务字段类别 */
    private static final String COLUMN_CATEGORY_BUSINESS = "business";

    /** AI 测试助手步骤进度记录的系统参数 Key（存 JSON：步骤ID -> 进度百分比） */
    private static final String STEP_PROGRESS_CONFIG_KEY = "sys.assist.stepProgress";

    /** 分组说明字段（remark）组件类型 */
    private static final String REMARK_COMPONENT_TYPE = "remark";

    /** AI 自动分组的字段数量下限（字段数小于该值时跳过） */
    private static final int GROUP_FIELD_MIN = 9;

    /** 分组说明字段的物理列类型 */
    private static final String REMARK_COLUMN_TYPE = "text";

    /** 工作流启用标记（1启用 0禁用） */
    private static final String WORKFLOW_ENABLED_ON = "1";

    /** 支持左树显示的选择类组件类型（与字段设计页 TREE_DISPLAY_COMPONENTS 一致） */
    private static final Set<String> TREE_DISPLAY_COMPONENTS =
            Set.of("select", "radio", "cascader", "tree-select");

    /** 左树字段的选项数量下限：须超过 2 个选项 */
    private static final int TREE_OPTION_MIN = 2;

    /** 远程数据源类型：选项来自分类树（字段设计页「左树显示」开关仅对 remote 字段可见） */
    private static final String REMOTE_OPTION_TYPE = "remote";

    /** 列表字段精简：可保留列表页显示的基础字段（文本、数字、日期、评分、滑块、进度条、城市级联、选择类） */
    private static final Set<String> LIST_KEEP_COMPONENTS =
            Set.of("input", "input-number", "date-picker", "rate", "slider", "progress",
                    "city-select", "select", "radio", "cascader", "tree-select");

    /** 列表字段精简：每个模块最多保留列表页显示的字段数 */
    private static final int LIST_KEEP_LIMIT = 6;

    @Override
    public List<ModuleInfoVO> getModuleList() {
        // 1. 获取所有模块类型分类（用于获取分类名称）
        SysCategoryTree categoryQuery = new SysCategoryTree();
        categoryQuery.setCategoryType("module_type");
        List<SysCategoryTree> categories = categoryTreeService.selectSysCategoryTreeList(categoryQuery)
                .stream()
                // 过滤掉指定 id 的分类
                .filter(c -> !Long.valueOf(343400000000000001L).equals(c.getId()))
                .toList();

        // 2. 构建分类ID到分类名称的映射
        Map<Long, String> categoryMap = categories.stream()
                .collect(Collectors.toMap(SysCategoryTree::getId, SysCategoryTree::getNodeName, (v1, v2) -> v1));

        // 3. 获取所有模块（使用分页查询接口，但不分页，获取全部数据）
        SysLcModelTable tableQuery = new SysLcModelTable();
        List<SysLcModelTable> allTables = modelService.selectModelTableListWithParam(tableQuery);

        // 4. 构建模块信息列表
        List<ModuleInfoVO> moduleList = new ArrayList<>();
        for (SysLcModelTable table : allTables) {
            // 过滤内置系统分类（用户信息、部门等系统模块），与字段分组/工作流检查口径一致
            if (Long.valueOf(343400000000000001L).equals(table.getCategoryId())) {
                continue;
            }
            ModuleInfoVO vo = new ModuleInfoVO();
            vo.setModuleId(table.getId());
            vo.setModuleName(table.getModuleName());
            vo.setTableName(table.getTableName());
            vo.setSubsystemId(table.getCategoryId());
            // 将 subsystemName 设置为模块的归属分类名称
            vo.setSubsystemName(categoryMap.getOrDefault(table.getCategoryId(), "未分类"));
            vo.setModuleComment(table.getTableComment());
            vo.setOrderNum(table.getOrderNum());

            // 5. 获取模块中的数据数量
            try {
                TableDataInfo tableData = dataService.selectList(table.getTableName(), new HashMap<>());
                List<?> list = tableData != null ? tableData.getRows() : null;
                long count = list != null ? list.size() : 0;
                vo.setDataCount(count);
            } catch (Exception e) {
                // 如果查询失败，设置为0
                vo.setDataCount(0L);
            }

            moduleList.add(vo);
        }

        // 6. 按排序号排序
        moduleList.sort(Comparator.comparing(ModuleInfoVO::getOrderNum, Comparator.nullsLast(Integer::compareTo)));

        return moduleList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateTestData(GenerateTestDataDTO dto) {
        if (dto.getModuleId() == null) {
            throw new IllegalArgumentException("模块ID不能为空");
        }

        // 1. 获取模块信息
        SysLcModelTable table = modelService.getModelTableById(dto.getModuleId());
        if (table == null) {
            throw new IllegalArgumentException("模块不存在");
        }

        // 2. 获取模块的所有字段
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(dto.getModuleId());
        if (columns == null || columns.isEmpty()) {
            throw new IllegalArgumentException("模块没有配置字段");
        }

        // 3. 过滤出可插入的字段（isInsert=1）
        List<SysLcModelColumn> insertableColumns = columns.stream()
                .filter(col -> Integer.valueOf(1).equals(col.getIsInsert()))
                .filter(col -> !"id".equalsIgnoreCase(col.getColumnName()))
                .collect(Collectors.toList());

        if (insertableColumns.isEmpty()) {
            throw new IllegalArgumentException("模块没有可插入的字段");
        }

        log.info("开始为模块 [{}] 生成测试数据", table.getModuleName());

        // 4. 批量生成测试数据
        List<Map<String, Object>> dataList = new ArrayList<>();
        Random random = new Random();

        // 检查是否有 AI 生成的测试用例
        String aiPrompt = dto.getAiPrompt();
        if (aiPrompt != null && !aiPrompt.trim().isEmpty()) {
            // 使用 AI 生成的测试用例
            try {
                JSONArray testCases = JSON.parseArray(aiPrompt);
                if (testCases != null && !testCases.isEmpty()) {
                    log.info("使用 AI 生成的 {} 条测试用例", testCases.size());
                    
                    for (int i = 0; i < testCases.size(); i++) {
                        JSONObject testCase = testCases.getJSONObject(i);
                        Map<String, Object> rowData = generateRowFromTestCase(
                            insertableColumns, testCase, random, i + 1
                        );
                        dataList.add(rowData);
                    }
                } else {
                    // 如果解析失败，回退到随机生成
                    int count = dto.getCount() != null && dto.getCount() > 0 ? dto.getCount() : 10;
                    log.warn("AI 测试用例解析失败，回退到随机生成 {} 条数据", count);
                    for (int i = 0; i < count; i++) {
                        Map<String, Object> rowData = generateRandomRow(insertableColumns, random, i + 1);
                        dataList.add(rowData);
                    }
                }
            } catch (Exception e) {
                log.error("解析 AI 测试用例失败，回退到随机生成", e);
                int count = dto.getCount() != null && dto.getCount() > 0 ? dto.getCount() : 10;
                for (int i = 0; i < count; i++) {
                    Map<String, Object> rowData = generateRandomRow(insertableColumns, random, i + 1);
                    dataList.add(rowData);
                }
            }
        } else {
            // 没有 AI 测试用例，使用随机生成
            int count = dto.getCount() != null && dto.getCount() > 0 ? dto.getCount() : 10;
            log.info("未提供 AI 测试用例，随机生成 {} 条数据", count);
            for (int i = 0; i < count; i++) {
                Map<String, Object> rowData = generateRandomRow(insertableColumns, random, i + 1);
                dataList.add(rowData);
            }
        }

        // 5. 批量插入数据
        try {
            List<Long> ids = dataService.insertDataBatch(table.getTableName(), dataList);
            log.info("成功为模块 [{}] 生成 {} 条测试数据", table.getModuleName(), ids.size());
            return ids.size();
        } catch (Exception e) {
            log.error("生成测试数据失败", e);
            throw new RuntimeException("生成测试数据失败: " + e.getMessage());
        }
    }

    /**
     * 生成一行随机测试数据
     */
    private Map<String, Object> generateRandomRow(List<SysLcModelColumn> columns, Random random, int index) {
        Map<String, Object> rowData = new HashMap<>();

        for (SysLcModelColumn column : columns) {
            String columnName = column.getColumnName();
            String componentType = column.getComponentType();
            String columnType = column.getColumnType();

            // 跳过系统字段
            if (isSystemField(columnName)) {
                continue;
            }

            // 根据组件类型生成随机数据
            Object value = generateRandomValue(componentType, columnType, column.getColumnComment(), random, index);
            
            if (value != null) {
                rowData.put(columnName, value);
            }
        }

        return rowData;
    }

    /**
     * 根据 AI 测试用例生成一行测试数据
     * @param columns 可插入的字段列表
     * @param testCase AI 生成的测试用例 JSON 对象（键为 columnName，值为期望的字段值）
     * @param random 随机数生成器
     * @param index 索引
     * @return 一行测试数据
     */
    private Map<String, Object> generateRowFromTestCase(List<SysLcModelColumn> columns, JSONObject testCase, Random random, int index) {
        Map<String, Object> rowData = new HashMap<>();

        for (SysLcModelColumn column : columns) {
            String columnName = column.getColumnName();
            String componentType = column.getComponentType();
            String columnType = column.getColumnType();
            String columnComment = column.getColumnComment();

            // 跳过系统字段
            if (isSystemField(columnName)) {
                continue;
            }

            // 检查 testCase 中是否有与 columnName 匹配的键
            Object value = null;
            if (testCase.containsKey(columnName)) {
                // 如果 testCase 中有该字段，直接使用其值
                value = testCase.get(columnName);
                log.debug("字段 [{}] 使用 AI 提供的值: {}", columnName, value);
            } else {
                // 如果 testCase 中没有该字段，根据字段类型生成默认值
                value = generateValidValue(componentType, columnType, columnComment, random, index);
                log.debug("字段 [{}] 使用自动生成的值: {}", columnName, value);
            }
            
            // 确保至少添加一个字段值，避免空数据
            if (value != null || rowData.isEmpty()) {
                rowData.put(columnName, value != null ? value : generateValidValue(componentType, columnType, columnComment, random, index));
            }
        }

        return rowData;
    }

    /**
     * 判断是否为系统字段
     */
    private boolean isSystemField(String columnName) {
        Set<String> systemFields = new HashSet<>(Arrays.asList(
                "create_by", "create_time", "update_by", "update_time",
                "del_flag", "audit_status", "user_id", "dept_id", "unit_id"
        ));
        return systemFields.contains(columnName.toLowerCase());
    }

    /**
     * 根据组件类型生成随机值
     */
    private Object generateRandomValue(String componentType, String columnType, String comment, Random random, int index) {
        if (componentType == null) {
            return generateSimpleRandomValue(columnType, comment, random, index);
        }

        switch (componentType.toLowerCase()) {
            case "input":
            case "textarea":
                return generateTextValue(comment, index);
            case "number":
            case "input-number":
                return random.nextInt(10000);
            case "date":
            case "datetime":
                return DateUtils.getTime();
            case "select":
            case "radio":
                return String.valueOf(random.nextInt(5) + 1);
            case "checkbox":
                return String.valueOf(random.nextInt(3) + 1) + "," + String.valueOf(random.nextInt(3) + 4);
            case "switch":
                return random.nextBoolean() ? "1" : "0";
            default:
                return generateSimpleRandomValue(columnType, comment, random, index);
        }
    }

    /**
     * 生成有效的字段值（非空）
     */
    private Object generateValidValue(String componentType, String columnType, String comment, Random random, int index) {
        if (componentType == null) {
            return generateSimpleRandomValue(columnType, comment, random, index);
        }

        switch (componentType.toLowerCase()) {
            case "input-text":
            case "input":
            case "textarea":
                return generateTextValue(comment, index);
            case "number":
            case "input-number":
                return random.nextInt(10000);
            case "date":
            case "datetime":
                return DateUtils.getTime();
            case "select":
            case "radio":
                return String.valueOf(random.nextInt(5) + 1);
            case "checkbox":
                return String.valueOf(random.nextInt(3) + 1) + "," + String.valueOf(random.nextInt(3) + 4);
            case "switch":
                return random.nextBoolean() ? "1" : "0";
            case "editor":
            case "rich-text":
                return "<p>测试内容_" + index + "</p>";
            default:
                return generateSimpleRandomValue(columnType, comment, random, index);
        }
    }

    /**
     * 生成简单类型的随机值
     */
    private Object generateSimpleRandomValue(String columnType, String comment, Random random, int index) {
        if (columnType == null) {
            return generateTextValue(comment, index);
        }

        String type = columnType.toUpperCase();
        if (type.contains("INT") || type.contains("BIGINT")) {
            return random.nextInt(10000);
        } else if (type.contains("DECIMAL") || type.contains("FLOAT") || type.contains("DOUBLE")) {
            return Math.round(random.nextDouble() * 10000 * 100.0) / 100.0;
        } else if (type.contains("DATE") || type.contains("TIME")) {
            return DateUtils.getTime();
        } else {
            return generateTextValue(comment, index);
        }
    }

    /**
     * 生成文本值
     */
    private String generateTextValue(String comment, int index) {
        if (comment == null || comment.trim().isEmpty()) {
            return "测试数据_" + index;
        }
        return comment + "_" + index;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteTestDataByModuleId(Long moduleId) {
        if (moduleId == null) {
            throw new IllegalArgumentException("模块ID不能为空");
        }

        // 1. 获取模块信息
        SysLcModelTable table = modelService.getModelTableById(moduleId);
        if (table == null) {
            throw new IllegalArgumentException("模块不存在");
        }

        // 2. 获取所有记录
        Map<String, Object> params = new HashMap<>();
        params.put("pageNum", 1);
        params.put("pageSize", 1000000);
        TableDataInfo tableData = dataService.selectList(table.getTableName(), params);
        List<?> rows = tableData != null ? tableData.getRows() : null;
        if (rows == null || rows.isEmpty()) {
            return 0;
        }

        // 3. 提取ID列表
        List<Long> ids = new ArrayList<>();
        for (Object row : rows) {
            if (row instanceof Map) {
                Object idObj = ((Map<?, ?>) row).get("id");
                if (idObj != null) {
                    ids.add(Long.valueOf(idObj.toString()));
                }
            }
        }

        if (ids.isEmpty()) {
            return 0;
        }

        // 4. 逻辑删除
        return dataService.deleteDataByIds(table.getTableName(), ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteAllTestData() {
        // 1. 获取所有模块，仅处理业务模块（表名以 lc_ 开头）
        SysLcModelTable tableQuery = new SysLcModelTable();
        List<SysLcModelTable> allTables = modelService.selectModelTableListWithParam(tableQuery)
                .stream()
                .filter(t -> t.getTableName() != null && t.getTableName().toLowerCase().startsWith("lc_"))
                .toList();

        int totalDeleted = 0;
        for (SysLcModelTable table : allTables) {
            try {
                totalDeleted += deleteTestDataByModuleId(table.getId());
            } catch (Exception e) {
                log.warn("清空模块 [{}] 测试数据失败: {}", table.getModuleName(), e.getMessage());
            }
        }
        return totalDeleted;
    }

    @Override
    public List<ModuleRelateCheckVO> getRelateCheckList() {
        Map<String, SysLcModelTable> moduleMap = loadModuleTableMap();
        Map<Long, List<SysLcModelColumn>> columnsByTable = loadColumnsGroupByTable();
        Map<Long, String> categoryNameMap = loadCategoryNameMap();

        List<ModuleRelateCheckVO> result = new ArrayList<>();
        for (RelateCheckInfo info : scanRelateInfo(moduleMap, columnsByTable, categoryNameMap)) {
            result.add(buildRelateCheckVO(info, moduleMap));
        }
        // 按模块排序号排序
        result.sort(Comparator.comparing(ModuleRelateCheckVO::getOrderNum,
                Comparator.nullsLast(Integer::compareTo)));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AutoConfigTabResultVO autoConfigRelateTab() {
        Map<String, SysLcModelTable> moduleMap = loadModuleTableMap();
        Map<Long, List<SysLcModelColumn>> columnsByTable = loadColumnsGroupByTable();
        Map<Long, String> categoryNameMap = loadCategoryNameMap();

        AutoConfigTabResultVO result = new AutoConfigTabResultVO();
        List<SysLcModelColumn> toUpdateColumns = new ArrayList<>();
        for (RelateCheckInfo info : scanRelateInfo(moduleMap, columnsByTable, categoryNameMap)) {
            // 仅处理满足自动配置条件的模块：相关字段>=2 且全部未设置选项卡显示
            if (!info.needAutoConfig()) {
                continue;
            }
            AutoConfigTabModuleVO moduleResult = new AutoConfigTabModuleVO();
            moduleResult.setModuleId(info.table.getId());
            moduleResult.setModuleName(info.table.getModuleName());
            moduleResult.setFieldCount(info.relateColumns.size());
            result.getModules().add(moduleResult);
            // 将该模块的全部相关字段设置为选项卡显示
            for (SysLcModelColumn column : info.relateColumns) {
                column.setTabDisplay(TAB_DISPLAY_ON);
                toUpdateColumns.add(column);
            }
        }
        if (!toUpdateColumns.isEmpty()) {
            modelService.batchSaveModelColumn(toUpdateColumns);
        }
        result.setModuleCount(result.getModules().size());
        result.setFieldCount(toUpdateColumns.size());
        return result;
    }

    @Override
    public List<LeftTreeCheckVO> getLeftTreeCheckList() {
        List<LeftTreeCheckVO> result = scanLeftTreeCandidates();
        // 按模块排序号排序
        result.sort(Comparator.comparing(LeftTreeCheckVO::getOrderNum,
                Comparator.nullsLast(Integer::compareTo)));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LeftTreeConfigResultVO configLeftTree(List<Long> columnIds) {
        if (columnIds == null || columnIds.isEmpty()) {
            throw new IllegalArgumentException("请至少选择一个模块");
        }
        Set<Long> selectedIds = new HashSet<>(columnIds);
        // 与当前扫描结果取交集：仅配置「仍在弹窗清单中且当前仍满足左树配置条件」的模块
        List<LeftTreeCheckVO> configured = scanLeftTreeCandidates().stream()
                .filter(vo -> selectedIds.contains(vo.getColumnId()))
                .toList();
        for (LeftTreeCheckVO vo : configured) {
            // 仅更新 id/isTree，复用模型服务的「同模块仅一个左树字段」约束
            SysLcModelColumn update = new SysLcModelColumn();
            update.setId(vo.getColumnId());
            update.setTableId(vo.getModuleId());
            update.setIsTree(1);
            modelService.updateModelColumn(update);
            log.info("模块 [{}] 的字段 [{}] 已设置为左树显示", vo.getModuleName(), vo.getColumnComment());
        }
        LeftTreeConfigResultVO result = new LeftTreeConfigResultVO();
        result.setModuleCount(configured.size());
        result.setItems(configured);
        return result;
    }

    @Override
    public List<ListTrimCheckVO> getListTrimCheckList() {
        return scanListTrimPlans().stream()
                .map(SysIntroServiceImpl::toListTrimCheckVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ListTrimResultVO configListTrim() {
        List<ModuleTrimPlan> plans = scanListTrimPlans();
        int closeCount = 0;
        int enableCount = 0;
        for (ModuleTrimPlan plan : plans) {
            for (SysLcModelColumn column : plan.toDisableColumns) {
                applyListDisplay(column, 0);
                closeCount++;
            }
            for (SysLcModelColumn column : plan.toEnableColumns) {
                applyListDisplay(column, 1);
                enableCount++;
            }
            log.info("模块 [{}] 列表字段精简：保留 {} 个、关闭 {} 个、新开启 {} 个",
                    plan.table.getModuleName(), plan.keepColumns.size(),
                    plan.toDisableColumns.size(), plan.toEnableColumns.size());
        }
        ListTrimResultVO result = new ListTrimResultVO();
        result.setModuleCount(plans.size());
        result.setCloseCount(closeCount);
        result.setEnableCount(enableCount);
        result.setItems(plans.stream()
                .map(SysIntroServiceImpl::toListTrimCheckVO)
                .toList());
        return result;
    }

    @Override
    public Map<String, Integer> getStepProgress() {
        Map<String, Integer> progress = new HashMap<>();
        String value = configService.selectConfigByKey(STEP_PROGRESS_CONFIG_KEY);
        if (StringUtils.isNotEmpty(value)) {
            JSONObject json = JSON.parseObject(value);
            if (json != null) {
                json.forEach((key, val) -> {
                    if (val != null) {
                        progress.put(key, Integer.valueOf(val.toString()));
                    }
                });
            }
        }
        return progress;
    }

    @Override
    public void markStepFinished(int stepId) {
        Map<String, Integer> progress = getStepProgress();
        progress.put(String.valueOf(stepId), 100);
        configService.updateConfigValueByKey(STEP_PROGRESS_CONFIG_KEY, JSON.toJSONString(progress));
    }

    @Override
    public WorkflowCheckResultVO getModuleWorkflowCheckList() {
        // 1. 模块清单（与字段分组检查口径一致：过滤内置系统分类）
        List<ModuleWorkflowCheckVO> modules = new ArrayList<>();
        Map<String, SysLcModelTable> moduleMap = loadModuleTableMap();
        Map<Long, String> categoryNameMap = loadCategoryNameMap();
        for (SysLcModelTable table : moduleMap.values()) {
            if (Long.valueOf(343400000000000001L).equals(table.getCategoryId())) {
                continue;
            }
            ModuleWorkflowCheckVO vo = new ModuleWorkflowCheckVO();
            vo.setModuleId(table.getId());
            vo.setModuleName(table.getModuleName());
            vo.setTableName(table.getTableName());
            vo.setModuleComment(table.getTableComment());
            vo.setSubsystemName(categoryNameMap.getOrDefault(table.getCategoryId(), "未分类"));
            vo.setOrderNum(table.getOrderNum());
            vo.setFlowCode(table.getFlowCode());
            vo.setIsWorkflowEnabled(table.getIsWorkflowEnabled());
            modules.add(vo);
        }
        modules.sort(Comparator.comparing(ModuleWorkflowCheckVO::getOrderNum,
                Comparator.nullsLast(Integer::compareTo)));

        // 2. 已发布的工作流定义列表
        WorkflowCheckResultVO result = new WorkflowCheckResultVO();
        result.setModules(modules);
        result.setFlows(flowMapper.selectPublishedFlows());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkflowSaveResultVO saveModuleWorkflow(WorkflowSaveDTO dto) {
        if (dto == null || dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new IllegalArgumentException("工作流配置列表不能为空");
        }
        int enabledCount = 0;
        for (WorkflowSaveDTO.WorkflowItem item : dto.getItems()) {
            if (item.getModuleId() == null) {
                throw new IllegalArgumentException("模块ID不能为空");
            }
            if (WORKFLOW_ENABLED_ON.equals(item.getEnabled())
                    && StringUtils.isEmpty(item.getFlowCode())) {
                throw new IllegalArgumentException("模块ID【" + item.getModuleId()
                        + "】启用工作流时必须绑定流程编码");
            }
            SysLcModelTable update = new SysLcModelTable();
            update.setId(item.getModuleId());
            update.setFlowCode(item.getFlowCode());
            update.setIsWorkflowEnabled(item.getEnabled());
            modelService.updateModelTable(update);
            if (WORKFLOW_ENABLED_ON.equals(item.getEnabled())) {
                enabledCount++;
            }
        }
        WorkflowSaveResultVO result = new WorkflowSaveResultVO();
        result.setModuleCount(dto.getItems().size());
        result.setEnabledCount(enabledCount);
        return result;
    }

    @Override
    public List<ModuleFieldGroupCheckVO> getFieldGroupCheckList() {
        Map<String, SysLcModelTable> moduleMap = loadModuleTableMap();
        Map<Long, List<SysLcModelColumn>> columnsByTable = loadColumnsGroupByTable();
        Map<Long, String> categoryNameMap = loadCategoryNameMap();

        List<ModuleFieldGroupCheckVO> result = new ArrayList<>();
        for (SysLcModelTable table : moduleMap.values()) {
            // 与模块列表保持一致：过滤内置系统分类
            if (Long.valueOf(343400000000000001L).equals(table.getCategoryId())) {
                continue;
            }
            List<SysLcModelColumn> columns = columnsByTable.getOrDefault(table.getId(), Collections.emptyList())
                    .stream()
                    .filter(c -> COLUMN_CATEGORY_BUSINESS.equals(c.getColumnCategory()))
                    // 按表单渲染顺序排列（与 pc-form.js 一致：sort_order 升序）
                    .sorted(Comparator.comparing(SysLcModelColumn::getSortOrder,
                            Comparator.nullsLast(Integer::compareTo)))
                    .toList();

            ModuleFieldGroupCheckVO vo = new ModuleFieldGroupCheckVO();
            vo.setModuleId(table.getId());
            vo.setModuleName(table.getModuleName());
            vo.setTableName(table.getTableName());
            vo.setSubsystemName(categoryNameMap.getOrDefault(table.getCategoryId(), "未分类"));
            vo.setOrderNum(table.getOrderNum());

            // 分组说明字段（remark）计入分组数量；其余业务字段计入字段数量并提供简要信息
            List<ModuleFieldBriefVO> fields = new ArrayList<>();
            List<String> groupNames = new ArrayList<>();
            for (SysLcModelColumn column : columns) {
                if (REMARK_COMPONENT_TYPE.equals(column.getComponentType())) {
                    groupNames.add(StringUtils.isNotEmpty(column.getColumnComment())
                            ? column.getColumnComment() : column.getColumnName());
                    continue;
                }
                ModuleFieldBriefVO brief = new ModuleFieldBriefVO();
                brief.setColumnName(column.getColumnName());
                brief.setColumnComment(StringUtils.isNotEmpty(column.getColumnComment())
                        ? column.getColumnComment() : column.getColumnName());
                brief.setComponentType(column.getComponentType());
                fields.add(brief);
            }
            vo.setFieldCount(fields.size());
            vo.setGroupCount(groupNames.size());
            vo.setGroupNames(groupNames);
            vo.setFields(fields);
            // 满足 AI 自动分组条件：字段数 >= 9 且尚未配置任何分组
            vo.setAutoGroup(fields.size() >= GROUP_FIELD_MIN && groupNames.isEmpty());
            result.add(vo);
        }
        // 按模块排序号排序
        result.sort(Comparator.comparing(ModuleFieldGroupCheckVO::getOrderNum,
                Comparator.nullsLast(Integer::compareTo)));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FieldGroupSaveResultVO saveFieldGroup(FieldGroupSaveDTO dto) {
        if (dto == null || dto.getModuleId() == null) {
            throw new IllegalArgumentException("模块ID不能为空");
        }
        List<FieldGroupSaveDTO.FieldGroupItem> groups = dto.getGroups();
        if (groups == null || groups.isEmpty()) {
            throw new IllegalArgumentException("分组列表不能为空");
        }

        // 1. 获取模块信息与全部字段
        SysLcModelTable table = modelService.getModelTableById(dto.getModuleId());
        if (table == null) {
            throw new IllegalArgumentException("模块不存在");
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(dto.getModuleId());
        if (columns == null || columns.isEmpty()) {
            throw new IllegalArgumentException("模块没有配置字段");
        }

        // 2. 防御：已存在分组说明字段（remark）时不允许重复分组
        boolean hasRemark = columns.stream()
                .anyMatch(c -> REMARK_COMPONENT_TYPE.equals(c.getComponentType()));
        if (hasRemark) {
            throw new IllegalArgumentException("模块【" + table.getModuleName()
                    + "】已存在分组说明字段，请先清理后再执行");
        }

        // 3. 校验分组内容：组名非空且不重复、字段必须属于本模块业务字段且不重复
        Map<String, SysLcModelColumn> columnMap = new HashMap<>();
        Set<String> allColumnNames = new HashSet<>();
        for (SysLcModelColumn column : columns) {
            if (COLUMN_CATEGORY_BUSINESS.equals(column.getColumnCategory())
                    && StringUtils.isNotEmpty(column.getColumnName())) {
                columnMap.put(column.getColumnName(), column);
                allColumnNames.add(column.getColumnName());
            }
        }
        Set<String> usedGroupNames = new HashSet<>();
        Set<String> usedColumns = new HashSet<>();
        for (FieldGroupSaveDTO.FieldGroupItem group : groups) {
            String name = group.getName() == null ? "" : group.getName().trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("分组名称不能为空");
            }
            if (!usedGroupNames.add(name)) {
                throw new IllegalArgumentException("分组名称重复：" + name);
            }
            if (group.getColumns() == null || group.getColumns().isEmpty()) {
                throw new IllegalArgumentException("分组【" + name + "】没有选择字段");
            }
            for (String columnName : group.getColumns()) {
                if (!columnMap.containsKey(columnName)) {
                    throw new IllegalArgumentException("分组【" + name + "】包含不属于本模块的字段：" + columnName);
                }
                if (!usedColumns.add(columnName)) {
                    throw new IllegalArgumentException("分组【" + name + "】字段重复：" + columnName);
                }
            }
        }

        // 4. 为每个分组插入 remark 说明字段（全宽分组标题行，与 pc-form.js 分组渲染一致）
        List<SysLcModelColumn> insertedRemarks = new ArrayList<>();
        for (FieldGroupSaveDTO.FieldGroupItem group : groups) {
            String name = group.getName().trim();
            String remarkColumnName = generateRemarkColumnName(name, allColumnNames);
            allColumnNames.add(remarkColumnName);

            SysLcModelColumn remark = new SysLcModelColumn();
            remark.setTableId(table.getId());
            remark.setColumnName(remarkColumnName);
            remark.setColumnComment(name);
            remark.setColumnType(REMARK_COLUMN_TYPE);
            remark.setComponentType(REMARK_COMPONENT_TYPE);
            remark.setColumnCategory(COLUMN_CATEGORY_BUSINESS);
            // 说明字段不参与增删改查/查询/列表/导入导出
            remark.setIsRequired(0);
            remark.setIsQuery(0);
            remark.setIsList(0);
            remark.setIsInsert(0);
            remark.setIsEdit(0);
            remark.setIsDetail(0);
            remark.setIsExport(0);
            remark.setIsImport(0);
            remark.setIsUnique(0);
            remark.setSpan(24);
            remark.setTabDisplay("0");
            modelService.insertModelColumn(remark);
            insertedRemarks.add(remark);
        }

        // 5. 重新查询全部字段，按「组标题行 + 组内字段（原顺序）」重排，剩余字段追加末尾
        List<SysLcModelColumn> allColumns = modelService.selectModelColumnList(table.getId());
        Map<String, SysLcModelColumn> columnByName = new HashMap<>();
        for (SysLcModelColumn column : allColumns) {
            columnByName.put(column.getColumnName(), column);
        }
        List<SysLcModelColumn> reordered = new ArrayList<>();
        Set<String> placed = new HashSet<>();
        for (int i = 0; i < groups.size(); i++) {
            FieldGroupSaveDTO.FieldGroupItem group = groups.get(i);
            // 分组标题行
            reordered.add(insertedRemarks.get(i));
            // 组内字段按原相对顺序放入
            for (SysLcModelColumn member : group.getColumns().stream()
                    .map(columnByName::get)
                    .filter(Objects::nonNull)
                    .toList()) {
                if (placed.add(member.getColumnName())) {
                    reordered.add(member);
                }
            }
        }
        // 未被任何分组收录的字段按原顺序追加到末尾
        for (SysLcModelColumn column : allColumns) {
            if (!REMARK_COMPONENT_TYPE.equals(column.getComponentType())
                    && placed.add(column.getColumnName())) {
                reordered.add(column);
            }
        }

        // 6. 全量重排 sortOrder（自 1 递增）
        for (int i = 0; i < reordered.size(); i++) {
            reordered.get(i).setSortOrder(i + 1);
        }
        modelService.updateModelColumnSort(reordered);

        FieldGroupSaveResultVO result = new FieldGroupSaveResultVO();
        result.setModuleName(table.getModuleName());
        result.setGroupCount(groups.size());
        result.setFieldCount(usedColumns.size());
        return result;
    }

    /**
     * 生成分组说明字段的物理字段名：组名拼音首字母，同模块已存在时追加序号（_2、_3...）
     */
    private String generateRemarkColumnName(String groupName, Set<String> existingNames) {
        String cleaned = groupName.replaceAll("[\\s\\p{C}]", "");
        String base = StringUtils.isNotEmpty(cleaned) ? PinyinUtils.getStrFirstSpell(cleaned) : "";
        if (StringUtils.isEmpty(base) || !Character.isLetter(base.charAt(0))) {
            base = "remark";
        }
        String candidate = base;
        int index = 2;
        while (existingNames.contains(candidate)) {
            candidate = base + "_" + index++;
        }
        return candidate;
    }

    /** 加载全部模型表并按物理表名建立映射 */
    private Map<String, SysLcModelTable> loadModuleTableMap() {
        List<SysLcModelTable> allTables = modelService.selectModelTableListWithParam(new SysLcModelTable());
        Map<String, SysLcModelTable> tableMap = new HashMap<>();
        for (SysLcModelTable table : allTables) {
            if (StringUtils.isNotEmpty(table.getTableName())) {
                tableMap.put(table.getTableName(), table);
            }
        }
        return tableMap;
    }

    /** 加载全部模型字段配置并按模块ID分组 */
    private Map<Long, List<SysLcModelColumn>> loadColumnsGroupByTable() {
        List<SysLcModelColumn> allColumns = modelService.selectModelColumnListWithParam(new SysLcModelColumn());
        Map<Long, List<SysLcModelColumn>> grouped = new HashMap<>();
        for (SysLcModelColumn column : allColumns) {
            if (column.getTableId() != null) {
                grouped.computeIfAbsent(column.getTableId(), key -> new ArrayList<>()).add(column);
            }
        }
        return grouped;
    }

    /** 加载模块类型分类名称映射（与模块列表口径一致，过滤内置系统分类） */
    private Map<Long, String> loadCategoryNameMap() {
        SysCategoryTree categoryQuery = new SysCategoryTree();
        categoryQuery.setCategoryType(CATEGORY_TYPE_NODE);
        return categoryTreeService.selectSysCategoryTreeList(categoryQuery)
                .stream()
                .filter(c -> !Long.valueOf(343400000000000001L).equals(c.getId()))
                .collect(Collectors.toMap(SysCategoryTree::getId, SysCategoryTree::getNodeName, (v1, v2) -> v1));
    }

    /**
     * 扫描业务模块并计算列表字段精简计划：目标口径 = 按字段排序号（sort_order 升序）
     * 取前至多 6 个基础类型业务字段开启列表显示，其余业务字段一律关闭；
     * 仅返回现状与目标不一致（需要调整）的模块
     */
    private List<ModuleTrimPlan> scanListTrimPlans() {
        Map<String, SysLcModelTable> moduleMap = loadModuleTableMap();
        Map<Long, List<SysLcModelColumn>> columnsByTable = loadColumnsGroupByTable();
        Map<Long, String> categoryNameMap = loadCategoryNameMap();

        List<ModuleTrimPlan> plans = new ArrayList<>();
        for (SysLcModelTable table : moduleMap.values()) {
            // 与模块列表口径一致：过滤内置系统分类
            if (Long.valueOf(343400000000000001L).equals(table.getCategoryId())) {
                continue;
            }
            List<SysLcModelColumn> businessColumns = columnsByTable.getOrDefault(table.getId(),
                    Collections.emptyList()).stream()
                    .filter(c -> COLUMN_CATEGORY_BUSINESS.equals(c.getColumnCategory()))
                    .toList();
            // 基础字段按表单渲染顺序取前 N 个为保留显示
            List<SysLcModelColumn> keepColumns = businessColumns.stream()
                    .filter(c -> LIST_KEEP_COMPONENTS.contains(c.getComponentType()))
                    .sorted(Comparator.comparing(SysLcModelColumn::getSortOrder,
                            Comparator.nullsLast(Integer::compareTo)))
                    .limit(LIST_KEEP_LIMIT)
                    .toList();
            Set<Long> keepIds = keepColumns.stream()
                    .map(SysLcModelColumn::getId)
                    .collect(Collectors.toSet());
            // 当前显示的业务字段中，不在保留名单内的需要关闭
            List<SysLcModelColumn> curListOn = businessColumns.stream()
                    .filter(c -> Integer.valueOf(1).equals(c.getIsList()))
                    .toList();
            List<SysLcModelColumn> toDisableColumns = curListOn.stream()
                    .filter(c -> !keepIds.contains(c.getId()))
                    .toList();
            // 保留字段中当前未显示的（基础字段不足 6 个时补齐）需要开启
            List<SysLcModelColumn> toEnableColumns = keepColumns.stream()
                    .filter(c -> !Integer.valueOf(1).equals(c.getIsList()))
                    .toList();
            if (toDisableColumns.isEmpty() && toEnableColumns.isEmpty()) {
                continue;
            }
            String subsystemName = categoryNameMap.getOrDefault(table.getCategoryId(), "未分类");
            plans.add(new ModuleTrimPlan(table, subsystemName, keepColumns,
                    curListOn.size(), toDisableColumns, toEnableColumns));
        }
        // 按模块排序号排序
        plans.sort(Comparator.comparing(p -> p.table.getOrderNum(),
                Comparator.nullsLast(Integer::compareTo)));
        return plans;
    }

    /** 精简计划 -> 检查视图对象 */
    private static ListTrimCheckVO toListTrimCheckVO(ModuleTrimPlan plan) {
        ListTrimCheckVO vo = new ListTrimCheckVO();
        vo.setModuleId(plan.table.getId());
        vo.setModuleName(plan.table.getModuleName());
        vo.setTableName(plan.table.getTableName());
        vo.setSubsystemName(plan.subsystemName);
        vo.setOrderNum(plan.table.getOrderNum());
        vo.setCurListCount(plan.curListCount);
        vo.setKeepCount(plan.keepColumns.size());
        vo.setCloseCount(plan.toDisableColumns.size());
        vo.setKeepFields(plan.keepColumns.stream().map(column -> {
            ListTrimFieldVO field = new ListTrimFieldVO();
            field.setColumnId(column.getId());
            field.setColumnName(column.getColumnName());
            field.setColumnComment(StringUtils.isNotEmpty(column.getColumnComment())
                    ? column.getColumnComment() : column.getColumnName());
            field.setComponentType(column.getComponentType());
            return field;
        }).toList());
        return vo;
    }

    /** 更新单个字段的列表显示开关（仅传 id/isList 做部分更新，不影响其它配置） */
    private void applyListDisplay(SysLcModelColumn column, int isList) {
        SysLcModelColumn update = new SysLcModelColumn();
        update.setId(column.getId());
        update.setTableId(column.getTableId());
        update.setIsList(isList);
        modelService.updateModelColumn(update);
    }

    /**
     * 扫描业务模块：为每个未设置左树显示字段的模块，挑选第一个满足以下条件的字段：
     * 数据源为远程分类树（optionType=remote，与字段设计页「左树显示」开关可见条件一致）、
     * 分类树选项数量超过两个的选择类业务字段
     */
    private List<LeftTreeCheckVO> scanLeftTreeCandidates() {
        Map<String, SysLcModelTable> moduleMap = loadModuleTableMap();
        Map<Long, List<SysLcModelColumn>> columnsByTable = loadColumnsGroupByTable();
        Map<Long, String> categoryNameMap = loadCategoryNameMap();
        Map<String, Integer> treeNodeCountMap = loadCategoryTreeNodeCountMap();

        List<LeftTreeCheckVO> result = new ArrayList<>();
        for (SysLcModelTable table : moduleMap.values()) {
            // 与模块列表口径一致：过滤内置系统分类
            if (Long.valueOf(343400000000000001L).equals(table.getCategoryId())) {
                continue;
            }
            List<SysLcModelColumn> columns = columnsByTable.getOrDefault(table.getId(), Collections.emptyList());
            // 模块已设置左树显示字段时跳过
            if (columns.stream().anyMatch(c -> Integer.valueOf(1).equals(c.getIsTree()))) {
                continue;
            }
            // 按表单渲染顺序（sort_order 升序）筛选选择类业务字段；仅限远程分类树数据源（同字段设计页）
            List<SysLcModelColumn> candidates = columns.stream()
                    .filter(c -> COLUMN_CATEGORY_BUSINESS.equals(c.getColumnCategory()))
                    .filter(c -> TREE_DISPLAY_COMPONENTS.contains(c.getComponentType()))
                    .filter(c -> REMOTE_OPTION_TYPE.equals(c.getOptionType()))
                    .sorted(Comparator.comparing(SysLcModelColumn::getSortOrder,
                            Comparator.nullsLast(Integer::compareTo)))
                    .toList();
            for (SysLcModelColumn column : candidates) {
                int optionCount = countCategoryTreeOptions(table.getTableName(), column.getColumnName(), treeNodeCountMap);
                if (optionCount <= TREE_OPTION_MIN) {
                    continue;
                }
                LeftTreeCheckVO vo = new LeftTreeCheckVO();
                vo.setModuleId(table.getId());
                vo.setModuleName(table.getModuleName());
                vo.setTableName(table.getTableName());
                vo.setSubsystemName(categoryNameMap.getOrDefault(table.getCategoryId(), "未分类"));
                vo.setOrderNum(table.getOrderNum());
                vo.setColumnId(column.getId());
                vo.setColumnName(column.getColumnName());
                vo.setColumnComment(StringUtils.isNotEmpty(column.getColumnComment())
                        ? column.getColumnComment() : column.getColumnName());
                vo.setComponentType(column.getComponentType());
                vo.setOptionCount(optionCount);
                result.add(vo);
                break;
            }
        }
        return result;
    }

    /** 统计分类树选项数量：选项来自 categoryType=表名_字段名的分类树，每棵含 1 个根节点，其余为选项；无树视为 0 */
    private int countCategoryTreeOptions(String tableName, String columnName,
            Map<String, Integer> treeNodeCountMap) {
        String categoryType = tableName + "_" + columnName;
        int treeCount = treeNodeCountMap.getOrDefault(categoryType, 0);
        return treeCount > 0 ? treeCount - 1 : 0;
    }

    /** 加载全部字段分类树的节点数（按 categoryType 统计，一次查询供扫描复用） */
    private Map<String, Integer> loadCategoryTreeNodeCountMap() {
        Map<String, Integer> nodeCountMap = new HashMap<>();
        List<SysCategoryTree> allNodes = categoryTreeService.selectSysCategoryTreeList(new SysCategoryTree());
        if (allNodes == null) {
            return nodeCountMap;
        }
        for (SysCategoryTree node : allNodes) {
            if (StringUtils.isNotEmpty(node.getCategoryType())) {
                nodeCountMap.merge(node.getCategoryType(), 1, Integer::sum);
            }
        }
        return nodeCountMap;
    }

    /** 扫描全部业务模块的字段，统计关联字段与页签字段 */
    private List<RelateCheckInfo> scanRelateInfo(Map<String, SysLcModelTable> moduleMap,
            Map<Long, List<SysLcModelColumn>> columnsByTable, Map<Long, String> categoryNameMap) {
        List<RelateCheckInfo> infoList = new ArrayList<>();
        for (SysLcModelTable table : moduleMap.values()) {
            // 与模块列表保持一致：过滤内置系统分类
            if (Long.valueOf(343400000000000001L).equals(table.getCategoryId())) {
                continue;
            }
            RelateCheckInfo info = new RelateCheckInfo(table,
                    categoryNameMap.getOrDefault(table.getCategoryId(), "未分类"));
            List<SysLcModelColumn> columns = columnsByTable.getOrDefault(table.getId(), Collections.emptyList());
            for (SysLcModelColumn column : columns) {
                if (!COLUMN_CATEGORY_BUSINESS.equals(column.getColumnCategory())) {
                    continue;
                }
                // 关联到业务模块的字段：input-relate 且关联目标为模型模块
                if (RELATE_COMPONENT_TYPE.equals(column.getComponentType())
                        && StringUtils.isNotEmpty(column.getRelate())
                        && moduleMap.containsKey(column.getRelate())) {
                    info.relateColumns.add(column);
                }
                // 配置为选项卡显示的字段
                if (TAB_DISPLAY_ON.equals(column.getTabDisplay())) {
                    info.tabColumns.add(column);
                }
            }
            infoList.add(info);
        }
        return infoList;
    }

    /** 构建单模块关联检查信息 */
    private ModuleRelateCheckVO buildRelateCheckVO(RelateCheckInfo info, Map<String, SysLcModelTable> moduleMap) {
        ModuleRelateCheckVO vo = new ModuleRelateCheckVO();
        SysLcModelTable table = info.table;
        vo.setModuleId(table.getId());
        vo.setModuleName(table.getModuleName());
        vo.setTableName(table.getTableName());
        vo.setSubsystemName(info.subsystemName);
        vo.setSubsystemId(table.getCategoryId());
        vo.setModuleComment(table.getTableComment());
        vo.setOrderNum(table.getOrderNum());

        // 关联模块信息（字段名 -> 目标模块）
        Set<String> relateModuleSet = new LinkedHashSet<>();
        List<ModuleRelateFieldVO> relateFields = new ArrayList<>();
        for (SysLcModelColumn column : info.relateColumns) {
            ModuleRelateFieldVO fieldVO = new ModuleRelateFieldVO();
            fieldVO.setColumnName(column.getColumnName());
            fieldVO.setColumnComment(StringUtils.isNotEmpty(column.getColumnComment())
                    ? column.getColumnComment() : column.getColumnName());
            fieldVO.setRelateTableName(column.getRelate());
            SysLcModelTable target = moduleMap.get(column.getRelate());
            String targetModuleName = target != null && StringUtils.isNotEmpty(target.getModuleName())
                    ? target.getModuleName() : column.getRelate();
            fieldVO.setRelateModuleName(targetModuleName);
            fieldVO.setTabDisplay(column.getTabDisplay());
            relateFields.add(fieldVO);
            relateModuleSet.add(targetModuleName);
        }
        vo.setRelateFieldCount(relateFields.size());
        vo.setRelateModuleCount(relateModuleSet.size());
        vo.setRelateFields(relateFields);

        // 页签信息（配置为选项卡显示的字段名称）
        List<String> tabFieldNames = new ArrayList<>();
        for (SysLcModelColumn column : info.tabColumns) {
            tabFieldNames.add(StringUtils.isNotEmpty(column.getColumnComment())
                    ? column.getColumnComment() : column.getColumnName());
        }
        vo.setTabFieldCount(tabFieldNames.size());
        vo.setTabFieldNames(tabFieldNames);

        vo.setAutoConfig(info.needAutoConfig());
        return vo;
    }

    /**
     * 单模块关联检查统计结果
     */
    private static class RelateCheckInfo {
        /** 模块信息 */
        private final SysLcModelTable table;

        /** 所属子系统名称 */
        private final String subsystemName;

        /** 关联到业务模块的字段 */
        private final List<SysLcModelColumn> relateColumns = new ArrayList<>();

        /** 配置为选项卡显示的字段 */
        private final List<SysLcModelColumn> tabColumns = new ArrayList<>();

        private RelateCheckInfo(SysLcModelTable table, String subsystemName) {
            this.table = table;
            this.subsystemName = subsystemName;
        }

        /** 是否满足自动配置条件：相关字段>=2 且全部未设置选项卡显示 */
        private boolean needAutoConfig() {
            if (relateColumns.size() < 2) {
                return false;
            }
            for (SysLcModelColumn column : relateColumns) {
                if (TAB_DISPLAY_ON.equals(column.getTabDisplay())) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * 单模块列表字段精简计划（目标：基础类型字段按排序取前 6 个显示，其余业务字段关闭）
     */
    private static class ModuleTrimPlan {
        /** 模块信息 */
        private final SysLcModelTable table;

        /** 所属子系统名称 */
        private final String subsystemName;

        /** 保留列表页显示的基础字段（不超过 6 个） */
        private final List<SysLcModelColumn> keepColumns;

        /** 当前列表显示的业务字段数 */
        private final int curListCount;

        /** 需关闭列表显示的字段 */
        private final List<SysLcModelColumn> toDisableColumns;

        /** 需新开启列表显示的字段 */
        private final List<SysLcModelColumn> toEnableColumns;

        private ModuleTrimPlan(SysLcModelTable table, String subsystemName,
                List<SysLcModelColumn> keepColumns, int curListCount,
                List<SysLcModelColumn> toDisableColumns, List<SysLcModelColumn> toEnableColumns) {
            this.table = table;
            this.subsystemName = subsystemName;
            this.keepColumns = keepColumns;
            this.curListCount = curListCount;
            this.toDisableColumns = toDisableColumns;
            this.toEnableColumns = toEnableColumns;
        }
    }
}
