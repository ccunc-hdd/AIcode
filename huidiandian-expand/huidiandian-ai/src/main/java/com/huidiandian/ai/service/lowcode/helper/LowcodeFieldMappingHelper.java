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
        Pattern asPattern = Pattern.compile(
                "\\b(?:[a-zA-Z_][a-zA-Z0-9_]*\\.)?([a-zA-Z_][a-zA-Z0-9_]*)\\s+AS\\s+([a-zA-Z_][a-zA-Z0-9_]*)",
                Pattern.CASE_INSENSITIVE);
        Matcher asMatcher = asPattern.matcher(sql);
        while (asMatcher.find()) {
            fields.add(asMatcher.group(2));
        }
        Pattern colPattern = Pattern.compile("SELECT\\s+([\\s\\S]*?)\\s+FROM\\s", Pattern.CASE_INSENSITIVE);
        Matcher colMatcher = colPattern.matcher(sql);
        if (colMatcher.find()) {
            String selectPart = colMatcher.group(1);
            for (String part : selectPart.split(",")) {
                String trimmed = part.trim();
                if (trimmed.toUpperCase().contains(" AS ")) {
                    continue;
                }
                if (trimmed.contains(".")) {
                    trimmed = trimmed.substring(trimmed.lastIndexOf('.') + 1);
                }
                trimmed = trimmed.replaceAll("[^a-zA-Z0-9_]", "");
                if (StringUtils.isNotEmpty(trimmed) && !"*".equals(trimmed)) {
                    fields.add(trimmed);
                }
            }
        }
        return fields;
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