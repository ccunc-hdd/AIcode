package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 列表字段精简：模块保留显示的单个基础字段视图对象
 *
 * @author huidiandian
 */
public class ListTrimFieldVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 字段ID */
    private Long columnId;

    /** 字段物理名称 */
    private String columnName;

    /** 字段描述（中文） */
    private String columnComment;

    /** 组件类型 */
    private String componentType;

    public Long getColumnId() {
        return columnId;
    }

    public void setColumnId(Long columnId) {
        this.columnId = columnId;
    }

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
