package com.huidiandian.ai.service.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.script.RedisScript;

import com.huidiandian.ai.service.agent.helper.AgentPromptMetadataHelper;
import com.huidiandian.ai.service.agent.helper.AgentSqlApplyHelper;
import com.huidiandian.ai.service.agent.helper.AgentWorkspaceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;

/**
 * Agent 调度协议核心约束与取消/僵尸清理并发行为测试。
 *
 * @author huidiandian
 */
class AgentTaskQueueManagerTest {

    private static final String TASK_ID = "0a1b2c3d-4e5f-4678-8abc-0123456789ab";
    private static final String SESSION_ID = "12345678-1234-4567-8abc-1234567890ab";
    private static final String LOCK_KEY = AgentTaskQueueManager.KEY_PAGE_LOCK_PREFIX + "main:demo_page:100";
    private static final String STATUS_KEY = AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + TASK_ID;

    private TestableQueueManager manager;
    private CapturingSseManager sseManager;
    private FakeRedisTemplate redisTemplate;
    private FakeStringRedisTemplate stringRedisTemplate;

    @BeforeEach
    void setUp() throws Exception {
        manager = new TestableQueueManager(1, 1, 1);
        sseManager = new CapturingSseManager();
        redisTemplate = new FakeRedisTemplate();
        stringRedisTemplate = new FakeStringRedisTemplate();
        setField(manager, "sseManager", sseManager);
        setField(manager, "redisTemplate", redisTemplate);
        setField(manager, "stringRedisTemplate", stringRedisTemplate);
        setField(manager, "workspaceHelper", new NoopWorkspaceHelper());
        setField(manager, "sqlApplyHelper", new NoopSqlApplyHelper());
        setField(manager, "workspaceRoot", "/tmp/agent-workspaces");
        setField(manager, "workDir", "/workspace/base-ry");
        setField(manager, "sessionVolume", "agent-sessions");
        setField(manager, "dockerNetwork", "agent-net");
        setField(manager, "envFile", "/tmp/agent.env");
        setField(manager, "claudeImage", "agent-image");
        setField(manager, "maxTurns", 20);
        setField(manager, "pageLockTtlSeconds", 3900);
        setField(manager, "claudeTimeoutSeconds", 3600);
        setField(manager, "sqlApplyRepairMax", 2);
    }

    @AfterEach
    void tearDown() {
        manager.destroy();
        sseManager.destroy();
    }

    @Test
    void firstTurnUsesSessionIdOnly() {
        List<String> command = manager.buildClaudeCommand(context(false));

        assertTrue(command.contains("--session-id"));
        assertFalse(command.contains("--resume"));
        assertEquals(1, occurrences(command, "--session-id"));
        assertTrue(command.contains("--allow-dangerously-skip-permissions"));
        assertTrue(command.contains("--dangerously-skip-permissions"));
        assertTrue(command.contains("--permission-mode"));
        assertEquals("bypassPermissions", command.get(command.indexOf("--permission-mode") + 1));
        // -p 必须在末尾且为短指令，避免 Windows 吞掉后续权限参数
        int pIndex = command.indexOf("-p");
        assertEquals(command.size() - 2, pIndex);
        assertTrue(command.get(pIndex + 1).contains(AgentTaskQueueManager.TASK_PROMPT_FILE));
        assertTrue(command.indexOf("--dangerously-skip-permissions") < pIndex);
    }

    @Test
    void followupUsesResumeOnly() {
        List<String> command = manager.buildClaudeCommand(context(true));

        assertTrue(command.contains("--resume"));
        assertFalse(command.contains("--session-id"));
        assertEquals(1, occurrences(command, "--resume"));
    }

    @Test
    void sqlApplyFailureIsRepairableWhenValidationFailed() {
        assertTrue(AgentTaskQueueManager.isRepairableApplyFailure(
                new ServiceException("数据服务 SQL 校验失败（code=api_x）：分类树关联语法错误")));
        assertTrue(AgentTaskQueueManager.isRepairableApplyFailure(
                new ServiceException("工作区未生成 Vue 源码: demo.vue")));
        assertTrue(AgentTaskQueueManager.isRepairableApplyFailure(
                new ServiceException("执行落库 SQL 失败: Unknown column 'x'")));
        assertFalse(AgentTaskQueueManager.isRepairableApplyFailure(
                new ServiceException("任务已被取消")));
        assertTrue(AgentTaskQueueManager.isRepairableSqlApplyFailure(
                new ServiceException("数据服务 SQL 校验失败（code=api_x）：分类树关联语法错误")));
    }

    @Test
    void claudeExitFailureIsRepairableExceptTimeout() {
        assertTrue(AgentTaskQueueManager.isRepairableClaudeFailure(
                new ServiceException("Claude Code 异常退出 (exitCode=1)")));
        assertFalse(AgentTaskQueueManager.isRepairableClaudeFailure(new TimeoutException("执行超时")));
        assertFalse(AgentTaskQueueManager.isRepairableClaudeFailure(
                new ServiceException("Cannot connect to the Docker daemon")));
    }

    @Test
    void claudeExitFailureIsNotRepairableWhenApiBalanceInsufficient() {
        String apiErr = "API Error: 402 {\"error\":{\"message\":\"Insufficient Balance\"}}";
        assertFalse(AgentTaskQueueManager.isRepairableClaudeFailure(
                new ServiceException(AgentTaskQueueManager.buildClaudeExitFailureMessage(1, apiErr))));
        assertTrue(AgentTaskQueueManager.buildClaudeExitFailureMessage(1, apiErr).contains("余额不足"));
        assertTrue(AgentTaskQueueManager.isNonRepairableInfraFailure(apiErr));
    }

    @Test
    void sqlApplyRepairPromptRequiresCategoryType() {
        String prompt = AgentTaskQueueManager.buildApplyRepairPrompt(
                "demo_page",
                "数据服务 SQL 校验失败（code=api_ptglygzmh_notice）：缺少 category_type",
                1, 2);
        assertTrue(prompt.contains("dataServiceSql/demo_page.sql"));
        assertTrue(prompt.contains("category_type"));
        assertTrue(prompt.contains("第 1/2 次"));
        assertTrue(prompt.contains("禁止自行执行落库"));
        assertEquals(prompt, AgentTaskQueueManager.buildSqlApplyRepairPrompt(
                "demo_page",
                "数据服务 SQL 校验失败（code=api_ptglygzmh_notice）：缺少 category_type",
                1, 2));
    }

    @Test
    void dataServiceSqlApplyRepairPromptHintsWrongRegistryLookup() {
        String prompt = AgentTaskQueueManager.buildDataServiceSqlApplyRepairPrompt(
                "stats_overview",
                "SQL 校验失败: 物理表校验失败：以下表名不在低代码模型注册表中：lc_kc",
                1, 2);
        assertTrue(prompt.contains("metadata-injected.md"));
        assertTrue(prompt.contains("禁止查询 base-ry 主库"));
    }

    @Test
    void validateDataServiceSqlInAppContext_switchesToAppDataSource() throws Exception {
        TrackingSqlHelper sqlHelper = new TrackingSqlHelper();
        setField(manager, "lowcodeSqlHelper", sqlHelper);
        DynamicDataSourceContextHolder.clearDataSourceType();

        String result = manager.validateDataServiceSqlInAppContext("nlqp2t", "SELECT 1");

        assertEquals(LowcodeAgentConstants.SQL_VALIDATE_SUCCESS, result);
        assertEquals("nlqp2t", sqlHelper.dataSourceDuringValidate);
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    void applyOnlineSqlWithAiRepairResumesClaudeThenSucceeds() throws Exception {
        RepairingSqlApplyHelper repairing = new RepairingSqlApplyHelper(1);
        setField(manager, "sqlApplyHelper", repairing);
        setField(manager, "sqlApplyRepairMax", 2);
        RecordingWorkspaceHelper workspace = new RecordingWorkspaceHelper();
        setField(manager, "workspaceHelper", workspace);

        AgentTaskQueueManager.TaskContext ctx = new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page", "vue-one-click-write-online",
                "初始提示", null, List.of(), LOCK_KEY, false, System.nanoTime(), "lc_tzgg", "<template/>");

        AgentSqlApplyHelper.SqlApplyResult result = manager.applyOnlineSqlWithAiRepair(ctx);

        assertEquals(1, result.getDataServiceCount());
        assertEquals(2, repairing.applyCalls);
        assertEquals(1, manager.claudeExecutions);
        assertTrue(manager.lastClaudeFollowup);
        assertEquals(1, workspace.writtenPrompts.size());
        assertTrue(workspace.writtenPrompts.get(0).contains("平台落库失败"));
        assertTrue(sseManager.getLogs().stream().anyMatch(l -> l.contains("回灌 AI 修复")));
    }

    @Test
    void executeClaudeWithAiRepairResumesAfterExitFailure() throws Exception {
        manager.failClaudeTimes = 1;
        setField(manager, "sqlApplyRepairMax", 2);
        RecordingWorkspaceHelper workspace = new RecordingWorkspaceHelper();
        setField(manager, "workspaceHelper", workspace);

        AgentTaskQueueManager.TaskContext ctx = new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page",
                AgentPromptMetadataHelper.SKILL_STATIC_TO_DYNAMIC,
                "初始提示", null, List.of(), LOCK_KEY, false, System.nanoTime(), "lc_tzgg", "<template/>");

        manager.executeClaudeWithAiRepair(ctx);

        assertEquals(2, manager.claudeExecutions);
        assertTrue(manager.lastClaudeFollowup);
        assertEquals(1, workspace.writtenPrompts.size());
        assertTrue(workspace.writtenPrompts.get(0).contains("异常退出"));
    }

    @Test
    void applyOnlineSqlWithAiRepairGivesUpAfterMaxRepairs() throws Exception {
        RepairingSqlApplyHelper repairing = new RepairingSqlApplyHelper(99);
        setField(manager, "sqlApplyHelper", repairing);
        setField(manager, "sqlApplyRepairMax", 1);
        setField(manager, "workspaceHelper", new RecordingWorkspaceHelper());

        AgentTaskQueueManager.TaskContext ctx = new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page", "lowcode-static-to-dynamic",
                "初始提示", null, List.of(), LOCK_KEY, false, System.nanoTime(), "lc_tzgg", "<template/>");

        ServiceException ex = assertThrows(ServiceException.class,
                () -> manager.applyOnlineSqlWithAiRepair(ctx));
        assertTrue(ex.getMessage().contains("数据服务 SQL 校验失败"));
        assertEquals(2, repairing.applyCalls);
        assertEquals(1, manager.claudeExecutions);
    }

    @Test
    void cliPromptReferencesMetadataFileWhenPresent() {
        AgentTaskQueueManager.TaskContext context = new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page", "vue-one-click-write-online",
                "门禁", "【元数据已注入】tables:", List.of(), LOCK_KEY, false,
                System.nanoTime(), "lc_tzgg", null);
        List<String> command = manager.buildClaudeCommand(context);
        String cliPrompt = command.get(command.indexOf("-p") + 1);
        assertTrue(cliPrompt.contains(AgentTaskQueueManager.METADATA_INJECTED_FILE));
    }

    @Test
    void cliPromptAlwaysUsesWorkspaceFileNotInlineText() {
        AgentTaskQueueManager.TaskContext context = new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page", "vue-page-optimize-online",
                "短提示词也走文件", null, List.of(), LOCK_KEY, false, System.nanoTime(), "lc_tzgg", "<template/>");
        List<String> command = manager.buildClaudeCommand(context);
        int promptIndex = command.indexOf("-p") + 1;
        String cliPrompt = command.get(promptIndex);
        assertTrue(cliPrompt.contains(AgentTaskQueueManager.TASK_PROMPT_FILE));
        assertTrue(cliPrompt.length() < 500);
        assertFalse(cliPrompt.contains("短提示词也走文件"));
        assertEquals(command.size() - 1, promptIndex);
    }

    @Test
    void firstTurnDoneGateRejectsMissingOrIncompleteSession() {
        assertThrows(ServiceException.class, () ->
                AgentTaskQueueManager.ensureFirstTurnDone(Map.of()));
        assertThrows(ServiceException.class, () ->
                AgentTaskQueueManager.ensureFirstTurnDone(Map.of("firstTurnDone", "false")));

        Map<Object, Object> complete = new HashMap<>();
        complete.put("firstTurnDone", "true");
        AgentTaskQueueManager.ensureFirstTurnDone(complete);
    }

    @Test
    void stageProgressOnlyMovesForward() {
        manager.parseStageProgress(TASK_ID, "[[STAGE:4/6]]");
        manager.parseStageProgress(TASK_ID, "[[STAGE:2/6]]");
        manager.parseStageProgress(TASK_ID, "[[STAGE:5/6]]");
        manager.parseStageProgress(TASK_ID, "[[STAGE:5/6]]");

        assertEquals(List.of(4, 5), sseManager.stages);
    }

    @Test
    void toolUseLogIncludesCommandDetail() {
        manager.processStreamLine(TASK_ID, """
                {"type":"assistant","message":{"content":[{"type":"tool_use","id":"toolu_1","name":"Bash","input":{"command":"ls -la /workspace","description":"列出工作区文件"}}]}}
                """.trim());

        assertEquals(1, sseManager.logs.size());
        assertEquals("[工具] 调用 Bash: 列出工作区文件", sseManager.logs.get(0));
    }

    @Test
    void toolUseLogOmitsMysqlCommandAndShowsDescriptionOnly() {
        manager.processStreamLine(TASK_ID, """
                {"type":"assistant","message":{"content":[{"type":"tool_use","id":"toolu_db","name":"Bash","input":{"command":"mysql -h\\"$DB_HOST\\" -P\\"$DB_PORT\\" -u\\"$DB_USER\\" -p\\"$DB_PASSWORD\\" -e \\"SHOW DATABASES\\"","description":"列出所有数据库"}}]}}
                """.trim());

        assertEquals("[工具] 调用 Bash: 列出所有数据库", sseManager.logs.get(0));
    }

    @Test
    void toolUseLogShowsReadDescriptionInsteadOfPath() {
        manager.processStreamLine(TASK_ID, """
                {"type":"assistant","message":{"content":[{"type":"tool_use","id":"toolu_read","name":"Read","input":{"file_path":"/workspace/base-ry/.agent/task-prompt.md","description":"读取任务提示词"}}]}}
                """.trim());

        assertEquals("[工具] 调用 Read: 读取任务提示词", sseManager.logs.get(0));
    }

    @Test
    void isTerminalTaskStatusRecognizesFinishedStates() {
        assertTrue(AgentTaskQueueManager.isTerminalTaskStatus("SUCCESS"));
        assertTrue(AgentTaskQueueManager.isTerminalTaskStatus("failed"));
        assertTrue(AgentTaskQueueManager.isTerminalTaskStatus("CANCELLED"));
        assertTrue(AgentTaskQueueManager.isTerminalTaskStatus("TIMEOUT"));
        assertFalse(AgentTaskQueueManager.isTerminalTaskStatus("RUNNING"));
        assertFalse(AgentTaskQueueManager.isTerminalTaskStatus("PENDING"));
        assertFalse(AgentTaskQueueManager.isTerminalTaskStatus(""));
    }

    @Test
    void releaseStalePageLockIfTerminalClearsHolderLock() throws Exception {
        String holderTaskId = "11111111-1111-4111-8111-111111111111";
        redisTemplate.opsForHash().putAll(
                AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + holderTaskId,
                Map.of("status", "SUCCESS"));
        stringRedisTemplate.opsForValue().set(LOCK_KEY, holderTaskId);

        assertTrue(manager.releaseStalePageLockIfTerminal(LOCK_KEY, holderTaskId));
        assertNull(stringRedisTemplate.opsForValue().get(LOCK_KEY));
    }

    @Test
    void releaseStalePageLockIfTerminalKeepsRunningTask() throws Exception {
        String holderTaskId = "22222222-2222-4222-8222-222222222222";
        redisTemplate.opsForHash().putAll(
                AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + holderTaskId,
                Map.of("status", "RUNNING"));
        stringRedisTemplate.opsForValue().set(LOCK_KEY, holderTaskId);

        assertFalse(manager.releaseStalePageLockIfTerminal(LOCK_KEY, holderTaskId));
        assertEquals(holderTaskId, stringRedisTemplate.opsForValue().get(LOCK_KEY));
    }

    @Test
    void reconcileOrphanTaskFinalizesWhenCancelRequested() {
        String orphanId = "33333333-3333-4333-8333-333333333333";
        redisTemplate.opsForHash().putAll(
                AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + orphanId,
                Map.of(
                        "taskId", orphanId,
                        "status", "RUNNING",
                        "cancelRequested", "true",
                        "updatedAt", Instant.now().toString()));

        manager.reconcileOrphanTaskIfNeeded(orphanId);

        Object status = redisTemplate.opsForHash().get(
                AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + orphanId, "status");
        assertEquals("CANCELLED", String.valueOf(status));
    }

    @Test
    void maskSensitiveRedactsDatabaseAndPaths() {
        String raw = "mysql -h host.docker.internal -P 3306 -u root -psecret DB_HOST=host DB_NAME=db_nlqp2t "
                + "Read /workspace/base-ry/huidiandian-ui/src/views/pc/dynamic/demo/demo.vue";
        String masked = manager.maskSensitive(raw);
        assertFalse(masked.contains("host.docker.internal"));
        assertFalse(masked.contains("/workspace/base-ry"));
        assertFalse(masked.contains("db_nlqp2t"));
        assertTrue(masked.contains("mysql <已省略>"));
    }

    @Test
    void toolResultLogIncludesToolNamePreviewAndMeta() {
        manager.processStreamLine(TASK_ID, """
                {"type":"assistant","message":{"content":[{"type":"tool_use","id":"toolu_1","name":"Glob","input":{"pattern":"**/*.vue"}}]}}
                """.trim());
        manager.processStreamLine(TASK_ID, """
                {"type":"user","message":{"content":[{"type":"tool_result","tool_use_id":"toolu_1","content":"a.vue\\nb.vue\\nc.vue"}]},"tool_use_result":{"durationMs":45,"numFiles":3}}
                """.trim());

        assertEquals(2, sseManager.logs.size());
        assertTrue(sseManager.logs.get(1).startsWith("[工具] Glob 执行完毕 (45ms, 3 个文件, 3 行): a.vue b.vue c.vue"));
    }

    @Test
    void toolResultLogMarksFailureWithPreview() {
        manager.processStreamLine(TASK_ID, """
                {"type":"assistant","message":{"content":[{"type":"tool_use","id":"toolu_2","name":"Bash","input":{"command":"exit 1"}}]}}
                """.trim());
        manager.processStreamLine(TASK_ID, """
                {"type":"user","message":{"content":[{"type":"tool_result","tool_use_id":"toolu_2","is_error":true,"content":"command failed"}]}}
                """.trim());

        assertEquals("[工具] Bash 执行失败: command failed", sseManager.logs.get(1));
    }

    @Test
    void validatesCompleteUuidAndRejectsShortId() {
        AgentTaskQueueManager.validateUuid(TASK_ID, "taskId");
        assertThrows(ServiceException.class, () ->
                AgentTaskQueueManager.validateUuid("0a1b2c3d", "taskId"));
    }

    @Test
    void cancelWhileWaitingForCliPermitStopsTaskAndReleasesLockOnce() throws Exception {
        redisTemplate.hash(STATUS_KEY).putAll(Map.of("taskId", TASK_ID, "status", "PENDING"));
        lockKeys().put(TASK_ID, LOCK_KEY);
        Semaphore permits = cliPermits();
        permits.acquire();

        Thread worker = new Thread(() -> runLifecycle(context(false)), "lifecycle-under-test");
        worker.start();
        awaitPermitWaiter();

        manager.cancelTask(TASK_ID);
        worker.join(5000);

        assertFalse(worker.isAlive(), "取消后排队线程必须立即结束");
        assertEquals("CANCELLED", redisTemplate.hash(STATUS_KEY).get("status"));
        assertEquals("CANCELLED", sseManager.completedStatus.get(TASK_ID));
        assertEquals(1, stringRedisTemplate.count("release:" + LOCK_KEY), "页面锁只能释放一次");
        assertEquals(0, permits.availablePermits(), "未取得槽位的任务不得释放槽位");
        assertTrue(lockKeys().isEmpty());

        stringRedisTemplate.calls.clear();
        manager.renewActivePageLocks();
        assertTrue(stringRedisTemplate.calls.isEmpty(), "取消后不得继续续租页面锁");
    }

    @Test
    void cancelBeforeWaiterRegistrationStopsImmediatelyWhenLifecycleStarts() throws Exception {
        redisTemplate.hash(STATUS_KEY).putAll(Map.of("taskId", TASK_ID, "status", "PENDING"));
        lockKeys().put(TASK_ID, LOCK_KEY);
        Semaphore permits = cliPermits();
        permits.acquire();

        // 先取消、后启动生命周期，模拟任务仍在 executor 队列中、waiter 尚未登记的竞态。
        manager.cancelTask(TASK_ID);
        Thread worker = new Thread(() -> runLifecycle(context(false)), "cancelled-before-waiter");
        worker.start();
        worker.join(2000);

        assertFalse(worker.isAlive(), "生命周期启动后必须立即识别预先取消，不得继续等待许可");
        assertEquals("CANCELLED", redisTemplate.hash(STATUS_KEY).get("status"));
        assertEquals("CANCELLED", sseManager.completedStatus.get(TASK_ID));
        assertEquals(1, stringRedisTemplate.count("release:" + LOCK_KEY), "页面锁只能释放一次");
        assertEquals(0, permits.availablePermits(), "未取得槽位的任务不得释放许可");
        assertTrue(lockKeys().isEmpty());

        stringRedisTemplate.calls.clear();
        manager.renewActivePageLocks();
        assertTrue(stringRedisTemplate.calls.isEmpty(), "取消任务完成收尾后不得续租页面锁");
    }

    @Test
    void staleLocalTaskOnlyFlagsTimeoutAndLeavesCleanupToLifecycle() throws Exception {
        redisTemplate.hash(STATUS_KEY).putAll(staleRunningStatus());
        lockKeys().put(TASK_ID, LOCK_KEY);

        manager.cleanStaleTaskStatus();

        assertEquals("TIMEOUT", redisTemplate.hash(STATUS_KEY).get("status"));
        assertEquals("true", redisTemplate.hash(STATUS_KEY).get("timeoutRequested"));
        assertEquals(List.of(TASK_ID), manager.killedTasks);
        assertTrue(stringRedisTemplate.calls.isEmpty(), "不得在 lifecycle finally 之前释放页面锁");
        assertTrue(sseManager.discarded.isEmpty(), "不得在 lifecycle finally 之前丢弃 SSE");
        assertNull(sseManager.completedStatus.get(TASK_ID), "done 由生命周期统一发送");
    }

    @Test
    void staleOrphanTaskEmitsDoneTimeout() {
        redisTemplate.hash(STATUS_KEY).putAll(staleRunningStatus());

        manager.cleanStaleTaskStatus();

        assertEquals("TIMEOUT", redisTemplate.hash(STATUS_KEY).get("status"));
        assertEquals("TIMEOUT", sseManager.completedStatus.get(TASK_ID), "孤儿僵尸任务必须补发 done TIMEOUT");
        assertTrue(sseManager.discarded.isEmpty(), "不得静默断开 SSE");
        assertTrue(stringRedisTemplate.calls.isEmpty(), "页面锁交由 TTL 过期，不在清理任务中释放");
    }

    @Test
    void registerQuestionRejectsTaskThatIsNotRunningInRedis() {
        redisTemplate.hash(STATUS_KEY).putAll(Map.of("taskId", TASK_ID, "status", "PENDING"));

        assertThrows(ServiceException.class, () ->
                manager.registerQuestion(TASK_ID, "请选择", "select", List.of("A"), 300));
    }

    @Test
    void registerQuestionAcceptsRunningTaskOwnedByAnotherInstance() {
        redisTemplate.hash(STATUS_KEY).putAll(Map.of("taskId", TASK_ID, "status", "RUNNING"));

        String questionId = manager.registerQuestion(TASK_ID, "请选择", "select", List.of("A"), 300);

        AgentTaskQueueManager.validateUuid(questionId, "questionId");
        assertEquals("WAITING_USER_INPUT", redisTemplate.hash(STATUS_KEY).get("status"));
        assertEquals(questionId, sseManager.questionIds.get(TASK_ID));
        assertEquals(questionId, redisTemplate.hash(STATUS_KEY).get("currentQuestionId"));
    }

    @Test
    void submitAnswerAcceptsWhenQuestionHashMissingButTaskStillWaiting() {
        redisTemplate.hash(STATUS_KEY).putAll(Map.of("taskId", TASK_ID, "status", "RUNNING"));
        String questionId = manager.registerQuestion(TASK_ID, "请选择", "select", List.of("A"), 300);
        String qKey = AgentTaskQueueManager.KEY_TASK_QUESTION_PREFIX + TASK_ID + ":" + questionId;
        redisTemplate.delete(qKey);

        manager.submitAnswer(TASK_ID, questionId, "A");

        assertEquals("A", manager.consumeAnswer(TASK_ID, questionId));
        assertEquals("RUNNING", redisTemplate.hash(STATUS_KEY).get("status"));
    }

    @Test
    void submitAnswerRejectsStaleQuestionId() {
        redisTemplate.hash(STATUS_KEY).putAll(Map.of("taskId", TASK_ID, "status", "RUNNING"));
        manager.registerQuestion(TASK_ID, "请选择", "select", List.of("A"), 300);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> manager.submitAnswer(TASK_ID, "12345678-1234-4567-8abc-1234567890ab", "A"));
        assertTrue(ex.getMessage().contains("待答问题不存在或已过期"));
    }

    private Map<String, String> staleRunningStatus() {
        Map<String, String> fields = new HashMap<>();
        fields.put("taskId", TASK_ID);
        fields.put("status", "RUNNING");
        fields.put("appKey", "main");
        fields.put("pageCode", "demo_page");
        fields.put("updatedAt", Instant.now().minus(Duration.ofHours(2)).toString());
        return fields;
    }

    private void runLifecycle(AgentTaskQueueManager.TaskContext context) {
        try {
            Method method = AgentTaskQueueManager.class.getDeclaredMethod(
                    "executeTaskLifecycle", AgentTaskQueueManager.TaskContext.class);
            method.setAccessible(true);
            method.invoke(manager, context);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void awaitPermitWaiter() throws Exception {
        Field field = AgentTaskQueueManager.class.getDeclaredField("permitWaiters");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, Thread> waiters = (Map<String, Thread>) field.get(manager);
        long deadline = System.currentTimeMillis() + 5000;
        while (!waiters.containsKey(TASK_ID) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(waiters.containsKey(TASK_ID), "任务未进入 CLI 槽位等待状态");
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> lockKeys() throws Exception {
        Field field = AgentTaskQueueManager.class.getDeclaredField("taskLockKeys");
        field.setAccessible(true);
        return (Map<String, String>) field.get(manager);
    }

    private Semaphore cliPermits() throws Exception {
        Field field = AgentTaskQueueManager.class.getDeclaredField("cliPermits");
        field.setAccessible(true);
        return (Semaphore) field.get(manager);
    }

    private AgentTaskQueueManager.TaskContext context(boolean followup) {
        return new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page", "suite-development",
                "请执行任务", null, List.of("LcDemo"), LOCK_KEY, followup, System.nanoTime(), null, null);
    }

    private static long occurrences(List<String> values, String expected) {
        return values.stream().filter(expected::equals).count();
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    /**
     * 容器终止在单测中只记录调用，不真正执行 docker 命令
     */
    private static class TestableQueueManager extends AgentTaskQueueManager {

        private final List<String> killedTasks = Collections.synchronizedList(new ArrayList<>());
        private int claudeExecutions;
        private boolean lastClaudeFollowup;
        private int failClaudeTimes;

        TestableQueueManager(int maxCliTasks, int maxRunningTasks, int queueCapacity) {
            super(maxCliTasks, maxRunningTasks, queueCapacity);
        }

        @Override
        public void killTaskContainer(String taskId, Process process) {
            killedTasks.add(taskId);
        }

        @Override
        void executeClaudeProcess(TaskContext context) {
            claudeExecutions++;
            lastClaudeFollowup = context.followup();
            if (failClaudeTimes > 0) {
                failClaudeTimes--;
                throw new ServiceException("Claude Code 异常退出 (exitCode=1)");
            }
        }
    }

    private static class RecordingWorkspaceHelper extends NoopWorkspaceHelper {

        private final List<String> writtenPrompts = new ArrayList<>();

        @Override
        public void writeTaskPromptFiles(String taskId, String basePrompt, String metadataBlock) {
            if (metadataBlock != null) {
                writtenPrompts.add(basePrompt + "\n---\n" + metadataBlock);
            } else {
                writtenPrompts.add(basePrompt);
            }
        }

        @Override
        public void writeTaskPrompt(String taskId, String prompt) {
            writtenPrompts.add(prompt);
        }
    }

    /**
     * 前 {@code failTimes} 次落库抛校验失败，之后成功。
     */
    private static class RepairingSqlApplyHelper extends AgentSqlApplyHelper {

        private final int failTimes;
        private int applyCalls;

        RepairingSqlApplyHelper(int failTimes) {
            this.failTimes = failTimes;
        }

        @Override
        public AgentSqlApplyHelper.SqlApplyResult applyRequired(String appKey, String pageCode, String taskId,
                                                                String skillCode, Long pageId) {
            applyCalls++;
            if (applyCalls <= failTimes) {
                throw new ServiceException("数据服务 SQL 校验失败（code=api_x）：分类树关联语法错误：缺少 category_type");
            }
            return new AgentSqlApplyHelper.SqlApplyResult(1, 1, 1, true);
        }
    }

    private static class NoopWorkspaceHelper extends AgentWorkspaceHelper {

        @Override
        public void prepare(String taskId, String skillCode, String pageCategory, String pageCode,
                            String vueSource) {
            // 单测不落盘
        }

        @Override
        public void writeTaskPromptFiles(String taskId, String basePrompt, String metadataBlock) {
            // 单测不落盘
        }

        @Override
        public void writeTaskPrompt(String taskId, String prompt) {
            // 单测不落盘
        }

        @Override
        public void cleanup(String taskId) {
            // 单测不落盘
        }
    }

    private static class NoopSqlApplyHelper extends AgentSqlApplyHelper {

        @Override
        public AgentSqlApplyHelper.SqlApplyResult applyRequired(String appKey, String pageCode, String taskId,
                                                                String skillCode, Long pageId) {
            return new AgentSqlApplyHelper.SqlApplyResult(1, 1, 1, true);
        }
    }

    private static class CapturingSseManager extends AgentTaskSseManager {

        private final List<Integer> stages = new ArrayList<>();
        private final List<String> logs = Collections.synchronizedList(new ArrayList<>());
        private final Map<String, String> completedStatus = new ConcurrentHashMap<>();
        private final Map<String, String> questionIds = new ConcurrentHashMap<>();
        private final List<String> discarded = Collections.synchronizedList(new ArrayList<>());

        List<String> getLogs() {
            return logs;
        }

        @Override
        public void pushLog(String taskId, String logLine) {
            logs.add(logLine);
        }

        @Override
        public void pushProgress(String taskId, int currentStage, int totalStage,
                                 String stageName, int progressPercent, String detail) {
            stages.add(currentStage);
        }

        @Override
        public void pushQuestion(String taskId, String questionId, String question,
                                 String type, List<Object> options, int timeoutSeconds) {
            questionIds.put(taskId, questionId);
        }

        @Override
        public void complete(String taskId, String finalStatus, String errorMessage) {
            completedStatus.put(taskId, finalStatus);
        }

        @Override
        public void discard(String taskId) {
            discarded.add(taskId);
        }
    }

    /**
     * 内存版 Agent Redis：仅实现调度器实际用到的 hash / key 操作与 scan
     */
    private static class FakeRedisTemplate extends RedisTemplate<String, Object> {

        private final Map<String, Map<Object, Object>> hashes = new ConcurrentHashMap<>();
        private final Map<String, Object> values = new ConcurrentHashMap<>();

        private Map<Object, Object> hash(String key) {
            return hashes.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>());
        }

        @Override
        @SuppressWarnings("unchecked")
        public <HK, HV> HashOperations<String, HK, HV> opsForHash() {
            InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
                case "putAll" -> {
                    hash((String) args[0]).putAll((Map<?, ?>) args[1]);
                    yield null;
                }
                case "get" -> hash((String) args[0]).get(args[1]);
                case "hasKey" -> hash((String) args[0]).containsKey(args[1]);
                case "entries" -> new HashMap<>(hash((String) args[0]));
                default -> null;
            };
            return (HashOperations<String, HK, HV>) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[] {HashOperations.class}, handler);
        }

        @Override
        @SuppressWarnings("unchecked")
        public ValueOperations<String, Object> opsForValue() {
            InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
                case "setIfAbsent" -> {
                    String key = (String) args[0];
                    yield values.putIfAbsent(key, args[1]) == null;
                }
                case "getAndDelete" -> values.remove(args[0]);
                default -> null;
            };
            return (ValueOperations<String, Object>) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[] {ValueOperations.class}, handler);
        }

        @Override
        public Boolean hasKey(String key) {
            return hashes.containsKey(key) || values.containsKey(key);
        }

        @Override
        public Boolean delete(String key) {
            boolean hashRemoved = hashes.remove(key) != null;
            boolean valueRemoved = values.remove(key) != null;
            return hashRemoved || valueRemoved;
        }

        @Override
        public Boolean expire(String key, long timeout, TimeUnit unit) {
            return Boolean.TRUE;
        }

        @Override
        public Cursor<String> scan(ScanOptions options) {
            Iterator<String> iterator = new ArrayList<>(hashes.keySet()).iterator();
            InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
                case "hasNext" -> iterator.hasNext();
                case "next" -> iterator.next();
                case "isClosed" -> Boolean.FALSE;
                case "getCursorId", "getPosition" -> 0L;
                default -> null;
            };
            @SuppressWarnings("unchecked")
            Cursor<String> cursor = (Cursor<String>) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[] {Cursor.class}, handler);
            return cursor;
        }
    }

    /**
     * 内存版页面锁脚本执行器：记录 acquire / release / renew 调用便于断言
     */
    private static class FakeStringRedisTemplate extends RedisTemplate<String, String> {

        private final Map<String, String> values = new ConcurrentHashMap<>();
        private final List<String> calls = Collections.synchronizedList(new ArrayList<>());

        FakeStringRedisTemplate() {
        }

        @Override
        public ValueOperations<String, String> opsForValue() {
            return new ValueOperations<String, String>() {
                @Override
                public void set(String key, String value) {
                    values.put(key, value);
                }

                @Override
                public String get(Object key) {
                    return values.get(String.valueOf(key));
                }

                @Override
                public Boolean setIfAbsent(String key, String value) {
                    return values.putIfAbsent(key, value) == null;
                }

                @Override
                public void set(String key, String value, long timeout, TimeUnit unit) {
                    set(key, value);
                }

                @Override
                public Boolean setIfAbsent(String key, String value, long timeout, TimeUnit unit) {
                    return setIfAbsent(key, value);
                }

                @Override
                public Boolean setIfPresent(String key, String value) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Boolean setIfPresent(String key, String value, long timeout, TimeUnit unit) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public void multiSet(Map<? extends String, ? extends String> map) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Boolean multiSetIfAbsent(Map<? extends String, ? extends String> map) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public String getAndDelete(String key) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public String getAndSet(String key, String value) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public List<String> multiGet(Collection<String> keys) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Long increment(String key) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Long increment(String key, long delta) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Double increment(String key, double delta) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Long decrement(String key) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Long decrement(String key, long delta) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Integer append(String key, String value) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public String get(String key, long start, long end) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public void set(String key, String value, long offset) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Long size(String key) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Boolean setBit(String key, long offset, boolean value) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Boolean getBit(String key, long offset) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public List<Long> bitField(String key, org.springframework.data.redis.connection.BitFieldSubCommands subCommands) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public RedisOperations<String, String> getOperations() {
                    return FakeStringRedisTemplate.this;
                }
            };
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T execute(RedisScript<T> script, List<String> keys, Object... args) {
            String body = script.getScriptAsString();
            String key = keys.get(0);
            if (body.contains("'NX'")) {
                calls.add("acquire:" + key);
                if (values.containsKey(key)) {
                    return (T) Long.valueOf(0L);
                }
                values.put(key, String.valueOf(args[0]));
                return (T) Long.valueOf(1L);
            }
            if (body.contains("DEL")) {
                calls.add("release:" + key);
                String holder = values.get(key);
                if (holder != null && holder.equals(String.valueOf(args[0]))) {
                    values.remove(key);
                    return (T) Long.valueOf(1L);
                }
                return (T) Long.valueOf(0L);
            }
            calls.add("renew:" + key);
            return (T) Long.valueOf(1L);
        }

        private long count(String call) {
            synchronized (calls) {
                return calls.stream().filter(call::equals).count();
            }
        }
    }

    private static final class TrackingSqlHelper extends LowcodeSqlHelper {
        private String dataSourceDuringValidate;

        @Override
        public String validateSql(String sql) {
            dataSourceDuringValidate = DynamicDataSourceContextHolder.getDataSourceType();
            return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
        }
    }
}
