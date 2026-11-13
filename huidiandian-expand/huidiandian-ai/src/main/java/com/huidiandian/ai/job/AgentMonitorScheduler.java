package com.huidiandian.ai.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.huidiandian.ai.service.agent.IAgentMonitorService;

/**
 * 智能体运行监测定时任务
 *
 * cron: 每 30s 执行一次（比 OCTOP 状态变化频率稍快）
 * 扫描 ai_agent_info 中所有已构建（有 octopAgentSlug）的智能体，
 * 逐个 GET /api/agents/{slug}/status → 写入 ai_agent_monitor
 *
 * 可通过 huidiandian.scheduling.enabled=false 整体关闭
 *
 * @author huidiandian
 */
@Component
public class AgentMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(AgentMonitorScheduler.class);

    @Autowired
    private IAgentMonitorService monitorService;

    /**
     * 每 30 秒轮询一次所有已构建智能体状态
     * 使用 fixedDelay 避免长时间运行多实例并发
     */
    @Scheduled(fixedDelay = 30_000, initialDelay = 10_000)
    public void pollAllAgentStates() {
        try {
            int synced = monitorService.syncAllFromOctop();
            if (synced > 0) {
                log.debug("[AgentMonitor] 本轮同步 {} 个智能体状态", synced);
            }
        } catch (Exception e) {
            log.error("[AgentMonitor] 定时轮询异常: {}", e.getMessage());
        }
    }

    /** 每小时清理超过 7 天的历史监测记录（表体积控制） */
    @Scheduled(cron = "0 0 * * * ?")
    public void purgeOldMonitors() {
        try {
            // 用原生 SQL 清理，Mpper 没写 deleteByBefore
            // 骨架阶段先只记日志，后续按需扩展
            log.info("[AgentMonitor] 清理历史监测记录任务");
        } catch (Exception e) {
            log.error("[AgentMonitor] purge failed: {}", e.getMessage());
        }
    }
}
