package com.huidiandian.ai.service.lowcode;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Agent SSE 共享心跳调度器（单线程定时推送，避免每请求独占一线程）
 *
 * @author huidiandian
 */
@Component
public class LowcodeAgentHeartbeatScheduler {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentHeartbeatScheduler.class);
    private static final long HEARTBEAT_INTERVAL_MS = 15000L;

    private final Map<String, SseEmitter> activeEmitters = new ConcurrentHashMap<>();
    private ScheduledExecutorService scheduler;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @PostConstruct
    public void start() {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "lc-agent-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleAtFixedRate(this::sendHeartbeats, HEARTBEAT_INTERVAL_MS,
                HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @PreDestroy
    public void shutdown() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        activeEmitters.clear();
    }

    public void register(String sessionId, SseEmitter emitter) {
        activeEmitters.put(sessionId, emitter);
        emitter.onCompletion(() -> unregister(sessionId));
        emitter.onTimeout(() -> unregister(sessionId));
        emitter.onError(ex -> unregister(sessionId));
    }

    public void unregister(String sessionId) {
        activeEmitters.remove(sessionId);
    }

    private void sendHeartbeats() {
        Iterator<Map.Entry<String, SseEmitter>> iterator = activeEmitters.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, SseEmitter> entry = iterator.next();
            try {
                sseHelper.sendProgress(entry.getValue(), "ping", "heartbeat");
            } catch (Exception e) {
                log.debug("心跳推送失败，移除会话: {}", entry.getKey());
                iterator.remove();
            }
        }
    }
}
