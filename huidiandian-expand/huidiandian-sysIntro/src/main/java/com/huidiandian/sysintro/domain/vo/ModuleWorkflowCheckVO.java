package com.huidiandian.sysintro.domain.vo;

import java.io.Serializable;

/**
 * 模块工作流检查视图对象（向导步骤3：配置工作流）
 *
 * @author huidiandian
 */
public class ModuleWorkflowCheckVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long moduleId;

    /** 模块名称（业务中文名，如：课程管理） */
    private String moduleName;

    /** 物理表名称 */
    private String tableName;

    /** 模型描述（业务说明，供 AI 判断用途） */
    private String moduleComment;

    /** 所属模块分类名称 */
    private String subsystemName;

    /** 模块排序号 */
    private Integer orderNum;

    /** 绑定的流程编码 */
    private String flowCode;

    /** 是否启用工作流（0禁用 1启用） */
    private String isWorkflowEnabled;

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

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getModuleComment() {
        return moduleComment;
    }

    public void setModuleComment(String moduleComment) {
        this.moduleComment = moduleComment;
    }

    public String getSubsystemName() {
        return subsystemName;
    }

    public void setSubsystemName(String subsystemName) {
        this.subsystemName = subsystemName;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public String getFlowCode() {
        return flowCode;
    }

    public void setFlowCode(String flowCode) {
        this.flowCode = flowCode;
    }

    public String getIsWorkflowEnabled() {
        return isWorkflowEnabled;
    }

    public void setIsWorkflowEnabled(String isWorkflowEnabled) {
        this.isWorkflowEnabled = isWorkflowEnabled;
    }
}
