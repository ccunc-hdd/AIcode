package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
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

    private static final Pattern TREE_LC_FIELD = Pattern.compile(
            "<el-tree\\b[^>]*\\bdata-lc-field=\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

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

        Matcher treeMatcher = TREE_LC_FIELD.matcher(template);
        if (treeMatcher.find()) {
            spec.setTreeField(treeMatcher.group(1));
        }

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
        return spec;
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
    }
}
