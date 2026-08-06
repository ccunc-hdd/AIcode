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
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.sysintro.domain.dto.GenerateTestDataDTO;
import com.huidiandian.sysintro.domain.vo.ModuleInfoVO;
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
    private ISysLcModelService modelService;

    @Autowired
    private ISysLcDataService dataService;

    private static final String CATEGORY_TYPE_NODE = "module_type";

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
}
