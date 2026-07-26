package com.huidiandian.ai.domain.vo.convert;

import java.util.Map;

/**
 * 表单字段组件替换清单（S3/S6 产物）。
 */
public class FormFieldComponentOverride {

    private String nodePath;
    private String uiField;
    private String fieldType;
    private String component;
    private Map<String, Object> props;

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

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public Map<String, Object> getProps() {
        return props;
    }

    public void setProps(Map<String, Object> props) {
        this.props = props;
    }
}
