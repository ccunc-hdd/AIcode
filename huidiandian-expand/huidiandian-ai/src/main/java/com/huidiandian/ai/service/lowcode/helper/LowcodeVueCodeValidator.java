package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;
    @Autowired
    private LowcodePageContextHelper pageContextHelper;
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping, SysLcPageSource source, String originalVueSource) {
        if (StringUtils.isEmpty(vueCode)) {
            return "Vue 源码为空";
        }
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
        if (vueCode.contains("getUploadAction(")
                && !Pattern.compile("^[ \\t]*const\\s+getUploadAction\\s*=\\s*(?:async\\s*)?\\([^)]*\\)\\s*=>",
                        Pattern.MULTILINE).matcher(vueCode).find()) {
            return "模板使用了 getUploadAction，但 Script 中未定义 const getUploadAction = (tName) => ...";
        }
        String duplicateRef = detectDuplicateRefDeclarations(vueCode);
        if (StringUtils.isNotEmpty(duplicateRef)) {
            return duplicateRef;
        }
        if (pageContextHelper.isDetailOrFormPage(source, originalVueSource)) {
            if (!vueCode.contains("recordId")) {
                return "详情/表单页缺少 recordId（需兼容 dynamic-renderer 传入的 props.id 与路由 query.id）";
            }
            if (!vueCode.contains("getDetail") && !vueCode.contains("loadDetail")) {
                return "详情/表单页缺少 getDetail() 或 loadDetail() 方法用于加载初始化数据";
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
        }

        // Script/Template 绑定变量一致性校验
        String bindingError = detectTemplateBindingMismatch(vueCode);
        if (StringUtils.isNotEmpty(bindingError)) {
            return bindingError;
        }

        return LowcodeAgentConstants.VUE_VALIDATE_SUCCESS;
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

        // 提取 Script 中声明的所有变量/函数名
        Set<String> scriptDeclared = new LinkedHashSet<>();
        // const xxx = ref/reactive/computed/...
        Matcher constMatcher = Pattern.compile("^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
                Pattern.MULTILINE).matcher(script);
        while (constMatcher.find()) scriptDeclared.add(constMatcher.group(1));
        // function xxx(
        Matcher fnMatcher = Pattern.compile("^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
                Pattern.MULTILINE).matcher(script);
        while (fnMatcher.find()) scriptDeclared.add(fnMatcher.group(1));
        // 平台注入的全局变量（proxy、route、router 等，无需校验）
        Set<String> platformGlobals = new LinkedHashSet<>();
        platformGlobals.add("proxy"); platformGlobals.add("route"); platformGlobals.add("router");
        platformGlobals.add("getRoutePath"); platformGlobals.add("getDictLabel");
        platformGlobals.add("handleFormSubmitSuccess"); platformGlobals.add("handleTree");
        platformGlobals.add("formMode"); platformGlobals.add("recordId");

        // 提取 Template 中 v-model="xxx"、:xxx="yyy"、@click="zzz" 的顶层标识符
        Set<String> templateRefs = new LinkedHashSet<>();
        Matcher vmodelMatcher = Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vmodelMatcher.find()) templateRefs.add(vmodelMatcher.group(1));
        Matcher atMatcher = Pattern.compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)(?:\\(|\")")
                .matcher(template);
        while (atMatcher.find()) templateRefs.add(atMatcher.group(1));
        // v-if/v-show/v-for 中的顶层变量
        Matcher vifMatcher = Pattern.compile("v-(?:if|show|for)=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vifMatcher.find()) templateRefs.add(vifMatcher.group(1));

        // 找出 template 中引用但 script 中未声明的（排除平台全局变量和单字母变量）
        List<String> missing = new ArrayList<>();
        for (String ref : templateRefs) {
            if (ref.length() <= 1) continue;
            if (platformGlobals.contains(ref)) continue;
            if (!scriptDeclared.contains(ref)) {
                missing.add(ref);
            }
        }

        // 超过 5 个未声明引用才触发阻断（避免误判）
        if (missing.size() > 5) {
            return "Template 中引用了 " + missing.size() + " 个 Script 未声明的变量/方法（超过阈值 5 个）: "
                    + missing.subList(0, Math.min(5, missing.size())) + "...（共 " + missing.size() + " 个）。"
                    + "请确保 Script 中已声明所有 Template 绑定的变量与方法。";
        }
        return null;
    }

    /**
     * 检测 Script 中重复声明的 const ref 变量
     */
    public String detectDuplicateRefDeclarations(String vueCode) {
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Pattern refPattern = Pattern.compile("^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*ref\\s*\\(", Pattern.MULTILINE);
        Map<String, Integer> countByVar = new LinkedHashMap<>();
        Matcher matcher = refPattern.matcher(script);
        while (matcher.find()) {
            String var = matcher.group(1);
            countByVar.put(var, countByVar.getOrDefault(var, 0) + 1);
        }
        List<String> duplicates = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : countByVar.entrySet()) {
            if (entry.getValue() > 1) {
                duplicates.add(entry.getKey());
            }
        }
        if (duplicates.isEmpty()) {
            return null;
        }
        return "Script 中存在重复声明的 ref 变量：" + String.join(", ", duplicates)
                + "，每个变量只能 const xxx = ref(...) 声明一次";
    }

    /**
     * 检测表格列 prop 与列表数据服务 SELECT 返回字段是否匹配。
     * 仅作提示信息，不阻断静态校验；字段映射静态推断准确率有限，以 Vite 编译结果为准。
     */

    public String detectDataServiceFieldMismatch(String vueCode, List<SysLcDataService> services,
            Map<String, String> fieldMapping) {
        Set<String> tableProps = new LinkedHashSet<>();
        Pattern propPattern = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
        Matcher propMatcher = propPattern.matcher(vueCode);
        while (propMatcher.find()) {
            String prop = propMatcher.group(1);
            if (!"id".equals(prop) && !prop.endsWith("_action")) {
                tableProps.add(prop);
            }
        }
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
            return "表格列与数据服务返回字段不匹配（缺少 mapListRowFields 或 rows.map 转换）："
                    + String.join(", ", unmatched)
                    + "；接口字段为：" + String.join(", ", serviceFields);
        }
        return null;
    }

    /**
     * 是否已编写列表行字段映射（静态校验与自动注入对齐）
     */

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