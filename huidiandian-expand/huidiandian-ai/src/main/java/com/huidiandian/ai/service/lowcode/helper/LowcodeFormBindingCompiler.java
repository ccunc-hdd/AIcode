package com.huidiandian.ai.service.lowcode.helper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * 根据 AI 表单字段绑定 + 模型元数据，用 sfc-generator 规则注入表单项组件代码。
 */
@Component
public class LowcodeFormBindingCompiler {

    private static final Logger log = LoggerFactory.getLogger(LowcodeFormBindingCompiler.class);

    private static final Pattern LC_DYNAMIC_BLOCK = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)\\s*-->[\\s\\S]*?<!--\\s*LC_DYNAMIC_END\\s*-->",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern FORM_ITEM_BY_PROP = Pattern.compile(
            "(<el-form-item\\b[^>]*\\bprop=\"([^\"]+)\"[^>]*>)([\\s\\S]*?)(</el-form-item>)",
            Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeFormBindingParser bindingParser;

    @Autowired
    private LowcodeSfcFormItemGenerator formItemGenerator;

    @Autowired
    private ISysLcModelService modelService;

    public String injectGeneratedFormItems(String template, String bindingsContent, SysLcPageSource source) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(bindingsContent)) {
            return template;
        }
        List<LowcodeFormFieldBinding> bindings = bindingParser.parse(bindingsContent);
        if (bindings.isEmpty()) {
            return template;
        }
        String defaultTable = resolveDefaultTable(source, template);
        String result = template;
        int replaced = 0;
        for (LowcodeFormFieldBinding binding : bindings) {
            String tableName = StringUtils.isNotEmpty(binding.getTableName())
                    ? binding.getTableName() : defaultTable;
            SysLcModelColumn column = resolveColumn(tableName, binding.getColumnName(), source);
            if (column == null) {
                log.warn("表单字段绑定跳过：未找到列 {}.{}", tableName, binding.getColumnName());
                continue;
            }
            String generated = StringUtils.isNotEmpty(binding.getMarkerId())
                    ? formItemGenerator.buildLcDynamicFormItemBlock(binding.getMarkerId(), column, tableName,
                            binding.getSpan())
                    : formItemGenerator.buildFormItemHtml(column, tableName, binding.getSpan());
            if (StringUtils.isNotEmpty(binding.getMarkerId())
                    && replaceLcDynamicBlock(result, binding.getMarkerId())) {
                result = replaceLcDynamicBlockResult(result, binding.getMarkerId(), generated);
                replaced++;
                continue;
            }
            String byProp = replaceFormItemInner(result, binding.getColumnName(), column, tableName, binding.getSpan());
            if (!result.equals(byProp)) {
                result = byProp;
                replaced++;
            }
        }
        if (replaced > 0) {
            log.info("sfc-generator 表单注入完成，共替换 {} 个表单项", replaced);
        }
        return result;
    }

    private SysLcModelColumn resolveColumn(String tableName, String columnName, SysLcPageSource source) {
        SysLcModelTable table = null;
        if (StringUtils.isNotEmpty(tableName)) {
            table = modelService.getModelTableByTableName(tableName);
        }
        if (table == null && source != null && source.getModelId() != null) {
            table = modelService.getModelTableById(source.getModelId());
        }
        if (table == null) {
            return null;
        }
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
        if (columns == null) {
            return null;
        }
        for (SysLcModelColumn column : columns) {
            if (columnName.equals(column.getColumnName())) {
                return column;
            }
        }
        return null;
    }

    private String resolveDefaultTable(SysLcPageSource source, String template) {
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            return source.getModelTableName();
        }
        Matcher matcher = Pattern.compile("data-lc-table=\"([a-zA-Z0-9_]+)\"").matcher(template);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private boolean replaceLcDynamicBlock(String template, String markerId) {
        Pattern pattern = Pattern.compile(
                "<!--\\s*LC_DYNAMIC_START:\\s*" + Pattern.quote(markerId) + "\\s*-->[\\s\\S]*?<!--\\s*LC_DYNAMIC_END\\s*-->",
                Pattern.CASE_INSENSITIVE);
        return pattern.matcher(template).find();
    }

    private String replaceLcDynamicBlockResult(String template, String markerId, String replacement) {
        Pattern pattern = Pattern.compile(
                "<!--\\s*LC_DYNAMIC_START:\\s*" + Pattern.quote(markerId) + "\\s*-->[\\s\\S]*?<!--\\s*LC_DYNAMIC_END\\s*-->",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(template);
        if (!matcher.find()) {
            return template;
        }
        return matcher.replaceFirst(Matcher.quoteReplacement(replacement));
    }

    private String replaceFormItemInner(String template, String columnName, SysLcModelColumn column,
            String tableName, Integer span) {
        Matcher matcher = FORM_ITEM_BY_PROP.matcher(template);
        StringBuffer sb = new StringBuffer();
        boolean found = false;
        while (matcher.find()) {
            if (!columnName.equals(matcher.group(2))) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String attrs = matcher.group(1);
            String inner = formItemGenerator.mapToElementTag(column, tableName);
            String replacement = attrs + "\n              " + inner + "\n            " + matcher.group(4);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            found = true;
        }
        matcher.appendTail(sb);
        return found ? sb.toString() : template;
    }

    /**
     * 从静态页 LC_DYNAMIC 标记自动推导字段绑定（AI 输出为空时的兜底）。
     */
    public List<LowcodeFormFieldBinding> deriveBindingsFromTemplate(String template, String defaultTable) {
        Map<String, LowcodeFormFieldBinding> bindings = new HashMap<>();
        if (StringUtils.isEmpty(template)) {
            return List.of();
        }
        Matcher blockMatcher = LC_DYNAMIC_BLOCK.matcher(template);
        while (blockMatcher.find()) {
            String markerId = blockMatcher.group(1);
            String block = blockMatcher.group(0);
            if (!markerId.startsWith("relate_") && !markerId.startsWith("tree_")) {
                continue;
            }
            Matcher propMatcher = Pattern.compile("\\bprop=\"([^\"]+)\"").matcher(block);
            if (!propMatcher.find()) {
                continue;
            }
            LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
            binding.setMarkerId(markerId);
            binding.setColumnName(propMatcher.group(1));
            binding.setTableName(extractAttr(block, "data-lc-table", defaultTable));
            bindings.putIfAbsent(markerId, binding);
        }
        Matcher formItemMatcher = FORM_ITEM_BY_PROP.matcher(template);
        while (formItemMatcher.find()) {
            String prop = formItemMatcher.group(2);
            if (bindings.values().stream().anyMatch(b -> prop.equals(b.getColumnName()))) {
                continue;
            }
            LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
            binding.setColumnName(prop);
            binding.setTableName(defaultTable);
            bindings.putIfAbsent("prop_" + prop, binding);
        }
        return List.copyOf(bindings.values());
    }

    private String extractAttr(String block, String attr, String defaultValue) {
        Matcher matcher = Pattern.compile(attr + "=\"([^\"]+)\"").matcher(block);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return defaultValue;
    }
}
