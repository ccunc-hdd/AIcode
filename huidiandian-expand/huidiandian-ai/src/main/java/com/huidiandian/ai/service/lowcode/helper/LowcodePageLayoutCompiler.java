package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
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

    private static final Pattern LC_DYNAMIC_START = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)\\s*-->",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern TABLE_CONTAINER_DIV = Pattern.compile(
            "<div\\b[^>]*data-lc-type=\"table\"[^>]*>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern EMPTY_LC_TABLE_ATTR = Pattern.compile(
            "data-lc-table\\s*=\\s*[\"']\\s*[\"']",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern SFC_FIELD_COMMENT = Pattern.compile(
            "<!--\\s*SFC_FIELD:\\s*([a-zA-Z0-9_]+)\\s*-->",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern SFC_LIST_COMMENT = Pattern.compile(
            "<!--\\s*SFC_DEFAULT_LIST\\s*-->",
            Pattern.CASE_INSENSITIVE);

    private static final String LIST_PLACEHOLDER_REMOVED =
            "<!-- Default list placeholder removed (no model matched) -->";

    @Autowired
    private LowcodePageLayoutParser layoutParser;

    @Autowired
    private LowcodeSfcFormItemGenerator formItemGenerator;

    @Autowired
    private LowcodeSfcListGenerator listGenerator;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private LowcodeVueTemplateProcessor templateProcessor;

    @Autowired
    private LowcodeSfcSubTableBridge subTableBridge;

    public String injectGeneratedLayout(String template, String layoutContent, SysLcPageSource source) {
        return injectGeneratedLayoutWithResult(template, layoutContent, source).getTemplate();
    }

    /**
     * 注入 sfc-generator 组件，并返回补全 subTable/varPrefix 后的布局 JSON（供 CRUD Script 注入使用）。
     */
    public LowcodePageLayoutInjectResult injectGeneratedLayoutWithResult(String template, String layoutContent,
            SysLcPageSource source) {
        if (StringUtils.isEmpty(template)) {
            return new LowcodePageLayoutInjectResult(template, layoutContent);
        }
        boolean hasPlaceholders = hasSfcPlaceholders(template);
        LowcodePageLayoutDescriptor layout = StringUtils.isNotEmpty(layoutContent)
                ? layoutParser.parse(layoutContent) : new LowcodePageLayoutDescriptor();
        String defaultTable = resolveDefaultTable(source, template);
        if (layout.getFormBlocks().isEmpty() && layout.getListBlocks().isEmpty()) {
            if (hasPlaceholders || StringUtils.isNotEmpty(defaultTable)) {
                layout = deriveFromTemplate(template, defaultTable);
                log.info("布局 JSON 为空或解析失败，已从 Template 推导表单字段 {} 个、列表区块 {} 个",
                        layout.getFormBlocks().stream().mapToInt(b -> b.getFields().size()).sum(),
                        layout.getListBlocks().size());
            }
        } else if (hasPlaceholders) {
            supplementLayoutFromTemplate(layout, template, defaultTable);
        }
        ensureListBlocksFromTemplate(layout, template, defaultTable);
        normalizeListBlockContracts(layout, template, defaultTable);
        if (layout.getFormBlocks().isEmpty() && layout.getListBlocks().isEmpty() && !hasPlaceholders) {
            return new LowcodePageLayoutInjectResult(template, serializeLayout(layout));
        }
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
            String markerId = resolveListMarkerId(result, listBlock, tableName);
            if (StringUtils.isEmpty(markerId)) {
                log.warn("列表区块跳过：Template 中未找到 markerId/table={}", tableName);
                continue;
            }
            String generated = Boolean.TRUE.equals(listBlock.getSubTable())
                    ? listGenerator.buildLcDynamicSubTableBlock(markerId, table, columns, listBlock.getVarPrefix())
                    : listGenerator.buildLcDynamicListBlock(markerId, table, columns);
            if (hasLcBlock(result, markerId)) {
                result = replaceLcBlock(result, markerId, generated);
                listCount++;
            } else {
                log.warn("列表区块跳过：未找到 LC_DYNAMIC 标记 {}", markerId);
            }
        }

        if (formCount > 0 || listCount > 0) {
            log.info("sfc-generator 布局注入完成：表单 {} 项，列表 {} 块", formCount, listCount);
        }
        result = purgeRemainingSfcPlaceholders(result, layout, source);
        result = templateProcessor.deduplicateFormFieldBindings(result);
        return new LowcodePageLayoutInjectResult(result, serializeLayout(layout));
    }

    /**
     * 1.1b / 布局注入后：从 Template 补全 listBlocks，并强制子表契约（subTable + varPrefix + parentKey）。
     */
    public void normalizeListBlockContracts(LowcodePageLayoutDescriptor layout, String template,
            String defaultTable) {
        if (layout == null) {
            return;
        }
        String templateBody = template != null && template.contains("<template")
                ? LowcodeVueTextUtil.extractVueBlock(template, "template")
                : StringUtils.defaultString(template);
        ensureListBlocksFromTemplate(layout, templateBody, defaultTable);
        for (LowcodeListBlockBinding lb : layout.getListBlocks()) {
            if (StringUtils.isNotEmpty(lb.getVarPrefix())) {
                lb.setSubTable(true);
            }
            if (Boolean.TRUE.equals(lb.getSubTable()) && StringUtils.isEmpty(lb.getVarPrefix())) {
                lb.setVarPrefix(inferVarPrefixFromTemplate(templateBody, lb.getTableName(), lb.getMarkerId()));
            }
            if (Boolean.TRUE.equals(lb.getSubTable()) && StringUtils.isEmpty(lb.getParentKey())) {
                lb.setParentKey("parent_id");
            }
        }
    }

    public String serializeLayout(LowcodePageLayoutDescriptor layout) {
        if (layout == null) {
            return "";
        }
        return "<page-layout>\n" + JSON.toJSONString(java.util.Map.of("pageLayout", layout)) + "\n</page-layout>";
    }

    private String inferVarPrefixFromTemplate(String template, String tableName, String markerId) {
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        Matcher prefixMatcher = Pattern.compile("data-lc-var-prefix=\"([a-zA-Z0-9_]+)\"").matcher(template);
        while (prefixMatcher.find()) {
            return prefixMatcher.group(1);
        }
        if (StringUtils.isNotEmpty(markerId) && template.contains("LC_DYNAMIC_START: " + markerId)) {
            int idx = template.indexOf("LC_DYNAMIC_START: " + markerId);
            String head = template.substring(Math.max(0, idx - 400), idx);
            Matcher near = Pattern.compile("data-lc-var-prefix=\"([a-zA-Z0-9_]+)\"").matcher(head);
            String last = null;
            while (near.find()) {
                last = near.group(1);
            }
            return last;
        }
        return null;
    }

    private boolean formItemChunkHasVModel(String chunk, String columnName) {
        if (StringUtils.isEmpty(chunk) || StringUtils.isEmpty(columnName)) {
            return false;
        }
        return Pattern.compile("v-model=\"form\\." + Pattern.quote(columnName) + "\\\"")
                .matcher(chunk)
                .find();
    }

    private boolean enclosingFormItemHasVModel(String template, int placeholderIndex, String columnName) {
        if (placeholderIndex <= 0 || StringUtils.isEmpty(template)) {
            return false;
        }
        String head = template.substring(0, placeholderIndex);
        int formStart = head.lastIndexOf("<el-form-item");
        if (formStart < 0) {
            return false;
        }
        int formEnd = template.indexOf("</el-form-item>", placeholderIndex);
        if (formEnd < 0) {
            return false;
        }
        String block = template.substring(formStart, formEnd + "</el-form-item>".length());
        return formItemChunkHasVModel(block, columnName);
    }

    public boolean hasSfcPlaceholders(String template) {
        if (StringUtils.isEmpty(template)) {
            return false;
        }
        return SFC_FIELD_COMMENT.matcher(template).find() || SFC_LIST_COMMENT.matcher(template).find();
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
                if (isListContainerWithoutModel(block)) {
                    continue;
                }
                LowcodeListBlockBinding listBinding = new LowcodeListBlockBinding();
                listBinding.setMarkerId(markerId);
                listBinding.setTableName(resolveTableNameFromBlock(block, defaultTable));
                listBinding.setUseDefault(true);
                enrichListBindingFromBlock(block, listBinding);
                layout.getListBlocks().add(listBinding);
                continue;
            }
            if (block.contains("data-lc-type=\"table\"") || block.contains("data-lc-type=\"list\"")) {
                if (isListContainerWithoutModel(block)) {
                    continue;
                }
                LowcodeListBlockBinding listBinding = new LowcodeListBlockBinding();
                listBinding.setMarkerId(markerId);
                listBinding.setTableName(resolveTableNameFromBlock(block, defaultTable));
                listBinding.setUseDefault(true);
                enrichListBindingFromBlock(block, listBinding);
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
        Matcher sfcFieldMatcher = SFC_FIELD_COMMENT.matcher(template);
        while (sfcFieldMatcher.find()) {
            String columnName = sfcFieldMatcher.group(1);
            if (formFields.values().stream().anyMatch(f -> columnName.equals(f.getColumnName()))) {
                continue;
            }
            LowcodeFormFieldBinding binding = new LowcodeFormFieldBinding();
            binding.setColumnName(columnName);
            binding.setTableName(defaultTable);
            formFields.putIfAbsent("sfc_" + columnName, binding);
        }
        formBlock.setFields(new ArrayList<>(formFields.values()));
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
            if (formItemChunkHasVModel(matcher.group(3), columnName)) {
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
                "(<el-form-item\\b[^>]*\\bprop=\"([^\"]+)\"[^>]*>[\\s\\S]*?)<!--\\s*SFC_FIELD:\\s*([a-zA-Z0-9_]+)\\s*-->([\\s\\S]*?</el-form-item>)",
                Pattern.CASE_INSENSITIVE);
        Matcher fieldMatcher = fieldPlaceholder.matcher(result);
        StringBuffer fieldSb = new StringBuffer();
        while (fieldMatcher.find()) {
            String columnName = fieldMatcher.group(3);
            String before = fieldMatcher.group(1);
            String after = fieldMatcher.group(4);
            if (formItemChunkHasVModel(before, columnName) || formItemChunkHasVModel(after, columnName)) {
                log.warn("SFC_FIELD:{} 对应 form-item 已有 v-model，仅移除占位注释", columnName);
                fieldMatcher.appendReplacement(fieldSb, Matcher.quoteReplacement(before + after));
                continue;
            }
            String tableName = resolveTableNameForColumn(layout, columnName, defaultTable);
            SysLcModelColumn column = resolveColumn(tableName, columnName, source);
            String inner = column != null
                    ? formItemGenerator.mapToElementTag(column, tableName)
                    : formItemGenerator.mapToFallbackElementTag(columnName, tableName);
            if (column == null) {
                log.warn("SFC_FIELD:{} 未匹配模型列，已使用默认 el-input 兜底", columnName);
            }
            String replacement = before + inner + after;
            fieldMatcher.appendReplacement(fieldSb, Matcher.quoteReplacement(replacement));
        }
        fieldMatcher.appendTail(fieldSb);
        result = fieldSb.toString();

        // 兜底：替换所有未被 el-form-item 包裹的裸 SFC_FIELD 占位符，避免残留触发校验错误
        Matcher bareFieldMatcher = SFC_FIELD_COMMENT.matcher(result);
        if (bareFieldMatcher.find()) {
            bareFieldMatcher.reset();
            StringBuffer bareSb = new StringBuffer();
            while (bareFieldMatcher.find()) {
                String columnName = bareFieldMatcher.group(1);
                int placeholderStart = bareFieldMatcher.start();
                if (enclosingFormItemHasVModel(result, placeholderStart, columnName)) {
                    log.warn("SFC_FIELD:{} 裸占位符旁 form-item 已有 v-model，仅移除注释", columnName);
                    bareFieldMatcher.appendReplacement(bareSb, "");
                    continue;
                }
                String tableName = resolveTableNameForColumn(layout, columnName, defaultTable);
                SysLcModelColumn column = resolveColumn(tableName, columnName, source);
                String inner = column != null
                        ? formItemGenerator.mapToElementTag(column, tableName)
                        : formItemGenerator.mapToFallbackElementTag(columnName, tableName);
                log.warn("SFC_FIELD:{} 以裸注释形式残留（未在 el-form-item 内），已使用兜底控件替换", columnName);
                bareFieldMatcher.appendReplacement(bareSb, Matcher.quoteReplacement(inner));
            }
            bareFieldMatcher.appendTail(bareSb);
            result = bareSb.toString();
        }

        Matcher listMatcher = SFC_LIST_COMMENT.matcher(result);
        StringBuffer listSb = new StringBuffer();
        int listIdx = 0;
        List<LowcodeListBlockBinding> listBlocks = layout.getListBlocks();
        while (listMatcher.find()) {
            // 默认用空注释兜底，确保即便无法解析列表块也不会残留 SFC_DEFAULT_LIST 导致校验错误
            String generated = LIST_PLACEHOLDER_REMOVED;
            int placeholderStart = listMatcher.start();
            ListPlaceholderContext ctx = resolveListPlaceholderContext(result, placeholderStart);
            if (ctx.tableExplicitlyEmpty) {
                log.warn("SFC_DEFAULT_LIST 跳过：当前列表容器 data-lc-table 为空（markerId={}），已用空注释占位",
                        ctx.markerId);
                listMatcher.appendReplacement(listSb, Matcher.quoteReplacement(generated));
                continue;
            }
            LowcodeListBlockBinding lb = findListBlockForPlaceholder(listBlocks, ctx.markerId, ctx.tableName);
            if (lb == null && StringUtils.isNotEmpty(ctx.markerId) && listIdx < listBlocks.size()) {
                lb = listBlocks.get(listIdx++);
            } else if (lb != null) {
                listIdx = Math.max(listIdx, indexOfListBlock(listBlocks, lb) + 1);
            }
            if (lb != null && StringUtils.isNotEmpty(lb.getTableName())) {
                SysLcModelTable table = resolveTable(lb.getTableName(), source);
                if (table != null) {
                    List<SysLcModelColumn> cols = modelService.selectModelColumnList(table.getId());
                    String blockVarPrefix = StringUtils.isNotEmpty(ctx.varPrefix)
                            ? ctx.varPrefix
                            : extractVarPrefixFromTemplateBlock(result, placeholderStart);
                    if (StringUtils.isNotEmpty(blockVarPrefix)) {
                        lb.setVarPrefix(blockVarPrefix);
                        lb.setSubTable(true);
                    }
                    String varPrefix = StringUtils.isNotEmpty(lb.getVarPrefix()) ? lb.getVarPrefix() : blockVarPrefix;
                    boolean useSubTableBlock = Boolean.TRUE.equals(lb.getSubTable())
                            || StringUtils.isNotEmpty(varPrefix);
                    generated = useSubTableBlock
                            ? subTableBridge.buildSubTableTemplate(table, cols, varPrefix)
                            : listGenerator.buildDefaultTableBlock(table, cols);
                } else {
                    log.warn("SFC_DEFAULT_LIST 跳过：未找到表 {}，已用空注释占位", lb.getTableName());
                }
            } else {
                log.warn("SFC_DEFAULT_LIST 跳过：无可用列表块（markerId={}, tableHint={}），已用空注释占位",
                        ctx.markerId, ctx.tableName);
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

    /** 从 SFC_DEFAULT_LIST 占位符前的 LC_DYNAMIC 容器读取 data-lc-var-prefix。 */
    private String extractVarPrefixFromTemplateBlock(String template, int placeholderIndex) {
        if (StringUtils.isEmpty(template) || placeholderIndex <= 0) {
            return null;
        }
        String head = template.substring(0, placeholderIndex);
        Matcher markerMatcher = Pattern.compile("<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)\\s*-->",
                Pattern.CASE_INSENSITIVE).matcher(head);
        String markerId = null;
        int markerStart = -1;
        while (markerMatcher.find()) {
            markerId = markerMatcher.group(1);
            markerStart = markerMatcher.start();
        }
        if (markerStart < 0 || StringUtils.isEmpty(markerId)) {
            return null;
        }
        String block = template.substring(markerStart, placeholderIndex);
        return extractAttr(block, "data-lc-var-prefix", null);
    }

    private String extractAttr(String block, String attr, String defaultValue) {
        Matcher matcher = Pattern.compile(attr + "=\"([^\"]*)\"").matcher(block);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return defaultValue;
    }

    /** data-lc-table 为空或容器语义为占位页签时，禁止回退 defaultTable 或复用上一列表块。 */
    private boolean isListContainerWithoutModel(String block) {
        if (StringUtils.isEmpty(block)) {
            return false;
        }
        if (EMPTY_LC_TABLE_ATTR.matcher(block).find()) {
            return true;
        }
        boolean tableContainer = block.contains("data-lc-type=\"table\"")
                || block.contains("data-lc-type=\"list\"");
        if (!tableContainer) {
            return false;
        }
        if (!block.contains("data-lc-table=")) {
            return block.contains("缺失") || block.contains("占位") || block.contains("待平台");
        }
        return false;
    }

    private String resolveTableNameFromBlock(String block, String defaultTable) {
        if (isListContainerWithoutModel(block)) {
            return null;
        }
        String table = extractAttr(block, "data-lc-table", null);
        return StringUtils.isNotEmpty(table) ? table : defaultTable;
    }

    /**
     * 将 SFC_DEFAULT_LIST 解析范围限定在当前列表容器（未闭合的 LC_DYNAMIC 或最近的 table div），
     * 避免无表占位页签误命中上一页签的 markerId / tableName。
     */
    private ListPlaceholderContext resolveListPlaceholderContext(String template, int placeholderIndex) {
        ListPlaceholderContext ctx = new ListPlaceholderContext();
        if (placeholderIndex <= 0) {
            return ctx;
        }
        String head = template.substring(0, placeholderIndex);
        Matcher startMatcher = LC_DYNAMIC_START.matcher(head);
        int lastStart = -1;
        String markerId = null;
        while (startMatcher.find()) {
            lastStart = startMatcher.start();
            markerId = startMatcher.group(1);
        }
        String blockSnippet = null;
        if (lastStart >= 0) {
            String between = template.substring(lastStart, placeholderIndex);
            if (!between.toUpperCase().contains("LC_DYNAMIC_END")) {
                ctx.markerId = markerId;
                blockSnippet = between;
            }
        }
        if (blockSnippet == null) {
            Matcher tableDivMatcher = TABLE_CONTAINER_DIV.matcher(head);
            String lastTableDiv = null;
            while (tableDivMatcher.find()) {
                lastTableDiv = tableDivMatcher.group(0);
            }
            blockSnippet = lastTableDiv;
        }
        if (StringUtils.isEmpty(blockSnippet)) {
            return ctx;
        }
        if (isListContainerWithoutModel(blockSnippet)) {
            ctx.tableExplicitlyEmpty = true;
            return ctx;
        }
        String table = extractAttr(blockSnippet, "data-lc-table", null);
        if (StringUtils.isNotEmpty(table)) {
            ctx.tableName = table;
        }
        ctx.varPrefix = extractAttr(blockSnippet, "data-lc-var-prefix", null);
        return ctx;
    }

    /**
     * 从 Template 中补全遗漏的列表区块（步骤 3 可能改写 markerId，或 1.1b 未输出子表 listBlocks）。
     */
    private void ensureListBlocksFromTemplate(LowcodePageLayoutDescriptor layout, String template,
            String defaultTable) {
        LowcodePageLayoutDescriptor derived = deriveFromTemplate(template, defaultTable);
        for (LowcodeListBlockBinding derivedList : derived.getListBlocks()) {
            if (StringUtils.isEmpty(derivedList.getTableName())) {
                continue;
            }
            boolean exists = layout.getListBlocks().stream().anyMatch(lb -> matchesListBlock(lb, derivedList));
            if (!exists) {
                layout.getListBlocks().add(derivedList);
                log.info("从 Template 补全列表区块：markerId={}, table={}", derivedList.getMarkerId(),
                        derivedList.getTableName());
            } else {
                for (LowcodeListBlockBinding lb : layout.getListBlocks()) {
                    if (matchesListBlock(lb, derivedList)) {
                        if (StringUtils.isEmpty(lb.getMarkerId()) && StringUtils.isNotEmpty(derivedList.getMarkerId())) {
                            lb.setMarkerId(derivedList.getMarkerId());
                        }
                        if (!Boolean.TRUE.equals(lb.getSubTable()) && Boolean.TRUE.equals(derivedList.getSubTable())) {
                            lb.setSubTable(true);
                        }
                        if (StringUtils.isEmpty(lb.getVarPrefix()) && StringUtils.isNotEmpty(derivedList.getVarPrefix())) {
                            lb.setVarPrefix(derivedList.getVarPrefix());
                        }
                        if (StringUtils.isEmpty(lb.getParentKey()) && StringUtils.isNotEmpty(derivedList.getParentKey())) {
                            lb.setParentKey(derivedList.getParentKey());
                        }
                        break;
                    }
                }
            }
        }
    }

    private boolean matchesListBlock(LowcodeListBlockBinding a, LowcodeListBlockBinding b) {
        if (StringUtils.isNotEmpty(a.getMarkerId()) && a.getMarkerId().equals(b.getMarkerId())) {
            return true;
        }
        return StringUtils.isNotEmpty(a.getTableName()) && a.getTableName().equals(b.getTableName());
    }

    private void enrichListBindingFromBlock(String block, LowcodeListBlockBinding listBinding) {
        String varPrefix = extractAttr(block, "data-lc-var-prefix", null);
        String parentKey = extractAttr(block, "data-lc-parent-key", null);
        if (StringUtils.isNotEmpty(varPrefix)) {
            listBinding.setVarPrefix(varPrefix);
            listBinding.setSubTable(true);
        }
        if (StringUtils.isNotEmpty(parentKey)) {
            listBinding.setParentKey(parentKey);
            listBinding.setSubTable(true);
        }
        if (block.contains("data-lc-var-prefix") || block.contains("data-lc-parent-key")) {
            listBinding.setSubTable(true);
        }
    }

    private String resolveListMarkerId(String template, LowcodeListBlockBinding listBlock, String tableName) {
        if (StringUtils.isNotEmpty(listBlock.getMarkerId()) && hasLcBlock(template, listBlock.getMarkerId())) {
            return listBlock.getMarkerId();
        }
        String byTable = findMarkerIdByTableName(template, tableName);
        if (StringUtils.isNotEmpty(byTable)) {
            return byTable;
        }
        return StringUtils.isNotEmpty(listBlock.getMarkerId()) ? listBlock.getMarkerId() : "table_" + tableName;
    }

    private String findMarkerIdByTableName(String template, String tableName) {
        if (StringUtils.isEmpty(tableName)) {
            return null;
        }
        Matcher matcher = Pattern.compile(
                "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)\\s*-->[\\s\\S]*?data-lc-table=\""
                        + Pattern.quote(tableName) + "\"",
                Pattern.CASE_INSENSITIVE).matcher(template);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private LowcodeListBlockBinding findListBlockForPlaceholder(List<LowcodeListBlockBinding> listBlocks,
            String markerId, String tableNameHint) {
        if (StringUtils.isNotEmpty(markerId)) {
            for (LowcodeListBlockBinding lb : listBlocks) {
                if (markerId.equals(lb.getMarkerId())) {
                    return lb;
                }
            }
        }
        if (StringUtils.isNotEmpty(tableNameHint)) {
            for (LowcodeListBlockBinding lb : listBlocks) {
                if (tableNameHint.equals(lb.getTableName())) {
                    return lb;
                }
            }
        }
        return null;
    }

    private int indexOfListBlock(List<LowcodeListBlockBinding> listBlocks, LowcodeListBlockBinding target) {
        for (int i = 0; i < listBlocks.size(); i++) {
            if (listBlocks.get(i) == target) {
                return i;
            }
        }
        return listBlocks.size();
    }

    /**
     * 将 Template 推导出的列表/字段补充进 AI 布局 JSON，避免仅有表单字段时 SFC_DEFAULT_LIST 未替换。
     */
    private void supplementLayoutFromTemplate(LowcodePageLayoutDescriptor layout, String template,
            String defaultTable) {
        LowcodePageLayoutDescriptor derived = deriveFromTemplate(template, defaultTable);
        if (layout.getListBlocks().isEmpty()) {
            layout.getListBlocks().addAll(derived.getListBlocks());
        } else {
            for (LowcodeListBlockBinding derivedList : derived.getListBlocks()) {
                boolean exists = layout.getListBlocks().stream()
                        .anyMatch(lb -> StringUtils.isNotEmpty(derivedList.getMarkerId())
                                && derivedList.getMarkerId().equals(lb.getMarkerId()));
                if (!exists) {
                    layout.getListBlocks().add(derivedList);
                }
            }
        }
        if (layout.getFormBlocks().isEmpty() && !derived.getFormBlocks().isEmpty()) {
            layout.getFormBlocks().addAll(derived.getFormBlocks());
            return;
        }
        for (LowcodeFormBlockBinding derivedBlock : derived.getFormBlocks()) {
            for (LowcodeFormFieldBinding derivedField : derivedBlock.getFields()) {
                boolean exists = layout.getFormBlocks().stream()
                        .flatMap(b -> b.getFields().stream())
                        .anyMatch(f -> derivedField.getColumnName().equals(f.getColumnName()));
                if (!exists && !layout.getFormBlocks().isEmpty()) {
                    layout.getFormBlocks().get(0).getFields().add(derivedField);
                }
            }
        }
    }

    /**
     * 最终兜底：清除仍残留在 Template 中的 SFC 占位注释，避免静态校验与 Vite 编译失败。
     */
    private String purgeRemainingSfcPlaceholders(String template, LowcodePageLayoutDescriptor layout,
            SysLcPageSource source) {
        if (StringUtils.isEmpty(template) || !hasSfcPlaceholders(template)) {
            return template;
        }
        String defaultTable = resolveDefaultTable(source, template);
        Matcher fieldMatcher = SFC_FIELD_COMMENT.matcher(template);
        StringBuffer fieldSb = new StringBuffer();
        while (fieldMatcher.find()) {
            String columnName = fieldMatcher.group(1);
            int placeholderStart = fieldMatcher.start();
            if (enclosingFormItemHasVModel(template, placeholderStart, columnName)) {
                log.warn("SFC_FIELD:{} 最终兜底：form-item 已有 v-model，仅移除占位注释", columnName);
                fieldMatcher.appendReplacement(fieldSb, "");
                continue;
            }
            String tableName = resolveTableNameForColumn(layout, columnName, defaultTable);
            SysLcModelColumn column = resolveColumn(tableName, columnName, source);
            String inner = column != null
                    ? formItemGenerator.mapToElementTag(column, tableName)
                    : formItemGenerator.mapToFallbackElementTag(columnName, tableName);
            log.warn("SFC_FIELD:{} 最终兜底替换残留占位符", columnName);
            fieldMatcher.appendReplacement(fieldSb, Matcher.quoteReplacement(inner));
        }
        fieldMatcher.appendTail(fieldSb);
        String result = fieldSb.toString();
        if (SFC_LIST_COMMENT.matcher(result).find()) {
            log.warn("最终兜底清除残留 SFC_DEFAULT_LIST 占位符");
            result = SFC_LIST_COMMENT.matcher(result).replaceAll(LIST_PLACEHOLDER_REMOVED);
        }
        return result;
    }

    private static final class ListPlaceholderContext {
        private String markerId;
        private String tableName;
        private String varPrefix;
        private boolean tableExplicitlyEmpty;
    }
}
