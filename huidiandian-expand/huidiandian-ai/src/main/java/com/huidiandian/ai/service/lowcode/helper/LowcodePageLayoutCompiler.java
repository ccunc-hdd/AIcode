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

import com.huidiandian.ai.service.lowcode.helper.LowcodePageLayoutDescriptor.LowcodeFormBlockBinding;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 根据页面布局描述符 + 模型元数据，注入 sfc-generator 生成的表单组件与默认列表表格。
 */
@Component
public class LowcodePageLayoutCompiler {

    private static final Logger log = LoggerFactory.getLogger(LowcodePageLayoutCompiler.class);

    private static final Pattern LC_DYNAMIC_BLOCK = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)\\s*-->[\\s\\S]*?<!--\\s*LC_DYNAMIC_END\\s*-->",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern FORM_ITEM_SHELL = Pattern.compile(
            "(<el-form-item\\b[^>]*\\bprop=\"([^\"]+)\"[^>]*>)([\\s\\S]*?)(</el-form-item>)",
            Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodePageLayoutParser layoutParser;

    @Autowired
    private LowcodeSfcFormItemGenerator formItemGenerator;

    @Autowired
    private LowcodeSfcListGenerator listGenerator;

    @Autowired
    private ISysLcModelService modelService;

    public String injectGeneratedLayout(String template, String layoutContent, SysLcPageSource source) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(layoutContent)) {
            return template;
        }
        LowcodePageLayoutDescriptor layout = layoutParser.parse(layoutContent);
        if (layout.getFormBlocks().isEmpty() && layout.getListBlocks().isEmpty()) {
            return template;
        }
        String defaultTable = resolveDefaultTable(source, template);
        String result = injectSfcPlaceholders(template, layout, source);
        int formCount = 0;
        int listCount = 0;

        for (LowcodeFormBlockBinding block : layout.getFormBlocks()) {
            String tableName = StringUtils.isNotEmpty(block.getTableName()) ? block.getTableName() : defaultTable;
            for (LowcodeFormFieldBinding field : block.getFields()) {
                if (StringUtils.isEmpty(field.getTableName())) {
                    field.setTableName(tableName);
                }
                SysLcModelColumn column = resolveColumn(field.getTableName(), field.getColumnName(), source);
                if (column == null) {
                    log.warn("表单字段跳过：{}.{}", field.getTableName(), field.getColumnName());
                    continue;
                }
                String generated = StringUtils.isNotEmpty(field.getMarkerId())
                        ? formItemGenerator.buildLcDynamicFormItemBlock(field.getMarkerId(), column,
                                field.getTableName(), field.getSpan())
                        : formItemGenerator.buildFormItemHtml(column, field.getTableName(), field.getSpan());
                if (StringUtils.isNotEmpty(field.getMarkerId()) && hasLcBlock(result, field.getMarkerId())) {
                    result = replaceLcBlock(result, field.getMarkerId(), generated);
                    formCount++;
                } else {
                    String replaced = replaceFormItemInner(result, field.getColumnName(), column, field.getTableName());
                    if (!result.equals(replaced)) {
                        result = replaced;
                        formCount++;
                    }
                }
            }
        }

        for (LowcodeListBlockBinding listBlock : layout.getListBlocks()) {
            if (listBlock.getUseDefault() != null && !listBlock.getUseDefault()) {
                continue;
            }
            String tableName = StringUtils.isNotEmpty(listBlock.getTableName())
                    ? listBlock.getTableName() : defaultTable;
            SysLcModelTable table = resolveTable(tableName, source);
            if (table == null) {
                log.warn("列表区块跳过：未找到表 {}", tableName);
                continue;
            }
            List<SysLcModelColumn> columns = modelService.selectModelColumnList(table.getId());
            String markerId = StringUtils.isNotEmpty(listBlock.getMarkerId())
                    ? listBlock.getMarkerId() : "table_" + tableName;
            String generated = listGenerator.buildLcDynamicListBlock(markerId, table, columns);
            if (hasLcBlock(result, markerId)) {
                result = replaceLcBlock(result, markerId, generated);
                listCount++;
            }
        }

        if (formCount > 0 || listCount > 0) {
            log.info("sfc-generator 布局注入完成：表单 {} 项，列表 {} 块", formCount, listCount);
        }
        return result;
    }

    public LowcodePageLayoutDescriptor deriveFromTemplate(String template, String defaultTable) {
        LowcodePageLayoutDescriptor layout = new LowcodePageLayoutDescriptor();
        if (StringUtils.isEmpty(template)) {
            return layout;
        }
        LowcodeFormBlockBinding formBlock = new LowcodeFormBlockBinding();
        formBlock.setTableName(defaultTable);
        Map<String, LowcodeFormFieldBinding> formFields = new HashMap<>();

        Matcher blockMatcher = LC_DYNAMIC_BLOCK.matcher(template);
        while (blockMatcher.find()) {
            String markerId = blockMatcher.group(1);
            String block = blockMatcher.group(0);
            if (markerId.startsWith("table_") || markerId.startsWith("list_")) {
                LowcodeListBlockBinding listBinding = new LowcodeListBlockBinding();
                listBinding.setMarkerId(markerId);
                listBinding.setTableName(extractAttr(block, "data-lc-table", defaultTable));
                listBinding.setUseDefault(true);
                layout.getListBlocks().add(listBinding);
                continue;
            }
            if (block.contains("data-lc-type=\"table\"") || block.contains("data-lc-type=\"list\"")) {
                LowcodeListBlockBinding listBinding = new LowcodeListBlockBinding();
                listBinding.setMarkerId(markerId);
                listBinding.setTableName(extractAttr(block, "data-lc-table", defaultTable));
                listBinding.setUseDefault(true);
                layout.getListBlocks().add(listBinding);
                continue;
            }
            Matcher propMatcher = Pattern.compile("\\bprop=\"([^\"]+)\"").matcher(block);
            if (propMatcher.find()) {
                LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
                binding.setMarkerId(markerId);
                binding.setColumnName(propMatcher.group(1));
                binding.setTableName(extractAttr(block, "data-lc-table", defaultTable));
                formFields.putIfAbsent(markerId, binding);
            }
        }

        Matcher formItemMatcher = FORM_ITEM_SHELL.matcher(template);
        while (formItemMatcher.find()) {
            String prop = formItemMatcher.group(2);
            if (formFields.values().stream().anyMatch(f -> prop.equals(f.getColumnName()))) {
                continue;
            }
            LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
            binding.setColumnName(prop);
            binding.setTableName(defaultTable);
            formFields.putIfAbsent("prop_" + prop, binding);
        }
        formBlock.setFields(List.copyOf(formFields.values()));
        if (!formBlock.getFields().isEmpty()) {
            layout.getFormBlocks().add(formBlock);
        }
        return layout;
    }

    private SysLcModelColumn resolveColumn(String tableName, String columnName, SysLcPageSource source) {
        SysLcModelTable table = resolveTable(tableName, source);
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

    private SysLcModelTable resolveTable(String tableName, SysLcPageSource source) {
        SysLcModelTable table = null;
        if (StringUtils.isNotEmpty(tableName)) {
            table = modelService.getModelTableByTableName(tableName);
        }
        if (table == null && source != null && source.getModelId() != null) {
            table = modelService.getModelTableById(source.getModelId());
        }
        return table;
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

    private boolean hasLcBlock(String template, String markerId) {
        return Pattern.compile("<!--\\s*LC_DYNAMIC_START:\\s*" + Pattern.quote(markerId) + "\\s*-->",
                Pattern.CASE_INSENSITIVE).matcher(template).find();
    }

    private String replaceLcBlock(String template, String markerId, String replacement) {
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
            String tableName) {
        Matcher matcher = FORM_ITEM_SHELL.matcher(template);
        StringBuffer sb = new StringBuffer();
        boolean found = false;
        while (matcher.find()) {
            if (!columnName.equals(matcher.group(2))) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String inner = formItemGenerator.mapToElementTag(column, tableName);
            String replacement = matcher.group(1) + "\n              " + inner + "\n            " + matcher.group(4);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            found = true;
        }
        matcher.appendTail(sb);
        return found ? sb.toString() : template;
    }

    /**
     * 替换步骤 3 布局 Template 中的 {@code <!-- SFC_FIELD:col -->} 与 {@code <!-- SFC_DEFAULT_LIST -->} 占位符。
     */
    private String injectSfcPlaceholders(String template, LowcodePageLayoutDescriptor layout,
            SysLcPageSource source) {
        String result = template;
        String defaultTable = resolveDefaultTable(source, template);
        Pattern fieldPlaceholder = Pattern.compile(
                "(<el-form-item\\b[^>]*\\bprop=\"([^\"]+)\"[^>]*>\\s*)<!--\\s*SFC_FIELD:([a-zA-Z0-9_]+)\\s*-->(\\s*</el-form-item>)",
                Pattern.CASE_INSENSITIVE);
        Matcher fieldMatcher = fieldPlaceholder.matcher(result);
        StringBuffer fieldSb = new StringBuffer();
        while (fieldMatcher.find()) {
            String columnName = fieldMatcher.group(3);
            String tableName = resolveTableNameForColumn(layout, columnName, defaultTable);
            SysLcModelColumn column = resolveColumn(tableName, columnName, source);
            if (column == null) {
                fieldMatcher.appendReplacement(fieldSb, Matcher.quoteReplacement(fieldMatcher.group(0)));
                continue;
            }
            String inner = formItemGenerator.mapToElementTag(column, tableName);
            String replacement = fieldMatcher.group(1) + inner + fieldMatcher.group(4);
            fieldMatcher.appendReplacement(fieldSb, Matcher.quoteReplacement(replacement));
        }
        fieldMatcher.appendTail(fieldSb);
        result = fieldSb.toString();

        Pattern listPlaceholder = Pattern.compile("<!--\\s*SFC_DEFAULT_LIST\\s*-->");
        Matcher listMatcher = listPlaceholder.matcher(result);
        StringBuffer listSb = new StringBuffer();
        int listIdx = 0;
        List<LowcodeListBlockBinding> listBlocks = layout.getListBlocks();
        while (listMatcher.find()) {
            String generated = "<!-- SFC_DEFAULT_LIST -->";
            if (listIdx < listBlocks.size()) {
                LowcodeListBlockBinding lb = listBlocks.get(listIdx++);
                SysLcModelTable table = resolveTable(lb.getTableName(), source);
                if (table != null) {
                    generated = listGenerator.buildDefaultTableBlock(table,
                            modelService.selectModelColumnList(table.getId()));
                }
            }
            listMatcher.appendReplacement(listSb, Matcher.quoteReplacement(generated));
        }
        listMatcher.appendTail(listSb);
        return listSb.toString();
    }

    private String resolveTableNameForColumn(LowcodePageLayoutDescriptor layout, String columnName,
            String defaultTable) {
        for (LowcodeFormBlockBinding block : layout.getFormBlocks()) {
            for (LowcodeFormFieldBinding field : block.getFields()) {
                if (columnName.equals(field.getColumnName())
                        && StringUtils.isNotEmpty(field.getTableName())) {
                    return field.getTableName();
                }
            }
            if (StringUtils.isNotEmpty(block.getTableName())) {
                defaultTable = block.getTableName();
            }
        }
        return defaultTable;
    }

    private String extractAttr(String block, String attr, String defaultValue) {
        Matcher matcher = Pattern.compile(attr + "=\"([^\"]+)\"").matcher(block);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return defaultValue;
    }
}
