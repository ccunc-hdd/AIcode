package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 按 pageType 注入平台标准 CRUD Script 块，替代 AI 生成样板方法。
 */
@Component
public class LowcodeVueCrudScriptInjector {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueCrudScriptInjector.class);

    private static final List<String> STRIP_METHOD_NAMES = Arrays.asList(
            "getList", "handleQuery", "resetQuery", "handleSelectionChange",
            "handleAdd", "handleUpdate", "handleView", "handleCopy", "handleDelete", "handleBatchDelete",
            "openDialog", "openFormDialog", "handleFormSuccess", "handleDialogClose", "getRoutePath",
            "getDetail", "loadDetail", "submitForm", "handleSubmit", "onSubmit",
            "handleRowClick", "handleNodeClick", "handleExport", "downloadTemplate",
            "handleReset", "handleSizeChange", "handleCurrentChange", "handleEdit",
            "getLabel", "getUploadAction", "getFormPath");

    private static final List<String> STRIP_VAR_NAMES = Arrays.asList(
            "dataList", "tableData", "total", "loading", "queryParams", "selectedRows", "selectedRow",
            "dialogVisible", "formDialogVisible", "formId", "formModeVal", "importUploadUrl", "formRef");

    private static final List<String> STRIP_COMPUTED_NAMES = Arrays.asList("isReadOnly");

    @Autowired
    private LowcodePageContextHelper pageContextHelper;
    @Autowired
    private LowcodeSfcScriptGenerator scriptGenerator;
    @Autowired
    private LowcodePageLayoutParser layoutParser;
    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    public String injectStandardCrud(String script, SysLcPageSource source, String originalSource,
            String formBindingsResult) {
        return injectStandardCrud(script, source, originalSource, formBindingsResult, null);
    }

    public String injectStandardCrud(String script, SysLcPageSource source, String originalSource,
            String formBindingsResult, String step11Result) {
        if (StringUtils.isEmpty(script) || source == null) {
            return script;
        }
        String pageType = pageContextHelper.resolvePageTypeCode(source, originalSource);
        String tableName = resolveTableName(source, originalSource, script, step11Result);
        if (StringUtils.isEmpty(tableName)) {
            log.warn("跳过平台 CRUD 注入：无法解析主表 tableName（请检查页面 modelTableName 或步骤 1.1 mapping_json）");
            return script;
        }
        List<SysLcModelColumn> columns = loadModelColumns(source, tableName);
        List<LowcodeListBlockBinding> subTables = parseSubTableBlocks(formBindingsResult);

        String platformBlock = scriptGenerator.buildPlatformCrudBlock(pageType, tableName, columns, subTables);
        if (StringUtils.isEmpty(platformBlock)) {
            return script;
        }

        String result = removeExistingPlatformBlock(script);
        result = stripStandardDefinitions(result, pageType);
        result = ensureTableNameRef(result, tableName);
        result = insertPlatformBlock(result, platformBlock);
        result = ensureRequiredImports(result, pageType);

        log.info("已注入平台标准 CRUD Script，pageType={}, tableName={}", pageType, tableName);
        return result;
    }

    /**
     * 校验前兜底：详情/主从页若仍缺 getDetail/loadDetail，再次尝试平台 CRUD 注入。
     */
    public String ensureDetailPageCrud(String script, SysLcPageSource source, String originalSource,
            String step11Result, String formBindingsResult) {
        if (StringUtils.isEmpty(script) || source == null) {
            return script;
        }
        String pageType = pageContextHelper.resolvePageTypeCode(source, originalSource);
        if (!"standalone_form".equals(pageType) && !"master_detail".equals(pageType)) {
            return script;
        }
        if (hasFunctionDeclaration(script, "getDetail") || hasFunctionDeclaration(script, "loadDetail")) {
            return script;
        }
        log.warn("详情/主从页缺少 getDetail/loadDetail，校验前补注平台 CRUD，pageType={}", pageType);
        return injectStandardCrud(script, source, originalSource, formBindingsResult, step11Result);
    }

    /**
     * 校验前兜底：表单页内嵌子表列表若仍缺 getXxxList / 平台子表块，按解析后布局 JSON 再注入一次。
     */
    public String ensureSubTableCrud(String script, SysLcPageSource source, String originalSource,
            String step11Result, String resolvedLayoutJson) {
        if (StringUtils.isEmpty(script) || source == null || StringUtils.isEmpty(resolvedLayoutJson)) {
            return script;
        }
        List<LowcodeListBlockBinding> subTables = parseSubTableBlocks(resolvedLayoutJson);
        if (subTables.isEmpty()) {
            return script;
        }
        boolean missingSubListLoader = false;
        for (LowcodeListBlockBinding block : subTables) {
            String prefix = StringUtils.isNotEmpty(block.getVarPrefix()) ? block.getVarPrefix() : "item";
            String cap = Character.toUpperCase(prefix.charAt(0)) + prefix.substring(1);
            String loader = "get" + cap + "List";
            if (!hasFunctionDeclaration(script, loader)) {
                missingSubListLoader = true;
                break;
            }
        }
        if (!missingSubListLoader) {
            return script;
        }
        log.warn("表单页内嵌子表缺少列表加载方法，按解析布局补注平台 CRUD（子表 {} 个）", subTables.size());
        return injectStandardCrud(script, source, originalSource, resolvedLayoutJson, step11Result);
    }

    private String resolveTableName(SysLcPageSource source, String originalSource, String script,
            String step11Result) {
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            return source.getModelTableName();
        }
        if (source != null && source.getModelId() != null && modelService != null) {
            SysLcModelTable table = modelService.getModelTableById(source.getModelId());
            if (table != null && StringUtils.isNotEmpty(table.getTableName())) {
                return table.getTableName();
            }
        }
        if (fieldMappingHelper != null && StringUtils.isNotEmpty(step11Result)) {
            String fromAnalysis = fieldMappingHelper.extractMainTableNameFromAnalysis(step11Result);
            if (StringUtils.isNotEmpty(fromAnalysis)) {
                return fromAnalysis;
            }
        }
        String fromOriginal = LowcodeVueTextUtil.extractPrimaryTableName(originalSource);
        if (StringUtils.isNotEmpty(fromOriginal)) {
            return fromOriginal;
        }
        Matcher tableRef = Pattern.compile("const\\s+tableName\\s*=\\s*ref\\(['\"]([^'\"]+)['\"]\\)")
                .matcher(script != null ? script : "");
        if (tableRef.find()) {
            String candidate = tableRef.group(1);
            if (StringUtils.isNotEmpty(candidate) && !"lc_xxx".equals(candidate)) {
                return candidate;
            }
        }
        return "";
    }

    /**
     * 从 AI CUSTOM 区剥离与平台/pc-list 标准块冲突的变量与方法（含 reactive 声明）。
     */
    public String stripPlatformOwnedDefinitions(String script, String pageType) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String resolved = StringUtils.isNotEmpty(pageType) ? pageType : "classic_list";
        return stripStandardDefinitionsOutsideCustom(script, resolved);
    }

    public List<String> validateStandardContract(String script, SysLcPageSource source, String originalSource) {
        List<String> warnings = new ArrayList<>();
        if (StringUtils.isEmpty(script)) {
            return warnings;
        }
        String pageType = pageContextHelper.resolvePageTypeCode(source, originalSource);
        for (String method : LowcodeSfcScriptContract.requiredMethodsForPageType(pageType)) {
            if (!hasFunctionDeclaration(script, method)) {
                warnings.add("缺少标准方法: " + method);
            }
        }
        for (String alias : LowcodeSfcScriptContract.NON_STANDARD_HANDLER_ALIASES) {
            if (hasFunctionDeclaration(script, alias) && script.contains(LowcodeSfcScriptContract.PLATFORM_CRUD_START)) {
                warnings.add("检测到非标准方法名（应使用平台契约）: " + alias);
            }
        }
        return warnings;
    }

    private List<SysLcModelColumn> loadModelColumns(SysLcPageSource source, String tableName) {
        if (source.getModelId() == null) {
            return List.of();
        }
        try {
            List<SysLcModelColumn> cols = modelService.selectModelColumnList(source.getModelId());
            return cols != null ? cols : List.of();
        } catch (Exception e) {
            log.warn("加载模型列失败: {}", e.getMessage());
            return List.of();
        }
    }

    private List<LowcodeListBlockBinding> parseSubTableBlocks(String formBindingsResult) {
        if (StringUtils.isEmpty(formBindingsResult)) {
            return List.of();
        }
        LowcodePageLayoutDescriptor layout = layoutParser.parse(formBindingsResult);
        return layout.getListBlocks().stream()
                .filter(b -> Boolean.TRUE.equals(b.getSubTable())
                        || StringUtils.isNotEmpty(b.getVarPrefix()))
                .toList();
    }

    private String removeExistingPlatformBlock(String script) {
        Pattern pattern = Pattern.compile(
                Pattern.quote(LowcodeSfcScriptContract.PLATFORM_CRUD_START) + "[\\s\\S]*?"
                        + Pattern.quote(LowcodeSfcScriptContract.PLATFORM_CRUD_END),
                Pattern.MULTILINE);
        return pattern.matcher(script).replaceAll("");
    }

    private String stripStandardDefinitions(String script, String pageType) {
        String customStart = LowcodeSfcScriptContract.CUSTOM_SCRIPT_START;
        String customEnd = LowcodeSfcScriptContract.CUSTOM_SCRIPT_END;
        int blockStart = script.indexOf(customStart);
        int blockEnd = script.indexOf(customEnd);
        if (blockStart >= 0 && blockEnd > blockStart) {
            String before = script.substring(0, blockStart);
            String customInner = script.substring(blockStart + customStart.length(), blockEnd);
            String after = script.substring(blockEnd + customEnd.length());
            String strippedInner = stripStandardDefinitionsOutsideCustom(customInner, pageType);
            return stripStandardDefinitionsOutsideCustom(before, pageType)
                    + customStart + strippedInner + customEnd
                    + stripStandardDefinitionsOutsideCustom(after, pageType);
        }
        return stripStandardDefinitionsOutsideCustom(script, pageType);
    }

    private String stripStandardDefinitionsOutsideCustom(String script, String pageType) {
        String result = script;
        for (String name : STRIP_VAR_NAMES) {
            if ("standalone_form".equals(pageType) && ("formId".equals(name) || "dialogVisible".equals(name))) {
                continue;
            }
            String prev;
            do {
                prev = result;
                result = stripConstRefDeclaration(result, name);
                result = stripAllReactiveBlocks(result, name);
            } while (!result.equals(prev));
        }
        for (String name : STRIP_METHOD_NAMES) {
            String prev;
            do {
                prev = result;
                result = stripFunctionDeclaration(result, name);
            } while (!result.equals(prev));
        }
        result = LowcodeVueTextUtil.repairOrphanedCatchFragments(result);
        for (String name : STRIP_COMPUTED_NAMES) {
            result = stripAllConstComputedDeclarations(result, name);
        }
        if ("standalone_form".equals(pageType) || "master_detail".equals(pageType)) {
            // AI 常生成 formMode = ref/computed(...)，与平台/详情注入冲突
            result = stripConstRefDeclaration(result, "formMode");
            result = stripAllConstComputedDeclarations(result, "formMode");
        }
        result = stripReactiveFormBlock(result);
        result = stripReactiveRulesBlock(result);
        // 注入前再次清除 formRef，确保仅由平台块声明一次
        String prev;
        do {
            prev = result;
            result = stripConstRefDeclaration(result, "formRef");
        } while (!result.equals(prev));
        return result;
    }

    private String stripAllConstComputedDeclarations(String script, String varName) {
        String result = script;
        while (true) {
            String next = stripConstComputedDeclaration(result, varName);
            if (next.equals(result)) {
                return result;
            }
            result = next;
        }
    }

    private String stripConstComputedDeclaration(String script, String varName) {
        Pattern p = Pattern.compile(
                "(?m)^\\s*const\\s+" + Pattern.quote(varName) + "\\s*=\\s*computed\\s*\\(");
        Matcher m = p.matcher(script);
        if (!m.find()) {
            return script;
        }
        int start = m.start();
        int openParen = m.end() - 1;
        int closeParen = findMatchingParenEnd(script, openParen);
        if (closeParen < 0) {
            return script;
        }
        int removeEnd = closeParen + 1;
        if (removeEnd < script.length() && script.charAt(removeEnd) == ';') {
            removeEnd++;
        }
        while (removeEnd < script.length() && (script.charAt(removeEnd) == '\n' || script.charAt(removeEnd) == '\r')) {
            removeEnd++;
        }
        return script.substring(0, start) + script.substring(removeEnd);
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

    private String stripConstRefDeclaration(String script, String varName) {
        Pattern p = Pattern.compile(
                "(?m)^\\s*(?:const|let|var)\\s+" + Pattern.quote(varName)
                        + "\\s*=\\s*ref\\s*\\([^)]*\\)\\s*;?\\s*(?://[^\\n]*)?\\s*\\n?");
        return p.matcher(script).replaceAll("");
    }

    private String stripReactiveFormBlock(String script) {
        return stripReactiveBlock(script, "form");
    }

    private String stripReactiveRulesBlock(String script) {
        return stripReactiveBlock(script, "rules");
    }

    private String stripAllReactiveBlocks(String script, String varName) {
        String result = script;
        while (true) {
            String next = stripReactiveBlock(result, varName);
            if (next.equals(result)) {
                return result;
            }
            result = next;
        }
    }

    private String stripReactiveBlock(String script, String varName) {
        Pattern p = Pattern.compile(
                "(?:^|[\\n\\r])\\s*(?:const|let|var)\\s+" + Pattern.quote(varName) + "\\s*=\\s*reactive\\s*\\(\\{",
                Pattern.MULTILINE);
        Matcher m = p.matcher(script);
        if (!m.find()) {
            return script;
        }
        int start = m.start();
        int braceStart = script.indexOf('{', m.end() - 1);
        if (braceStart < 0) {
            return script;
        }
        int end = LowcodeVueTextUtil.findMatchingBraceEnd(script, braceStart);
        if (end < 0) {
            return script;
        }
        int removeEnd = end + 1;
        if (removeEnd < script.length() && script.charAt(removeEnd) == ')') {
            removeEnd++;
        }
        int semi = removeEnd < script.length() ? script.indexOf(';', removeEnd) : -1;
        if (semi >= 0) {
            removeEnd = semi + 1;
        }
        return script.substring(0, start) + script.substring(removeEnd);
    }

    private String stripFunctionDeclaration(String script, String fnName) {
        // 仅剥离块体箭头函数（=> {），避免 .then(r => { 的首个 { 被误当作函数体导致残留 catch
        Pattern constArrowBlock = Pattern.compile(
                "(?m)^\\s*const\\s+" + Pattern.quote(fnName)
                        + "\\s*=\\s*(?:async\\s*)?(?:\\([^)]*\\)\\s*)?=>\\s*\\{");
        Matcher m = constArrowBlock.matcher(script);
        if (m.find()) {
            return removeFunctionFromBrace(script, m.start(), m.end() - 1);
        }
        Pattern constAsyncFn = Pattern.compile(
                "(?m)^\\s*const\\s+" + Pattern.quote(fnName)
                        + "\\s*=\\s*async\\s+function\\s*\\([^)]*\\)\\s*\\{");
        m = constAsyncFn.matcher(script);
        if (m.find()) {
            return removeFunctionFromBrace(script, m.start(), m.end() - 1);
        }
        Pattern fnDecl = Pattern.compile(
                "(?m)^\\s*(?:async\\s+)?function\\s+" + Pattern.quote(fnName) + "\\s*\\([^)]*\\)\\s*\\{");
        m = fnDecl.matcher(script);
        if (m.find()) {
            return removeFunctionFromBrace(script, m.start(), m.end() - 1);
        }
        return script;
    }

    private String removeFunctionFromBrace(String script, int start, int braceStart) {
        int end = LowcodeVueTextUtil.findMatchingBraceEnd(script, braceStart);
        if (end < 0) {
            return script;
        }
        int removeEnd = end + 1;
        while (removeEnd < script.length() && Character.isWhitespace(script.charAt(removeEnd))) {
            removeEnd++;
        }
        if (removeEnd < script.length() && script.charAt(removeEnd) == ';') {
            removeEnd++;
        }
        removeEnd = absorbTrailingOrphanCatchFinally(script, removeEnd);
        while (removeEnd < script.length() && (script.charAt(removeEnd) == '\n' || script.charAt(removeEnd) == '\r')) {
            removeEnd++;
        }
        return script.substring(0, start) + script.substring(removeEnd);
    }

    private int absorbTrailingOrphanCatchFinally(String script, int pos) {
        int cursor = pos;
        while (true) {
            int i = cursor;
            while (i < script.length() && Character.isWhitespace(script.charAt(i))) {
                i++;
            }
            if (i < script.length() && script.charAt(i) == '}'
                    && LowcodeVueTextUtil.isOrphanedCatchClose(script, i)) {
                cursor = LowcodeVueTextUtil.endOfCatchClause(script, i);
                continue;
            }
            break;
        }
        return cursor;
    }

    private String ensureTableNameRef(String script, String tableName) {
        if (script.contains("const tableName = ref(")) {
            return script.replaceFirst("const tableName = ref\\([^)]+\\)",
                    "const tableName = ref('" + tableName + "')");
        }
        String decl = "const tableName = ref('" + tableName + "');\n";
        Matcher importEnd = Pattern.compile("(^[ \\t]*import[^;]+;[ \\t]*(?:\\r?\\n)?)+", Pattern.MULTILINE).matcher(script);
        if (importEnd.find()) {
            int pos = importEnd.end();
            return script.substring(0, pos) + decl + script.substring(pos);
        }
        Matcher setup = Pattern.compile("(<script\\s+setup[^>]*>\\s*)", Pattern.CASE_INSENSITIVE).matcher(script);
        if (setup.find()) {
            return setup.replaceFirst("$1" + Matcher.quoteReplacement(decl));
        }
        return decl + script;
    }

    private String insertPlatformBlock(String script, String platformBlock) {
        // 禁止 replaceFirst("$1\n" + platformBlock)：platformBlock 含 JS 模板 `${tName}` 等，
        // Java 会把 ${...} 解析为命名捕获组引用，触发 No group with name {tName}
        Matcher tableRef = Pattern.compile("(const tableName = ref\\([^)]+\\);)").matcher(script);
        if (tableRef.find()) {
            int end = tableRef.end();
            return script.substring(0, end) + "\n" + platformBlock + script.substring(end);
        }
        Matcher importEnd = Pattern.compile("(import[^;]+;\\s*\\n)+").matcher(script);
        if (importEnd.find()) {
            return script.substring(0, importEnd.end()) + platformBlock + script.substring(importEnd.end());
        }
        return platformBlock + script;
    }

    private String ensureRequiredImports(String script, String pageType) {
        String result = script;
        if (result.contains("computed(") && !result.contains("computed,") && !result.contains(", computed")) {
            result = ensureVueImport(result, "computed");
        }
        if (result.contains("reactive(") && !result.contains("reactive,") && !result.contains(", reactive")) {
            result = ensureVueImport(result, "reactive");
        }
        if (result.contains("onMounted(") && !result.contains("onMounted,") && !result.contains(", onMounted")) {
            result = ensureVueImport(result, "onMounted");
        }
        if ("classic_list".equals(pageType)) {
            if (result.contains("ElMessageBox") && !result.contains("ElMessageBox")) {
                // already imported via element-plus
            }
        }
        if (!result.contains("import request") && result.contains("request.")) {
            result = LowcodeVueTextUtil.prependImportLine(result, "import request from '@/utils/request'");
        }
        return LowcodeVueTextUtil.hoistImportStatements(result);
    }

    private String ensureVueImport(String script, String symbol) {
        if (script.contains("from 'vue'") || script.contains("from \"vue\"")) {
            if (script.contains(symbol + ",") || script.contains(", " + symbol) || script.contains("{ " + symbol)) {
                return script;
            }
            return script.replaceFirst("(import\\s*\\{)", "$1 " + symbol + ",");
        }
        return "import { " + symbol + " } from 'vue';\n" + script;
    }

    private boolean hasFunctionDeclaration(String script, String fnName) {
        return Pattern.compile("(?:const|function)\\s+" + Pattern.quote(fnName) + "\\s*[=\\(]").matcher(script).find();
    }
}
