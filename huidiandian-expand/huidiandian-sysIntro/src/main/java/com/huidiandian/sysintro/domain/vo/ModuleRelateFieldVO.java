package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 模块关联字段信息视图对象
 * 
 * @author huidiandian
 */
public class ModuleRelateFieldVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 物理字段名 */
    private String columnName;

    /** 字段名称(中文) */
    private String columnComment;

    /** 关联目标表名 */
    private String relateTableName;

    /** 关联目标模块名称 */
    private String relateModuleName;

    /** 选项卡显示（1开启，0或空未开启） */
    private String tabDisplay;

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

    public String getRelateTableName() {
        return relateTableName;
    }

    public void setRelateTableName(String relateTableName) {
        this.relateTableName = relateTableName;
    }

    public String getRelateModuleName() {
        return relateModuleName;
    }

    public void setRelateModuleName(String relateModuleName) {
        this.relateModuleName = relateModuleName;
    }

    public String getTabDisplay() {
        return tabDisplay;
    }

    public void setTabDisplay(String tabDisplay) {
        this.tabDisplay = tabDisplay;
    }
}
