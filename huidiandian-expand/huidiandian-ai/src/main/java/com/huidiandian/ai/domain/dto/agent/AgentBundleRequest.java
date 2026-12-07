package com.huidiandian.ai.domain.dto.agent;

import java.math.BigDecimal;
import java.util.List;

/**
 * R1 批量落库请求体：一次事务提交一个智能体的全部落库内容。
 * 字段名以工单 PLAT-AGENT-BATCH-001 §R1 为准，允许调用方按实际表列扩展。
 *
 * @author huidiandian
 */
public class AgentBundleRequest {

    /** 应用标识（与 X-App-Id 数据源键一致） */
    private String appKey;

    private AgentPart agent;
    private RequirementPart requirement;
    private DesignPart design;
    private List<SkillPart> skills;
    private List<McpPart> mcp;
    private List<KnowledgePart> knowledge;
    private List<PageRelPart> pageRel;
    private BuildOpts build;

    public String getAppKey() { return appKey; }
    public void setAppKey(String appKey) { this.appKey = appKey; }
    public AgentPart getAgent() { return agent; }
    public void setAgent(AgentPart agent) { this.agent = agent; }
    public RequirementPart getRequirement() { return requirement; }
    public void setRequirement(RequirementPart requirement) { this.requirement = requirement; }
    public DesignPart getDesign() { return design; }
    public void setDesign(DesignPart design) { this.design = design; }
    public List<SkillPart> getSkills() { return skills; }
    public void setSkills(List<SkillPart> skills) { this.skills = skills; }
    public List<McpPart> getMcp() { return mcp; }
    public void setMcp(List<McpPart> mcp) { this.mcp = mcp; }
    public List<KnowledgePart> getKnowledge() { return knowledge; }
    public void setKnowledge(List<KnowledgePart> knowledge) { this.knowledge = knowledge; }
    public List<PageRelPart> getPageRel() { return pageRel; }
    public void setPageRel(List<PageRelPart> pageRel) { this.pageRel = pageRel; }
    public BuildOpts getBuild() { return build; }
    public void setBuild(BuildOpts build) { this.build = build; }

    public static class AgentPart {
        private String agentCode;
        private String agentName;
        private String agentDescription;
        private Long appId;
        private Long subsystemId;
        /** 模块标识，实际库中存模块名/编码（字符串），用 Object 兼容数字与字符串 */
        private List<Object> moduleIds;
        /** 关联页面 ID，实际库中存 Long；用 Object 兼容极端情况 */
        private List<Object> relatedPages;
        private Integer isKeyPage;
        private Integer priority;
        private String status;
        private String icon;

        public String getAgentCode() { return agentCode; }
        public void setAgentCode(String agentCode) { this.agentCode = agentCode; }
        public String getAgentName() { return agentName; }
        public void setAgentName(String agentName) { this.agentName = agentName; }
        public String getAgentDescription() { return agentDescription; }
        public void setAgentDescription(String agentDescription) { this.agentDescription = agentDescription; }
        public Long getAppId() { return appId; }
        public void setAppId(Long appId) { this.appId = appId; }
        public Long getSubsystemId() { return subsystemId; }
        public void setSubsystemId(Long subsystemId) { this.subsystemId = subsystemId; }
        public List<Object> getModuleIds() { return moduleIds; }
        public void setModuleIds(List<Object> moduleIds) { this.moduleIds = moduleIds; }
        public List<Object> getRelatedPages() { return relatedPages; }
        public void setRelatedPages(List<Object> relatedPages) { this.relatedPages = relatedPages; }
        public Integer getIsKeyPage() { return isKeyPage; }
        public void setIsKeyPage(Integer isKeyPage) { this.isKeyPage = isKeyPage; }
        public Integer getPriority() { return priority; }
        public void setPriority(Integer priority) { this.priority = priority; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }
    }

    public static class RequirementPart {
        private String analysisStatus;
        private SummaryPart summary;
        private List<String> sourceDocRefs;

        public String getAnalysisStatus() { return analysisStatus; }
        public void setAnalysisStatus(String analysisStatus) { this.analysisStatus = analysisStatus; }
        public SummaryPart getSummary() { return summary; }
        public void setSummary(SummaryPart summary) { this.summary = summary; }
        public List<String> getSourceDocRefs() { return sourceDocRefs; }
        public void setSourceDocRefs(List<String> sourceDocRefs) { this.sourceDocRefs = sourceDocRefs; }
    }

    public static class SummaryPart {
        private String function;
        private String design;
        private String prompt;
        private String skill;
        private String mcp;
        private String knowledge;

        public String getFunction() { return function; }
        public void setFunction(String function) { this.function = function; }
        public String getDesign() { return design; }
        public void setDesign(String design) { this.design = design; }
        public String getPrompt() { return prompt; }
        public void setPrompt(String prompt) { this.prompt = prompt; }
        public String getSkill() { return skill; }
        public void setSkill(String skill) { this.skill = skill; }
        public String getMcp() { return mcp; }
        public void setMcp(String mcp) { this.mcp = mcp; }
        public String getKnowledge() { return knowledge; }
        public void setKnowledge(String knowledge) { this.knowledge = knowledge; }
    }

    public static class DesignPart {
        private Integer version;
        private String promptRole;
        private String promptSystem;
        private String welcomeMessage;
        private String model;
        private BigDecimal temperature;
        private Integer maxTokens;

        public Integer getVersion() { return version; }
        public void setVersion(Integer version) { this.version = version; }
        public String getPromptRole() { return promptRole; }
        public void setPromptRole(String promptRole) { this.promptRole = promptRole; }
        public String getPromptSystem() { return promptSystem; }
        public void setPromptSystem(String promptSystem) { this.promptSystem = promptSystem; }
        public String getWelcomeMessage() { return welcomeMessage; }
        public void setWelcomeMessage(String welcomeMessage) { this.welcomeMessage = welcomeMessage; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public BigDecimal getTemperature() { return temperature; }
        public void setTemperature(BigDecimal temperature) { this.temperature = temperature; }
        public Integer getMaxTokens() { return maxTokens; }
        public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }
    }

    public static class SkillPart {
        private String skillCode;
        private String skillName;
        private String content;
        private String kind;
        private String enabled;

        public String getSkillCode() { return skillCode; }
        public void setSkillCode(String skillCode) { this.skillCode = skillCode; }
        public String getSkillName() { return skillName; }
        public void setSkillName(String skillName) { this.skillName = skillName; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getKind() { return kind; }
        public void setKind(String kind) { this.kind = kind; }
        public String getEnabled() { return enabled; }
        public void setEnabled(String enabled) { this.enabled = enabled; }
    }

    public static class McpPart {
        private String serverName;
        private String serverType;
        private String url;
        private String command;
        private String args;
        private Object tools;
        private String enabled;

        public String getServerName() { return serverName; }
        public void setServerName(String serverName) { this.serverName = serverName; }
        public String getServerType() { return serverType; }
        public void setServerType(String serverType) { this.serverType = serverType; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public String getCommand() { return command; }
        public void setCommand(String command) { this.command = command; }
        public String getArgs() { return args; }
        public void setArgs(String args) { this.args = args; }
        public Object getTools() { return tools; }
        public void setTools(Object tools) { this.tools = tools; }
        public String getEnabled() { return enabled; }
        public void setEnabled(String enabled) { this.enabled = enabled; }
    }

    public static class KnowledgePart {
        private String title;
        private String content;
        private String enabled;
        private String reusePolicy;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getEnabled() { return enabled; }
        public void setEnabled(String enabled) { this.enabled = enabled; }
        public String getReusePolicy() { return reusePolicy; }
        public void setReusePolicy(String reusePolicy) { this.reusePolicy = reusePolicy; }
    }

    public static class PageRelPart {
        private Long pageId;
        private String pageCode;
        private String pageName;
        private String buttonLabel;
        private String buttonIcon;
        private String buttonPosition;
        private String drawerPosition;
        private String drawerWidth;
        private String enabled;
        private Integer sortOrder;

        public Long getPageId() { return pageId; }
        public void setPageId(Long pageId) { this.pageId = pageId; }
        public String getPageCode() { return pageCode; }
        public void setPageCode(String pageCode) { this.pageCode = pageCode; }
        public String getPageName() { return pageName; }
        public void setPageName(String pageName) { this.pageName = pageName; }
        public String getButtonLabel() { return buttonLabel; }
        public void setButtonLabel(String buttonLabel) { this.buttonLabel = buttonLabel; }
        public String getButtonIcon() { return buttonIcon; }
        public void setButtonIcon(String buttonIcon) { this.buttonIcon = buttonIcon; }
        public String getButtonPosition() { return buttonPosition; }
        public void setButtonPosition(String buttonPosition) { this.buttonPosition = buttonPosition; }
        public String getDrawerPosition() { return drawerPosition; }
        public void setDrawerPosition(String drawerPosition) { this.drawerPosition = drawerPosition; }
        public String getDrawerWidth() { return drawerWidth; }
        public void setDrawerWidth(String drawerWidth) { this.drawerWidth = drawerWidth; }
        public String getEnabled() { return enabled; }
        public void setEnabled(String enabled) { this.enabled = enabled; }
        public Integer getSortOrder() { return sortOrder; }
        public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    }

    public static class BuildOpts {
        /** 是否触发构建，缺省 true */
        private boolean run = true;
        /** 幂等：重放时不起新 build 版本，缺省 true */
        private boolean idempotent = true;

        public boolean isRun() { return run; }
        public void setRun(boolean run) { this.run = run; }
        public boolean isIdempotent() { return idempotent; }
        public void setIdempotent(boolean idempotent) { this.idempotent = idempotent; }
    }
}
