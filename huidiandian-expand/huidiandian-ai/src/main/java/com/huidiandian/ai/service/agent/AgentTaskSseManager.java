package com.huidiandian.ai.service.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;

/**
 * Agent 任务 SSE Emitter 管理器，支持 log、progress、question、heartbeat 和 done 事件。
 * <p>
 * 通过内存事件缓冲解决「任务已开始推送、前端尚未订阅」的竞态：订阅时回放缓冲，
 * 若任务已结束则立即补发 done。
 *
 * @author huidiandian
 */
@Component
public class AgentTaskSseManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskSseManager.class);

    /** 单任务最大缓冲事件数，防止异常长输出撑爆堆内存 */
    private static final int MAX_BUFFER_EVENTS = 2000;

    /** 任务结束后无人订阅时，缓冲保留时长 */
    private static final long ORPHAN_BUFFER_TTL_MINUTES = 10L;

    /** 终态墓碑保留时长，必须覆盖 CLI 日志线程 join 超时后仍可能到达的迟到推送 */
    private static final long TOMBSTONE_TTL_MINUTES = 30L;

    /** taskId → SseEmitter */
    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /** taskId → 已产生但可能尚未送达前端的事件 */
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEvent>> eventBuffers = new ConcurrentHashMap<>();

    /** taskId → 终态 JSON，供晚到的订阅者补发 done */
    private final ConcurrentHashMap<String, String> completedPayload = new ConcurrentHashMap<>();

    /** taskId → 墓碑过期时间戳，终态后拒绝迟到推送，避免日志线程重建缓冲造成泄漏 */
    private final ConcurrentHashMap<String, Long> tombstones = new ConcurrentHashMap<>();

    private final ScheduledExecutorService heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "agent-sse-heartbeat");
        thread.setDaemon(true);
        return thread;
    });

    @Value("${agent.claude.sse-timeout-ms:3900000}")
    private long sseTimeoutMs;

    private record SseEvent(String name, String data) {
    }

    public AgentTaskSseManager() {
        heartbeatExecutor.scheduleWithFixedDelay(this::sendHeartbeats, 15, 15, TimeUnit.SECONDS);
        heartbeatExecutor.scheduleWithFixedDelay(this::evictExpiredTombstones, 1, 1, TimeUnit.MINUTES);
    }

    public SseEmitter createEmitter(String taskId) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        SseEmitter previous = emitters.put(taskId, emitter);
        if (previous != null) {
            try {
                previous.complete();
            } catch (Exception ignored) {
                // 旧连接可能已关闭
            }
        }
        emitter.onCompletion(() -> emitters.remove(taskId, emitter));
        emitter.onTimeout(() -> emitters.remove(taskId, emitter));
        emitter.onError(e -> emitters.remove(taskId, emitter));

        List<SseEvent> buffered = eventBuffers.getOrDefault(taskId, new CopyOnWriteArrayList<>());
        for (SseEvent event : new ArrayList<>(buffered)) {
            try {
                emitter.send(SseEmitter.event().name(event.name()).data(event.data()));
            } catch (Exception e) {
                log.warn("SSE 回放事件失败: taskId={}", taskId);
                emitters.remove(taskId, emitter);
                return emitter;
            }
        }

        String donePayload = completedPayload.get(taskId);
        if (donePayload != null) {
            try {
                emitter.send(SseEmitter.event().name("done").data(donePayload));
                emitter.complete();
            } catch (Exception ignored) {
                // 客户端已断开时忽略
            } finally {
                emitters.remove(taskId, emitter);
                cleanupBuffers(taskId);
            }
        } else if (tombstones.containsKey(taskId)) {
            // 已 discard 的任务没有终态载荷，直接结束连接，避免前端长挂
            emitters.remove(taskId, emitter);
            emitter.complete();
        }
        return emitter;
    }

    public void pushLog(String taskId, String logLine) {
        push(taskId, new SseEvent("log", logLine));
    }

    public void pushProgress(String taskId, int currentStage, int totalStage,
                             String stageName, int progressPercent, String detail) {
        String data = JSON.toJSONString(Map.of(
                "currentStage", currentStage,
                "totalStage", totalStage,
                "stageName", stageName,
                "progressPercent", progressPercent,
                "detail", detail));
        push(taskId, new SseEvent("progress", data));
    }

    public void pushQuestion(String taskId, String questionId, String question,
                             String type, List<Object> options, int timeoutSeconds) {
        dropQuestionEvents(taskId);
        String data = JSON.toJSONString(Map.of(
                "questionId", questionId,
                "question", question,
                "type", type == null ? "select" : type,
                "options", options == null ? List.of() : options,
                "timeoutSeconds", timeoutSeconds));
        push(taskId, new SseEvent("question", data));
    }

    /**
     * 问题已答复或超时：从缓冲去掉 question，避免重连回放已失效提问。
     */
    public void clearQuestion(String taskId, String questionId) {
        dropQuestionEvents(taskId);
        String id = questionId == null ? "" : questionId;
        push(taskId, new SseEvent("questionCleared", JSON.toJSONString(Map.of("questionId", id))));
    }

    public void complete(String taskId, String finalStatus, String errorMessage) {
        Map<String, String> payload = new HashMap<>();
        payload.put("status", finalStatus);
        if (errorMessage != null) {
            payload.put("errorMessage", errorMessage);
        }
        String data = JSON.toJSONString(payload);
        markTombstone(taskId);
        completedPayload.put(taskId, data);
        SseEmitter emitter = emitters.remove(taskId);
        if (emitter == null) {
            // 前端尚未订阅：保留缓冲供晚到订阅，超时后清理防泄漏
            CompletableFuture.delayedExecutor(ORPHAN_BUFFER_TTL_MINUTES, TimeUnit.MINUTES)
                    .execute(() -> {
                        if (!emitters.containsKey(taskId)) {
                            cleanupBuffers(taskId);
                        }
                    });
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("done").data(data));
            emitter.complete();
        } catch (Exception ignored) {
            // 客户端已断开时忽略
        } finally {
            cleanupBuffers(taskId);
        }
    }

    /**
     * 丢弃未被订阅消费的缓冲（僵尸任务清理时调用，防止堆内存泄漏）
     */
    public void discard(String taskId) {
        markTombstone(taskId);
        SseEmitter emitter = emitters.remove(taskId);
        if (emitter != null) {
            emitter.complete();
        }
        cleanupBuffers(taskId);
    }

    @PreDestroy
    public void destroy() {
        heartbeatExecutor.shutdownNow();
        emitters.values().forEach(SseEmitter::complete);
        emitters.clear();
    }

    private void push(String taskId, SseEvent event) {
        if (tombstones.containsKey(taskId)) {
            // CLI 日志线程可能在 join 超时后才吐出剩余输出，此时任务已终态，丢弃避免重建缓冲
            log.debug("任务已终态，丢弃迟到 SSE 事件: taskId={}, event={}", taskId, event.name());
            return;
        }
        CopyOnWriteArrayList<SseEvent> buffer = eventBuffers.computeIfAbsent(taskId,
                key -> new CopyOnWriteArrayList<>());
        buffer.add(event);
        if (buffer.size() > MAX_BUFFER_EVENTS) {
            buffer.remove(0);
        }

        SseEmitter emitter = emitters.get(taskId);
        if (emitter != null) {
            send(taskId, emitter, event, true);
        }
    }

    private void sendHeartbeats() {
        String data = JSON.toJSONString(Map.of("timestamp", System.currentTimeMillis()));
        emitters.forEach((taskId, emitter) ->
                send(taskId, emitter, new SseEvent("heartbeat", data), false));
    }

    private void send(String taskId, SseEmitter emitter, SseEvent event, boolean logFailure) {
        try {
            emitter.send(SseEmitter.event().name(event.name()).data(event.data()));
        } catch (Exception e) {
            if (logFailure) {
                log.warn("SSE 推送失败，移除 emitter: taskId={}", taskId);
            }
            emitters.remove(taskId, emitter);
            emitter.complete();
        }
    }

    private void cleanupBuffers(String taskId) {
        eventBuffers.remove(taskId);
        completedPayload.remove(taskId);
    }

    private void dropQuestionEvents(String taskId) {
        CopyOnWriteArrayList<SseEvent> buffer = eventBuffers.get(taskId);
        if (buffer == null || buffer.isEmpty()) {
            return;
        }
        buffer.removeIf(event -> "question".equals(event.name()) || "questionCleared".equals(event.name()));
    }

    private void markTombstone(String taskId) {
        tombstones.put(taskId, System.currentTimeMillis()
                + TimeUnit.MINUTES.toMillis(TOMBSTONE_TTL_MINUTES));
    }

    /**
     * 定时清理过期墓碑，避免长时间运行后 map 无界增长
     */
    void evictExpiredTombstones() {
        long now = System.currentTimeMillis();
        tombstones.entrySet().removeIf(entry -> entry.getValue() <= now);
    }
}
