package com.huidiandian.ai.service.agent.impl;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.ai.domain.agent.AgentBuildStep;
import com.huidiandian.ai.domain.agent.AiAgentBuild;
import com.huidiandian.ai.domain.agent.AiAgentDesign;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.mapper.agent.AiAgentBuildMapper;
import com.huidiandian.ai.mapper.agent.AiAgentDesignMapper;
import com.huidiandian.ai.mapper.agent.AiAgentKnowledgeMapper;
import com.huidiandian.ai.mapper.agent.AiAgentMcpMapper;
import com.huidiandian.ai.mapper.agent.AiAgentPageRelMapper;
import com.huidiandian.ai.mapper.agent.AiAgentRequirementMapper;
import com.huidiandian.ai.mapper.agent.AiAgentSkillMapper;
import com.huidiandian.ai.mapper.agent.AiAgentInfoMapper;
import com.huidiandian.ai.service.agent.IAgentFullService;
import com.huidiandian.ai.service.agent.helper.AgentBuildStepCodec;
import com.huidiandian.ai.service.agent.helper.OctopSnapshotHelper;

/**
 * R3 合并回读实现：≤8 条查询聚合七表 + 构建历史 + octop 实况，禁 N+1。
 *
 * @author huidiandian
 */
@Service
public class AgentFullServiceImpl implements IAgentFullService {

    @Autowired
    private AiAgentInfoMapper agentInfoMapper;
    @Autowired
    private AiAgentRequirementMapper requirementMapper;
    @Autowired
    private AiAgentDesignMapper designMapper;
    @Autowired
    private AiAgentSkillMapper skillMapper;
    @Autowired
    private AiAgentMcpMapper mcpMapper;
    @Autowired
    private AiAgentKnowledgeMapper knowledgeMapper;
    @Autowired
    private AiAgentPageRelMapper pageRelMapper;
    @Autowired
    private AiAgentBuildMapper buildMapper;
    @Autowired
    private OctopApiClient octopClient;
    @Autowired
    private OctopProperties octopProps;

    @Override
    public Map<String, Object> getFull(Long agentId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("schemaVersion", 1);

        // 1
        AiAgentInfo info = agentInfoMapper.selectAiAgentInfoById(agentId);
        out.put("info", info);
        if (info == null) {
            out.put("error", "agent not found: " + agentId);
            return out;
        }
        // 2
        out.put("requirement", requirementMapper.selectByAgentId(agentId));
        // 3：当前版本 + 版本列表（一次查询，Java 内取最大版本）
        AiAgentDesign query = new AiAgentDesign();
        query.setAgentId(agentId);
        List<AiAgentDesign> versions = designMapper.selectList(query);
        AiAgentDesign current = versions.stream()
                .max(Comparator.comparing(AiAgentDesign::getDesignVersion)).orElse(null);
        Map<String, Object> designView = new LinkedHashMap<>();
        designView.put("current", current);
        designView.put("versions", versions);
        out.put("design", designView);
        // 4 ~ 7
        out.put("skills", skillMapper.selectByAgentId(agentId));
        out.put("mcp", mcpMapper.selectByAgentId(agentId));
        out.put("knowledge", knowledgeMapper.selectByAgentId(agentId));
        out.put("pageRel", pageRelMapper.selectByAgentId(agentId));
        // 8
        List<AiAgentBuild> builds = buildMapper.selectByAgentId(agentId);
        out.put("builds", builds.stream().map(this::buildView).collect(Collectors.toList()));

        // octop 实况：降级返回 error，HTTP 仍 200
        out.put("octop", OctopSnapshotHelper.snapshot(octopClient, octopProps, info.getOctopAgentSlug()));
        return out;
    }

    private Map<String, Object> buildView(AiAgentBuild b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("version", b.getBuildVersion());
        m.put("status", b.getBuildStatus());
        m.put("octopAgentId", b.getOctopAgentId());
        m.put("octopAgentSlug", b.getOctopAgentSlug());
        m.put("durationMs", b.getBuildDurationMs());
        List<AgentBuildStep> steps = AgentBuildStepCodec.fromJson(b.getStepsJson());
        m.put("steps", steps);
        // R5：本地已配置 vs OCTOP 已挂载 两组值
        Map<String, String> flags = new LinkedHashMap<>();
        flags.put("mcpConfigured", b.getOctopMcpConfigured());
        flags.put("mcpMounted", b.getOctopMcpMounted());
        flags.put("knowledgeUploaded", b.getOctopKnowledgeUploaded());
        flags.put("knowledgeMounted", b.getOctopKnowledgeMounted());
        m.put("octopFlags", flags);
        return m;
    }
}
