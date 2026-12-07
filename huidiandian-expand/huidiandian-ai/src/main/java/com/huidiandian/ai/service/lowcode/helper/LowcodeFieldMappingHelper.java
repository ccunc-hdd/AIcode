package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;

/**
 * FieldMappingHelper 辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeFieldMappingHelper {

    @Lazy
    @Autowired(required = false)
    private LowcodeAnalysisValidator analysisValidator;

    /**
     * 字段映射解析入口：优先从 <mapping_json> JSON 解析，失败降级为 Markdown 正则解析。
     */
    public Map<String, String> parseFieldMapping(String analysis) {
        if (analysisValidator != null) {
            Map<String, String> jsonMapping = analysisValidator.extractFieldMappingFromJson(analysis);
            if (!jsonMapping.isEmpty()) {
                // 合并 Markdown 解析结果作为补充（JSON 优先）
                Map<String, String> mdMapping = parseFieldMappingFromAnalysis(analysis);
                mdMapping.forEach(jsonMapping::putIfAbsent);
                return jsonMapping;
            }
        }
        return parseFieldMappingFromAnalysis(analysis);
    }

    /**
     * 从步骤 1.1 的 mapping_json 提取主表物理表名，供平台 CRUD 注入兜底。
     */
    public String extractMainTableNameFromAnalysis(String analysis) {
        if (analysisValidator == null || StringUtils.isEmpty(analysis)) {
            return "";
        }
        com.alibaba.fastjson2.JSONObject mappingJson = analysisValidator.extractMappingJson(analysis);
        if (mappingJson == null) {
            return "";
        }
        String tableName = mappingJson.getString("tableName");
        if (StringUtils.isEmpty(tableName) || "lc_xxx".equals(tableName)) {
            return "";
        }
        return tableName;
    }

    /**
     * 从 <mapping_json> 中提取 categoryType 映射（Mock字段名/路径 → categoryType 字面量）。
     * 供 ScriptFixer 替换 categoryType 参数使用。
     * 若无 mapping_json 则返回空 Map（调用方应降级为原有硬编码规则）。
     */
    public Map<String, String> extractCategoryTypesFromAnalysis(String analysis) {
        if (analysisValidator == null || StringUtils.isEmpty(analysis)) {
            return new LinkedHashMap<>();
        }
        return analysisValidator.extractCategoryTypeMap(analysis);
    }

    public Map<String, String> parseFieldMappingFromAnalysis(String analysis) {
        Map<String, String> mapping = new HashMap<>();
        if (StringUtils.isEmpty(analysis)) {
            return mapping;
        }
        Pattern pathPattern = Pattern.compile(
                "\\|\\s*[^|]*`(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)`[^|]*\\|\\s*`([a-zA-Z0-9_]+)`\\s*\\|\\s*`([a-zA-Z0-9_]+)`\\s*\\|");
        Matcher pathMatcher = pathPattern.matcher(analysis);
        while (pathMatcher.find()) {
            putFieldMapping(mapping, pathMatcher.group(1), pathMatcher.group(3));
            putFieldMapping(mapping, pathMatcher.group(2), pathMatcher.group(3));
        }
        Pattern rowPattern = Pattern.compile("\\|\\s*[^|]+\\|\\s*`([a-zA-Z0-9_]+)`\\s*\\|\\s*`([a-zA-Z0-9_]+)`\\s*\\|");
        Matcher rowMatcher = rowPattern.matcher(analysis);
        while (rowMatcher.find()) {
            putFieldMapping(mapping, rowMatcher.group(1), rowMatcher.group(2));
        }
        return mapping;
    }

    public void putFieldMapping(Map<String, String> mapping, String mockField, String physicalField) {
        if (StringUtils.isEmpty(mockField) || StringUtils.isEmpty(physicalField) || mockField.equals(physicalField)) {
            return;
        }
        mapping.putIfAbsent(mockField, physicalField);
        String camelMock = LowcodeVueTextUtil.toCamelCase(mockField);
        if (!camelMock.equals(mockField) && !camelMock.equals(physicalField)) {
            mapping.putIfAbsent(camelMock, physicalField);
        }
    }

    /**
     * 从 SQL SELECT 子句解析「物理列 AS 输出别名」映射（alias → physical）
     */

    public String applyFieldMapping(String content, Map<String, String> mapping) {
        if (StringUtils.isEmpty(content) || mapping == null || mapping.isEmpty()) {
            return content;
        }
        String result = content;
        for (Map.Entry<String, String> entry : mapping.entrySet()) {
            String mock = entry.getKey();
            String physical = entry.getValue();
            result = result.replaceAll(
                    "(queryParams|form|advancedParams)\\." + Pattern.quote(mock) + "\\b",
                    "$1." + physical);
            result = result.replaceAll(
                    "((?:queryParams|advancedParams|form)\\s*=\\s*reactive\\(\\{[\\s\\S]*?)\\b"
                            + Pattern.quote(mock) + "\\s*:",
                    "$1" + physical + ":");
            result = result.replaceAll("prop=\"" + Pattern.quote(mock) + "\"", "prop=\"" + physical + "\"");
            result = result.replaceAll("scope\\.row\\." + Pattern.quote(mock), "scope.row." + physical);
        }
        return result;
    }

    public Map<String, String> parseSelectAliasMappingFromSql(String sql) {
        Map<String, String> mapping = new LinkedHashMap<>();
        if (StringUtils.isEmpty(sql)) {
            return mapping;
        }
        Pattern pattern = Pattern.compile(
                "\\b(?:[a-zA-Z_][a-zA-Z0-9_]*\\.)?([a-zA-Z_][a-zA-Z0-9_]*)\\s+AS\\s+([a-zA-Z_][a-zA-Z0-9_]*)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            putFieldMapping(mapping, matcher.group(2), matcher.group(1));
        }
        return mapping;
    }

    /**
     * 将字段映射表与 SQL 别名映射合并，写入 aliasMap（错误键名 → SQL 入参物理列名）
     */

    public void mergeAliasMappings(Map<String, String> aliasMap, Map<String, String> sourceMapping,
            Set<String> sqlParams) {
        if (sourceMapping == null || sourceMapping.isEmpty() || sqlParams == null) {
            return;
        }
        for (Map.Entry<String, String> entry : sourceMapping.entrySet()) {
            String wrongKey = entry.getKey();
            String physical = entry.getValue();
            if (sqlParams.contains(physical)) {
                aliasMap.put(wrongKey, physical);
                aliasMap.put(LowcodeVueTextUtil.toCamelCase(wrongKey), physical);
            }
        }
    }

    public Set<String> extractSelectOutputFields(String sql) {
        Set<String> fields = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return fields;
        }
        // 覆盖 COUNT/COALESCE/CASE/IF 等表达式别名（不能要求 AS 左侧是简单列名）
        Pattern asPattern = Pattern.compile("\\bAS\\s+([a-zA-Z_][a-zA-Z0-9_]*)", Pattern.CASE_INSENSITIVE);
        Matcher asMatcher = asPattern.matcher(sql);
        while (asMatcher.find()) {
            fields.add(asMatcher.group(1));
        }
        Pattern colPattern = Pattern.compile("SELECT\\s+([\\s\\S]*?)\\s+FROM\\s", Pattern.CASE_INSENSITIVE);
        Matcher colMatcher = colPattern.matcher(sql);
        if (colMatcher.find()) {
            for (String part : splitSelectItems(colMatcher.group(1))) {
                String trimmed = part.trim();
                if (trimmed.isEmpty() || trimmed.toUpperCase().contains(" AS ")) {
                    continue;
                }
                // 仅收录简单列引用；跳过 IF/CASE/函数等表达式，避免 IN (1,2) 被逗号拆碎污染
                if (!isSimpleSelectColumn(trimmed)) {
                    continue;
                }
                if (trimmed.contains(".")) {
                    trimmed = trimmed.substring(trimmed.lastIndexOf('.') + 1);
                }
                trimmed = trimmed.replace("`", "");
                if (StringUtils.isNotEmpty(trimmed) && !"*".equals(trimmed)
                        && trimmed.matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
                    fields.add(trimmed);
                }
            }
        }
        return fields;
    }

    /**
     * 按逗号拆分 SELECT 列表，括号深度 > 0 时的逗号不拆（避免 IN (1, 2) / IF(..., ...)）。
     */
    static List<String> splitSelectItems(String selectPart) {
        List<String> items = new ArrayList<>();
        if (StringUtils.isEmpty(selectPart)) {
            return items;
        }
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (int i = 0; i < selectPart.length(); i++) {
            char ch = selectPart.charAt(i);
            if (ch == '(') {
                depth++;
                current.append(ch);
            } else if (ch == ')') {
                depth = Math.max(0, depth - 1);
                current.append(ch);
            } else if (ch == ',' && depth == 0) {
                items.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        if (current.length() > 0) {
            items.add(current.toString());
        }
        return items;
    }

    static boolean isSimpleSelectColumn(String item) {
        if (StringUtils.isEmpty(item)) {
            return false;
        }
        String trimmed = item.trim();
        if (trimmed.indexOf('(') >= 0 || trimmed.indexOf(')') >= 0) {
            return false;
        }
        String upper = trimmed.toUpperCase();
        if (upper.startsWith("CASE ") || upper.startsWith("IF ") || upper.startsWith("DISTINCT ")) {
            return false;
        }
        return trimmed.matches("`?[a-zA-Z_][a-zA-Z0-9_]*`?(\\s*\\.\\s*`?[a-zA-Z_][a-zA-Z0-9_]*`?)?");
    }

    public Map<String, String> buildPropToServiceFieldMapping(Map<String, String> fieldMapping,
            SysLcDataService listService) {
        Map<String, String> propToServiceField = new LinkedHashMap<>();
        if (listService == null || StringUtils.isEmpty(listService.getCustomSql())) {
            return propToServiceField;
        }
        String sql = listService.getCustomSql();
        Map<String, String> aliasToPhysical = parseSelectAliasMappingFromSql(sql);
        Set<String> serviceFields = extractSelectOutputFields(sql);
        for (String serviceField : serviceFields) {
            String physical = aliasToPhysical.getOrDefault(serviceField, serviceField);
            propToServiceField.putIfAbsent(physical, serviceField);
            if (fieldMapping != null) {
                for (Map.Entry<String, String> entry : fieldMapping.entrySet()) {
                    if (physical.equals(entry.getValue())) {
                        propToServiceField.putIfAbsent(entry.getKey(), serviceField);
                    }
                }
            }
        }
        return propToServiceField;
    }

    /**
     * 从 SQL SELECT 子句提取输出字段名（别名优先，无别名取物理列名）
     */

    public String resolvePhysicalColumnName(String prop, Map<String, String> fieldMapping) {
        if (fieldMapping == null || StringUtils.isEmpty(prop)) {
            return prop;
        }
        return fieldMapping.getOrDefault(prop, prop);
    }

    /**
     * 从 SQL FROM/JOIN 子句提取表名及其别名，用于过滤 tableProps 中误用表名作为 prop 的情况
     */
    public Set<String> extractFromClauseTableNames(String sql) {
        Set<String> tableNames = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return tableNames;
        }
        Pattern fromPattern = Pattern.compile(
                "(?:FROM|JOIN)\\s+([a-zA-Z_][a-zA-Z0-9_]*)(?:\\s+(?:AS\\s+)?([a-zA-Z_][a-zA-Z0-9_]*))?",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = fromPattern.matcher(sql);
        while (matcher.find()) {
            tableNames.add(matcher.group(1).toLowerCase());
            if (matcher.group(2) != null) {
                tableNames.add(matcher.group(2).toLowerCase());
            }
        }
        return tableNames;
    }

    /**
     * 构建「表格 prop → 列表接口返回字段名」映射（结合字段映射表与 SQL 别名）
     */

    public Map<String, String> buildQueryParamAliasMap(Set<String> sqlParams, Map<String, String> fieldMapping,
            String sql) {
        Map<String, String> aliasMap = new LinkedHashMap<>();
        for (String sqlParam : sqlParams) {
            aliasMap.put(sqlParam, sqlParam);
            aliasMap.put(LowcodeVueTextUtil.toCamelCase(sqlParam), sqlParam);
        }
        this.mergeAliasMappings(aliasMap, fieldMapping, sqlParams);
        this.mergeAliasMappings(aliasMap, this.parseSelectAliasMappingFromSql(sql), sqlParams);
        // 平台分页参数命名约定（非业务字段）
        aliasMap.put("pageNum", "page");
        aliasMap.put("pageSize", "perPage");
        return aliasMap;
    }

}