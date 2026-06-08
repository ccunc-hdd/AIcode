package com.huidiandian.ai.service.lowcode;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.common.utils.StringUtils;

/**
 * Agent 会话管理：客户端断开/用户取消时释放模板锁，避免无法再次发起转换。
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
        String templateLockKey = buildTemplateLockKey(appKey, templateId);
        AgentSession session = new AgentSession(templateLockKey, ticket, emitter);
        sessionsById.put(sessionId, session);
        sessionIdByTemplateLockKey.put(templateLockKey, sessionId);

        Runnable onClientDisconnect = () -> cancelSession(sessionId, "客户端连接已断开");
        emitter.onCompletion(onClientDisconnect);
        emitter.onTimeout(onClientDisconnect);
        emitter.onError(ex -> cancelSession(sessionId, "客户端连接异常"));
        return session;
    }

    public void cancelSession(String sessionId, String reason) {
        AgentSession session = sessionsById.get(sessionId);
        if (session == null) {
            return;
        }
        if (session.cancelled.compareAndSet(false, true)) {
            log.info("Agent 会话已取消: sessionId={}, reason={}", sessionId, reason);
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
        sessionIdByTemplateLockKey.remove(session.templateLockKey, sessionId);
        releaseTicketOnce(session);
    }

    public boolean isCancelled(String sessionId) {
        AgentSession session = sessionsById.get(sessionId);
        return session != null && session.cancelled.get();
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
                log.debug("心跳推送失败，取消会话: {}", entry.getKey());
                cancelSession(entry.getKey(), "心跳推送失败");
            }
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

    private static final class AgentSession {
        private final String templateLockKey;
        private final LowcodeAgentAdmissionService.AdmissionTicket ticket;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private final AtomicBoolean released = new AtomicBoolean(false);
        private final SseEmitter emitter;

        private AgentSession(String templateLockKey,
                LowcodeAgentAdmissionService.AdmissionTicket ticket, SseEmitter emitter) {
            this.templateLockKey = templateLockKey;
            this.ticket = ticket;
            this.emitter = emitter;
        }
    }
}
