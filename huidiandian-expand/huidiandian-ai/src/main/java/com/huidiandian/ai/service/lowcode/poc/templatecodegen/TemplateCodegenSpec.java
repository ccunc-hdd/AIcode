package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PoC 确定性出码输入。嵌套类型对齐 LcList / lc-stats 真实 props，避免平行包装膨胀。
 */
public class TemplateCodegenSpec {

    private final TemplatePageKind pageKind;
    private final String pageRootClass;
    private final List<ListBlock> listBlocks;
    private final List<StatsBlock> statsBlocks;
    /** 有 lc-list 但无 overlay.queryFields 时为 true，生成器输出 query 语义锚点 */
    private final boolean querySemanticsMissing;

    public TemplateCodegenSpec(TemplatePageKind pageKind, String pageRootClass,
            List<ListBlock> listBlocks, List<StatsBlock> statsBlocks, boolean querySemanticsMissing) {
        this.pageKind = pageKind;
        this.pageRootClass = pageRootClass;
        this.listBlocks = listBlocks == null ? List.of() : List.copyOf(listBlocks);
        this.statsBlocks = statsBlocks == null ? List.of() : List.copyOf(statsBlocks);
        this.querySemanticsMissing = querySemanticsMissing;
    }

    public TemplatePageKind getPageKind() {
        return pageKind;
    }

    public String getPageRootClass() {
        return pageRootClass;
    }

    public List<ListBlock> getListBlocks() {
        return listBlocks;
    }

    public List<StatsBlock> getStatsBlocks() {
        return statsBlocks;
    }

    public boolean isQuerySemanticsMissing() {
        return querySemanticsMissing;
    }

    /**
     * 对齐 LcList {@code customQueryColumns}：columnName / columnComment / componentType。
     */
    public static final class QueryCol {
        private final String columnName;
        private final String columnComment;
        private final String componentType;

        public QueryCol(String columnName, String columnComment, String componentType) {
            this.columnName = columnName;
            this.columnComment = columnComment != null ? columnComment : columnName;
            this.componentType = componentType != null && !componentType.isEmpty() ? componentType : "input";
        }

        public String getColumnName() {
            return columnName;
        }

        public String getColumnComment() {
            return columnComment;
        }

        public String getComponentType() {
            return componentType;
        }
    }

    public static final class ListBlock {
        private final String slot;
        private final String label;
        private final String tableName;
        private final String formOpenType;
        private final boolean showTree;
        private final String treeTableName;
        private final String treeRelationField;
        private final String treeTitle;
        private final Map<String, String> defaultQueryParams;
        private final List<QueryCol> queryColumns;

        public ListBlock(String slot, String label, String tableName, String formOpenType,
                boolean showTree, String treeTableName, String treeRelationField, String treeTitle,
                Map<String, String> defaultQueryParams, List<QueryCol> queryColumns) {
            this.slot = slot;
            this.label = label;
            this.tableName = tableName;
            this.formOpenType = formOpenType != null && !formOpenType.isEmpty() ? formOpenType : "dialog";
            this.showTree = showTree;
            this.treeTableName = treeTableName;
            this.treeRelationField = treeRelationField;
            this.treeTitle = treeTitle;
            this.defaultQueryParams = defaultQueryParams == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(defaultQueryParams));
            this.queryColumns = queryColumns == null
                    ? List.of()
                    : Collections.unmodifiableList(new ArrayList<>(queryColumns));
        }

        public String getSlot() {
            return slot;
        }

        public String getLabel() {
            return label;
        }

        public String getTableName() {
            return tableName;
        }

        public String getFormOpenType() {
            return formOpenType;
        }

        public boolean isShowTree() {
            return showTree;
        }

        public String getTreeTableName() {
            return treeTableName;
        }

        public String getTreeRelationField() {
            return treeRelationField;
        }

        public String getTreeTitle() {
            return treeTitle;
        }

        public Map<String, String> getDefaultQueryParams() {
            return defaultQueryParams;
        }

        public List<QueryCol> getQueryColumns() {
            return queryColumns;
        }
    }

    public static final class StatsBlock {
        private final String slot;
        private final String label;
        private final String serviceCode;
        private final int cols;
        private final Map<String, String> labelsMap;

        public StatsBlock(String slot, String label, String serviceCode, int cols,
                Map<String, String> labelsMap) {
            this.slot = slot;
            this.label = label;
            this.serviceCode = serviceCode;
            this.cols = cols > 0 ? cols : 1;
            this.labelsMap = labelsMap == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(labelsMap));
        }

        public String getSlot() {
            return slot;
        }

        public String getLabel() {
            return label;
        }

        public String getServiceCode() {
            return serviceCode;
        }

        public int getCols() {
            return cols;
        }

        public Map<String, String> getLabelsMap() {
            return labelsMap;
        }
    }
}
