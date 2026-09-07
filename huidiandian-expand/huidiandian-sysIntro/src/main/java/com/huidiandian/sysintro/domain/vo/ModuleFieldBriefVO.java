package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 模块字段简要信息视图对象（用于 AI 分组提示词注入）
 * 
 * @author huidiandian
 */
public class ModuleFieldBriefVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 物理字段名 */
    private String columnName;

    /** 字段名称(中文注释) */
    private String columnComment;

    /** 组件类型（input/select/date-picker/upload/remark 等） */
    private String componentType;

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getColumnComment() {
        return columnComment;
    }

    public void setColumnComment(String columnComment) {
        this.columnComment = columnComment;
    }

    public String getComponentType() {
        return componentType;
    }

    public void setComponentType(String componentType) {
        this.componentType = componentType;
    }
}
