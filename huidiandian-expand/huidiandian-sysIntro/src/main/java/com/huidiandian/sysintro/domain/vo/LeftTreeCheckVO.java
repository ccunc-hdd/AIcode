package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 左树字段配置检查项视图对象（单个模块：拟设置为左树显示的字段）
 *
 * @author huidiandian
 */
public class LeftTreeCheckVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 模块名称 */
    private String moduleName;

    /** 物理表名 */
    private String tableName;

    /** 所属分类名称 */
    private String subsystemName;

    /** 模块排序号 */
    private Integer orderNum;

    /** 拟设置为左树显示的字段ID */
    private Long columnId;

    /** 字段物理名称 */
    private String columnName;

    /** 字段描述（中文） */
    private String columnComment;

    /** 组件类型 */
    private String componentType;

    /** 选项数量（分类树节点数-1 或文本选项数） */
    private Integer optionCount;

    public Long getModuleId() {
        return moduleId;
    }

    public void setModuleId(Long moduleId) {
        this.moduleId = moduleId;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getSubsystemName() {
        return subsystemName;
    }

    public void setSubsystemName(String subsystemName) {
        this.subsystemName = subsystemName;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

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

    public Integer getOptionCount() {
        return optionCount;
    }

    public void setOptionCount(Integer optionCount) {
        this.optionCount = optionCount;
    }
}
