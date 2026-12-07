package com.huidiandian.framework.agent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import com.huidiandian.common.exception.ServiceException;

/**
 * 低代码 Agent 全局资源并发闸门（Redis 优先，失败时降级为 JVM 信号量）
 *
 * @author huidiandian
 */
@Component
public class LowcodeConcurrencyGate {

    private static final Logger log = LoggerFactory.getLogger(LowcodeConcurrencyGate.class);

    private static final String ACQUIRE_SCRIPT = ""
            + "local current = tonumber(redis.call('GET', KEYS[1]) or '0') "
            + "if current >= tonumber(ARGV[1]) then return 0 end "
            + "redis.call('INCR', KEYS[1]) "
            + "redis.call('EXPIRE', KEYS[1], tonumber(ARGV[2])) "
            + "return 1";

    private static final String RELEASE_SCRIPT = ""
            + "local current = tonumber(redis.call('GET', KEYS[1]) or '0') "
            + "if current > 0 then redis.call('DECR', KEYS[1]) end "
            + "return 1";

    private final DefaultRedisScript<Long> acquireScript = new DefaultRedisScript<>(ACQUIRE_SCRIPT, Long.class);
    private final DefaultRedisScript<Long> releaseScript = new DefaultRedisScript<>(RELEASE_SCRIPT, Long.class);
    private final Map<String, Semaphore> localSemaphores = new ConcurrentHashMap<>();

    @Autowired(required = false)
    private RedisTemplate<Object, Object> redisTemplate;

    /**
     * 获取资源槽位
     */
    public void acquire(String resourceKey, int maxConcurrent, int maxWaitSeconds) {
        if (maxConcurrent <= 0) {
            return;
        }
        if (tryAcquireRedis(resourceKey, maxConcurrent, maxWaitSeconds)) {
            return;
        }
        acquireLocal(resourceKey, maxConcurrent, maxWaitSeconds);
    }

    /**
     * 释放资源槽位
     */
    public void release(String resourceKey) {
        if (releaseRedis(resourceKey)) {
            return;
        }
        releaseLocal(resourceKey);
    }

    private boolean tryAcquireRedis(String resourceKey, int maxConcurrent, int maxWaitSeconds) {
        if (redisTemplate == null) {
            return false;
        }
        long deadline = System.currentTimeMillis() + maxWaitSeconds * 1000L;
        while (System.currentTimeMillis() < deadline) {
            try {
                Long result = redisTemplate.execute(acquireScript,
                        java.util.Collections.singletonList(resourceKey),
                        maxConcurrent, 7200);
                if (result != null && result == 1L) {
                    return true;
                }
            } catch (Exception e) {
                log.warn("Redis 资源闸门获取失败，降级为本地信号量: key={}, {}", resourceKey, e.getMessage());
                return false;
            }
            sleepQuietly(200);
        }
        throw new ServiceException("系统资源繁忙（" + resourceKey + "），请稍后重试");
    }

    private boolean releaseRedis(String resourceKey) {
        if (redisTemplate == null) {
            return false;
        }
        try {
            redisTemplate.execute(releaseScript, java.util.Collections.singletonList(resourceKey));
            return true;
        } catch (Exception e) {
            log.warn("Redis 资源闸门释放失败，降级为本地信号量: key={}, {}", resourceKey, e.getMessage());
            return false;
        }
    }

    private void acquireLocal(String resourceKey, int maxConcurrent, int maxWaitSeconds) {
        Semaphore semaphore = localSemaphores.computeIfAbsent(resourceKey, k -> new Semaphore(maxConcurrent, true));
        try {
            if (!semaphore.tryAcquire(maxWaitSeconds, TimeUnit.SECONDS)) {
                throw new ServiceException("系统资源繁忙（" + resourceKey + "），请稍后重试");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("资源等待被中断");
        }
    }

    private void releaseLocal(String resourceKey) {
        Semaphore semaphore = localSemaphores.get(resourceKey);
        if (semaphore != null) {
            semaphore.release();
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
