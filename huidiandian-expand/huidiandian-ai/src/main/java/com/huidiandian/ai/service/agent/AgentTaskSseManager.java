package com.huidiandian.ai.service.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Agent 任务 SSE Emitter 管理器。
 * <p>
 * 通过内存日志缓冲解决「任务已开始推送、前端尚未订阅」的竞态：订阅时回放缓冲，
 * 若任务已结束则立即补发 done。
 *
 * @author huidiandian
 */
@Component
public class AgentTaskSseManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskSseManager.class);

    /** 单任务最大缓冲行数，防止异常长输出撑爆堆内存 */
    private static final int MAX_BUFFER_LINES = 2000;

    /** 任务结束后无人订阅时，缓冲保留时长 */
    private static final long ORPHAN_BUFFER_TTL_MINUTES = 10L;

    /** taskId → SseEmitter */
    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /** taskId → 已产生但可能尚未送达前端的日志 */
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<String>> logBuffers = new ConcurrentHashMap<>();

    /** taskId → 终态（SUCCESS/FAILED），供晚到的订阅者补发 done */
    private final ConcurrentHashMap<String, String> completedStatus = new ConcurrentHashMap<>();

    /**
     * 前端订阅时调用，创建并缓存 SseEmitter；回放缓冲日志，必要时立即 complete。
     */
    public SseEmitter createEmitter(String taskId) {
        // 超时时间与 Claude Code 最长执行时间保持一致（900 秒）
        SseEmitter emitter = new SseEmitter(900_000L);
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

        List<String> buffered = logBuffers.getOrDefault(taskId, new CopyOnWriteArrayList<>());
        for (String line : new ArrayList<>(buffered)) {
            try {
                emitter.send(SseEmitter.event().name("log").data(line));
            } catch (Exception e) {
                log.warn("SSE 回放日志失败: taskId={}", taskId);
                emitters.remove(taskId, emitter);
                return emitter;
            }
        }

        String doneStatus = completedStatus.get(taskId);
        if (doneStatus != null) {
            try {
                emitter.send(SseEmitter.event().name("done").data(doneStatus));
                emitter.complete();
            } catch (Exception ignored) {
                // 客户端已断开时忽略
            } finally {
                emitters.remove(taskId, emitter);
                cleanupBuffers(taskId);
            }
        }
        return emitter;
    }

    /**
     * 任务执行中推送单条日志（先入缓冲，再尝试推送）
     */
    public void pushLog(String taskId, String logLine) {
        CopyOnWriteArrayList<String> buffer = logBuffers.computeIfAbsent(taskId,
                k -> new CopyOnWriteArrayList<>());
        buffer.add(logLine);
        if (buffer.size() > MAX_BUFFER_LINES) {
            buffer.remove(0);
        }

        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("log").data(logLine));
        } catch (Exception e) {
            log.warn("SSE 推送失败，移除 emitter: taskId={}", taskId);
            emitters.remove(taskId, emitter);
        }
    }

    /**
     * 任务结束时发送 done 事件并关闭连接
     */
    public void complete(String taskId, String finalStatus) {
        completedStatus.put(taskId, finalStatus);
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
            emitter.send(SseEmitter.event().name("done").data(finalStatus));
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
        emitters.remove(taskId);
        cleanupBuffers(taskId);
    }

    private void cleanupBuffers(String taskId) {
        logBuffers.remove(taskId);
        completedStatus.remove(taskId);
    }
}
