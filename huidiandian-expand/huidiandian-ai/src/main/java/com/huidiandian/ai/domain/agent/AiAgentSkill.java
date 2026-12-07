package com.huidiandian.ai.domain.agent;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 智能体Skill技能表 ai_agent_skill
 *
 * @author huidiandian
 */
public class AiAgentSkill extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private String skillName;
    private String skillSlug;
    private String skillDescription;
    private String skillSource;
    private String skillType;
    private String skillContent;
    private String octopSkillSlug;
    private Long octopPackageId;
    private String enabled;
    private Integer sortOrder;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }
    public void setSkillName(String skillName) { this.skillName = skillName; }
    public String getSkillName() { return skillName; }
    public void setSkillSlug(String skillSlug) { this.skillSlug = skillSlug; }
    public String getSkillSlug() { return skillSlug; }
    public void setSkillDescription(String skillDescription) { this.skillDescription = skillDescription; }
    public String getSkillDescription() { return skillDescription; }
    public void setSkillSource(String skillSource) { this.skillSource = skillSource; }
    public String getSkillSource() { return skillSource; }
    public void setSkillType(String skillType) { this.skillType = skillType; }
    public String getSkillType() { return skillType; }
    public void setSkillContent(String skillContent) { this.skillContent = skillContent; }
    public String getSkillContent() { return skillContent; }
    public void setOctopSkillSlug(String octopSkillSlug) { this.octopSkillSlug = octopSkillSlug; }
    public String getOctopSkillSlug() { return octopSkillSlug; }
    public void setOctopPackageId(Long octopPackageId) { this.octopPackageId = octopPackageId; }
    public Long getOctopPackageId() { return octopPackageId; }
    public void setEnabled(String enabled) { this.enabled = enabled; }
    public String getEnabled() { return enabled; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getSortOrder() { return sortOrder; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("skillName", getSkillName()).append("skillSlug", getSkillSlug())
            .append("skillSource", getSkillSource()).append("skillType", getSkillType())
            .append("enabled", getEnabled()).append("sortOrder", getSortOrder())
            .append("createBy", getCreateBy()).append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy()).append("updateTime", getUpdateTime())
            .toString();
    }
}
