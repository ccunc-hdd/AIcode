package com.huidiandian.ai.service.agent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 页面级隔离队列 + Claude Code CLI 执行 + 容错回滚
 *
 * @author huidiandian
 */
@Service
public class AgentTaskQueueManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskQueueManager.class);

    /** 页面互斥锁 Key 前缀 */
    public static final String KEY_PAGE_LOCK_PREFIX = "lc:agent:lock:page:";

    /** 任务状态 Key 前缀 */
    public static final String KEY_TASK_STATUS_PREFIX = "lc:agent:task:status:";

    private static final String PAGE_LOCK_ACQUIRE = ""
            + "if redis.call('SET', KEYS[1], ARGV[1], 'NX', 'EX', tonumber(ARGV[2])) then "
            + "  return 1 else return 0 end";

    private static final String PAGE_LOCK_RELEASE = ""
            + "if redis.call('GET', KEYS[1]) == ARGV[1] then "
            + "  return redis.call('DEL', KEYS[1]) else return 0 end";

    /** 允许的任务类型 */
    private static final List<String> ALLOWED_TASK_TYPES = List.of("STATIC_TO_DYNAMIC", "ONE_CLICK_WRITE");

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private AgentTaskSseManager sseManager;

    @Value("${agent.claude.container:claude-code-worker}")
    private String containerName;

    @Value("${agent.claude.workdir:/workspace/base-ry}")
    private String workDir;

    @Value("${agent.page-lock.ttl-seconds:960}")
    private int pageLockTtlSeconds;

    @Value("${agent.claude.timeout-seconds:900}")
    private int claudeTimeoutSeconds;

    private final DefaultRedisScript<Long> acquireLockScript = new DefaultRedisScript<>(PAGE_LOCK_ACQUIRE, Long.class);
    private final DefaultRedisScript<Long> releaseLockScript = new DefaultRedisScript<>(PAGE_LOCK_RELEASE, Long.class);

    /** 页面级隔离队列 */
    private final ConcurrentHashMap<String, ExecutorService> pageQueues = new ConcurrentHashMap<>();

    /**
     * 提交 AI 任务
     *
     * @param appKey   应用 Key
     * @param pageCode 页面编码
     * @param vuePath  Vue 文件路径
     * @param taskType 任务类型
     * @return taskId
     */
    public String submitTask(String appKey, String pageCode, String vuePath, String taskType) {
        validateSubmitParams(pageCode, vuePath, taskType);

        String taskId = UUID.randomUUID().toString().substring(0, 8);
        String normalizedAppKey = normalizeAppKey(appKey);
        String lockKey = KEY_PAGE_LOCK_PREFIX + normalizedAppKey + ":" + pageCode;
        String lockToken = taskId;
        // 锁 TTL 必须覆盖完整 Claude 执行窗口，否则任务仍在跑时锁会过期，导致同页并发写
        int effectiveLockTtl = Math.max(pageLockTtlSeconds, claudeTimeoutSeconds + 60);

        Long acquired = redisTemplate.execute(acquireLockScript,
                Collections.singletonList(lockKey), lockToken, effectiveLockTtl);
        if (acquired == null || acquired != 1L) {
            throw new ServiceException("页面 [" + pageCode + "] 正处于 AI 任务执行中，请稍后重试！");
        }

        recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "PENDING");

        String queueKey = normalizedAppKey + ":" + pageCode;
        getOrCreatePageQueue(queueKey).submit(() -> {
            String finalStatus = "FAILED";
            try {
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "RUNNING");
                executeClaudeTask(taskId, normalizedAppKey, pageCode, vuePath, taskType);
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "SUCCESS");
                finalStatus = "SUCCESS";
            } catch (Exception e) {
                log.error("Agent 任务失败: taskId={}, pageCode={}", taskId, pageCode, e);
                restoreBackup(taskId);
                recordTaskStatus(taskId, normalizedAppKey, pageCode, taskType, "FAILED");
                finalStatus = "FAILED";
            } finally {
                releasePageLock(lockKey, lockToken);
                sseManager.complete(taskId, finalStatus);
            }
        });

        return taskId;
    }

    /**
     * 查询任务状态
     */
    public Map<Object, Object> getTaskStatus(String taskId) {
        return redisTemplate.opsForHash().entries(KEY_TASK_STATUS_PREFIX + taskId);
    }

    /**
     * 定时清理 RUNNING 超过 30 分钟的僵尸任务，并尝试释放对应页面锁
     */
    @Scheduled(fixedDelay = 300000)
    public void cleanStaleTaskStatus() {
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").count(100).build())) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                Object status = redisTemplate.opsForHash().get(key, "status");
                if ("RUNNING".equals(String.valueOf(status))) {
                    Object updatedAt = redisTemplate.opsForHash().get(key, "updatedAt");
                    if (isStale(updatedAt, Duration.ofMinutes(30))) {
                        redisTemplate.opsForHash().put(key, "status", "TIMEOUT");
                        Object taskId = redisTemplate.opsForHash().get(key, "taskId");
                        Object appKey = redisTemplate.opsForHash().get(key, "appKey");
                        Object pageCode = redisTemplate.opsForHash().get(key, "pageCode");
                        if (taskId != null && appKey != null && pageCode != null) {
                            String lockKey = KEY_PAGE_LOCK_PREFIX + appKey + ":" + pageCode;
                            releasePageLock(lockKey, String.valueOf(taskId));
                            sseManager.discard(String.valueOf(taskId));
                        }
                        log.warn("标记超时任务并尝试释放锁: {}", key);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("清理僵尸任务状态失败", e);
        }
    }

    private void validateSubmitParams(String pageCode, String vuePath, String taskType) {
        if (StringUtils.isEmpty(pageCode)) {
            throw new ServiceException("pageCode 不能为空");
        }
        if (pageCode.contains("..") || pageCode.indexOf('/') >= 0 || pageCode.indexOf('\\') >= 0) {
            throw new ServiceException("pageCode 非法");
        }
        if (StringUtils.isEmpty(vuePath)) {
            throw new ServiceException("vuePath 不能为空");
        }
        if (vuePath.contains("..") || vuePath.contains("\0")
                || vuePath.indexOf(';') >= 0 || vuePath.indexOf('|') >= 0
                || vuePath.indexOf('&') >= 0 || vuePath.indexOf('`') >= 0
                || vuePath.indexOf('$') >= 0) {
            throw new ServiceException("vuePath 非法");
        }
        if (StringUtils.isEmpty(taskType) || !ALLOWED_TASK_TYPES.contains(taskType)) {
            throw new ServiceException("taskType 非法，允许: " + ALLOWED_TASK_TYPES);
        }
    }

    private ExecutorService getOrCreatePageQueue(String queueKey) {
        return pageQueues.computeIfAbsent(queueKey, k ->
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "agent-task-" + k);
                    t.setDaemon(true);
                    return t;
                }));
    }

    private void executeClaudeTask(String taskId, String appKey, String pageCode,
                                   String vuePath, String taskType) throws Exception {
        String prompt = buildPrompt(taskId, pageCode, vuePath, taskType);

        // ProcessBuilder 参数列表不经 shell，避免 prompt/路径命令注入
        List<String> command = List.of(
                "docker", "exec",
                "-w", workDir,
                containerName,
                "claude", "-p", prompt,
                // -p 模式下 stream-json 必须搭配 --verbose，否则 CLI 直接报错退出
                "--output-format", "stream-json", "--verbose",
                "--max-turns", "50",
                "--dangerously-skip-permissions"
        );

        log.info("执行 Claude Code CLI（流式）: taskId={}", taskId);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        Thread logThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String readable = parseStreamJsonToReadable(line);
                    if (readable != null) {
                        sseManager.pushLog(taskId, readable);
                    }
                }
            } catch (IOException e) {
                log.warn("读取 Claude 输出流异常: taskId={}", taskId, e);
            }
        }, "agent-claude-log-" + taskId);
        logThread.setDaemon(true);
        logThread.start();

        boolean finished = process.waitFor(claudeTimeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            process.waitFor(10, TimeUnit.SECONDS);
            logThread.join(5000);
            throw new RuntimeException("Claude Code 执行超时 (" + claudeTimeoutSeconds + "s)");
        }

        logThread.join(5000);

        int exitCode = process.exitValue();
        log.info("Claude Code 执行完成: taskId={}, exitCode={}", taskId, exitCode);

        if (exitCode != 0) {
            throw new RuntimeException("Claude Code 异常退出, exitCode=" + exitCode);
        }
    }

    /**
     * 将 stream-json 单行解析为可读日志文本，无关事件返回 null
     */
    private String parseStreamJsonToReadable(String jsonLine) {
        try {
            JSONObject obj = JSONObject.parseObject(jsonLine);
            String type = obj.getString("type");
            if (type == null) {
                return null;
            }
            return switch (type) {
                case "assistant" -> {
                    JSONObject message = obj.getJSONObject("message");
                    if (message == null) {
                        yield null;
                    }
                    JSONArray content = message.getJSONArray("content");
                    if (content != null && !content.isEmpty()) {
                        yield "[AI] " + content.getJSONObject(0).getString("text");
                    }
                    yield null;
                }
                case "tool_use" -> "[工具] 调用: " + obj.getString("name");
                case "tool_result" -> "[工具] 执行完成";
                case "error" -> "[错误] " + obj.getString("error");
                default -> null;
            };
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 任务失败时按 .bak.{taskId} 还原文件。
     * taskId 为 UUID 前 8 位（仅 [0-9a-f-]），拼接进 sh -c 安全。
     */
    private void restoreBackup(String taskId) {
        try {
            String findCmd = "find " + workDir + " -name '*.bak." + taskId
                    + "' -exec sh -c 'mv \"$1\" \"${1%.bak.*}\"' _ {} \\;";
            List<String> command = List.of("docker", "exec", containerName, "sh", "-c", findCmd);
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(60, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
                log.warn("还原备份超时: taskId={}", taskId);
                return;
            }
            if (process.exitValue() != 0) {
                log.warn("还原备份失败: taskId={}, exitCode={}", taskId, process.exitValue());
            }
        } catch (Exception e) {
            log.warn("还原备份异常: taskId={}", taskId, e);
        }
    }

    private void releasePageLock(String lockKey, String lockToken) {
        try {
            redisTemplate.execute(releaseLockScript,
                    Collections.singletonList(lockKey), lockToken);
        } catch (Exception e) {
            log.warn("释放页面锁失败: key={}", lockKey, e);
        }
    }

    private void recordTaskStatus(String taskId, String appKey, String pageCode,
                                  String taskType, String status) {
        String key = KEY_TASK_STATUS_PREFIX + taskId;
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", taskId);
        fields.put("appKey", appKey);
        fields.put("pageCode", pageCode);
        fields.put("taskType", taskType);
        fields.put("status", status);
        fields.put("updatedAt", Instant.now().toString());
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, Duration.ofHours(24));
    }

    private String buildPrompt(String taskId, String pageCode, String vuePath, String taskType) {
        if ("STATIC_TO_DYNAMIC".equals(taskType)) {
            return String.format("""
                    请对项目执行【静态转动态】任务。
                    目标 Vue 文件：%s
                    参考 skill：.agent/skills/vue-static-to-data-service/SKILL.md
                    要求：
                    1. 修改前先备份：cp {原文件} {原文件}.bak.%s
                    2. 扫描该 Vue 文件的静态 Mock 数据与后端结构
                    3. 生成 SysLcDataService 落库 SQL 并写入 dataServiceSql/%s.sql
                    4. SQL 执行前使用 START TRANSACTION，执行完毕后 COMMIT，失败则 ROLLBACK
                    5. 将 Vue 中的静态数据替换为 API 异步调用
                    """, vuePath, taskId, pageCode);
        }
        return String.format("""
                请对项目执行【一键编写】任务。
                页面编码：%s，目标路径：%s
                参考 skill：.agent/skills/vue-one-click-write/SKILL.md
                要求：
                1. 修改前先备份：cp {原文件} {原文件}.bak.%s
                2. 所有数据库写入操作包裹在事务中 (START TRANSACTION / COMMIT / ROLLBACK)
                """, pageCode, vuePath, taskId);
    }

    private boolean isStale(Object updatedAt, Duration threshold) {
        if (updatedAt == null) {
            return false;
        }
        try {
            Instant instant = Instant.parse(String.valueOf(updatedAt));
            return Duration.between(instant, Instant.now()).compareTo(threshold) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String normalizeAppKey(String appKey) {
        if (appKey == null || appKey.isEmpty() || "master".equals(appKey)) {
            return "main";
        }
        return appKey;
    }
}
