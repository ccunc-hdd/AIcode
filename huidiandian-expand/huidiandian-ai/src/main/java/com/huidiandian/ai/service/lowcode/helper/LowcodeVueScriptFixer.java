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
        String formBody = LowcodeVueTextUtil.extractFormReactiveInnerBody(script);
        if (StringUtils.isEmpty(formBody)) {
            return script;
        }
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
        int[] span = LowcodeVueTextUtil.findFormReactiveDeclarationSpan(script);
        if (span == null) {
            return script;
        }
        String newFormDecl = "const form = reactive({" + buildFormReactiveBody(fields) + "})";
        String result = script.substring(0, span[0]) + newFormDecl + script.substring(span[1]);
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
        String template = LowcodeVueTextUtil.extractVueBlock(originalSource, "template");
        return normalizeGeneratedScript(script, template, originalSource, formPagePath, jsonConfig, services, step11Result,
                fieldMapping, source, null, false);
    }

    public String normalizeGeneratedScript(String script, String originalSource, String formPagePath,
            String jsonConfig, List<SysLcDataService> services, String step11Result, Map<String, String> fieldMapping,
            SysLcPageSource source, String formBindingsResult) {
        String template = LowcodeVueTextUtil.extractVueBlock(originalSource, "template");
        return normalizeGeneratedScript(script, template, originalSource, formPagePath, jsonConfig, services, step11Result,
                fieldMapping, source, formBindingsResult, false);
    }

    public String normalizeGeneratedScript(String script, String template, String originalSource, String formPagePath,
            String jsonConfig, List<SysLcDataService> services, String step11Result, Map<String, String> fieldMapping,
            SysLcPageSource source, String formBindingsResult) {
        return normalizeGeneratedScript(script, template, originalSource, formPagePath, jsonConfig, services, step11Result,
                fieldMapping, source, formBindingsResult, false);
    }

    public String normalizeGeneratedScript(String script, String template, String originalSource, String formPagePath,
            String jsonConfig, List<SysLcDataService> services, String step11Result, Map<String, String> fieldMapping,
            SysLcPageSource source, String formBindingsResult, boolean skipPlatformCrudInjection) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        // 优先使用 mapping_json 主路径解析字段映射
        Map<String, String> mapping = fieldMapping != null ? fieldMapping : fieldMappingHelper.parseFieldMapping(step11Result);
        String normalized = LowcodeVueTextUtil.stripTypeScriptAssertions(script);
        normalized = fieldMappingHelper.applyFieldMapping(normalized, mapping);
        normalized = this.fixCollapsedFormReactive(normalized, originalSource);
        normalized = this.fixGetDetailFormAssignment(normalized);
        if (pageContextHelper.isStandaloneFormPage(source, originalSource, step11Result)) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
        }
        if (!skipPlatformCrudInjection) {
            normalized = scriptInjector.injectStandardCrud(normalized, source, originalSource, formBindingsResult,
                    step11Result);
            List<String> contractWarnings = scriptInjector.validateStandardCrudContract(normalized, source,
                    originalSource);
            for (String warning : contractWarnings) {
                log.warn("[标准CRUD契约] {}", warning);
            }
            if (source != null) {
                String pageType = pageContextHelper.resolvePageTypeCode(source, originalSource);
                if ("standalone_form".equals(pageType) || "master_detail".equals(pageType)) {
                    normalized = upgradePlainRecordIdBinding(normalized);
                    normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
                    normalized = ensureFormModeBindings(normalized, null);
                    normalized = scriptInjector.ensureWatchImport(normalized);
                    log.info("平台 CRUD 注入后已补全 {} 页 recordId/formMode", pageType);
                }
            }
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
        normalized = this.fixCategoryTypeParams(normalized, template, mapping, step11Result);
        normalized = this.fixTreeOptionFieldMapping(normalized);
        normalized = scriptInjector.injectCategoryTreeLoaders(normalized, template, mapping);
        normalized = scriptInjector.injectDeptTreeLoaders(normalized, template);
        normalized = fixOnMountedAwaitRequiresAsync(normalized);
        if (pageContextHelper.isStandaloneFormPage(source, originalSource, step11Result)) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
            normalized = scriptInjector.injectCurrentUserAutoFill(normalized, originalSource);
        } else if (pageContextHelper.isSplitMasterDetailPage(originalSource)) {
            normalized = scriptInjector.injectCurrentUserAutoFill(normalized, originalSource);
        }
        normalized = scriptInjector.injectFormPagePathAndDialog(normalized, formPagePath);
        normalized = this.replaceRouterPushWithDialog(normalized);
        normalized = this.fixDataServiceResponseAssignment(normalized);
        normalized = scriptInjector.injectOptionsVariableAliases(normalized, template, mapping);
        normalized = scriptInjector.injectDataRowFieldMapping(normalized, mapping, services);
        normalized = scriptInjector.injectListDataServiceCode(normalized, jsonConfig, services);
        // 以下 Fixer 为平台 CRUD 注入后的兜底修正（AI 残留或历史模板兼容）
        normalized = this.fixSubmitFormUrl(normalized);
        normalized = this.fixListQueryParams(normalized, services, mapping);
        normalized = this.fixAdvancedSearchMapping(normalized);
        normalized = scriptInjector.removeOrphanRecordIdWatch(normalized);
        // 兜底：仅详情/表单页（或含 getDetail）才注入 recordId；列表页误注入 of watch 已在上方移除
        boolean needsRecordIdInjection = isRecordIdUsedButNotDeclared(normalized, template)
                || isFormModeUsedButNotDeclared(normalized, template)
                // 普通常量 recordId（非 computed/ref）也需要升级，否则后续 watch 的 recordId.value 会报 ReferenceError
                || isRecordIdPlainConst(normalized);
        boolean detailLikePage = pageContextHelper.isStandaloneFormPage(source, originalSource, step11Result)
                || pageContextHelper.isSplitMasterDetailPage(originalSource)
                || templateReferencesWord(template, "recordId")
                || templateReferencesWord(template, "formMode")
                || ((normalized.contains("getDetail") || normalized.contains("loadDetail"))
                        && !pageContextHelper.isClassicListPage(source, originalSource));
        if (needsRecordIdInjection && detailLikePage) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
            log.warn("详情/表单页引用了 recordId/formMode 但缺少 const 声明或为普通常量，已强制注入/升级");
        }
        if (normalized.contains("generateMockData") || normalized.contains("allMockData")) {
            log.warn("生成脚本仍包含 Mock 数据逻辑，请检查 AI 是否未完全替换静态逻辑");
        }
        normalized = deduplicateConstDeclarations(normalized);
        normalized = LowcodeVueTextUtil.repairOrphanedCatchFragments(normalized);
        normalized = LowcodeVueTextUtil.repairUnclosedLcSystemInfoFill(normalized);
        normalized = scriptInjector.normalizeRecordIdWatch(normalized);
        normalized = LowcodeVueTextUtil.stripTypeScriptAssertions(normalized);
        normalized = scriptInjector.removeOrphanRecordIdWatch(normalized);
        normalized = scriptInjector.ensureWatchImport(normalized);
        normalized = ensureFormModeBindings(normalized, null);
        if (needsRecordIdInjection && detailLikePage
                && (isRecordIdUsedButNotDeclared(normalized, template) || isFormModeUsedButNotDeclared(normalized, template))) {
            normalized = scriptInjector.injectDetailPagePropsAndLoaders(normalized);
            log.warn("去重后 recordId/formMode 声明缺失，已再次注入");
        } else if (isFormModeUsedButNotDeclared(normalized, template)) {
            normalized = ensureFormModeBindings(normalized, null);
        }
        normalized = LowcodeVueTextUtil.hoistImportStatements(normalized);
        return normalized;
    }

    /**
     * 按 Template 引用补全 Script 缺失的标准别名（避免静态页方法名与平台契约不一致触发校验重试）。
     */
    public String patchPcListFormPath(String script, String formPagePath) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(formPagePath)) {
            return script;
        }
        String escaped = formPagePath.replace("\\", "\\\\").replace("'", "\\'");
        String replacement = """
                const getFormPath = () => {
                  const appId = sessionStorage.getItem('App-Id');
                  const path = '%s';
                  return appId ? `/app/${appId}${path}` : path;
                };""".formatted(escaped);
        Matcher matcher = Pattern.compile("const getFormPath = \\(\\) => \\{[\\s\\S]*?\\};").matcher(script);
        if (matcher.find()) {
            return matcher.replaceFirst(Matcher.quoteReplacement(replacement));
        }
        return LowcodeVueTextUtil.injectBeforeScriptClose(script, "\n" + replacement + "\n");
    }

    /**
     * 将 AI CUSTOM 区（图表/统计等）合并进 pc-list-agent.js 完整 Script。
     */
    public String mergeCustomScriptIntoPcList(String pcListScript, String customShell) {
        return mergeCustomScriptIntoPcList(pcListScript, customShell, null, null);
    }

    public String mergeCustomScriptIntoPcList(String pcListScript, String customShell, SysLcPageSource source,
            String originalSource) {
        if (StringUtils.isEmpty(pcListScript) || StringUtils.isEmpty(customShell)) {
            return pcListScript;
        }
        Pattern customBlock = Pattern.compile(
                Pattern.quote(LowcodeSfcScriptContract.CUSTOM_SCRIPT_START) + "([\\s\\S]*?)"
                        + Pattern.quote(LowcodeSfcScriptContract.CUSTOM_SCRIPT_END));
        Matcher matcher = customBlock.matcher(customShell);
        StringBuilder customBody = new StringBuilder();
        while (matcher.find()) {
            String body = matcher.group(1).trim();
            if (StringUtils.isNotEmpty(body)) {
                if (customBody.length() > 0) {
                    customBody.append("\n\n");
                }
                customBody.append(body);
            }
        }
        if (customBody.length() == 0) {
            return pcListScript;
        }
        String pageType = pageContextHelper.resolvePageTypeCode(source, originalSource);
        String strippedCustom = scriptInjector.stripPlatformOwnedDefinitions(customBody.toString(), pageType);
        if (!strippedCustom.equals(customBody.toString())) {
            log.info("pc-list 合并前已从 CUSTOM 区剥离与标准 CRUD 冲突的声明");
        }
        String block = LowcodeSfcScriptContract.CUSTOM_SCRIPT_START + "\n" + strippedCustom + "\n"
                + LowcodeSfcScriptContract.CUSTOM_SCRIPT_END + "\n";
        return LowcodeVueTextUtil.injectBeforeScriptClose(pcListScript, block);
    }

    /** Script 含 watch() 调用时补全 vue import，避免运行时 ReferenceError。 */
    public String ensureWatchImport(String script) {
        return scriptInjector.ensureWatchImport(script);
    }

    public String ensureRefImport(String script) {
        return ensureVueNamedImport(script, "ref");
    }

    public String ensureReactiveImport(String script) {
        return ensureVueNamedImport(script, "reactive");
    }

    private String ensureVueNamedImport(String script, String name) {
        if (StringUtils.isEmpty(script) || !script.contains(name + "(")) {
            return script;
        }
        Pattern vueImport = Pattern.compile("import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue['\"]");
        Matcher matcher = vueImport.matcher(script);
        if (matcher.find()) {
            String importList = matcher.group(1);
            if (Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(importList).find()) {
                return script;
            }
            String patched = matcher.group(0).replaceFirst("\\{", "{ " + name + ", ");
            return script.replace(matcher.group(0), patched);
        }
        return "import { " + name + " } from 'vue';\n" + script;
    }


    /**
     * 编译前最后兜底：独立表单页 recordId/formMode、Template :model="formData" 等运行时绑定。
     */
    public String ensurePreCompileBindings(String script, String template, SysLcPageSource source,
            String originalSource, String step11Result) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        script = ensureDetailBindingsFromTemplate(script, template, source, originalSource, step11Result);
        script = ensureFormDataBinding(script, template);
        StringBuilder preBlock = new StringBuilder();
        appendEmbeddedListCrudBindings(preBlock, script, template);
        if (preBlock.length() > 0) {
            script = LowcodeVueTextUtil.injectBeforeScriptClose(script, preBlock.toString());
        }
        script = ensureReactiveImport(script);
        script = ensureWatchImport(script);
        script = ensureUploadActionHelper(script, template);
        return script;
    }

    private String ensureFormDataBinding(String script, String template) {
        if (StringUtils.isEmpty(template) || !templateReferencesName(template, "formData")
                || hasScriptBinding(script, "formData")) {
            return script;
        }
        String inject;
        if (hasScriptBinding(script, "form")) {
            inject = "const formData = form;\n";
        } else {
            Set<String> fields = extractFormFieldsFromModel(template, "formData");
            StringBuilder body = new StringBuilder("  id: ''");
            for (String field : fields) {
                if ("id".equals(field)) {
                    continue;
                }
                body.append(",\n  ").append(field).append(": ''");
            }
            inject = "const formData = reactive({\n" + body + "\n});\n";
        }
        log.info("已补全 Template :model=\"formData\" 绑定");
        return LowcodeVueTextUtil.injectBeforeScriptClose(script, inject);
    }

    /**
     * Template/Script 引用 formMode 或 formModeVal 时补全声明，避免列表页合并后 ReferenceError。
     */
    public String ensureFormModeBindings(String script, String template) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String combined = script + (template != null ? template : "");
        boolean usesFormMode = Pattern.compile("\\bformMode\\b").matcher(combined).find();
        boolean usesFormModeVal = Pattern.compile("\\bformModeVal\\b").matcher(combined).find();
        if (!usesFormMode && !usesFormModeVal) {
            return script;
        }
        String result = script;
        if (usesFormMode && !hasFormModeDeclaration(result)) {
            result = injectFormModeRef(result);
            log.info("已补全缺失的 formMode ref 声明");
        }
        if (usesFormModeVal && !hasFormModeValDeclaration(result)) {
            if (hasFormModeDeclaration(result)) {
                result = injectAfterFormModeBlock(result, "const formModeVal = formMode;\n");
            } else {
                result = injectFormModeRef(result);
                result = injectAfterFormModeBlock(result, "const formModeVal = formMode;\n");
            }
            log.info("已补全缺失的 formModeVal 声明");
        }
        return result;
    }

    private String injectFormModeRef(String script) {
        String decl = "const formMode = ref('add');\n";
        if (script.contains("const formId = ref(")) {
            return script.replaceFirst("(const formId = ref\\([^;]+;\\s*\\n)", "$1" + decl);
        }
        if (script.contains("const formOpen = ref(")) {
            return script.replaceFirst("(const formOpen = ref\\([^;]+;\\s*\\n)", "$1" + decl);
        }
        Matcher importMatcher = Pattern.compile("^(import .+;\\s*\\n)+", Pattern.MULTILINE).matcher(script);
        if (importMatcher.find()) {
            return script.substring(0, importMatcher.end()) + "\n" + decl + script.substring(importMatcher.end());
        }
        return decl + script;
    }

    private String injectAfterFormModeBlock(String script, String insertion) {
        Matcher matcher = FORM_MODE_DECL.matcher(script);
        if (!matcher.find()) {
            return script + insertion;
        }
        int lineEnd = script.indexOf('\n', matcher.end());
        if (lineEnd < 0) {
            return script + "\n" + insertion;
        }
        return script.substring(0, lineEnd + 1) + insertion + script.substring(lineEnd + 1);
    }

    private boolean hasFormModeDeclaration(String script) {
        return FORM_MODE_DECL.matcher(script).find()
                || Pattern.compile("^[ \\t]*const\\s+formMode\\s*=\\s*computed", Pattern.MULTILINE).matcher(script)
                        .find();
    }

    private boolean hasFormModeValDeclaration(String script) {
        return Pattern.compile("^[ \\t]*const\\s+formModeVal\\s*=", Pattern.MULTILINE).matcher(script).find();
    }

    public String injectMissingTemplateBindings(String script, String template) {
        return injectMissingTemplateBindings(script, template, null, null, null);
    }

    public String injectMissingTemplateBindings(String script, String template, SysLcPageSource source,
            String originalSource, String step11Result) {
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
        appendFormPageHandlerBindings(block, script, template);
        appendListPageTemplateBindings(block, script, template);
        appendEmbeddedListCrudBindings(block, script, template);
        appendSubTableBindings(block, script, template);
        appendUnresolvedTemplateHandlers(block, script, template);
        String result = script;
        if (block.length() > 0) {
            log.info("已按 Template 补全 Script 绑定别名: {}", block.toString().trim());
            result = LowcodeVueTextUtil.injectBeforeScriptClose(script, block.toString());
        }
        result = ensureFormModeBindings(result, template);
        result = ensureReactiveImport(result);
        result = ensureRefImport(result);
        return ensureDetailBindingsFromTemplate(result, template, source, originalSource, step11Result);
    }

    /**
     * 补全表单/多标签页 Template 常见但未生成的 handler（handleTabClick、resetForm 等）。
     */
    private void appendFormPageHandlerBindings(StringBuilder block, String script, String template) {
        if (referencesTemplateHandler(template, "handleTabChange") && !hasScriptBinding(script, "handleTabChange")) {
            if (!hasScriptBinding(script, "activeTab")) {
                String firstTab = extractFirstTabPaneName(template);
                block.append("const activeTab = ref('").append(firstTab).append("');\n");
            }
            if (hasScriptBinding(script, "loadDetailList")) {
                block.append(
                        "const handleTabChange = (tabName) => { if (tabName === 'detail') loadDetailList(); };\n");
            } else {
                block.append("const handleTabChange = (tabName) => { activeTab.value = tabName; };\n");
            }
        }
        if (referencesTemplateHandler(template, "handleTabClick") && !hasScriptBinding(script, "handleTabClick")) {
            if (!hasScriptBinding(script, "activeTab")) {
                String firstTab = extractFirstTabPaneName(template);
                block.append("const activeTab = ref('").append(firstTab).append("');\n");
            }
            block.append("const handleTabClick = (tab) => { activeTab.value = tab.paneName ?? tab.props?.name; };\n");
        }
        if (referencesTemplateHandler(template, "handleReset") && !hasScriptBinding(script, "handleReset")) {
            if (templateReferencesName(template, "formRef") && !hasScriptBinding(script, "formRef")) {
                block.append("const formRef = ref(null);\n");
            }
            if (hasScriptBinding(script, "resetQuery")) {
                block.append("const handleReset = () => resetQuery();\n");
            } else if (hasScriptBinding(script, "getDetail")) {
                block.append("const handleReset = () => { formRef.value?.resetFields?.(); getDetail(); };\n");
            } else {
                block.append("const handleReset = () => { formRef.value?.resetFields?.(); };\n");
            }
        }
        if (referencesTemplateHandler(template, "resetForm") && !hasScriptBinding(script, "resetForm")) {
            if (templateReferencesName(template, "formRef") && !hasScriptBinding(script, "formRef")) {
                block.append("const formRef = ref(null);\n");
            }
            if (hasScriptBinding(script, "resetQuery")) {
                block.append("const resetForm = () => resetQuery();\n");
            } else {
                block.append("const resetForm = () => { formRef.value?.resetFields?.(); };\n");
            }
        }
        if (referencesTemplateHandler(template, "resetQuery") && !hasScriptBinding(script, "resetQuery")
                && hasScriptBinding(script, "handleQuery")) {
            boolean queryParamsRefStyle = script.contains("queryParams.value");
            String qp = queryParamsRefStyle ? "queryParams.value" : "queryParams";
            block.append("const resetQuery = () => { ").append(qp).append(".pageNum = 1; getList(); };\n");
        }
    }

    /**
     * Template 引用 recordId/formMode 时补全声明（主从布局、多标签表单等此前易漏注入的场景）。
     */
    private String ensureDetailBindingsFromTemplate(String script, String template, SysLcPageSource source,
            String originalSource, String step11Result) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String combined = script + "\n" + StringUtils.defaultString(template);
        script = upgradePlainRecordIdBinding(script);
        boolean needsRecordId = templateReferencesWord(combined, "recordId") && !hasRecordIdBinding(script);
        boolean needsFormMode = templateReferencesWord(combined, "formMode") && !hasFormModeDeclaration(script);
        if (!needsRecordId && !needsFormMode) {
            return ensureFormModeBindings(script, template);
        }
        if (pageContextHelper.isClassicListPage(source, originalSource)) {
            if (needsRecordId) {
                script = LowcodeVueTextUtil.injectBeforeScriptClose(script, "const recordId = ref('');\n");
                script = ensureRefImport(script);
                log.info("已在列表页补全简易 recordId 声明以防止 ReferenceError");
            }
            return ensureFormModeBindings(script, template);
        }
        script = scriptInjector.injectDetailPagePropsAndLoaders(script);
        log.info("已按 Template 引用补全 recordId/formMode 声明");
        script = ensureFormModeBindings(script, template);
        script = ensureWatchImport(script);
        return script;
    }

    private boolean templateReferencesWord(String text, String word) {
        if (StringUtils.isEmpty(text) || StringUtils.isEmpty(word)) {
            return false;
        }
        return Pattern.compile("(?<!\\.)\\b" + Pattern.quote(word) + "\\b(?!\\s*:)").matcher(text).find();
    }

    private boolean hasRecordIdBinding(String script) {
        return RECORD_ID_DECL.matcher(script).find();
    }

    /**
     * AI 常生成 {@code const recordId = route.query.id}，平台块却使用 {@code recordId.value}，须升级为 computed。
     */
    private String upgradePlainRecordIdBinding(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("recordId.value")) {
            return script;
        }
        if (Pattern.compile("const\\s+recordId\\s*=\\s*(?:computed|ref)\\s*\\(").matcher(script).find()) {
            return script;
        }
        String result = script.replaceAll("(?m)^\\s*const\\s+recordId\\s*=\\s*[^;]+;\\s*\\n?", "");
        log.info("已移除普通常量 recordId，将由 computed 声明替代");
        return result;
    }

    /**
     * 补全经典列表页 Template 引用但平台 CRUD 块未声明的变量/方法（导入、高级查询、左树筛选等）。
     */
    private void appendListPageTemplateBindings(StringBuilder block, String script, String template) {
        boolean queryParamsRefStyle = script.contains("queryParams.value");
        String qp = queryParamsRefStyle ? "queryParams.value" : "queryParams";

        appendRefIfTemplateUses(block, script, template, "showSearch", "true");
        appendRefIfTemplateUses(block, script, template, "searchExpanded", "false");
        appendRefIfTemplateUses(block, script, template, "showTree", "true");
        appendRefIfTemplateUses(block, script, template, "filterText", "''");
        appendRefIfTemplateUses(block, script, template, "treeRef", "null");
        appendRefIfTemplateUses(block, script, template, "ids", "[]");
        appendRefIfTemplateUses(block, script, template, "single", "true");
        appendRefIfTemplateUses(block, script, template, "multiple", "true");
        appendRefIfTemplateUses(block, script, template, "previewOpen", "false");
        appendRefIfTemplateUses(block, script, template, "previewSrc", "''");
        appendRefIfTemplateUses(block, script, template, "previewTitle", "''");
        appendRefIfTemplateUses(block, script, template, "showBatchDialog", "false");
        appendRefIfTemplateUses(block, script, template, "batchSubmitting", "false");

        if (templateReferencesName(template, "formOpen") && !hasScriptBinding(script, "formOpen")) {
            if (hasScriptBinding(script, "dialogVisible")) {
                block.append("const formOpen = dialogVisible;\n");
            } else {
                appendRefIfTemplateUses(block, script, template, "formOpen", "false");
            }
        }
        if (templateReferencesName(template, "formTitle") && !hasScriptBinding(script, "formTitle")) {
            block.append("const formTitle = ref('');\n");
        }
        if (templateReferencesName(template, "formDialogVisible") && !hasScriptBinding(script, "formDialogVisible")) {
            if (hasScriptBinding(script, "dialogVisible")) {
                block.append("const formDialogVisible = dialogVisible;\n");
            } else {
                appendRefIfTemplateUses(block, script, template, "formDialogVisible", "false");
            }
        }
        if (templateReferencesName(template, "formDialogTitle") && !hasScriptBinding(script, "formDialogTitle")) {
            block.append("const formDialogTitle = ref('');\n");
        }
        appendRefIfTemplateUses(block, script, template, "formId", "''");
        appendRefIfTemplateUses(block, script, template, "formModeVal", "'add'");
        appendRefIfTemplateUses(block, script, template, "dialogVisible", "false");
        appendRefIfTemplateUses(block, script, template, "formPagePath", "''");
        if (shouldInjectQueryParams(script, template)) {
            Set<String> fields = extractQueryParamFieldsFromTemplate(template);
            StringBuilder body = new StringBuilder("  pageNum: 1,\n  pageSize: 10");
            for (String field : fields) {
                if (!"pageNum".equals(field) && !"pageSize".equals(field)) {
                    body.append(",\n  ").append(field).append(": ''");
                }
            }
            block.append("const queryParams = reactive({\n").append(body).append("\n});\n");
        }
        if (templateReferencesName(template, "isReadOnly") && !hasScriptBinding(script, "isReadOnly")
                && !hasScriptBinding(script, "formMode")) {
            block.append("const isReadOnly = ref(false);\n");
        }
        if (referencesTemplateHandler(template, "batchOperation") && !hasScriptBinding(script, "batchOperation")) {
            block.append(
                    "const batchOperation = (type) => { ElMessage.info('批量操作「' + type + '」待实现'); };\n");
        }
        appendMissingOptionsRefs(block, script, template);

        if (referencesTemplateHandler(template, "handleSearch") && !hasScriptBinding(script, "handleSearch")) {
            if (hasScriptBinding(script, "handleQuery")) {
                block.append("const handleSearch = () => handleQuery();\n");
            } else {
                block.append("const handleSearch = () => { ").append(qp).append(".pageNum = 1; getList(); };\n");
            }
        }

        if ((referencesTemplateHandler(template, "handleTreeNodeClick")
                || referencesTemplateHandler(template, "handleNodeClick"))
                && !hasScriptBinding(script, "handleTreeNodeClick")
                && !hasScriptBinding(script, "handleNodeClick")) {
            String treeField = extractTreeFilterField(template);
            block.append("const handleTreeNodeClick = (data) => {\n")
                    .append("  if (data && data.id != null) { ").append(qp).append(".").append(treeField)
                    .append(" = data.id; }\n")
                    .append("  if (typeof handleQuery === 'function') handleQuery();\n")
                    .append("  else getList();\n")
                    .append("};\n");
        } else if (referencesTemplateHandler(template, "handleTreeNodeClick")
                && !hasScriptBinding(script, "handleTreeNodeClick")
                && hasScriptBinding(script, "handleNodeClick")) {
            block.append("const handleTreeNodeClick = (data) => handleNodeClick(data);\n");
        } else if (referencesTemplateHandler(template, "handleNodeClick")
                && !hasScriptBinding(script, "handleNodeClick")
                && hasScriptBinding(script, "handleTreeNodeClick")) {
            block.append("const handleNodeClick = (data) => handleTreeNodeClick(data);\n");
        }

        if (template.contains("filterNode") && !hasScriptBinding(script, "filterNode")) {
            block.append("""
                    function filterNode(value, data) {
                      if (!value) return true;
                      return (data.name || '').indexOf(value) !== -1;
                    }
                    """);
        }

        appendImportBindings(block, script, template);
        appendAdvancedSearchBindings(block, script, template, qp);
        appendFormBindings(block, script, template);
        appendBatchBindings(block, script, template);
        appendFlowListBindings(block, script, template);

        if (referencesTemplateHandler(template, "handleFilePreview") && !hasScriptBinding(script, "handleFilePreview")) {
            block.append("""
                    const handleFilePreview = (file) => {
                      previewTitle.value = file?.name || '';
                      previewSrc.value = file?.url || '';
                      previewOpen.value = true;
                    };
                    """);
        }
    }

    private void appendImportBindings(StringBuilder block, String script, String template) {
        boolean needsImport = referencesTemplateHandler(template, "handleImport")
                || referencesTemplateHandler(template, "handleImportSubmit")
                || referencesTemplateHandler(template, "handleImportFileChange")
                || template.contains("importDialogVisible")
                || template.contains("importUploadUrl");
        if (!needsImport) {
            return;
        }
        appendRefIfTemplateUses(block, script, template, "importDialogVisible", "false");
        appendRefIfTemplateUses(block, script, template, "importLoading", "false");
        appendRefIfTemplateUses(block, script, template, "uploadRef", "null");
        appendRefIfTemplateUses(block, script, template, "importFile", "null");
        if (referencesTemplateHandler(template, "handleImport") && !hasScriptBinding(script, "handleImport")) {
            block.append("""
                    const handleImport = () => {
                      importFile.value = null;
                      uploadRef.value?.clearFiles?.();
                      importDialogVisible.value = true;
                    };
                    """);
        }
        if (referencesTemplateHandler(template, "handleImportFileChange")
                && !hasScriptBinding(script, "handleImportFileChange")) {
            block.append("const handleImportFileChange = (file) => { importFile.value = file?.raw || file; };\n");
        }
        if (referencesTemplateHandler(template, "handleImportSubmit")
                && !hasScriptBinding(script, "handleImportSubmit")) {
            block.append("""
                    const handleImportSubmit = async () => {
                      if (!importFile.value) { ElMessage.warning('请选择文件'); return; }
                      importLoading.value = true;
                      try {
                        const formData = new FormData();
                        formData.append('file', importFile.value);
                        const tn = typeof tableName !== 'undefined' ? (tableName.value || tableName) : '';
                        const res = await request({
                          url: `/lowCode/data/${tn}/import`,
                          method: 'post',
                          data: formData,
                          headers: { 'Content-Type': 'multipart/form-data' }
                        });
                        if (res.code === 200) {
                          ElMessage.success('导入成功');
                          importDialogVisible.value = false;
                          getList();
                        } else {
                          ElMessage.error(res.msg || '导入失败');
                        }
                      } catch (e) {
                        ElMessage.error('导入失败');
                      } finally {
                        importLoading.value = false;
                      }
                    };
                    """);
        }
    }

    private void appendAdvancedSearchBindings(StringBuilder block, String script, String template, String qp) {
        if (!template.contains("advancedParams")
                && !template.contains("advancedQueryParams")
                && !templateReferencesName(template, "advancedDrawerVisible")
                && !referencesTemplateHandler(template, "handleAdvancedQuery")
                && !referencesTemplateHandler(template, "handleAdvancedSearch")
                && !referencesTemplateHandler(template, "handleAdvancedReset")) {
            return;
        }
        appendRefIfTemplateUses(block, script, template, "showAdvancedQuery", "false");
        if (templateReferencesName(template, "advancedDrawerVisible")
                && !hasScriptBinding(script, "advancedDrawerVisible")) {
            if (hasScriptBinding(script, "showAdvancedQuery")) {
                block.append("const advancedDrawerVisible = showAdvancedQuery;\n");
            } else {
                appendRefIfTemplateUses(block, script, template, "advancedDrawerVisible", "false");
            }
        }
        boolean usesAdvancedQueryParams = templateReferencesName(template, "advancedQueryParams");
        if (!hasScriptBinding(script, "advancedParams") && !hasScriptBinding(script, "advancedQueryParams")) {
            Set<String> fields = usesAdvancedQueryParams
                    ? extractAdvancedQueryParamFields(template)
                    : extractAdvancedParamFields(template);
            String varName = usesAdvancedQueryParams ? "advancedQueryParams" : "advancedParams";
            StringBuilder body = new StringBuilder();
            for (String field : fields) {
                body.append("  ").append(field).append(": undefined,\n");
            }
            block.append("const ").append(varName).append(" = reactive({\n").append(body).append("});\n");
        }
        if (usesAdvancedQueryParams && hasScriptBinding(script, "advancedParams")
                && !hasScriptBinding(script, "advancedQueryParams")) {
            block.append("const advancedQueryParams = advancedParams;\n");
        } else if (templateReferencesName(template, "advancedParams") && hasScriptBinding(script, "advancedQueryParams")
                && !hasScriptBinding(script, "advancedParams")) {
            block.append("const advancedParams = advancedQueryParams;\n");
        }
        if (!hasScriptBinding(script, "applyAdvancedSearch")) {
            String advancedVar = usesAdvancedQueryParams || templateReferencesName(template, "advancedQueryParams")
                    ? "advancedQueryParams" : "advancedParams";
            block.append("const applyAdvancedSearch = () => {\n")
                    .append("  Object.keys(").append(advancedVar).append(").forEach((key) => { ")
                    .append(qp).append("[key] = ").append(advancedVar).append("[key] || undefined; });\n")
                    .append("};\n");
        }
        String advancedClose = hasScriptBinding(script, "advancedDrawerVisible")
                || templateReferencesName(template, "advancedDrawerVisible")
                ? "advancedDrawerVisible.value = false;\n"
                : "showAdvancedQuery.value = false;\n";
        if ((referencesTemplateHandler(template, "handleAdvancedQuery")
                || referencesTemplateHandler(template, "handleAdvancedSearch"))
                && !hasScriptBinding(script, "handleAdvancedQuery")
                && !hasScriptBinding(script, "handleAdvancedSearch")) {
            block.append("const handleAdvancedQuery = () => {\n")
                    .append("  applyAdvancedSearch();\n")
                    .append("  ").append(advancedClose)
                    .append("  ").append(qp).append(".pageNum = 1;\n")
                    .append("  getList();\n")
                    .append("};\n");
        }
        if (referencesTemplateHandler(template, "handleAdvancedSearch")
                && !hasScriptBinding(script, "handleAdvancedSearch")
                && hasScriptBinding(script, "handleAdvancedQuery")) {
            block.append("const handleAdvancedSearch = () => handleAdvancedQuery();\n");
        }
        if (referencesTemplateHandler(template, "handleAdvancedReset")
                && !hasScriptBinding(script, "handleAdvancedReset")) {
            String advancedVar = usesAdvancedQueryParams || templateReferencesName(template, "advancedQueryParams")
                    ? "advancedQueryParams" : "advancedParams";
            block.append("const handleAdvancedReset = () => {\n")
                    .append("  Object.keys(").append(advancedVar).append(").forEach((key) => { ")
                    .append(advancedVar).append("[key] = undefined; });\n")
                    .append("};\n");
        }
    }

    private void appendFormBindings(StringBuilder block, String script, String template) {
        if (templateReferencesName(template, "formData") && !hasScriptBinding(script, "formData")) {
            if (hasScriptBinding(script, "form")) {
                block.append("const formData = form;\n");
            } else {
                Set<String> fields = extractFormFieldsFromModel(template, "formData");
                StringBuilder body = new StringBuilder("  id: ''");
                for (String field : fields) {
                    if ("id".equals(field)) {
                        continue;
                    }
                    body.append(",\n  ").append(field).append(": ''");
                }
                block.append("const formData = reactive({\n").append(body).append("\n});\n");
            }
        }
        if (!templateReferencesName(template, "form") || hasScriptBinding(script, "form")) {
            return;
        }
        Set<String> fields = extractFormFieldsFromModel(template, "form");
        StringBuilder body = new StringBuilder("  id: ''");
        for (String field : fields) {
            if ("id".equals(field)) {
                continue;
            }
            body.append(",\n  ").append(field).append(": ''");
        }
        block.append("const form = reactive({\n").append(body).append("\n});\n");
        if (templateReferencesName(template, "formRef") && !hasScriptBinding(script, "formRef")) {
            block.append("const formRef = ref(null);\n");
        }
        if (templateReferencesName(template, "rules") && !hasScriptBinding(script, "rules")) {
            block.append("const rules = reactive({});\n");
        }
    }

    private void appendBatchBindings(StringBuilder block, String script, String template) {
        if (!template.contains("batchForm") && !referencesTemplateHandler(template, "handleBatchConfirm")) {
            return;
        }
        if (!hasScriptBinding(script, "batchForm")) {
            block.append("const batchForm = reactive({ field: '', scope: 'selected', value: '' });\n");
        }
        if (referencesTemplateHandler(template, "handleBatchConfirm")
                && !hasScriptBinding(script, "handleBatchConfirm")) {
            block.append("""
                    const handleBatchConfirm = async () => {
                      if (!batchForm.field || batchForm.value === '' || batchForm.value === undefined) {
                        ElMessage.warning('请选择字段并填写目标值');
                        return;
                      }
                      batchSubmitting.value = true;
                      try {
                        const tn = typeof tableName !== 'undefined' ? (tableName.value || tableName) : '';
                        const payload = { field: batchForm.field, value: batchForm.value, scope: batchForm.scope };
                        if (batchForm.scope === 'selected') {
                          payload.ids = (selectedRows.value || []).map(r => r.id).filter(Boolean);
                        }
                        const res = await request.put(`/lowCode/data/${tn}/batch`, payload);
                        if (res.code === 200) {
                          ElMessage.success('批量修改成功');
                          showBatchDialog.value = false;
                          getList();
                        } else {
                          ElMessage.error(res.msg || '批量修改失败');
                        }
                      } catch (e) {
                        ElMessage.error('批量修改失败');
                      } finally {
                        batchSubmitting.value = false;
                      }
                    };
                    """);
        }
    }

    private void appendFlowListBindings(StringBuilder block, String script, String template) {
        if (referencesTemplateHandler(template, "handleBatchSubmitReview")
                && !hasScriptBinding(script, "handleBatchSubmitReview")) {
            block.append("""
                    const handleBatchSubmitReview = () => { ElMessage.info('批量提审待配置 modelId'); };
                    """);
        }
        if (referencesTemplateHandler(template, "handleBatchAudit")
                && !hasScriptBinding(script, "handleBatchAudit")) {
            block.append("""
                    const handleBatchAudit = () => { ElMessage.info('批量审核待配置 modelId'); };
                    """);
        }
        if (referencesTemplateHandler(template, "handleAudit") && !hasScriptBinding(script, "handleAudit")) {
            block.append("const handleAudit = (row) => openDialog('audit', row);\n");
        }
    }

    private static final Set<String> SUB_TABLE_SUFFIX_BLOCKLIST = Set.of(
            "dataList", "getList", "selectedRows", "queryParams", "loading", "total", "tableData");

    private void appendSubTableBindings(StringBuilder block, String script, String template) {
        Set<String> subTableNames = new LinkedHashSet<>();
        Set<String> subTableBlocklist = Set.of(
                "Tab", "Query", "Reset", "Search", "Advanced", "Form", "Dialog", "Category", "Tree", "Upload",
                "Data", "Get", "Selected", "Loading", "Total");
        
        Pattern handlerPattern = Pattern.compile("handle(Add|Edit|Delete|View)([A-Z][a-zA-Z0-9]*)");
        Matcher handlerMatcher = handlerPattern.matcher(template);
        while (handlerMatcher.find()) {
            String subTable = handlerMatcher.group(2);
            if (!subTableBlocklist.contains(subTable)) {
                subTableNames.add(subTable);
            }
        }
        
        Pattern varPattern = Pattern.compile(
                "\\b([a-zA-Z0-9_]+)(DialogVisible|DialogTitle|FormVisible|FormId|FormMode|FormPath|List|Rows)\\b");
        Matcher varMatcher = varPattern.matcher(template);
        while (varMatcher.find()) {
            String prefix = varMatcher.group(1);
            String suffix = varMatcher.group(2);
            String combined = prefix + suffix;
            if (SUB_TABLE_SUFFIX_BLOCKLIST.contains(combined)) {
                continue;
            }
            if (!prefix.isEmpty() && Character.isLowerCase(prefix.charAt(0))) {
                String subTable = Character.toUpperCase(prefix.charAt(0)) + prefix.substring(1);
                if (!subTableBlocklist.contains(subTable)) {
                    subTableNames.add(subTable);
                }
            }
        }
        
        Matcher lcPrefixMatcher = Pattern.compile("data-lc-var-prefix=\"([a-zA-Z0-9_]+)\"").matcher(template);
        while (lcPrefixMatcher.find()) {
            String vp = lcPrefixMatcher.group(1);
            if (StringUtils.isNotEmpty(vp)) {
                subTableNames.add(Character.toUpperCase(vp.charAt(0)) + vp.substring(1));
            }
        }

        if (subTableNames.isEmpty()) {
            if ((template.contains("Detail") || template.contains("detail"))
                    && !template.contains("getDetail") && !template.contains("@click=\"handleView")) {
                subTableNames.add("Detail");
            }
        }
        
        for (String sub : subTableNames) {
            String lowerSub = Character.toLowerCase(sub.charAt(0)) + sub.substring(1);
            
            appendRefIfTemplateUses(block, script, template, lowerSub + "List", "[]");
            appendRefIfTemplateUses(block, script, template, "selected" + sub + "Rows", "[]");
            appendRefIfTemplateUses(block, script, template, lowerSub + "DialogVisible", "false");
            appendRefIfTemplateUses(block, script, template, lowerSub + "DialogTitle", "''");
            appendRefIfTemplateUses(block, script, template, lowerSub + "FormVisible", "false");
            appendRefIfTemplateUses(block, script, template, lowerSub + "FormId", "''");
            appendRefIfTemplateUses(block, script, template, lowerSub + "FormMode", "'add'");
            
            if (templateReferencesName(template, lowerSub + "FormPath") && !hasScriptBinding(script, lowerSub + "FormPath")) {
                block.append("const ").append(lowerSub).append("FormPath = '{template_detail_page}/").append(LowcodeVueTextUtil.toKebabCase(lowerSub)).append("-form';\n");
            }
            
            String handleAdd = "handleAdd" + sub;
            if (referencesTemplateHandler(template, handleAdd) && !hasScriptBinding(script, handleAdd)) {
                block.append("const ").append(handleAdd).append(" = () => {\n")
                     .append("  ").append(lowerSub).append("FormId.value = '';\n")
                     .append("  ").append(lowerSub).append("FormMode.value = 'add';\n")
                     .append("  ").append(lowerSub).append("DialogTitle.value = '添加").append(sub).append("';\n")
                     .append("  ").append(lowerSub).append("DialogVisible.value = true;\n")
                     .append("};\n");
            }
            
            String handleEdit = "handleEdit" + sub;
            if (referencesTemplateHandler(template, handleEdit) && !hasScriptBinding(script, handleEdit)) {
                block.append("const ").append(handleEdit).append(" = () => {\n")
                     .append("  if (").append("selected").append(sub).append("Rows.value.length !== 1) {\n")
                     .append("    ElMessage.warning('请选择一条记录进行修改');\n")
                     .append("    return;\n")
                     .append("  }\n")
                     .append("  ").append(lowerSub).append("FormId.value = ").append("selected").append(sub).append("Rows.value[0].id;\n")
                     .append("  ").append(lowerSub).append("FormMode.value = 'edit';\n")
                     .append("  ").append(lowerSub).append("DialogTitle.value = '修改").append(sub).append("';\n")
                     .append("  ").append(lowerSub).append("DialogVisible.value = true;\n")
                     .append("};\n");
            }
            
            String handleDelete = "handleDelete" + sub;
            if (referencesTemplateHandler(template, handleDelete) && !hasScriptBinding(script, handleDelete)) {
                block.append("const ").append(handleDelete).append(" = () => {\n")
                     .append("  if (").append("selected").append(sub).append("Rows.value.length === 0) {\n")
                     .append("    ElMessage.warning('请至少选择一条记录');\n")
                     .append("    return;\n")
                     .append("  }\n")
                     .append("  ElMessageBox.confirm('确定要删除选中的记录吗？', '提示', {\n")
                     .append("    type: 'warning'\n")
                     .append("  }).then(async () => {\n")
                     .append("    try {\n")
                     .append("      const ids = ").append("selected").append(sub).append("Rows.value.map(row => row.id);\n")
                     .append("      await request.delete('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase(\"").append(sub).append("\"), { data: { ids } });\n")
                     .append("      ElMessage.success('删除成功');\n")
                     .append("      if (typeof load").append(sub).append("List === 'function') load").append(sub).append("List();\n")
                     .append("    } catch (error) {\n")
                     .append("      ElMessage.error('删除失败');\n")
                     .append("    }\n")
                     .append("  }).catch(() => {});\n")
                     .append("};\n");
            }
            
            String handleView = "handleView" + sub;
            if (referencesTemplateHandler(template, handleView) && !hasScriptBinding(script, handleView)) {
                block.append("const ").append(handleView).append(" = () => {\n")
                     .append("  if (").append("selected").append(sub).append("Rows.value.length !== 1) {\n")
                     .append("    ElMessage.warning('请选择一条记录查看');\n")
                     .append("    return;\n")
                     .append("  }\n")
                     .append("  ").append(lowerSub).append("FormId.value = ").append("selected").append(sub).append("Rows.value[0].id;\n")
                     .append("  ").append(lowerSub).append("FormMode.value = 'view';\n")
                     .append("  ").append(lowerSub).append("DialogTitle.value = '查看").append(sub).append("';\n")
                     .append("  ").append(lowerSub).append("DialogVisible.value = true;\n")
                     .append("};\n");
            }
            
            String handleSuccess = "handle" + sub + "FormSuccess";
            if (referencesTemplateHandler(template, handleSuccess) && !hasScriptBinding(script, handleSuccess)) {
                block.append("const ").append(handleSuccess).append(" = () => {\n")
                     .append("  ").append(lowerSub).append("DialogVisible.value = false;\n")
                     .append("  if (typeof load").append(sub).append("List === 'function') load").append(sub).append("List();\n")
                     .append("  ElMessage.success('操作成功');\n")
                     .append("};\n");
            }
            
            String handleClose = "handle" + sub + "DialogClose";
            if (referencesTemplateHandler(template, handleClose) && !hasScriptBinding(script, handleClose)) {
                block.append("const ").append(handleClose).append(" = () => {\n")
                     .append("  ").append(lowerSub).append("FormId.value = '';\n")
                     .append("};\n");
            }

            String loadList = "load" + sub + "List";
            if (!hasScriptBinding(script, loadList)) {
                if (referencesTemplateHandler(template, loadList) || template.contains(lowerSub + "List")) {
                    block.append("const ").append(loadList).append(" = async () => {\n")
                         .append("  try {\n")
                         .append("    const res = await request.get('/lowCode/data/lc_' + LowcodeVueTextUtil.toSnakeCase(\"").append(sub).append("\") + '/list', {\n")
                         .append("      params: { pageNum: 1, pageSize: 10 }\n")
                         .append("    });\n")
                         .append("    if (res.rows) {\n")
                         .append("      ").append(lowerSub).append("List.value = res.rows;\n")
                         .append("    }\n")
                         .append("  } catch (error) {\n")
                         .append("    console.error('加载").append(sub).append("列表失败:', error);\n")
                         .append("  }\n")
                         .append("};\n");
                }
            }
        }
    }


    /**
     * 表单/详情页内嵌默认列表（SFC_DEFAULT_LIST）引用 queryParams、handleView 等主表 CRUD 时的 Script 兜底。
     */
    private void appendEmbeddedListCrudBindings(StringBuilder block, String script, String template) {
        if (StringUtils.isEmpty(template)) {
            return;
        }
        String combined = script + block;
        if (shouldInjectQueryParams(combined, template)) {
            Set<String> fields = extractQueryParamFieldsFromTemplate(template);
            StringBuilder body = new StringBuilder("  pageNum: 1,\n  pageSize: 10");
            for (String field : fields) {
                if (!"pageNum".equals(field) && !"pageSize".equals(field)) {
                    body.append(",\n  ").append(field).append(": ''");
                }
            }
            block.append("const queryParams = reactive({\n").append(body).append("\n});\n");
            combined = script + block;
        }
        appendRefIfTemplateUses(block, combined, template, "loading", "false");
        appendRefIfTemplateUses(block, combined, template, "dataList", "[]");
        appendRefIfTemplateUses(block, combined, template, "total", "0");
        combined = script + block;

        if (referencesTemplateHandler(template, "handleView") && !hasScriptBinding(combined, "handleView")) {
            if (hasScriptBinding(combined, "openDialog")) {
                block.append("const handleView = (row) => openDialog('view', row);\n");
            } else {
                block.append("const handleView = (row) => { ElMessage.info('查看'); };\n");
            }
            combined = script + block;
        }
        if ((referencesTemplateHandler(template, "handleUpdate") || referencesTemplateHandler(template, "handleEdit"))
                && !hasScriptBinding(combined, "handleUpdate")) {
            if (hasScriptBinding(combined, "openDialog")) {
                block.append("const handleUpdate = (row) => openDialog('update', row);\n");
                if (referencesTemplateHandler(template, "handleEdit") && !hasScriptBinding(combined, "handleEdit")) {
                    block.append("const handleEdit = (row) => openDialog('update', row);\n");
                }
            } else {
                block.append("const handleUpdate = (row) => { ElMessage.info('修改'); };\n");
            }
            combined = script + block;
        }
        if (referencesTemplateHandler(template, "handleDelete") && !hasScriptBinding(combined, "handleDelete")) {
            if (hasScriptBinding(combined, "getList")) {
                block.append("""
                        const handleDelete = async (row) => {
                          const id = row?.id;
                          if (!id) return;
                          await ElMessageBox.confirm('确认删除该记录？', '提示', { type: 'warning' });
                          const tn = typeof tableName !== 'undefined' ? (tableName.value || tableName) : '';
                          const res = await request.delete(`/lowCode/data/${tn}/${id}`);
                          if (res.code === 200) { ElMessage.success('删除成功'); getList(); }
                        };
                        """);
            } else if (hasScriptBinding(combined, "getDetail")) {
                block.append("""
                        const handleDelete = async (row) => {
                          const id = row?.id;
                          if (!id) return;
                          await ElMessageBox.confirm('确认删除该记录？', '提示', { type: 'warning' });
                          ElMessage.success('删除成功');
                          getDetail();
                        };
                        """);
            } else {
                block.append("const handleDelete = async (row) => { ElMessage.info('删除'); };\n");
            }
            combined = script + block;
        }
        appendRefIfTemplateUses(block, combined, template, "selectedRows", "[]");
        combined = script + block;
        if (referencesTemplateHandler(template, "handleSelectionChange")
                && !hasScriptBinding(combined, "handleSelectionChange")) {
            block.append("const handleSelectionChange = (selection) => { selectedRows.value = selection; };\n");
            combined = script + block;
        }
        if (referencesTemplateHandler(template, "getList") && !hasScriptBinding(combined, "getList")) {
            String qp = hasToRefsQueryParamsBinding(combined) ? "queryParams.value" : "queryParams";
            block.append("""
                    const getList = async () => {
                      loading.value = true;
                      try {
                        const tn = typeof tableName !== 'undefined' ? (tableName.value || tableName) : '';
                        const res = await request.get(`/lowCode/data/${tn}/list`, { params: %s });
                        if (res.code === 200) {
                          dataList.value = res.rows || (res.data && (res.data.records || res.data.list || res.data)) || [];
                          total.value = res.total || (res.data && res.data.total) || 0;
                        }
                      } finally {
                        loading.value = false;
                      }
                    };
                    """.formatted(qp));
            combined = script + block;
        }
        if (referencesTemplateHandler(template, "handleQuery") && !hasScriptBinding(combined, "handleQuery")
                && hasScriptBinding(combined, "getList")) {
            String qp = hasToRefsQueryParamsBinding(combined) ? "queryParams.value" : "queryParams";
            block.append("const handleQuery = () => { ").append(qp).append(".pageNum = 1; getList(); };\n");
        }
    }

    private Set<String> extractQueryParamFieldsFromTemplate(String template) {
        Set<String> fields = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("queryParams\\.([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (matcher.find()) {
            fields.add(matcher.group(1));
        }
        return fields;
    }

    /**
     * 兜底：Template 中任意 @event / v-model 绑定若仍未在 Script 声明，注入最小可用实现（避免校验层报 ReferenceError）。
     */
    private void appendUnresolvedTemplateHandlers(StringBuilder block, String script, String template) {
        if (StringUtils.isEmpty(template)) {
            return;
        }
        String combinedScript = script + block;
        Set<String> handlers = new LinkedHashSet<>();
        Matcher atMatcher = Pattern.compile("@[a-zA-Z][a-zA-Z0-9-]*=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (atMatcher.find()) {
            handlers.add(atMatcher.group(1));
        }
        Matcher atSingleMatcher = Pattern.compile("@[a-zA-Z][a-zA-Z0-9-]*='([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (atSingleMatcher.find()) {
            handlers.add(atSingleMatcher.group(1));
        }
        Matcher vmodelMatcher = Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)\"").matcher(template);
        while (vmodelMatcher.find()) {
            handlers.add(vmodelMatcher.group(1));
        }
        Matcher vmodelSingleMatcher = Pattern.compile("v-model='([a-zA-Z_][a-zA-Z0-9_]*)'").matcher(template);
        while (vmodelSingleMatcher.find()) {
            handlers.add(vmodelSingleMatcher.group(1));
        }
        for (String handler : handlers) {
            if (isIgnorableTemplateHandler(handler) || hasScriptBinding(combinedScript, handler)) {
                continue;
            }
            String stub = buildTemplateHandlerStub(handler, combinedScript);
            block.append(stub);
            combinedScript = combinedScript + stub;
            log.info("已按 Template 补全未识别绑定: {}", handler);
        }
    }

    private boolean isIgnorableTemplateHandler(String name) {
        if (name == null || name.length() <= 1) {
            return true;
        }
        return Set.of("true", "false", "null", "undefined", "scope", "row", "index", "item", "opt", "file", "data",
                "mode", "type", "command", "Plus", "Edit", "Delete", "Search", "Refresh", "Download", "Upload",
                "ArrowDown", "ArrowUp", "ArrowLeft", "ArrowRight", "View", "CopyDocument", "Operation",
                "Promotion", "Checked", "UploadFilled").contains(name);
    }

    private String buildTemplateHandlerStub(String handler, String script) {
        if (handler.endsWith("FormVisible") || handler.endsWith("DialogVisible")) {
            return "const " + handler + " = ref(false);\n";
        }
        if ("handleView".equals(handler) && hasScriptBinding(script, "openDialog")) {
            return "const handleView = (row) => openDialog('view', row);\n";
        }
        if (("handleUpdate".equals(handler) || "handleEdit".equals(handler))
                && hasScriptBinding(script, "openDialog")) {
            return "const " + handler + " = (row) => openDialog('update', row);\n";
        }
        if (handler.endsWith("FormSuccess") || "handleFormSuccess".equals(handler)) {
            if (hasScriptBinding(script, "getDetail")) {
                return "const " + handler + " = () => { ElMessage.success('操作成功'); getDetail(); };\n";
            }
            if (hasScriptBinding(script, "getList")) {
                return "const " + handler + " = () => { ElMessage.success('操作成功'); getList(); };\n";
            }
            return "const " + handler + " = () => { ElMessage.success('操作成功'); };\n";
        }
        if (handler.endsWith("DialogClose") || "handleDialogClose".equals(handler)) {
            if (hasScriptBinding(script, "getDetail")) {
                return "const " + handler + " = () => { getDetail(); };\n";
            }
            if (hasScriptBinding(script, "getList")) {
                return "const " + handler + " = () => { getList(); };\n";
            }
        }
        return "const " + handler + " = () => {};\n";
    }

    private void appendRefIfTemplateUses(StringBuilder block, String script, String template, String name,
            String defaultExpr) {
        if (!templateReferencesName(template, name) || hasScriptBinding(script, name)) {
            return;
        }
        block.append("const ").append(name).append(" = ref(").append(defaultExpr).append(");\n");
    }

    private Set<String> extractAdvancedParamFields(String template) {
        Set<String> fields = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("advancedParams\\.([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (matcher.find()) {
            fields.add(matcher.group(1));
        }
        if (fields.isEmpty()) {
            fields.add("keyword");
        }
        return fields;
    }

    private Set<String> extractAdvancedQueryParamFields(String template) {
        Set<String> fields = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("(?:advancedQueryParams|queryParams|form)\\.([a-zA-Z_][a-zA-Z0-9_]*)")
                .matcher(template);
        while (matcher.find()) {
            fields.add(matcher.group(1));
        }
        if (fields.isEmpty()) {
            fields.add("keyword");
        }
        return fields;
    }

    private void appendMissingOptionsRefs(StringBuilder block, String script, String template) {
        Matcher matcher = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)Options\\b").matcher(template);
        Set<String> names = new LinkedHashSet<>();
        while (matcher.find()) {
            names.add(matcher.group(1) + "Options");
        }
        for (String name : names) {
            if (!hasScriptBinding(script, name) && !LowcodeVueTextUtil.hasRefDeclaration(script, name)) {
                block.append("const ").append(name).append(" = ref([]);\n");
            }
        }
    }

    private Set<String> extractFormFieldsFromModel(String template, String modelName) {
        Set<String> fields = new LinkedHashSet<>();
        Pattern fieldPattern = Pattern.compile(
                "v-model=\"" + Pattern.quote(modelName) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\""
                        + "|v-model='" + Pattern.quote(modelName) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)'"
                        + "|" + Pattern.quote(modelName) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = fieldPattern.matcher(template);
        while (matcher.find()) {
            String field = matcher.group(1) != null ? matcher.group(1)
                    : (matcher.group(2) != null ? matcher.group(2) : matcher.group(3));
            if (StringUtils.isNotEmpty(field)) {
                fields.add(field);
            }
        }
        Matcher propMatcher = Pattern.compile("prop=\"([a-zA-Z_][a-zA-Z0-9_]*)\"")
                .matcher(template);
        while (propMatcher.find() && fields.size() < 30) {
            fields.add(propMatcher.group(1));
        }
        return fields;
    }

    private Set<String> extractFormFields(String template) {
        return extractFormFieldsFromModel(template, "form");
    }

    private String extractTreeFilterField(String template) {
        Matcher treeData = Pattern.compile("<el-tree[^>]+:data=\"([a-zA-Z_][a-zA-Z0-9_]*)Options\"",
                Pattern.CASE_INSENSITIVE).matcher(template);
        if (treeData.find()) {
            return treeData.group(1);
        }
        Matcher assignMatcher = Pattern.compile("queryParams\\.([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*data\\.id")
                .matcher(template);
        if (assignMatcher.find()) {
            return assignMatcher.group(1);
        }
        return "category_id";
    }

    private boolean templateReferencesName(String template, String name) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(name)) {
            return false;
        }
        // 与 LowcodeVueScriptBindingValidator 对齐：:id="formId"、v-model:page="queryParams.pageNum" 等须识别
        if (Pattern.compile("(?<!\\.)\\b" + Pattern.quote(name) + "\\b(?!\\s*:)").matcher(template).find()) {
            return true;
        }
        return template.contains(":model=\"" + name + "\"")
                || template.contains(":model='" + name + "'")
                || template.contains("v-model=\"" + name + ".")
                || template.contains("v-model='" + name + ".")
                || template.contains("v-model=\"" + name + "\"")
                || template.contains("v-model='" + name + "'")
                || template.contains("v-show=\"" + name + "\"")
                || template.contains("v-show='" + name + "'")
                || template.contains("v-if=\"" + name + "\"")
                || template.contains("v-if='" + name + "'")
                || template.contains("ref=\"" + name + "\"")
                || template.contains("ref='" + name + "'");
    }

    private boolean referencesTemplateHandler(String template, String handler) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(handler)) {
            return false;
        }
        String quoted = Pattern.quote(handler);
        // 覆盖 @close/@success/@click 等全部 Vue 事件绑定（与 LowcodeVueScriptBindingValidator 对齐）
        if (Pattern.compile("@[a-zA-Z][a-zA-Z0-9-]*=[\"']" + quoted + "(?:\\(|[\"'])").matcher(template).find()) {
            return true;
        }
        return template.contains("v-model=\"" + handler + "\"")
                || template.contains("v-model='" + handler + "'");
    }

    /**
     * onMounted(() => { await ... }) 缺少 async 时 Vue SFC 编译失败，兜底补全。
     */
    private String fixOnMountedAwaitRequiresAsync(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("onMounted(") || !script.contains("await ")) {
            return script;
        }
        Pattern nonAsyncMounted = Pattern.compile("onMounted\\(\\)\\s*=>\\s*\\{");
        Matcher matcher = nonAsyncMounted.matcher(script);
        if (!matcher.find()) {
            return script;
        }
        matcher.reset();
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            int bodyStart = matcher.end();
            int bodyEnd = findMatchingBrace(script, bodyStart - 1);
            if (bodyEnd < 0) {
                matcher.appendReplacement(sb, matcher.group());
                continue;
            }
            String body = script.substring(bodyStart, bodyEnd);
            if (!body.contains("await ")) {
                matcher.appendReplacement(sb, matcher.group());
                continue;
            }
            matcher.appendReplacement(sb, "onMounted(async () => {");
            changed = true;
        }
        matcher.appendTail(sb);
        if (changed) {
            log.info("已修正 onMounted：回调含 await 补充 async 关键字");
        }
        return changed ? sb.toString() : script;
    }

    private int findMatchingBrace(String script, int openBraceIndex) {
        if (openBraceIndex < 0 || openBraceIndex >= script.length() || script.charAt(openBraceIndex) != '{') {
            return -1;
        }
        int depth = 0;
        for (int i = openBraceIndex; i < script.length(); i++) {
            char ch = script.charAt(i);
            if (ch == '{') {
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private boolean hasScriptBinding(String script, String name) {
        if (Pattern.compile("(?:^|[\\n\\r])\\s*(?:const|let|var|function)\\s+" + Pattern.quote(name) + "\\b",
                Pattern.MULTILINE).matcher(script).find()) {
            return true;
        }
        if (Pattern.compile("(?:^|[\\n\\r])\\s*(?:const|let|var)\\s+" + Pattern.quote(name)
                + "\\s*=\\s*reactive\\s*\\(", Pattern.MULTILINE).matcher(script).find()) {
            return true;
        }
        if (Pattern.compile("(?:^|[\\n\\r])\\s*(?:const|let|var)\\s*\\{[^}]*\\b" + Pattern.quote(name)
                + "\\b[^}]*\\}\\s*=\\s*toRefs\\s*\\(", Pattern.MULTILINE).matcher(script).find()) {
            return true;
        }
        return Pattern.compile("(?:^|[\\n\\r])\\s*const\\s+" + Pattern.quote(name)
                + "\\s*=\\s*(?:async\\s*)?(?:\\([^)]*\\)\\s*)?=>", Pattern.MULTILINE).matcher(script).find();
    }

    private boolean shouldInjectQueryParams(String script, String template) {
        if (!templateReferencesName(template, "queryParams")) {
            return false;
        }
        if (hasScriptBinding(script, "queryParams")) {
            return false;
        }
        // 仅当已通过 toRefs 解构声明时跳过；仅有 queryParams.value 引用不算已声明
        if (hasToRefsQueryParamsBinding(script)) {
            return false;
        }
        return true;
    }

    private boolean hasToRefsQueryParamsBinding(String script) {
        if (StringUtils.isEmpty(script)) {
            return false;
        }
        return Pattern.compile(
                "(?:^|[\\n\\r])\\s*(?:const|let|var)\\s*\\{[^}]*\\bqueryParams\\b[^}]*\\}\\s*=\\s*toRefs\\s*\\(",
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
        Map<String, Integer> refFirstIndex = new LinkedHashMap<>();
        for (int i = 0; i < refNames.size(); i++) {
            refFirstIndex.putIfAbsent(refNames.get(i), i);
        }
        for (int i = 0; i < refNames.size(); i++) {
            String name = refNames.get(i);
            if (refCount.get(name) <= 1) {
                continue;
            }
            // *Options 保留平台块中的首次声明，移除后续 injectMissing 追加的空 ref
            if (name.endsWith("Options")) {
                if (refFirstIndex.get(name) == i) {
                    continue;
                }
            } else if (refLastIndex.get(name) == i) {
                continue;
            }
            int[] refRange = refMatches.get(i);
            removeRanges.add(refRange);
            // *Options 的 load 函数由分类树注入或平台 loadOptions 生成，去重 ref 时勿连带删除
            if (!name.endsWith("Options")) {
                String loadFn = "load" + LowcodeVueTextUtil.capitalize(name);
                int[] loaderRange = findConstAsyncFnRange(script, loadFn);
                if (loaderRange[0] >= 0 && loaderRange[0] >= refRange[0] && loaderRange[0] <= refRange[1] + 300) {
                    removeRanges.add(loaderRange);
                }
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

        script = deduplicateReactiveDeclarations(script);
        script = deduplicateComputedDeclarations(script);
        script = removeRedundantQueryParamsReactiveWhenToRefs(script);
        return LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
    }

    /**
     * pc-list.js 已用 toRefs 暴露 queryParams 时，移除误注入的 const queryParams = reactive(...)。
     */
    private String removeRedundantQueryParamsReactiveWhenToRefs(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("queryParams.value")) {
            return script;
        }
        if (!Pattern.compile("(?:^|[\\n\\r])\\s*(?:const|let|var)\\s*\\{[^}]*\\bqueryParams\\b[^}]*\\}\\s*=\\s*toRefs\\s*\\(",
                Pattern.MULTILINE).matcher(script).find()) {
            return script;
        }
        Pattern redundant = Pattern.compile(
                "(?:^|[\\n\\r])(\\s*)(?:const|let|var)\\s+queryParams\\s*=\\s*reactive\\s*\\(\\{",
                Pattern.MULTILINE);
        Matcher matcher = redundant.matcher(script);
        if (!matcher.find()) {
            return script;
        }
        int braceStart = matcher.end() - 1;
        int blockEnd = findMatchingBraceEnd(script, braceStart);
        if (blockEnd < 0) {
            return script;
        }
        int end = blockEnd + 1;
        if (end < script.length() && script.charAt(end) == ')') {
            end++;
        }
        if (end < script.length() && script.charAt(end) == ';') {
            end++;
        }
        log.info("移除与 toRefs(queryParams) 冲突的 reactive queryParams 声明");
        return script.substring(0, matcher.start()) + script.substring(end);
    }

    /**
     * 去除重复的 const reactive 声明（保留最后一次），兜底 CUSTOM 区与平台 CRUD 块重复声明 queryParams 等。
     */
    private String deduplicateReactiveDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Pattern constReactivePattern = Pattern.compile(
                "(?:^|\\n|\\r)(\\s*)(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*reactive\\s*\\(\\{",
                Pattern.MULTILINE);
        Matcher matcher = constReactivePattern.matcher(script);
        List<int[]> reactiveMatches = new ArrayList<>();
        List<String> reactiveNames = new ArrayList<>();
        while (matcher.find()) {
            int braceStart = matcher.end() - 1;
            int blockEnd = findMatchingBraceEnd(script, braceStart);
            if (blockEnd < 0) {
                continue;
            }
            int end = blockEnd + 1;
            if (end < script.length() && script.charAt(end) == ')') {
                end++;
            }
            if (end < script.length() && script.charAt(end) == ';') {
                end++;
            }
            reactiveMatches.add(new int[] { matcher.start(), end });
            reactiveNames.add(matcher.group(2));
        }
        Map<String, Integer> reactiveCount = new LinkedHashMap<>();
        Map<String, Integer> reactiveLastIndex = new LinkedHashMap<>();
        for (int i = 0; i < reactiveNames.size(); i++) {
            String name = reactiveNames.get(i);
            reactiveCount.merge(name, 1, Integer::sum);
            reactiveLastIndex.put(name, i);
        }
        List<int[]> removeRanges = new ArrayList<>();
        for (int i = 0; i < reactiveNames.size(); i++) {
            String name = reactiveNames.get(i);
            if (reactiveCount.get(name) <= 1 || reactiveLastIndex.get(name) == i) {
                continue;
            }
            removeRanges.add(reactiveMatches.get(i));
            log.info("移除重复 const reactive 声明: {}", name);
        }
        return removeRangesFromEnd(script, removeRanges);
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

    private boolean isRecordIdUsedButNotDeclared(String script, String template) {
        String combined = script + "\n" + StringUtils.defaultString(template);
        return templateReferencesWord(combined, "recordId") && !hasRecordIdBinding(script);
    }

    private boolean isFormModeUsedButNotDeclared(String script, String template) {
        String combined = script + "\n" + StringUtils.defaultString(template);
        return templateReferencesWord(combined, "formMode") && !hasFormModeDeclaration(script);
    }

    /**
     * recordId 已声明但为普通常量（非 computed/ref），后续 watch 注入后 recordId.value 会触发 ReferenceError。
     * 仅在有 getDetail/loadDetail 等详情逻辑时才需要升级。
     */
    private boolean isRecordIdPlainConst(String script) {
        if (!RECORD_ID_DECL.matcher(script).find()) {
            return false; // 根本没有声明，由 isRecordIdUsedButNotDeclared 处理
        }
        if (Pattern.compile("const\\s+recordId\\s*=\\s*(?:computed|ref)\\s*\\(").matcher(script).find()) {
            return false; // 已经是 computed/ref 风格
        }
        // 普通常量且脚本中有详情加载逻辑（会触发 watch 注入，进而使用 recordId.value）
        return script.contains("getDetail") || script.contains("loadDetail");
    }

    public String ensureUploadActionHelper(String script, String template) {
        return componentReplacer.ensureUploadActionHelper(script, template);
    }
}