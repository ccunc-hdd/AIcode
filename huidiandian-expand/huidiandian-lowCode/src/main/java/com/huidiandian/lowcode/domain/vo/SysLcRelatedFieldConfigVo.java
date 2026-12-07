package com.huidiandian.lowcode.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 关联字段配置详情视图对象
 *
 * @author antigravity
 * @date 2026-03-26
 */
public class SysLcRelatedFieldConfigVo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 关联字段自身的注释/标签 */
    private String columnComment;

    /** 弹窗类型 (select, multiple, insert) */
    private String dialogType;

    /** 关联的子表名 */
    private String relate;

    /** 多选限制数 */
    private Integer selectLimit;

    /** 关联子表及其模型ID */
    private Long relateTableId;

    /** 搜索配置 */
    private String relateSearch;
    
    /** 备选项 (用于静态选择配置) */
    private String options;

    /** 显示名称字段名 (默认取子表第一个详情展示字段) */
    private String showColumnName;

    /** 搜索列配置 */
    private List<SysLcColumnVo> searchColumns;

    /** 列表展示列配置 */
    private List<SysLcColumnVo> listColumns;

    public String getColumnComment() {
        return columnComment;
    }

    public void setColumnComment(String columnComment) {
        this.columnComment = columnComment;
    }

    public String getDialogType() {
        return dialogType;
    }

    public void setDialogType(String dialogType) {
        this.dialogType = dialogType;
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

    public Long getRelateTableId() {
        return relateTableId;
    }

    public void setRelateTableId(Long relateTableId) {
        this.relateTableId = relateTableId;
    }

    public String getShowColumnName() {
        return showColumnName;
    }

    public void setShowColumnName(String showColumnName) {
        this.showColumnName = showColumnName;
    }

    public List<SysLcColumnVo> getSearchColumns() {
        return searchColumns;
    }

    public void setSearchColumns(List<SysLcColumnVo> searchColumns) {
        this.searchColumns = searchColumns;
    }

    public List<SysLcColumnVo> getListColumns() {
        return listColumns;
    }

    public void setListColumns(List<SysLcColumnVo> listColumns) {
        this.listColumns = listColumns;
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
}
