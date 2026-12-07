package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 已发布工作流定义视图对象（向导步骤3：配置工作流）
 *
 * @author huidiandian
 */
public class PublishedFlowVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 流程编码 */
    private String flowCode;

    /** 流程名称 */
    private String flowName;

    /** 流程版本 */
    private String flowVersion;

    public String getFlowCode() {
        return flowCode;
    }

    public void setFlowCode(String flowCode) {
        this.flowCode = flowCode;
    }

    public String getFlowName() {
        return flowName;
    }

    public void setFlowName(String flowName) {
        this.flowName = flowName;
    }

    public String getFlowVersion() {
        return flowVersion;
    }

    public void setFlowVersion(String flowVersion) {
        this.flowVersion = flowVersion;
    }
}
