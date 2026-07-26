package com.huidiandian.ai.domain.vo.convert;

import java.util.Map;

/**
 * 静态转动态字段映射（convert 专用，勿与编写链路 fieldMappings 混用）。
 */
public class ConvertFieldMapping {

    private String nodePath;
    private String uiField;
    private String table;
    private String column;
    private String fieldType;
    private String componentOverride;
    private Map<String, Object> componentProps;
    private Boolean skip;

    public String getNodePath() {
        return nodePath;
    }

    public void setNodePath(String nodePath) {
        this.nodePath = nodePath;
    }

    public String getUiField() {
        return uiField;
    }

    public void setUiField(String uiField) {
        this.uiField = uiField;
    }

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public String getComponentOverride() {
        return componentOverride;
    }

    public void setComponentOverride(String componentOverride) {
        this.componentOverride = componentOverride;
    }

    public Map<String, Object> getComponentProps() {
        return componentProps;
    }

    public void setComponentProps(Map<String, Object> componentProps) {
        this.componentProps = componentProps;
    }

    public Boolean getSkip() {
        return skip;
    }

    public void setSkip(Boolean skip) {
        this.skip = skip;
    }
}
