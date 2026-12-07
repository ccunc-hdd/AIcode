package com.huidiandian.lowcode.domain;

import java.io.Serializable;

/**
 * 低代码数据关系中间表 sys_lc_data_relation
 * 
 * @author antigravity
 */
public class SysLcDataRelation implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 主表物理表名 */
    private String mainTable;

    /** 主表数据ID */
    private Long mainId;

    /** 主表中的字段名 */
    private String fieldName;

    /** 关联的子表物理表名 */
    private String relateTable;

    /** 关联的子表数据ID */
    private Long relateId;

    /** 多选时的排序值 */
    private Integer sortOrder;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMainTable() {
        return mainTable;
    }

    public void setMainTable(String mainTable) {
        this.mainTable = mainTable;
    }

    public Long getMainId() {
        return mainId;
    }

    public void setMainId(Long mainId) {
        this.mainId = mainId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getRelateTable() {
        return relateTable;
    }

    public void setRelateTable(String relateTable) {
        this.relateTable = relateTable;
    }

    public Long getRelateId() {
        return relateId;
    }

    public void setRelateId(Long relateId) {
        this.relateId = relateId;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    @Override
    public String toString() {
        return "SysLcDataRelation{" +
                "id=" + id +
                ", mainTable='" + mainTable + '\'' +
                ", mainId=" + mainId +
                ", fieldName='" + fieldName + '\'' +
                ", relateTable='" + relateTable + '\'' +
                ", relateId=" + relateId +
                ", sortOrder=" + sortOrder +
                '}';
    }
}
