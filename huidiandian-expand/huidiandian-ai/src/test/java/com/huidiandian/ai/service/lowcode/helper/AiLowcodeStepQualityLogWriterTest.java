package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.pipeline.StepErrorType;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * AiLowcodeStepQualityLogWriter：成功写入与失败静默。
 */
class AiLowcodeStepQualityLogWriterTest {

    private final AiLowcodeStepQualityLogWriter writer = new AiLowcodeStepQualityLogWriter();
    private final List<AiLowcodeStepQualityLog> inserted = new ArrayList<>();
    private final AtomicInteger failAfter = new AtomicInteger(-1);

    @BeforeEach
    void setUp() throws Exception {
        inserted.clear();
        failAfter.set(-1);
        inject(writer, "qualityLogService", new IAiLowcodeStepQualityLogService() {
            @Override
            public int insert(AiLowcodeStepQualityLog log) {
                if (failAfter.get() == 0) {
                    throw new RuntimeException("db down");
                }
                inserted.add(log);
                return 1;
            }

            @Override
            public java.util.List<com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog> selectList(
                    com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog query) {
                return java.util.List.of();
            }

            @Override
            public List<java.util.Map<String, Object>> aggregateByStepModelPromptVersion(
                    java.util.Date startTime, java.util.Date endTime, String stepId, String model) {
                return List.of();
            }
        });
    }

    @Test
    void recordStepOutcome_persistsFirstAndFinalPass() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId("42");
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "trace-1");

        StepLlmMetrics metrics = new StepLlmMetrics();
        metrics.bindPrompt("320000000000000020", "abc123");
        metrics.accumulate(tokens("deepseek-v4-pro", 10, 20, 30, 100L));

        StepResult<String> ok = StepResult.succeeded(StepResult.STEP_W1, 0, "out");
        ok.setStartedAt(System.currentTimeMillis() - 500);

        writer.recordStepOutcome(ctx, ok, metrics, ok.getStartedAt(), null, null);

        assertEquals(1, inserted.size());
        AiLowcodeStepQualityLog row = inserted.get(0);
        assertEquals("trace-1", row.getTraceId());
        assertEquals(42L, row.getTemplateId());
        assertEquals(StepResult.STEP_W1, row.getStepId());
        assertEquals("320000000000000020", row.getPromptId());
        assertEquals("abc123", row.getPromptVersion());
        assertEquals("deepseek-v4-pro", row.getModel());
        assertEquals(1, row.getFirstPass());
        assertEquals(1, row.getFinalPass());
        assertEquals(0, row.getAttemptCount());
        assertEquals(10, row.getInputTokens());
        assertEquals(20, row.getOutputTokens());
        assertEquals(30, row.getTotalTokens());
        assertEquals(100L, row.getLlmElapsedMs());
        assertEquals("none", row.getErrorType());
    }

    @Test
    void recordStepOutcome_finalFailFirstPassZero() {
        LowcodeConversionContext ctx = new LowcodeConversionContext(new AgentConvertReqVo(), null, "trace-2");
        StepLlmMetrics metrics = new StepLlmMetrics();
        metrics.bindPrompt("320000000000000021", "ver");

        StepResult<String> failed = StepResult.retryableFailed(StepResult.STEP_W2, 2,
                StepErrorType.VALIDATION_ERROR, null, "sql bad");
        failed.setStartedAt(System.currentTimeMillis() - 200);

        writer.recordStepOutcome(ctx, failed, metrics, failed.getStartedAt(), 3, 1);

        assertEquals(1, inserted.size());
        AiLowcodeStepQualityLog row = inserted.get(0);
        assertEquals(0, row.getFirstPass());
        assertEquals(0, row.getFinalPass());
        assertEquals(2, row.getAttemptCount());
        assertEquals("validation_error", row.getErrorType());
        assertEquals(3, row.getGoldenSampleCount());
        assertEquals(1, row.getSchemaLinkingEnabled());
    }

    @Test
    void safeRecord_swallowsException() {
        failAfter.set(0);
        AgentConvertReqVo vo = new AgentConvertReqVo();
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "trace-x");
        StepResult<String> ok = StepResult.succeeded(StepResult.STEP_W3, 0, "vue");
        StepLlmMetrics metrics = new StepLlmMetrics();
        metrics.bindPrompt("p", "v");
        writer.recordStepOutcome(ctx, ok, metrics, System.currentTimeMillis(), null, null);
        assertTrue(inserted.isEmpty());
    }

    private static com.huidiandian.ai.adapter.AiGenerationResult tokens(String model, int in, int out, int total,
            long elapsed) {
        com.huidiandian.ai.adapter.AiGenerationResult r = new com.huidiandian.ai.adapter.AiGenerationResult();
        r.setModel(model);
        r.setInputTokens(in);
        r.setOutputTokens(out);
        r.setTotalTokens(total);
        r.setElapsedMs(elapsed);
        r.setContent("x");
        return r;
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
