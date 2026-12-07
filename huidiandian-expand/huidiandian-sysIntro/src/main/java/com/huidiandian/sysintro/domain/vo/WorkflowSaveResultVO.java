package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 工作流配置保存结果视图对象
 *
 * @author huidiandian
 */
public class WorkflowSaveResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 参与判定的模块数量 */
    private Integer moduleCount;

    /** 判定为启用工作流的模块数量 */
    private Integer enabledCount;

    public Integer getModuleCount() {
        return moduleCount;
    }

    public void setModuleCount(Integer moduleCount) {
        this.moduleCount = moduleCount;
    }

    public Integer getEnabledCount() {
        return enabledCount;
    }

    public void setEnabledCount(Integer enabledCount) {
        this.enabledCount = enabledCount;
    }
}
