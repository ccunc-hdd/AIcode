package com.huidiandian.ai.domain.vo;

/**
 * AI提示词请求参数VO
 *
 * @author huidiandian
 */
public class PromptReqVo {

    /** ID */
    private String id;

    /** 子系统ID */
    private String nodeId;

    /** 模块ID */
    private String moduleId;

    /** 字段ID */
    private String columnId;

    /** 模板ID */
    private String templateId;

    /** 数据编号 */
    private String dataId;

    /** 数据接口ID */
    private String dataServiceId;

    /** 已选择模型IDs（逗号分隔） */
    private String selectedModelIds;

    /** 角色ID（智配权限等场景注入当前角色名称） */
    private String roleId;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getModuleId() {
        return moduleId;
    }

    public void setModuleId(String moduleId) {
        this.moduleId = moduleId;
    }

    public String getColumnId() {
        return columnId;
    }

    public void setColumnId(String columnId) {
        this.columnId = columnId;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    public String getDataServiceId() {
        return dataServiceId;
    }

    public void setDataServiceId(String dataServiceId) {
        this.dataServiceId = dataServiceId;
    }

    public String getSelectedModelIds() {
        return selectedModelIds;
    }

    public void setSelectedModelIds(String selectedModelIds) {
        this.selectedModelIds = selectedModelIds;
    }

    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }
}
