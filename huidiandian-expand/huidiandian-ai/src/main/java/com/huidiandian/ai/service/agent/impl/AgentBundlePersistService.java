package com.huidiandian.ai.service.agent.impl;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.ai.domain.agent.AiAgentBuild;
import com.huidiandian.ai.domain.agent.AiAgentDesign;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.agent.AiAgentKnowledge;
import com.huidiandian.ai.domain.agent.AiAgentMcp;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;
import com.huidiandian.ai.domain.agent.AiAgentRequirement;
import com.huidiandian.ai.domain.agent.AiAgentSkill;
import com.huidiandian.ai.domain.dto.agent.AgentBundleRequest;
import com.huidiandian.ai.mapper.agent.AiAgentBuildMapper;
import com.huidiandian.ai.mapper.agent.AiAgentDesignMapper;
import com.huidiandian.ai.mapper.agent.AiAgentKnowledgeMapper;
import com.huidiandian.ai.mapper.agent.AiAgentMcpMapper;
import com.huidiandian.ai.mapper.agent.AiAgentPageRelMapper;
import com.huidiandian.ai.mapper.agent.AiAgentRequirementMapper;
import com.huidiandian.ai.mapper.agent.AiAgentSkillMapper;
import com.huidiandian.ai.mapper.agent.AiAgentInfoMapper;
import com.huidiandian.ai.service.agent.helper.AgentBuildStepCodec;
import com.huidiandian.common.utils.SecurityUtils;

/**
 * R1 七表原子落库（独立事务 Bean，避免同类自调用导致 @Transactional 失效）。
 * 任一表写入失败 → 整单回滚，不留下半套数据。
 *
 * @author huidiandian
 */
@Service
public class AgentBundlePersistService {

    private static final Logger log = LoggerFactory.getLogger(AgentBundlePersistService.class);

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

    private final ObjectMapper json = new ObjectMapper();

    /** 落库结果 */
    public static class Result {
        public Long agentId;
        public boolean replayed;
        public boolean skipBuild;
        public AiAgentBuild latestBuild;
        public Map<String, Integer> written;
    }

    /**
     * 七表单事务写入。幂等键：当前库内 agentCode（uk_agent_code）。
     * 重放时更新 info、子表先删后插（条数与提交一致，不增长）。
     */
    @Transactional(rollbackFor = Exception.class)
    public Result write(AgentBundleRequest req, Long appId, boolean idempotent) {
        Result r = new Result();
        r.written = new LinkedHashMap<>();
        AgentBundleRequest.AgentPart a = req.getAgent();
        if (a == null || a.getAgentCode() == null || a.getAgentCode().isBlank()) {
            throw new IllegalArgumentException("agent.agentCode 必填");
        }

        AiAgentInfo existing = agentInfoMapper.selectByAgentCode(a.getAgentCode());
        boolean replayed = existing != null;
        r.replayed = replayed;

        // 1. info
        AiAgentInfo info = toInfo(a, appId);
        Long agentId;
        if (replayed) {
            agentId = existing.getId();
            info.setId(agentId);
            agentInfoMapper.updateAiAgentInfo(info);
        } else {
            agentInfoMapper.insertAiAgentInfo(info);
            agentId = info.getId();
        }
        r.agentId = agentId;
        r.written.put("info", 1);

        // 2. requirement（请求未提供则保留现有数据，避免误清空）
        if (req.getRequirement() != null) {
            requirementMapper.deleteByAgentId(agentId);
            AiAgentRequirement row = toRequirement(req.getRequirement(), agentId,
                    a.getAgentName(), appId, a.getSubsystemId());
            requirementMapper.insert(row);
            r.written.put("requirement", 1);
        } else {
            r.written.put("requirement", 0);
        }

        // 3. design
        if (req.getDesign() != null) {
            designMapper.deleteByAgentId(agentId);
            AiAgentDesign d = toDesign(req.getDesign(), agentId);
            designMapper.insert(d);
            r.written.put("design", 1);
        } else {
            r.written.put("design", 0);
        }

        // 4. skills
        int n = 0;
        if (req.getSkills() != null) {
            skillMapper.deleteByAgentId(agentId);
            for (AgentBundleRequest.SkillPart s : req.getSkills()) {
                skillMapper.insert(toSkill(s, agentId, n++));
            }
        }
        r.written.put("skill", n);

        // 5. mcp
        n = 0;
        if (req.getMcp() != null) {
            mcpMapper.deleteByAgentId(agentId);
            for (AgentBundleRequest.McpPart m : req.getMcp()) {
                mcpMapper.insert(toMcp(m, agentId, appId));
                n++;
            }
        }
        r.written.put("mcp", n);

        // 6. knowledge（R4：落库时即计算内容哈希，供构建阶段复用命中）
        n = 0;
        if (req.getKnowledge() != null) {
            knowledgeMapper.deleteByAgentId(agentId);
            for (AgentBundleRequest.KnowledgePart k : req.getKnowledge()) {
                knowledgeMapper.insert(toKnowledge(k, agentId, n++));
            }
        }
        r.written.put("knowledge", n);

        // 7. pageRel
        n = 0;
        if (req.getPageRel() != null) {
            pageRelMapper.deleteByAgentId(agentId);
            for (AgentBundleRequest.PageRelPart p : req.getPageRel()) {
                pageRelMapper.insert(toPageRel(p, agentId, appId, n++));
            }
        }
        r.written.put("pageRel", n);

        AiAgentBuild latest = buildMapper.selectLatestByAgentId(agentId);
        r.latestBuild = latest;
        r.skipBuild = replayed && idempotent && latest != null;
        log.info("bundle write agentCode={} agentId={} replayed={} skipBuild={} written={}",
                a.getAgentCode(), agentId, replayed, r.skipBuild, r.written);
        return r;
    }

    // ==================== 映射辅助 ====================

    private AiAgentInfo toInfo(AgentBundleRequest.AgentPart a, Long appId) {
        AiAgentInfo info = new AiAgentInfo();
        info.setAgentCode(a.getAgentCode());
        info.setAgentName(a.getAgentName());
        info.setAgentDescription(a.getAgentDescription());
        info.setAppId(appId);
        info.setSubsystemId(a.getSubsystemId());
        info.setRelatedModules(toJson(a.getModuleIds()));
        info.setRelatedPages(toJson(a.getRelatedPages()));
        info.setIsKeyPage(a.getIsKeyPage() == null ? null : String.valueOf(a.getIsKeyPage()));
        info.setPriority(a.getPriority());
        info.setStatus(a.getStatus() == null || a.getStatus().isBlank() ? "DRAFT" : a.getStatus());
        info.setIcon(a.getIcon());
        stamp(info);
        return info;
    }

    private AiAgentRequirement toRequirement(AgentBundleRequest.RequirementPart r, Long agentId,
                                             String agentName, Long appId, Long subsystemId) {
        AiAgentRequirement row = new AiAgentRequirement();
        row.setAgentId(agentId);
        // ai_agent_requirement 冗余 NOT NULL 列：agent_name / app_id / subsystem_id
        row.setAgentName(agentName);
        row.setAppId(appId);
        row.setSubsystemId(subsystemId);
        row.setAnalysisStatus(r.getAnalysisStatus() == null ? "COMPLETED" : r.getAnalysisStatus());
        if (r.getSummary() != null) {
            row.setFunctionSummary(r.getSummary().getFunction());
            row.setDesignSummary(r.getSummary().getDesign());
            row.setPromptSummary(r.getSummary().getPrompt());
            row.setSkillSummary(r.getSummary().getSkill());
            row.setMcpSummary(r.getSummary().getMcp());
            row.setKnowledgeSummary(r.getSummary().getKnowledge());
        }
        row.setSourceDocRefs(toJson(r.getSourceDocRefs()));
        stamp(row);
        return row;
    }

    private AiAgentDesign toDesign(AgentBundleRequest.DesignPart d, Long agentId) {
        AiAgentDesign row = new AiAgentDesign();
        row.setAgentId(agentId);
        row.setDesignVersion(d.getVersion() == null ? 1 : d.getVersion());
        row.setPromptRole(d.getPromptRole());
        row.setPromptSystem(d.getPromptSystem());
        row.setPromptWelcome(d.getWelcomeMessage());
        row.setConfigModel(d.getModel());
        row.setConfigTemperature(d.getTemperature());
        row.setConfigMaxTokens(d.getMaxTokens());
        stamp(row);
        return row;
    }

    private AiAgentSkill toSkill(AgentBundleRequest.SkillPart s, Long agentId, int idx) {
        AiAgentSkill row = new AiAgentSkill();
        row.setAgentId(agentId);
        row.setSkillSlug(s.getSkillCode());
        row.setSkillName(s.getSkillName());
        row.setSkillType(s.getKind());
        row.setSkillContent(s.getContent());
        row.setEnabled(normEnabled(s.getEnabled()));
        row.setSortOrder(idx + 1);
        stamp(row);
        return row;
    }

    private AiAgentMcp toMcp(AgentBundleRequest.McpPart m, Long agentId, Long appId) {
        AiAgentMcp row = new AiAgentMcp();
        row.setAgentId(agentId);
        row.setMcpName(m.getServerName());
        row.setMcpType(m.getServerType());
        row.setMcpUrl(m.getUrl());
        row.setMcpCommand(m.getCommand());
        row.setMcpArgs(m.getArgs());
        row.setMcpTools(toJson(m.getTools()));
        row.setEnabled(normEnabled(m.getEnabled()));
        stamp(row);
        return row;
    }

    private AiAgentKnowledge toKnowledge(AgentBundleRequest.KnowledgePart k, Long agentId, int idx) {
        AiAgentKnowledge row = new AiAgentKnowledge();
        row.setAgentId(agentId);
        row.setKnowledgeName(k.getTitle());
        row.setKnowledgeContent(k.getContent());
        row.setKnowledgeType("TEXT");
        row.setSortOrder(idx + 1);
        row.setKnowledgeFileHash(AgentBuildStepCodec.sha256(k.getContent()));
        row.setReusePolicy((k.getReusePolicy() == null || k.getReusePolicy().isBlank()) ? "reuse" : k.getReusePolicy());
        stamp(row);
        return row;
    }

    private AiAgentPageRel toPageRel(AgentBundleRequest.PageRelPart p, Long agentId, Long appId, int idx) {
        AiAgentPageRel row = new AiAgentPageRel();
        row.setAgentId(agentId);
        row.setAppId(appId);
        row.setPageId(p.getPageId());
        row.setPageCode(p.getPageCode());
        row.setPageName(p.getPageName());
        row.setButtonLabel(p.getButtonLabel());
        row.setButtonIcon(p.getButtonIcon());
        row.setButtonPosition(p.getButtonPosition());
        row.setDrawerPosition(p.getDrawerPosition());
        row.setDrawerWidth(p.getDrawerWidth());
        row.setEnabled(normEnabled(p.getEnabled()));
        row.setSortOrder(p.getSortOrder() == null ? idx + 1 : p.getSortOrder());
        stamp(row);
        return row;
    }

    private void stamp(Object entity) {
        String user = SecurityUtils.getUsername();
        Date now = new Date();
        try {
            entity.getClass().getMethod("setCreateBy", String.class).invoke(entity, user);
            entity.getClass().getMethod("setCreateTime", Date.class).invoke(entity, now);
            entity.getClass().getMethod("setUpdateBy", String.class).invoke(entity, user);
            entity.getClass().getMethod("setUpdateTime", Date.class).invoke(entity, now);
        } catch (Exception ignored) {
            // 非 BaseEntity（如 build/monitor）无这些字段，忽略
        }
    }

    private String normEnabled(String s) {
        if (s == null) {
            return "0";
        }
        return ("1".equals(s) || "true".equalsIgnoreCase(s)) ? "1" : "0";
    }

    private String toJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return json.writeValueAsString(obj);
        } catch (Exception e) {
            return null;
        }
    }
}
