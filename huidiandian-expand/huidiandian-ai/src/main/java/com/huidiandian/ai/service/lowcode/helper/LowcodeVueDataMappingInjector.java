package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;

/**
 * 数据行字段映射与 Options 变量别名注入辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeVueDataMappingInjector {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueDataMappingInjector.class);

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    /**
     * 为模板中引用的 Options 变量注入别名（如 urgencyOptions -> jxjbOptions）
     */
    public String injectOptionsVariableAliases(String script, String originalSource, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(originalSource)) {
            return script;
        }
        Set<String> referencedVars = new LinkedHashSet<>();
        Pattern vforPattern = Pattern.compile("v-for=\"\\w+ in ([a-zA-Z0-9_]+Options)\"", Pattern.CASE_INSENSITIVE);
        Matcher vforMatcher = vforPattern.matcher(originalSource);
        while (vforMatcher.find()) {
            referencedVars.add(vforMatcher.group(1));
        }
        StringBuilder aliasBlock = new StringBuilder();
        for (String refVar : referencedVars) {
            if (script.contains("const " + refVar) || script.contains(refVar + " = ref")) {
                continue;
            }
            String candidate = inferPhysicalOptionsVar(refVar, fieldMapping);
            if (StringUtils.isEmpty(candidate) || candidate.equals(refVar)) {
                continue;
            }
            if (script.contains("const " + candidate) || script.contains(candidate + " = ref")
                    || script.contains("function load" + LowcodeVueTextUtil.capitalize(candidate))) {
                aliasBlock.append("\nconst ").append(refVar).append(" = ").append(candidate).append(";\n");
            }
        }
        if (aliasBlock.length() == 0) {
            return script;
        }
        log.info("注入 Options 变量别名: {}", referencedVars);
        if (script.contains("const tableName = ref(")) {
            return script.replaceFirst("(const tableName = ref\\([^)]+\\);)", "$1" + aliasBlock);
        }
        return aliasBlock + script;
    }

    /**
     * 数据服务返回 SQL 别名（camelCase）时，映射为表格 prop（Mock 下划线列名）供渲染
     */
    public String injectDataRowFieldMapping(String script, Map<String, String> fieldMapping,
            List<SysLcDataService> services) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        SysLcDataService listService = dataServiceHelper.findListDataService(services);
        if (listService == null) {
            return script;
        }
        Map<String, String> propToServiceField = fieldMappingHelper.buildPropToServiceFieldMapping(fieldMapping, listService);
        if (propToServiceField.isEmpty()) {
            return script;
        }
        if (script.contains("mapListRowFields")) {
            return script;
        }
        StringBuilder mapBody = new StringBuilder();
        mapBody.append("\nconst mapListRowFields = (rows) => (rows || []).map(row => ({\n  ...row");
        boolean hasMappingField = false;
        for (Map.Entry<String, String> entry : propToServiceField.entrySet()) {
            String displayKey = entry.getKey();
            String serviceField = entry.getValue();
            if (displayKey.equals(serviceField) || LowcodeVueTextUtil.toCamelCase(displayKey).equals(serviceField)) {
                continue;
            }
            hasMappingField = true;
            String camelDisplay = LowcodeVueTextUtil.toCamelCase(displayKey);
            mapBody.append(",\n  ").append(displayKey).append(": row.").append(displayKey)
                    .append(" ?? row.").append(serviceField);
            if (!camelDisplay.equals(displayKey) && !camelDisplay.equals(serviceField)) {
                mapBody.append(" ?? row.").append(camelDisplay);
            }
        }
        if (!hasMappingField) {
            return script;
        }
        mapBody.append("\n}));\n");

        String rowsExpr = LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR;
        String wrappedDataList = "dataList.value = mapListRowFields(" + rowsExpr + ")";
        String wrappedTableData = "tableData.value = mapListRowFields(" + rowsExpr + ")";
        boolean replaced = false;
        if (script.contains("dataList.value")) {
            script = script.replaceAll(
                    "dataList\\.value\\s*=\\s*(?:mapListRowFields\\([^)]*\\)|Array\\.isArray\\(res\\.data\\)[^;]+|res\\.rows[^;]*|res\\.data\\.records[^;]*);",
                    wrappedDataList + ";");
            replaced = true;
        }
        if (script.contains("tableData.value")) {
            script = script.replaceAll(
                    "const (list|rows)\\s*=\\s*\\(" + Pattern.quote(LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR) + "\\)\\.map\\([\\s\\S]*?\\);\\s*\\n\\s*tableData\\.value\\s*=\\s*\\1;",
                    wrappedTableData + ";");
            script = script.replaceAll(
                    "const (list|rows)\\s*=\\s*\\(res\\.data\\.records[^;]+\\)\\.map\\([\\s\\S]*?\\);\\s*\\n\\s*tableData\\.value\\s*=\\s*\\1;",
                    wrappedTableData + ";");
            script = script.replaceAll(
                    "tableData\\.value\\s*=\\s*(?:mapListRowFields\\([^)]*\\)|Array\\.isArray\\(res\\.data\\)[^;]+|res\\.rows[^;]*|res\\.data\\.records[^;]*|\\blist\\b|\\brows\\b);",
                    wrappedTableData + ";");
            replaced = true;
        }
        if (!replaced) {
            return script;
        }
        if (script.contains("const tableName = ref(")) {
            return script.replaceFirst("(const tableName = ref\\([^)]+\\);)", "$1" + mapBody);
        }
        return mapBody + script;
    }

    private String inferPhysicalOptionsVar(String refVar, Map<String, String> fieldMapping) {
        if (!refVar.endsWith("Options")) {
            return null;
        }
        String base = refVar.substring(0, refVar.length() - "Options".length());
        if (fieldMapping != null) {
            for (Map.Entry<String, String> entry : fieldMapping.entrySet()) {
                if (LowcodeVueTextUtil.toCamelCase(entry.getKey()).equals(base) || entry.getKey().equals(base)) {
                    return LowcodeVueTextUtil.toCamelCase(entry.getValue()) + "Options";
                }
            }
        }
        return LowcodeVueTextUtil.toCamelCase(base) + "Options";
    }
}
