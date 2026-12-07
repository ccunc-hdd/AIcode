package com.huidiandian.ai.service.lowcode;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Agent SSE 共享心跳调度器（单线程定时推送，避免每请求独占一线程）
 */
@Component
public class LowcodeAgentHeartbeatScheduler {

    private static final long HEARTBEAT_INTERVAL_MS = 15000L;

    private ScheduledExecutorService scheduler;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @PostConstruct
    public void start() {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "lc-agent-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleAtFixedRate(sessionManager::sendHeartbeats, HEARTBEAT_INTERVAL_MS,
                HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    public void shutdown() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
