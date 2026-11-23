package com.huidiandian.ai.service.agent.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;

/**
 * OCTOP 实况快照：R1 构建后回读 / R3 /full 的 octop 段共用。
 * OCTOP 不可达或详情端点缺失时返回 {@code {"error": ...}}，HTTP 仍 200（R3 硬性要求）。
 *
 * @author huidiandian
 */
public final class OctopSnapshotHelper {

    private OctopSnapshotHelper() {
    }

    /**
     * 返回 octop 实况 map：{@code {agent:{systemPromptChars,defaultModel}, skills, mcpServers, knowledgeBaseIds}}
     * 或降级 {@code {error: ...}}。
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> snapshot(OctopApiClient client, OctopProperties props, String slug) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (props == null || !props.isEnabled()) {
            out.put("error", "骨架模式 octop.enabled=false");
            return out;
        }
        if (slug == null || slug.isBlank()) {
            out.put("error", "无 octopAgentSlug");
            return out;
        }
        try {
            Map<String, Object> agent = client.getAgent(slug);
            if (agent == null) {
                out.put("error", "OCTOP 不可达或详情端点不可用");
                return out;
            }
            Map<String, Object> agentView = new LinkedHashMap<>();
            Object sp = agent.get("system_prompt");
            agentView.put("systemPromptChars", sp == null ? 0 : sp.toString().length());
            agentView.put("defaultModel", agent.get("default_model"));
            out.put("agent", agentView);

            Object skills = agent.get("skills");
            out.put("skills", skills == null ? new ArrayList<>() : skills);
            out.put("skillCount", skills instanceof List ? ((List<?>) skills).size() : null);

            Object mcp = agent.get("mcp_servers");
            out.put("mcpServers", mcp == null ? new ArrayList<>() : mcp);

            Object kbs = agent.get("knowledge_base_ids");
            out.put("knowledgeBaseIds", kbs == null ? new ArrayList<>() : kbs);
            return out;
        } catch (Exception e) {
            out.put("error", e.getMessage());
            return out;
        }
    }
}
