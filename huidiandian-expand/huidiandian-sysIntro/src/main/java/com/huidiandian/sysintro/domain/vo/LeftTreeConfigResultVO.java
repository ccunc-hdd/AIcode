package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 左树字段批量配置结果视图对象
 *
 * @author huidiandian
 */
public class LeftTreeConfigResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 本次配置左树显示的模块数量 */
    private Integer moduleCount;

    /** 配置明细（模块 -> 设置为左树显示的字段） */
    private List<LeftTreeCheckVO> items;

    public Integer getModuleCount() {
        return moduleCount;
    }

    public void setModuleCount(Integer moduleCount) {
        this.moduleCount = moduleCount;
    }

    public List<LeftTreeCheckVO> getItems() {
        return items;
    }

    public void setItems(List<LeftTreeCheckVO> items) {
        this.items = items;
    }
}
