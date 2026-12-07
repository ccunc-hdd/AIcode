package com.huidiandian.ai.domain.agent;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.Date;

/**
 * 智能体页面关联表（伴随时调用） ai_agent_page_rel
 *
 * @author huidiandian
 */
public class AiAgentPageRel {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long agentId;
    private Long pageId;
    private String pageCode;
    private String pageName;
    private Long appId;
    private String drawerPosition;
    private String drawerWidth;
    private String buttonPosition;
    private String buttonLabel;
    private String buttonIcon;
    private String enabled;
    private Integer sortOrder;
    /** OCTOP 对话页嵌入地址（非数据库字段，按平台 octop.base-url 动态生成） */
    private String embedUrl;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public Long getAgentId() { return agentId; }
    public void setPageId(Long pageId) { this.pageId = pageId; }
    public Long getPageId() { return pageId; }
    public void setPageCode(String pageCode) { this.pageCode = pageCode; }
    public String getPageCode() { return pageCode; }
    public void setPageName(String pageName) { this.pageName = pageName; }
    public String getPageName() { return pageName; }
    public void setAppId(Long appId) { this.appId = appId; }
    public Long getAppId() { return appId; }
    public void setDrawerPosition(String drawerPosition) { this.drawerPosition = drawerPosition; }
    public String getDrawerPosition() { return drawerPosition; }
    public void setDrawerWidth(String drawerWidth) { this.drawerWidth = drawerWidth; }
    public String getDrawerWidth() { return drawerWidth; }
    public void setButtonPosition(String buttonPosition) { this.buttonPosition = buttonPosition; }
    public String getButtonPosition() { return buttonPosition; }
    public void setButtonLabel(String buttonLabel) { this.buttonLabel = buttonLabel; }
    public String getButtonLabel() { return buttonLabel; }
    public void setButtonIcon(String buttonIcon) { this.buttonIcon = buttonIcon; }
    public String getButtonIcon() { return buttonIcon; }
    public void setEnabled(String enabled) { this.enabled = enabled; }
    public String getEnabled() { return enabled; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getSortOrder() { return sortOrder; }
    public void setEmbedUrl(String embedUrl) { this.embedUrl = embedUrl; }
    public String getEmbedUrl() { return embedUrl; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public String getCreateBy() { return createBy; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getCreateTime() { return createTime; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
    public String getUpdateBy() { return updateBy; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public Date getUpdateTime() { return updateTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("agentId", getAgentId())
            .append("pageId", getPageId()).append("pageCode", getPageCode())
            .append("pageName", getPageName()).append("appId", getAppId())
            .append("drawerPosition", getDrawerPosition()).append("buttonPosition", getButtonPosition())
            .append("buttonLabel", getButtonLabel()).append("enabled", getEnabled())
            .append("sortOrder", getSortOrder()).append("embedUrl", getEmbedUrl())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime()).append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime()).toString();
    }
}
