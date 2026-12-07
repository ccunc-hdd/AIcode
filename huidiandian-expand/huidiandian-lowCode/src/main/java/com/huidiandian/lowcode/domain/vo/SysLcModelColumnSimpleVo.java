package com.huidiandian.lowcode.domain.vo;

import java.io.Serializable;

public class SysLcModelColumnSimpleVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;

    private String columnName;

    private String columnComment;

    private String componentType;

    private Integer isList;

    private Integer isQuery;

    private Integer sortOrder;

    private String options;

    /** 选项数据源类型：remote / text */
    private String optionType;

    private Integer isRequired;

    private Integer isInsert;

    private Integer isEdit;

    private Integer isDetail;

    private Integer selectLimit;

    private String dateFormat;

    private String relate;

    private String relateType;

    /** 是否启用自动编写（1是，0否） */
    private Integer autoWrite;

    /** 自动编写提示词ID（ai_prompt.id） */
    private Long autoWritePromptId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public String getOptionType() {
        return optionType;
    }

    public void setOptionType(String optionType) {
        this.optionType = optionType;
    }

    public Integer getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(Integer isRequired) {
        this.isRequired = isRequired;
    }

    public Integer getIsInsert() {
        return isInsert;
    }

    public void setIsInsert(Integer isInsert) {
        this.isInsert = isInsert;
    }

    public Integer getIsEdit() {
        return isEdit;
    }

    public void setIsEdit(Integer isEdit) {
        this.isEdit = isEdit;
    }

    public Integer getIsDetail() {
        return isDetail;
    }

    public void setIsDetail(Integer isDetail) {
        this.isDetail = isDetail;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    public String getRelate() {
        return relate;
    }

    public void setRelate(String relate) {
        this.relate = relate;
    }

    public String getRelateType() {
        return relateType;
    }

    public void setRelateType(String relateType) {
        this.relateType = relateType;
    }

    public Integer getSelectLimit() {
        return selectLimit;
    }

    public void setSelectLimit(Integer selectLimit) {
        this.selectLimit = selectLimit;
    }

    public Integer getAutoWrite() {
        return autoWrite;
    }

    public void setAutoWrite(Integer autoWrite) {
        this.autoWrite = autoWrite;
    }

    public Long getAutoWritePromptId() {
        return autoWritePromptId;
    }

    public void setAutoWritePromptId(Long autoWritePromptId) {
        this.autoWritePromptId = autoWritePromptId;
    }
}
