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
        build.setBuildStartTime(new Date());
        build.setCreateTime(new Date());
        buildMapper.insert(build);
        StringBuilder logBuf = new StringBuilder();

        long t0 = System.currentTimeMillis();

        try {
            append(logBuf, "=== 步骤 1/7: 前置检查 ===");
            if (!octopProps.isEnabled()) {
                append(logBuf, "  OCTOP 集成未启用 (octop.enabled=false)，跳过远端调用");
            } else if (!octopClient.healthCheck()) {
                append(logBuf, "  ⚠️ OCTOP 服务健康检查失败，但继续尝试构建");
            } else {
                append(logBuf, "  ✓ OCTOP 服务正常: " + octopProps.getBaseUrl());
            }

            // 2. 创建 OCTOP Agent
            append(logBuf, "=== 步骤 2/7: 创建 OCTOP Agent ===");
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
                    append(logBuf, "  ✓ 复用已存在的 OCTOP Agent, id=" + octopAgentId + ", slug=" + octopAgentSlug);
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
                        append(logBuf, "  ✓ OCTOP Agent 已创建, id=" + octopAgentId + ", slug=" + octopAgentSlug);
                    } catch (Exception e) {
                        // 并发或名称比较差异导致的 409，回退为复用已有 Agent
                        Map<String, Object> fallback = findOctopAgentByName(info.getAgentName());
                        if (fallback != null) {
                            Object idObj = fallback.get("id");
                            Object slugObj = fallback.get("agent_id");
                            octopAgentId = idObj != null ? Long.valueOf(idObj.toString()) : null;
                            octopAgentSlug = slugObj != null ? slugObj.toString() : null;
                            append(logBuf, "  ✓ 同名 Agent 已存在，复用 slug=" + octopAgentSlug);
                        } else {
                            append(logBuf, "  ✗ OCTOP 创建失败: " + e.getMessage() + "（骨架模式将继续）");
                        }
                    }
                }
            } else {
                octopAgentId = -(System.currentTimeMillis() % 100000);
                octopAgentSlug = "SKELTON_" + octopAgentId;
                append(logBuf, "  骨架模式：跳过 OCTOP 创建，octopAgentId=" + octopAgentId + ", slug=" + octopAgentSlug);
            }

            build.setOctopAgentId(octopAgentId);
            build.setOctopAgentSlug(octopAgentSlug);
            build.setOctopAgentCreated("1");
            buildMapper.update(build);
            agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "BUILT");

            // 3. 同步配置（MBTI、欢迎语等）
            append(logBuf, "=== 步骤 3/7: 同步 Agent 配置 ===");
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
                        append(logBuf, "  ✓ 配置已同步 (MBTI/Welcome/Model/Prompt)");
                    } else {
                        append(logBuf, "  - 无额外配置需要同步");
                    }
                } catch (Exception e) {
                    append(logBuf, "  ✗ 配置同步失败: " + e.getMessage());
                }
            } else {
                append(logBuf, "  骨架模式：跳过");
            }

            // 4. Skill 技能：逐个创建到 OCTOP Agent workspace
            append(logBuf, "=== 步骤 4/7: Skill 技能同步 ===");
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
            } else {
                append(logBuf, "  骨架模式：跳过 OCTOP 技能创建");
            }
            build.setOctopSkillsConfigured(skillOk > 0 ? "1" : "0");
            buildMapper.update(build);

            // 5. MCP 工具：合并注册到 custom-mcp，然后挂载到 Agent
            append(logBuf, "=== 步骤 5/7: MCP 工具注册与挂载 ===");
            List<AiAgentMcp> mcps = mcpMapper.selectByAgentId(agentId);
            append(logBuf, "  本地 MCP 数量: " + mcps.size());
            List<String> mcpServerNames = new ArrayList<>();
            if (octopProps.isEnabled() && !mcps.isEmpty()) {
                try {
                    Map<String, Object> mcpServerMap = new HashMap<>();
                    for (AiAgentMcp mcp : mcps) {
                        if (!"1".equals(mcp.getEnabled())) {
                            append(logBuf, "  - [" + mcp.getMcpName() + "] 已禁用，跳过");
                            continue;
                        }
                        // OCTOP server key 仅允许字母/数字/_/-，中文名放 display_name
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
                    if (!mcpServerMap.isEmpty()) {
                        // 合并式写入（PUT 是全量替换，必须保留用户已有的其他 server）
                        octopClient.mergeCustomMcpServers(mcpServerMap);
                        append(logBuf, "  ✓ 已合并注册 " + mcpServerMap.size() + " 个自定义 MCP Server（/connectors 页面可见）");
                        // 回写 octop_mcp_server_name（已在循环内 set，此处统一持久化）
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
                            append(logBuf, "  ✓ MCP Server 已挂载到 Agent: " + mcpServerNames);
                        }
                    } else {
                        append(logBuf, "  - 无启用的 MCP 工具需要注册");
                    }
                } catch (Exception e) {
                    append(logBuf, "  ✗ MCP 注册/挂载失败: " + e.getMessage());
                }
            } else {
                append(logBuf, "  骨架模式或无 MCP 工具：跳过");
            }
            build.setOctopMcpConfigured(mcpServerNames.isEmpty() ? "0" : "1");
            buildMapper.update(build);

            // 6. 知识库：按子系统复用/创建知识库，上传文档，挂载到 Agent
            append(logBuf, "=== 步骤 6/7: 知识库同步 ===");
            List<AiAgentKnowledge> knowledge = knowledgeMapper.selectByAgentId(agentId);
            append(logBuf, "  本地知识库文件数量: " + knowledge.size());
            if (octopProps.isEnabled() && !knowledge.isEmpty()) {
                try {
                    // 6.1 按子系统查找已有知识库（一个子系统只创建一个知识库）
                    String kbId = info.getSubsystemId() != null
                            ? knowledgeMapper.selectKbIdBySubsystemId(info.getSubsystemId()) : null;
                    if (kbId == null || kbId.isBlank()) {
                        String kbName = info.getAgentName() + "-知识库";
                        Map<String, Object> kb = octopClient.createKnowledgeBase(kbName,
                                "慧点点平台自动同步：子系统ID[" + info.getSubsystemId() + "]的共享知识库");
                        Object idObj = kb.get("id");
                        kbId = idObj != null ? idObj.toString() : null;
                        append(logBuf, "  ✓ 知识库已创建: " + kbName + ", kbId=" + kbId);
                    } else {
                        append(logBuf, "  ✓ 复用子系统已有知识库, kbId=" + kbId);
                    }

                    // 6.2 逐个上传文档（已上传过的跳过）
                    int docOk = 0;
                    for (AiAgentKnowledge k : knowledge) {
                        if (k.getOctopKnowledgeDocId() != null && !k.getOctopKnowledgeDocId().isBlank()) {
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

                    // 6.3 挂载知识库到 Agent
                    if (octopAgentSlug != null && kbId != null) {
                        Map<String, Object> attach = new HashMap<>();
                        attach.put("knowledge_base_ids", Collections.singletonList(kbId));
                        octopClient.updateAgent(octopAgentSlug, attach);
                        append(logBuf, "  ✓ 知识库已挂载到 Agent");
                    }
                } catch (Exception e) {
                    append(logBuf, "  ✗ 知识库同步失败: " + e.getMessage());
                }
            } else {
                append(logBuf, "  骨架模式或无知识库文件：跳过");
            }
            build.setOctopKnowledgeUploaded(knowledge.isEmpty() ? "0" : "1");
            buildMapper.update(build);

            // 7. 启动 Agent
            append(logBuf, "=== 步骤 7/7: 启动 Agent ===");
            if (octopProps.isEnabled() && octopAgentSlug != null) {
                try {
                    octopClient.startAgent(octopAgentSlug);
                    append(logBuf, "  ✓ Agent 已启动");
                    agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "RUNNING");
                } catch (Exception e) {
                    append(logBuf, "  ✗ 启动失败: " + e.getMessage() + "（状态保持 BUILT）");
                    agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "BUILT");
                }
            } else {
                append(logBuf, "  骨架模式：标记为 BUILT");
                agentInfoMapper.updateOctopInfo(agentId, octopAgentId, octopAgentSlug, "BUILT");
            }

            long duration = System.currentTimeMillis() - t0;
            // OCTOP 已启用但 Agent 未创建成功时，不能误报为构建成功
            boolean octopAgentMissing = octopProps.isEnabled() && octopAgentSlug == null;
            build.setBuildStatus(octopAgentMissing ? "FAILED" : "SUCCESS");
            if (octopAgentMissing) {
                build.setBuildErrorMsg("OCTOP Agent 创建/复用失败，三要素未挂载");
            }
            build.setBuildEndTime(new Date());
            build.setBuildDurationMs(duration);
            append(logBuf, octopAgentMissing
                    ? "=== 构建失败：OCTOP Agent 未创建，后续要素未挂载 ==="
                    : "=== 构建完成，耗时 " + duration + " ms ===");
            build.setBuildLog(logBuf.toString());
            buildMapper.update(build);

            log.info("Agent [{}] build {} in {}ms, octopAgentId={}", agentId,
                    build.getBuildStatus(), duration, octopAgentId);

        } catch (Exception e) {
            log.error("Agent build FAILED: ", e);
            build.setBuildStatus("FAILED");
            build.setBuildEndTime(new Date());
            build.setBuildErrorMsg(e.getMessage());
            build.setBuildLog(logBuf.toString() + "\n[ERROR] " + e.getMessage());
            buildMapper.update(build);
            agentInfoMapper.updateOctopInfo(agentId, build.getOctopAgentId(), build.getOctopAgentSlug(), "DRAFT");
        }

        return build;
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
