package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 列表字段精简执行结果视图对象
 *
 * @author huidiandian
 */
public class ListTrimResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 实际精简的模块数 */
    private Integer moduleCount;

    /** 关闭列表显示的字段总数 */
    private Integer closeCount;

    /** 新开启列表显示的字段总数 */
    private Integer enableCount;

    /** 精简的模块明细 */
    private List<ListTrimCheckVO> items;

    public Integer getModuleCount() {
        return moduleCount;
    }

    public void setModuleCount(Integer moduleCount) {
        this.moduleCount = moduleCount;
    }

    public Integer getCloseCount() {
        return closeCount;
    }

    public void setCloseCount(Integer closeCount) {
        this.closeCount = closeCount;
    }

    public Integer getEnableCount() {
        return enableCount;
    }

    public void setEnableCount(Integer enableCount) {
        this.enableCount = enableCount;
    }

    public List<ListTrimCheckVO> getItems() {
        return items;
    }

    public void setItems(List<ListTrimCheckVO> items) {
        this.items = items;
    }
}
