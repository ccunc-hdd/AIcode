package com.huidiandian.ai.domain.agent;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 智能体MCP工具表 ai_agent_mcp
 *
 * @author huidiandian
 */
public class AiAgentMcp extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private String mcpName;
    private String mcpDescription;
    private String mcpType;
    private String mcpUrl;
    private String mcpCommand;
    private String mcpArgs;
    private String mcpEnv;
    private String mcpTools;
    private String backendApiPath;
    private String backendApiMethods;
    private String authType;
    private String octopMcpServerName;
    private String enabled;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }
    public void setMcpName(String mcpName) { this.mcpName = mcpName; }
    public String getMcpName() { return mcpName; }
    public void setMcpDescription(String mcpDescription) { this.mcpDescription = mcpDescription; }
    public String getMcpDescription() { return mcpDescription; }
    public void setMcpType(String mcpType) { this.mcpType = mcpType; }
    public String getMcpType() { return mcpType; }
    public void setMcpUrl(String mcpUrl) { this.mcpUrl = mcpUrl; }
    public String getMcpUrl() { return mcpUrl; }
    public void setMcpCommand(String mcpCommand) { this.mcpCommand = mcpCommand; }
    public String getMcpCommand() { return mcpCommand; }
    public void setMcpArgs(String mcpArgs) { this.mcpArgs = mcpArgs; }
    public String getMcpArgs() { return mcpArgs; }
    public void setMcpEnv(String mcpEnv) { this.mcpEnv = mcpEnv; }
    public String getMcpEnv() { return mcpEnv; }
    public void setMcpTools(String mcpTools) { this.mcpTools = mcpTools; }
    public String getMcpTools() { return mcpTools; }
    public void setBackendApiPath(String backendApiPath) { this.backendApiPath = backendApiPath; }
    public String getBackendApiPath() { return backendApiPath; }
    public void setBackendApiMethods(String backendApiMethods) { this.backendApiMethods = backendApiMethods; }
    public String getBackendApiMethods() { return backendApiMethods; }
    public void setAuthType(String authType) { this.authType = authType; }
    public String getAuthType() { return authType; }
    public void setOctopMcpServerName(String octopMcpServerName) { this.octopMcpServerName = octopMcpServerName; }
    public String getOctopMcpServerName() { return octopMcpServerName; }
    public void setEnabled(String enabled) { this.enabled = enabled; }
    public String getEnabled() { return enabled; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("mcpName", getMcpName()).append("mcpType", getMcpType())
            .append("mcpUrl", getMcpUrl()).append("backendApiPath", getBackendApiPath())
            .append("authType", getAuthType()).append("enabled", getEnabled())
            .append("createBy", getCreateBy()).append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy()).append("updateTime", getUpdateTime())
            .toString();
    }
}
