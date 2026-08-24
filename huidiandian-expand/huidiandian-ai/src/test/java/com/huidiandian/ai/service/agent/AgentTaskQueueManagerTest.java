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
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.script.RedisScript;

import com.huidiandian.ai.service.agent.helper.AgentSqlApplyHelper;
import com.huidiandian.ai.service.agent.helper.AgentWorkspaceHelper;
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
    }

    @Test
    void followupUsesResumeOnly() {
        List<String> command = manager.buildClaudeCommand(context(true));

        assertTrue(command.contains("--resume"));
        assertFalse(command.contains("--session-id"));
        assertEquals(1, occurrences(command, "--resume"));
    }

    @Test
    void longPromptIsPassedViaWorkspaceFileNotArgv() {
        String longPrompt = "需求".repeat(AgentTaskQueueManager.MAX_CLI_PROMPT_CHARS / 2 + 1);
        AgentTaskQueueManager.TaskContext context = new AgentTaskQueueManager.TaskContext(
                TASK_ID, SESSION_ID, "main", 100L, "demo_page", "vue-page-optimize-online",
                longPrompt, List.of(), LOCK_KEY, false, System.nanoTime(), "lc_tzgg", "<template/>");
        List<String> command = manager.buildClaudeCommand(context);
        int promptIndex = command.indexOf("-p") + 1;
        String cliPrompt = command.get(promptIndex);
        assertTrue(cliPrompt.contains(AgentTaskQueueManager.TASK_PROMPT_FILE));
        assertTrue(cliPrompt.length() < 500);
        assertFalse(cliPrompt.contains(longPrompt.substring(0, 20)));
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
        assertEquals("[工具] 调用 Bash: 列出工作区文件 → ls -la /workspace", sseManager.logs.get(0));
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
                "请执行任务", List.of("LcDemo"), LOCK_KEY, followup, System.nanoTime(), null, null);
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

        TestableQueueManager(int maxCliTasks, int maxRunningTasks, int queueCapacity) {
            super(maxCliTasks, maxRunningTasks, queueCapacity);
        }

        @Override
        public void killTaskContainer(String taskId, Process process) {
            killedTasks.add(taskId);
        }
    }

    private static class NoopWorkspaceHelper extends AgentWorkspaceHelper {

        @Override
        public void prepare(String taskId, String skillCode, String pageCategory, String pageCode,
                            String vueSource) {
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
        public int applyRequired(String appKey, String pageCode, String taskId, String skillCode, Long pageId) {
            return 1;
        }
    }

    private static class CapturingSseManager extends AgentTaskSseManager {

        private final List<Integer> stages = new ArrayList<>();
        private final List<String> logs = Collections.synchronizedList(new ArrayList<>());
        private final Map<String, String> completedStatus = new ConcurrentHashMap<>();
        private final Map<String, String> questionIds = new ConcurrentHashMap<>();
        private final List<String> discarded = Collections.synchronizedList(new ArrayList<>());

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

        private final List<String> calls = Collections.synchronizedList(new ArrayList<>());

        @Override
        @SuppressWarnings("unchecked")
        public <T> T execute(RedisScript<T> script, List<String> keys, Object... args) {
            String body = script.getScriptAsString();
            String operation = body.contains("'NX'") ? "acquire"
                    : body.contains("DEL") ? "release" : "renew";
            calls.add(operation + ":" + keys.get(0));
            return (T) Long.valueOf(1L);
        }

        private long count(String call) {
            synchronized (calls) {
                return calls.stream().filter(call::equals).count();
            }
        }
    }
}
