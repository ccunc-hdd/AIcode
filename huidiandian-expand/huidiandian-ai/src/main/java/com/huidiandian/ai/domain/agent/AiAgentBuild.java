package com.huidiandian.ai.domain.agent;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.Date;

/**
 * 智能体构建记录表 ai_agent_build
 *
 * @author huidiandian
 */
public class AiAgentBuild {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private Integer buildVersion;
    private String buildTrigger;
    private String buildStatus;
    private Long octopAgentId;
    private String octopAgentSlug;
    private String octopAgentCreated;
    private String octopSkillsConfigured;
    private String octopMcpConfigured;
    private String octopKnowledgeUploaded;
    /** 构建结构化步骤(JSON)：R2 */
    private String stepsJson;
    /** OCTOP MCP 实际挂载结果(1已挂载 0未挂载)，区别于 octop_mcp_configured(本地已配置)：R5 */
    private String octopMcpMounted;
    /** OCTOP 知识库实际挂载结果(1已挂载 0未挂载)，区别于 octop_knowledge_uploaded(本地已配置)：R5 */
    private String octopKnowledgeMounted;
    private Date buildStartTime;
    private Date buildEndTime;
    private Long buildDurationMs;
    private String buildLog;
    private String buildErrorMsg;
    private String createBy;
    private Date createTime;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }
    public void setBuildVersion(Integer buildVersion) { this.buildVersion = buildVersion; }
    public Integer getBuildVersion() { return buildVersion; }
    public void setBuildTrigger(String buildTrigger) { this.buildTrigger = buildTrigger; }
    public String getBuildTrigger() { return buildTrigger; }
    public void setBuildStatus(String buildStatus) { this.buildStatus = buildStatus; }
    public String getBuildStatus() { return buildStatus; }
    public void setOctopAgentId(Long octopAgentId) { this.octopAgentId = octopAgentId; }
    public Long getOctopAgentId() { return octopAgentId; }
    public void setOctopAgentSlug(String octopAgentSlug) { this.octopAgentSlug = octopAgentSlug; }
    public String getOctopAgentSlug() { return octopAgentSlug; }
    public void setOctopAgentCreated(String octopAgentCreated) { this.octopAgentCreated = octopAgentCreated; }
    public String getOctopAgentCreated() { return octopAgentCreated; }
    public void setOctopSkillsConfigured(String octopSkillsConfigured) { this.octopSkillsConfigured = octopSkillsConfigured; }
    public String getOctopSkillsConfigured() { return octopSkillsConfigured; }
    public void setOctopMcpConfigured(String octopMcpConfigured) { this.octopMcpConfigured = octopMcpConfigured; }
    public String getOctopMcpConfigured() { return octopMcpConfigured; }
    public void setOctopKnowledgeUploaded(String octopKnowledgeUploaded) { this.octopKnowledgeUploaded = octopKnowledgeUploaded; }
    public String getOctopKnowledgeUploaded() { return octopKnowledgeUploaded; }
    public void setStepsJson(String stepsJson) { this.stepsJson = stepsJson; }
    public String getStepsJson() { return stepsJson; }
    public void setOctopMcpMounted(String octopMcpMounted) { this.octopMcpMounted = octopMcpMounted; }
    public String getOctopMcpMounted() { return octopMcpMounted; }
    public void setOctopKnowledgeMounted(String octopKnowledgeMounted) { this.octopKnowledgeMounted = octopKnowledgeMounted; }
    public String getOctopKnowledgeMounted() { return octopKnowledgeMounted; }
    public void setBuildStartTime(Date buildStartTime) { this.buildStartTime = buildStartTime; }
    public Date getBuildStartTime() { return buildStartTime; }
    public void setBuildEndTime(Date buildEndTime) { this.buildEndTime = buildEndTime; }
    public Date getBuildEndTime() { return buildEndTime; }
    public void setBuildDurationMs(Long buildDurationMs) { this.buildDurationMs = buildDurationMs; }
    public Long getBuildDurationMs() { return buildDurationMs; }
    public void setBuildLog(String buildLog) { this.buildLog = buildLog; }
    public String getBuildLog() { return buildLog; }
    public void setBuildErrorMsg(String buildErrorMsg) { this.buildErrorMsg = buildErrorMsg; }
    public String getBuildErrorMsg() { return buildErrorMsg; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public String getCreateBy() { return createBy; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getCreateTime() { return createTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("buildVersion", getBuildVersion()).append("buildTrigger", getBuildTrigger())
            .append("buildStatus", getBuildStatus()).append("octopAgentId", getOctopAgentId())
            .append("buildStartTime", getBuildStartTime()).append("buildEndTime", getBuildEndTime())
            .append("buildDurationMs", getBuildDurationMs()).append("createBy", getCreateBy())
            .append("createTime", getCreateTime()).toString();
    }
}
