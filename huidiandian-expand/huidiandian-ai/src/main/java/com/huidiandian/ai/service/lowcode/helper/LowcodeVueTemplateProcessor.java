package com.huidiandian.ai.service.lowcode.helper;

import java.util.HashSet;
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
        return normalized;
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
