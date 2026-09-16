package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 左图字段批量配置结果视图对象
 *
 * @author huidiandian
 */
public class LeftImageConfigResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 本次配置图片字段的模块数量 */
    private Integer moduleCount;

    /** 配置明细（模块 -> 设置为图片字段的媒体字段） */
    private List<LeftImageCheckVO> items;

    public Integer getModuleCount() {
        return moduleCount;
    }

    public void setModuleCount(Integer moduleCount) {
        this.moduleCount = moduleCount;
    }

    public List<LeftImageCheckVO> getItems() {
        return items;
    }

    public void setItems(List<LeftImageCheckVO> items) {
        this.items = items;
    }
}
