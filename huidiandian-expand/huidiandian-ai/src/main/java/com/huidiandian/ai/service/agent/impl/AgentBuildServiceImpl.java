package com.huidiandian.ai.service.agent.impl;

import java.util.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.ai.domain.agent.*;
import com.huidiandian.ai.mapper.agent.*;
import com.huidiandian.ai.service.agent.IAgentBuildService;
import com.huidiandian.ai.service.agent.IAgentDesignService;
import com.huidiandian.ai.service.agent.IAgentService;
import com.huidiandian.ai.service.agent.helper.AgentBuildStepCodec;

/**
 * 智能体构建部署Service实现 — OCTOP 7步构建流程
 *
 * 步骤：
 *  1. 创建构建记录（状态=PENDING）
 *  2. 调用 OCTOP /api/agents 创建 Agent → 拿到 octopAgentId
 *  3. PATCH /api/agents/{id} 同步 system_prompt 等配置
 *  4. 关联 Skill 技能（拷贝/注册到 OCTOP）
 *  5. 关联 MCP 工具（写入 custom-mcp）
 *  6. 关联知识库（上传文件并触发向量化）
 *  7. POST /api/agents/{id}/start 启动 Agent → 状态=RUNNING
 *
 * @author huidiandian
 */
@Service
public class AgentBuildServiceImpl implements IAgentBuildService {

    private static final Logger log = LoggerFactory.getLogger(AgentBuildServiceImpl.class);

    @Autowired private AiAgentBuildMapper buildMapper;
    @Autowired private AiAgentInfoMapper agentInfoMapper;
    @Autowired private AiAgentDesignMapper designMapper;
    @Autowired private AiAgentSkillMapper skillMapper;
    @Autowired private AiAgentMcpMapper mcpMapper;
    @Autowired private AiAgentKnowledgeMapper knowledgeMapper;
    @Autowired private OctopApiClient octopClient;
    @Autowired private OctopProperties octopProps;

    // ============ 构建记录 ============

    @Override
    public AiAgentBuild selectBuildRecord(Long id) { return buildMapper.selectById(id); }

    @Override
    public List<AiAgentBuild> selectBuildRecordsByAgentId(Long agentId) {
        return buildMapper.selectByAgentId(agentId);
    }

    @Override
    public AiAgentBuild selectLatestBuild(Long agentId) {
        return buildMapper.selectLatestByAgentId(agentId);
    }

    @Override
    public int insertBuildRecord(AiAgentBuild entity) { return buildMapper.insert(entity); }

    @Override
    public int updateBuildRecord(AiAgentBuild entity) { return buildMapper.update(entity); }

    @Override
    public int deleteBuildRecordsByAgentId(Long agentId) { return buildMapper.deleteByAgentId(agentId); }

    // ============ 核心：一键构建 ============

    @Override
    public AiAgentBuild buildAgent(Long agentId) {
        AiAgentInfo info = agentInfoMapper.selectAiAgentInfoById(agentId);
        if (info == null) throw new IllegalArgumentException("智能体不存在: " + agentId);

        // 1. 创建构建记录
        AiAgentBuild latest = buildMapper.selectLatestByAgentId(agentId);
        int nextVersion = (latest == null ? 0 : latest.getBuildVersion()) + 1;
        AiAgentBuild build = new AiAgentBuild();
        build.setAgentId(agentId);
        build.setBuildVersion(nextVersion);
        build.setBuildTrigger("MANUAL");
        build.setBuildStatus("BUILDING");
        build.setOctopAgentCreated("0");
        build.setOctopSkillsConfigured("0");
        build.setOctopMcpConfigured("0");
        build.setOctopKnowledgeUploaded("0");
        build.setOctopMcpMounted("0");
        build.setOctopKnowledgeMounted("0");
        build.setBuildStartTime(new Date());
        build.setCreateTime(new Date());
        buildMapper.insert(build);

        List<AgentBuildStep> steps = initSteps();
        StringBuilder logBuf = new StringBuilder();
        long t0 = System.currentTimeMillis();

        try {
            // ---- 步骤 1/7: 前置检查 ----
            append(logBuf, "=== 步骤 1/7: 前置检查 ===");
            AgentBuildStep s1 = steps.get(0);
            if (!octopProps.isEnabled()) {
                s1.setStatus("ok"); s1.setDetail("骨架模式 octop.enabled=false");
                append(logBuf, "  智能体AI中台集成未启用 (octop.enabled=false)，跳过远端调用");
            } else if (!octopClient.healthCheck()) {
                s1.setStatus("ok"); s1.setDetail("智能体AI中台 健康检查失败，继续尝试构建");
                append(logBuf, "  ⚠️ 智能体AI中台服务健康检查失败，但继续尝试构建");
            } else {
                s1.setStatus("ok"); s1.setDetail("智能体AI中台正常 " + octopProps.getBaseUrl());
                append(logBuf, "  ✓ 智能体AI中台服务正常: " + octopProps.getBaseUrl());
            }
            persistProgress(build, logBuf, steps);

            // ---- 步骤 2/7: 创建/复用 OCTOP Agent ----
            append(logBuf, "=== 步骤 2/7: 创建智能体AI中台 Agent ===");
            AgentBuildStep s2 = steps.get(1);
            Long octopAgentId = null;
            String octopAgentSlug = null;
            AiAgentDesign design = designMapper.selectLatestByAgentId(agentId);

            if (octopProps.isEnabled()) {
                // 同名 Agent 已存在时复用，避免 OCTOP 返回 409 AGENT_NAME_TAKEN
                Map<String, Object> existingAgent = findOctopAgentByName(info.getAgentName());
                if (existingAgent != null) {
                    Object idObj = existingAgent.get("id");
                    Object slugObj = existingAgent.get("agent_id");
                    octopAgentId = idObj != null ? Long.valueOf(idObj.toString()) : null;
                    octopAgentSlug = slugObj != null ? slugObj.toString() : null;
                    s2.setStatus("ok"); s2.setDetail("reuse id=" + octopAgentId);
                    append(logBuf, "  ✓ 复用已存在的智能体AI中台 Agent, id=" + octopAgentId + ", slug=" + octopAgentSlug);
                } else {
                    Map<String, Object> createBody = new HashMap<>();
                    createBody.put("name", info.getAgentName());
                    createBody.put("description", info.getAgentDescription());
                    createBody.put("icon", info.getIcon());
                    if (design != null) {
                        createBody.put("default_model", design.getConfigModel());
                        createBody.put("system_prompt", buildSystemPrompt(design, info));
                    }
                    try {
                        Map<String, Object> created = octopClient.createAgent(createBody);
                        Object idObj = created.get("id");
                        Object slugObj = created.get("agent_id");
                        octopAgentId = idObj != null ? Long.valueOf(idObj.toString()) : null;
                        octopAgentSlug = slugObj != null ? slugObj.toString() : null;
                        s2.setStatus("ok"); s2.setDetail("created id=" + octopAgentId);
                        append(logBuf, "  ✓ 智能体AI中台 Agent 已创建, id=" + octopAgentId + ", slug=" + octopAgentSlug);
                    } catch (Exception e) {
                        // 并发或名称比较差异导致的 409，回退为复用已有 Agent
                        Map<String, Object> fallback = findOctopAgentByName(info.getAgentName());
                        if (fallback != null) {
                            Object idObj = fallback.get("id");
                            Object slugObj = fallback.get("agent_id");
                            octopAgentId = idObj != null ? Long.valueOf(idObj.toString()) : null;
                            octopAgentSlug = slugObj != null ? slugObj.toString() : null;
                            s2.setStatus("ok"); s2.setDetail("reuse(409) id=" + octopAgentId);
                            append(logBuf, "  ✓ 同名 Agent 已存在，复用 slug=" + octopAgentSlug);
                        } else {
                            s2.setStatus("failed"); s2.setCode(AgentBuildStepCodec.errorCodeOf(e.getMessage()));
                            s2.setMessage(e.getMessage());
                            append(logBuf, "  ✗ 智能体AI中台创建失败: " + e.getMessage() + "（骨架模式将继续）");
                        }
                    }
                }
            } else {
                octopAgentId = -(System.currentTimeMillis() % 100000);
                octopAgentSlug = "SKELTON_" + octopAgentId;
                s2.setStatus("skipped"); s2.setDetail("骨架模式");
                append(logBuf, "  骨架模式：跳过智能体AI中台创建，octopAgentId=" + octopAgentId + ", slug=" + octopAgentSlug);
            }

            build.setOctopAgentId(octopAgentId);
            build.setOctopAgentSlug(octopAgentSlug);
            build.setOctopAgentCreated("1");
            persistProgress(build, logBuf, steps);
            agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "BUILT");

            // ---- 步骤 3/7: 同步配置 ----
            append(logBuf, "=== 步骤 3/7: 同步 Agent 配置 ===");
            AgentBuildStep s3 = steps.get(2);
            if (octopProps.isEnabled() && octopAgentSlug != null && design != null) {
                try {
                    Map<String, Object> patch = new HashMap<>();
                    if (design.getConfigMbti() != null) patch.put("persona_mbti", design.getConfigMbti());
                    if (design.getPromptWelcome() != null) patch.put("welcome_message", design.getPromptWelcome());
                    if (design.getConfigModel() != null) patch.put("default_model", design.getConfigModel());
                    if (design.getConfigTemperature() != null) patch.put("temperature", design.getConfigTemperature());
                    if (design.getConfigMaxTokens() != null) patch.put("max_tokens", design.getConfigMaxTokens());
                    if (design.getPromptSystem() != null) patch.put("system_prompt", buildSystemPrompt(design, null));
                    if (!patch.isEmpty()) {
                        octopClient.updateAgent(octopAgentSlug, patch);
                        s3.setStatus("ok"); s3.setDetail("MBTI/Welcome/Model/Prompt");
                        append(logBuf, "  ✓ 配置已同步 (MBTI/Welcome/Model/Prompt)");
                    } else {
                        s3.setStatus("skipped"); s3.setDetail("无额外配置");
                        append(logBuf, "  - 无额外配置需要同步");
                    }
                } catch (Exception e) {
                    s3.setStatus("failed"); s3.setMessage(e.getMessage());
                    append(logBuf, "  ✗ 配置同步失败: " + e.getMessage());
                }
            } else {
                s3.setStatus("skipped"); s3.setDetail("骨架模式");
                append(logBuf, "  骨架模式：跳过");
            }
            persistProgress(build, logBuf, steps);

            // ---- 步骤 4/7: Skill 同步 ----
            append(logBuf, "=== 步骤 4/7: Skill 技能同步 ===");
            AgentBuildStep s4 = steps.get(3);
            // OCTOP 要求在 Agent 运行状态下才能创建 workspace 技能
            if (octopProps.isEnabled() && octopAgentSlug != null) {
                try {
                    octopClient.startAgent(octopAgentSlug);
                    append(logBuf, "  · Agent 已启动（技能同步前置条件）");
                } catch (Exception e) {
                    append(logBuf, "  - Agent 启动尝试: " + e.getMessage());
                }
            }
            List<AiAgentSkill> skills = skillMapper.selectByAgentId(agentId);
            append(logBuf, "  本地 Skill 数量: " + skills.size());
            int skillOk = 0;
            if (octopProps.isEnabled() && octopAgentSlug != null) {
                for (AiAgentSkill skill : skills) {
                    if (!"1".equals(skill.getEnabled())) {
                        append(logBuf, "  - [" + skill.getSkillName() + "] 已禁用，跳过");
                        continue;
                    }
                    try {
                        octopClient.createSkill(octopAgentSlug, skill.getSkillSlug(), skill.getSkillContent());
                        skill.setOctopSkillSlug(skill.getSkillSlug());
                        skillMapper.update(skill);
                        skillOk++;
                        append(logBuf, "  ✓ 技能已创建: " + skill.getSkillSlug());
                    } catch (Exception e) {
                        append(logBuf, "  ✗ 技能[" + skill.getSkillSlug() + "]创建失败: " + e.getMessage());
                    }
                }
                append(logBuf, "  技能同步结果: " + skillOk + "/" + skills.size() + " 成功");
                s4.setStatus("ok"); s4.setDetail(skillOk + "/" + skills.size());
            } else {
                s4.setStatus("skipped"); s4.setDetail("骨架模式");
                append(logBuf, "  骨架模式：跳过智能体AI中台技能创建");
            }
            build.setOctopSkillsConfigured(skillOk > 0 ? "1" : "0");
            persistProgress(build, logBuf, steps);

            // ---- 步骤 5/7: MCP 注册与挂载 ----
            append(logBuf, "=== 步骤 5/7: MCP 工具注册与挂载 ===");
            AgentBuildStep s5 = steps.get(4);
            List<AiAgentMcp> mcps = mcpMapper.selectByAgentId(agentId);
            append(logBuf, "  本地 MCP 数量: " + mcps.size());
            List<String> mcpServerNames = new ArrayList<>();
            boolean mcpMounted = false;
            // R5：octop_mcp_configured 语义=本地已配置（存在启用的 MCP 行）
            boolean mcpConfigured = mcps.stream().anyMatch(m -> "1".equals(m.getEnabled()));
            build.setOctopMcpConfigured(mcpConfigured ? "1" : "0");
            if (!octopProps.isEnabled()) {
                s5.setStatus("skipped"); s5.setDetail("骨架模式");
                append(logBuf, "  骨架模式：跳过");
            } else if (!mcpConfigured) {
                s5.setStatus("skipped"); s5.setDetail("无启用的 MCP 工具");
                append(logBuf, "  - 无启用的 MCP 工具需要注册");
            } else {
                try {
                    Map<String, Object> mcpServerMap = new HashMap<>();
                    int skippedNoConn = 0;
                    for (AiAgentMcp mcp : mcps) {
                        if (!"1".equals(mcp.getEnabled())) {
                            append(logBuf, "  - [" + mcp.getMcpName() + "] 已禁用，跳过");
                            continue;
                        }
                        // R5/R7：仅注册可挂载的 server（有 url 或 command）；无地址则不注册，记 MCP_NO_SERVER_URL
                        boolean hasUrl = mcp.getMcpUrl() != null && !mcp.getMcpUrl().isBlank();
                        boolean hasCmd = mcp.getMcpCommand() != null && !mcp.getMcpCommand().isBlank();
                        if (!hasUrl && !hasCmd) {
                            skippedNoConn++;
                            append(logBuf, "  - [" + mcp.getMcpName() + "] 无 url/command，跳过注册");
                            continue;
                        }
                        String serverKey = toMcpServerKey(mcp);
                        Map<String, Object> serverDef = new HashMap<>();
                        serverDef.put("transport", normalizeMcpTransport(mcp.getMcpType()));
                        if (mcp.getMcpUrl() != null) serverDef.put("url", mcp.getMcpUrl());
                        if (mcp.getMcpCommand() != null) serverDef.put("command", mcp.getMcpCommand());
                        if (mcp.getMcpArgs() != null && !mcp.getMcpArgs().isBlank()) {
                            serverDef.put("args", parseMcpArgs(mcp.getMcpArgs()));
                        }
                        if (mcp.getMcpEnv() != null && !mcp.getMcpEnv().isBlank()) {
                            serverDef.put("env", parseMcpEnv(mcp.getMcpEnv()));
                        }
                        serverDef.put("enabled", true);
                        serverDef.put("display_name", mcp.getMcpName());
                        mcpServerMap.put(serverKey, serverDef);
                        mcpServerNames.add(serverKey);
                        mcp.setOctopMcpServerName(serverKey);
                    }
                    if (mcpServerMap.isEmpty()) {
                        s5.setStatus("skipped"); s5.setCode("MCP_NO_SERVER_URL");
                        s5.setMessage("登记态无 Server 地址（url/command 均为空），未挂载");
                        append(logBuf, "  - 启用的 MCP 均无 url/command，未注册（MCP_NO_SERVER_URL）");
                    } else {
                        // 合并式写入（PUT 是全量替换，必须保留用户已有的其他 server）
                        octopClient.mergeCustomMcpServers(mcpServerMap);
                        append(logBuf, "  ✓ 已合并注册 " + mcpServerMap.size() + " 个自定义 MCP Server（/connectors 页面可见）");
                        for (AiAgentMcp mcp : mcps) {
                            if (mcp.getOctopMcpServerName() != null) {
                                mcpMapper.update(mcp);
                            }
                        }
                        // 挂载到 Agent：PATCH mcp_servers
                        if (octopAgentSlug != null) {
                            Map<String, Object> attach = new HashMap<>();
                            attach.put("mcp_servers", mcpServerNames);
                            octopClient.updateAgent(octopAgentSlug, attach);
                            mcpMounted = true;
                            append(logBuf, "  ✓ MCP Server 已挂载到 Agent: " + mcpServerNames);
                        }
                        s5.setStatus("ok");
                        s5.setDetail(mcpServerNames.size() + " 个已挂载"
                                + (skippedNoConn > 0 ? "，跳过 " + skippedNoConn + " 个无地址" : ""));
                    }
                } catch (Exception e) {
                    String code = AgentBuildStepCodec.errorCodeOf(e.getMessage());
                    s5.setStatus("failed"); s5.setCode(code); s5.setMessage(e.getMessage());
                    append(logBuf, "  ✗ MCP 注册/挂载失败: " + e.getMessage());
                }
            }
            build.setOctopMcpMounted(mcpMounted ? "1" : "0");
            persistProgress(build, logBuf, steps);

            // ---- 步骤 6/7: 知识库挂载（R4 复用优先） ----
            append(logBuf, "=== 步骤 6/7: 知识库同步 ===");
            AgentBuildStep s6 = steps.get(5);
            List<AiAgentKnowledge> knowledge = knowledgeMapper.selectByAgentId(agentId);
            append(logBuf, "  本地知识库文件数量: " + knowledge.size());
            boolean kbMounted = false;
            // R5：octop_knowledge_uploaded 语义=本地已配置（存在知识库行）
            build.setOctopKnowledgeUploaded(knowledge.isEmpty() ? "0" : "1");
            if (!octopProps.isEnabled()) {
                s6.setStatus("skipped"); s6.setDetail("骨架模式");
                append(logBuf, "  骨架模式：跳过");
            } else if (knowledge.isEmpty()) {
                s6.setStatus("skipped"); s6.setDetail("无知识库");
                append(logBuf, "  - 无知识库文件：跳过");
            } else {
                String reusePolicy = resolveReusePolicy(knowledge);
                String kbId = null;
                boolean reused = false;
                try {
                    if (!"create".equals(reusePolicy)) {
                        // R4：三级查找可复用库 —— 内容哈希 → 子系统 → OCTOP 同名
                        kbId = findReusableKb(info, knowledge);
                        if (kbId != null && !kbId.isBlank()) {
                            reused = true;
                            s6.setStatus("skipped"); s6.setCode("KNOWLEDGE_REUSED");
                            s6.setDetail("reuse id=" + kbId);
                            append(logBuf, "  ✓ 复用已有知识库, kbId=" + kbId + "（策略=" + reusePolicy + "）");
                        }
                    }
                    if (!reused) {
                        String kbName = info.getAgentName() + "-知识库";
                        Map<String, Object> kb = octopClient.createKnowledgeBase(kbName,
                                "慧点点平台自动同步：子系统ID[" + info.getSubsystemId() + "]的共享知识库");
                        Object idObj = kb.get("id");
                        kbId = idObj != null ? idObj.toString() : null;
                        s6.setStatus("ok"); s6.setDetail("created id=" + kbId);
                        append(logBuf, "  ✓ 知识库已创建: " + kbName + ", kbId=" + kbId);
                    }
                } catch (Exception e) {
                    String code = AgentBuildStepCodec.errorCodeOf(e.getMessage());
                    if ("KNOWLEDGE_LIMIT".equals(code)) {
                        s6.setStatus("failed"); s6.setCode("KNOWLEDGE_LIMIT");
                        s6.setMessage("已达知识库上限，可复用候选：" + candidateKbList());
                        append(logBuf, "  ✗ 知识库创建失败(KNOWLEDGE_LIMIT): " + e.getMessage());
                    } else {
                        s6.setStatus("failed"); s6.setCode(code); s6.setMessage(e.getMessage());
                        append(logBuf, "  ✗ 知识库同步失败: " + e.getMessage());
                    }
                }

                // 逐个上传文档（已上传过且非 overwrite 时跳过）
                if (kbId != null && !kbId.isBlank()) {
                    int docOk = 0;
                    for (AiAgentKnowledge k : knowledge) {
                        ensureContentHash(k);
                        if (k.getOctopKnowledgeDocId() != null && !k.getOctopKnowledgeDocId().isBlank()
                                && !"overwrite".equals(reusePolicy)) {
                            append(logBuf, "  - [" + k.getKnowledgeName() + "] 已上传过，跳过");
                            docOk++;
                            continue;
                        }
                        try {
                            String format = "TEXT".equalsIgnoreCase(k.getKnowledgeType()) ? "txt" : "md";
                            String docName = k.getKnowledgeName().endsWith(".md") || k.getKnowledgeName().endsWith(".txt")
                                    ? k.getKnowledgeName() : k.getKnowledgeName() + "." + format;
                            Map<String, Object> doc = octopClient.uploadKnowledgeText(
                                    kbId, docName, format, k.getKnowledgeContent());
                            Object docIdObj = doc.get("id");
                            k.setOctopKnowledgeBaseId(kbId);
                            k.setOctopKnowledgeDocId(docIdObj != null ? docIdObj.toString() : null);
                            k.setOctopEmbeddingStatus("PROCESSING");
                            knowledgeMapper.update(k);
                            docOk++;
                            append(logBuf, "  ✓ 文档已上传: " + docName + "（向量化索引已自动触发）");
                        } catch (Exception e) {
                            append(logBuf, "  ✗ 文档[" + k.getKnowledgeName() + "]上传失败: " + e.getMessage());
                        }
                    }
                    append(logBuf, "  文档上传结果: " + docOk + "/" + knowledge.size() + " 成功");

                    // 挂载知识库到 Agent
                    if (octopAgentSlug != null) {
                        try {
                            Map<String, Object> attach = new HashMap<>();
                            attach.put("knowledge_base_ids", Collections.singletonList(kbId));
                            octopClient.updateAgent(octopAgentSlug, attach);
                            kbMounted = true;
                            append(logBuf, "  ✓ 知识库已挂载到 Agent");
                        } catch (Exception e) {
                            append(logBuf, "  ✗ 知识库挂载失败: " + e.getMessage());
                        }
                    }
                }
            }
            build.setOctopKnowledgeMounted(kbMounted ? "1" : "0");
            persistProgress(build, logBuf, steps);

            // ---- 步骤 7/7: 启动 Agent ----
            append(logBuf, "=== 步骤 7/7: 启动 Agent ===");
            AgentBuildStep s7 = steps.get(6);
            if (octopProps.isEnabled() && octopAgentSlug != null) {
                try {
                    octopClient.startAgent(octopAgentSlug);
                    s7.setStatus("ok");
                    append(logBuf, "  ✓ Agent 已启动");
                    agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "RUNNING");
                } catch (Exception e) {
                    s7.setStatus("failed"); s7.setMessage(e.getMessage());
                    append(logBuf, "  ✗ 启动失败: " + e.getMessage() + "（状态保持 BUILT）");
                    agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "BUILT");
                }
            } else {
                s7.setStatus("skipped"); s7.setDetail("骨架模式");
                append(logBuf, "  骨架模式：标记为 BUILT");
                agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "BUILT");
            }

            long duration = System.currentTimeMillis() - t0;
            // OCTOP 已启用但 Agent 未创建成功时，不能误报为构建成功
            boolean octopAgentMissing = octopProps.isEnabled() && octopAgentSlug == null;
            build.setBuildStatus(octopAgentMissing ? "FAILED" : "SUCCESS");
            if (octopAgentMissing) {
                build.setBuildErrorMsg("智能体AI中台 Agent 创建/复用失败，三要素未挂载");
            }
            build.setBuildEndTime(new Date());
            build.setBuildDurationMs(duration);
            append(logBuf, octopAgentMissing
                    ? "=== 构建失败：智能体AI中台 Agent 未创建，后续要素未挂载 ==="
                    : "=== 构建完成，耗时 " + duration + " ms ===");
            persistProgress(build, logBuf, steps);

            log.info("Agent [{}] build {} in {}ms, octopAgentId={}", agentId,
                    build.getBuildStatus(), duration, octopAgentId);

        } catch (Exception e) {
            log.error("Agent build FAILED: ", e);
            // 标记尚未收尾的步骤为 failed
            for (AgentBuildStep st : steps) {
                if (st.getStatus() == null) {
                    st.setStatus("failed");
                    st.setMessage("构建中断: " + e.getMessage());
                }
            }
            build.setBuildStatus("FAILED");
            build.setBuildEndTime(new Date());
            build.setBuildErrorMsg(e.getMessage());
            build.setBuildLog(logBuf.toString() + "\n[ERROR] " + e.getMessage());
            build.setStepsJson(AgentBuildStepCodec.toJson(steps));
            buildMapper.update(build);
            agentInfoMapper.updateOctopInfo(agentId, build.getOctopAgentId(), build.getOctopAgentSlug(), "DRAFT");
        }

        return build;
    }

    // ============ R2/R4 构建步骤辅助方法 ============

    /** R2：初始化 7 步骨架（name 固定，status 后续填充） */
    private List<AgentBuildStep> initSteps() {
        List<AgentBuildStep> steps = new ArrayList<>();
        steps.add(new AgentBuildStep(1, "智能体AI中台 健康检查"));
        steps.add(new AgentBuildStep(2, "复用/创建 Agent"));
        steps.add(new AgentBuildStep(3, "配置同步"));
        steps.add(new AgentBuildStep(4, "Skill 同步"));
        steps.add(new AgentBuildStep(5, "MCP 注册"));
        steps.add(new AgentBuildStep(6, "知识库挂载"));
        steps.add(new AgentBuildStep(7, "Agent 启动"));
        return steps;
    }

    /** R2：每步完成后实时落库 build_log + steps_json（崩溃不丢中间日志） */
    private void persistProgress(AiAgentBuild build, StringBuilder logBuf, List<AgentBuildStep> steps) {
        build.setBuildLog(logBuf.toString());
        build.setStepsJson(AgentBuildStepCodec.toJson(steps));
        buildMapper.update(build);
    }

    /** R4：取首条知识的复用策略，缺省 reuse */
    private String resolveReusePolicy(List<AiAgentKnowledge> knowledge) {
        if (knowledge == null || knowledge.isEmpty()) {
            return "reuse";
        }
        String policy = knowledge.get(0).getReusePolicy();
        return (policy == null || policy.isBlank()) ? "reuse" : policy;
    }

    /**
     * R4：三级查找可复用知识库：
     * <ol>
     *   <li>内容哈希命中（跨智能体/跨子系统）</li>
     *   <li>子系统级已有库</li>
     *   <li>OCTOP 同名库</li>
     * </ol>
     */
    private String findReusableKb(AiAgentInfo info, List<AiAgentKnowledge> knowledge) {
        for (AiAgentKnowledge k : knowledge) {
            ensureContentHash(k);
            if (k.getKnowledgeFileHash() != null && !k.getKnowledgeFileHash().isBlank()) {
                String id = knowledgeMapper.selectKbIdByContentHash(k.getKnowledgeFileHash());
                if (id != null && !id.isBlank()) {
                    return id;
                }
            }
        }
        if (info.getSubsystemId() != null) {
            String id = knowledgeMapper.selectKbIdBySubsystemId(info.getSubsystemId());
            if (id != null && !id.isBlank()) {
                return id;
            }
        }
        String kbName = info.getAgentName() + "-知识库";
        try {
            for (Map<String, Object> kb : octopClient.listKnowledgeBases()) {
                Object name = kb.get("name");
                if (name != null && kbName.equals(name.toString())) {
                    Object id = kb.get("id");
                    if (id != null) {
                        return id.toString();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("OCTOP listKnowledgeBases 复用匹配失败: {}", e.getMessage());
        }
        return null;
    }

    /** R4：确保知识行有内容哈希（缺失时计算并回写，供后续复用命中） */
    private void ensureContentHash(AiAgentKnowledge k) {
        if (k.getKnowledgeFileHash() == null || k.getKnowledgeFileHash().isBlank()) {
            String hash = AgentBuildStepCodec.sha256(k.getKnowledgeContent());
            if (hash != null) {
                k.setKnowledgeFileHash(hash);
                try {
                    knowledgeMapper.update(k);
                } catch (Exception ignored) {
                    // 哈希回写失败不影响本次构建
                }
            }
        }
    }

    /** R4：达上限时返回候选可复用知识库列表 name(id) */
    private String candidateKbList() {
        try {
            List<Map<String, Object>> list = octopClient.listKnowledgeBases();
            List<String> parts = new ArrayList<>();
            for (Map<String, Object> kb : list) {
                Object name = kb.get("name");
                Object id = kb.get("id");
                parts.add((name == null ? "?" : name.toString()) + "(" + (id == null ? "?" : id.toString()) + ")");
            }
            return parts.isEmpty() ? "无" : String.join(", ", parts);
        } catch (Exception e) {
            return "不可达";
        }
    }

    // ============ 启停重载 ============

    @Override
    public Long createOctopAgent(Long agentId) {
        return buildAgent(agentId).getOctopAgentId();
    }

    @Override
    public void stopAgent(Long agentId) {
        AiAgentInfo info = agentInfoMapper.selectAiAgentInfoById(agentId);
        if (info == null || info.getOctopAgentSlug() == null) {
            throw new IllegalStateException("智能体尚未构建");
        }
        if (octopProps.isEnabled()) {
            octopClient.stopAgent(info.getOctopAgentSlug());
        }
        agentInfoMapper.updateOctopInfo(agentId, info.getOctopAgentId(), info.getOctopAgentSlug(), "STOPPED");
    }

    @Override
    public void reloadAgent(Long agentId) {
        AiAgentInfo info = agentInfoMapper.selectAiAgentInfoById(agentId);
        if (info == null || info.getOctopAgentSlug() == null) {
            throw new IllegalStateException("智能体尚未构建");
        }
        if (octopProps.isEnabled()) {
            octopClient.reloadAgent(info.getOctopAgentSlug());
        }
        agentInfoMapper.updateOctopInfo(agentId, info.getOctopAgentId(), info.getOctopAgentSlug(), "RUNNING");
    }

    // ============ 辅助 ============

    /** 按名称查找 OCTOP 中已存在的 Agent，用于避免重复创建触发 409 */
    private Map<String, Object> findOctopAgentByName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            for (Map<String, Object> a : octopClient.listAgents()) {
                Object n = a.get("name");
                if (n != null && name.equals(n.toString())) {
                    return a;
                }
            }
        } catch (Exception e) {
            log.warn("OCTOP agent list query failed: {}", e.getMessage());
        }
        return null;
    }

    private String buildSystemPrompt(AiAgentDesign design, AiAgentInfo info) {
        StringBuilder sb = new StringBuilder();
        if (design.getPromptRole() != null) {
            sb.append("# 角色设定\n\n").append(design.getPromptRole()).append("\n\n");
        }
        if (design.getPromptSystem() != null) {
            sb.append("# 工作规范\n\n").append(design.getPromptSystem()).append("\n\n");
        }
        if (info != null && info.getAgentDescription() != null) {
            sb.append("# 功能简介\n\n").append(info.getAgentDescription()).append("\n");
        }
        return sb.toString().trim();
    }

    /** OCTOP custom-mcp server key：仅允许字母/数字/_/-；不符合时生成 hdd-mcp-{id} */
    private String toMcpServerKey(AiAgentMcp mcp) {
        String name = mcp.getMcpName() == null ? "" : mcp.getMcpName().trim();
        if (name.matches("^[a-zA-Z0-9_-]+$")) {
            return name;
        }
        return "hdd-mcp-" + mcp.getId();
    }

    private String normalizeMcpTransport(String raw) {
        if (raw == null) return "streamable_http";
        switch (raw.toUpperCase()) {
            case "HTTP": return "streamable_http";
            case "STREAMABLE_HTTP": return "streamable_http";
            case "STDIO": return "stdio";
            default: return "streamable_http";
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();

    /** mcp_args 兼容 JSON 数组与逐行文本。 */
    private List<String> parseMcpArgs(String raw) {
        try {
            return JSON.readValue(raw, new TypeReference<List<String>>() {});
        } catch (Exception ignored) {
            return Arrays.stream(raw.split("\\r?\\n")).map(String::trim)
                    .filter(s -> !s.isEmpty()).toList();
        }
    }

    /** mcp_env 兼容 JSON 对象与 KEY=VALUE 逐行文本。 */
    private Map<String, String> parseMcpEnv(String raw) {
        try {
            return JSON.readValue(raw, new TypeReference<Map<String, String>>() {});
        } catch (Exception ignored) {
            Map<String, String> env = new LinkedHashMap<>();
            for (String line : raw.split("\\r?\\n")) {
                int idx = line.indexOf('=');
                if (idx > 0) {
                    env.put(line.substring(0, idx).trim(), line.substring(idx + 1).trim());
                }
            }
            return env;
        }
    }

    private void append(StringBuilder sb, String line) {
        sb.append("[").append(new Date().toString()).append("] ").append(line).append("\n");
    }
}
