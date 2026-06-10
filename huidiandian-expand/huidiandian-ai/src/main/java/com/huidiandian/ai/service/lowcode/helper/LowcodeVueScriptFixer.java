package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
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
     * 修复 form reactive 初始化时所有字段被错误映射为同一物理列名（如全写成 lc_gzjh）的问题。
     * 根据模板 v-model 与 rules 声明重建 form 字段列表。
     */
    public String fixCollapsedFormReactive(String script, String originalSource) {
        if (StringUtils.isEmpty(script) || !script.contains("const form = reactive")) {
            return script;
        }
        Matcher formMatcher = Pattern.compile("const\\s+form\\s*=\\s*reactive\\(\\{([\\s\\S]*?)\\}\\s*\\)")
                .matcher(script);
        if (!formMatcher.find()) {
            return script;
        }
        String formBody = formMatcher.group(1);
        Map<String, Integer> keyCounts = new LinkedHashMap<>();
        Matcher keyMatcher = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*)\\s*:").matcher(formBody);
        while (keyMatcher.find()) {
            keyCounts.merge(keyMatcher.group(1), 1, Integer::sum);
        }
        int totalKeys = keyCounts.values().stream().mapToInt(Integer::intValue).sum();
        if (!(keyCounts.size() <= 1 && totalKeys > 1)) {
            return script;
        }
        LinkedHashSet<String> fields = extractFormFieldsForReactive(originalSource, script);
        if (fields.size() < 2) {
            return script;
        }
        String newFormDecl = "const form = reactive({" + buildFormReactiveBody(fields) + "})";
        String result = script.substring(0, formMatcher.start()) + newFormDecl + script.substring(formMatcher.end());
        log.warn("检测到 form reactive 字段坍缩为单一键 {}，已按模板重建 {} 个字段",
                keyCounts.keySet().iterator().next(), fields.size());
        return result;
    }

    public String fixGetDetailFormAssignment(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("Object.keys(form).forEach")) {
            return script;
        }
        String result = script.replaceAll(
                "Object\\.keys\\(form\\)\\.forEach\\(\\s*\\(?\\s*key\\s*\\)?\\s*=>\\s*\\{\\s*"
                        + "if\\s*\\(\\s*data\\[key\\]\\s*!==\\s*undefined\\s*\\)\\s*\\{\\s*"
                        + "form\\[key\\]\\s*=\\s*data\\[key\\];\\s*\\}\\s*\\}\\s*\\)",
                "Object.assign(form, data)");
        if (!result.equals(script)) {
            log.info("已将 getDetail 中 Object.keys(form).forEach 替换为 Object.assign(form, data)");
        }
        return result;
    }

    private LinkedHashSet<String> extractFormFieldsForReactive(String originalSource, String script) {
        LinkedHashSet<String> fields = new LinkedHashSet<>();
        fields.add("id");
        String template = StringUtils.isNotEmpty(originalSource)
                ? LowcodeVueTextUtil.extractVueBlock(originalSource, "template")
                : "";
        if (StringUtils.isEmpty(template) && StringUtils.isNotEmpty(originalSource)) {
            template = originalSource;
        }
        collectFormFieldsFromText(template, fields);
        Matcher rulesMatcher = Pattern.compile("(?:formRules|basicFormRules)\\s*=\\s*\\{([\\s\\S]*?)\\n\\};")
                .matcher(script);
        if (rulesMatcher.find()) {
            Matcher rm = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*)\\s*:").matcher(rulesMatcher.group(1));
            while (rm.find()) {
                fields.add(rm.group(1));
            }
        }
        Matcher propMatcher = Pattern.compile("prop=\"([a-zA-Z_][a-zA-Z0-9_]*)\"").matcher(template);
        while (propMatcher.find()) {
            fields.add(propMatcher.group(1));
        }
        return fields;
    }

    private void collectFormFieldsFromText(String text, Set<String> fields) {
        if (StringUtils.isEmpty(text)) {
            return;
        }
        Matcher vmodelMatcher = Pattern.compile("v-model=\"form\\.([a-zA-Z_][a-zA-Z0-9_]*)\"").matcher(text);
        while (vmodelMatcher.find()) {
            fields.add(vmodelMatcher.group(1));
        }
        Matcher modelValueMatcher = Pattern.compile(
                "(?:model-value|:model-value)=\"form\\.([a-zA-Z_][a-zA-Z0-9_]*)\"").matcher(text);
        while (modelValueMatcher.find()) {
            fields.add(modelValueMatcher.group(1));
        }
    }

    private String buildFormReactiveBody(Set<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (String field : fields) {
            sb.append("\n  ").append(field).append(": ");
            if ("wcjd".equals(field) || field.endsWith("_jd")) {
                sb.append("0");
            } else {
                sb.append("''");
            }
            sb.append(",");
        }
        if (sb.length() > 0) {
            sb.setLength(sb.length() - 1);
        }
        sb.append("\n");
        return sb.toString();
    }

    /**
     * 为模板中引用的 Options 变量注入别名（如 urgencyOptions -> jxjbOptions）
     */

    /**
     * 修正 Script 中 categoryType 参数值。
     * <p>
     * 优先使用步骤 1.1 的 {@code <mapping_json>} 解析结果（规则化主路径），
     * 失败时降级为原始硬编码规则（兜底路径）。
     *
     * @param script         待修正的 Script 代码
     * @param originalSource 原始静态 Vue 源码（用于提取 data-lc-category-type / options 控件）
     * @param fieldMapping   字段映射表
     * @param step11Result   步骤 1.1 分析报告（含 mapping_json，可为空）
     */
    public String fixCategoryTypeParams(String script, String originalSource, Map<String, String> fieldMapping,
            String step11Result) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }

        // 1. 从 step11Result 的 mapping_json 提取 categoryType 权威映射
        Map<String, String> categoryTypeMap = fieldMappingHelper.extractCategoryTypesFromAnalysis(step11Result);

        // 2. 从原始模板补充合法的 categoryType（data-lc-category-type 且格式正确）
        Set<String> categoryTypesFromTemplate = new LinkedHashSet<>();
        if (StringUtils.isNotEmpty(originalSource)) {
            Pattern directPattern = Pattern.compile("data-lc-category-type=\"([^\"]+)\"");
            Matcher directMatcher = directPattern.matcher(originalSource);
            while (directMatcher.find()) {
                String raw = directMatcher.group(1);
                if (raw.matches("lc_[a-z0-9_]+_[a-z0-9_]+")) {
                    categoryTypesFromTemplate.add(raw);
                }
            }
        }

        String tableName = StringUtils.isNotEmpty(originalSource)
                ? LowcodeVueTextUtil.extractPrimaryTableName(originalSource)
                : null;

        // 3. 从原始模板 options 控件推断 categoryType（基于字段映射）
        if (StringUtils.isNotEmpty(originalSource) && StringUtils.isNotEmpty(tableName)) {
            Pattern optPattern = Pattern.compile(
                    "(?:v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"[\\s\\S]{0,300}?data-lc-type=\"options\""
                    + "|data-lc-type=\"options\"[\\s\\S]{0,300}?v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\")",
                    Pattern.CASE_INSENSITIVE);
            Matcher optMatcher = optPattern.matcher(originalSource);
            while (optMatcher.find()) {
                String rawField = optMatcher.group(1) != null ? optMatcher.group(1) : optMatcher.group(2);
                if (rawField == null) continue;
                String physicalField = fieldMapping != null ? fieldMapping.getOrDefault(rawField, rawField) : rawField;
                String inferredType = tableName + "_" + physicalField;
                categoryTypesFromTemplate.add(inferredType);
                // 仅在 categoryTypeMap 中不存在时才注入推断结果
                categoryTypeMap.putIfAbsent(rawField, inferredType);
                categoryTypeMap.putIfAbsent(physicalField, inferredType);
            }
        }

        String result = script;

        // 4. 按 categoryTypeMap 替换所有 Mock categoryType 值
        for (Map.Entry<String, String> entry : categoryTypeMap.entrySet()) {
            String mockField = entry.getKey();  // e.g. "jhlx" or "queryParams.jhlx"
            String correctType = entry.getValue(); // e.g. "lc_gzjh_jhlx"
            if (StringUtils.isEmpty(mockField) || StringUtils.isEmpty(correctType)) continue;
            // 精确字段名匹配（如 categoryType: 'lc_xxx_jhlx' 中的 jhlx 部分对上 mock 的 task_level）
            // 替换 categoryType: '任意非正确值' → categoryType: 'correctType'
            // 仅当该行的 categoryType 值不是合法的 lc_xxx_yyy 格式时才替换
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"](?!lc_[a-z0-9_]+_[a-z0-9_]+)" + Pattern.quote(mockField) + "[`'\"]",
                    "categoryType: '" + correctType + "'");
        }

        // 5. 修正模板字符串拼接写法（${tableName.value}_xxx → 字面量）
        if (StringUtils.isNotEmpty(tableName)) {
            String fallbackType = categoryTypesFromTemplate.isEmpty()
                    ? tableName + "_category_id"
                    : categoryTypesFromTemplate.iterator().next();
            result = result.replaceAll(
                    "categoryType:\\s*`\\$\\{tableName\\.value\\}_[a-zA-Z0-9_]+`",
                    "categoryType: '" + fallbackType + "'");
        }

        // 6. 兜底：修正最常见的业务 Mock 名（当 mapping_json 未覆盖时）
        if (StringUtils.isNotEmpty(tableName)) {
            // 误用 type 参数名（应为 categoryType）
            result = result.replaceAll(
                    "params:\\s*\\{\\s*type:\\s*['\"][^'\"]+['\"]\\s*\\}",
                    "params: { categoryType: '" + (categoryTypesFromTemplate.isEmpty()
                            ? tableName + "_category_id"
                            : categoryTypesFromTemplate.iterator().next()) + "' }");
        }
        // 保留原有的 purchase_type / urgency_level 兜底规则（向后兼容）
        if (StringUtils.isNotEmpty(tableName) && categoryTypeMap.isEmpty()) {
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"]purchase_type[`'\"]",
                    "categoryType: '" + tableName + "_category_id'");
            result = result.replaceAll(
                    "categoryType:\\s*[`'\"]urgency_level[`'\"]",
                    "categoryType: '" + tableName + "_jxjb'");
        }

        return result;
    }

    /**
     * 兼容旧调用（不传 step11Result），降级为原始逻辑。
     */
    public String fixCategoryTypeParams(String script, String originalSource, Map<String, String> fieldMapping) {
        return fixCategoryTypeParams(script, originalSource, fieldMapping, null);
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
        // 覆盖全部 list 类型服务（原来只修第一个）
        List<SysLcDataService> listServices = dataServiceHelper.findAllListDataServices(services);
        if (listServices.isEmpty()) {
            return script;
        }
        String result = script;
        for (SysLcDataService listService : listServices) {
            result = fixQueryParamsForSingleService(result, listService, fieldMapping);
        }
        return result;
    }

    private String fixQueryParamsForSingleService(String script, SysLcDataService listService,
            Map<String, String> fieldMapping) {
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

    /**
     * 移除 Script 中重复的 const xxx = ref(...) 声明，保留最后一次（通常为 AI 生成块）
     */
    public String deduplicateRefDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String[] lines = script.split("\n", -1);
        Pattern refPattern = Pattern.compile("^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*ref\\s*\\(");
        Map<String, Integer> lastIndexByVar = new LinkedHashMap<>();
        int refDeclCount = 0;
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = refPattern.matcher(lines[i]);
            if (matcher.find()) {
                refDeclCount++;
                lastIndexByVar.put(matcher.group(1), i);
            }
        }
        if (refDeclCount <= lastIndexByVar.size()) {
            return script;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = refPattern.matcher(lines[i]);
            if (matcher.find()) {
                if (lastIndexByVar.get(matcher.group(1)) == i) {
                    sb.append(lines[i]).append("\n");
                } else {
                    log.info("移除重复 ref 声明: {}", matcher.group(1));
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
        return normalizeGeneratedScript(script, originalSource, formPagePath, jsonConfig, services, step11Result,
                fieldMapping, source, null);
    }

    public String normalizeGeneratedScript(String script, String originalSource, String formPagePath,
            String jsonConfig, List<SysLcDataService> services, String step11Result, Map<String, String> fieldMapping,
            SysLcPageSource source, String formBindingsResult) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        // 优先使用 mapping_json 主路径解析字段映射
        Map<String, String> mapping = fieldMapping != null ? fieldMapping : fieldMappingHelper.parseFieldMapping(step11Result);
        String normalized = LowcodeVueTextUtil.stripTypeScriptAssertions(script);
        normalized = fieldMappingHelper.applyFieldMapping(normalized, mapping);
        normalized = this.fixCollapsedFormReactive(normalized, originalSource);
        normalized = this.fixGetDetailFormAssignment(normalized);
        if (pageContextHelper.isStandaloneDetailPage(source, originalSource)) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
        }
        normalized = scriptInjector.injectStandardCrud(normalized, source, originalSource, formBindingsResult);
        List<String> contractWarnings = scriptInjector.validateStandardCrudContract(normalized, source, originalSource);
        for (String warning : contractWarnings) {
            log.warn("[标准CRUD契约] {}", warning);
        }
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
        // 传入 step11Result 以使用 mapping_json 的 categoryType 权威映射
        normalized = this.fixCategoryTypeParams(normalized, originalSource, mapping, step11Result);
        normalized = this.fixTreeOptionFieldMapping(normalized);
        normalized = scriptInjector.injectCategoryTreeLoaders(normalized, originalSource, mapping);
        normalized = scriptInjector.injectDeptTreeLoaders(normalized, originalSource);
        if (pageContextHelper.isStandaloneDetailPage(source, originalSource)) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
            normalized = scriptInjector.injectCurrentUserAutoFill(normalized, originalSource);
        } else if (pageContextHelper.isSplitMasterDetailPage(originalSource)) {
            normalized = scriptInjector.injectCurrentUserAutoFill(normalized, originalSource);
        }
        normalized = scriptInjector.injectFormPagePathAndDialog(normalized, formPagePath);
        normalized = this.replaceRouterPushWithDialog(normalized);
        normalized = this.fixDataServiceResponseAssignment(normalized);
        normalized = scriptInjector.injectOptionsVariableAliases(normalized, originalSource, mapping);
        normalized = scriptInjector.injectDataRowFieldMapping(normalized, mapping, services);
        normalized = scriptInjector.injectListDataServiceCode(normalized, jsonConfig, services);
        // 以下 Fixer 为平台 CRUD 注入后的兜底修正（AI 残留或历史模板兼容）
        normalized = this.fixSubmitFormUrl(normalized);
        normalized = this.fixListQueryParams(normalized, services, mapping);
        normalized = this.fixAdvancedSearchMapping(normalized);
        normalized = scriptInjector.removeOrphanRecordIdWatch(normalized);
        // 兜底：仅详情/表单页（或含 getDetail）才注入 recordId；列表页误注入的 watch 已在上方移除
        boolean needsRecordIdInjection = isRecordIdUsedButNotDeclared(normalized)
                || isFormModeUsedButNotDeclared(normalized);
        boolean detailLikePage = pageContextHelper.isStandaloneDetailPage(source, originalSource)
                || ((normalized.contains("getDetail") || normalized.contains("loadDetail"))
                        && !pageContextHelper.isSplitMasterDetailPage(originalSource)
                        && !pageContextHelper.isClassicListPage(source, originalSource));
        if (needsRecordIdInjection && detailLikePage) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
            log.warn("详情/表单页引用了 recordId/formMode 但缺少 const 声明，已强制注入");
        }
        if (normalized.contains("generateMockData") || normalized.contains("allMockData")) {
            log.warn("生成脚本仍包含 Mock 数据逻辑，请检查 AI 是否未完全替换静态逻辑");
        }
        normalized = deduplicateConstDeclarations(normalized);
        normalized = LowcodeVueTextUtil.repairOrphanedCatchFragments(normalized);
        normalized = LowcodeVueTextUtil.repairUnclosedLcSystemInfoFill(normalized);
        normalized = LowcodeVueTextUtil.stripTypeScriptAssertions(normalized);
        normalized = scriptInjector.removeOrphanRecordIdWatch(normalized);
        if (needsRecordIdInjection && detailLikePage
                && (isRecordIdUsedButNotDeclared(normalized) || isFormModeUsedButNotDeclared(normalized))) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
            log.warn("去重后 recordId/formMode 声明缺失，已再次注入");
        }
        return normalized;
    }

    /**
     * 按 Template 引用补全 Script 缺失的标准别名（避免静态页方法名与平台契约不一致触发校验重试）。
     */
    public String injectMissingTemplateBindings(String script, String template) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(template)) {
            return script;
        }
        StringBuilder block = new StringBuilder();
        if (script.contains("submitForm") && referencesTemplateHandler(template, "handleSubmit")
                && !hasScriptBinding(script, "handleSubmit")) {
            block.append("const handleSubmit = () => submitForm();\n");
        }
        if (referencesTemplateHandler(template, "handleBack") && !hasScriptBinding(script, "handleBack")) {
            block.append("const handleBack = () => router.back();\n");
        }
        if (referencesTemplateHandler(template, "handleSaveDraft") && !hasScriptBinding(script, "handleSaveDraft")) {
            block.append("const handleSaveDraft = async () => { ElMessage.info('草稿保存待实现'); };\n");
        }
        if ((template.contains("v-model=\"activeTab\"") || template.contains("v-model='activeTab'"))
                && !hasScriptBinding(script, "activeTab")) {
            String firstTab = extractFirstTabPaneName(template);
            block.append("const activeTab = ref('").append(firstTab).append("');\n");
        }
        Matcher legacyAdd = Pattern.compile("handle([A-Za-z0-9]+)Add").matcher(template);
        Set<String> legacyNames = new LinkedHashSet<>();
        while (legacyAdd.find()) {
            legacyNames.add(legacyAdd.group(0));
        }
        for (String legacy : legacyNames) {
            if (hasScriptBinding(script, legacy)) {
                continue;
            }
            Matcher m = Pattern.compile("handle([A-Za-z0-9]+)Add").matcher(legacy);
            if (!m.matches()) {
                continue;
            }
            String prefix = m.group(1);
            String cap = Character.toUpperCase(prefix.charAt(0)) + prefix.substring(1);
            String standard = "handleAdd" + cap;
            if (script.contains(standard)) {
                block.append("const ").append(legacy).append(" = () => ").append(standard).append("();\n");
            }
        }
        if (block.length() == 0) {
            return script;
        }
        log.info("已按 Template 补全 Script 绑定别名: {}", block.toString().trim());
        return script + "\n" + block;
    }

    private boolean referencesTemplateHandler(String template, String handler) {
        return template.contains("@click=\"" + handler + "\"")
                || template.contains("@click=\"" + handler + "()\"")
                || template.contains("@" + handler);
    }

    private boolean hasScriptBinding(String script, String name) {
        return Pattern.compile("(?:^|\\n)\\s*(?:const|let|var|function)\\s+" + Pattern.quote(name) + "\\b",
                Pattern.MULTILINE).matcher(script).find();
    }

    private String extractFirstTabPaneName(String template) {
        Matcher matcher = Pattern.compile("<el-tab-pane[^>]+\\bname=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                .matcher(template);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "basic";
    }

    /**
     * 去除 script 中重复的 const 声明块（保留最后一次出现），避免 Vite 编译 Identifier already declared
     */
    public String deduplicateConstDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Pattern constRefPattern = Pattern.compile(
                "(?:^|\\n|\\r)(\\s*)(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*ref\\s*\\([^)]*\\)\\s*;?",
                Pattern.MULTILINE);
        Matcher matcher = constRefPattern.matcher(script);
        List<int[]> refMatches = new ArrayList<>();
        List<String> refNames = new ArrayList<>();
        while (matcher.find()) {
            refMatches.add(new int[] { matcher.start(), matcher.end() });
            refNames.add(matcher.group(2));
        }
        Map<String, Integer> refCount = new LinkedHashMap<>();
        Map<String, Integer> refLastIndex = new LinkedHashMap<>();
        for (int i = 0; i < refNames.size(); i++) {
            String name = refNames.get(i);
            refCount.merge(name, 1, Integer::sum);
            refLastIndex.put(name, i);
        }
        List<int[]> removeRanges = new ArrayList<>();
        for (int i = 0; i < refNames.size(); i++) {
            String name = refNames.get(i);
            if (refCount.get(name) <= 1 || refLastIndex.get(name) == i) {
                continue;
            }
            int[] refRange = refMatches.get(i);
            removeRanges.add(refRange);
            String loadFn = "load" + LowcodeVueTextUtil.capitalize(name);
            int[] loaderRange = findConstAsyncFnRange(script, loadFn);
            if (loaderRange[0] >= 0 && loaderRange[0] >= refRange[0] && loaderRange[0] <= refRange[1] + 300) {
                removeRanges.add(loaderRange);
            }
            log.info("移除重复 const 声明: {}", name);
        }
        script = removeRangesFromEnd(script, removeRanges);

        Pattern constAsyncFnPattern = Pattern.compile(
                "(?:^|\\n|\\r)(\\s*)const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*async\\s*\\([^)]*\\)\\s*=>\\s*\\{",
                Pattern.MULTILINE);
        matcher = constAsyncFnPattern.matcher(script);
        List<int[]> fnMatches = new ArrayList<>();
        List<String> fnNames = new ArrayList<>();
        while (matcher.find()) {
            int braceStart = matcher.end() - 1;
            int blockEnd = findMatchingBraceEnd(script, braceStart);
            if (blockEnd < 0) {
                continue;
            }
            int end = blockEnd + 1;
            if (end < script.length() && script.charAt(end) == ';') {
                end++;
            }
            fnMatches.add(new int[] { matcher.start(), end });
            fnNames.add(matcher.group(2));
        }
        Map<String, Integer> fnCount = new LinkedHashMap<>();
        Map<String, Integer> fnLastIndex = new LinkedHashMap<>();
        for (int i = 0; i < fnNames.size(); i++) {
            String name = fnNames.get(i);
            fnCount.merge(name, 1, Integer::sum);
            fnLastIndex.put(name, i);
        }
        removeRanges.clear();
        for (int i = 0; i < fnNames.size(); i++) {
            String name = fnNames.get(i);
            if (fnCount.get(name) <= 1 || fnLastIndex.get(name) == i) {
                continue;
            }
            removeRanges.add(fnMatches.get(i));
            log.info("移除重复 async 函数声明: {}", name);
        }
        script = removeRangesFromEnd(script, removeRanges);

        // 同步箭头函数：const getLabel = (a, b) => { ... }（平台与 AI 重复声明时兜底）
        Pattern constSyncArrowPattern = Pattern.compile(
                "(?:^|\\n|\\r)(\\s*)const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*(?:async\\s*)?\\([^)]*\\)\\s*=>\\s*\\{",
                Pattern.MULTILINE);
        matcher = constSyncArrowPattern.matcher(script);
        List<int[]> syncMatches = new ArrayList<>();
        List<String> syncNames = new ArrayList<>();
        while (matcher.find()) {
            int braceStart = matcher.end() - 1;
            int blockEnd = findMatchingBraceEnd(script, braceStart);
            if (blockEnd < 0) {
                continue;
            }
            int end = blockEnd + 1;
            if (end < script.length() && script.charAt(end) == ';') {
                end++;
            }
            syncMatches.add(new int[] { matcher.start(), end });
            syncNames.add(matcher.group(2));
        }
        Map<String, Integer> syncCount = new LinkedHashMap<>();
        Map<String, Integer> syncLastIndex = new LinkedHashMap<>();
        for (int i = 0; i < syncNames.size(); i++) {
            String name = syncNames.get(i);
            syncCount.merge(name, 1, Integer::sum);
            syncLastIndex.put(name, i);
        }
        removeRanges.clear();
        for (int i = 0; i < syncNames.size(); i++) {
            String name = syncNames.get(i);
            if (syncCount.get(name) <= 1 || syncLastIndex.get(name) == i) {
                continue;
            }
            removeRanges.add(syncMatches.get(i));
            log.info("移除重复同步箭头函数声明: {}", name);
        }
        script = removeRangesFromEnd(script, removeRanges);

        script = deduplicateComputedDeclarations(script);
        return LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
    }

    /**
     * 去除重复的 const computed 声明（保留最后一次），兜底平台 CRUD 与 AI 重复声明 isReadOnly/formMode 等。
     */
    private String deduplicateComputedDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Pattern pattern = Pattern.compile(
                "(?:^|\\n|\\r)(\\s*)const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*computed\\s*\\(",
                Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(script);
        List<int[]> matches = new ArrayList<>();
        List<String> names = new ArrayList<>();
        while (matcher.find()) {
            int openParen = matcher.end() - 1;
            int closeParen = findMatchingParenEnd(script, openParen);
            if (closeParen < 0) {
                continue;
            }
            int end = closeParen + 1;
            if (end < script.length() && script.charAt(end) == ';') {
                end++;
            }
            matches.add(new int[] { matcher.start(), end });
            names.add(matcher.group(2));
        }
        Map<String, Integer> count = new LinkedHashMap<>();
        Map<String, Integer> lastIndex = new LinkedHashMap<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            count.merge(name, 1, Integer::sum);
            lastIndex.put(name, i);
        }
        List<int[]> removeRanges = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            if (count.get(name) <= 1 || lastIndex.get(name) == i) {
                continue;
            }
            removeRanges.add(matches.get(i));
            log.info("移除重复 const computed 声明: {}", name);
        }
        return removeRangesFromEnd(script, removeRanges);
    }

    private int findMatchingParenEnd(String script, int openParen) {
        int depth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        for (int i = openParen; i < script.length(); i++) {
            char c = script.charAt(i);
            char prev = i > 0 ? script.charAt(i - 1) : '\0';
            if (prev == '\\') {
                continue;
            }
            if (c == '\'' && !inDouble && !inTemplate) {
                inSingle = !inSingle;
                continue;
            }
            if (c == '"' && !inSingle && !inTemplate) {
                inDouble = !inDouble;
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inTemplate = !inTemplate;
                continue;
            }
            if (inSingle || inDouble || inTemplate) {
                continue;
            }
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private int[] findConstAsyncFnRange(String script, String fnName) {
        Pattern pattern = Pattern.compile(
                "(?:^|\\n|\\r)\\s*const\\s+" + Pattern.quote(fnName) + "\\s*=\\s*async\\s*\\(\\)\\s*=>\\s*\\{",
                Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(script);
        if (!matcher.find()) {
            return new int[] { -1, -1 };
        }
        int braceStart = matcher.end() - 1;
        int blockEnd = findMatchingBraceEnd(script, braceStart);
        if (blockEnd < 0) {
            return new int[] { -1, -1 };
        }
        int end = blockEnd + 1;
        if (end < script.length() && script.charAt(end) == ';') {
            end++;
        }
        return new int[] { matcher.start(), end };
    }

    private String removeRangesFromEnd(String script, List<int[]> ranges) {
        if (ranges.isEmpty()) {
            return script;
        }
        ranges.sort((a, b) -> Integer.compare(b[0], a[0]));
        String result = script;
        for (int[] range : ranges) {
            if (range[0] >= 0 && range[1] > range[0] && range[1] <= result.length()) {
                result = result.substring(0, range[0]) + result.substring(range[1]);
            }
        }
        return result;
    }

    private int findMatchingBraceEnd(String text, int openBraceIndex) {
        return LowcodeVueTextUtil.findMatchingBraceEnd(text, openBraceIndex);
    }

    /**
     * 修正高级查询 applyAdvancedSearch 将优先级/审核状态错误映射到同一 advancedParams 字段的问题。
     */
    public String fixAdvancedSearchMapping(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("advancedParams")) {
            return script;
        }
        String result = script;
        if (result.contains("queryParams._shzt = advancedParams.lc_gzjh")) {
            result = result.replace("queryParams._shzt = advancedParams.lc_gzjh",
                    "queryParams._shzt = advancedParams.shzt");
            log.info("已修正 applyAdvancedSearch：审核状态映射 advancedParams.shzt");
        }
        if (result.contains("queryParams.lc_gzjh = advancedParams.lc_gzjh")) {
            result = result.replace("queryParams.lc_gzjh = advancedParams.lc_gzjh",
                    "queryParams.lc_gzjh = advancedParams.category_id");
            log.info("已修正 applyAdvancedSearch：优先级映射 advancedParams.category_id");
        }
        Pattern advancedParamsPattern = Pattern.compile(
                "(const advancedParams = reactive\\(\\{)([\\s\\S]*?)(\\}\\);)");
        Matcher matcher = advancedParamsPattern.matcher(result);
        StringBuffer apSb = new StringBuffer();
        boolean apFixed = false;
        while (matcher.find()) {
            String body = matcher.group(2);
            if (body.split("lc_gzjh", -1).length > 2) {
                String fixedBody = body.replaceFirst("lc_gzjh\\s*:", "category_id:");
                int lastIdx = fixedBody.lastIndexOf("lc_gzjh");
                if (lastIdx >= 0) {
                    fixedBody = fixedBody.substring(0, lastIdx) + "shzt"
                            + fixedBody.substring(lastIdx + "lc_gzjh".length());
                }
                matcher.appendReplacement(apSb,
                        Matcher.quoteReplacement(matcher.group(1) + fixedBody + matcher.group(3)));
                apFixed = true;
            } else {
                matcher.appendReplacement(apSb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(apSb);
        if (apFixed) {
            result = apSb.toString();
            log.info("已修正 advancedParams 重复 lc_gzjh 字段为 category_id / shzt");
        }
        return result;
    }

    private static final Pattern RECORD_ID_DECL = Pattern.compile(
            "^[ \\t]*const\\s+recordId\\s*=", Pattern.MULTILINE);
    private static final Pattern FORM_MODE_DECL = Pattern.compile(
            "^[ \\t]*const\\s+formMode\\s*=", Pattern.MULTILINE);

    private boolean isRecordIdUsedButNotDeclared(String script) {
        return script.contains("recordId") && !RECORD_ID_DECL.matcher(script).find();
    }

    private boolean isFormModeUsedButNotDeclared(String script) {
        return script.contains("formMode") && !FORM_MODE_DECL.matcher(script).find();
    }

    public String ensureUploadActionHelper(String script, String template) {
        return componentReplacer.ensureUploadActionHelper(script, template);
    }
}