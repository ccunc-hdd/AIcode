package com.huidiandian.ai.service.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;

/**
 * Agent SSE JSON 事件协议测试。
 *
 * @author huidiandian
 */
class AgentTaskSseManagerTest {

    private static final String TASK_ID = "0a1b2c3d-4e5f-4678-8abc-0123456789ab";

    private final AgentTaskSseManager manager = new AgentTaskSseManager();

    @AfterEach
    void tearDown() {
        manager.destroy();
    }

    @Test
    void buffersProgressAndQuestionAsJsonEvents() throws Exception {
        manager.pushProgress(TASK_ID, 2, 6, "数据模型扫描", 30, "扫描中");
        manager.pushQuestion(TASK_ID, "12345678-1234-4567-8abc-1234567890ab",
                "请选择", "select", List.of("A", "B"), 300);

        List<?> events = eventBuffer().get(TASK_ID);
        assertEquals(2, events.size());
        assertEquals("progress", invokeRecordAccessor(events.get(0), "name"));
        JSONObject progress = JSONObject.parseObject(
                String.valueOf(invokeRecordAccessor(events.get(0), "data")));
        assertEquals(2, progress.getIntValue("currentStage"));
        assertEquals(30, progress.getIntValue("progressPercent"));

        assertEquals("question", invokeRecordAccessor(events.get(1), "name"));
        JSONObject question = JSONObject.parseObject(
                String.valueOf(invokeRecordAccessor(events.get(1), "data")));
        assertEquals("select", question.getString("type"));
        assertEquals(2, question.getJSONArray("options").size());
    }

    @Test
    void pushQuestionReplacesPreviousQuestionInBuffer() throws Exception {
        manager.pushQuestion(TASK_ID, "12345678-1234-4567-8abc-1234567890ab",
                "第一问", "select", List.of("A"), 300);
        manager.pushQuestion(TASK_ID, "22345678-1234-4567-8abc-1234567890ab",
                "第二问", "select", List.of("B"), 300);

        List<?> events = eventBuffer().get(TASK_ID);
        long questionCount = 0;
        Object lastQuestion = null;
        for (Object event : events) {
            if ("question".equals(invokeRecordAccessor(event, "name"))) {
                questionCount++;
                lastQuestion = event;
            }
        }
        assertEquals(1, questionCount);
        JSONObject question = JSONObject.parseObject(
                String.valueOf(invokeRecordAccessor(lastQuestion, "data")));
        assertEquals("第二问", question.getString("question"));
    }

    @Test
    void clearQuestionDropsBufferedQuestion() throws Exception {
        manager.pushQuestion(TASK_ID, "12345678-1234-4567-8abc-1234567890ab",
                "请选择", "select", List.of("A"), 300);
        manager.clearQuestion(TASK_ID, "12345678-1234-4567-8abc-1234567890ab");

        List<?> events = eventBuffer().getOrDefault(TASK_ID, List.of());
        for (Object event : events) {
            assertFalse("question".equals(invokeRecordAccessor(event, "name")));
        }
        assertEquals("questionCleared", invokeRecordAccessor(events.get(events.size() - 1), "name"));
    }

    @Test
    void storesDoneAsJsonWithFailureReason() throws Exception {
        manager.complete(TASK_ID, "FAILED", "执行失败");

        String payload = completedPayload().get(TASK_ID);
        JSONObject done = JSONObject.parseObject(payload);
        assertEquals("FAILED", done.getString("status"));
        assertEquals("执行失败", done.getString("errorMessage"));
        assertTrue(eventBuffer().getOrDefault(TASK_ID, List.of()).isEmpty());
    }

    @Test
    void rejectsLatePushAfterComplete() throws Exception {
        manager.pushLog(TASK_ID, "运行中日志");
        manager.complete(TASK_ID, "SUCCESS", null);

        // 模拟 CLI 日志线程 join 超时后才吐出的迟到输出
        manager.pushLog(TASK_ID, "迟到日志");
        manager.pushProgress(TASK_ID, 5, 6, "落库与验证", 85, "迟到进度");

        // 终态前的事件保留给晚到订阅者补放，终态后的迟到事件必须被丢弃
        assertEquals(1, eventBuffer().getOrDefault(TASK_ID, List.of()).size());
        assertTrue(tombstones().containsKey(TASK_ID));
    }

    @Test
    void rejectsLatePushAfterDiscard() throws Exception {
        manager.pushLog(TASK_ID, "运行中日志");
        manager.discard(TASK_ID);

        manager.pushLog(TASK_ID, "迟到日志");

        assertFalse(eventBuffer().containsKey(TASK_ID));
        assertTrue(tombstones().containsKey(TASK_ID));
    }

    @Test
    void evictsOnlyExpiredTombstones() throws Exception {
        manager.complete(TASK_ID, "SUCCESS", null);

        manager.evictExpiredTombstones();
        assertTrue(tombstones().containsKey(TASK_ID), "未到期的墓碑必须保留");

        tombstones().put(TASK_ID, System.currentTimeMillis() - 1);
        manager.evictExpiredTombstones();
        assertFalse(tombstones().containsKey(TASK_ID));
    }

    @SuppressWarnings("unchecked")
    private Map<String, List<?>> eventBuffer() throws Exception {
        Field field = AgentTaskSseManager.class.getDeclaredField("eventBuffers");
        field.setAccessible(true);
        return (Map<String, List<?>>) field.get(manager);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> completedPayload() throws Exception {
        Field field = AgentTaskSseManager.class.getDeclaredField("completedPayload");
        field.setAccessible(true);
        return (Map<String, String>) field.get(manager);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Long> tombstones() throws Exception {
        Field field = AgentTaskSseManager.class.getDeclaredField("tombstones");
        field.setAccessible(true);
        return (Map<String, Long>) field.get(manager);
    }

    private Object invokeRecordAccessor(Object record, String methodName) throws Exception {
        Method method = record.getClass().getDeclaredMethod(methodName);
        method.setAccessible(true);
        return method.invoke(record);
    }
}
