package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 自动配置选项卡结果视图对象
 * 
 * @author huidiandian
 */
public class AutoConfigTabResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 处理的模块数量 */
    private int moduleCount;

    /** 开启选项卡显示的字段总数量 */
    private int fieldCount;

    /** 处理的模块明细 */
    private List<AutoConfigTabModuleVO> modules = new ArrayList<>();

    public int getModuleCount() {
        return moduleCount;
    }

    public void setModuleCount(int moduleCount) {
        this.moduleCount = moduleCount;
    }

    public int getFieldCount() {
        return fieldCount;
    }

    public void setFieldCount(int fieldCount) {
        this.fieldCount = fieldCount;
    }

    public List<AutoConfigTabModuleVO> getModules() {
        return modules;
    }

    public void setModules(List<AutoConfigTabModuleVO> modules) {
        this.modules = modules;
    }
}
