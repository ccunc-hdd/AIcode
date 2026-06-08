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
        // 列表页查询区/工具栏/表格不应绑定 formMode 禁用（formMode 仅用于表单页/弹窗内控件）
        normalized = normalized.replace(":disabled=\"formMode === 'view'\"", "");
        normalized = normalized.replace(":disabled=\"formMode === &quot;view&quot;\"", "");
        normalized = normalized.replace("v-if=\"formMode !== 'view'\"", "");
        normalized = normalized.replace("v-if=\"formMode !== &quot;view&quot;\"", "");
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
        return normalized;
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
        return result;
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
