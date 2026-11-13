package com.huidiandian.ai.domain.agent;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 智能体需求分析表 ai_agent_requirement
 *
 * @author huidiandian
 */
public class AiAgentRequirement extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private String agentName;
    private Long appId;
    private Long subsystemId;
    private String subsystemName;
    private String moduleName;
    private String pageName;
    private String isKeyPage;
    private String functionSummary;
    private String designSummary;
    private String promptSummary;
    private String skillSummary;
    private String mcpSummary;
    private String knowledgeSummary;
    private String requirementDocUrl;
    private String analysisStatus;
    private String sourceDocRefs;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }

    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }

    public void setAgentName(String agentName) { this.agentName = agentName; }
    public String getAgentName() { return agentName; }

    public void setAppId(Long appId) { this.appId = appId; }
    public Long getAppId() { return appId; }

    public void setSubsystemId(Long subsystemId) { this.subsystemId = subsystemId; }
    public Long getSubsystemId() { return subsystemId; }

    public void setSubsystemName(String subsystemName) { this.subsystemName = subsystemName; }
    public String getSubsystemName() { return subsystemName; }

    public void setModuleName(String moduleName) { this.moduleName = moduleName; }
    public String getModuleName() { return moduleName; }

    public void setPageName(String pageName) { this.pageName = pageName; }
    public String getPageName() { return pageName; }

    public void setIsKeyPage(String isKeyPage) { this.isKeyPage = isKeyPage; }
    public String getIsKeyPage() { return isKeyPage; }

    public void setFunctionSummary(String functionSummary) { this.functionSummary = functionSummary; }
    public String getFunctionSummary() { return functionSummary; }

    public void setDesignSummary(String designSummary) { this.designSummary = designSummary; }
    public String getDesignSummary() { return designSummary; }

    public void setPromptSummary(String promptSummary) { this.promptSummary = promptSummary; }
    public String getPromptSummary() { return promptSummary; }

    public void setSkillSummary(String skillSummary) { this.skillSummary = skillSummary; }
    public String getSkillSummary() { return skillSummary; }

    public void setMcpSummary(String mcpSummary) { this.mcpSummary = mcpSummary; }
    public String getMcpSummary() { return mcpSummary; }

    public void setKnowledgeSummary(String knowledgeSummary) { this.knowledgeSummary = knowledgeSummary; }
    public String getKnowledgeSummary() { return knowledgeSummary; }

    public void setRequirementDocUrl(String requirementDocUrl) { this.requirementDocUrl = requirementDocUrl; }
    public String getRequirementDocUrl() { return requirementDocUrl; }

    public void setAnalysisStatus(String analysisStatus) { this.analysisStatus = analysisStatus; }
    public String getAnalysisStatus() { return analysisStatus; }

    public void setSourceDocRefs(String sourceDocRefs) { this.sourceDocRefs = sourceDocRefs; }
    public String getSourceDocRefs() { return sourceDocRefs; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("agentName", getAgentName()).append("appId", getAppId())
            .append("subsystemId", getSubsystemId()).append("subsystemName", getSubsystemName())
            .append("moduleName", getModuleName()).append("pageName", getPageName())
            .append("isKeyPage", getIsKeyPage()).append("functionSummary", getFunctionSummary())
            .append("designSummary", getDesignSummary()).append("promptSummary", getPromptSummary())
            .append("skillSummary", getSkillSummary()).append("mcpSummary", getMcpSummary())
            .append("knowledgeSummary", getKnowledgeSummary()).append("requirementDocUrl", getRequirementDocUrl())
            .append("analysisStatus", getAnalysisStatus()).append("sourceDocRefs", getSourceDocRefs())
            .append("createBy", getCreateBy()).append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy()).append("updateTime", getUpdateTime())
            .toString();
    }
}
