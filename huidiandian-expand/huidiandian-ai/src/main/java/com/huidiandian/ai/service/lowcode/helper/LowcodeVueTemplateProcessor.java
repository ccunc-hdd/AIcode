package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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

/**
 * Vue Template 规范化辅助类
 * @author huidiandian
 */
@Component
public class LowcodeVueTemplateProcessor {

    private static final Logger log = LoggerFactory.getLogger(LowcodeVueTemplateProcessor.class);

    private static final Pattern FORM_ITEM_WITH_CATEGORY = Pattern.compile(
            "(<el-form-item\\b)([^>]*)(>[\\s\\S]*?data-lc-category-type=\"([^\"]+)\"[\\s\\S]*?</el-form-item>)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern V_MODEL_PATTERN = Pattern.compile(
            "v-model=\"((?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+))\"");

    private static final Pattern LC_DYNAMIC_BLOCK = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)\\s*-->([\\s\\S]*?)<!--\\s*LC_DYNAMIC_END\\s*-->",
            Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;
    @Autowired
    private LowcodeVueComponentReplacer componentReplacer;

    public String normalizeGeneratedTemplate(String template, String originalSource, Map<String, String> fieldMapping,
            String step11Result, String modelTableName) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String normalized = fieldMappingHelper.applyFieldMapping(template, fieldMapping);
        normalized = fixFormFieldBindings(normalized, originalSource);
        normalized = restoreElTabsStructure(normalized, originalSource);
        normalized = ensureElTreeProps(normalized);
        normalized = ensureElTreeSelectProps(normalized, originalSource);
        normalized = syncTableColumnProps(normalized, originalSource, fieldMapping);
        // 仅剥离列表查询区 queryParams/advancedParams 上的 formMode 禁用，保留 form 字段的查看只读
        normalized = stripListQueryFormModeDisabled(normalized);
        normalized = normalized.replaceAll(
                ":path=\"formPagePath(\\.value)?\"",
                ":path=\"getRoutePath(formPagePath)\"");
        // 若 AI 将 div 布局替换为 el-container，记录警告便于排查样式问题
        if (StringUtils.isNotEmpty(originalSource)
                && originalSource.contains("purchase-apply-container")
                && !normalized.contains("purchase-apply-container")
                && normalized.contains("el-container")) {
            log.warn("Generated template replaced original div layout with el-container, styles may not match");
        }
        normalized = componentReplacer.replaceSpecialComponents(normalized, originalSource, step11Result,
                modelTableName, detectDisabledExpr(normalized));
        normalized = componentReplacer.ensureUploadComponentAction(normalized, modelTableName, originalSource);
        normalized = ensureFormViewModeDisabled(normalized);
        normalized = normalizeLegacyHandlerBindings(normalized);
        return normalized;
    }

    /**
     * 将静态页遗留的方法名对齐平台标准契约（submitForm / handleAddXxx 等）。
     */
    public String normalizeLegacyHandlerBindings(String template) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String result = template;
        result = result.replace("@click=\"handleSubmit\"", "@click=\"submitForm\"");
        result = result.replace("@click=\"handleSubmit()\"", "@click=\"submitForm\"");
        Matcher legacySubAdd = Pattern.compile("@click=\"handle([A-Za-z0-9]+)Add\"").matcher(result);
        StringBuffer sb = new StringBuffer();
        while (legacySubAdd.find()) {
            String prefix = legacySubAdd.group(1);
            String cap = Character.toUpperCase(prefix.charAt(0)) + prefix.substring(1);
            legacySubAdd.appendReplacement(sb, Matcher.quoteReplacement("@click=\"handleAdd" + cap + "\""));
        }
        legacySubAdd.appendTail(sb);
        return sb.toString();
    }

    /**
     * 列表页查询区不应绑定 formMode 禁用；详情 form 字段须保留/注入查看只读。
     */
    private String stripListQueryFormModeDisabled(String template) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String result = template;
        String[] tags = {"el-input", "el-select", "el-tree-select", "el-date-picker", "el-slider", "el-input-number"};
        for (String tag : tags) {
            Pattern pattern = Pattern.compile(
                    "<" + tag + "\\b([^>]*v-model=\"(?:queryParams|advancedParams)\\.[^\"]+\"[^>]*)"
                            + "\\s*:disabled=\"formMode === 'view'\"([^>]*>)",
                    Pattern.CASE_INSENSITIVE);
            result = pattern.matcher(result).replaceAll("<" + tag + "$1$2>");
            Pattern patternQuot = Pattern.compile(
                    "<" + tag + "\\b([^>]*v-model=\"(?:queryParams|advancedParams)\\.[^\"]+\"[^>]*)"
                            + "\\s*:disabled=\"formMode === &quot;view&quot;\"([^>]*>)",
                    Pattern.CASE_INSENSITIVE);
            result = patternQuot.matcher(result).replaceAll("<" + tag + "$1$2>");
        }
        return result;
    }

    /**
     * 详情/表单页：为 v-model="form.xxx" 的输入控件注入查看只读。
     */
    public String ensureFormViewModeDisabled(String template) {
        if (StringUtils.isEmpty(template) || !template.contains("v-model=\"form.")) {
            return template;
        }
        String result = template;
        String[] tags = {"el-input", "el-select", "el-tree-select", "el-date-picker", "el-slider", "el-input-number",
                "el-switch"};
        for (String tag : tags) {
            result = injectFormViewDisabledOnTag(result, tag);
        }
        if (!result.contains("v-if=\"formMode !== 'view'\"") && result.contains("handleSubmit")) {
            result = result.replace(
                    "<el-button type=\"primary\" @click=\"handleSubmit\"",
                    "<el-button v-if=\"formMode !== 'view'\" type=\"primary\" @click=\"handleSubmit\"");
            result = result.replace(
                    "<el-button type=\"success\" @click=\"handleSaveDraft\"",
                    "<el-button v-if=\"formMode !== 'view'\" type=\"success\" @click=\"handleSaveDraft\"");
        }
        return result;
    }

    private String injectFormViewDisabledOnTag(String template, String tagName) {
        Pattern pattern = Pattern.compile(
                "<" + tagName + "\\b((?:(?!:disabled)[^>])*)(/?>)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(1);
            if (!attrs.contains("v-model=\"form.")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            if (attrs.contains(":disabled=")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String replacement = "<" + tagName + attrs + " :disabled=\"formMode === 'view'\"" + matcher.group(2);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            log.info("已为 {} 注入查看只读 disabled", tagName);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 根据 data-lc-category-type 及原始模板 prop，修正 AI 误将多个控件绑定到同一 v-model 的问题。
     */
    public String fixFormFieldBindings(String template, String originalSource) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        String tableName = LowcodeVueTextUtil.extractPrimaryTableName(originalSource);
        Map<String, String> originalPropToField = buildOriginalPropToFieldMap(originalSource);
        String result = template;
        Matcher matcher = FORM_ITEM_WITH_CATEGORY.matcher(result);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String categoryType = matcher.group(4);
            String field = resolveFieldFromCategoryType(categoryType, tableName);
            if (StringUtils.isEmpty(field)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String attrs = fixFormItemProp(matcher.group(2), field);
            String inner = fixVModelInBlock(matcher.group(3), field);
            String replacement = matcher.group(1) + attrs + inner;
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        result = sb.toString();
        result = fixFormItemsByOriginalProps(result, originalPropToField);
        result = fixFormItemsByLabel(result, buildOriginalLabelToFieldMap(originalSource));
        result = fixAdvancedSelectByLabel(result);
        return result;
    }

    /**
     * 按原始模板 label→字段映射修正表单区重复 v-model（如计划名称与优先级均绑 form.category_id）。
     */
    private String fixFormItemsByLabel(String template, Map<String, String> labelToField) {
        if (StringUtils.isEmpty(template) || labelToField.isEmpty()) {
            return template;
        }
        Map<String, Long> formVModelUsage = new HashMap<>();
        Matcher usageMatcher = Pattern.compile("v-model=\"form\\.([a-zA-Z0-9_]+)\"").matcher(template);
        while (usageMatcher.find()) {
            formVModelUsage.merge(usageMatcher.group(1), 1L, Long::sum);
        }
        if (formVModelUsage.values().stream().noneMatch(count -> count > 1)) {
            return template;
        }
        Pattern formItemPattern = Pattern.compile(
                "<el-form-item\\s+label=\"([^\"]+)\"([^>]*)>([\\s\\S]*?)</el-form-item>",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = formItemPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String label = matcher.group(1).trim();
            String field = labelToField.get(label);
            if (StringUtils.isEmpty(field)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String attrs = matcher.group(2);
            if (attrs.contains("prop=\"")) {
                attrs = attrs.replaceAll("\\bprop=\"[^\"]+\"", "prop=\"" + field + "\"");
            } else {
                attrs = attrs + " prop=\"" + field + "\"";
            }
            String inner = fixVModelInBlock(matcher.group(3), field);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(
                    "<el-form-item label=\"" + label + "\"" + attrs + ">" + inner + "</el-form-item>"));
            changed = true;
        }
        matcher.appendTail(sb);
        if (changed) {
            log.info("已按 label 修正表单重复 v-model 绑定");
        }
        return changed ? sb.toString() : template;
    }

    private Map<String, String> buildOriginalLabelToFieldMap(String originalSource) {
        Map<String, String> map = new LinkedHashMap<>();
        if (StringUtils.isEmpty(originalSource)) {
            return map;
        }
        Pattern formItemPattern = Pattern.compile(
                "<el-form-item\\b[^>]*\\blabel=\"([^\"]+)\"[^>]*\\bprop=\"([^\"]+)\"[^>]*>([\\s\\S]*?)</el-form-item>",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = formItemPattern.matcher(originalSource);
        while (matcher.find()) {
            String label = matcher.group(1).trim();
            String prop = matcher.group(2);
            Matcher vModelMatcher = V_MODEL_PATTERN.matcher(matcher.group(3));
            if (vModelMatcher.find()) {
                map.putIfAbsent(label, vModelMatcher.group(2));
            } else {
                map.putIfAbsent(label, prop);
            }
        }
        return map;
    }

    /**
     * 高级查询等无 prop 的表单项：按 label + 选项变量修正重复 v-model（如优先级/审核状态均绑到 lc_gzjh）。
     */
    public String fixAdvancedSelectByLabel(String template) {
        if (StringUtils.isEmpty(template) || !template.contains("advancedParams.")) {
            return template;
        }
        Pattern formItemPattern = Pattern.compile(
                "<el-form-item\\s+label=\"([^\"]+)\"([^>]*)>([\\s\\S]*?)</el-form-item>",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = formItemPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String label = matcher.group(1);
            String inner = matcher.group(3);
            String field = resolveAdvancedSelectField(label, inner);
            if (StringUtils.isEmpty(field)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String fixedInner = fixVModelInBlock(inner, field);
            if (!fixedInner.equals(inner)) {
                changed = true;
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(
                    "<el-form-item label=\"" + label + "\"" + matcher.group(2) + ">" + fixedInner + "</el-form-item>"));
        }
        matcher.appendTail(sb);
        if (changed) {
            log.info("已按 label 修正高级查询下拉 v-model 重复绑定");
        }
        return changed ? sb.toString() : template;
    }

    private String resolveAdvancedSelectField(String label, String inner) {
        if (!inner.contains("el-select") || !inner.contains("advancedParams.")) {
            return null;
        }
        if ((label.contains("优先级") || label.contains("优先"))
                && (inner.contains("priorityOptions") || inner.contains("category_id")
                        || inner.contains("lc_gzjh_category_id"))) {
            return "category_id";
        }
        if ((label.contains("审核状态") || (label.contains("状态") && inner.contains("statusOptions")))
                && (inner.contains("statusOptions") || inner.contains("shzt")
                        || inner.contains("lc_gzjh_shzt"))) {
            return "shzt";
        }
        return null;
    }

    /**
     * 将游离在 el-tabs 外的 LC_DYNAMIC 区块移回原始页签内。
     */
    public String restoreElTabsStructure(String template, String originalSource) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(originalSource)
                || !originalSource.contains("<el-tabs") || !template.contains("<el-tabs")) {
            return template;
        }
        Map<String, String> blockToTab = mapDynamicBlocksToTabPane(originalSource);
        if (blockToTab.isEmpty()) {
            return template;
        }
        String result = template;
        List<String[]> blocksToMove = new ArrayList<>();
        for (Map.Entry<String, String> entry : blockToTab.entrySet()) {
            String blockId = entry.getKey();
            String tabName = entry.getValue();
            Pattern blockPattern = Pattern.compile(
                    "<!--\\s*LC_DYNAMIC_START:\\s*" + Pattern.quote(blockId) + "\\s*-->[\\s\\S]*?<!--\\s*LC_DYNAMIC_END\\s*-->",
                    Pattern.CASE_INSENSITIVE);
            Matcher blockMatcher = blockPattern.matcher(result);
            if (!blockMatcher.find()) {
                continue;
            }
            String blockContent = blockMatcher.group(0);
            if (isInsideTabPane(result, blockMatcher.start(), tabName)) {
                continue;
            }
            blocksToMove.add(new String[] { blockContent, tabName, blockId });
        }
        for (String[] move : blocksToMove) {
            result = result.replaceFirst(Pattern.quote(move[0]), "");
            result = insertIntoTabPane(result, move[1], move[0]);
            log.info("已将 LC_DYNAMIC 区块 {} 移回页签 {}", move[2], move[1]);
        }
        return result;
    }

    private Map<String, String> buildOriginalPropToFieldMap(String originalSource) {
        Map<String, String> map = new LinkedHashMap<>();
        if (StringUtils.isEmpty(originalSource)) {
            return map;
        }
        Pattern formItemPattern = Pattern.compile(
                "<el-form-item\\b[^>]*\\bprop=\"([^\"]+)\"[^>]*>([\\s\\S]*?)</el-form-item>",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = formItemPattern.matcher(originalSource);
        while (matcher.find()) {
            String prop = matcher.group(1);
            Matcher vModelMatcher = V_MODEL_PATTERN.matcher(matcher.group(2));
            if (vModelMatcher.find()) {
                map.putIfAbsent(prop, vModelMatcher.group(2));
            }
        }
        return map;
    }

    private String resolveFieldFromCategoryType(String categoryType, String tableName) {
        if (StringUtils.isEmpty(categoryType)) {
            return null;
        }
        if (StringUtils.isNotEmpty(tableName) && categoryType.startsWith(tableName + "_")) {
            return categoryType.substring(tableName.length() + 1);
        }
        int idx = categoryType.indexOf('_');
        if (idx >= 0 && idx < categoryType.length() - 1) {
            return categoryType.substring(idx + 1);
        }
        return null;
    }

    private String fixFormItemProp(String attrs, String field) {
        if (attrs.contains("prop=\"")) {
            return attrs.replaceAll("\\bprop=\"[^\"]+\"", "prop=\"" + field + "\"");
        }
        return attrs + " prop=\"" + field + "\"";
    }

    private String fixVModelInBlock(String block, String field) {
        Matcher matcher = V_MODEL_PATTERN.matcher(block);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String prefix = matcher.group(1);
            int dot = prefix.lastIndexOf('.');
            String model = dot > 0 ? prefix.substring(0, dot) : "form";
            matcher.appendReplacement(sb, Matcher.quoteReplacement("v-model=\"" + model + "." + field + "\""));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String fixFormItemsByOriginalProps(String template, Map<String, String> originalPropToField) {
        if (originalPropToField.isEmpty()) {
            return template;
        }
        Map<String, Long> vModelUsage = new HashMap<>();
        Matcher usageMatcher = V_MODEL_PATTERN.matcher(template);
        while (usageMatcher.find()) {
            vModelUsage.merge(usageMatcher.group(2), 1L, Long::sum);
        }
        boolean hasDuplicateBinding = vModelUsage.values().stream().anyMatch(count -> count > 1);
        if (!hasDuplicateBinding) {
            return template;
        }
        Pattern formItemPattern = Pattern.compile(
                "(<el-form-item\\b)([^>]*\\bprop=\"([^\"]+)\"[^>]*)(>[\\s\\S]*?</el-form-item>)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = formItemPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String prop = matcher.group(3);
            String field = originalPropToField.get(prop);
            if (StringUtils.isEmpty(field)) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String inner = fixVModelInBlock(matcher.group(4), field);
            String replacement = matcher.group(1) + matcher.group(2) + inner;
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private Map<String, String> mapDynamicBlocksToTabPane(String source) {
        Map<String, String> map = new LinkedHashMap<>();
        Matcher blockMatcher = LC_DYNAMIC_BLOCK.matcher(source);
        while (blockMatcher.find()) {
            String blockId = blockMatcher.group(1);
            String tabName = findEnclosingTabPaneName(source, blockMatcher.start());
            if (StringUtils.isNotEmpty(tabName)) {
                map.put(blockId, tabName);
            }
        }
        return map;
    }

    private String findEnclosingTabPaneName(String source, int pos) {
        String before = source.substring(0, pos);
        Pattern tabEventPattern = Pattern.compile("<el-tab-pane\\b[^>]*\\bname=\"([^\"]+)\"[^>]*/?>|</el-tab-pane>",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = tabEventPattern.matcher(before);
        String currentTab = null;
        while (matcher.find()) {
            String token = matcher.group();
            if (token.toLowerCase().startsWith("</el-tab-pane")) {
                currentTab = null;
            } else {
                currentTab = matcher.group(1);
            }
        }
        return currentTab;
    }

    private boolean isInsideTabPane(String template, int pos, String tabName) {
        String before = template.substring(0, pos);
        int tabsOpen = LowcodeVueTextUtil.countOccurrences(before.toLowerCase(), "<el-tabs");
        int tabsClose = LowcodeVueTextUtil.countOccurrences(before.toLowerCase(), "</el-tabs>");
        if (tabsOpen <= tabsClose) {
            return false;
        }
        return tabName.equals(findEnclosingTabPaneName(template, pos));
    }

    private String insertIntoTabPane(String template, String tabName, String blockContent) {
        Pattern tabPanePattern = Pattern.compile(
                "(<el-tab-pane\\b[^>]*\\bname=\"" + Pattern.quote(tabName) + "\"[^>]*>)([\\s\\S]*?)(</el-tab-pane>)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = tabPanePattern.matcher(template);
        if (!matcher.find()) {
            Pattern selfClosingPattern = Pattern.compile(
                    "<el-tab-pane\\b([^>]*\\bname=\"" + Pattern.quote(tabName) + "\"[^>]*)\\s*/>",
                    Pattern.CASE_INSENSITIVE);
            Matcher selfMatcher = selfClosingPattern.matcher(template);
            if (selfMatcher.find()) {
                String replacement = "<el-tab-pane" + selfMatcher.group(1) + ">\n" + blockContent + "\n</el-tab-pane>";
                return template.substring(0, selfMatcher.start()) + replacement + template.substring(selfMatcher.end());
            }
            return template;
        }
        String replacement = matcher.group(1) + matcher.group(2) + "\n" + blockContent + "\n" + matcher.group(3);
        return template.substring(0, matcher.start()) + replacement + template.substring(matcher.end());
    }

    private String detectDisabledExpr(String template) {
        if (StringUtils.isEmpty(template)) {
            return "formMode === 'view'";
        }
        if (template.contains(":disabled=\"isReadOnly\"") || template.contains(":disabled=\"isReadOnly.value\"")) {
            return "isReadOnly";
        }
        if (template.contains(":disabled=\"isView\"") || template.contains(":disabled=\"isView.value\"")) {
            return "isView";
        }
        return "formMode === 'view'";
    }

    /**
     * 将 AI 模板中错误的 Mock 列名 prop 还原为原始模板中的物理列名
     */

    public String fixStaticOptionsInTemplate(String template, String script) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        Pattern selectPattern = Pattern.compile(
                "(<el-select\\b[^>]*v-model=\"(?:queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"[^>]*>)([\\s\\S]*?)(</el-select>)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = selectPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String field = matcher.group(2);
            String inner = matcher.group(3);
            if (inner.contains("v-for=")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String optionsVar = resolveOptionsVarName(template, field, field);
            if (!script.contains(optionsVar) && !script.contains(LowcodeVueTextUtil.toCamelCase(field) + "Options")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String actualVar = script.contains("const " + optionsVar) || script.contains(optionsVar + " = ref")
                    ? optionsVar : LowcodeVueTextUtil.toCamelCase(field) + "Options";
            String replacement = matcher.group(1)
                    + "\n    <el-option v-for=\"item in " + actualVar + "\" :key=\"item.id\" :label=\"item.name || item.label || item.deptName\" :value=\"item.id\" />"
                    + matcher.group(4);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 修正 AI 生成脚本中的常见平台兼容性问题
     */

    public String syncTableColumnProps(String template, String originalSource, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(originalSource)) {
            return template;
        }
        Set<String> originalProps = new HashSet<>();
        Pattern propPattern = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
        Matcher propMatcher = propPattern.matcher(originalSource);
        while (propMatcher.find()) {
            originalProps.add(propMatcher.group(1));
        }
        String result = template;
        if (fieldMapping != null && !fieldMapping.isEmpty()) {
            for (Map.Entry<String, String> entry : fieldMapping.entrySet()) {
                String mockProp = entry.getKey();
                String physicalProp = entry.getValue();
                if (originalProps.contains(physicalProp) && result.contains("prop=\"" + mockProp + "\"")) {
                    result = result.replace("prop=\"" + mockProp + "\"", "prop=\"" + physicalProp + "\"");
                    result = result.replace("scope.row." + mockProp, "scope.row." + physicalProp);
                }
            }
        }
        return result;
    }

    /**
     * 为 el-tree 补全 props 映射（通用分类树节点字段为 name/id，非默认 label）
     */

    public String ensureElTreeProps(String template) {
        Pattern treePattern = Pattern.compile("<el-tree\\b([^>/]*)(/?>)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = treePattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(1);
            String closing = matcher.group(2);
            if (!attrs.contains(":props") && !attrs.contains("props=")) {
                matcher.appendReplacement(sb,
                        Matcher.quoteReplacement("<el-tree" + attrs + " :props=\"{ label: 'name', children: 'children' }\"" + closing));
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 为 el-tree-select 补全 props 映射。
     * 通用分类树节点字段为 name/id；部门树接口返回 label/id（TreeSelect 结构）。
     */

    public String ensureElTreeSelectProps(String template, String originalSource) {
        Pattern treeSelectPattern = Pattern.compile("<el-tree-select\\b([^>/]*)(/?>)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = treeSelectPattern.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String attrs = matcher.group(1);
            String closing = matcher.group(2);
            if (attrs.contains(":props") || attrs.contains("props=")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            boolean isDeptTree = attrs.contains("deptTree")
                    || attrs.contains("deptOptions")
                    || attrs.contains("DeptTree")
                    || attrs.contains("DeptOptions")
                    || isDeptTreeSelectContext(originalSource, attrs);
            String propsExpr = isDeptTree
                    ? ":props=\"{ label: 'label', value: 'id', children: 'children' }\""
                    : ":props=\"{ label: 'name', value: 'id', children: 'children' }\"";
            matcher.appendReplacement(sb,
                    Matcher.quoteReplacement("<el-tree-select" + attrs + " " + propsExpr + closing));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public boolean isDeptTreeSelectContext(String source, String treeSelectAttrs) {
        if (StringUtils.isEmpty(source)) {
            return false;
        }
        Pattern dataPattern = Pattern.compile(":data=\"([a-zA-Z0-9_]+)\"");
        Matcher dataMatcher = dataPattern.matcher(treeSelectAttrs);
        if (dataMatcher.find()) {
            String dataVar = dataMatcher.group(1);
            return source.contains("/system/user/deptTree") && source.contains(dataVar);
        }
        return source.contains("data-lc-table=\"sys_dept\"")
                || source.contains("data-lc-desc=\"申请部门\"")
                || source.contains("data-lc-desc=\"所属部门\"");
    }

    /**
     * 修正 AI 生成脚本中树节点展示字段映射错误。
     * 部门树 /system/user/deptTree 返回 label 字段，通用分类树返回 name 字段。
     */
    public String resolveOptionsVarName(String source, String rawField, String physicalField) {
        Pattern vforNearField = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(rawField) + "\"[\\s\\S]{0,600}?v-for=\"\\w+ in ([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        Matcher m = vforNearField.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        Pattern vforNearPhysical = Pattern.compile(
                "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(physicalField) + "\"[\\s\\S]{0,600}?v-for=\"\\w+ in ([a-zA-Z0-9_]+)\"",
                Pattern.CASE_INSENSITIVE);
        m = vforNearPhysical.matcher(source);
        if (m.find()) {
            return m.group(1);
        }
        return LowcodeVueTextUtil.toCamelCase(physicalField) + "Options";
    }
}
