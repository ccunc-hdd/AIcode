package com.huidiandian.ai.domain.agent;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.Date;

/**
 * 智能体运行监测表 ai_agent_monitor
 *
 * @author huidiandian
 */
public class AiAgentMonitor {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private String agentName;
    private Long octopAgentId;
    private String octopAgentSlug;
    private String agentState;
    private String octopState;
    private String localState;
    private String healthy;
    private String checkMethod;
    private Date lastCheckTime;
    private Date monitorTime;
    private String lastErrorMsg;
    private Date statDate;
    private Integer totalCalls;
    private Integer successfulCalls;
    private Integer failedCalls;
    private Long totalTokensIn;
    private Long totalTokensOut;
    private Long avgResponseMs;
    private Integer toolsCalledCount;
    private Integer knowledgeHitsCount;
    private Date createTime;
    private Date updateTime;

    // ---- getter/setter ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }
    public Long getOctopAgentId() { return octopAgentId; }
    public void setOctopAgentId(Long octopAgentId) { this.octopAgentId = octopAgentId; }
    public String getOctopAgentSlug() { return octopAgentSlug; }
    public void setOctopAgentSlug(String octopAgentSlug) { this.octopAgentSlug = octopAgentSlug; }
    public String getAgentState() { return agentState; }
    public void setAgentState(String agentState) { this.agentState = agentState; }
    public String getOctopState() { return octopState; }
    public void setOctopState(String octopState) { this.octopState = octopState; }
    public String getLocalState() { return localState; }
    public void setLocalState(String localState) { this.localState = localState; }
    public String getHealthy() { return healthy; }
    public void setHealthy(String healthy) { this.healthy = healthy; }
    public String getCheckMethod() { return checkMethod; }
    public void setCheckMethod(String checkMethod) { this.checkMethod = checkMethod; }
    public Date getLastCheckTime() { return lastCheckTime; }
    public void setLastCheckTime(Date lastCheckTime) { this.lastCheckTime = lastCheckTime; }
    public Date getMonitorTime() { return monitorTime; }
    public void setMonitorTime(Date monitorTime) { this.monitorTime = monitorTime; }
    public String getLastErrorMsg() { return lastErrorMsg; }
    public void setLastErrorMsg(String lastErrorMsg) { this.lastErrorMsg = lastErrorMsg; }
    public Date getStatDate() { return statDate; }
    public void setStatDate(Date statDate) { this.statDate = statDate; }
    public Integer getTotalCalls() { return totalCalls; }
    public void setTotalCalls(Integer totalCalls) { this.totalCalls = totalCalls; }
    public Integer getSuccessfulCalls() { return successfulCalls; }
    public void setSuccessfulCalls(Integer successfulCalls) { this.successfulCalls = successfulCalls; }
    public Integer getFailedCalls() { return failedCalls; }
    public void setFailedCalls(Integer failedCalls) { this.failedCalls = failedCalls; }
    public Long getTotalTokensIn() { return totalTokensIn; }
    public void setTotalTokensIn(Long totalTokensIn) { this.totalTokensIn = totalTokensIn; }
    public Long getTotalTokensOut() { return totalTokensOut; }
    public void setTotalTokensOut(Long totalTokensOut) { this.totalTokensOut = totalTokensOut; }
    public Long getAvgResponseMs() { return avgResponseMs; }
    public void setAvgResponseMs(Long avgResponseMs) { this.avgResponseMs = avgResponseMs; }
    public Integer getToolsCalledCount() { return toolsCalledCount; }
    public void setToolsCalledCount(Integer toolsCalledCount) { this.toolsCalledCount = toolsCalledCount; }
    public Integer getKnowledgeHitsCount() { return knowledgeHitsCount; }
    public void setKnowledgeHitsCount(Integer knowledgeHitsCount) { this.knowledgeHitsCount = knowledgeHitsCount; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("octopAgentSlug", getOctopAgentSlug())
            .append("octopState", getOctopState()).append("localState", getLocalState())
            .append("healthy", getHealthy())
            .append("monitorTime", getMonitorTime())
            .toString();
    }
}
