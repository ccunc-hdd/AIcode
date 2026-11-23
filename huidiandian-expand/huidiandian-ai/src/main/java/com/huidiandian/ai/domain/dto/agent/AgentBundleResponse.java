package com.huidiandian.ai.domain.dto.agent;

import java.util.List;
import java.util.Map;
import com.huidiandian.ai.domain.agent.AgentBuildStep;

/**
 * R1 批量落库响应体。
 *
 * @author huidiandian
 */
public class AgentBundleResponse {

    private Long agentId;
    private boolean replayed;
    private Map<String, Integer> written;
    private BuildView build;
    private ReadbackView readback;

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }
    public boolean isReplayed() { return replayed; }
    public void setReplayed(boolean replayed) { this.replayed = replayed; }
    public Map<String, Integer> getWritten() { return written; }
    public void setWritten(Map<String, Integer> written) { this.written = written; }
    public BuildView getBuild() { return build; }
    public void setBuild(BuildView build) { this.build = build; }
    public ReadbackView getReadback() { return readback; }
    public void setReadback(ReadbackView readback) { this.readback = readback; }

    /** 构建结果视图（R1 直接返回，调用方无需再查构建日志） */
    public static class BuildView {
        private Long buildId;
        private Integer version;
        private String status;
        private Long durationMs;
        private Long octopAgentId;
        private String octopAgentSlug;
        private List<AgentBuildStep> steps;
        /** R5：本地已配置 vs OCTOP 已挂载 */
        private Map<String, String> octopFlags;

        public Long getBuildId() { return buildId; }
        public void setBuildId(Long buildId) { this.buildId = buildId; }
        public Integer getVersion() { return version; }
        public void setVersion(Integer version) { this.version = version; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Long getDurationMs() { return durationMs; }
        public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
        public Long getOctopAgentId() { return octopAgentId; }
        public void setOctopAgentId(Long octopAgentId) { this.octopAgentId = octopAgentId; }
        public String getOctopAgentSlug() { return octopAgentSlug; }
        public void setOctopAgentSlug(String octopAgentSlug) { this.octopAgentSlug = octopAgentSlug; }
        public List<AgentBuildStep> getSteps() { return steps; }
        public void setSteps(List<AgentBuildStep> steps) { this.steps = steps; }
        public Map<String, String> getOctopFlags() { return octopFlags; }
        public void setOctopFlags(Map<String, String> octopFlags) { this.octopFlags = octopFlags; }
    }

    /** 构建后即时回读的 octop 实况 */
    public static class ReadbackView {
        private OctopView octop;

        public OctopView getOctop() { return octop; }
        public void setOctop(OctopView octop) { this.octop = octop; }
    }

    public static class OctopView {
        private Integer systemPromptChars;
        private Integer skillCount;
        private List<String> mcpServers;
        private List<String> knowledgeBaseIds;
        private String error;

        public Integer getSystemPromptChars() { return systemPromptChars; }
        public void setSystemPromptChars(Integer systemPromptChars) { this.systemPromptChars = systemPromptChars; }
        public Integer getSkillCount() { return skillCount; }
        public void setSkillCount(Integer skillCount) { this.skillCount = skillCount; }
        public List<String> getMcpServers() { return mcpServers; }
        public void setMcpServers(List<String> mcpServers) { this.mcpServers = mcpServers; }
        public List<String> getKnowledgeBaseIds() { return knowledgeBaseIds; }
        public void setKnowledgeBaseIds(List<String> knowledgeBaseIds) { this.knowledgeBaseIds = knowledgeBaseIds; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }
}
