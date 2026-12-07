package com.huidiandian.sysintro.domain.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 工作流配置保存请求对象（向导步骤3：配置工作流）
 *
 * @author huidiandian
 */
public class WorkflowSaveDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** AI 判定结果列表（每个模块是否需要启用工作流） */
    private List<WorkflowItem> items;

    /**
     * 单个模块的工作流判定结果
     */
    public static class WorkflowItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 模块ID */
        private Long moduleId;

        /** 是否启用工作流（0禁用 1启用） */
        private String enabled;

        /** 绑定的已发布流程编码（enabled=1 时必填） */
        private String flowCode;

        public Long getModuleId() {
            return moduleId;
        }

        public void setModuleId(Long moduleId) {
            this.moduleId = moduleId;
        }

        public String getEnabled() {
            return enabled;
        }

        public void setEnabled(String enabled) {
            this.enabled = enabled;
        }

        public String getFlowCode() {
            return flowCode;
        }

        public void setFlowCode(String flowCode) {
            this.flowCode = flowCode;
        }
    }

    public List<WorkflowItem> getItems() {
        return items;
    }

    public void setItems(List<WorkflowItem> items) {
        this.items = items;
    }
}
