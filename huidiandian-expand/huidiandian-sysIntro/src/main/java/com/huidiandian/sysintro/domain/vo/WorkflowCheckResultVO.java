package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 模块工作流检查结果视图对象（向导步骤3：配置工作流）
 * 包含参与判定的模块清单与已发布的工作流定义列表
 *
 * @author huidiandian
 */
public class WorkflowCheckResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块工作流检查列表 */
    private List<ModuleWorkflowCheckVO> modules;

    /** 已发布的工作流定义列表 */
    private List<PublishedFlowVO> flows;

    public List<ModuleWorkflowCheckVO> getModules() {
        return modules;
    }

    public void setModules(List<ModuleWorkflowCheckVO> modules) {
        this.modules = modules;
    }

    public List<PublishedFlowVO> getFlows() {
        return flows;
    }

    public void setFlows(List<PublishedFlowVO> flows) {
        this.flows = flows;
    }
}
