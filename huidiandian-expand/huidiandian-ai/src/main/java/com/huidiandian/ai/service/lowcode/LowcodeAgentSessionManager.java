package com.huidiandian.ai.service.lowcode;

import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * Agent 会话管理：编写链路 SSE 断开即 cancel；convert 挂起确认时仅 detach 以保留会话与模板锁。
 */
@Component
public class LowcodeAgentSessionManager {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentSessionManager.class);

    private final Map<String, AgentSession> sessionsById = new ConcurrentHashMap<>();
    private final Map<String, String> sessionIdByTemplateLockKey = new ConcurrentHashMap<>();

    @Autowired
    private LowcodeAgentAdmissionService admissionService;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    public AgentSession register(String sessionId, SseEmitter emitter,
            LowcodeAgentAdmissionService.AdmissionTicket ticket, String appKey, String templateId) {
        return register(sessionId, emitter, ticket, appKey, templateId,
                LowcodeAgentConstants.PIPELINE_TYPE_WRITE, null);
    }

    public AgentSession register(String sessionId, SseEmitter emitter,
            LowcodeAgentAdmissionService.AdmissionTicket ticket, String appKey, String templateId,
            String pipelineType, String userId) {
        String templateLockKey = buildTemplateLockKey(appKey, templateId);
        String resolvedPipelineType = StringUtils.isNotEmpty(pipelineType)
                ? pipelineType
                : LowcodeAgentConstants.PIPELINE_TYPE_WRITE;
        AgentSession session = new AgentSession(sessionId, templateLockKey, ticket, emitter,
                resolvedPipelineType, userId, appKey, templateId);
        sessionsById.put(sessionId, session);
        sessionIdByTemplateLockKey.put(templateLockKey, sessionId);

        Runnable onClientDisconnect = () -> handleClientDisconnect(sessionId, "客户端连接已断开");
        emitter.onCompletion(onClientDisconnect);
        emitter.onTimeout(onClientDisconnect);
        emitter.onError(ex -> handleClientDisconnect(sessionId, "客户端连接异常"));
        return session;
    }

    public void cancelSession(String sessionId, String reason) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null) {
            return;
        }
        if (session.cancelled.compareAndSet(false, true)) {
            session.status = SessionStatus.CANCELLED;
            log.info("Agent 会话已取消: sessionId={}, reason={}", sessionId, reason);
            completePendingConfirm(session, null);
            releaseTicketOnce(session);
        }
    }

    /**
     * 按模板取消；若无内存会话则尝试清理 Redis/本地残留锁。
     */
    public boolean cancelByTemplate(String appKey, String templateId) {
        String templateLockKey = buildTemplateLockKey(appKey, templateId);
        String sessionId = sessionIdByTemplateLockKey.get(templateLockKey);
        if (StringUtils.isNotEmpty(sessionId)) {
            cancelSession(sessionId, "用户主动取消");
            return true;
        }
        return admissionService.forceReleaseTemplateLock(appKey, templateId);
    }

    public void finish(String sessionId) {
        AgentSession session = sessionsById.remove(sessionId);
        if (session == null) {
            return;
        }
        session.status = SessionStatus.FINISHED;
        sessionIdByTemplateLockKey.remove(session.templateLockKey, sessionId);
        completePendingConfirm(session, null);
        releaseTicketOnce(session);
    }

    public boolean isCancelled(String sessionId) {
        AgentSession session = sessionsById.get(sessionId);
        return session != null && session.cancelled.get();
    }

    /**
     * 等待用户确认；返回确认载荷，取消/超时返回 null 并抛业务异常由调用方处理。
     */
    public JSONObject awaitUserConfirm(String sessionId, long timeoutMinutes) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null || session.cancelled.get()) {
            throw new ServiceException("编写会话已结束，无法等待确认");
        }
        CompletableFuture<JSONObject> future = new CompletableFuture<>();
        session.pendingConfirm = future;
        try {
            return future.get(Math.max(1, timeoutMinutes), TimeUnit.MINUTES);
        } catch (TimeoutException e) {
            throw new ServiceException("等待用户确认超时（" + timeoutMinutes + " 分钟）");
        } catch (Exception e) {
            if (session.cancelled.get()) {
                throw new ServiceException("编写已取消");
            }
            throw new ServiceException("等待用户确认失败：" + e.getMessage());
        } finally {
            session.pendingConfirm = null;
        }
    }

    /**
     * 提交用户确认结果，唤醒流水线。
     */
    public boolean submitUserConfirm(String sessionId, JSONObject confirmPayload) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null) {
            return false;
        }
        CompletableFuture<JSONObject> future = session.pendingConfirm;
        if (future == null) {
            return false;
        }
        return future.complete(confirmPayload);
    }

    public AgentSession getSession(String sessionId) {
        return sessionsById.get(sessionId);
    }

    public int countPendingConfirmByUser(String userId) {
        if (StringUtils.isEmpty(userId)) {
            return 0;
        }
        int count = 0;
        for (AgentSession session : sessionsById.values()) {
            if (session.status == SessionStatus.PENDING_CONFIRM
                    && LowcodeAgentConstants.PIPELINE_TYPE_CONVERT.equals(session.pipelineType)
                    && userId.equals(session.userId)) {
                count++;
            }
        }
        return count;
    }

    public AgentSession findByTemplateId(String appKey, String templateId) {
        String templateLockKey = buildTemplateLockKey(appKey, templateId);
        String sessionId = sessionIdByTemplateLockKey.get(templateLockKey);
        if (StringUtils.isEmpty(sessionId)) {
            return null;
        }
        return sessionsById.get(sessionId);
    }

    public AgentSession getPendingConvertSession(String templateId) {
        if (StringUtils.isEmpty(templateId)) {
            return null;
        }
        for (AgentSession session : sessionsById.values()) {
            if (templateId.equals(session.templateId)
                    && LowcodeAgentConstants.PIPELINE_TYPE_CONVERT.equals(session.pipelineType)
                    && session.status == SessionStatus.PENDING_CONFIRM
                    && !session.cancelled.get()) {
                return session;
            }
        }
        return null;
    }

    public void markPendingConfirm(String sessionId, Object bindingPlan, Instant expiresAt) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null) {
            return;
        }
        session.status = SessionStatus.PENDING_CONFIRM;
        session.bindingPlanCache = bindingPlan;
        session.expiresAt = expiresAt;
    }

    public void detachSse(String sessionId) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null) {
            return;
        }
        session.sseDetached = true;
        session.emitter = null;
        log.info("Agent 会话 SSE 已 detach: sessionId={}, pipelineType={}, status={}",
                sessionId, session.pipelineType, session.status);
    }

    /**
     * 标记确认已提交，防重复确认；若已提交返回 false。
     */
    public boolean markConfirmSubmitted(String sessionId) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null) {
            return false;
        }
        return session.confirmSubmitted.compareAndSet(false, true);
    }

    public void sendHeartbeats() {
        Iterator<Map.Entry<String, AgentSession>> iterator = sessionsById.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, AgentSession> entry = iterator.next();
            AgentSession session = entry.getValue();
            if (session.cancelled.get() || session.emitter == null) {
                continue;
            }
            try {
                sseHelper.sendProgress(session.emitter, "ping", "heartbeat");
            } catch (Exception e) {
                log.debug("心跳推送失败: sessionId={}", entry.getKey());
                if (session.isConvertPendingConfirm()) {
                    detachSse(entry.getKey());
                } else {
                    cancelSession(entry.getKey(), "心跳推送失败");
                }
            }
        }
    }

    private void handleClientDisconnect(String sessionId, String reason) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null || session.cancelled.get()) {
            return;
        }
        if (session.isConvertPendingConfirm()) {
            detachSse(sessionId);
            return;
        }
        cancelSession(sessionId, reason);
    }

    private void completePendingConfirm(AgentSession session, JSONObject payload) {
        CompletableFuture<JSONObject> future = session.pendingConfirm;
        if (future != null && !future.isDone()) {
            future.complete(payload);
        }
    }

    private void releaseTicketOnce(AgentSession session) {
        if (session.released.compareAndSet(false, true)) {
            admissionService.release(session.ticket);
        }
    }

    private String buildTemplateLockKey(String appKey, String templateId) {
        return admissionService.normalizeAppKeyForLock(appKey) + ":" + templateId;
    }

    public enum SessionStatus {
        RUNNING,
        PENDING_CONFIRM,
        FINISHED,
        CANCELLED
    }

    public static final class AgentSession {
        private final String sessionId;
        private final String templateLockKey;
        private final LowcodeAgentAdmissionService.AdmissionTicket ticket;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private final AtomicBoolean released = new AtomicBoolean(false);
        private final AtomicBoolean confirmSubmitted = new AtomicBoolean(false);
        private final String pipelineType;
        private final String userId;
        private final String appKey;
        private final String templateId;
        private volatile SseEmitter emitter;
        private volatile SessionStatus status = SessionStatus.RUNNING;
        private volatile boolean sseDetached;
        private volatile Object bindingPlanCache;
        private volatile Instant expiresAt;
        private volatile CompletableFuture<JSONObject> pendingConfirm;

        private AgentSession(String sessionId, String templateLockKey,
                LowcodeAgentAdmissionService.AdmissionTicket ticket, SseEmitter emitter,
                String pipelineType, String userId, String appKey, String templateId) {
            this.sessionId = sessionId;
            this.templateLockKey = templateLockKey;
            this.ticket = ticket;
            this.emitter = emitter;
            this.pipelineType = pipelineType;
            this.userId = userId;
            this.appKey = appKey;
            this.templateId = templateId;
        }

        public boolean isConvertPendingConfirm() {
            return LowcodeAgentConstants.PIPELINE_TYPE_CONVERT.equals(pipelineType)
                    && status == SessionStatus.PENDING_CONFIRM;
        }

        public String getSessionId() {
            return sessionId;
        }

        public String getPipelineType() {
            return pipelineType;
        }

        public SessionStatus getStatus() {
            return status;
        }

        public boolean isSseDetached() {
            return sseDetached;
        }

        public String getUserId() {
            return userId;
        }

        public Object getBindingPlanCache() {
            return bindingPlanCache;
        }

        public Instant getExpiresAt() {
            return expiresAt;
        }

        public AtomicBoolean getConfirmSubmitted() {
            return confirmSubmitted;
        }

        public String getAppKey() {
            return appKey;
        }

        public String getTemplateId() {
            return templateId;
        }

        public SseEmitter getEmitter() {
            return emitter;
        }
    }
}
