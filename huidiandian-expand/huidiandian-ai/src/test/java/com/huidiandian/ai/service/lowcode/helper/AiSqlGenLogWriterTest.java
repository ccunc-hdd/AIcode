package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.SqlArtifact;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiSqlGenLogService;

/**
 * AiSqlGenLogWriter：成功写入、方言/指纹/pending 与吞异常。
 */
class AiSqlGenLogWriterTest {

    private final AiSqlGenLogWriter writer = new AiSqlGenLogWriter();
    private final List<AiSqlGenLog> inserted = new ArrayList<>();
    private final AtomicInteger failAfter = new AtomicInteger(-1);

    @BeforeEach
    void setUp() throws Exception {
        inserted.clear();
        failAfter.set(-1);
        inject(writer, "aiSqlGenLogService", new IAiSqlGenLogService() {
            @Override
            public int insert(AiSqlGenLog log) {
                if (failAfter.get() == 0) {
                    throw new RuntimeException("db down");
                }
                if (failAfter.get() > 0) {
                    failAfter.decrementAndGet();
                }
                inserted.add(log);
                return 1;
            }

            @Override
            public List<AiSqlGenLog> selectReviewList(AiSqlGenLog query) {
                return List.of();
            }

            @Override
            public List<AiSqlGenLog> selectAcceptedGoldenCandidates(String tableName, String dbDialect,
                    String schemaFingerprint, int limit) {
                return List.of();
            }

            @Override
            public int updateReviewStatus(Long id, String reviewStatus, String reviewBy) {
                return 0;
            }
        });
        LowcodeSchemaFingerprintHelper fpHelper = new LowcodeSchemaFingerprintHelper();
        inject(fpHelper, "modelTableRegistry", new LowcodeModelTableRegistry() {
            @Override
            public Set<String> loadTableColumnsByName(String tableName) {
                if ("lc_progress".equals(tableName)) {
                    return Set.of("id", "name", "status");
                }
                return Set.of();
            }
        });
        inject(writer, "schemaFingerprintHelper", fpHelper);
    }

    @Test
    void safeInsert_persistsPendingDialectAndFingerprint() {
        boolean ok = writer.safeInsert(10L, "api_stats_x", "lc_progress",
                AiSqlGenErrorTypeClassifier.NONE, "SELECT 1 AS c", null, null, 0, 1,
                "mysql", "fp-test");
        assertTrue(ok);
        assertEquals(1, inserted.size());
        AiSqlGenLog row = inserted.get(0);
        assertEquals(10L, row.getTemplateId());
        assertEquals("api_stats_x", row.getServiceCode());
        assertEquals("lc_progress", row.getTableName());
        assertEquals(AiSqlGenErrorTypeClassifier.NONE, row.getErrorType());
        assertEquals(1, row.getFinalPass());
        assertEquals(0, row.getRetryCount());
        assertEquals(AiSqlGenLog.REVIEW_PENDING, row.getReviewStatus());
        assertEquals("mysql", row.getDbDialect());
        assertEquals("fp-test", row.getSchemaFingerprint());
    }

    @Test
    void safeInsert_swallowsException() {
        failAfter.set(0);
        boolean ok = writer.safeInsert(1L, "api_x", "t", "unknown", "SELECT 1", "err", null, 2, 0);
        assertFalse(ok);
        assertTrue(inserted.isEmpty());
    }

    @Test
    void recordW2Outcomes_writesPassAndFailWithFingerprint() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId("99");
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "sess");
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_progress");
        ctx.setSource(source);
        JSONObject mapping = new JSONObject();
        mapping.put("tableName", "lc_progress");
        MappingPlan plan = new MappingPlan();
        plan.setMappingJson(mapping);
        ctx.getArtifactStore().setMappingPlan(plan);

        SqlArtifact okArt = new SqlArtifact("api_stats_ok", "SELECT COUNT(1) AS c FROM lc_progress");
        okArt.setValidated(true);
        ctx.getArtifactStore().putSqlArtifact(okArt);

        SqlArtifact badArt = new SqlArtifact("api_stats_bad", "SELECT t.fake FROM lc_progress t");
        badArt.setValidated(false);
        badArt.setValidationSummary("物理列校验失败：表 lc_progress 不存在以下列：fake");
        ctx.getArtifactStore().putSqlArtifact(badArt);

        List<PlannedServiceSpec> planned = List.of(
                new PlannedServiceSpec("api_stats_ok"),
                new PlannedServiceSpec("api_stats_bad"));
        writer.recordW2Outcomes(ctx, planned, 2);

        assertEquals(2, inserted.size());
        AiSqlGenLog pass = inserted.stream()
                .filter(r -> "api_stats_ok".equals(r.getServiceCode())).findFirst().orElse(null);
        AiSqlGenLog fail = inserted.stream()
                .filter(r -> "api_stats_bad".equals(r.getServiceCode())).findFirst().orElse(null);
        assertNotNull(pass);
        assertNotNull(fail);
        assertEquals(1, pass.getFinalPass());
        assertEquals(AiSqlGenErrorTypeClassifier.NONE, pass.getErrorType());
        assertEquals(0, fail.getFinalPass());
        assertEquals(AiSqlGenErrorTypeClassifier.COLUMN_NOT_EXIST, fail.getErrorType());
        assertEquals("lc_progress", pass.getTableName());
        assertEquals(99L, pass.getTemplateId());
        assertEquals(2, fail.getRetryCount());
        assertEquals(AiSqlGenLog.REVIEW_PENDING, pass.getReviewStatus());
        assertEquals(AiSqlGenLog.REVIEW_PENDING, fail.getReviewStatus());
        assertEquals("mysql", pass.getDbDialect());
        String expectedFp = LowcodeSchemaFingerprintHelper.fingerprint(
                Map.of("lc_progress", Set.of("id", "name", "status")));
        assertEquals(expectedFp, pass.getSchemaFingerprint());
        assertEquals(expectedFp, fail.getSchemaFingerprint());
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
