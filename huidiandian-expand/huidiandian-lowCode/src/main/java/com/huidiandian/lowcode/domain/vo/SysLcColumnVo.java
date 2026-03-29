package com.huidiandian.lowcode.domain.vo;

import java.io.Serializable;

/**
 * 低代码字段配置精简识图对象 (用于关联配置项)
 *
 * @author antigravity
 * @date 2026-03-26
 */
public class SysLcColumnVo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 字段物理名 */
    private String columnName;

    /** 字段显示名称 (注释) */
    private String columnComment;

    /** 字段展示对应的组件类型 (映射给前端 htmlType) */
    private String htmlType;

    /** 字段物理类型 (BIGINT, VARCHAR 等) */
    private String columnType;

    /** 是否必填 ("1" 为必填) */
    private String isRequired;

    /** 搜索配置 */
    private String relateSearch;

    /** 备选项 (用于静态选择项) */
    private String options;

    /** 数据项类型 */
    private String optionType;

    /** 关联外部表的配置 */
    private String relate;

    /** 单选/多选限制 */
    private Integer selectLimit;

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

    public String getHtmlType() {
        return htmlType;
    }

    public void setHtmlType(String htmlType) {
        this.htmlType = htmlType;
    }

    public String getColumnType() {
        return columnType;
    }

    public void setColumnType(String columnType) {
        this.columnType = columnType;
    }

    public String getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(String isRequired) {
        this.isRequired = isRequired;
    }

    public String getRelateSearch() {
        return relateSearch;
    }

    public void setRelateSearch(String relateSearch) {
        this.relateSearch = relateSearch;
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

    public String getRelate() {
        return relate;
    }

    public void setRelate(String relate) {
        this.relate = relate;
    }

    public Integer getSelectLimit() {
        return selectLimit;
    }

    public void setSelectLimit(Integer selectLimit) {
        this.selectLimit = selectLimit;
    }
}
