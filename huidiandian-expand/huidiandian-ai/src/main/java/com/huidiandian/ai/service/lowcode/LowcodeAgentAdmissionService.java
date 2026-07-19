package com.huidiandian.ai.service.lowcode;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码 Agent 任务准入控制（全局 / 应用 / 模板三级）
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentAdmissionService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentAdmissionService.class);

    private static final String KEY_GLOBAL_ACTIVE = "lc:agent:global:active";
    private static final String KEY_APP_ACTIVE_PREFIX = "lc:agent:app:";
    private static final String KEY_TEMPLATE_LOCK_PREFIX = "lc:agent:lock:";

    private static final String ACQUIRE_SCRIPT = ""
            + "local global = tonumber(redis.call('GET', KEYS[1]) or '0') "
            + "if global >= tonumber(ARGV[1]) then return -1 end "
            + "local app = tonumber(redis.call('GET', KEYS[2]) or '0') "
            + "if app >= tonumber(ARGV[2]) then return -2 end "
            + "if redis.call('SET', KEYS[3], ARGV[4], 'NX', 'EX', tonumber(ARGV[3])) == false then return -3 end "
            + "redis.call('INCR', KEYS[1]) "
            + "redis.call('INCR', KEYS[2]) "
            + "redis.call('EXPIRE', KEYS[1], 7200) "
            + "redis.call('EXPIRE', KEYS[2], 7200) "
            + "return 1";

    private static final String RELEASE_SCRIPT = ""
            + "if redis.call('GET', KEYS[3]) == ARGV[1] then redis.call('DEL', KEYS[3]) end "
            + "local global = tonumber(redis.call('GET', KEYS[1]) or '0') "
            + "if global > 0 then redis.call('DECR', KEYS[1]) end "
            + "local app = tonumber(redis.call('GET', KEYS[2]) or '0') "
            + "if app > 0 then redis.call('DECR', KEYS[2]) end "
            + "return 1";

    private final DefaultRedisScript<Long> acquireScript = new DefaultRedisScript<>(ACQUIRE_SCRIPT, Long.class);
    private final DefaultRedisScript<Long> releaseScript = new DefaultRedisScript<>(RELEASE_SCRIPT, Long.class);

    private final AtomicInteger localGlobalActive = new AtomicInteger(0);
    private final Map<String, AtomicInteger> localAppActive = new ConcurrentHashMap<>();
    private final Map<String, String> localTemplateLocks = new ConcurrentHashMap<>();
    private final Map<String, Boolean> releasedLockTokens = new ConcurrentHashMap<>();

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired(required = false)
    private RedisTemplate<Object, Object> redisTemplate;

    /**
     * 尝试获取任务执行许可
     */
    public AdmissionTicket tryAcquire(String appKey, String templateId) {
        String normalizedAppKey = normalizeAppKey(appKey);
        String lockToken = UUID.randomUUID().toString();
        LowcodeAgentProperties.Admission admission = agentProperties.getAdmission();

        Long redisResult = tryAcquireRedis(normalizedAppKey, templateId, lockToken, admission);
        if (redisResult != null) {
            return buildTicketFromRedisResult(redisResult, lockToken, normalizedAppKey, templateId);
        }
        return tryAcquireLocal(normalizedAppKey, templateId, lockToken, admission);
    }

    /**
     * 释放任务执行许可
     */
    public void release(AdmissionTicket ticket) {
        if (ticket == null || !ticket.isAcquired() || StringUtils.isEmpty(ticket.getLockToken())) {
            return;
        }
        if (releasedLockTokens.putIfAbsent(ticket.getLockToken(), Boolean.TRUE) != null) {
            return;
        }
        if (!releaseRedis(ticket)) {
            releaseLocal(ticket);
        }
    }

    /**
     * 强制释放模板锁（无活跃会话时清理残留锁，例如用户暂停后重试）
     */
    public boolean forceReleaseTemplateLock(String appKey, String templateId) {
        String normalizedAppKey = normalizeAppKey(appKey);
        String localLockKey = normalizedAppKey + ":" + templateId;
        localTemplateLocks.remove(localLockKey);

        if (redisTemplate == null) {
            return true;
        }
        try {
            String lockKey = KEY_TEMPLATE_LOCK_PREFIX + normalizedAppKey + ":" + templateId;
            Boolean deleted = redisTemplate.delete(lockKey);
            log.info("强制释放 Agent 模板锁: key={}, deleted={}", lockKey, deleted);
            return Boolean.TRUE.equals(deleted) || !Boolean.TRUE.equals(redisTemplate.hasKey(lockKey));
        } catch (Exception e) {
            log.warn("强制释放 Agent 模板锁失败: {}", e.getMessage());
            return false;
        }
    }

    public String normalizeAppKeyForLock(String appKey) {
        return normalizeAppKey(appKey);
    }

    private Long tryAcquireRedis(String appKey, String templateId, String lockToken,
            LowcodeAgentProperties.Admission admission) {
        if (redisTemplate == null) {
            return null;
        }
        try {
            String appKeyRedis = KEY_APP_ACTIVE_PREFIX + appKey + ":active";
            String lockKey = KEY_TEMPLATE_LOCK_PREFIX + appKey + ":" + templateId;
            return redisTemplate.execute(acquireScript,
                    java.util.Arrays.asList(KEY_GLOBAL_ACTIVE, appKeyRedis, lockKey),
                    admission.getGlobalMaxActive(),
                    admission.getAppMaxActive(),
                    admission.getTemplateLockTtlSeconds(),
                    lockToken);
        } catch (Exception e) {
            log.warn("Redis 准入控制失败，降级为本地计数: {}", e.getMessage());
            return null;
        }
    }

    private boolean releaseRedis(AdmissionTicket ticket) {
        if (redisTemplate == null) {
            return false;
        }
        try {
            String appKeyRedis = KEY_APP_ACTIVE_PREFIX + ticket.getAppKey() + ":active";
            String lockKey = KEY_TEMPLATE_LOCK_PREFIX + ticket.getAppKey() + ":" + ticket.getTemplateId();
            redisTemplate.execute(releaseScript,
                    java.util.Arrays.asList(KEY_GLOBAL_ACTIVE, appKeyRedis, lockKey),
                    ticket.getLockToken());
            return true;
        } catch (Exception e) {
            log.warn("Redis 准入释放失败，降级为本地计数: {}", e.getMessage());
            return false;
        }
    }

    private AdmissionTicket tryAcquireLocal(String appKey, String templateId, String lockToken,
            LowcodeAgentProperties.Admission admission) {
        synchronized (this) {
            if (localGlobalActive.get() >= admission.getGlobalMaxActive()) {
                return AdmissionTicket.rejected(-1);
            }
            AtomicInteger appCounter = localAppActive.computeIfAbsent(appKey, k -> new AtomicInteger(0));
            if (appCounter.get() >= admission.getAppMaxActive()) {
                return AdmissionTicket.rejected(-2);
            }
            String lockKey = appKey + ":" + templateId;
            if (localTemplateLocks.putIfAbsent(lockKey, lockToken) != null) {
                return AdmissionTicket.rejected(-3);
            }
            localGlobalActive.incrementAndGet();
            appCounter.incrementAndGet();
            return AdmissionTicket.acquired(lockToken, appKey, templateId);
        }
    }

    private void releaseLocal(AdmissionTicket ticket) {
        synchronized (this) {
            String lockKey = ticket.getAppKey() + ":" + ticket.getTemplateId();
            if (lockTokenMatches(localTemplateLocks.get(lockKey), ticket.getLockToken())) {
                localTemplateLocks.remove(lockKey);
            }
            if (localGlobalActive.get() > 0) {
                localGlobalActive.decrementAndGet();
            }
            AtomicInteger appCounter = localAppActive.get(ticket.getAppKey());
            if (appCounter != null && appCounter.get() > 0) {
                appCounter.decrementAndGet();
            }
        }
    }

    private AdmissionTicket buildTicketFromRedisResult(Long result, String lockToken, String appKey, String templateId) {
        if (result != null && result == 1L) {
            return AdmissionTicket.acquired(lockToken, appKey, templateId);
        }
        int rejectCode = result != null ? result.intValue() : -99;
        return AdmissionTicket.rejected(rejectCode);
    }

    private String normalizeAppKey(String appKey) {
        if (StringUtils.isEmpty(appKey) || "master".equals(appKey)) {
            return "main";
        }
        return appKey;
    }

    private boolean lockTokenMatches(String current, String expected) {
        return current != null && current.equals(expected);
    }

    /**
     * 准入票据
     */
    public static class AdmissionTicket {
        private final boolean acquired;
        private final int rejectCode;
        private final String lockToken;
        private final String appKey;
        private final String templateId;

        private AdmissionTicket(boolean acquired, int rejectCode, String lockToken, String appKey, String templateId) {
            this.acquired = acquired;
            this.rejectCode = rejectCode;
            this.lockToken = lockToken;
            this.appKey = appKey;
            this.templateId = templateId;
        }

        public static AdmissionTicket acquired(String lockToken, String appKey, String templateId) {
            return new AdmissionTicket(true, 0, lockToken, appKey, templateId);
        }

        public static AdmissionTicket rejected(int rejectCode) {
            return new AdmissionTicket(false, rejectCode, null, null, null);
        }

        public boolean isAcquired() {
            return acquired;
        }

        public String getLockToken() {
            return lockToken;
        }

        public String getAppKey() {
            return appKey;
        }

        public String getTemplateId() {
            return templateId;
        }

        public String getRejectMessage() {
            return switch (rejectCode) {
                case -1 -> "当前系统繁忙，一键编写任务已达上限，请稍后重试";
                case -2 -> "当前应用一键编写任务已达上限，请稍后重试";
                case -3 -> "该页面正在一键编写中，请等待完成后再试";
                default -> "当前无法发起一键编写，请稍后重试";
            };
        }
    }
}
