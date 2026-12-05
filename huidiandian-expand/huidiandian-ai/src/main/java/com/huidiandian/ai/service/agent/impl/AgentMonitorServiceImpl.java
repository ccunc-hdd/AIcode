package com.huidiandian.ai.service.agent.impl;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.agent.AiAgentMonitor;
import com.huidiandian.ai.mapper.agent.AiAgentInfoMapper;
import com.huidiandian.ai.mapper.agent.AiAgentMonitorMapper;
import com.huidiandian.ai.service.agent.IAgentMonitorService;

/**
 * 智能体运行监测Service实现
 *
 * 轮询链路：
 *  1. 查本地 ai_agent_info 找出 status IN (RUNNING, BUILT) 且有 octopAgentSlug 的记录
 *  2. 逐个 GET /api/agents/{slug}/status
 *  3. 写 ai_agent_monitor（新记录）
 *  4. 若状态有变化（running ↔ stopped），同步更新 ai_agent_info.status
 *
 * @author huidiandian
 */
@Service
public class AgentMonitorServiceImpl implements IAgentMonitorService {

    private static final Logger log = LoggerFactory.getLogger(AgentMonitorServiceImpl.class);

    @Autowired private AiAgentMonitorMapper monitorMapper;
    @Autowired private AiAgentInfoMapper agentInfoMapper;
    @Autowired private OctopApiClient octopClient;
    @Autowired private OctopProperties octopProps;

    @Override
    public void pollAgentStates() {
        try {
            syncAllFromOctop();
        } catch (Exception e) {
            log.error("pollAgentStates failed: {}", e.getMessage());
        }
    }

    @Override
    public int syncAllFromOctop() {
        List<AiAgentInfo> agents = agentInfoMapper.selectBuiltAgents();
        int cnt = 0;
        for (AiAgentInfo a : agents) {
            try {
                if (syncOne(a)) cnt++;
            } catch (Exception e) {
                log.warn("sync agent [{}] failed: {}", a.getId(), e.getMessage());
            }
        }
        return cnt;
    }

    @Override
    public int syncAgentFromOctop(Long agentId) {
        AiAgentInfo agent = agentInfoMapper.selectAiAgentInfoById(agentId);
        if (agent == null || agent.getOctopAgentSlug() == null) return 0;
        return syncOne(agent) ? 1 : 0;
    }

    /** 同步单个，返回 true 表示成功 */
    private boolean syncOne(AiAgentInfo agent) {
        AiAgentMonitor monitor = new AiAgentMonitor();
        monitor.setAgentId(agent.getId());
        monitor.setAgentName(agent.getAgentName());
        monitor.setOctopAgentId(agent.getOctopAgentId());
        monitor.setOctopAgentSlug(agent.getOctopAgentSlug());
        monitor.setMonitorTime(new Date());

        if (!octopProps.isEnabled() || agent.getOctopAgentSlug() == null) {
            // 骨架模式：只写一条本地状态
            monitor.setOctopState("unknown");
            monitor.setLocalState(agent.getStatus());
            monitor.setHealthy("1");
            monitor.setCheckMethod("LOCAL_SKELETON");
            monitor.setCreateTime(new Date());
            monitorMapper.insert(monitor);
            return true;
        }

        Map<String, Object> status;
        try {
            status = octopClient.getAgentStatus(agent.getOctopAgentSlug());
        } catch (Exception e) {
            monitor.setOctopState("error");
            monitor.setLocalState("UNKNOWN");
            monitor.setHealthy("0");
            monitor.setLastErrorMsg("智能体AI中台不可达: " + e.getMessage());
            monitor.setCheckMethod("REST_FAILED");
            monitor.setCreateTime(new Date());
            monitorMapper.insert(monitor);
            return true;
        }

        if (status == null) {
            monitor.setOctopState("not_found");
            monitor.setHealthy("0");
            monitor.setLastErrorMsg("智能体AI中台返回 null（Agent 可能已在智能体AI中台侧被删除）");
            monitor.setCheckMethod("REST_NULL");
            monitor.setCreateTime(new Date());
            monitorMapper.insert(monitor);
            return true;
        }

        String octopState = String.valueOf(status.getOrDefault("state", "unknown"));
        monitor.setOctopState(octopState);
        monitor.setHealthy("running".equalsIgnoreCase(octopState) ? "1" : "0");
        monitor.setLocalState(mapOctopState(octopState));
        monitor.setCheckMethod("REST_STATUS");
        Object err = status.get("last_error");
        if (err != null) monitor.setLastErrorMsg(String.valueOf(err));
        monitor.setCreateTime(new Date());
        monitorMapper.insert(monitor);

        // 若状态有明显变化，回写 ai_agent_info.status
        String mapped = mapOctopState(octopState);
        if (!mapped.equals(agent.getStatus())) {
            agentInfoMapper.updateOctopInfo(agent.getId(), agent.getOctopAgentId(), agent.getOctopAgentSlug(), mapped);
            log.info("Agent [{}] 状态 {} → {}", agent.getAgentName(), agent.getStatus(), mapped);
        }
        return true;
    }

    private String mapOctopState(String octopState) {
        switch (octopState.toLowerCase()) {
            case "running": return "RUNNING";
            case "stopped":
            case "stopping":
            case "starting": return "STOPPED";
            case "error": return "DRAFT";
            default: return "BUILT";
        }
    }

    @Override
    public List<AiAgentMonitor> selectOverview() {
        return monitorMapper.selectOverview();
    }

    @Override
    public AiAgentMonitor selectLatestState(Long agentId) {
        return monitorMapper.selectLatestState(agentId);
    }

    @Override
    public List<AiAgentMonitor> selectHistory(Long agentId) {
        return monitorMapper.selectByAgentId(agentId);
    }

    @Override
    public int insertMonitor(AiAgentMonitor entity) {
        if (entity.getCreateTime() == null) entity.setCreateTime(new Date());
        return monitorMapper.insert(entity);
    }

    @Override
    public int updateMonitor(AiAgentMonitor entity) {
        return monitorMapper.update(entity);
    }
}
