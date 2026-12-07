package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;
import com.huidiandian.lowcode.mapper.AiLowcodeStepQualityLogMapper;

/**
 * AiLowcodeStepQualityLogServiceImpl：insert 默认值、列表与聚合查询。
 */
class AiLowcodeStepQualityLogServiceImplTest {

    private final AiLowcodeStepQualityLogServiceImpl service = new AiLowcodeStepQualityLogServiceImpl();
    private final List<AiLowcodeStepQualityLog> inserted = new ArrayList<>();
    private List<AiLowcodeStepQualityLog> listResult = List.of();
    private List<Map<String, Object>> aggregateResult = List.of();
    private List<Long> elapsedSamples = List.of();

    @BeforeEach
    void setUp() throws Exception {
        inserted.clear();
        listResult = List.of();
        aggregateResult = List.of();
        elapsedSamples = List.of();
        inject(service, "aiLowcodeStepQualityLogMapper", new AiLowcodeStepQualityLogMapper() {
            @Override
            public int insert(AiLowcodeStepQualityLog log) {
                inserted.add(log);
                return 1;
            }

            @Override
            public List<AiLowcodeStepQualityLog> selectList(AiLowcodeStepQualityLog query) {
                return listResult;
            }

            @Override
            public List<Map<String, Object>> selectAggregateByStepModelPromptVersion(Date startTime, Date endTime,
                    String stepId, String model) {
                return aggregateResult;
            }

            @Override
            public List<Long> selectStepElapsedSamples(Date startTime, Date endTime, String stepId, String model,
                    String promptVersion) {
                return elapsedSamples;
            }
        });
    }

    @Test
    void insert_fillsDefaults() {
        AiLowcodeStepQualityLog log = new AiLowcodeStepQualityLog();
        log.setTraceId("t1");
        log.setStepId("W1");
        int rows = service.insert(log);
        assertEquals(1, rows);
        assertNotNull(inserted.get(0).getId());
        assertNotNull(inserted.get(0).getCreateTime());
        assertEquals(0, inserted.get(0).getFirstPass());
        assertEquals(0, inserted.get(0).getFinalPass());
        assertEquals(0, inserted.get(0).getAttemptCount());
    }

    @Test
    void aggregateByStepModelPromptVersion_requiresTimeRangeAndEnrichesRates() {
        assertTrue(service.aggregateByStepModelPromptVersion(null, new Date(), null, null).isEmpty());
        Map<String, Object> row = new HashMap<>();
        row.put("stepId", "W2");
        row.put("model", "deepseek");
        row.put("promptVersion", "abc");
        row.put("totalCount", 10);
        row.put("firstPassCount", 4);
        row.put("finalPassCount", 8);
        aggregateResult = List.of(row);
        elapsedSamples = List.of(100L, 200L, 300L, 400L);
        List<Map<String, Object>> rows = service.aggregateByStepModelPromptVersion(new Date(0), new Date(), "W2", null);
        assertEquals(1, rows.size());
        assertEquals("W2", rows.get(0).get("stepId"));
        assertEquals(0.4d, (Double) rows.get(0).get("firstPassRate"), 0.0001d);
        assertEquals(0.8d, (Double) rows.get(0).get("finalPassRate"), 0.0001d);
        assertNotNull(rows.get(0).get("p50StepElapsedMs"));
        assertNotNull(rows.get(0).get("p95StepElapsedMs"));
    }

    @Test
    void percentile_basic() {
        assertEquals(200L, AiLowcodeStepQualityLogServiceImpl.percentile(List.of(100L, 200L, 300L), 0.50d));
        assertEquals(300L, AiLowcodeStepQualityLogServiceImpl.percentile(List.of(100L, 200L, 300L), 0.95d));
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
