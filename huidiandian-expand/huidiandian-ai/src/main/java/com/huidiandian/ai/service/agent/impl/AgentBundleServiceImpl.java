package com.huidiandian.ai.service.agent.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.ai.domain.agent.AgentBuildStep;
import com.huidiandian.ai.domain.agent.AiAgentBuild;
import com.huidiandian.ai.domain.dto.agent.AgentBundleRequest;
import com.huidiandian.ai.domain.dto.agent.AgentBundleResponse;
import com.huidiandian.ai.service.agent.IAgentBuildService;
import com.huidiandian.ai.service.agent.IAgentBundleService;
import com.huidiandian.ai.service.agent.helper.AgentBuildStepCodec;
import com.huidiandian.ai.service.agent.helper.OctopSnapshotHelper;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;

/**
 * R1 批量落库编排：解析 appId → 七表原子写（独立事务）→ 可选构建 → 组装响应。
 * 构建在事务外执行，避免 OCTOP 网络调用长事务；构建失败不回滚已落库数据（可重试）。
 *
 * @author huidiandian
 */
@Service
public class AgentBundleServiceImpl implements IAgentBundleService {

    private static final Logger log = LoggerFactory.getLogger(AgentBundleServiceImpl.class);

    @Autowired
    private AgentBundlePersistService persistService;
    @Autowired
    private IAgentBuildService buildService;
    @Autowired
    private OctopApiClient octopClient;
    @Autowired
    private OctopProperties octopProps;
    @Autowired
    private ISysAppService sysAppService;

    @Override
    public AgentBundleResponse bundle(AgentBundleRequest req) {
        String currentAppKey = DynamicDataSourceContextHolder.getDataSourceType();
        Long appId = resolveAppId(req, currentAppKey);

        boolean idempotent = req.getBuild() == null || req.getBuild().isIdempotent();
        AgentBundlePersistService.Result w = persistService.write(req, appId, idempotent);

        AgentBundleResponse resp = new AgentBundleResponse();
        resp.setAgentId(w.agentId);
        resp.setReplayed(w.replayed);
        resp.setWritten(w.written);

        boolean runBuild = req.getBuild() == null || req.getBuild().isRun();
        AiAgentBuild build;
        if (runBuild && !w.skipBuild) {
            build = buildService.buildAgent(w.agentId);
        } else {
            build = w.latestBuild;
        }
        if (build != null) {
            resp.setBuild(toBuildView(build));
            resp.setReadback(buildReadback(build));
        }
        return resp;
    }

    /** 解析 appId：请求体优先，其次按当前/请求 appKey 到主库 sys_app 查 */
    private Long resolveAppId(AgentBundleRequest req, String currentAppKey) {
        if (req.getAgent() != null && req.getAgent().getAppId() != null) {
            return req.getAgent().getAppId();
        }
        String key = (currentAppKey == null || currentAppKey.isBlank() || "master".equals(currentAppKey))
                ? req.getAppKey() : currentAppKey;
        if (key == null || key.isBlank()) {
            return null;
        }
        try {
            DynamicDataSourceContextHolder.push("master");
            SysApp app = sysAppService.selectSysAppByAppKey(key);
            return app == null ? null : app.getAppId();
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private AgentBundleResponse.BuildView toBuildView(AiAgentBuild b) {
        AgentBundleResponse.BuildView v = new AgentBundleResponse.BuildView();
        v.setBuildId(b.getId());
        v.setVersion(b.getBuildVersion());
        v.setStatus(b.getBuildStatus());
        v.setDurationMs(b.getBuildDurationMs());
        v.setOctopAgentId(b.getOctopAgentId());
        v.setOctopAgentSlug(b.getOctopAgentSlug());
        List<AgentBuildStep> steps = AgentBuildStepCodec.fromJson(b.getStepsJson());
        v.setSteps(steps);
        Map<String, String> flags = new LinkedHashMap<>();
        flags.put("mcpConfigured", b.getOctopMcpConfigured());
        flags.put("mcpMounted", b.getOctopMcpMounted());
        flags.put("knowledgeUploaded", b.getOctopKnowledgeUploaded());
        flags.put("knowledgeMounted", b.getOctopKnowledgeMounted());
        v.setOctopFlags(flags);
        return v;
    }

    @SuppressWarnings("unchecked")
    private AgentBundleResponse.ReadbackView buildReadback(AiAgentBuild b) {
        AgentBundleResponse.OctopView v = new AgentBundleResponse.OctopView();
        Map<String, Object> snap = OctopSnapshotHelper.snapshot(octopClient, octopProps, b.getOctopAgentSlug());
        if (snap.containsKey("error")) {
            v.setError((String) snap.get("error"));
        } else {
            Map<String, Object> agent = (Map<String, Object>) snap.get("agent");
            if (agent != null) {
                Object spc = agent.get("systemPromptChars");
                v.setSystemPromptChars(spc == null ? null : ((Number) spc).intValue());
            }
            Object sc = snap.get("skillCount");
            v.setSkillCount(sc == null ? null : ((Number) sc).intValue());
            v.setMcpServers((List<String>) snap.get("mcpServers"));
            v.setKnowledgeBaseIds((List<String>) snap.get("knowledgeBaseIds"));
        }
        AgentBundleResponse.ReadbackView rb = new AgentBundleResponse.ReadbackView();
        rb.setOctop(v);
        return rb;
    }
}
