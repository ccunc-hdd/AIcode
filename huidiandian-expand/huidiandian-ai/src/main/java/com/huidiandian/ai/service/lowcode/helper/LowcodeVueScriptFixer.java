package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashMap;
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
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue Script 修正与规范化辅助类
 * @author huidiandian
 */
@Component
public class LowcodeVueScriptFixer {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueScriptFixer.class);
    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;
    @Autowired
    private LowcodePageContextHelper pageContextHelper;
    @Autowired
    private LowcodeVueScriptInjector scriptInjector;
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;
    @Autowired
    private LowcodeSqlHelper sqlHelper;
    @Autowired
    private LowcodeVueComponentReplacer componentReplacer;

    public String fixDataServiceResponseAssignment(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script;
        // AI 常生成中间变量 const list/rows = (res.data.records || res.data.list || [])，未兼容 res.data 直接为数组
        result = result.replaceAll(
                "\\(res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*\\[\\]\\)",
                "(" + LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR + ")");
        result = result.replaceAll(
                "\\(res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*res\\.data\\s*\\|\\|\\s*\\[\\]\\)",
                "(" + LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR + ")");
        result = result.replaceAll(
                "dataList\\.value\\s*=\\s*res\\.rows\\s*\\|\\|\\s*\\[\\]",
                "dataList.value = " + LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR);
        result = result.replaceAll(
                "tableData\\.value\\s*=\\s*res\\.rows\\s*\\|\\|\\s*\\[\\]",
                "tableData.value = " + LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR);
        result = result.replaceAll(
                "dataList\\.value\\s*=\\s*res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*\\[\\]",
                "dataList.value = " + LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR);
        result = result.replaceAll(
                "tableData\\.value\\s*=\\s*res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*\\[\\]",
                "tableData.value = " + LowcodeAgentConstants.DATA_SERVICE_ROWS_EXPR);
        result = result.replaceAll(
                "pagination\\.total\\s*=\\s*res\\.data\\.total\\s*\\|\\|\\s*0",
                "pagination.total = " + LowcodeAgentConstants.DATA_SERVICE_TOTAL_EXPR);
        result = result.replaceAll(
                "pagination\\.total\\s*=\\s*res\\.total\\s*\\|\\|\\s*0",
                "pagination.total = " + LowcodeAgentConstants.DATA_SERVICE_TOTAL_EXPR);
        result = result.replaceAll(
                "total\\.value\\s*=\\s*res\\.data\\.total\\s*\\|\\|\\s*0",
                "total.value = " + LowcodeAgentConstants.DATA_SERVICE_TOTAL_EXPR);
        result = result.replaceAll(
                "total\\.value\\s*=\\s*res\\.total\\s*\\|\\|\\s*0",
                "total.value = " + LowcodeAgentConstants.DATA_SERVICE_TOTAL_EXPR);
        return result;
    }

    /**
     * 为模板中引用的 Options 变量注入别名（如 urgencyOptions -> jxjbOptions）
     */

    public String fixCategoryTypeParams(String script, String originalSource, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(originalSource)) {
            return script;
        }
        Set<String> categoryTypes = new LinkedHashSet<>();
        Pattern directPattern = Pattern.compile("data-lc-category-type=\"([^\"]+)\"");
        Matcher directMatcher = directPattern.matcher(originalSource);
        while (directMatcher.find()) {
            String raw = directMatcher.group(1);
            if (raw.matches("lc_[a-z0-9_]+_[a-z0-9_]+")) {
                categoryTypes.add(raw);
            }
        }
        String tableName = LowcodeVueTextUtil.extractPrimaryTableName(originalSource);
        Pattern optionsPattern = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"[\\s\\S]{0,300}?data-lc-type=\"options\"",
                Pattern.CASE_INSENSITIVE);
        Matcher optionsMatcher = optionsPattern.matcher(originalSource);
        while (optionsMatcher.find()) {
            if (StringUtils.isNotEmpty(tableName)) {
                String rawField = optionsMatcher.group(1);
                String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
                categoryTypes.add(tableName + "_" + physicalField);
            }
        }
        Pattern optionsPattern2 = Pattern.compile(
                "data-lc-type=\"options\"[\\s\\S]{0,300}?v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher optionsMatcher2 = optionsPattern2.matcher(originalSource);
        while (optionsMatcher2.find()) {
            if (StringUtils.isNotEmpty(tableName)) {
                String rawField = optionsMatcher2.group(1);
                String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
                categoryTypes.add(tableName + "_" + physicalField);
            }
        }
        String result = script;
        // 修正 Mock categoryType（如 purchase_type）及模板字符串拼接写法
        if (StringUtils.isNotEmpty(tableName)) {
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"]purchase_type[`'\"]",
                    "categoryType: '" + tableName + "_category_id'");
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"]urgency_level[`'\"]",
                    "categoryType: '" + tableName + "_jxjb'");
            result = result.replaceAll(
                    "categoryType:\\s*`\\$\\{tableName\\.value\\}_[a-zA-Z0-9_]+`",
                    "categoryType: '" + (categoryTypes.isEmpty() ? tableName + "_category_id" : categoryTypes.iterator().next()) + "'");
        }
        for (String correctType : categoryTypes) {
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"]\\w+_purchase_type[`'\"]",
                    "categoryType: '" + correctType + "'");
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"]\\w+_urgency_level[`'\"]",
                    "categoryType: '" + correctType + "'");
        }
        if (!categoryTypes.isEmpty()) {
            String primary = categoryTypes.iterator().next();
            result = result.replaceAll(
                    "params:\\s*\\{\\s*categoryType:\\s*[`'\"]\\w+_\\w+[`'\"]\\s*\\}",
                    "params: { categoryType: '" + primary + "' }");
        }
        // 修正 AI 误用 type 参数名（应为 categoryType）
        if (StringUtils.isNotEmpty(tableName)) {
            result = result.replaceAll(
                    "params:\\s*\\{\\s*type:\\s*['\"]purchase_type['\"]\\s*\\}",
                    "params: { categoryType: '" + tableName + "_category_id' }");
            result = result.replaceAll(
                    "params:\\s*\\{\\s*type:\\s*['\"]urgency_level['\"]\\s*\\}",
                    "params: { categoryType: '" + tableName + "_jxjb' }");
            result = result.replaceAll(
                    "params:\\s*\\{\\s*type:\\s*['\"][^'\"]+['\"]\\s*\\}",
                    "params: { categoryType: '" + tableName + "_category_id' }");
        }
        return result;
    }

    public String fixTreeOptionFieldMapping(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = scriptInjector.ensureFlattenTreeHelper(script);
        result = result.replaceAll(
                "flat\\.push\\(\\{\\s*id:\\s*node\\.id,\\s*name:\\s*node\\.name\\s*\\}\\)",
                "flat.push({ id: node.id, name: node.name || node.label || node.deptName || '' })");
        result = result.replaceAll(
                "flat\\.push\\(\\{\\s*id:\\s*node\\.id,\\s*name:\\s*node\\.name\\s*\\}\\);",
                "flat.push({ id: node.id, name: node.name || node.label || node.deptName || '' });");
        result = result.replaceAll(
                "\\[nameKey\\]:\\s*node\\[nameKey\\]",
                "[nameKey]: node[nameKey] || node.label || node.deptName || node.name || ''");
        result = result.replaceAll(
                "if\\s*\\(\\s*item\\.id\\s*===\\s*val\\s*\\)\\s*return\\s*item\\.name\\b",
                "if (item.id === val) return item.name || item.label || item.deptName || ''");
        result = result.replaceAll(
                "return\\s+item\\s*\\?\\s*item\\.name\\s*:\\s*'未知'",
                "return item ? (item.name || item.label || item.deptName || '') : '未知'");
        result = result.replaceAll(
                "name:\\s*item\\.name\\s*\\|\\|\\s*item\\.node_name",
                "name: item.name || item.label || item.deptName || item.node_name || ''");
        result = result.replaceAll(
                "flattenTreeOptions\\(tree,\\s*'id',\\s*'name'\\)",
                "flattenTreeToOptions(tree)");
        result = result.replaceAll(
                "flattenTreeOptions\\(tree\\)",
                "flattenTreeToOptions(tree)");
        result = result.replaceAll(
                "flattenTree\\(([^)]+)\\)",
                "flattenTreeToOptions($1)");
        return result;
    }

    public String fixSubmitFormUrl(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String fixed = script.replaceAll(
                "(`/lowCode/data/\\$\\{tableName\\.value\\}`) \\+ \\(isUpdate \\? '' : `/\\$\\{form\\.id\\}`\\)",
                "$1");
        fixed = fixed.replaceAll(
                "(`/lowCode/data/\\$\\{tableName\\}`) \\+ \\(isUpdate \\? '' : `/\\$\\{form\\.id\\}`\\)",
                "$1");
        return fixed;
    }

    /**
     * 修正 AI 生成模板中的常见渲染问题（el-tree props、列表页误用 formMode 禁用等）
     */

    public String fixListQueryParams(String script, List<SysLcDataService> services, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(script) || services == null || services.isEmpty()) {
            return script;
        }
        SysLcDataService listService = dataServiceHelper.findListDataService(services);
        if (listService == null || StringUtils.isEmpty(listService.getCustomSql())) {
            return script;
        }
        Set<String> sqlParams = sqlHelper.extractSqlParams(listService.getCustomSql());
        if (sqlParams.isEmpty()) {
            return script;
        }
        Map<String, String> wrongToCorrect = fieldMappingHelper.buildQueryParamAliasMap(
                sqlParams, fieldMapping, listService.getCustomSql());
        String result = script;
        Pattern paramsBlockPattern = Pattern.compile(
                "(const params = \\{)([\\s\\S]*?)(\\};)(?=\\s*\\n\\s*const res = await request\\.[\\s\\S]*?/api/lc/data-service/)");
        Matcher blockMatcher = paramsBlockPattern.matcher(result);
        StringBuffer sb = new StringBuffer();
        while (blockMatcher.find()) {
            String fixedBody = fixParamsBlockBody(blockMatcher.group(2), wrongToCorrect, sqlParams);
            blockMatcher.appendReplacement(sb,
                    Matcher.quoteReplacement(blockMatcher.group(1) + fixedBody + blockMatcher.group(3)));
        }
        blockMatcher.appendTail(sb);
        result = sb.toString();
        Pattern spreadPattern = Pattern.compile(
                "(const params = \\{\\s*\\.\\.\\.queryParams,)([\\s\\S]*?)(\\};)(?=\\s*\\n\\s*const res = await request\\.[\\s\\S]*?/api/lc/data-service/)");
        Matcher spreadMatcher = spreadPattern.matcher(result);
        sb = new StringBuffer();
        while (spreadMatcher.find()) {
            String fixedTail = fixParamsBlockBody(spreadMatcher.group(2), wrongToCorrect, sqlParams);
            spreadMatcher.appendReplacement(sb,
                    Matcher.quoteReplacement(spreadMatcher.group(1) + fixedTail + spreadMatcher.group(3)));
        }
        spreadMatcher.appendTail(sb);
        result = sb.toString();
        log.info("已修正列表查询参数映射，SQL 入参: {}", sqlParams);
        return result;
    }

    public String fixParamsBlockBody(String body, Map<String, String> wrongToCorrect, Set<String> sqlParams) {
        if (StringUtils.isEmpty(body)) {
            return body;
        }
        String fixed = body;
        boolean needsPage = sqlParams.contains("page");
        boolean needsPerPage = sqlParams.contains("perPage");
        if (needsPage) {
            fixed = fixed.replaceAll("\\bpageNum\\s*:", "page:");
        }
        if (needsPerPage) {
            fixed = fixed.replaceAll("\\bpageSize\\s*:", "perPage:");
        }
        if (!needsPage && !needsPerPage) {
            fixed = fixed.replaceAll("\\bpageNum\\s*:", "page:");
            fixed = fixed.replaceAll("\\bpageSize\\s*:", "perPage:");
        }
        for (Map.Entry<String, String> entry : wrongToCorrect.entrySet()) {
            String wrong = entry.getKey();
            String correct = entry.getValue();
            if (wrong.equals(correct)) {
                continue;
            }
            fixed = fixed.replaceAll(
                    "\\b" + Pattern.quote(wrong) + "\\s*:",
                    correct + ":");
        }
        fixed = deduplicateParamsLines(fixed);
        return fixed;
    }

    /**
     * 参数对象中同名键保留最后一行，避免 title/cgsqBt 修正后重复
     */

    public String deduplicateParamsLines(String body) {
        if (StringUtils.isEmpty(body)) {
            return body;
        }
        String[] lines = body.split("\n", -1);
        Pattern keyPattern = Pattern.compile("^\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*:");
        Map<String, Integer> lastIndexByKey = new LinkedHashMap<>();
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = keyPattern.matcher(lines[i]);
            if (matcher.find()) {
                lastIndexByKey.put(matcher.group(1), i);
            }
        }
        if (lastIndexByKey.isEmpty()) {
            return body;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = keyPattern.matcher(lines[i]);
            if (matcher.find()) {
                if (lastIndexByKey.get(matcher.group(1)) == i) {
                    sb.append(lines[i]).append("\n");
                }
            } else {
                sb.append(lines[i]).append("\n");
            }
        }
        return sb.toString();
    }

    public String replaceRouterPushWithDialog(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("router.push")) {
            return script;
        }
        boolean useFormDialog = script.contains("formDialogVisible");
        String visibleVar = useFormDialog ? "formDialogVisible" : "dialogVisible";
        String modeVar = script.contains("const formMode = ref") ? "formMode" : "formModeVal";
        String titleLine = useFormDialog && script.contains("formDialogTitle")
                ? "  formDialogTitle.value = mode === 'add' ? '新增' : (mode === 'view' ? '查看' : '编辑');\n"
                : "";

        if (!script.contains("openFormDialog") && !script.contains("openDialog")) {
            String openFn = "\nconst openFormDialog = (mode, row) => {\n"
                    + "  const normalizedMode = (mode === 'edit' || mode === 'modify') ? 'update' : mode;\n"
                    + "  " + modeVar + ".value = normalizedMode;\n"
                    + "  formId.value = (row && row.id) ? row.id : '';\n"
                    + titleLine
                    + "  " + visibleVar + ".value = true;\n"
                    + "};\n";
            if (script.contains("const formPagePath = ref(")) {
                script = script.replaceFirst("(const formPagePath = ref\\([^)]+\\);)", "$1" + openFn);
            } else {
                script = script + openFn;
            }
        }

        script = script.replaceAll(
                "router\\.push\\(\\{\\s*path:\\s*formPagePath\\.value,\\s*query:\\s*\\{\\s*mode:\\s*['\"]add['\"]\\s*\\}\\s*\\}\\)",
                "openFormDialog('add')");
        script = script.replaceAll(
                "router\\.push\\(\\{\\s*path:\\s*formPagePath\\.value,\\s*query:\\s*\\{\\s*mode:\\s*['\"]edit['\"],\\s*id:\\s*row\\.id\\s*\\}\\s*\\}\\)",
                "openFormDialog('update', row)");
        script = script.replaceAll(
                "router\\.push\\(\\{\\s*path:\\s*formPagePath\\.value,\\s*query:\\s*\\{\\s*mode:\\s*['\"]update['\"],\\s*id:\\s*row\\.id\\s*\\}\\s*\\}\\)",
                "openFormDialog('update', row)");
        script = script.replaceAll(
                "router\\.push\\(\\{\\s*path:\\s*formPagePath\\.value,\\s*query:\\s*\\{\\s*mode:\\s*['\"]view['\"],\\s*id:\\s*row\\.id\\s*\\}\\s*\\}\\)",
                "openFormDialog('view', row)");
        script = script.replaceAll(
                "router\\.push\\(\\{\\s*path:\\s*formPagePath\\.value,\\s*query:\\s*\\{\\s*mode:\\s*['\"]copy['\"],\\s*id:\\s*row\\.id\\s*\\}\\s*\\}\\)",
                "openFormDialog('copy', row)");
        return script;
    }

    /**
     * 将模板中静态 el-option / el-radio / el-checkbox 替换为 v-for 动态选项
     */

    public String normalizeGeneratedScript(String script, String originalSource, String formPagePath,
            String jsonConfig, List<SysLcDataService> services, String step11Result, Map<String, String> fieldMapping,
            SysLcPageSource source) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Map<String, String> mapping = fieldMapping != null ? fieldMapping : fieldMappingHelper.parseFieldMappingFromAnalysis(step11Result);
        String normalized = fieldMappingHelper.applyFieldMapping(script, mapping);
        normalized = normalized.replaceAll("res\\.code\\s*===\\s*0\\b", "res.code === 200");
        normalized = normalized.replaceAll("res\\.code\\s*==\\s*0\\b", "res.code === 200");
        normalized = normalized.replaceAll(
                "dataList\\.value\\s*=\\s*res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*res\\.data\\s*\\|\\|\\s*\\[\\]",
                "dataList.value = res.rows || (res.data && (res.data.records || res.data.list || res.data)) || []");
        normalized = normalized.replaceAll(
                "tableData\\.value\\s*=\\s*res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*res\\.data\\s*\\|\\|\\s*\\[\\]",
                "tableData.value = res.rows || (res.data && (res.data.records || res.data.list || res.data)) || []");
        normalized = normalized.replaceAll(
                "total\\.value\\s*=\\s*res\\.data\\.total\\s*\\|\\|\\s*0",
                "total.value = res.total || (res.data && res.data.total) || 0");
        normalized = normalized.replaceAll(
                "total\\.value\\s*=\\s*res\\.data\\.total",
                "total.value = res.total || (res.data && res.data.total) || 0");
        normalized = normalized.replaceAll(
                "pagination\\.total\\s*=\\s*res\\.data\\.total",
                "pagination.total = res.total || (res.data && res.data.total) || 0");
        normalized = normalized.replaceAll(
                "treeData\\.value\\s*=\\s*res\\.data(?![\\w.])",
                "treeData.value = res.data || res.rows || []");
        normalized = normalized.replaceAll(
                "(queryParams\\.[\\w]+\\s*=\\s*data\\.id\\s*===\\s*0\\s*\\?\\s*[\"'][^\"']*[\"']\\s*:\\s*)data\\.name",
                "$1data.id");
        normalized = this.fixCategoryTypeParams(normalized, originalSource, mapping);
        normalized = this.fixTreeOptionFieldMapping(normalized);
        normalized = scriptInjector.injectCategoryTreeLoaders(normalized, originalSource, mapping);
        normalized = scriptInjector.injectDeptTreeLoaders(normalized, originalSource);
        if (pageContextHelper.isDetailOrFormPage(source, originalSource)) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
        }
        normalized = scriptInjector.injectFormPagePathAndDialog(normalized, formPagePath);
        normalized = this.replaceRouterPushWithDialog(normalized);
        normalized = this.fixDataServiceResponseAssignment(normalized);
        normalized = scriptInjector.injectOptionsVariableAliases(normalized, originalSource, mapping);
        normalized = scriptInjector.injectDataRowFieldMapping(normalized, mapping, services);
        normalized = scriptInjector.injectListDataServiceCode(normalized, jsonConfig, services);
        normalized = this.fixSubmitFormUrl(normalized);
        normalized = this.fixListQueryParams(normalized, services, mapping);
        if (normalized.contains("generateMockData") || normalized.contains("allMockData")) {
            log.warn("生成脚本仍包含 Mock 数据逻辑，请检查 AI 是否未完全替换静态逻辑");
        }
        return normalized;
    }

    public String ensureUploadActionHelper(String script, String template) {
        return componentReplacer.ensureUploadActionHelper(script, template);
    }
}