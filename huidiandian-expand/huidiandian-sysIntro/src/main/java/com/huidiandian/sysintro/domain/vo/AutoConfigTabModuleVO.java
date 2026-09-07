package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 自动配置选项卡结果-模块项视图对象
 * 
 * @author huidiandian
 */
public class AutoConfigTabModuleVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 模块名称 */
    private String moduleName;

    /** 开启选项卡显示的字段数量 */
    private int fieldCount;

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

    public int getFieldCount() {
        return fieldCount;
    }

    public void setFieldCount(int fieldCount) {
        this.fieldCount = fieldCount;
    }
}
