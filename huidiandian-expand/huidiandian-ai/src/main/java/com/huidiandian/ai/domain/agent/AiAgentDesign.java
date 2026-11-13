package com.huidiandian.ai.domain.agent;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.math.BigDecimal;

/**
 * 智能体详细设计表 ai_agent_design
 *
 * @author huidiandian
 */
public class AiAgentDesign extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private Integer designVersion;
    private String designStatus;

    // 提示词设计
    private String promptRole;
    private String promptSystem;
    private String promptWelcome;
    private String promptQuickPrompts;

    // 配置参数
    private String configModel;
    private String configMbti;
    private BigDecimal configTemperature;
    private Integer configMaxTokens;
    private String configHitlPolicy;

    // 工作区配置
    private String workspaceManifest;
    private String workspaceSoulMd;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }

    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }

    public void setDesignVersion(Integer designVersion) { this.designVersion = designVersion; }
    public Integer getDesignVersion() { return designVersion; }

    public void setDesignStatus(String designStatus) { this.designStatus = designStatus; }
    public String getDesignStatus() { return designStatus; }

    public void setPromptRole(String promptRole) { this.promptRole = promptRole; }
    public String getPromptRole() { return promptRole; }

    public void setPromptSystem(String promptSystem) { this.promptSystem = promptSystem; }
    public String getPromptSystem() { return promptSystem; }

    public void setPromptWelcome(String promptWelcome) { this.promptWelcome = promptWelcome; }
    public String getPromptWelcome() { return promptWelcome; }

    public void setPromptQuickPrompts(String promptQuickPrompts) { this.promptQuickPrompts = promptQuickPrompts; }
    public String getPromptQuickPrompts() { return promptQuickPrompts; }

    public void setConfigModel(String configModel) { this.configModel = configModel; }
    public String getConfigModel() { return configModel; }

    public void setConfigMbti(String configMbti) { this.configMbti = configMbti; }
    public String getConfigMbti() { return configMbti; }

    public void setConfigTemperature(BigDecimal configTemperature) { this.configTemperature = configTemperature; }
    public BigDecimal getConfigTemperature() { return configTemperature; }

    public void setConfigMaxTokens(Integer configMaxTokens) { this.configMaxTokens = configMaxTokens; }
    public Integer getConfigMaxTokens() { return configMaxTokens; }

    public void setConfigHitlPolicy(String configHitlPolicy) { this.configHitlPolicy = configHitlPolicy; }
    public String getConfigHitlPolicy() { return configHitlPolicy; }

    public void setWorkspaceManifest(String workspaceManifest) { this.workspaceManifest = workspaceManifest; }
    public String getWorkspaceManifest() { return workspaceManifest; }

    public void setWorkspaceSoulMd(String workspaceSoulMd) { this.workspaceSoulMd = workspaceSoulMd; }
    public String getWorkspaceSoulMd() { return workspaceSoulMd; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("designVersion", getDesignVersion()).append("designStatus", getDesignStatus())
            .append("promptRole", getPromptRole()).append("configModel", getConfigModel())
            .append("configMbti", getConfigMbti()).append("createBy", getCreateBy())
            .append("createTime", getCreateTime()).append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime()).toString();
    }
}
