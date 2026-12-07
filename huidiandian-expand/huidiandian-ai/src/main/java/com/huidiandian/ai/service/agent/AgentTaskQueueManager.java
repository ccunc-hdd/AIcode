package com.huidiandian.ai.service.agent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.dto.AgentTaskSubmitRequest;
import com.huidiandian.ai.service.agent.helper.AgentDataServiceSqlResultHelper;
import com.huidiandian.ai.service.agent.helper.AgentPromptMetadataHelper;
import com.huidiandian.ai.service.agent.helper.AgentSnapshotHelper;
import com.huidiandian.ai.service.agent.helper.AgentSqlApplyHelper;
import com.huidiandian.ai.service.agent.helper.AgentWorkspaceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;

/**
 * Agent 任务调度、多轮对话与执行管理器。
 *
 * @author huidiandian
 */
@Service
public class AgentTaskQueueManager {

    private static final Logger log = LoggerFactory.getLogger(AgentTaskQueueManager.class);

    public static final String KEY_PAGE_LOCK_PREFIX = "lc:agent:lock:page:";
    public static final String KEY_TASK_STATUS_PREFIX = "lc:agent:task:status:";
    public static final String KEY_SESSION_INFO_PREFIX = "lc:agent:session:info:";
    public static final String KEY_TASK_QUESTION_PREFIX = "lc:agent:task:question:";
    public static final String KEY_TASK_ANSWER_PREFIX = "lc:agent:task:answer:";
    public static final String KEY_TASK_PROMPT_PREFIX = "lc:agent:task:prompt:";

    private static final int MAX_PROMPT_LENGTH = 20000;

    /**
     * docker/Windows 命令行长度有限，超长提示词（含注入的 vue_source）改走工作区文件。
     */
    static final int MAX_CLI_PROMPT_CHARS = AgentWorkspaceHelper.MAX_CLI_PROMPT_CHARS;

    static final String TASK_PROMPT_FILE = AgentWorkspaceHelper.TASK_PROMPT_RELATIVE;

    static final String METADATA_INJECTED_FILE = AgentWorkspaceHelper.METADATA_INJECTED_RELATIVE;
    private static final long CLI_PERMIT_POLL_SECONDS = 1L;
    private static final Pattern UUID_PATTERN = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final Pattern STAGE_PATTERN = Pattern.compile("\\[\\[STAGE:([2-5])/6]]");
    private static final String PAGE_LOCK_ACQUIRE = ""
            + "if redis.call('SET', KEYS[1], ARGV[1], 'NX', 'EX', tonumber(ARGV[2])) then "
            + "return 1 else return 0 end";
    private static final String PAGE_LOCK_RELEASE = ""
            + "if redis.call('GET', KEYS[1]) == ARGV[1] then "
            + "return redis.call('DEL', KEYS[1]) else return 0 end";
    private static final String PAGE_LOCK_RENEW = ""
            + "if redis.call('GET', KEYS[1]) == ARGV[1] then "
            + "return redis.call('EXPIRE', KEYS[1], tonumber(ARGV[2])) else return 0 end";

    private final DefaultRedisScript<Long> acquireLockScript =
            new DefaultRedisScript<>(PAGE_LOCK_ACQUIRE, Long.class);
    private final DefaultRedisScript<Long> releaseLockScript =
            new DefaultRedisScript<>(PAGE_LOCK_RELEASE, Long.class);
    private final DefaultRedisScript<Long> renewLockScript =
            new DefaultRedisScript<>(PAGE_LOCK_RENEW, Long.class);

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    @Qualifier("agentStringRedisTemplate")
    private RedisOperations<String, String> stringRedisTemplate;

    @Autowired
    private AgentTaskSseManager sseManager;

    @Autowired
    private AgentSnapshotHelper snapshotHelper;

    @Autowired
    private AgentWorkspaceHelper workspaceHelper;

    @Autowired
    private AgentSqlApplyHelper sqlApplyHelper;

    @Autowired
    private AgentPromptMetadataHelper promptMetadataHelper;

    @Autowired
    private AgentDataServiceSqlResultHelper dataServiceSqlResultHelper;

    @Autowired
    private LowcodeSqlHelper lowcodeSqlHelper;

    @Value("${agent.claude.image:claude-code-worker:latest}")
    private String claudeImage;

    @Value("${agent.claude.network:ai-agent-net}")
    private String dockerNetwork;

    @Value("${agent.claude.env-file:/opt/ai-agent/.env}")
    private String envFile;

    @Value("${agent.claude.session-volume:ai-agent-claude-sessions}")
    private String sessionVolume;

    @Value("${agent.claude.workdir:/workspace/base-ry}")
    private String workDir;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    @Value("${agent.page-lock.ttl-seconds:3900}")
    private int pageLockTtlSeconds;

    @Value("${agent.claude.timeout-seconds:3600}")
    private int claudeTimeoutSeconds;

    @Value("${agent.claude.max-turns:200}")
    private int maxTurns;

    /**
     * 在线一键编写：落库 SQL 校验失败后，回灌同一 session 让 Agent 修工作区 SQL 的最大次数。
     * 总落库尝试次数 = 1 + 本值。
     */
    @Value("${agent.claude.sql-apply-repair-max:2}")
    private int sqlApplyRepairMax;

    @Value("${agent.concurrency.waiting-alert-minutes:10}")
    private int waitingAlertMinutes;

    private final int maxCliTasks;
    private final ThreadPoolExecutor globalExecutor;
    private final Semaphore cliPermits;
    private final ConcurrentHashMap<String, Process> runningProcesses = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> taskLockKeys = new ConcurrentHashMap<>();
    /** taskId → 正阻塞在 CLI 槽位上的工作线程，取消时据此中断排队等待 */
    private final ConcurrentHashMap<String, Thread> permitWaiters = new ConcurrentHashMap<>();
    private final Set<String> holdingCliPermit = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, Integer> taskStages = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> stageTextTails = new ConcurrentHashMap<>();
    /** taskId → (toolUseId → 工具名)，用于 tool_result 日志回显工具类型 */
    private final ConcurrentHashMap<String, Map<String, String>> taskToolNames = new ConcurrentHashMap<>();
    /** taskId → Claude/API 基础设施错误摘要（余额不足、鉴权失败等，不可回灌修复） */
    private final ConcurrentHashMap<String, String> taskClaudeInfraErrors = new ConcurrentHashMap<>();
    private static final int MAX_TOOL_LOG_LENGTH = 500;
    private final AtomicLong rejectedTasks = new AtomicLong();
    private final AtomicLong completedTasks = new AtomicLong();
    private final AtomicLong failedTasks = new AtomicLong();
    private final AtomicLong totalQueueWaitMillis = new AtomicLong();
    private final AtomicLong totalExecutionMillis = new AtomicLong();
    private final AtomicInteger waitingForCliTasks = new AtomicInteger();

    public AgentTaskQueueManager(
            @Value("${agent.concurrency.max-cli-tasks:4}") int maxCliTasks,
            @Value("${agent.concurrency.max-running-tasks:8}") int maxRunningTasks,
            @Value("${agent.concurrency.queue-capacity:16}") int queueCapacity) {
        this.maxCliTasks = maxCliTasks;
        this.cliPermits = new Semaphore(maxCliTasks, true);
        this.globalExecutor = new ThreadPoolExecutor(
                maxRunningTasks,
                maxRunningTasks,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                new CustomizableThreadFactory("agent-worker-"),
                new ThreadPoolExecutor.AbortPolicy());
    }

    public Map<String, String> submitTask(AgentTaskSubmitRequest request) {
        validateSubmitParams(request);
        String taskId = UUID.randomUUID().toString();
        String sessionId = UUID.randomUUID().toString();
        String appKey = normalizeAppKey(request.getAppKey());
        Long pageId = request.getPageId();
        String lockKey = pageLockKey(appKey, request.getPageCode(), pageId);
        acquirePageLock(lockKey, taskId);
        taskLockKeys.put(taskId, lockKey);
        try {
            List<String> componentCodes = normalizeComponentCodes(request.getComponentCodes());
            AgentPromptMetadataHelper.Enrichment enrichment = promptMetadataHelper.enrich(
                    request.getSkillCode(), appKey, pageId, request.getPageCode(), request.getPrompt());
            AgentPromptMetadataHelper.validateVueSourceForStaticToDynamic(
                    request.getSkillCode(), enrichment.vueSource());
            saveSessionMeta(sessionId, appKey, pageId, request.getPageCode(), request.getSkillCode(),
                    componentCodes, enrichment.pageCategory());
            recordTaskStatus(taskId, sessionId, appKey, request.getPageCode(), request.getSkillCode(),
                    "PENDING", null, null);
            recordPromptAudit(taskId, sessionId, request, enrichment.prompt());

            int queuePosition = waitingForCliTasks.get() + globalExecutor.getQueue().size() + 1;
            updateTaskFields(taskId, Map.of(
                    "queuedAt", Instant.now().toString(),
                    "queuePosition", String.valueOf(queuePosition)));
            sseManager.pushProgress(taskId, 1, 6, "任务已排队", 5,
                    "当前排队位置约为 " + queuePosition);

            TaskContext context = new TaskContext(taskId, sessionId, appKey, pageId, request.getPageCode(),
                    request.getSkillCode(), enrichment.basePrompt(), enrichment.metadataBlock(),
                    componentCodes, lockKey, false, System.nanoTime(), enrichment.pageCategory(),
                    enrichment.vueSource());
            submitLifecycle(context);
            return Map.of("taskId", taskId, "sessionId", sessionId);
        } catch (RuntimeException e) {
            releasePageLock(lockKey, taskId);
            throw e;
        }
    }

    public String submitFollowup(String sessionId, String message) {
        validateUuid(sessionId, "sessionId");
        if (StringUtils.isEmpty(message) || message.length() > MAX_PROMPT_LENGTH) {
            throw new ServiceException("追问指令不能为空且不能超过 " + MAX_PROMPT_LENGTH + " 字符");
        }
        Map<Object, Object> sessionMeta =
                redisTemplate.opsForHash().entries(KEY_SESSION_INFO_PREFIX + sessionId);
        ensureFirstTurnDone(sessionMeta);

        String appKey = String.valueOf(sessionMeta.get("appKey"));
        Long pageId = parseSessionPageId(sessionMeta.get("pageId"));
        String pageCode = String.valueOf(sessionMeta.get("pageCode"));
        String skillCode = String.valueOf(sessionMeta.get("skillCode"));
        String pageCategory = sessionMeta.get("pageCategory") == null
                ? null : String.valueOf(sessionMeta.get("pageCategory"));
        List<String> componentCodes = JSON.parseArray(
                String.valueOf(sessionMeta.getOrDefault("componentCodes", "[]")), String.class);
        String taskId = UUID.randomUUID().toString();
        String lockKey = pageLockKey(appKey, pageCode, pageId);
        acquirePageLock(lockKey, taskId);
        taskLockKeys.put(taskId, lockKey);
        try {
            AgentPromptMetadataHelper.Enrichment enrichment = promptMetadataHelper.enrich(
                    skillCode, appKey, pageId, pageCode, message);
            AgentPromptMetadataHelper.validateVueSourceForStaticToDynamic(skillCode, enrichment.vueSource());
            String folder = enrichment.pageCategory() != null ? enrichment.pageCategory() : pageCategory;
            recordTaskStatus(taskId, sessionId, appKey, pageCode, skillCode, "PENDING", null, null);
            updateTaskFields(taskId, Map.of("queuedAt", Instant.now().toString()));
            sseManager.pushLog(taskId, "[用户追问] " + maskSensitive(message));
            TaskContext context = new TaskContext(taskId, sessionId, appKey, pageId, pageCode,
                    skillCode, enrichment.basePrompt(), enrichment.metadataBlock(), componentCodes,
                    lockKey, true, System.nanoTime(), folder, enrichment.vueSource());
            submitLifecycle(context);
            return taskId;
        } catch (RuntimeException e) {
            releasePageLock(lockKey, taskId);
            throw e;
        }
    }

    public Map<Object, Object> getTaskStatus(String taskId) {
        validateUuid(taskId, "taskId");
        reconcileOrphanTaskIfNeeded(taskId);
        return redisTemplate.opsForHash().entries(KEY_TASK_STATUS_PREFIX + taskId);
    }

    public void cancelTask(String taskId) {
        validateUuid(taskId, "taskId");
        String key = KEY_TASK_STATUS_PREFIX + taskId;
        if (Boolean.FALSE.equals(redisTemplate.hasKey(key))) {
            throw new ServiceException("任务不存在或已过期");
        }
        updateTaskFields(taskId, Map.of(
                "cancelRequested", "true",
                "updatedAt", Instant.now().toString()));
        sseManager.pushLog(taskId, "[系统] 已收到取消请求，正在终止任务...");
        Thread waiter = permitWaiters.get(taskId);
        if (waiter != null) {
            // 仍在排队等待 CLI 槽位：中断阻塞的 acquire，让生命周期立即走 finally 释放页面锁
            waiter.interrupt();
        }
        Process process = runningProcesses.get(taskId);
        if (process != null) {
            killTaskContainer(taskId, process);
        }
        if (!isTaskOwnedLocally(taskId)) {
            reconcileOrphanTaskIfNeeded(taskId);
        }
    }

    public String registerQuestion(String taskId, String question, String type,
                                   List<Object> options, int timeoutSeconds) {
        validateUuid(taskId, "taskId");
        // 集群部署下发起提问的容器可能由其它实例拉起，因此以 Redis 任务状态为准：
        // RUNNING 只会由真正持有 CLI 槽位的实例写入，本地 holdingCliPermit 仅用于槽位记账。
        Object status = redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, "status");
        if (!"RUNNING".equals(String.valueOf(status))) {
            throw new ServiceException("任务不在可交互的运行状态");
        }
        String questionId = UUID.randomUUID().toString();
        String questionKey = questionKey(taskId, questionId);
        redisTemplate.opsForHash().putAll(questionKey, Map.of(
                "taskId", taskId,
                "questionId", questionId,
                "createdAt", Instant.now().toString()));
        // 题面 TTL 必须覆盖 ask_user 轮询窗口，并留出时钟偏差余量
        redisTemplate.expire(questionKey, Duration.ofSeconds(Math.max(timeoutSeconds, 1) + 120L));
        String pendingQuestion = JSON.toJSONString(Map.of(
                "questionId", questionId,
                "question", question == null ? "" : question,
                "type", type == null ? "select" : type,
                "options", options == null ? List.of() : options,
                "timeoutSeconds", timeoutSeconds));
        updateTaskFields(taskId, Map.of(
                "status", "WAITING_USER_INPUT",
                "waitingSince", Instant.now().toString(),
                "updatedAt", Instant.now().toString(),
                "currentQuestionId", questionId,
                "pendingQuestion", pendingQuestion));
        sseManager.pushQuestion(taskId, questionId, question, type, options, timeoutSeconds);
        return questionId;
    }

    public void submitAnswer(String taskId, String questionId, Object answer) {
        validateUuid(taskId, "taskId");
        validateUuid(questionId, "questionId");
        if (!isPendingQuestion(taskId, questionId)) {
            throw new ServiceException("待答问题不存在或已过期，请等待 AI 重新提问");
        }
        Boolean accepted = redisTemplate.opsForValue().setIfAbsent(
                answerKey(taskId, questionId), answer, 10, TimeUnit.MINUTES);
        if (!Boolean.TRUE.equals(accepted)) {
            throw new ServiceException("该问题已提交答复，请勿重复操作");
        }
    }

    public Object consumeAnswer(String taskId, String questionId) {
        validateUuid(taskId, "taskId");
        validateUuid(questionId, "questionId");
        Object answer = redisTemplate.opsForValue().getAndDelete(answerKey(taskId, questionId));
        if (answer != null) {
            clearPendingQuestion(taskId, questionId, "RUNNING");
        }
        return answer;
    }

    /**
     * ask_user 等待超时：清题面并通知前端，避免用户继续答复已失效问题。
     */
    public void expireQuestion(String taskId, String questionId) {
        validateUuid(taskId, "taskId");
        validateUuid(questionId, "questionId");
        if (Boolean.TRUE.equals(redisTemplate.hasKey(answerKey(taskId, questionId)))) {
            return;
        }
        if (!questionId.equals(String.valueOf(currentQuestionId(taskId)))) {
            return;
        }
        clearPendingQuestion(taskId, questionId, "RUNNING");
    }

    public Map<String, Object> getMetrics() {
        long completed = completedTasks.get();
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("activeLifecycleThreads", globalExecutor.getActiveCount());
        metrics.put("queuedLifecycleTasks", globalExecutor.getQueue().size());
        metrics.put("liveCliTasks", maxCliTasks - cliPermits.availablePermits());
        metrics.put("waitingForCliTasks", waitingForCliTasks.get());
        metrics.put("maxCliTasks", maxCliTasks);
        metrics.put("rejectedTasks", rejectedTasks.get());
        metrics.put("completedTasks", completed);
        metrics.put("failedTasks", failedTasks.get());
        metrics.put("averageQueueWaitMillis", completed == 0 ? 0 : totalQueueWaitMillis.get() / completed);
        metrics.put("averageExecutionMillis", completed == 0 ? 0 : totalExecutionMillis.get() / completed);
        return metrics;
    }

    private void submitLifecycle(TaskContext context) {
        try {
            globalExecutor.submit(() -> executeTaskLifecycle(context));
        } catch (RejectedExecutionException e) {
            rejectedTasks.incrementAndGet();
            releasePageLock(context.lockKey(), context.taskId());
            recordTaskStatus(context.taskId(), context.sessionId(), context.appKey(), context.pageCode(),
                    context.skillCode(), "FAILED", "系统繁忙，队列已满", null);
            throw new ServiceException("当前 AI 任务过多，请稍后重试！");
        }
    }

    private void executeTaskLifecycle(TaskContext context) {
        String taskId = context.taskId();
        String finalStatus = "FAILED";
        String errorMessage = null;
        boolean snapshotTaken = false;
        boolean interrupted = false;
        long executionStarted = 0L;
        try {
            waitingForCliTasks.incrementAndGet();
            permitWaiters.put(taskId, Thread.currentThread());
            boolean permitAcquired = false;
            try {
                // cancelTask 可能早于工作线程启动，此时没有 waiter 可中断；
                // 登记后立即复查，并用有界等待周期检查取消，避免永久阻塞与忙等。
                while (!isTaskFlagSet(taskId, "cancelRequested")) {
                    if (cliPermits.tryAcquire(CLI_PERMIT_POLL_SECONDS, TimeUnit.SECONDS)) {
                        permitAcquired = true;
                        break;
                    }
                }
            } finally {
                permitWaiters.remove(taskId, Thread.currentThread());
                waitingForCliTasks.decrementAndGet();
            }
            if (!permitAcquired) {
                finalStatus = "CANCELLED";
                errorMessage = "任务在排队阶段已被取消";
                return;
            }
            holdingCliPermit.add(taskId);
            totalQueueWaitMillis.addAndGet(TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - context.submittedNanos()));
            if (isTaskFlagSet(taskId, "cancelRequested")) {
                finalStatus = "CANCELLED";
                recordTaskStatus(taskId, context.sessionId(), context.appKey(), context.pageCode(),
                        context.skillCode(), finalStatus, "任务在排队阶段已被取消", null);
                return;
            }

            executionStarted = System.nanoTime();
            recordTaskStatus(taskId, context.sessionId(), context.appKey(), context.pageCode(),
                    context.skillCode(), "RUNNING", null, null);
            workspaceHelper.prepare(taskId, context.skillCode(), context.pageCategory(), context.pageCode(),
                    context.vueSource());
            workspaceHelper.writeTaskPromptFiles(taskId, context.prompt(), context.metadataBlock());
            boolean dataServiceSqlSkill = AgentPromptMetadataHelper.isDataServiceSqlWriteSkill(context.skillCode());
            if (!dataServiceSqlSkill) {
                sseManager.pushProgress(taskId, 1, 6, "变更前快照", 10,
                        "正在快照页面源码与关联数据服务...");
                snapshotHelper.capture(context.appKey(), context.pageId(), context.pageCode(),
                        context.componentCodes(), taskId);
                snapshotTaken = true;
            } else {
                sseManager.pushProgress(taskId, 1, 4, "准备任务", 10,
                        "正在准备数据服务 SQL 编写工作区...");
            }

            sseManager.pushProgress(taskId, dataServiceSqlSkill ? 2 : 2, dataServiceSqlSkill ? 4 : 6,
                    "CLI 执行中", 20,
                    dataServiceSqlSkill ? "正在启动 Claude Code 编写 SQL..." : "正在启动 Claude Code 编写页面...");
            sseManager.pushLog(taskId, dataServiceSqlSkill
                    ? "[系统] 工作区就绪，开始执行 Claude Code（数据服务 SQL）"
                    : "[系统] 快照完成，开始执行 Claude Code");
            if (dataServiceSqlSkill) {
                executeDataServiceSqlWithRepair(context);
                sseManager.pushProgress(taskId, 4, 4, "提取 SQL 产物", 90,
                        "正在读取并校验 Agent 生成的 SQL...");
                String customSql = extractAndStoreDataServiceSqlResult(context);
                sseManager.pushLog(taskId, "[系统] SQL 编写完成，长度 " + customSql.length() + " 字符");
            } else if (AgentPromptMetadataHelper.isOnlinePageSkill(context.skillCode())) {
                executeClaudeWithAiRepair(context);
                sseManager.pushProgress(taskId, 5, 6, "落库与验证", 88,
                        "正在统一执行工作区 dataServiceSql 落库脚本...");
                AgentSqlApplyHelper.SqlApplyResult applyResult = applyOnlineSqlWithAiRepair(context);
                sseManager.pushLog(taskId, applyResult.toUserLogMessage());
            } else {
                executeClaudeProcess(context);
            }
            sseManager.pushProgress(taskId, 6, 6, "缓存清理与收尾", 95,
                    "正在清理数据服务缓存...");
            if (!dataServiceSqlSkill) {
                snapshotHelper.evictPageDataServiceCache(context.appKey(), context.pageId());
            }
            recordTaskStatus(taskId, context.sessionId(), context.appKey(), context.pageCode(),
                    context.skillCode(), "SUCCESS", null, 0);
            sseManager.pushProgress(taskId, dataServiceSqlSkill ? 4 : 6, dataServiceSqlSkill ? 4 : 6,
                    "任务已完成", 100,
                    dataServiceSqlSkill
                            ? "SQL 编写完成，请在对话框中确认应用"
                            : (context.followup() ? "微调修改已生效！" : "页面生成与落库完成！"));
            finalStatus = "SUCCESS";
        } catch (InterruptedException e) {
            // 中断只来自取消：先完成补偿与释放，最后再恢复中断标志
            interrupted = true;
            errorMessage = "任务已被取消";
        } catch (Exception e) {
            errorMessage = e.getMessage() == null ? "未知异常" : e.getMessage();
            log.error("AI 任务执行失败: taskId={}, sessionId={}, pageCode={}",
                    taskId, context.sessionId(), context.pageCode(), e);
        } finally {
            Process process = runningProcesses.get(taskId);
            if (!"SUCCESS".equals(finalStatus) && process != null && process.isAlive()) {
                // 补偿回写前必须确保容器已停止，否则回滚会被容器的后续写入覆盖
                killTaskContainer(taskId, process);
            }
            if (!"SUCCESS".equals(finalStatus) && snapshotTaken) {
                snapshotHelper.restore(context.appKey(), context.pageId(), context.pageCode(),
                        context.componentCodes(), taskId);
            }
            if (!"SUCCESS".equals(finalStatus)) {
                finalStatus = resolveFailureStatus(taskId);
                failedTasks.incrementAndGet();
                recordTaskStatus(taskId, context.sessionId(), context.appKey(), context.pageCode(),
                        context.skillCode(), finalStatus, errorMessage, null);
            }
            if (executionStarted != 0L) {
                totalExecutionMillis.addAndGet(
                        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - executionStarted));
            }
            completedTasks.incrementAndGet();
            runningProcesses.remove(taskId);
            taskStages.remove(taskId);
            stageTextTails.remove(taskId);
            taskToolNames.remove(taskId);
            taskClaudeInfraErrors.remove(taskId);
            releaseExecutionSlot(taskId);
            cleanupWorkspace(taskId);
            releasePageLock(context.lockKey(), taskId);
            sseManager.complete(taskId, finalStatus, errorMessage);
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private String resolveFailureStatus(String taskId) {
        if (isTaskFlagSet(taskId, "cancelRequested")) {
            return "CANCELLED";
        }
        if (isTaskFlagSet(taskId, "timeoutRequested")) {
            return "TIMEOUT";
        }
        return "FAILED";
    }

    /**
     * 在线页面 skill：Claude 异常退出时回灌同一 session 让 AI 继续修，再往下走落库。
     * 取消/超时不重试。
     */
    void executeClaudeWithAiRepair(TaskContext context) throws Exception {
        int maxRepair = Math.max(0, sqlApplyRepairMax);
        Exception lastFailure = null;
        for (int attempt = 0; attempt <= maxRepair; attempt++) {
            try {
                TaskContext runCtx = attempt == 0 ? context
                        : new TaskContext(
                        context.taskId(), context.sessionId(), context.appKey(), context.pageId(),
                        context.pageCode(), context.skillCode(),
                        buildClaudeExitRepairPrompt(context.pageCode(),
                                lastFailure == null ? null : lastFailure.getMessage(),
                                attempt, maxRepair),
                        null,
                        context.componentCodes(), context.lockKey(), true,
                        context.submittedNanos(), context.pageCategory(), context.vueSource());
                if (attempt > 0) {
                    workspaceHelper.writeTaskPrompt(context.taskId(), runCtx.prompt());
                    sseManager.pushLog(context.taskId(),
                            "[系统] Claude 异常退出，正在回灌 AI 继续修复（第 " + attempt
                                    + "/" + maxRepair + " 次）…");
                    sseManager.pushProgress(context.taskId(), 2, 6, "AI 继续修复", 40,
                            "上一轮异常退出，正在让 AI 继续完成任务…");
                }
                executeClaudeProcess(runCtx);
                return;
            } catch (InterruptedException e) {
                throw e;
            } catch (TimeoutException e) {
                throw e;
            } catch (Exception e) {
                lastFailure = e;
                if (isTaskFlagSet(context.taskId(), "cancelRequested")
                        || isTaskFlagSet(context.taskId(), "timeoutRequested")
                        || attempt >= maxRepair
                        || !isRepairableClaudeFailure(e)) {
                    throw e;
                }
            }
        }
        throw lastFailure != null ? lastFailure
                : new ServiceException("Claude 执行失败且无法重试");
    }

    /**
     * 在线 skill：落库/校验失败时，把错误写回工作区提示词并以 --resume 让 Agent 改 SQL/Vue，再重试落库。
     * 不重拷工作区、不重做快照，避免冲掉 Agent 已生成的文件。
     */
    AgentSqlApplyHelper.SqlApplyResult applyOnlineSqlWithAiRepair(TaskContext context) throws Exception {
        int maxRepair = Math.max(0, sqlApplyRepairMax);
        ServiceException lastFailure = null;
        for (int attempt = 0; attempt <= maxRepair; attempt++) {
            try {
                return sqlApplyHelper.applyRequired(
                        context.appKey(), context.pageCode(), context.taskId(),
                        context.skillCode(), context.pageId());
            } catch (ServiceException e) {
                lastFailure = e;
                if (!isRepairableApplyFailure(e) || attempt >= maxRepair) {
                    throw e;
                }
                String repairPrompt = buildApplyRepairPrompt(
                        context.pageCode(), e.getMessage(), attempt + 1, maxRepair);
                sseManager.pushLog(context.taskId(),
                        "[系统] 落库校验失败，正在回灌 AI 修复（第 " + (attempt + 1)
                                + "/" + maxRepair + " 次）…");
                sseManager.pushLog(context.taskId(), "[系统] " + truncateForLog(e.getMessage(), 800));
                sseManager.pushProgress(context.taskId(), 5, 6, "AI 修复产物", 90,
                        "校验失败，正在让 AI 修改 Vue/dataServiceSql 后重试落库…");
                workspaceHelper.writeTaskPrompt(context.taskId(), repairPrompt);
                TaskContext repairContext = new TaskContext(
                        context.taskId(), context.sessionId(), context.appKey(), context.pageId(),
                        context.pageCode(), context.skillCode(), repairPrompt, null,
                        context.componentCodes(), context.lockKey(), true, context.submittedNanos(),
                        context.pageCategory(), context.vueSource());
                executeClaudeProcess(repairContext);
            }
        }
        throw lastFailure != null ? lastFailure
                : new ServiceException("数据服务 SQL 落库失败且无法重试");
    }

    /**
     * 数据服务 SQL 编写：Claude 异常时回灌修复。
     */
    void executeDataServiceSqlWithRepair(TaskContext context) throws Exception {
        int maxRepair = Math.max(0, sqlApplyRepairMax);
        Exception lastFailure = null;
        for (int attempt = 0; attempt <= maxRepair; attempt++) {
            try {
                TaskContext runCtx = attempt == 0 ? context
                        : new TaskContext(
                        context.taskId(), context.sessionId(), context.appKey(), context.pageId(),
                        context.pageCode(), context.skillCode(),
                        buildDataServiceSqlClaudeRepairPrompt(context.pageCode(),
                                lastFailure == null ? null : lastFailure.getMessage(),
                                attempt, maxRepair),
                        null,
                        context.componentCodes(), context.lockKey(), true,
                        context.submittedNanos(), context.pageCategory(), context.vueSource());
                if (attempt > 0) {
                    workspaceHelper.writeTaskPrompt(context.taskId(), runCtx.prompt());
                    sseManager.pushLog(context.taskId(),
                            "[系统] Claude 异常退出，正在回灌 AI 继续修复 SQL（第 " + attempt
                                    + "/" + maxRepair + " 次）…");
                }
                executeClaudeProcess(runCtx);
                return;
            } catch (InterruptedException e) {
                throw e;
            } catch (TimeoutException e) {
                throw e;
            } catch (Exception e) {
                lastFailure = e;
                if (isTaskFlagSet(context.taskId(), "cancelRequested")
                        || isTaskFlagSet(context.taskId(), "timeoutRequested")
                        || attempt >= maxRepair
                        || !isRepairableClaudeFailure(e)) {
                    throw e;
                }
            }
        }
        throw lastFailure != null ? lastFailure
                : new ServiceException("Claude 执行失败且无法重试");
    }

    /**
     * 读取工作区 SQL 产物、校验并写入任务状态，供前端拉取。
     */
    String extractAndStoreDataServiceSqlResult(TaskContext context) {
        int maxRepair = Math.max(0, sqlApplyRepairMax);
        ServiceException lastFailure = null;
        for (int attempt = 0; attempt <= maxRepair; attempt++) {
            try {
                String customSql = dataServiceSqlResultHelper.readCustomSql(
                        workspaceHelper.resolveTaskWorkspace(context.taskId()), context.pageCode());
                String check = validateDataServiceSqlInAppContext(context.appKey(), customSql);
                if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(check)) {
                    throw new ServiceException("SQL 校验失败: " + check);
                }
                updateTaskFields(context.taskId(), Map.of(
                        "resultSql", customSql,
                        "resultSqlLength", String.valueOf(customSql.length())));
                return customSql;
            } catch (ServiceException e) {
                lastFailure = e;
                if (attempt >= maxRepair || !isRepairableApplyFailure(e)) {
                    throw e;
                }
                String repairPrompt = buildDataServiceSqlApplyRepairPrompt(
                        context.pageCode(), e.getMessage(), attempt + 1, maxRepair);
                sseManager.pushLog(context.taskId(),
                        "[系统] SQL 校验失败，正在回灌 AI 修复（第 " + (attempt + 1)
                                + "/" + maxRepair + " 次）…");
                workspaceHelper.writeTaskPrompt(context.taskId(), repairPrompt);
                try {
                    executeClaudeProcess(new TaskContext(
                            context.taskId(), context.sessionId(), context.appKey(), context.pageId(),
                            context.pageCode(), context.skillCode(), repairPrompt, null,
                            context.componentCodes(), context.lockKey(), true,
                            context.submittedNanos(), context.pageCategory(), context.vueSource()));
                } catch (Exception ex) {
                    throw new ServiceException("SQL 修复执行失败: " + ex.getMessage());
                }
            }
        }
        throw lastFailure != null ? lastFailure
                : new ServiceException("未能读取有效的 SQL 产物");
    }

    /**
     * 数据服务 SQL 校验须在子应用库执行（sys_lc_model_table / EXPLAIN 与 Agent 工作区同库）。
     * 未切换数据源时会误查主库 base-ry，导致合法表名被判定为「未注册」并触发无效回灌。
     */
    String validateDataServiceSqlInAppContext(String appKey, String customSql) {
        if (StringUtils.isEmpty(appKey)) {
            return lowcodeSqlHelper.validateSql(customSql);
        }
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        DynamicDataSourceContextHolder.push(dsKey);
        try {
            return lowcodeSqlHelper.validateSql(customSql);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 供前端在任务成功后拉取 custom_sql 结果。
     */
    public Map<String, Object> getDataServiceSqlResult(String taskId) {
        validateUuid(taskId, "taskId");
        Map<Object, Object> status = getTaskStatus(taskId);
        if (status == null || status.isEmpty()) {
            throw new ServiceException("任务不存在或已过期");
        }
        String taskStatus = String.valueOf(status.get("status"));
        if (!"SUCCESS".equals(taskStatus)) {
            throw new ServiceException("任务未成功完成，当前状态: " + taskStatus);
        }
        Object sql = status.get("resultSql");
        if (sql == null || StringUtils.isEmpty(String.valueOf(sql))) {
            throw new ServiceException("任务成功但未找到 SQL 结果，请查看日志");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("customSql", String.valueOf(sql));
        result.put("serviceCode", status.get("pageCode"));
        return result;
    }

    static String buildDataServiceSqlClaudeRepairPrompt(String serviceCode, String errorMessage,
                                                        int attempt, int maxRepair) {
        StringBuilder sb = new StringBuilder();
        sb.append("【Claude 异常退出 — 继续完成数据服务 SQL 编写】\n");
        sb.append("service_code=").append(serviceCode).append('\n');
        sb.append("第 ").append(attempt).append('/').append(maxRepair).append(" 次修复。\n");
        if (StringUtils.isNotEmpty(errorMessage)) {
            sb.append("错误：").append(errorMessage).append('\n');
        }
        sb.append("请 Read `.agent/skills/data-service-sql-write/SKILL.md` 与 task-prompt，")
                .append("将 custom_sql 写入 dataServiceSql/").append(serviceCode).append(".sql 后结束。\n");
        return sb.toString();
    }

    static String buildDataServiceSqlApplyRepairPrompt(String serviceCode, String errorMessage,
                                                       int attempt, int maxRepair) {
        StringBuilder sb = new StringBuilder();
        sb.append("【SQL 校验/干跑失败 — 请最小修改 custom_sql】\n");
        sb.append("service_code=").append(serviceCode).append('\n');
        sb.append("第 ").append(attempt).append('/').append(maxRepair).append(" 次修复。\n");
        sb.append("错误：").append(errorMessage).append('\n');
        if (errorMessage != null && errorMessage.contains("物理表校验失败")) {
            sb.append("【提示】物理表名须与 metadata-injected.md 白名单一致；")
                    .append("禁止查询 base-ry 主库 sys_lc_model_table，目标库见 metadata 中 target_db。\n");
        }
        sb.append("只修改 dataServiceSql/").append(serviceCode)
                .append(".sql；禁止写 Vue、禁止落库 sys_lc_data_service。\n");
        return sb.toString();
    }

    static boolean isRepairableClaudeFailure(Exception e) {
        if (e == null) {
            return false;
        }
        if (e instanceof InterruptedException || e instanceof TimeoutException) {
            return false;
        }
        String msg = e.getMessage();
        if (StringUtils.isEmpty(msg)) {
            return true;
        }
        return !isNonRepairableInfraFailure(msg);
    }

    /**
     * Claude / 模型 API 基础设施类错误：回灌无法修复，应立即失败并提示用户处理配置或余额。
     */
    static boolean isNonRepairableInfraFailure(String msg) {
        if (StringUtils.isEmpty(msg)) {
            return false;
        }
        String lower = msg.toLowerCase();
        if (msg.contains("任务已被取消")) {
            return true;
        }
        if (lower.contains("insufficient balance")
                || msg.contains("402")
                || lower.contains("余额不足")
                || lower.contains("out of credits")
                || lower.contains("payment required")) {
            return true;
        }
        if (lower.contains("invalid api key")
                || lower.contains("incorrect api key")
                || lower.contains("authentication")
                || msg.contains("401")
                || msg.contains("403")) {
            return true;
        }
        if (lower.contains("cannot connect to the docker")
                || lower.contains("docker daemon")
                || lower.contains("permission denied")) {
            return true;
        }
        return lower.contains("api error")
                && (msg.contains("402") || msg.contains("401") || msg.contains("403") || msg.contains("429"));
    }

    static String buildClaudeExitFailureMessage(int exitCode, String infraDetail) {
        if (StringUtils.isNotEmpty(infraDetail)) {
            String lower = infraDetail.toLowerCase();
            if (lower.contains("insufficient balance") || infraDetail.contains("402")
                    || lower.contains("余额不足")) {
                return "模型 API 余额不足（请充值 DeepSeek 账户或联系管理员更换 API Key）";
            }
            if (lower.contains("invalid api key") || lower.contains("incorrect api key")
                    || infraDetail.contains("401")) {
                return "模型 API 认证失败，请检查 ai.deepseek.apiKey 配置";
            }
            if (infraDetail.contains("429") || lower.contains("rate limit")) {
                return "模型 API 请求频率超限，请稍后重试";
            }
        }
        String msg = "Claude Code 异常退出 (exitCode=" + exitCode + ")";
        if (StringUtils.isNotEmpty(infraDetail)) {
            msg += ": " + truncateForLog(infraDetail, 300);
        }
        return msg;
    }

    private void recordClaudeInfraError(String taskId, String detail) {
        if (StringUtils.isEmpty(taskId) || StringUtils.isEmpty(detail)) {
            return;
        }
        if (!detail.contains("API Error") && !isNonRepairableInfraFailure(detail)) {
            return;
        }
        taskClaudeInfraErrors.put(taskId, truncateForLog(detail, 500));
    }

    /** @deprecated 兼容旧测试名，等同 {@link #isRepairableApplyFailure} */
    static boolean isRepairableSqlApplyFailure(ServiceException e) {
        return isRepairableApplyFailure(e);
    }

    static boolean isRepairableApplyFailure(ServiceException e) {
        if (e == null || StringUtils.isEmpty(e.getMessage())) {
            return false;
        }
        String msg = e.getMessage();
        // 取消/超时类不回灌
        if (msg.contains("任务已被取消") || msg.contains("执行超时")) {
            return false;
        }
        // 平台能定位到工作区产物或 SQL 的问题，一律交 AI 修
        return msg.contains("数据服务 SQL 校验失败")
                || msg.contains("Vue 引用了未落库的数据服务编码")
                || msg.contains("无法解析数据服务落库语句中的 custom_sql")
                || msg.contains("custom_sql 为空")
                || msg.contains("缺少 custom_sql")
                || msg.contains("工作区未生成")
                || msg.contains("Vue 源码不完整")
                || msg.contains("读取 Vue 源码失败")
                || msg.contains("落库 SQL 无可执行语句")
                || msg.contains("执行落库 SQL 失败")
                || msg.contains("分类树关联语法错误")
                || msg.contains("物理列校验失败")
                || msg.contains("物理表校验失败")
                || msg.contains("Unknown column")
                || msg.contains("SQL 语法错误")
                || msg.contains("安全拦截");
    }

    static String buildClaudeExitRepairPrompt(String pageCode, String errorMessage,
                                              int repairRound, int maxRepair) {
        String code = StringUtils.isEmpty(pageCode) ? "<page_code>" : pageCode;
        String err = StringUtils.isEmpty(errorMessage) ? "(无详细错误)" : errorMessage;
        return ""
                + "【上一轮 Claude 异常退出 — 请继续完成任务（第 " + repairRound + "/" + maxRepair + " 次）】\n"
                + "\n"
                + "上一轮 CLI 未正常结束，错误摘要：\n"
                + "```\n"
                + err + "\n"
                + "```\n"
                + "\n"
                + "【必须遵守】\n"
                + "1. 先检查工作区已有产物（`huidiandian-ui/.../" + code + ".vue`、`dataServiceSql/" + code + ".sql`），从断点继续，禁止整页推倒重来。\n"
                + "2. 补齐未完成的 Vue / dataServiceSql；有 custom_sql 须做 G4 干跑（EXPLAIN / LIMIT 0）。\n"
                + "3. JOIN sys_category_tree 时 ON 必须带 `category_type = '表名_字段名'`。\n"
                + "4. 禁止自行执行落库 INSERT/UPDATE；平台会在本轮结束后统一落库。\n"
                + "5. 本轮允许针对报错涉及的表/字段补查 sys_lc_model_column，禁止全库探查。\n"
                + "6. 修完即可结束本轮。\n";
    }

    static String buildApplyRepairPrompt(String pageCode, String errorMessage,
                                         int repairRound, int maxRepair) {
        String code = StringUtils.isEmpty(pageCode) ? "<page_code>" : pageCode;
        String err = StringUtils.isEmpty(errorMessage) ? "(无详细错误)" : errorMessage;
        return ""
                + "【平台落库失败 — 请修复后继续（第 " + repairRound + "/" + maxRepair + " 次）】\n"
                + "\n"
                + "平台在校验/落库工作区产物时失败，错误如下：\n"
                + "```\n"
                + err + "\n"
                + "```\n"
                + "\n"
                + "【必须遵守】\n"
                + "1. 根据错误修改工作区 `dataServiceSql/" + code + ".sql` 和/或对应 `.vue`；只做最小必要改动。\n"
                + "2. 若涉及 `sys_category_tree`：每个 JOIN 的 ON 必须同时约束联接键与 `category_type`。\n"
                + "   正确示例：`LEFT JOIN sys_category_tree cat ON cat.id = t.urgency AND cat.category_type = 'lc_表名_字段名'`\n"
                + "3. 若报缺 Vue / SQL 文件：补齐落盘后再结束本轮。\n"
                + "4. 修好后对每条 custom_sql 再做 G4 干跑（EXPLAIN / LIMIT 0）；禁止自行执行落库 INSERT/UPDATE。\n"
                + "5. 本轮允许针对报错涉及的表/字段补查 sys_lc_model_column 或 information_schema.columns，禁止 SHOW DATABASES / 全库探查。\n"
                + "6. 修完即可结束本轮，平台会再次校验并落库。\n";
    }

    /** @deprecated 兼容旧测试，等同 {@link #buildApplyRepairPrompt} */
    static String buildSqlApplyRepairPrompt(String pageCode, String errorMessage,
                                            int repairRound, int maxRepair) {
        return buildApplyRepairPrompt(pageCode, errorMessage, repairRound, maxRepair);
    }

    static String truncateForLog(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        if (maxLen <= 0 || text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen) + "…(截断)";
    }

    void executeClaudeProcess(TaskContext context) throws Exception {
        List<String> command = buildClaudeCommand(context);
        log.info("执行 Claude CLI [followup={}]: taskId={}, sessionId={}",
                context.followup(), context.taskId(), context.sessionId());
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();
        runningProcesses.put(context.taskId(), process);

        Thread logThread = new Thread(() -> readProcessOutput(context.taskId(), process),
                "agent-claude-log-" + context.taskId());
        logThread.setDaemon(true);
        logThread.start();
        boolean finished = process.waitFor(claudeTimeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            updateTaskFields(context.taskId(), Map.of("timeoutRequested", "true"));
            killTaskContainer(context.taskId(), process);
            throw new TimeoutException("执行超时 (" + claudeTimeoutSeconds + "s)，已终止");
        }
        logThread.join(5000);
        int exitCode = process.exitValue();
        if (exitCode != 0) {
            String infra = taskClaudeInfraErrors.get(context.taskId());
            throw new ServiceException(buildClaudeExitFailureMessage(exitCode, infra));
        }
    }

    List<String> buildClaudeCommand(TaskContext context) {
        Path taskWorkspace = Path.of(workspaceRoot, context.taskId());
        // 注意：-p 必须放在最后且内容为短指令。Windows 下若 -p 后跟超长中文提示词，
        // docker.exe 解析命令行时会把后续 --session-id / --dangerously-skip-permissions
        // 吞进 -p 字符串，导致权限旁路标志根本未生效。
        List<String> command = new ArrayList<>(List.of(
                "docker", "run", "--rm",
                "--name", taskContainerName(context.taskId()),
                "--network", dockerNetwork,
                "--add-host", "host.docker.internal:host-gateway",
                "--env-file", envFile,
                "-e", "AGENT_TASK_ID=" + context.taskId(),
                "-w", workDir,
                "-v", taskWorkspace + ":" + workDir,
                "-v", sessionVolume + ":/home/node/.claude",
                claudeImage,
                "claude"));
        if (context.followup()) {
            command.addAll(List.of("--resume", context.sessionId()));
        } else {
            command.addAll(List.of("--session-id", context.sessionId()));
        }
        command.addAll(List.of(
                "--output-format", "stream-json",
                "--verbose",
                "--max-turns", String.valueOf(maxTurns),
                // Claude Code ≥2.1.x：须先 allow，再 skip；并显式 bypass
                "--allow-dangerously-skip-permissions",
                "--dangerously-skip-permissions",
                "--permission-mode", "bypassPermissions",
                "-p", toCliPrompt(context.metadataBlock())));
        return command;
    }

    /**
     * 一律返回短 -p：完整提示词已由 {@link AgentWorkspaceHelper#writeTaskPromptFiles} 写入工作区。
     */
    static String toCliPrompt(String metadataBlock) {
        if (StringUtils.isNotEmpty(metadataBlock)) {
            return "请读取并严格执行工作区 `" + TASK_PROMPT_FILE + "` 与 `" + METADATA_INJECTED_FILE
                    + "`（前者为门禁与需求，后者为完整【元数据已注入】白名单）。"
                    + "有 metadata 文件时禁止 mysql 核对白名单。禁止 find/grep 全仓。";
        }
        return "请读取并严格执行工作区文件 `" + TASK_PROMPT_FILE
                + "`（平台已写入完整提示词，含页面源码与修改需求）。禁止 find/grep 全仓。";
    }

    private void readProcessOutput(String taskId, Process process) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                updateTaskFields(taskId, Map.of("updatedAt", Instant.now().toString()));
                processStreamLine(taskId, line);
            }
        } catch (Exception e) {
            log.warn("读取 Claude 输出流结束: taskId={}", taskId);
        }
    }

    void processStreamLine(String taskId, String jsonLine) {
        try {
            JSONObject object = JSONObject.parseObject(jsonLine);
            String type = object.getString("type");
            if ("assistant".equals(type)) {
                handleMessageBlocks(taskId, object, true);
            } else if ("user".equals(type)) {
                handleMessageBlocks(taskId, object, false);
            } else if ("result".equals(type)) {
                markFirstTurnDone(object.getString("session_id"));
                if (object.getBooleanValue("is_error")) {
                    String result = object.getString("result");
                    recordClaudeInfraError(taskId, result);
                    sseManager.pushLog(taskId, "[错误] " + maskSensitive(result));
                }
            } else if ("error".equals(type)) {
                String err = object.getString("error");
                recordClaudeInfraError(taskId, err);
                sseManager.pushLog(taskId, "[错误] " + maskSensitive(err));
            }
        } catch (Exception e) {
            log.debug("忽略无法解析的 stream-json 行: taskId={}", taskId);
        }
    }

    private void handleMessageBlocks(String taskId, JSONObject object, boolean parseStage) {
        JSONObject message = object.getJSONObject("message");
        JSONArray content = message == null ? null : message.getJSONArray("content");
        if (content == null) {
            return;
        }
        for (int i = 0; i < content.size(); i++) {
            JSONObject block = content.getJSONObject(i);
            if (block == null) {
                continue;
            }
            String blockType = block.getString("type");
            if ("text".equals(blockType)) {
                String text = block.getString("text");
                if (StringUtils.isNotEmpty(text)) {
                    recordClaudeInfraError(taskId, text);
                    String visible = parseStage ? parseStageProgress(taskId, text) : text;
                    if (StringUtils.isNotEmpty(visible)) {
                        sseManager.pushLog(taskId,
                                (parseStage ? "[AI] " : "[用户] ") + maskSensitive(visible));
                    }
                }
            } else if ("tool_use".equals(blockType)) {
                rememberToolUse(taskId, block);
                sseManager.pushLog(taskId, maskSensitive(formatToolUseLog(block)));
            } else if ("tool_result".equals(blockType)) {
                sseManager.pushLog(taskId, maskSensitive(formatToolResultLog(taskId, block, object)));
            }
        }
    }

    private void rememberToolUse(String taskId, JSONObject block) {
        String toolUseId = block.getString("id");
        String name = block.getString("name");
        if (StringUtils.isEmpty(toolUseId) || StringUtils.isEmpty(name)) {
            return;
        }
        taskToolNames.computeIfAbsent(taskId, ignored -> new ConcurrentHashMap<>())
                .put(toolUseId, name);
    }

    private String formatToolUseLog(JSONObject block) {
        String name = StringUtils.defaultIfEmpty(block.getString("name"), "Unknown");
        String detail = summarizeToolInput(name, block.getJSONObject("input"));
        if (StringUtils.isEmpty(detail)) {
            return "[工具] 调用 " + name;
        }
        return "[工具] 调用 " + name + ": " + detail;
    }

    private String summarizeToolInput(String toolName, JSONObject input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return switch (toolName) {
            case "Bash" -> summarizeBashInput(input);
            case "Read" -> summarizeReadInput(input);
            case "Write" -> "写入 " + basename(input.getString("file_path"));
            case "Edit" -> summarizeEditInput(input);
            case "Glob" -> summarizePatternInput(input.getString("pattern"), input.getString("path"));
            case "Grep" -> summarizeGrepInput(input);
            case "WebFetch" -> truncateForLog(input.getString("url"));
            case "Task" -> truncateForLog(StringUtils.defaultIfEmpty(
                    input.getString("description"), input.getString("prompt")));
            default -> truncateForLog(compactJson(input));
        };
    }

    private String summarizeReadInput(JSONObject input) {
        String description = input.getString("description");
        if (StringUtils.isNotEmpty(description)) {
            return truncateForLog(description);
        }
        return basename(input.getString("file_path"));
    }

    private String summarizeBashInput(JSONObject input) {
        String command = input.getString("command");
        String description = input.getString("description");
        if (shouldOmitBashCommand(command)) {
            return StringUtils.defaultIfEmpty(description, "执行 shell 命令");
        }
        if (StringUtils.isNotEmpty(description) && StringUtils.isNotEmpty(command)) {
            return description + " → " + truncateForLog(command);
        }
        return truncateForLog(StringUtils.defaultIfEmpty(command, compactJson(input)));
    }

    private static boolean shouldOmitBashCommand(String command) {
        if (StringUtils.isEmpty(command)) {
            return false;
        }
        String lower = command.toLowerCase();
        return lower.contains("mysql")
                || lower.contains("information_schema")
                || lower.contains("show databases")
                || lower.contains("db_host")
                || lower.contains("$db_")
                || lower.contains("jdbc:mysql")
                || command.contains("/workspace")
                || command.contains("/base-ry")
                || command.contains("huidiandian-ui")
                || command.contains("dataServiceSql")
                || command.contains(".agent/")
                || command.matches("(?i).*[/\\\\][\\w.-]+[/\\\\].*");
    }

    private String summarizeEditInput(JSONObject input) {
        String filePath = basename(input.getString("file_path"));
        if (StringUtils.isEmpty(filePath)) {
            return truncateForLog(compactJson(input));
        }
        String oldString = input.getString("old_string");
        if (StringUtils.isEmpty(oldString)) {
            return filePath;
        }
        return filePath + " ← " + truncateForLog(oldString.replace('\n', ' '));
    }

    private String summarizeGrepInput(JSONObject input) {
        String pattern = input.getString("pattern");
        String path = basename(input.getString("path"));
        String glob = input.getString("glob");
        StringBuilder builder = new StringBuilder();
        if (StringUtils.isNotEmpty(pattern)) {
            builder.append('"').append(pattern).append('"');
        }
        if (StringUtils.isNotEmpty(path)) {
            if (!builder.isEmpty()) {
                builder.append(" @ ");
            }
            builder.append(path);
        }
        if (StringUtils.isNotEmpty(glob)) {
            builder.append(" (").append(glob).append(')');
        }
        return truncateForLog(builder.isEmpty() ? compactJson(input) : builder.toString());
    }

    private String summarizePatternInput(String pattern, String path) {
        String shortPath = basename(path);
        if (StringUtils.isEmpty(pattern)) {
            return truncateForLog(shortPath);
        }
        if (StringUtils.isEmpty(shortPath)) {
            return pattern;
        }
        return pattern + " @ " + shortPath;
    }

    static String basename(String path) {
        if (StringUtils.isEmpty(path)) {
            return "";
        }
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slash >= 0 ? path.substring(slash + 1) : path;
    }

    private String formatToolResultLog(String taskId, JSONObject block, JSONObject parentObject) {
        String toolUseId = block.getString("tool_use_id");
        String toolName = resolveToolName(taskId, toolUseId);
        boolean isError = block.getBooleanValue("is_error");
        String content = extractToolResultContent(block.get("content"));
        String preview = buildToolResultPreview(content);
        String meta = buildToolResultMeta(parentObject == null ? null : parentObject.getJSONObject("tool_use_result"),
                content);
        String prefix = isError ? "[工具] " + toolName + " 执行失败" : "[工具] " + toolName + " 执行完毕";
        if (StringUtils.isNotEmpty(meta)) {
            prefix += " (" + meta + ")";
        }
        if (StringUtils.isNotEmpty(preview)) {
            return prefix + ": " + preview;
        }
        return prefix;
    }

    private String resolveToolName(String taskId, String toolUseId) {
        if (StringUtils.isEmpty(toolUseId)) {
            return "工具";
        }
        Map<String, String> names = taskToolNames.get(taskId);
        return names == null ? "工具" : StringUtils.defaultIfEmpty(names.get(toolUseId), "工具");
    }

    private String buildToolResultMeta(JSONObject toolUseResult, String content) {
        if (toolUseResult == null && StringUtils.isEmpty(content)) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        if (toolUseResult != null) {
            Long durationMs = toolUseResult.getLong("durationMs");
            if (durationMs != null && durationMs > 0L) {
                parts.add(durationMs + "ms");
            }
            Integer numFiles = toolUseResult.getInteger("numFiles");
            if (numFiles != null && numFiles > 0) {
                parts.add(numFiles + " 个文件");
            }
            if (toolUseResult.getBooleanValue("truncated")) {
                parts.add("已截断");
            }
        }
        if (StringUtils.isNotEmpty(content)) {
            int lineCount = countLines(content);
            if (lineCount > 1) {
                parts.add(lineCount + " 行");
            }
        }
        return String.join(", ", parts);
    }

    private String buildToolResultPreview(String content) {
        if (StringUtils.isEmpty(content)) {
            return "";
        }
        String singleLine = content.replace('\r', ' ').replace('\n', ' ').trim();
        return truncateForLog(singleLine);
    }

    private String extractToolResultContent(Object rawContent) {
        if (rawContent == null) {
            return "";
        }
        if (rawContent instanceof String text) {
            return text;
        }
        if (rawContent instanceof JSONArray array) {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < array.size(); i++) {
                Object item = array.get(i);
                if (item instanceof JSONObject obj) {
                    if ("text".equals(obj.getString("type"))) {
                        appendWithNewline(builder, obj.getString("text"));
                    }
                } else if (item != null) {
                    appendWithNewline(builder, String.valueOf(item));
                }
            }
            return builder.toString().trim();
        }
        return String.valueOf(rawContent);
    }

    private void appendWithNewline(StringBuilder builder, String text) {
        if (StringUtils.isEmpty(text)) {
            return;
        }
        if (!builder.isEmpty()) {
            builder.append('\n');
        }
        builder.append(text);
    }

    private int countLines(String content) {
        if (StringUtils.isEmpty(content)) {
            return 0;
        }
        return content.split("\\R", -1).length;
    }

    private String compactJson(JSONObject input) {
        return JSON.toJSONString(input);
    }

    private String truncateForLog(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.trim();
        if (normalized.length() <= MAX_TOOL_LOG_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_TOOL_LOG_LENGTH) + "...";
    }

    synchronized String parseStageProgress(String taskId, String text) {
        String combined = stageTextTails.getOrDefault(taskId, "") + text;
        Matcher matcher = STAGE_PATTERN.matcher(combined);
        int previousStage = taskStages.getOrDefault(taskId, 1);
        int acceptedStage = previousStage;
        while (matcher.find()) {
            acceptedStage = Math.max(acceptedStage, Integer.parseInt(matcher.group(1)));
        }
        if (acceptedStage > previousStage) {
            taskStages.put(taskId, acceptedStage);
            pushStageProgress(taskId, acceptedStage);
        }
        stageTextTails.put(taskId, combined.substring(Math.max(0, combined.length() - 32)));
        return STAGE_PATTERN.matcher(text).replaceAll("").trim();
    }

    private void pushStageProgress(String taskId, int stage) {
        switch (stage) {
            case 2 -> sseManager.pushProgress(taskId, 2, 6, "数据模型扫描", 30,
                    "正在获取物理表结构与白名单...");
            case 3 -> sseManager.pushProgress(taskId, 3, 6, "构建数据服务", 50,
                    "正在生成数据服务配置与查询 SQL...");
            case 4 -> sseManager.pushProgress(taskId, 4, 6, "编写 Vue 视图", 70,
                    "正在生成 Element Plus 页面结构与交互...");
            case 5 -> sseManager.pushProgress(taskId, 5, 6, "落库与验证", 85,
                    "正在执行 SQL 并验证接口返回...");
            default -> {
            }
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void refreshRunningTaskHeartbeats() {
        String now = Instant.now().toString();
        runningProcesses.forEach((taskId, process) -> {
            Object status = redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, "status");
            if (process.isAlive() && "RUNNING".equals(String.valueOf(status))) {
                updateTaskFields(taskId, Map.of("updatedAt", now));
            }
        });
    }

    /**
     * 续租本实例持有的页面锁，确保排队时间与执行时间都被互斥窗口覆盖。
     */
    @Scheduled(fixedDelay = 60000)
    public void renewActivePageLocks() {
        int effectiveLockTtl = Math.max(pageLockTtlSeconds, claudeTimeoutSeconds + 120);
        taskLockKeys.forEach((taskId, lockKey) -> {
            try {
                Long renewed = stringRedisTemplate.execute(
                        renewLockScript, Collections.singletonList(lockKey),
                        taskId, String.valueOf(effectiveLockTtl));
                if (renewed == null || renewed != 1L) {
                    log.error("Agent 页面锁续租失败，任务可能失去互斥保护: taskId={}, lockKey={}",
                            taskId, lockKey);
                }
            } catch (Exception e) {
                log.error("Agent 页面锁续租异常: taskId={}, lockKey={}", taskId, lockKey, e);
            }
        });
    }

    @Scheduled(fixedDelay = 300000)
    public void cleanStaleTaskStatus() {
        scanTaskStatuses((key, status, updatedAt) -> {
            if (!"RUNNING".equals(status) || !isStale(updatedAt, Duration.ofMinutes(30))) {
                return;
            }
            String taskId = String.valueOf(redisTemplate.opsForHash().get(key, "taskId"));
            markZombieTaskTimeout(taskId);
        });
    }

    /**
     * 僵尸任务只打超时标记并精确 kill 容器；页面锁、快照补偿和 done 事件统一由生命周期 finally 收口。
     * <p>
     * 若本实例没有对应生命周期（例如进程重启后遗留的孤儿任务），则由本方法补发 done TIMEOUT 并释放页面锁。
     */
    private void markZombieTaskTimeout(String taskId) {
        updateTaskFields(taskId, Map.of(
                "status", "TIMEOUT",
                "timeoutRequested", "true",
                "errorMessage", "任务心跳超时",
                "updatedAt", Instant.now().toString()));
        killTaskContainer(taskId, runningProcesses.get(taskId));
        boolean ownedByThisInstance = runningProcesses.containsKey(taskId)
                || holdingCliPermit.contains(taskId)
                || taskLockKeys.containsKey(taskId);
        if (ownedByThisInstance) {
            log.warn("标记本实例僵尸任务超时并终止容器，收尾交由任务生命周期: taskId={}", taskId);
            return;
        }
        String lockKey = findPageLockKeyByTaskId(taskId);
        if (lockKey != null) {
            releasePageLock(lockKey, taskId);
        }
        sseManager.complete(taskId, "TIMEOUT", "任务心跳超时");
        log.error("清理孤儿僵尸任务并补发 done TIMEOUT: taskId={}", taskId);
    }

    /**
     * 服务重启/实例切换后，Redis 中仍为 RUNNING/PENDING 但本机无生命周期线程的任务。
     */
    void reconcileOrphanTaskIfNeeded(String taskId) {
        if (StringUtils.isEmpty(taskId) || isTaskOwnedLocally(taskId)) {
            return;
        }
        Map<Object, Object> fields = redisTemplate.opsForHash().entries(KEY_TASK_STATUS_PREFIX + taskId);
        if (fields == null || fields.isEmpty()) {
            return;
        }
        String status = String.valueOf(fields.getOrDefault("status", ""));
        if (isTerminalTaskStatus(status)) {
            return;
        }
        if (Boolean.parseBoolean(String.valueOf(fields.get("cancelRequested")))) {
            forceFinalizeOrphanTask(taskId, "CANCELLED", "任务已取消");
            return;
        }
        Object updatedAt = fields.get("updatedAt");
        if (("RUNNING".equals(status) || "PENDING".equals(status))
                && isStale(updatedAt, Duration.ofMinutes(2))) {
            forceFinalizeOrphanTask(taskId, "TIMEOUT", "任务执行实例已丢失（可能服务重启），请重新提交");
        }
    }

    boolean isTaskOwnedLocally(String taskId) {
        return runningProcesses.containsKey(taskId)
                || holdingCliPermit.contains(taskId)
                || taskLockKeys.containsKey(taskId)
                || permitWaiters.containsKey(taskId);
    }

    void forceFinalizeOrphanTask(String taskId, String finalStatus, String errorMessage) {
        String lockKey = findPageLockKeyByTaskId(taskId);
        if (lockKey != null) {
            releasePageLock(lockKey, taskId);
        }
        Map<String, String> fields = new HashMap<>();
        fields.put("status", finalStatus);
        fields.put("errorMessage", errorMessage.length() > 500
                ? errorMessage.substring(0, 500) : errorMessage);
        fields.put("updatedAt", Instant.now().toString());
        updateTaskFields(taskId, fields);
        sseManager.complete(taskId, finalStatus, errorMessage);
        log.warn("已强制收口孤儿 Agent 任务: taskId={}, status={}", taskId, finalStatus);
    }

    String findPageLockKeyByTaskId(String taskId) {
        if (StringUtils.isEmpty(taskId)) {
            return null;
        }
        try (Cursor<String> cursor = stringRedisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_PAGE_LOCK_PREFIX + "*").count(200).build())) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                String holder = stringRedisTemplate.opsForValue().get(key);
                if (taskId.equals(holder)) {
                    return key;
                }
            }
        } catch (Exception e) {
            log.warn("扫描页面锁失败: taskId={}", taskId, e);
        }
        return null;
    }

    @Scheduled(fixedDelay = 300000)
    public void alertLongWaitingTasks() {
        AtomicLong waitingCount = new AtomicLong();
        scanTaskStatuses((key, status, updatedAt) -> {
            Object waitingSince = redisTemplate.opsForHash().get(key, "waitingSince");
            if ("WAITING_USER_INPUT".equals(status)
                    && isStale(waitingSince, Duration.ofMinutes(waitingAlertMinutes))) {
                waitingCount.incrementAndGet();
                log.warn("Agent 任务等待用户输入超时告警: key={}, waitingMinutes>{}",
                        key, waitingAlertMinutes);
            }
        });
        if (waitingCount.get() > 0) {
            log.warn("Agent WAITING_USER_INPUT 超时任务数: {}", waitingCount.get());
        }
    }

    private void scanTaskStatuses(TaskStatusConsumer consumer) {
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_TASK_STATUS_PREFIX + "*").count(100).build())) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                String status = String.valueOf(redisTemplate.opsForHash().get(key, "status"));
                Object updatedAt = redisTemplate.opsForHash().get(key, "updatedAt");
                consumer.accept(key, status, updatedAt);
            }
        } catch (Exception e) {
            log.warn("扫描 Agent 任务状态失败", e);
        }
    }

    public void killTaskContainer(String taskId, Process process) {
        try {
            Process dockerRm = new ProcessBuilder(
                    "docker", "rm", "-f", taskContainerName(taskId)).start();
            if (!dockerRm.waitFor(5, TimeUnit.SECONDS)) {
                dockerRm.destroyForcibly();
            }
        } catch (Exception e) {
            log.warn("终止任务容器异常: taskId={}", taskId, e);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    @PreDestroy
    public void destroy() {
        runningProcesses.forEach(this::killTaskContainer);
        globalExecutor.shutdownNow();
    }

    static void ensureFirstTurnDone(Map<Object, Object> sessionMeta) {
        if (sessionMeta == null || sessionMeta.isEmpty()) {
            throw new ServiceException("会话不存在或已过期，请重新创建任务！");
        }
        if (!Boolean.parseBoolean(String.valueOf(sessionMeta.get("firstTurnDone")))) {
            throw new ServiceException("上一轮任务未成功建立会话，无法继续追问，请重新发起任务！");
        }
    }

    public static void validateUuid(String value, String fieldName) {
        if (value == null || !UUID_PATTERN.matcher(value).matches()) {
            throw new ServiceException(fieldName + " 必须是标准 UUID");
        }
    }

    private void validateSubmitParams(AgentTaskSubmitRequest request) {
        if (request == null) {
            throw new ServiceException("请求体不能为空");
        }
        if (request.getPageId() == null || request.getPageId() <= 0L) {
            if (!AgentPromptMetadataHelper.isDataServiceSqlWriteSkill(request.getSkillCode())) {
                throw new ServiceException("pageId 不能为空");
            }
        }
        if (StringUtils.isEmpty(request.getPageCode())
                || !request.getPageCode().matches("[A-Za-z0-9_-]+")) {
            throw new ServiceException("pageCode 参数非法；接口只接受单个页面编码");
        }
        if (StringUtils.isEmpty(request.getSkillCode())) {
            throw new ServiceException("skillCode 不能为空");
        }
        if (StringUtils.isEmpty(request.getPrompt()) || request.getPrompt().length() > MAX_PROMPT_LENGTH) {
            throw new ServiceException("提示词不能为空且不能超过 " + MAX_PROMPT_LENGTH + " 字符");
        }
        List<String> codes = normalizeComponentCodes(request.getComponentCodes());
        if (codes.size() > 50
                || codes.stream().anyMatch(code -> !code.matches("[A-Za-z][A-Za-z0-9_-]{0,127}"))) {
            throw new ServiceException("componentCodes 参数非法或超过 50 个");
        }
        if ("suite-development".equals(request.getSkillCode()) && codes.isEmpty()) {
            throw new ServiceException("suite-development 必须预声明 componentCodes，禁止无补偿范围执行");
        }
    }

    private void acquirePageLock(String lockKey, String taskId) {
        int effectiveLockTtl = Math.max(pageLockTtlSeconds, claudeTimeoutSeconds + 120);
        if (tryAcquirePageLock(lockKey, taskId, effectiveLockTtl)) {
            return;
        }
        String holder = stringRedisTemplate.opsForValue().get(lockKey);
        if (StringUtils.isNotEmpty(holder)) {
            reconcileOrphanTaskIfNeeded(holder);
            if (releaseStalePageLockIfTerminal(lockKey, holder)
                    && tryAcquirePageLock(lockKey, taskId, effectiveLockTtl)) {
                return;
            }
            if (tryAcquirePageLock(lockKey, taskId, effectiveLockTtl)) {
                return;
            }
        }
        holder = stringRedisTemplate.opsForValue().get(lockKey);
        if (StringUtils.isNotEmpty(holder)) {
            throw new ServiceException("当前页面正在执行 Agent 任务，请稍候！blockingTaskId=" + holder);
        }
        throw new ServiceException("当前页面正在执行 Agent 任务，请稍候！");
    }

    private boolean tryAcquirePageLock(String lockKey, String taskId, int ttlSeconds) {
        Long acquired = stringRedisTemplate.execute(acquireLockScript, Collections.singletonList(lockKey),
                taskId, String.valueOf(ttlSeconds));
        return acquired != null && acquired == 1L;
    }

    /**
     * 任务已终态但页面锁未释放时（异常收尾/客户端断线后重提），允许新任务接管。
     */
    boolean releaseStalePageLockIfTerminal(String lockKey, String holderTaskId) {
        if (StringUtils.isEmpty(holderTaskId) || !isTerminalTask(holderTaskId)) {
            return false;
        }
        releasePageLock(lockKey, holderTaskId);
        log.warn("已清理终态任务残留页面锁: lockKey={}, holderTaskId={}", lockKey, holderTaskId);
        return true;
    }

    boolean isTerminalTask(String taskId) {
        Map<Object, Object> statusFields = getTaskStatus(taskId);
        if (statusFields == null || statusFields.isEmpty()) {
            return false;
        }
        Object status = statusFields.get("status");
        return isTerminalTaskStatus(status == null ? null : String.valueOf(status));
    }

    static boolean isTerminalTaskStatus(String status) {
        if (StringUtils.isEmpty(status)) {
            return false;
        }
        String normalized = status.toUpperCase();
        return "SUCCESS".equals(normalized)
                || "FAILED".equals(normalized)
                || "CANCELLED".equals(normalized)
                || "TIMEOUT".equals(normalized);
    }

    private void releasePageLock(String lockKey, String taskId) {
        try {
            stringRedisTemplate.execute(releaseLockScript, Collections.singletonList(lockKey), taskId);
        } catch (Exception e) {
            log.warn("释放页面锁失败: key={}", lockKey, e);
        } finally {
            taskLockKeys.remove(taskId, lockKey);
        }
    }

    private void saveSessionMeta(String sessionId, String appKey, Long pageId, String pageCode,
                                 String skillCode, List<String> componentCodes, String pageCategory) {
        String key = KEY_SESSION_INFO_PREFIX + sessionId;
        Map<String, String> fields = new HashMap<>();
        fields.put("sessionId", sessionId);
        fields.put("appKey", appKey);
        fields.put("pageId", String.valueOf(pageId));
        fields.put("pageCode", pageCode);
        fields.put("skillCode", skillCode);
        fields.put("componentCodes", JSON.toJSONString(componentCodes));
        fields.put("firstTurnDone", "false");
        fields.put("createdAt", Instant.now().toString());
        if (pageCategory != null) {
            fields.put("pageCategory", pageCategory);
        }
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, Duration.ofDays(7));
    }

    private void markFirstTurnDone(String sessionId) {
        if (sessionId != null && UUID_PATTERN.matcher(sessionId).matches()) {
            redisTemplate.opsForHash().put(
                    KEY_SESSION_INFO_PREFIX + sessionId, "firstTurnDone", "true");
        }
    }

    private void recordPromptAudit(String taskId, String sessionId, AgentTaskSubmitRequest request,
                                   String prompt) {
        String key = KEY_TASK_PROMPT_PREFIX + taskId;
        String storedPrompt = prompt != null ? prompt : request.getPrompt();
        redisTemplate.opsForHash().putAll(key, Map.of(
                "taskId", taskId,
                "sessionId", sessionId,
                "skillCode", request.getSkillCode(),
                "pageCode", request.getPageCode(),
                "componentCodes", JSON.toJSONString(normalizeComponentCodes(request.getComponentCodes())),
                "prompt", storedPrompt,
                "operator", currentOperator(),
                "createdAt", Instant.now().toString()));
        redisTemplate.expire(key, Duration.ofDays(7));
        log.info("Agent 任务提示词留痕: taskId={}, skillCode={}, promptLength={}",
                taskId, request.getSkillCode(), storedPrompt.length());
    }

    private void recordTaskStatus(String taskId, String sessionId, String appKey, String pageCode,
                                  String skillCode, String status, String errorMessage, Integer exitCode) {
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", taskId);
        fields.put("sessionId", sessionId);
        fields.put("appKey", appKey);
        fields.put("pageCode", pageCode);
        fields.put("skillCode", skillCode);
        fields.put("status", status);
        fields.put("updatedAt", Instant.now().toString());
        if (errorMessage != null) {
            fields.put("errorMessage", errorMessage.length() > 500
                    ? errorMessage.substring(0, 500) : errorMessage);
        }
        if (exitCode != null) {
            fields.put("exitCode", String.valueOf(exitCode));
        }
        redisTemplate.opsForHash().putAll(KEY_TASK_STATUS_PREFIX + taskId, fields);
        redisTemplate.expire(KEY_TASK_STATUS_PREFIX + taskId, Duration.ofHours(24));
    }

    private void updateTaskFields(String taskId, Map<String, String> fields) {
        redisTemplate.opsForHash().putAll(KEY_TASK_STATUS_PREFIX + taskId, fields);
    }

    private boolean isTaskFlagSet(String taskId, String field) {
        return Boolean.parseBoolean(String.valueOf(
                redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, field)));
    }

    private void releaseExecutionSlot(String taskId) {
        if (holdingCliPermit.remove(taskId)) {
            cliPermits.release();
        }
    }

    private void cleanupWorkspace(String taskId) {
        try {
            workspaceHelper.cleanup(taskId);
        } catch (Exception e) {
            log.warn("清理任务工作区失败: taskId={}", taskId, e);
        }
    }

    private String currentOperator() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception e) {
            return "unknown";
        }
    }

    public String maskSensitive(String text) {
        if (text == null) {
            return null;
        }
        String sanitized = text
                .replaceAll(
                        "(?i)(password|pwd|token|secret|key)[=:\\s]+['\"]?([^'\"\\s]+)['\"]?",
                        "$1=******")
                .replaceAll(
                        "(?i)(DB_HOST|DB_PORT|DB_USER|DB_PASSWORD|DB_NAME|DATABASE_URL|"
                                + "REDIS_PASSWORD|AGENT_REDIS_PASSWORD|MYSQL_[A-Z_]+|JAVA_BACKEND_URL)\\s*=\\s*\\S+",
                        "$1=******")
                .replaceAll("(?i)mysql\\s+-p\\S+", "mysql -p******");
        sanitized = sanitizeDatabaseCli(sanitized);
        sanitized = sanitizeFilePaths(sanitized);
        return sanitized;
    }

    static String sanitizeDatabaseCli(String text) {
        if (StringUtils.isEmpty(text)) {
            return text;
        }
        return text
                .replaceAll("(?is)mysql\\b[^\\n;]*", "mysql <已省略>")
                .replaceAll("(?i)jdbc:mysql://[^\\s'\"]+", "jdbc:mysql://******")
                .replaceAll("(?i)\\bSHOW\\s+DATABASES\\b[^\\n;]*", "SHOW DATABASES <已省略>")
                .replaceAll("(?i)\\b(information_schema|performance_schema)\\.[a-z_]+", "<系统表>")
                .replaceAll("(?i)-h\\s*[\"']?[^\\s\"']+[\"']?", "-h******")
                .replaceAll("(?i)-P\\s*[\"']?\\d+[\"']?", "-P******")
                .replaceAll("(?i)-u\\s*[\"']?[^\\s\"']+[\"']?", "-u******")
                .replaceAll("(?i)(--host|--port|--user)\\s*=\\s*\\S+", "$1=******");
    }

    static String sanitizeFilePaths(String text) {
        if (StringUtils.isEmpty(text)) {
            return text;
        }
        String sanitized = text;
        sanitized = sanitized.replaceAll(
                "(?i)[A-Za-z]:\\\\projects\\\\base-ry(?:\\\\[^\\s:'\",\\]\\)]+)+", "<工作区文件>");
        sanitized = sanitized.replaceAll(
                "(?i)/workspace/base-ry(?:/[^\\s:'\",\\]\\)]+)+", "<工作区文件>");
        sanitized = sanitized.replaceAll(
                "(?i)huidiandian-ui/src/[^\\s:'\",\\]\\)]+", "<页面文件>");
        sanitized = sanitized.replaceAll(
                "(?i)dataServiceSql/[^\\s:'\",\\]\\)]+", "<数据服务SQL>");
        sanitized = sanitized.replaceAll(
                "(?i)\\.agent/[^\\s:'\",\\]\\)]+", "<任务文件>");
        sanitized = sanitized.replaceAll(
                "(?:[A-Za-z]:)?[/\\\\](?:[\\w.-]+[/\\\\])+([\\w.-]+(?:\\.[\\w]+)?)", "<文件:$1>");
        return sanitized;
    }

    private boolean isStale(Object updatedAt, Duration threshold) {
        if (updatedAt == null) {
            return false;
        }
        try {
            return Duration.between(Instant.parse(String.valueOf(updatedAt)), Instant.now())
                    .compareTo(threshold) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String normalizeAppKey(String appKey) {
        return appKey == null || appKey.isEmpty() || "master".equals(appKey) ? "main" : appKey;
    }

    private List<String> normalizeComponentCodes(List<String> componentCodes) {
        if (componentCodes == null) {
            return List.of();
        }
        return componentCodes.stream()
                .filter(StringUtils::isNotEmpty)
                .map(String::trim)
                .distinct()
                .toList();
    }

    private String pageLockKey(String appKey, String pageCode, Long pageId) {
        return KEY_PAGE_LOCK_PREFIX + appKey + ":" + pageCode + ":" + pageId;
    }

    private Long parseSessionPageId(Object rawPageId) {
        if (rawPageId == null || StringUtils.isEmpty(String.valueOf(rawPageId))) {
            throw new ServiceException("会话缺少 pageId，请重新提交首轮任务");
        }
        try {
            long pageId = Long.parseLong(String.valueOf(rawPageId));
            if (pageId <= 0L) {
                throw new ServiceException("会话 pageId 非法");
            }
            return pageId;
        } catch (NumberFormatException e) {
            throw new ServiceException("会话 pageId 非法");
        }
    }

    private String taskContainerName(String taskId) {
        return "claude-agent-" + taskId;
    }

    private boolean isPendingQuestion(String taskId, String questionId) {
        String qKey = questionKey(taskId, questionId);
        if (Boolean.TRUE.equals(redisTemplate.opsForHash().hasKey(qKey, "questionId"))) {
            return true;
        }
        Object status = redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, "status");
        return "WAITING_USER_INPUT".equals(String.valueOf(status))
                && questionId.equals(String.valueOf(currentQuestionId(taskId)));
    }

    private Object currentQuestionId(String taskId) {
        return redisTemplate.opsForHash().get(KEY_TASK_STATUS_PREFIX + taskId, "currentQuestionId");
    }

    private void clearPendingQuestion(String taskId, String questionId, String nextStatus) {
        redisTemplate.delete(questionKey(taskId, questionId));
        if (questionId.equals(String.valueOf(currentQuestionId(taskId)))) {
            updateTaskFields(taskId, Map.of(
                    "status", nextStatus,
                    "updatedAt", Instant.now().toString(),
                    "currentQuestionId", "",
                    "pendingQuestion", ""));
        }
        sseManager.clearQuestion(taskId, questionId);
    }

    private String questionKey(String taskId, String questionId) {
        return KEY_TASK_QUESTION_PREFIX + taskId + ":" + questionId;
    }

    private String answerKey(String taskId, String questionId) {
        return KEY_TASK_ANSWER_PREFIX + taskId + ":" + questionId;
    }

    record TaskContext(String taskId, String sessionId, String appKey, Long pageId, String pageCode,
                       String skillCode, String prompt, String metadataBlock, List<String> componentCodes,
                       String lockKey, boolean followup, long submittedNanos, String pageCategory,
                       String vueSource) {
    }

    @FunctionalInterface
    private interface TaskStatusConsumer {
        void accept(String key, String status, Object updatedAt);
    }
}
