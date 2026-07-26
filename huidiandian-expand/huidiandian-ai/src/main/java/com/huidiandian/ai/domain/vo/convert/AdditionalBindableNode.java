package com.huidiandian.ai.domain.vo.convert;

import java.util.List;

/**
 * 人工补充的可绑定节点（P0 仅 list/form）。
 */
public class AdditionalBindableNode {

    private String nodePath;
    private String kind;
    private String table;
    private List<String> fields;

    public String getNodePath() {
        return nodePath;
    }

    public void setNodePath(String nodePath) {
        this.nodePath = nodePath;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public List<String> getFields() {
        return fields;
    }

    public void setFields(List<String> fields) {
        this.fields = fields;
    }
}
