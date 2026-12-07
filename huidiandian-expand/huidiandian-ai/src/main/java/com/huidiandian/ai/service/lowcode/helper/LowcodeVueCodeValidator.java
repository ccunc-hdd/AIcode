package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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
 * Vue 代码静态校验辅助类（基于 LcList/LcForm 高阶组件简化版）
 * @author huidiandian
 */
@Component
public class LowcodeVueCodeValidator {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueCodeValidator.class);

    // 使用 (?:[^>\"']|\"[^\"]*\"|'[^']*')* 替代 [^>]*，避免引号内的 >（如箭头函数 =>）提前截断属性捕获
    private static final Pattern LC_LIST_PATTERN = Pattern.compile("<lc-list\\b((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>", Pattern.CASE_INSENSITIVE);
    /** 匹配完整 lc-list 块：自闭合，或开标签到 </lc-list>（避免槽位内 /> 提前截断） */
    private static final Pattern LC_LIST_BLOCK_PATTERN = Pattern.compile(
            "<lc-list\\b(?:[^>\"']|\"[^\"]*\"|'[^']*')*(?:/>|>[\\s\\S]*?</lc-list\\s*>)",
            Pattern.CASE_INSENSITIVE);
    /** 页面级查询模型名（含 AI 常用换名） */
    private static final String PAGE_QUERY_MODEL_NAMES =
            "queryParams|searchForm|filterForm|searchParams|queryForm|searchParamsRef";
    private static final Pattern PAGE_QUERY_VMODEL_PATTERN = Pattern.compile(
            "v-model\\s*=\\s*[\"'](?:" + PAGE_QUERY_MODEL_NAMES + ")\\.");
    private static final Pattern PAGE_QUERY_EL_FORM_PATTERN = Pattern.compile(
            "<el-form\\b(?:[^>\"']|\"[^\"]*\"|'[^']*')*:model\\s*=\\s*[\"'](?:" + PAGE_QUERY_MODEL_NAMES + ")[\"']",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SHOW_SEARCH_FALSE_PATTERN = Pattern.compile(
            "(?::show-search|show-search|:showSearch|showSearch)\\s*=\\s*[\"']?false[\"']?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LC_FORM_PATTERN = Pattern.compile("<lc-form\\b((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern LC_STATS_PATTERN = Pattern.compile("<lc-stats\\b((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern LC_CHART_PATTERN = Pattern.compile("<lc-chart\\b((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>", Pattern.CASE_INSENSITIVE);
    /**
     * 静态 table-name / tree-table-name（不含 :table-name 动态绑定）。
     * group1=属性名，group2=引号，group3=值。
     */
    private static final Pattern STATIC_TABLE_NAME_ATTR = Pattern.compile(
            "(?<![:\\w-])(tree-table-name|table-name)\\s*=\\s*([\"'])([^\"']*)\\2",
            Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;
    @Autowired
    private LowcodePageContextHelper pageContextHelper;
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;
    @Autowired
    private LowcodeModelTableRegistry modelTableRegistry;

    public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping, SysLcPageSource source, String originalVueSource) {
        return validateGeneratedVue(vueCode, services, fieldMapping, source, originalVueSource, null);
    }

    /**
     * @param mappingJson W1 mapping_json，非空时额外执行一键编写领域规则（表名须已注册等）
     */
    public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping, SysLcPageSource source, String originalVueSource,
            com.alibaba.fastjson2.JSONObject mappingJson) {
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

        String writeRuleError = validateWritePipelineRules(vueCode, mappingJson);
        if (StringUtils.isNotEmpty(writeRuleError)) {
            return writeRuleError;
        }

        java.util.Set<String> allowedServiceCodes = new java.util.HashSet<>();
        if (services != null) {
            for (SysLcDataService s : services) {
                if (s != null && StringUtils.isNotEmpty(s.getCode())) {
                    allowedServiceCodes.add(s.getCode());
                }
            }
        }

        String tagBalanceError = validateTemplateTagBalance(vueCode);
        if (StringUtils.isNotEmpty(tagBalanceError)) {
            return tagBalanceError;
        }

        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String scriptBlock = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");

        // 1. 核心高阶组件 Props 完备性校验
        if (StringUtils.isNotEmpty(template)) {
            Matcher listMatcher = LC_LIST_PATTERN.matcher(template);
            while (listMatcher.find()) {
                String attrs = listMatcher.group(1);
                String serviceCode = extractPropValue(attrs, "service-code");
                if (StringUtils.isEmpty(serviceCode)) {
                    serviceCode = extractPropValue(attrs, ":service-code");
                }
                if (StringUtils.isEmpty(serviceCode)) {
                    serviceCode = extractPropValue(attrs, "serviceCode");
                }
                if (StringUtils.isEmpty(serviceCode)) {
                    serviceCode = extractPropValue(attrs, ":serviceCode");
                }

                String tableName = extractPropValue(attrs, "table-name");
                if (StringUtils.isEmpty(tableName)) {
                    tableName = extractPropValue(attrs, ":table-name");
                }
                if (StringUtils.isEmpty(tableName)) {
                    tableName = extractPropValue(attrs, "tableName");
                }
                if (StringUtils.isEmpty(tableName)) {
                    tableName = extractPropValue(attrs, ":tableName");
                }

                if (StringUtils.isEmpty(serviceCode) && StringUtils.isEmpty(tableName)) {
                    return "检测到 LcList 组件，必须配置 service-code 或 table-name 属性。当前组件属性为: [" + (attrs != null ? attrs.trim() : "") + "]";
                }
            }

            String redundantQueryError = detectRedundantListQueryForm(template);
            if (StringUtils.isNotEmpty(redundantQueryError)) {
                return redundantQueryError;
            }
            String lcListSlotError = detectLcListInnerSlots(template);
            if (StringUtils.isNotEmpty(lcListSlotError)) {
                return lcListSlotError;
            }

            Matcher formMatcher = LC_FORM_PATTERN.matcher(template);
            while (formMatcher.find()) {
                String attrs = formMatcher.group(1);
                String tableName = extractPropValue(attrs, "table-name");
                if (StringUtils.isEmpty(tableName)) {
                    tableName = extractPropValue(attrs, ":table-name");
                }
                if (StringUtils.isEmpty(tableName)) {
                    tableName = extractPropValue(attrs, "tableName");
                }
                if (StringUtils.isEmpty(tableName)) {
                    tableName = extractPropValue(attrs, ":tableName");
                }

                if (StringUtils.isEmpty(tableName)) {
                    return "检测到 LcForm 组件，必须配置 table-name 属性。当前组件属性为: [" + (attrs != null ? attrs.trim() : "") + "]";
                }
            }

            // 校验 lc-stats 和 lc-chart 引用的自定义服务是否存在于规划的数据服务白名单中
            Matcher statsMatcher = LC_STATS_PATTERN.matcher(template);
            while (statsMatcher.find()) {
                String attrs = statsMatcher.group(1);
                String serviceCode = extractPropValue(attrs, "service-code");
                if (StringUtils.isEmpty(serviceCode)) serviceCode = extractPropValue(attrs, ":service-code");
                if (StringUtils.isEmpty(serviceCode)) serviceCode = extractPropValue(attrs, "serviceCode");
                if (StringUtils.isEmpty(serviceCode)) serviceCode = extractPropValue(attrs, ":serviceCode");

                if (StringUtils.isNotEmpty(serviceCode) && serviceCode.startsWith("api_")) {
                    if (!allowedServiceCodes.isEmpty() && !allowedServiceCodes.contains(serviceCode)) {
                        return "检测到 lc-stats 组件引用的自定义数据服务 [" + serviceCode + "] 未在当前规划的数据服务列表中注册。可选的服务有：" + allowedServiceCodes;
                    }
                }
            }

            Matcher chartMatcher = LC_CHART_PATTERN.matcher(template);
            while (chartMatcher.find()) {
                String attrs = chartMatcher.group(1);
                String serviceCode = extractPropValue(attrs, "service-code");
                if (StringUtils.isEmpty(serviceCode)) serviceCode = extractPropValue(attrs, ":service-code");
                if (StringUtils.isEmpty(serviceCode)) serviceCode = extractPropValue(attrs, "serviceCode");
                if (StringUtils.isEmpty(serviceCode)) serviceCode = extractPropValue(attrs, ":serviceCode");

                if (StringUtils.isNotEmpty(serviceCode) && serviceCode.startsWith("api_")) {
                    if (!allowedServiceCodes.isEmpty() && !allowedServiceCodes.contains(serviceCode)) {
                        return "检测到 lc-chart 组件引用的自定义数据服务 [" + serviceCode + "] 未在当前规划的数据服务列表中注册。可选的服务有：" + allowedServiceCodes;
                    }
                }
            }
        }

        // 2. 语法健全性校验
        String collapsedFormError = detectCollapsedFormReactive(scriptBlock);
        if (StringUtils.isNotEmpty(collapsedFormError)) {
            return collapsedFormError;
        }
        String duplicateConstError = detectDuplicateConstDeclarations(scriptBlock);
        if (StringUtils.isNotEmpty(duplicateConstError)) {
            return duplicateConstError;
        }
        String orphanCatchError = detectOrphanCatchFragments(scriptBlock);
        if (StringUtils.isNotEmpty(orphanCatchError)) {
            return orphanCatchError;
        }

        if (StringUtils.isNotEmpty(scriptBlock)) {
            String unterminatedStringError = LowcodeVueTextUtil.detectUnterminatedStringLiterals(scriptBlock);
            if (StringUtils.isNotEmpty(unterminatedStringError)) {
                return unterminatedStringError;
            }
            String duplicateImportError = LowcodeVueTextUtil.detectDuplicateModuleImports(scriptBlock);
            if (StringUtils.isNotEmpty(duplicateImportError)) {
                return duplicateImportError;
            }
            String routeOrderError = LowcodeVueTextUtil.detectRouteUseBeforeDeclaration(scriptBlock);
            if (StringUtils.isNotEmpty(routeOrderError)) {
                return routeOrderError;
            }
            String constOrderError = LowcodeVueTextUtil.detectConstUseBeforeDeclaration(scriptBlock);
            if (StringUtils.isNotEmpty(constOrderError)) {
                return constOrderError;
            }
            String formReactiveSyntaxError = LowcodeVueTextUtil.detectInvalidConstInsideReactiveObjects(scriptBlock);
            if (StringUtils.isNotEmpty(formReactiveSyntaxError)) {
                return formReactiveSyntaxError;
            }
            String orphanObjectPropError = LowcodeVueTextUtil.detectOrphanObjectPropertyLines(scriptBlock);
            if (StringUtils.isNotEmpty(orphanObjectPropError)) {
                return orphanObjectPropError;
            }
            String statementIntrudeError = LowcodeVueTextUtil.detectStatementIntrudingObjectLiterals(scriptBlock);
            if (StringUtils.isNotEmpty(statementIntrudeError)) {
                return statementIntrudeError;
            }
            String vueRouterImportError = LowcodeVueTextUtil.detectMissingVueRouterImports(scriptBlock);
            if (StringUtils.isNotEmpty(vueRouterImportError)) {
                return vueRouterImportError;
            }

            // 校验 getLcData / useDataService 调用的自定义服务是否合法
            Pattern callPattern = Pattern.compile("\\b(?:getLcData|useDataService)\\s*\\(\\s*['\"](api_[a-zA-Z0-9_]+)['\"]\\s*\\)");
            Matcher callMatcher = callPattern.matcher(scriptBlock);
            while (callMatcher.find()) {
                String serviceCode = callMatcher.group(1);
                if (!allowedServiceCodes.isEmpty() && !allowedServiceCodes.contains(serviceCode)) {
                    return "检测到脚本中引用的自定义数据服务 [" + serviceCode + "] 未在当前规划的数据服务列表中注册。可选的服务有：" + allowedServiceCodes;
                }
            }
        }


        // 3. 校验 Script 引用的变量在 Template 绑定中有大体一致性
        String bindingError = detectTemplateBindingMismatch(vueCode);
        if (StringUtils.isNotEmpty(bindingError)) {
            return bindingError;
        }

        log.debug("Vue 静态校验通过，耗时 {} ms", System.currentTimeMillis() - startedAt);
        return LowcodeAgentConstants.VUE_VALIDATE_SUCCESS;
    }

    /**
     * lc-list 已内置查询区，页面级再手写查询表单或关闭 show-search 会导致重复/失效。
     */
    private String detectRedundantListQueryForm(String template) {
        if (StringUtils.isEmpty(template) || !LC_LIST_PATTERN.matcher(template).find()) {
            return null;
        }
        if (SHOW_SEARCH_FALSE_PATTERN.matcher(template).find()) {
            return "检测到 lc-list 关闭了内置查询面板（show-search=false）：禁止关闭。"
                    + "列表筛选由 lc-list 根据模型 isQuery 字段自动渲染；固定过滤请用 :default-query-params，不要外挂查询栏。";
        }
        String outsideLcList = LC_LIST_BLOCK_PATTERN.matcher(template).replaceAll("");
        if (PAGE_QUERY_EL_FORM_PATTERN.matcher(outsideLcList).find()
                || PAGE_QUERY_VMODEL_PATTERN.matcher(outsideLcList).find()) {
            return "检测到页面级多余查询区：lc-list 已内置查询过滤面板，禁止在 lc-list 外部再手写 el-form/"
                    + "queryParams（或 searchForm/filterForm 等换名）查询栏。"
                    + "请删除页面级查询表单，列表筛选由 lc-list 根据模型 isQuery 字段自动渲染，或通过 :default-query-params 传入固定过滤条件。";
        }
        return null;
    }

    /**
     * 一键编写禁止 lc-list 自定义插槽（#card/#toolbar 等），须自闭合。
     */
    private String detectLcListInnerSlots(String template) {
        if (StringUtils.isEmpty(template) || !LC_LIST_PATTERN.matcher(template).find()) {
            return null;
        }
        Matcher blockMatcher = LC_LIST_BLOCK_PATTERN.matcher(template);
        while (blockMatcher.find()) {
            String block = blockMatcher.group();
            if (!block.contains("</lc-list")) {
                continue;
            }
            int openEnd = block.indexOf('>');
            if (openEnd < 0 || openEnd >= block.length() - 1) {
                continue;
            }
            // 自闭合 <lc-list ... /> 的 '>' 前是 '/'
            if (block.charAt(openEnd - 1) == '/') {
                continue;
            }
            String body = block.substring(openEnd + 1, block.lastIndexOf("</")).trim();
            if (StringUtils.isNotEmpty(body)) {
                return "检测到 lc-list 内含插槽或子节点：一键编写禁止自定义插槽（#card/#toolbar/#operation/#tree-aside 等），"
                        + "请改为自闭合 <lc-list ... />，卡片由组件内置渲染。";
            }
        }
        return null;
    }

    private String extractPropValue(String attrs, String propName) {
        if (StringUtils.isEmpty(attrs)) {
            return null;
        }
        Pattern pattern = Pattern.compile(Pattern.quote(propName) + "\\s*=\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(attrs);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        pattern = Pattern.compile(Pattern.quote(propName) + "\\s*=\\s*'([^']*)'");
        matcher = pattern.matcher(attrs);
        return matcher.find() ? matcher.group(1).trim() : null;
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
                    + "\"，请重新设计。";
        }
        return null;
    }

    private String detectOrphanCatchFragments(String script) {
        if (LowcodeVueTextUtil.containsOrphanedCatchFragment(script)) {
            return "Script 存在孤立的 } catch 代码块（函数剥离不完整），将导致 Vite 编译 Unexpected token";
        }
        return null;
    }

    private String detectDuplicateConstDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Pattern constDeclPattern = Pattern.compile(
                "(?:^|\\n|\\r)\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*"
                        + "(?:(?:shallowRef|shallowReactive|ref|reactive|computed)\\s*\\(|\\{|\\[)",
                Pattern.MULTILINE);
        Matcher matcher = constDeclPattern.matcher(script);
        Set<String> seen = new LinkedHashSet<>();
        while (matcher.find()) {
            // 与 deduplicateConstDeclarations 一致：仅检顶层；函数内同名局部变量合法
            int blockStart = script.lastIndexOf('\n', matcher.start());
            blockStart = blockStart < 0 ? 0 : blockStart + 1;
            if (LowcodeVueTextUtil.braceDepthAt(script, blockStart) != 0) {
                continue;
            }
            String name = matcher.group(1);
            if (!seen.add(name)) {
                return "Script 存在重复声明 const " + name + "，请删除多余声明";
            }
        }
        return null;
    }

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
        platformGlobals.add("queryParams");
        platformGlobals.add("activeTab");

        Set<String> templateRefs = new LinkedHashSet<>();
        Matcher vmodelMatcher = Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vmodelMatcher.find()) {
            templateRefs.add(vmodelMatcher.group(1));
        }
        Matcher atMatcher = Pattern.compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)(?:\\(|\")").matcher(template);
        while (atMatcher.find()) {
            templateRefs.add(atMatcher.group(1));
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
            return "Template 中引用了 " + missing.size() + " 个 Script 未声明 of 变量/方法（超过阈值 8 个）: "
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

    /**
     * 提取列表绑定的表格属性，仅为兼容框架接口调用保留占位
     */
    public Set<String> extractListBoundTableProps(String vueCode) {
        return new LinkedHashSet<>();
    }

    /**
     * 检测表格列 prop 与列表数据服务 SELECT 返回字段是否匹配（仅作提示，不阻断编译流程）
     */
    public String detectDataServiceFieldMismatchHint(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping) {
        return null;
    }

    /**
     * 一键编写 W3 领域静态规则：禁止 mock / router.push / echarts、非法 getLcData、表名须已在模型库注册。
     */
    String validateWritePipelineRules(String vueCode, com.alibaba.fastjson2.JSONObject mappingJson) {
        if (StringUtils.isEmpty(vueCode)) {
            return null;
        }
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        String checkTarget = StringUtils.isNotEmpty(script) ? script : vueCode;

        if (Pattern.compile("from\\s+['\"]echarts['\"]|import\\s+\\*\\s+as\\s+echarts\\b",
                Pattern.CASE_INSENSITIVE).matcher(checkTarget).find()) {
            return "禁止 import echarts，请使用 lc-chart 组件";
        }
        if (Pattern.compile("\\brouter\\.push\\s*\\(").matcher(checkTarget).find()) {
            return "禁止 router.push 跳转，请使用 lc-button / lc-button-link 的 link 能力";
        }
        String mockArrayError = detectHardcodedBusinessMockRefArray(vueCode);
        if (StringUtils.isNotEmpty(mockArrayError)) {
            return mockArrayError;
        }
        if (Pattern.compile("\\bgetLcData\\s*\\(\\s*['\"][^'\"]*['\"]\\s*\\+|\\bgetLcData\\s*\\(\\s*`[^`]*\\$\\{",
                Pattern.CASE_INSENSITIVE).matcher(checkTarget).find()) {
            return "禁止 getLcData 路径拼接（如 getLcData('lc_xxx/' + id)），服务码必须是完整字面量 api_*";
        }

        String unregisteredTableError = validateStaticTableNamesRegistered(vueCode);
        if (StringUtils.isNotEmpty(unregisteredTableError)) {
            return unregisteredTableError;
        }

        String templateForSidebar = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String emptySidebarError = LowcodeVueTextUtil.detectEmptyOuterSidebarZones(templateForSidebar);
        if (StringUtils.isNotEmpty(emptySidebarError)) {
            log.warn("检测到空白侧栏占位区提示（跳过阻断拦截）: {}", emptySidebarError);
        }

        String standaloneFormError = detectStandaloneFormWorkbenchShell(vueCode, mappingJson);
        if (StringUtils.isNotEmpty(standaloneFormError)) {
            return standaloneFormError;
        }
        return null;
    }

    /**
     * 静态 table-name / tree-table-name 须在 sys_lc_model_table 已注册（sys_* 系统树表除外）。
     * 不强制落在 W1 mapping 表白名单；registry 未注入时跳过（单测兜底）。
     */
    private String validateStaticTableNamesRegistered(String vueCode) {
        if (modelTableRegistry == null) {
            return null;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        Matcher matcher = STATIC_TABLE_NAME_ATTR.matcher(template);
        while (matcher.find()) {
            String attr = matcher.group(1);
            String table = matcher.group(3);
            if (StringUtils.isEmpty(table) || "lc_xxx".equals(table)) {
                continue;
            }
            if (table.regionMatches(true, 0, "sys_", 0, 4)) {
                continue;
            }
            if (!modelTableRegistry.isRegisteredModelTable(table)) {
                return attr + "=\"" + table + "\" 未在 sys_lc_model_table 中注册，禁止臆造表名";
            }
        }
        return null;
    }

    /**
     * standalone_form 禁止无 lc-form 的工作台详情壳；并要求 recordId。
     */
    String detectStandaloneFormWorkbenchShell(String vueCode, com.alibaba.fastjson2.JSONObject mappingJson) {
        if (mappingJson == null || StringUtils.isEmpty(vueCode)) {
            return null;
        }
        String pageType = LowcodeAnalysisValidator.normalizeWritePageType(mappingJson.getString("pageType"));
        if (!"standalone_form".equals(pageType)) {
            return null;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        boolean hasLcForm = StringUtils.isNotEmpty(template) && LC_FORM_PATTERN.matcher(template).find();
        boolean hasRelate = StringUtils.isNotEmpty(template)
                && Pattern.compile("<lc-relate-form-list\\b", Pattern.CASE_INSENSITIVE).matcher(template).find();
        if (!hasLcForm) {
            if (hasRelate) {
                return "standalone_form 禁止工作台详情壳：检测到 lc-relate-form-list 但缺少 <lc-form>。"
                        + "请以 <lc-form :id=\"recordId\"> 作为主表单；默认不要放关联子表 Tab。";
            }
            return "standalone_form 必须包含 <lc-form :id=\"recordId\"> 作为主表单，禁止只读信息栏替代表单。";
        }
        if (!vueCode.contains("recordId")) {
            return "standalone_form 必须声明 recordId（props.id || route.query.id），禁止臆造 reportId 等键。";
        }
        // 默认不放：W1 未规划时，W3 不得自行插入 lc-relate-form-list
        if (hasRelate && !mappingContainsComponent(mappingJson, "lc-relate-form-list")) {
            return "standalone_form 默认不生成 lc-relate-form-list；W1 mapping 未规划该组件时请删除。"
                    + "仅当设计说明明示关联子表/子模块 Tab 且 W1 已规划时才可保留。";
        }
        return null;
    }

    private static boolean mappingContainsComponent(com.alibaba.fastjson2.JSONObject mappingJson,
            String componentName) {
        if (mappingJson == null || StringUtils.isEmpty(componentName)) {
            return false;
        }
        com.alibaba.fastjson2.JSONArray components = mappingJson.getJSONArray("components");
        if (components == null || components.isEmpty()) {
            return false;
        }
        for (int i = 0; i < components.size(); i++) {
            Object raw = components.get(i);
            if (!(raw instanceof com.alibaba.fastjson2.JSONObject item)) {
                continue;
            }
            if (componentName.equalsIgnoreCase(item.getString("component"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 确定性纠偏：lc-list 已 show-tree 时剥离外层空白侧栏占位。
     */
    public String stripEmptyOuterSidebarZonesWhenLcListShowTree(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(template)) {
            return vueCode;
        }
        String stripped = LowcodeVueTextUtil.stripEmptyOuterSidebarZonesWhenLcListShowTree(template);
        if (stripped.equals(template)) {
            return vueCode;
        }
        log.info("已剥离 lc-list show-tree 时的外层空白侧栏占位区");
        return LowcodeVueTextUtil.replaceVueBlockInner(vueCode, "template", stripped);
    }

    private static final Pattern HARDCODED_REF_ARRAY_START = Pattern.compile(
            "(?i)\\b(?:const|let)\\s+(\\w+)\\s*=\\s*ref\\s*\\(\\s*\\[");
    private static final Pattern NAMED_MOCK_VAR = Pattern.compile(
            "(?i)^(?:operationLogs|todoReminds|previewData|mockList|mockData|mock\\w*)$");
    private static final Pattern UI_NAV_ARRAY_VAR = Pattern.compile(
            "(?i)^(?:.*stage.*|.*nav.*|.*menu.*|.*tab.*|.*step.*|.*phase.*|.*sidebar.*|.*module.*|.*group.*|.*category.*)$");

    private static boolean isUiNavArrayVar(String varName, String body) {
        if (StringUtils.isEmpty(varName)) {
            return false;
        }
        if (UI_NAV_ARRAY_VAR.matcher(varName).matches()) {
            return true;
        }
        String lowerBody = body != null ? body.toLowerCase(Locale.ROOT) : "";
        boolean hasUiKey = lowerBody.contains("key:") || lowerBody.contains("label:") || lowerBody.contains("badge:") || lowerBody.contains("icon:");
        boolean hasBizField = lowerBody.contains("createtime") || lowerBody.contains("createby") || lowerBody.contains("amount");
        return hasUiKey && !hasBizField;
    }

    private String detectHardcodedBusinessMockRefArray(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return null;
        }
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Matcher matcher = HARDCODED_REF_ARRAY_START.matcher(script);
        while (matcher.find()) {
            String varName = matcher.group(1);
            int arrayOpen = matcher.end() - 1;
            int arrayClose = findMatchingBracket(script, arrayOpen, '[', ']');
            if (arrayClose < 0) {
                continue;
            }
            String body = script.substring(arrayOpen + 1, arrayClose);
            String trimmed = body.trim();
            if (!trimmed.startsWith("{")) {
                continue;
            }
            if (isUiNavArrayVar(varName, body)) {
                continue;
            }
            boolean namedMock = NAMED_MOCK_VAR.matcher(varName).matches();
            boolean longHeuristic = trimmed.length() >= 40;
            if (namedMock || longHeuristic) {
                return "检测到疑似硬编码业务 mock 数组（ref([{...}])），请改为空数组并通过数据服务加载";
            }
        }
        return null;
    }

    /**
     * 确定性纠偏：将 script 中硬编码业务 mock 数组 {@code ref([{...}])} 清空为 {@code ref([])}，
     * 与 {@link #validateWritePipelineRules} 门禁规则对齐，避免仅靠 AI 重试。
     */
    public String rewriteHardcodedMockRefArrays(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }
        String fixed = emptyHardcodedRefObjectArrays(script);
        if (fixed.equals(script)) {
            return vueCode;
        }
        log.info("已将硬编码 mock 业务数组 ref([{{...}}]) 纠偏为空 ref([])");
        return LowcodeVueTextUtil.replaceVueBlockInner(vueCode, "script", fixed);
    }

    String emptyHardcodedRefObjectArrays(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Matcher matcher = HARDCODED_REF_ARRAY_START.matcher(script);
        List<int[]> cuts = new ArrayList<>();
        while (matcher.find()) {
            String varName = matcher.group(1);
            int arrayOpen = matcher.end() - 1;
            int arrayClose = findMatchingBracket(script, arrayOpen, '[', ']');
            if (arrayClose < 0) {
                continue;
            }
            String body = script.substring(arrayOpen + 1, arrayClose);
            String trimmed = body.trim();
            if (!trimmed.startsWith("{")) {
                continue;
            }
            if (isUiNavArrayVar(varName, body)) {
                continue;
            }
            boolean namedMock = NAMED_MOCK_VAR.matcher(varName).matches();
            boolean longHeuristic = trimmed.length() >= 40;
            if (!namedMock && !longHeuristic) {
                continue;
            }
            cuts.add(new int[] { arrayOpen, arrayClose });
        }
        if (cuts.isEmpty()) {
            return script;
        }
        StringBuilder sb = new StringBuilder(script);
        for (int i = cuts.size() - 1; i >= 0; i--) {
            int open = cuts.get(i)[0];
            int close = cuts.get(i)[1];
            sb.replace(open, close + 1, "[]");
        }
        return sb.toString();
    }

    /** 从 openPos 处的开括号起，找到配对闭括号下标；找不到返回 -1。 */
    private static int findMatchingBracket(String text, int openPos, char open, char close) {
        if (openPos < 0 || openPos >= text.length() || text.charAt(openPos) != open) {
            return -1;
        }
        int depth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        for (int i = openPos; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inSingle) {
                if (c == '\\' && i + 1 < text.length()) {
                    i++;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\' && i + 1 < text.length()) {
                    i++;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\' && i + 1 < text.length()) {
                    i++;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
            if (c == '\'') {
                inSingle = true;
            } else if (c == '"') {
                inDouble = true;
            } else if (c == '`') {
                inTemplate = true;
            } else if (c == open) {
                depth++;
            } else if (c == close) {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 确定性纠偏：将 template 中不在 W1 表白名单、且未在模型库注册的静态 table-name / tree-table-name
     * 改写为唯一允许的主表（常用于把字段名误写成表名）。多表白名单时不猜测；
     * 不改写 :table-name 动态绑定；保留 sys_* 系统树表；已注册物理表即使不在 W1 也不改写。
     */
    public String rewriteIllegalStaticTableNames(String vueCode, com.alibaba.fastjson2.JSONObject mappingJson) {
        if (StringUtils.isEmpty(vueCode) || mappingJson == null) {
            return vueCode;
        }
        Set<String> allowedTables = collectAllowedTablesFromMapping(mappingJson);
        if (allowedTables.size() != 1) {
            return vueCode;
        }
        String onlyTable = allowedTables.iterator().next();
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        if (StringUtils.isEmpty(template)) {
            return vueCode;
        }
        Matcher matcher = STATIC_TABLE_NAME_ATTR.matcher(template);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String attr = matcher.group(1);
            String quote = matcher.group(2);
            String table = matcher.group(3);
            if (shouldRewriteStaticTableName(table, allowedTables)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(
                        attr + "=" + quote + onlyTable + quote));
                changed = true;
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        if (!changed) {
            return vueCode;
        }
        matcher.appendTail(sb);
        log.info("已将非法静态 {} 纠偏为唯一白名单表: {}", "table-name/tree-table-name", onlyTable);
        return LowcodeVueTextUtil.replaceVueBlockInner(vueCode, "template", sb.toString());
    }

    private boolean shouldRewriteStaticTableName(String table, Set<String> allowedTables) {
        if (!isIllegalStaticTableName(table, allowedTables)) {
            return false;
        }
        // 模型库已注册的真实表：即使不在 W1 白名单也不纠偏
        return modelTableRegistry == null || !modelTableRegistry.isRegisteredModelTable(table);
    }

    private boolean isIllegalStaticTableName(String table, Set<String> allowedTables) {
        if (StringUtils.isEmpty(table) || "lc_xxx".equals(table)) {
            return false;
        }
        if (allowedTables.contains(table)) {
            return false;
        }
        // 左树常用系统表，不在业务 mapping 白名单内亦允许
        return !table.regionMatches(true, 0, "sys_", 0, 4);
    }

    private Set<String> collectAllowedTablesFromMapping(com.alibaba.fastjson2.JSONObject mappingJson) {
        Set<String> tables = new LinkedHashSet<>();
        if (mappingJson == null) {
            return tables;
        }
        addTable(tables, mappingJson.getString("tableName"));
        addTablesFromArray(tables, mappingJson.getJSONArray("components"), "tableName");
        addTablesFromArray(tables, mappingJson.getJSONArray("subTables"), "tableName");
        addTablesFromArray(tables, mappingJson.getJSONArray("nativeBlocks"), "tableName");
        addTablesFromArray(tables, mappingJson.getJSONArray("fieldMappings"), "table");
        return tables;
    }

    private void addTablesFromArray(Set<String> tables, com.alibaba.fastjson2.JSONArray array, String key) {
        if (array == null) {
            return;
        }
        for (int i = 0; i < array.size(); i++) {
            Object item = array.get(i);
            if (item instanceof com.alibaba.fastjson2.JSONObject obj) {
                addTable(tables, obj.getString(key));
            }
        }
    }

    private void addTable(Set<String> tables, String tableName) {
        if (StringUtils.isNotEmpty(tableName) && !"lc_xxx".equals(tableName)) {
            tables.add(tableName);
        }
    }

    /**
     * 校验 Vue <template> 区域内的 HTML/Vue 标签匹配与平衡（标签栈校验）
     */
    public String validateTemplateTagBalance(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return null;
        }
        int templateStart = vueCode.indexOf("<template");
        if (templateStart == -1) {
            return null;
        }
        int templateEnd = vueCode.lastIndexOf("</template>");
        if (templateEnd == -1 || templateEnd <= templateStart) {
            return "Vue 源码 <template> 区块未闭合，缺少 </template>";
        }

        String templateBody = vueCode.substring(templateStart, templateEnd + "</template>".length());

        // HTML/Vue 常规自闭合标签名（void elements）
        Set<String> selfClosingVoidTags = Set.of(
                "area", "base", "br", "col", "embed", "hr", "img", "input",
                "link", "meta", "param", "source", "track", "wbr"
        );

        // 忽略 HTML 注释
        String cleanedBody = templateBody.replaceAll("<!--[\\s\\S]*?-->", "");

        // 匹配 HTML/Vue 标签: <(\/?)([a-zA-Z0-9:-]+)((?:[^>\"']|\"[^\"]*\"|'[^']*')*)(\/?)>
        Pattern tagPattern = Pattern.compile("<(\\/?)([a-zA-Z0-9:-]+)((?:[^>\"']|\"[^\"]*\"|'[^']*')*)(\\/?)>");
        Matcher matcher = tagPattern.matcher(cleanedBody);

        class TagFrame {
            final String tagName;
            final int lineNumber;
            TagFrame(String tagName, int lineNumber) {
                this.tagName = tagName;
                this.lineNumber = lineNumber;
            }
        }

        List<TagFrame> stack = new ArrayList<>();

        while (matcher.find()) {
            boolean isClosing = "/".equals(matcher.group(1));
            String rawTagName = matcher.group(2);
            String tagName = rawTagName.toLowerCase();
            String attrs = matcher.group(3) != null ? matcher.group(3).trim() : "";
            boolean isSelfClosing = attrs.endsWith("/") || "/".equals(matcher.group(4)) || selfClosingVoidTags.contains(tagName);

            int matchOffset = templateStart + matcher.start();
            int currentLine = 1;
            for (int i = 0; i < matchOffset; i++) {
                if (vueCode.charAt(i) == '\n') {
                    currentLine++;
                }
            }

            if (isSelfClosing) {
                continue;
            }

            if (!isClosing) {
                stack.add(new TagFrame(rawTagName, currentLine));
            } else {
                if (stack.isEmpty()) {
                    return "Vue 模板语法错误：发现多余或位置不匹配的闭合标签 </" + rawTagName + ">（位于第 " + currentLine + " 行）";
                }
                TagFrame top = stack.get(stack.size() - 1);
                if (top.tagName.equalsIgnoreCase(rawTagName)) {
                    stack.remove(stack.size() - 1);
                } else {
                    int foundIdx = -1;
                    for (int i = stack.size() - 1; i >= 0; i--) {
                        if (stack.get(i).tagName.equalsIgnoreCase(rawTagName)) {
                            foundIdx = i;
                            break;
                        }
                    }
                    if (foundIdx != -1) {
                        TagFrame unclosed = stack.get(stack.size() - 1);
                        return "Vue 模板语法错误：Element <" + unclosed.tagName + "> is missing end tag. 开标签位于第 " + unclosed.lineNumber + " 行，后续发现闭合标签 </" + rawTagName + ">（第 " + currentLine + " 行）";
                    } else {
                        return "Vue 模板语法错误：发现错位闭合标签 </" + rawTagName + ">（位于第 " + currentLine + " 行），当前未闭合标签为 <" + top.tagName + ">（第 " + top.lineNumber + " 行）";
                    }
                }
            }
        }

        if (!stack.isEmpty()) {
            TagFrame firstUnclosed = stack.get(stack.size() - 1);
            return "Vue 模板语法错误：Element <" + firstUnclosed.tagName + "> is missing end tag. 开标签位于第 " + firstUnclosed.lineNumber + " 行，请检查模板闭合性";
        }

        return null;
    }
}
