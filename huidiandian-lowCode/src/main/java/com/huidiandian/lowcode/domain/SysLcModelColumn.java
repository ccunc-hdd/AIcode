package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 低代码模型字段元数据对象 sys_lc_model_column
 */
public class SysLcModelColumn implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模型列ID */
    private Long id;

    /** 归属模型表ID */
    private Long tableId;

    /** 列名称(物理字段名) */
    private String columnName;

    /** 列描述(中文) */
    private String columnComment;

    /** 物理字段类型(如: varchar(255)) */
    private String columnType;

    /** 前端表单组件类型(如: input-text) */
    private String componentType;

    /** 是否必填（1是，0否） */
    private Integer isRequired;

    /** 是否列表显示（1是，0否） */
    private Integer isList;

    /** 是否查询字段（1是，0否） */
    private Integer isQuery;

    /** 查询方式（EQ, NE, GT, LT, LIKE, BETWEEN等） */
    private String queryType;

    /** 字典类型 */
    private String dictType;

    /** 字段类别（default默认字段，business业务字段） */
    private String columnCategory;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    /** 逻辑删除标识（0代表存在 2代表删除） */
    private String delFlag;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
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

    public String getColumnType() {
        return columnType;
    }

    public void setColumnType(String columnType) {
        this.columnType = columnType;
    }

    public String getComponentType() {
        return componentType;
    }

    public void setComponentType(String componentType) {
        this.componentType = componentType;
    }

    public Integer getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(Integer isRequired) {
        this.isRequired = isRequired;
    }

    public Integer getIsList() {
        return isList;
    }

    public void setIsList(Integer isList) {
        this.isList = isList;
    }

    public Integer getIsQuery() {
        return isQuery;
    }

    public void setIsQuery(Integer isQuery) {
        this.isQuery = isQuery;
    }

    public String getQueryType() {
        return queryType;
    }

    public void setQueryType(String queryType) {
        this.queryType = queryType;
    }

    public String getDictType() {
        return dictType;
    }

    public void setDictType(String dictType) {
        this.dictType = dictType;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(String updateBy) {
        this.updateBy = updateBy;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getColumnCategory() {
        return columnCategory;
    }

    public void setColumnCategory(String columnCategory) {
        this.columnCategory = columnCategory;
    }

    @Override
    public String toString() {
        return "SysLcModelColumn{" +
                "id=" + id +
                ", tableId=" + tableId +
                ", columnName='" + columnName + '\'' +
                ", columnComment='" + columnComment + '\'' +
                ", columnType='" + columnType + '\'' +
                ", componentType='" + componentType + '\'' +
                ", isRequired=" + isRequired +
                ", isList=" + isList +
                ", isQuery=" + isQuery +
                ", queryType='" + queryType + '\'' +
                ", dictType='" + dictType + '\'' +
                ", columnCategory='" + columnCategory + '\'' +
                ", createBy='" + createBy + '\'' +
                ", createTime=" + createTime +
                ", updateBy='" + updateBy + '\'' +
                ", updateTime=" + updateTime +
                ", delFlag='" + delFlag + '\'' +
                '}';
    }
}
