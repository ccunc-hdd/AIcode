package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键转换各步骤 Prompt 程序化上下文注入（pageType、prop 清单、categoryType、Script 符号表等）。
 */
@Component
public class LowcodePromptContextInjector {

    private static final Pattern REF_DECL = Pattern.compile("\\bconst\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*ref\\s*\\(");
    private static final Pattern REACTIVE_DECL = Pattern.compile("\\bconst\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*reactive\\s*\\(");
    private static final Pattern COMPUTED_DECL = Pattern.compile("\\bconst\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*computed\\s*\\(");
    private static final Pattern FUNCTION_DECL = Pattern.compile(
            "(?:async\\s+)?function\\s+([a-zA-Z_$][\\w$]*)\\s*\\(|const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*(?:async\\s*)?\\(");

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    /**
     * 步骤 1.1：注入 mapping_json 骨架与平台预扫描结果。
     */
    public String buildAnalysisEnhancement(SysLcPageSource source, String vueSource) {
        if (source == null) {
            return "";
        }
        String safeVue = vueSource != null ? vueSource : "";
        String pageType = pageContextHelper.resolvePageTypeCode(source, safeVue);
        int tabCount = LowcodeTabContextHelper.countTabPanes(safeVue);
        Set<String> listProps = pageFieldHelper.extractMainListTableProps(safeVue);
        String mainTable = StringUtils.isNotEmpty(source.getModelTableName())
                ? source.getModelTableName()
                : "lc_xxx";

        StringBuilder sb = new StringBuilder();
        sb.append("\n\n【平台预生成 mapping_json 契约 - 必须严格遵守】\n");
        sb.append("- pageType 必须且只能为：`").append(pageType).append("`（")
                .append(pageContextHelper.resolvePageTypeLabel(source, safeVue)).append("）\n");
        sb.append("- tabCount 必须且只能为：`").append(tabCount).append("`\n");
        sb.append("- tableName 主表建议：`").append(mainTable).append("`\n");

        if (!listProps.isEmpty()) {
            sb.append("- listAliasMappings 必须为以下每一列填写一行，且 selectAlias 与 prop 同名：\n");
            for (String prop : listProps) {
                sb.append("  · prop=`").append(prop).append("`, selectAlias=`").append(prop)
                        .append("`, physical=`").append(prop).append("`\n");
            }
            sb.append("- 第 2.2 Markdown 对照表行数必须等于 ").append(listProps.size()).append(" 行\n");
        }

        sb.append("\n<mapping_json> 必须包含以下扩展字段（在原有字段基础上补全）：\n");
        sb.append("```json\n");
        sb.append(buildMappingJsonTemplate(pageType, tabCount, mainTable, listProps));
        sb.append("\n```\n");
        return sb.toString();
    }

    /**
     * 步骤 4/5：注入页面类型、主列表 prop、categoryType 字面量表。
     */
    public String buildScriptStepEnhancement(SysLcPageSource source, String vueSource, String step11Result,
            String formPagePath) {
        if (source == null) {
            return "";
        }
        String safeVue = vueSource != null ? vueSource : "";
        StringBuilder sb = new StringBuilder();
        sb.append("\n\n【平台注入：步骤 4/5 强制执行上下文】\n");
        sb.append("- pageType = `").append(pageContextHelper.resolvePageTypeCode(source, safeVue)).append("`\n");
        sb.append("- 页面类型说明：").append(pageContextHelper.resolvePageTypeLabel(source, safeVue)).append("\n");
        if (StringUtils.isNotEmpty(formPagePath)) {
            sb.append("- formPagePath 必须初始化为：`").append(formPagePath).append("`\n");
        }
        if (StringUtils.isNotEmpty(source.getModelTableName())) {
            sb.append("- tableName 主表：`").append(source.getModelTableName()).append("`\n");
        }

        Set<String> listProps = pageFieldHelper.extractMainListTableProps(safeVue);
        if (!listProps.isEmpty()) {
            sb.append("- 主列表 el-table-column prop（getList 返回字段须逐列对齐）：")
                    .append(String.join(", ", listProps)).append("\n");
        }

        Map<String, String> categoryTypes = analysisValidator.extractCategoryTypeMap(step11Result);
        if (!categoryTypes.isEmpty()) {
            sb.append("- categoryType 字面量表（调用 /system/categoryTree/tree 时照抄，禁止 Mock 名）：\n");
            categoryTypes.forEach((control, catType) -> sb.append("  · ").append(control)
                    .append(" → '").append(catType).append("'\n"));
        }

        JSONObject mappingJson = analysisValidator.extractMappingJson(step11Result);
        if (mappingJson != null) {
            JSONArray listAliases = analysisValidator.safeGetMappingArray(mappingJson, "listAliasMappings");
            if (listAliases != null && !listAliases.isEmpty()) {
                sb.append("- listAliasMappings（步骤 1.1 权威对照，禁止 mapListRowFields 臆造映射）：\n");
                for (int i = 0; i < listAliases.size(); i++) {
                    JSONObject item = analysisValidator.safeGetMappingObject(listAliases, i);
                    if (item == null) {
                        continue;
                    }
                    sb.append("  · prop=").append(item.getString("prop"))
                            .append(" ↔ selectAlias=").append(item.getString("selectAlias")).append("\n");
                }
            }
        }
        return sb.toString();
    }

    /**
     * 步骤 6：从 Script 提取符号表，供 Template 绑定对齐。
     */
    public String buildTemplateStepEnhancement(String script) {
        if (StringUtils.isEmpty(script)) {
            return "";
        }
        Set<String> refs = extractDeclarations(REF_DECL, script);
        Set<String> reactives = extractDeclarations(REACTIVE_DECL, script);
        Set<String> computeds = extractDeclarations(COMPUTED_DECL, script);
        Set<String> functions = extractFunctionNames(script);

        StringBuilder sb = new StringBuilder();
        sb.append("\n\n【平台注入：Script 已声明符号表 - Template 绑定必须一致】\n");
        if (!refs.isEmpty()) {
            sb.append("- ref 变量：").append(String.join(", ", refs)).append("\n");
        }
        if (!reactives.isEmpty()) {
            sb.append("- reactive 变量：").append(String.join(", ", reactives)).append("\n");
        }
        if (!computeds.isEmpty()) {
            sb.append("- computed 变量：").append(String.join(", ", computeds)).append("\n");
        }
        if (!functions.isEmpty()) {
            sb.append("- 方法/函数：").append(String.join(", ", functions)).append("\n");
        }
        sb.append("- Template 中 v-for=\"item in xxxOptions\" 的 xxxOptions 必须出现在上述 ref 列表中\n");
        sb.append("- el-table :data 须绑定 dataList 或 Script 中的子表列表变量（如 itemList、auditLogs）\n");
        return sb.toString();
    }

    private String buildMappingJsonTemplate(String pageType, int tabCount, String mainTable, Set<String> listProps) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"pageType\": \"").append(pageType).append("\",\n");
        json.append("  \"tableName\": \"").append(mainTable).append("\",\n");
        json.append("  \"tabCount\": ").append(tabCount).append(",\n");
        json.append("  \"listAliasMappings\": [\n");
        List<String> aliasLines = new ArrayList<>();
        for (String prop : listProps) {
            aliasLines.add("    { \"serviceCode\": \"api_get_list_xxx\", \"prop\": \"" + prop
                    + "\", \"selectAlias\": \"" + prop + "\", \"physical\": \"" + prop + "\" }");
        }
        if (aliasLines.isEmpty()) {
            json.append("  ],\n");
        } else {
            json.append(String.join(",\n", aliasLines)).append("\n  ],\n");
        }
        json.append("  \"refreshPlan\": [\n");
        json.append("    { \"trigger\": \"dialog_close\", \"methods\": [\"getList\"] },\n");
        json.append("    { \"trigger\": \"delete_success\", \"methods\": [\"getList\"] },\n");
        json.append("    { \"trigger\": \"form_save_success\", \"methods\": [\"getList\", \"getDetail\"] }\n");
        json.append("  ],\n");
        json.append("  \"services\": [...],\n");
        json.append("  \"fieldMappings\": [...],\n");
        json.append("  \"categoryTypes\": [...]\n");
        json.append("}");
        return json.toString();
    }

    private Set<String> extractDeclarations(Pattern pattern, String script) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = pattern.matcher(script);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private Set<String> extractFunctionNames(String script) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = FUNCTION_DECL.matcher(script);
        while (matcher.find()) {
            String name = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            if (StringUtils.isNotEmpty(name) && !isReservedName(name)) {
                names.add(name);
            }
        }
        String[] coreMethods = {
                "getList", "getDetail", "submitForm", "handleDialogClose", "handleFormSuccess",
                "openDialog", "getRoutePath", "handleDelete", "handleQuery", "handleReset",
                "getUploadAction", "loadAuditLogs", "getItemList", "getDictLabel"
        };
        for (String method : coreMethods) {
            if (script.contains(method)) {
                names.add(method);
            }
        }
        return names;
    }

    private boolean isReservedName(String name) {
        return "if".equals(name) || "for".equals(name) || "while".equals(name);
    }
}
