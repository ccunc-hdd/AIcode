package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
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
 * Vue 代码静态校验辅助类
 * @author huidiandian
 */
@Component
public class LowcodeVueCodeValidator {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueCodeValidator.class);

    private static final Set<String> KNOWN_LIST_DATA_VARS = new HashSet<>(Arrays.asList(
            "dataList", "tableData", "itemList", "detailList", "selectableDetailList"));

    private static final Pattern EL_TABLE_OPEN = Pattern.compile("<el-table\\b([^>]*)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
    private static final Pattern TABLE_DATA_BINDING = Pattern.compile("(?::data|v-bind:data)=\"([^\"]+)\"");
    private static final Pattern SFC_FIELD_COMMENT = Pattern.compile(
            "<!--\\s*SFC_FIELD:\\s*[a-zA-Z0-9_]+\\s*-->", Pattern.CASE_INSENSITIVE);
    private static final Pattern SFC_LIST_COMMENT = Pattern.compile(
            "<!--\\s*SFC_DEFAULT_LIST\\s*-->", Pattern.CASE_INSENSITIVE);
    private static final Pattern GET_UPLOAD_ACTION_DEF = Pattern.compile(
            "^[ \\t]*const\\s+getUploadAction\\s*=\\s*(?:async\\s*)?\\([^)]*\\)\\s*=>",
            Pattern.MULTILINE);

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;
    @Autowired
    private LowcodePageContextHelper pageContextHelper;
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;
    @Autowired
    private LowcodeVueCrudScriptInjector crudScriptInjector;
    @Autowired
    private LowcodeVueScriptBindingValidator scriptBindingValidator;

    public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping, SysLcPageSource source, String originalVueSource) {
        long startedAt = System.currentTimeMillis();
        if (StringUtils.isEmpty(vueCode)) {
            return "Vue 源码为空";
        }
        log.debug("Vue 静态校验开始，源码长度 {} 字符", vueCode.length());
        if (!vueCode.contains("<template") || !vueCode.contains("<script")) {
            return "Vue 源码缺少 <template> 或 <script setup> 区块";
        }
        int scriptSetupCount = LowcodeVueTextUtil.countOccurrences(vueCode.toLowerCase(), "<script setup");
        if (scriptSetupCount > 1) {
            return "Vue 源码存在 " + scriptSetupCount + " 个 <script setup> 区块，只能有一个";
        }
        if (Pattern.compile("res\\.code\\s*===\\s*0\\b").matcher(vueCode).find()
                || Pattern.compile("res\\.code\\s*==\\s*0\\b").matcher(vueCode).find()) {
            return "接口成功码应使用 res.code === 200，检测到 res.code === 0";
        }
        if (Pattern.compile("\\sas\\s+(?:string|number|boolean|any|unknown|never|object)\\b").matcher(vueCode).find()) {
            return "Script 中检测到 TypeScript 类型断言（如 as string），<script setup> 必须使用纯 JavaScript";
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isNotEmpty(template)
                && (SFC_FIELD_COMMENT.matcher(template).find() || SFC_LIST_COMMENT.matcher(template).find())) {
            return "Template 中仍存在未替换的 SFC 占位符（SFC_FIELD / SFC_DEFAULT_LIST），"
                    + "请确认步骤 1.1b 布局 JSON 已生成且平台 sfc-generator 注入已执行";
        }

        boolean usesDataService = vueCode.contains("/api/lc/data-service/");
        if (usesDataService) {
            // 拦截 res.data 直接为数组时仍用 records/list 取值的写法
            if (Pattern.compile("\\(res\\.data\\.records\\s*\\|\\|\\s*res\\.data\\.list\\s*\\|\\|\\s*\\[\\]\\)")
                    .matcher(vueCode).find()
                    && !vueCode.contains("Array.isArray(res.data)")) {
                return "数据服务列表解析错误：res.data 可能直接为数组，禁止使用 (res.data.records || res.data.list || [])，"
                        + "应写 Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])";
            }
            if (Pattern.compile("(tableData|dataList)\\.value\\s*=\\s*res\\.data\\.records").matcher(vueCode).find()) {
                return "列表赋值错误：禁止 tableData.value = res.data.records，应兼容 res.data 直接为数组的形态";
            }
            // 表格列与数据服务字段匹配检测已降级为提示信息，由调用方单独处理，不阻断静态校验
        }

        if (vueCode.contains("router.push") && vueCode.contains("formPagePath")
                && !vueCode.contains("openFormDialog") && !vueCode.contains("openDialog")) {
            return "列表页跳转表单应使用 openDialog/openFormDialog 弹窗，检测到 router.push(formPagePath)";
        }
        String scriptBlock = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        String templateBlock = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        boolean templateUsesUploadAction = StringUtils.isNotEmpty(templateBlock)
                && (templateBlock.contains("getUploadAction(")
                        || templateBlock.contains("file-upload")
                        || templateBlock.contains("image-upload")
                        || templateBlock.contains("audio-upload")
                        || templateBlock.contains("video-upload")
                        || templateBlock.contains("<el-upload"));
        if (templateUsesUploadAction
                && !hasGetUploadActionDefinition(scriptBlock)) {
            return "模板使用了 getUploadAction，但 Script 中未定义 const getUploadAction = (tName) => ...";
        }
        if (StringUtils.isNotEmpty(templateBlock) && templateBlock.contains("<el-upload")
                && StringUtils.isNotEmpty(scriptBlock)
                && !scriptBlock.contains("uploadHeaders")
                && !scriptBlock.contains(":headers")) {
            return "模板使用了原生 el-upload，但 Script 中未定义 uploadHeaders（上传将 401 认证失败）";
        }
        if (Pattern.compile("<dynamic-renderer[^>]+\\bdata-id\\s*=",
                Pattern.CASE_INSENSITIVE).matcher(vueCode).find()) {
            return "dynamic-renderer 使用了 data-id，必须使用 :id=\"formId\" 以接收弹窗传入的主键";
        }
        String duplicateAdvancedError = detectDuplicateAdvancedParamsBinding(vueCode);
        if (StringUtils.isNotEmpty(duplicateAdvancedError)) {
            return duplicateAdvancedError;
        }
        String duplicateFormError = detectDuplicateFormFieldBinding(vueCode);
        if (StringUtils.isNotEmpty(duplicateFormError)) {
            return duplicateFormError;
        }
        String collapsedFormError = detectCollapsedFormReactive(scriptBlock);
        if (StringUtils.isNotEmpty(collapsedFormError)) {
            return collapsedFormError;
        }
        if (vueCode.contains("loadDeptTreeOptions()")
                && !Pattern.compile("(?:function\\s+loadDeptTreeOptions|const\\s+loadDeptTreeOptions\\s*=)")
                        .matcher(vueCode).find()) {
            return "onMounted 调用了 loadDeptTreeOptions() 但未定义该函数，应改用 getDeptTree() 并将结果赋给 deptTree";
        }
        String duplicateConstError = detectDuplicateConstDeclarations(scriptBlock);
        if (StringUtils.isNotEmpty(duplicateConstError)) {
            return duplicateConstError;
        }
        String orphanCatchError = detectOrphanCatchFragments(scriptBlock);
        if (orphanCatchError == null) {
            orphanCatchError = detectUnclosedLcSystemInfoFill(scriptBlock);
        }
        if (StringUtils.isNotEmpty(orphanCatchError)) {
            return orphanCatchError;
        }
        if (StringUtils.isNotEmpty(scriptBlock)) {
            String duplicateImportError = LowcodeVueTextUtil.detectDuplicateModuleImports(scriptBlock);
            if (StringUtils.isNotEmpty(duplicateImportError)) {
                return duplicateImportError;
            }
            String recordIdWatchError = LowcodeVueTextUtil.detectRecordIdWatchStructureIssues(scriptBlock);
            if (StringUtils.isNotEmpty(recordIdWatchError)) {
                return recordIdWatchError;
            }
        }
        if (pageContextHelper.isClassicListPage(source, originalVueSource)
                || isGeneratedClassicListPage(vueCode)) {
            String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
            if (StringUtils.isNotEmpty(script)) {
                boolean hasRecordIdWatch = script.contains("watch(recordId")
                        || script.contains("watch(() => recordId");
                boolean hasRecordIdDecl = script.contains("const recordId")
                        || script.contains("let recordId");
                if (hasRecordIdWatch && !hasRecordIdDecl) {
                    return "列表页误注入 watch(recordId)，但缺少 const recordId 声明，会导致运行时 ReferenceError";
                }
                if (hasRecordIdWatch && script.contains("getList")) {
                    return "列表页不应包含 watch(recordId)/getDetail，详情加载逻辑应在详情页 Script 中实现";
                }
            }
        } else if (pageContextHelper.isSplitMasterDetailPage(originalVueSource)
                || isGeneratedSplitMasterDetailPage(vueCode)) {
            if (!hasDetailLoaderDeclaration(scriptBlock)) {
                return "主从布局页缺少 getDetail() 或 loadDetail() 方法，选中左侧列表项后需加载右侧表单数据"
                        + "（平台 CRUD 注入失败，请检查页面 modelTableName 或步骤 1.1 mapping_json.tableName）";
            }
            if (!hasFunctionDeclaration(scriptBlock, "submitForm")) {
                return "主从布局页缺少 submitForm() 方法用于保存表单";
            }
        } else if (pageContextHelper.isStandaloneDetailPage(source, originalVueSource)) {
            if (!vueCode.contains("recordId")) {
                return "详情/表单页缺少 recordId（需兼容 dynamic-renderer 传入的 props.id 与路由 query.id）";
            }
            if (!hasDetailLoaderDeclaration(scriptBlock)) {
                return "详情/表单页缺少 getDetail() 或 loadDetail() 方法用于加载初始化数据"
                        + "（平台 CRUD 注入失败，请检查页面 modelTableName 或步骤 1.1 mapping_json.tableName）";
            }
            if (!vueCode.contains("defineProps") && !vueCode.contains("props.id")) {
                return "详情/表单页缺少 defineProps({ id, mode })，无法在弹窗模式下接收列表页传入的主键";
            }
            if (!vueCode.contains("watch(() => [recordId.value") && !vueCode.contains("watch(recordId")) {
                return "详情/表单页缺少 watch(recordId) 监听，弹窗复开时无法重新加载数据";
            }
            if (vueCode.contains("route.query.id") && !vueCode.contains("recordId.value")) {
                return "详情/表单页 getDetail 仍仅使用 route.query.id，未兼容 props.id（弹窗模式无效）";
            }
        } else {
            String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
            if (StringUtils.isNotEmpty(script)) {
                boolean hasRecordIdWatch = script.contains("watch(recordId")
                        || script.contains("watch(() => recordId");
                boolean hasRecordIdDecl = script.contains("const recordId")
                        || script.contains("let recordId");
                if (hasRecordIdWatch && !hasRecordIdDecl) {
                    return "列表页误注入 watch(recordId)，但缺少 const recordId 声明，会导致运行时 ReferenceError";
                }
            }
        }

        // Script/Template 绑定变量一致性校验
        String bindingError = detectTemplateBindingMismatch(vueCode);
        if (StringUtils.isNotEmpty(bindingError)) {
            return bindingError;
        }

        String undefinedBindingError = scriptBindingValidator.validate(vueCode);
        if (StringUtils.isNotEmpty(undefinedBindingError)) {
            return undefinedBindingError;
        }

        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isNotEmpty(script) && script.contains(LowcodeSfcScriptContract.PLATFORM_CRUD_START)) {
            List<String> contractIssues = crudScriptInjector.validateStandardContract(script, source, originalVueSource);
            if (!contractIssues.isEmpty()) {
                return "平台标准 CRUD 契约未满足: " + String.join("; ", contractIssues);
            }
        }

        log.debug("Vue 静态校验通过，耗时 {} ms", System.currentTimeMillis() - startedAt);
        return LowcodeAgentConstants.VUE_VALIDATE_SUCCESS;
    }

    private boolean hasDetailLoaderDeclaration(String script) {
        if (StringUtils.isEmpty(script)) {
            return false;
        }
        return hasFunctionDeclaration(script, "getDetail") || hasFunctionDeclaration(script, "loadDetail");
    }

    private boolean hasFunctionDeclaration(String script, String fnName) {
        return Pattern.compile("(?:const|function|async\\s+function)\\s+" + Pattern.quote(fnName) + "\\s*[=\\(]")
                .matcher(script).find();
    }

    /**
     * 生成代码具备经典列表页特征（getList + 弹窗表单，无同页内嵌录入表单）
     */
    private boolean isGeneratedClassicListPage(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return false;
        }
        boolean hasListLoader = Pattern.compile("\\bgetList\\b").matcher(vueCode).find();
        boolean hasDataEntryForm = vueCode.contains("const form = reactive")
                || vueCode.contains("submitForm");
        boolean usesFormDialog = vueCode.contains("dynamic-renderer") || vueCode.contains("formPagePath")
                || vueCode.contains("openDialog");
        return hasListLoader && !hasDataEntryForm && usesFormDialog;
    }

    /**
     * 生成代码具备主从布局特征：同页含 getList/getDetail + 内嵌 form，且无 dynamic-renderer 弹窗表单
     */
    private boolean isGeneratedSplitMasterDetailPage(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return false;
        }
        boolean hasInlineForm = vueCode.contains("const form = reactive") || vueCode.contains("submitForm");
        boolean hasListSide = vueCode.contains("<el-table") || vueCode.contains("<el-tree");
        boolean usesFormDialog = vueCode.contains("dynamic-renderer") || vueCode.contains("formPagePath");
        return hasInlineForm && hasListSide && !usesFormDialog;
    }

    /**
     * 检测 Template 中引用的变量/方法是否在 Script 中已声明。
     * 仅当超过阈值数量的未声明引用时才触发重试，避免误判（如平台注入变量）。
     */
    public String detectTemplateBindingMismatch(String vueCode) {
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(script)) {
            return null;
        }

        Set<String> scriptDeclared = collectScriptBindings(script);
        Set<String> platformGlobals = new LinkedHashSet<>();
        platformGlobals.add("proxy");
        platformGlobals.add("route");
        platformGlobals.add("router");
        platformGlobals.add("getRoutePath");
        platformGlobals.add("getDictLabel");
        platformGlobals.add("getLabel");
        platformGlobals.add("getUploadAction");
        platformGlobals.add("isReadOnly");
        platformGlobals.add("openDialog");
        platformGlobals.add("openFormDialog");
        platformGlobals.add("submitForm");
        platformGlobals.add("getDetail");
        platformGlobals.add("getList");
        platformGlobals.add("handleQuery");
        platformGlobals.add("resetQuery");
        platformGlobals.add("handleReset");
        platformGlobals.add("handleRowClick");
        platformGlobals.add("handleNodeClick");
        platformGlobals.add("handleTreeNodeClick");
        platformGlobals.add("handleFormSubmitSuccess");
        platformGlobals.add("handleTree");
        platformGlobals.add("activeTab");
        platformGlobals.add("handleBack");
        platformGlobals.add("handleSaveDraft");
        platformGlobals.add("queryParams");
        platformGlobals.add("advancedParams");
        platformGlobals.add("batchForm");
        if (scriptDeclared.contains("submitForm")) {
            platformGlobals.add("handleSubmit");
        }
        if (scriptDeclared.contains("handleQuery")) {
            platformGlobals.add("handleSearch");
        }
        if (scriptDeclared.contains("handleAdvancedQuery")) {
            platformGlobals.add("handleAdvancedSearch");
        }
        if (scriptDeclared.contains("handleNodeClick")) {
            platformGlobals.add("handleTreeNodeClick");
        } else if (scriptDeclared.contains("handleTreeNodeClick")) {
            platformGlobals.add("handleNodeClick");
        }
        if (scriptDeclared.contains("dialogVisible")) {
            platformGlobals.add("formOpen");
        }

        Set<String> templateRefs = new LinkedHashSet<>();
        Matcher vmodelMatcher = Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vmodelMatcher.find()) {
            templateRefs.add(vmodelMatcher.group(1));
        }
        Matcher atMatcher = Pattern.compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)(?:\\(|\")").matcher(template);
        while (atMatcher.find()) {
            templateRefs.add(atMatcher.group(1));
        }
        Matcher vifMatcher = Pattern.compile("v-(?:if|show|for)=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vifMatcher.find()) {
            templateRefs.add(vifMatcher.group(1));
        }

        List<String> missing = new ArrayList<>();
        for (String ref : templateRefs) {
            if (ref.length() <= 1) {
                continue;
            }
            if (platformGlobals.contains(ref)) {
                continue;
            }
            if (!scriptDeclared.contains(ref)) {
                missing.add(ref);
            }
        }

        if (missing.size() > 8) {
            return "Template 中引用了 " + missing.size() + " 个 Script 未声明的变量/方法（超过阈值 8 个）: "
                    + missing.subList(0, Math.min(5, missing.size())) + "...（共 " + missing.size() + " 个）。"
                    + "请确保 Script 中已声明所有 Template 绑定的变量与方法。";
        }
        return null;
    }

    private Set<String> collectScriptBindings(String script) {
        Set<String> scriptDeclared = new LinkedHashSet<>();
        Matcher constMatcher = Pattern.compile("^\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
                Pattern.MULTILINE).matcher(script);
        while (constMatcher.find()) {
            scriptDeclared.add(constMatcher.group(1));
        }
        Matcher fnMatcher = Pattern.compile("^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
                Pattern.MULTILINE).matcher(script);
        while (fnMatcher.find()) {
            scriptDeclared.add(fnMatcher.group(1));
        }
        return scriptDeclared;
    }

    private String detectCollapsedFormReactive(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("const form = reactive")) {
            return null;
        }
        String formBody = LowcodeVueTextUtil.extractFormReactiveInnerBody(script);
        if (StringUtils.isEmpty(formBody)) {
            return null;
        }
        Map<String, Integer> keyCounts = new LinkedHashMap<>();
        Matcher keyMatcher = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*)\\s*:").matcher(formBody);
        while (keyMatcher.find()) {
            keyCounts.merge(keyMatcher.group(1), 1, Integer::sum);
        }
        int totalKeys = keyCounts.values().stream().mapToInt(Integer::intValue).sum();
        if (keyCounts.size() <= 1 && totalKeys > 1) {
            String badKey = keyCounts.keySet().iterator().next();
            return "form reactive 初始化错误：所有字段均被映射为同一键 \"" + badKey
                    + "\"，getDetail 无法回显 title/category_id 等字段，请按模板 v-model 分别声明独立物理列名";
        }
        return null;
    }

    private String detectUnclosedLcSystemInfoFill(String script) {
        if (LowcodeVueTextUtil.hasUnclosedLcSystemInfoFillTry(script)) {
            return "__lcFillSystemDisplayFieldsForAdd 的 try 块未闭合，watch 落入函数体内，将导致 Vite Unexpected token";
        }
        return null;
    }

    private String detectOrphanCatchFragments(String script) {
        if (LowcodeVueTextUtil.containsOrphanedCatchFragment(script)) {
            return "Script 存在孤立的 } catch 代码块（函数剥离不完整），将导致 Vite 编译 Unexpected token";
        }
        return null;
    }

    private String detectDuplicateFormFieldBinding(String vueCode) {
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        Matcher matcher = Pattern.compile("v-model=\"form\\.([a-zA-Z_][a-zA-Z0-9_]*)\"").matcher(template);
        Map<String, Integer> counts = new LinkedHashMap<>();
        while (matcher.find()) {
            String field = matcher.group(1);
            counts.merge(field, 1, Integer::sum);
        }
        List<String> duplicates = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > 1) {
                duplicates.add("form." + entry.getKey() + "(" + entry.getValue() + "次)");
            }
        }
        if (duplicates.isEmpty()) {
            return null;
        }
        return "表单存在重复 v-model 绑定：" + String.join("、", duplicates)
                + "，多个控件绑定同一字段会导致页面卡死，请按 el-form-item 的 prop/label 分别绑定独立物理列名";
    }

    private String detectDuplicateAdvancedParamsBinding(String vueCode) {
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(template) || !template.contains("advancedParams.")) {
            return null;
        }
        Matcher matcher = Pattern.compile("v-model=\"advancedParams\\.([a-zA-Z_][a-zA-Z0-9_]*)\"")
                .matcher(template);
        Set<String> seen = new LinkedHashSet<>();
        while (matcher.find()) {
            String field = matcher.group(1);
            if (!seen.add(field)) {
                return "高级查询存在重复 v-model=\"advancedParams." + field
                        + "\"，多个控件绑定了同一物理列，会导致查询条件串绑";
            }
        }
        return null;
    }

    private String detectDuplicateConstDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Pattern constRefPattern = Pattern.compile(
                "(?:^|\\n|\\r)\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*ref\\s*\\(",
                Pattern.MULTILINE);
        Matcher matcher = constRefPattern.matcher(script);
        Set<String> seen = new LinkedHashSet<>();
        while (matcher.find()) {
            String name = matcher.group(1);
            if (!seen.add(name)) {
                return "Script 存在重复声明 const " + name + "，请删除多余声明";
            }
        }
        Pattern constAsyncFnPattern = Pattern.compile(
                "(?:^|\\n|\\r)\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*async\\s*\\(\\)\\s*=>",
                Pattern.MULTILINE);
        matcher = constAsyncFnPattern.matcher(script);
        seen.clear();
        while (matcher.find()) {
            String name = matcher.group(1);
            if (!seen.add(name)) {
                return "Script 存在重复声明 const " + name + "，请删除多余 async 函数";
            }
        }
        return null;
    }

    /**
     * 检测表格列 prop 与列表数据服务 SELECT 返回字段是否匹配（仅作提示，不阻断编译流程）
     */

    public String detectDataServiceFieldMismatchHint(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping) {
        Set<String> tableProps = extractListBoundTableProps(vueCode);
        if (tableProps.isEmpty()) {
            return null;
        }

        SysLcDataService listService = dataServiceHelper.findListDataService(services);
        if (listService == null || StringUtils.isEmpty(listService.getCustomSql())) {
            return null;
        }
        Set<String> serviceFields = fieldMappingHelper.extractSelectOutputFields(listService.getCustomSql());
        if (serviceFields.isEmpty()) {
            return null;
        }

        // 过滤掉 tableProps 中与 SQL FROM 子句表名/别名相同的误用值
        Set<String> sqlTableNames = fieldMappingHelper.extractFromClauseTableNames(listService.getCustomSql());
        List<String> tableNameProps = new ArrayList<>();
        Set<String> filteredProps = new LinkedHashSet<>();
        for (String prop : tableProps) {
            if (sqlTableNames.contains(prop.toLowerCase())) {
                tableNameProps.add(prop);
            } else {
                filteredProps.add(prop);
            }
        }
        if (!tableNameProps.isEmpty()) {
            return "表格列 prop 使用了表名而非字段名：" + String.join(", ", tableNameProps)
                    + "。请将 el-table-column 的 prop 属性改为数据服务返回的字段名，可用字段为：" + String.join(", ", serviceFields);
        }

        Map<String, String> propToServiceField = fieldMappingHelper.buildPropToServiceFieldMapping(fieldMapping, listService);
        boolean hasRowMapping = hasListRowMapping(vueCode);
        List<String> unmatched = new ArrayList<>();
        for (String prop : filteredProps) {
            if (serviceFields.contains(prop)) {
                continue;
            }
            String camelProp = LowcodeVueTextUtil.toCamelCase(prop);
            if (serviceFields.contains(camelProp)) {
                if (!hasRowMapping && !prop.equals(camelProp)) {
                    unmatched.add(prop + "(表格) vs " + camelProp + "(接口)");
                }
                continue;
            }
            String mappedServiceField = propToServiceField.get(prop);
            if (StringUtils.isEmpty(mappedServiceField)) {
                String physical = fieldMappingHelper.resolvePhysicalColumnName(prop, fieldMapping);
                mappedServiceField = propToServiceField.get(physical);
            }
            if (StringUtils.isNotEmpty(mappedServiceField)) {
                if (!hasRowMapping && !prop.equals(mappedServiceField) && !camelProp.equals(mappedServiceField)) {
                    unmatched.add(prop + "(表格) vs " + mappedServiceField + "(接口)");
                }
                continue;
            }
            if (!hasRowMapping) {
                unmatched.add(prop);
            }
        }
        if (!unmatched.isEmpty()) {
            return "表格列与数据服务返回字段可能不一致（建议检查 mapListRowFields 或 rows.map 转换）："
                    + String.join(", ", unmatched)
                    + "；接口字段为：" + String.join(", ", serviceFields);
        }
        return null;
    }

    /**
     * 提取需与列表数据服务对齐的表格列 prop（排除弹窗内 Mock/选择器表格）
     */
    public Set<String> extractListBoundTableProps(String vueCode) {
        Set<String> tableProps = new LinkedHashSet<>();
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(template)) {
            return tableProps;
        }
        Matcher tableMatcher = EL_TABLE_OPEN.matcher(template);
        while (tableMatcher.find()) {
            int tableStart = tableMatcher.start();
            String tableAttrs = tableMatcher.group(1);
            String dataBinding = extractTableDataBinding(tableAttrs);
            int tableEnd = findElTableEnd(template, tableMatcher.end());
            String tableBlock = template.substring(tableStart, tableEnd);
            if (!shouldValidateTable(vueCode, template, tableStart, dataBinding)) {
                continue;
            }
            Matcher propMatcher = TABLE_COLUMN_PROP.matcher(tableBlock);
            while (propMatcher.find()) {
                String prop = propMatcher.group(1);
                if (!"id".equals(prop) && !prop.endsWith("_action")) {
                    tableProps.add(prop);
                }
            }
        }
        return tableProps;
    }

    private boolean shouldValidateTable(String vueCode, String template, int tableStart, String dataBinding) {
        boolean inDialog = isInsideElDialog(template, tableStart);
        boolean hasLcTableMarker = hasLcTableMarkerInContext(template, tableStart);
        if (hasLcTableMarker) {
            return true;
        }
        if (inDialog) {
            return false;
        }
        return isApiBoundListVariable(vueCode, dataBinding);
    }

    private boolean isApiBoundListVariable(String vueCode, String dataBinding) {
        if (StringUtils.isEmpty(dataBinding)) {
            return false;
        }
        String varName = dataBinding.replace(".value", "").trim();
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script) || !script.contains("/api/lc/data-service/")) {
            return false;
        }
        if (!KNOWN_LIST_DATA_VARS.contains(varName) && !script.contains(varName + ".value")) {
            return false;
        }
        Pattern assignPattern = Pattern.compile(
                "\\b" + Pattern.quote(varName) + "\\.value\\s*=\\s*[^;]{0,400}(?:mapListRowFields|Array\\.isArray\\(\\s*res\\.data\\s*\\)|res\\.rows|/api/lc/data-service/)",
                Pattern.DOTALL);
        if (assignPattern.matcher(script).find()) {
            return true;
        }
        // 兼容多行：先解析 rows 再赋值 itemList.value = rows
        Pattern fnLoadPattern = Pattern.compile(
                "(?:async\\s+)?(?:function\\s+\\w+|const\\s+\\w+\\s*=\\s*async\\s*\\([^)]*\\)\\s*=>)\\s*\\{[\\s\\S]*?/api/lc/data-service/[\\s\\S]*?\\b"
                        + Pattern.quote(varName) + "\\.value\\s*=",
                Pattern.CASE_INSENSITIVE);
        return fnLoadPattern.matcher(script).find();
    }

    private boolean hasLcTableMarkerInContext(String template, int tableStart) {
        int contextStart = Math.max(0, tableStart - 800);
        String context = template.substring(contextStart, tableStart);
        return context.contains("data-lc-type=\"table\"");
    }

    private boolean isInsideElDialog(String template, int position) {
        String before = template.substring(0, position);
        int opens = LowcodeVueTextUtil.countOccurrences(before.toLowerCase(), "<el-dialog");
        int closes = LowcodeVueTextUtil.countOccurrences(before.toLowerCase(), "</el-dialog>");
        return opens > closes;
    }

    private String extractTableDataBinding(String tableAttrs) {
        if (StringUtils.isEmpty(tableAttrs)) {
            return "";
        }
        Matcher matcher = TABLE_DATA_BINDING.matcher(tableAttrs);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private int findElTableEnd(String template, int searchFrom) {
        Matcher closeMatcher = Pattern.compile("</el-table\\s*>", Pattern.CASE_INSENSITIVE).matcher(template);
        if (closeMatcher.find(searchFrom)) {
            return closeMatcher.end();
        }
        return template.length();
    }

    /**
     * 是否已编写列表行字段映射（静态校验与自动注入对齐）
     */

    private static boolean hasGetUploadActionDefinition(String script) {
        return StringUtils.isNotEmpty(script) && GET_UPLOAD_ACTION_DEF.matcher(script).find();
    }

    public boolean hasListRowMapping(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return false;
        }
        if (vueCode.contains("mapListRowFields")) {
            return true;
        }
        return Pattern.compile("(?:dataList|tableData|detailList|selectableDetailList)\\.value\\s*=\\s*[^;]*\\.map\\s*\\(")
                .matcher(vueCode).find()
                || Pattern.compile("\\b(?:const\\s+)?(?:rows|list)\\s*=\\s*[^;]*\\.map\\s*\\(").matcher(vueCode).find();
    }

}