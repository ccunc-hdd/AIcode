package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;

/**
 * 从静态 Vue 源码提取一键转换列表页字段规格（查询区 / 列表列 / 左树字段）。
 */
@Component
public class LowcodeAgentListFieldExtractor {

    /**
     * 左树回退候选控件：单选、下拉选项、数据类别（级联 / 树形下拉）。
     * 按模型列顺序取第一个 isQuery=1 的匹配列。
     */
    private static final List<String> TREE_FIELD_COMPONENT_TYPES = Arrays.asList(
            "radio", "select", "cascader", "tree-select");

    private static final Pattern TREE_LC_FIELD = Pattern.compile(
            "<el-tree\\b[^>]*\\bdata-lc-field=\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern TREE_BLOCK_LC_FIELD = Pattern.compile(
            "data-lc-field=\"([^\"]+)\"[^>]*>[\\s\\S]{0,1200}?<el-tree\\b",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern TREE_DATA_OPTIONS = Pattern.compile(
            "<el-tree\\b[^>]*:data=\"([a-zA-Z_][a-zA-Z0-9_]*)Options\"",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern QUERY_PARAMS_TREE_ASSIGN = Pattern.compile(
            "queryParams(?:\\.value)?\\.([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*data\\.id",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern TREE_LC_TYPE_FIELD = Pattern.compile(
            "data-lc-type=\"tree\"[^>]*(?:data-lc-field=\"([^\"]+)\"|prop=\"([^\"]+)\")"
                    + "|(?:data-lc-field=\"([^\"]+)\"|prop=\"([^\"]+)\")[^>]*data-lc-type=\"tree\"",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern TREE_LC_CATEGORY_TYPE = Pattern.compile(
            "data-lc-type=\"tree\"[^>]*data-lc-category-type=\"([^\"]+)\""
                    + "|data-lc-category-type=\"([^\"]+)\"[^>]*data-lc-type=\"tree\"",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern FORM_ITEM_PROP = Pattern.compile(
            "<el-form-item\\b[^>]*\\bprop=\"([^\"]+)\"");

    private static final Pattern SEARCH_SECTION = Pattern.compile(
            "class=\"search-section\"[^>]*>([\\s\\S]*?)(?=class=\"toolbar-section\"|class=\"table-section\"|<div\\s+class=\"right-panel\")",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern QUERY_PARAMS_FORM = Pattern.compile(
            "<el-form\\b[^>]*:model=\"queryParams\"[^>]*>([\\s\\S]*?)</el-form>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile(
            "<el-table-column\\b[^>]*\\bprop=\"([^\"]+)\"");

    /**
     * 列表页字段规格：查询体、表格列、左树筛选列。
     */
    public static class Spec {

        private List<String> queryFields = new ArrayList<>();
        private List<String> listFields = new ArrayList<>();
        private String treeField;

        public List<String> getQueryFields() {
            return queryFields;
        }

        public void setQueryFields(List<String> queryFields) {
            this.queryFields = queryFields != null ? queryFields : new ArrayList<>();
        }

        public List<String> getListFields() {
            return listFields;
        }

        public void setListFields(List<String> listFields) {
            this.listFields = listFields != null ? listFields : new ArrayList<>();
        }

        public String getTreeField() {
            return treeField;
        }

        public void setTreeField(String treeField) {
            this.treeField = treeField;
        }
    }

    public Spec extract(String vueSource, List<SysLcModelColumn> modelColumns) {
        Spec spec = new Spec();
        if (StringUtils.isEmpty(vueSource)) {
            applyModelFallbacks(spec, modelColumns);
            return spec;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueSource, "template");
        if (StringUtils.isEmpty(template)) {
            template = vueSource;
        }

        spec.setTreeField(extractTreeField(template, vueSource, modelColumns));

        LinkedHashSet<String> queryFields = new LinkedHashSet<>();
        Matcher searchMatcher = SEARCH_SECTION.matcher(template);
        if (searchMatcher.find()) {
            extractFormItemProps(searchMatcher.group(1), queryFields);
        } else {
            Matcher formMatcher = QUERY_PARAMS_FORM.matcher(template);
            while (formMatcher.find()) {
                String block = formMatcher.group(0);
                if (block.contains("el-drawer")) {
                    continue;
                }
                extractFormItemProps(formMatcher.group(1), queryFields);
                break;
            }
        }
        spec.setQueryFields(new ArrayList<>(queryFields));

        LinkedHashSet<String> listFields = new LinkedHashSet<>();
        Matcher tablePropMatcher = TABLE_COLUMN_PROP.matcher(template);
        while (tablePropMatcher.find()) {
            String prop = tablePropMatcher.group(1);
            if (!"id".equals(prop) && !prop.endsWith("_action")) {
                listFields.add(prop);
            }
        }
        if (listFields.isEmpty()) {
            appendModelListColumns(listFields, modelColumns);
        }
        spec.setListFields(new ArrayList<>(listFields));

        if (spec.getQueryFields().isEmpty()) {
            applyQueryFallback(spec);
        }
        removeTreeFieldFromQueryFields(spec);
        return spec;
    }

    /**
     * 从模板 / Script 多路径识别左树筛选物理列名。
     */
    private String extractTreeField(String template, String vueSource, List<SysLcModelColumn> modelColumns) {
        String field = extractTreeFieldFromTemplate(template, modelColumns);
        if (StringUtils.isNotEmpty(field)) {
            return field;
        }
        String script = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
        if (StringUtils.isNotEmpty(script)) {
            field = firstGroup(QUERY_PARAMS_TREE_ASSIGN, script);
            if (StringUtils.isNotEmpty(field)) {
                return field;
            }
        }
        if (hasLeftTreeMarker(template) || hasLeftTreeMarker(vueSource)) {
            return inferTreeFieldFromModel(modelColumns);
        }
        return null;
    }

    private String extractTreeFieldFromTemplate(String template, List<SysLcModelColumn> modelColumns) {
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        String field = firstGroup(TREE_LC_FIELD, template);
        if (StringUtils.isNotEmpty(field)) {
            return field;
        }
        field = firstGroup(TREE_BLOCK_LC_FIELD, template);
        if (StringUtils.isNotEmpty(field)) {
            return field;
        }
        field = firstGroup(TREE_DATA_OPTIONS, template);
        if (StringUtils.isNotEmpty(field)) {
            return field;
        }
        field = firstGroup(QUERY_PARAMS_TREE_ASSIGN, template);
        if (StringUtils.isNotEmpty(field)) {
            return field;
        }
        field = extractTreeFieldFromLcTypeBlock(template);
        if (StringUtils.isNotEmpty(field)) {
            return field;
        }
        Matcher categoryMatcher = TREE_LC_CATEGORY_TYPE.matcher(template);
        if (categoryMatcher.find()) {
            String categoryType = categoryMatcher.group(1) != null ? categoryMatcher.group(1) : categoryMatcher.group(2);
            field = columnFromCategoryType(categoryType, modelColumns);
            if (StringUtils.isNotEmpty(field)) {
                return field;
            }
        }
        return null;
    }

    private String extractTreeFieldFromLcTypeBlock(String template) {
        Matcher matcher = TREE_LC_TYPE_FIELD.matcher(template);
        if (!matcher.find()) {
            return null;
        }
        for (int i = 1; i <= matcher.groupCount(); i++) {
            String group = matcher.group(i);
            if (StringUtils.isNotEmpty(group)) {
                return group;
            }
        }
        return null;
    }

    private String columnFromCategoryType(String categoryType, List<SysLcModelColumn> modelColumns) {
        if (StringUtils.isEmpty(categoryType) || modelColumns == null) {
            return null;
        }
        for (SysLcModelColumn column : modelColumns) {
            String columnName = column.getColumnName();
            if (StringUtils.isEmpty(columnName)) {
                continue;
            }
            if (categoryType.endsWith("_" + columnName)) {
                return columnName;
            }
        }
        return null;
    }

    /**
     * 左树标记回退：按模型列顺序取第一个「单选 / 下拉 / 数据类别」查询字段。
     */
    private String inferTreeFieldFromModel(List<SysLcModelColumn> modelColumns) {
        if (modelColumns == null) {
            return null;
        }
        // 优先取 isTree 标记的字段
        for (SysLcModelColumn column : modelColumns) {
            if (column.getIsTree() != null && column.getIsTree() == 1) {
                return column.getColumnName();
            }
        }
        // 回退：取第一个符合类型的查询字段
        for (SysLcModelColumn column : modelColumns) {
            if (isTreeFieldCandidate(column)) {
                return column.getColumnName();
            }
        }
        return null;
    }

    private boolean isTreeFieldCandidate(SysLcModelColumn column) {
        if (column == null || StringUtils.isEmpty(column.getColumnName())) {
            return false;
        }
        if (column.getIsQuery() == null || column.getIsQuery() != 1) {
            return false;
        }
        String componentType = column.getComponentType();
        return StringUtils.isNotEmpty(componentType) && TREE_FIELD_COMPONENT_TYPES.contains(componentType);
    }

    private boolean hasLeftTreeMarker(String source) {
        if (StringUtils.isEmpty(source)) {
            return false;
        }
        return source.contains("<el-tree")
                || source.contains("data-lc-type=\"tree\"")
                || source.contains("left-tree")
                || source.contains("left-aside")
                || source.contains("tree-column")
                || source.contains("showTree")
                || source.contains("handleTreeNodeClick")
                || source.contains("handleNodeClick");
    }

    private void removeTreeFieldFromQueryFields(Spec spec) {
        if (spec == null || StringUtils.isEmpty(spec.getTreeField())) {
            return;
        }
        String treeField = spec.getTreeField();
        spec.getQueryFields().removeIf(treeField::equals);
    }

    private String firstGroup(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private void extractFormItemProps(String block, Set<String> out) {
        Matcher matcher = FORM_ITEM_PROP.matcher(block);
        while (matcher.find()) {
            out.add(matcher.group(1));
        }
    }

    private void appendModelListColumns(Set<String> listFields, List<SysLcModelColumn> modelColumns) {
        if (modelColumns == null) {
            return;
        }
        for (SysLcModelColumn column : modelColumns) {
            if (column.getIsList() != null && column.getIsList() == 1) {
                listFields.add(column.getColumnName());
            }
        }
        if (!listFields.isEmpty()) {
            return;
        }
        for (SysLcModelColumn column : modelColumns) {
            if ("business".equals(column.getColumnCategory())) {
                listFields.add(column.getColumnName());
            }
        }
    }

    private void applyQueryFallback(Spec spec) {
        List<String> list = spec.getListFields();
        if (list == null || list.isEmpty()) {
            return;
        }
        int limit = Math.min(4, list.size());
        spec.setQueryFields(new ArrayList<>(list.subList(0, limit)));
    }

    private void applyModelFallbacks(Spec spec, List<SysLcModelColumn> modelColumns) {
        LinkedHashSet<String> listFields = new LinkedHashSet<>();
        appendModelListColumns(listFields, modelColumns);
        spec.setListFields(new ArrayList<>(listFields));
        applyQueryFallback(spec);
        String treeField = inferTreeFieldFromModel(modelColumns);
        if (StringUtils.isNotEmpty(treeField)) {
            spec.setTreeField(treeField);
            removeTreeFieldFromQueryFields(spec);
        }
    }
}
