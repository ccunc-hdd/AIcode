package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 字段分组保存结果视图对象
 * 
 * @author huidiandian
 */
public class FieldGroupSaveResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块名称 */
    private String moduleName;

    /** 新插入的分组数量 */
    private Integer groupCount;

    /** 参与分组的字段数量 */
    private Integer fieldCount;

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public Integer getGroupCount() {
        return groupCount;
    }

    public void setGroupCount(Integer groupCount) {
        this.groupCount = groupCount;
    }

    public Integer getFieldCount() {
        return fieldCount;
    }

    public void setFieldCount(Integer fieldCount) {
        this.fieldCount = fieldCount;
    }
}
