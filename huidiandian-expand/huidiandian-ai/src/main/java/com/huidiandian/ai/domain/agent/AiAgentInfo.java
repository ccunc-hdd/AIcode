package com.huidiandian.ai.domain.agent;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 智能体主表 ai_agent_info
 *
 * @author huidiandian
 */
public class AiAgentInfo extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 智能体名称 */
    private String agentName;

    /** 智能体编码（唯一标识） */
    private String agentCode;

    /** 智能体功能简介 */
    private String agentDescription;

    /** 智能体类别（业务助手、数据分析、流程审批等） */
    private String agentCategory;

    /** 所属应用系统ID */
    private Long appId;

    /** 所属子系统ID */
    private Long subsystemId;

    /** 关联模块（JSON数组） */
    private String relatedModules;

    /** 关联页面（JSON数组） */
    private String relatedPages;

    /** 是否重点页面关联（0否 1是） */
    private String isKeyPage;

    /** OCTOP系统中的智能体ID */
    private Long octopAgentId;

    /** OCTOP专家模板ID */
    private Long octopAgentExpertId;

    /** OCTOP Agent slug（字符串标识，API路由和对话页URL用） */
    private String octopAgentSlug;

    /** 状态：DRAFT/DESIGNED/BUILT/RUNNING/STOPPED */
    private String status;

    /** 智能体图标 */
    private String icon;

    /** 优先级 */
    private Integer priority;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }

    public void setAgentName(String agentName) { this.agentName = agentName; }
    public String getAgentName() { return agentName; }

    public void setAgentCode(String agentCode) { this.agentCode = agentCode; }
    public String getAgentCode() { return agentCode; }

    public void setAgentDescription(String agentDescription) { this.agentDescription = agentDescription; }
    public String getAgentDescription() { return agentDescription; }

    public void setAgentCategory(String agentCategory) { this.agentCategory = agentCategory; }
    public String getAgentCategory() { return agentCategory; }

    public void setAppId(Long appId) { this.appId = appId; }
    public Long getAppId() { return appId; }

    public void setSubsystemId(Long subsystemId) { this.subsystemId = subsystemId; }
    public Long getSubsystemId() { return subsystemId; }

    public void setRelatedModules(String relatedModules) { this.relatedModules = relatedModules; }
    public String getRelatedModules() { return relatedModules; }

    public void setRelatedPages(String relatedPages) { this.relatedPages = relatedPages; }
    public String getRelatedPages() { return relatedPages; }

    public void setIsKeyPage(String isKeyPage) { this.isKeyPage = isKeyPage; }
    public String getIsKeyPage() { return isKeyPage; }

    public void setOctopAgentId(Long octopAgentId) { this.octopAgentId = octopAgentId; }
    public Long getOctopAgentId() { return octopAgentId; }

    public void setOctopAgentExpertId(Long octopAgentExpertId) { this.octopAgentExpertId = octopAgentExpertId; }
    public Long getOctopAgentExpertId() { return octopAgentExpertId; }
    public void setOctopAgentSlug(String octopAgentSlug) { this.octopAgentSlug = octopAgentSlug; }
    public String getOctopAgentSlug() { return octopAgentSlug; }
    public void setStatus(String status) { this.status = status; }
    public String getStatus() { return status; }

    public void setIcon(String icon) { this.icon = icon; }
    public String getIcon() { return icon; }

    public void setPriority(Integer priority) { this.priority = priority; }
    public Integer getPriority() { return priority; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("agentName", getAgentName())
            .append("agentCode", getAgentCode())
            .append("agentDescription", getAgentDescription())
            .append("agentCategory", getAgentCategory())
            .append("appId", getAppId())
            .append("subsystemId", getSubsystemId())
            .append("relatedModules", getRelatedModules())
            .append("relatedPages", getRelatedPages())
            .append("isKeyPage", getIsKeyPage())
            .append("octopAgentId", getOctopAgentId())
            .append("octopAgentExpertId", getOctopAgentExpertId())
            .append("status", getStatus())
            .append("icon", getIcon())
            .append("priority", getPriority())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
