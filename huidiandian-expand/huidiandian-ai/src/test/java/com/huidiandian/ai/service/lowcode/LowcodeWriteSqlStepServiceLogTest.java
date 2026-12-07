package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.AiSqlGenLogWriter;
import com.huidiandian.ai.service.lowcode.helper.GoldenSqlSelectorHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeModelTableRegistry;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSchemaFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSchemaLinkingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteSqlContractHelper;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;
import com.huidiandian.lowcode.service.IAiSqlGenLogService;

/**
 * W2 成功/最终失败写日志；Golden SQL 有/无样本时的 Prompt 注入行为。
 */
class LowcodeWriteSqlStepServiceLogTest {

    private final LowcodeWriteSqlStepService stepService = new LowcodeWriteSqlStepService();
    private final List<AiSqlGenLog> logs = new ArrayList<>();
    private final AtomicInteger llmHits = new AtomicInteger();
    private final AtomicReference<String> lastUserPrompt = new AtomicReference<>();
    private final List<AiSqlGenLog> goldenRows = new ArrayList<>();
    private boolean forceSqlFail;
    private boolean throwOnGoldenQuery;

    @BeforeEach
    void setUp() throws Exception {
        logs.clear();
        goldenRows.clear();
        llmHits.set(0);
        lastUserPrompt.set(null);
        forceSqlFail = false;
        throwOnGoldenQuery = false;

        LowcodeAgentProperties props = new LowcodeAgentProperties();
        props.getWrite().setSchemaLinkingEnabled(false);
        props.getLlm().setMaxRetry(0);

        LowcodeAgentRetryPolicy retryPolicy = new LowcodeAgentRetryPolicy();
        inject(retryPolicy, "agentProperties", props);

        IAiSqlGenLogService logService = new IAiSqlGenLogService() {
            @Override
            public int insert(AiSqlGenLog log) {
                logs.add(log);
                return 1;
            }

            @Override
            public List<AiSqlGenLog> selectReviewList(AiSqlGenLog query) {
                return List.of();
            }

            @Override
            public List<AiSqlGenLog> selectAcceptedGoldenCandidates(String tableName, String dbDialect,
                    String schemaFingerprint, int limit) {
                if (throwOnGoldenQuery) {
                    throw new RuntimeException("golden query down");
                }
                return new ArrayList<>(goldenRows);
            }

            @Override
            public int updateReviewStatus(Long id, String reviewStatus, String reviewBy) {
                return 0;
            }
        };

        AiSqlGenLogWriter writer = new AiSqlGenLogWriter();
        inject(writer, "aiSqlGenLogService", logService);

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

        GoldenSqlSelectorHelper goldenHelper = new GoldenSqlSelectorHelper();
        inject(goldenHelper, "aiSqlGenLogService", logService);

        inject(stepService, "sseHelper", new LowcodeAgentSseHelper());
        inject(stepService, "promptService", promptServiceProxy());
        inject(stepService, "agentLlmClient", llmClientStub());
        inject(stepService, "retryPolicy", retryPolicy);
        LowcodeAgentPromptFactory promptFactory = new LowcodeAgentPromptFactory();
        inject(promptFactory, "promptVarsUtil", new com.huidiandian.ai.util.PromptVarsUtil());
        inject(stepService, "promptFactory", promptFactory);
        inject(stepService, "analysisValidator", new LowcodeAnalysisValidator());
        inject(stepService, "sqlContractHelper", contractHelperStub());
        inject(stepService, "sqlHelper", new LowcodeSqlHelper() {
            @Override
            public String autoFixSql(String sql, SysLcPageSource source) {
                return sql;
            }
        });
        inject(stepService, "schemaLinkingHelper", new LowcodeSchemaLinkingHelper());
        inject(stepService, "agentProperties", props);
        inject(stepService, "aiSqlGenLogWriter", writer);
        inject(stepService, "goldenSqlSelectorHelper", goldenHelper);
        inject(stepService, "schemaFingerprintHelper", fpHelper);
        inject(stepService, "artifactFingerprintHelper", new LowcodeArtifactFingerprintHelper());

        LowcodePromptVersionHelper versionHelper = new LowcodePromptVersionHelper();
        inject(versionHelper, "promptService", promptServiceProxy());
        inject(stepService, "promptVersionHelper", versionHelper);

        AiLowcodeStepQualityLogWriter qualityWriter = new AiLowcodeStepQualityLogWriter();
        inject(qualityWriter, "qualityLogService", new IAiLowcodeStepQualityLogService() {
            @Override
            public int insert(com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog log) {
                return 1;
            }

            @Override
            public java.util.List<com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog> selectList(
                    com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog query) {
                return java.util.List.of();
            }

            @Override
            public java.util.List<java.util.Map<String, Object>> aggregateByStepModelPromptVersion(
                    java.util.Date startTime, java.util.Date endTime, String stepId, String model) {
                return java.util.List.of();
            }
        });
        inject(stepService, "stepQualityLogWriter", qualityWriter);
    }

    @Test
    void runAsStep_success_writesFinalPassOnePending() {
        forceSqlFail = false;
        LowcodeConversionContext ctx = buildCtx();
        StepResult<String> result = stepService.runAsStep(ctx, "{}");
        assertTrue(result.isSucceeded());
        assertEquals(1, logs.size());
        assertEquals(1, logs.get(0).getFinalPass());
        assertEquals("api_stats_overview", logs.get(0).getServiceCode());
        assertEquals("none", logs.get(0).getErrorType());
        assertEquals("lc_progress", logs.get(0).getTableName());
        assertEquals(AiSqlGenLog.REVIEW_PENDING, logs.get(0).getReviewStatus());
        assertEquals("mysql", logs.get(0).getDbDialect());
        assertFalse(logs.get(0).getSchemaFingerprint() == null
                || logs.get(0).getSchemaFingerprint().isEmpty());
        assertTrue(llmHits.get() >= 1);
        assertFalse(lastUserPrompt.get().contains("Golden SQL"));
    }

    @Test
    void runAsStep_finalFail_writesFinalPassZero() {
        forceSqlFail = true;
        LowcodeConversionContext ctx = buildCtx();
        StepResult<String> result = stepService.runAsStep(ctx, "{}");
        assertFalse(result.isSucceeded());
        assertEquals(1, logs.size());
        assertEquals(0, logs.get(0).getFinalPass());
        assertEquals("api_stats_overview", logs.get(0).getServiceCode());
        assertEquals("column_not_exist", logs.get(0).getErrorType());
        assertEquals(AiSqlGenLog.REVIEW_PENDING, logs.get(0).getReviewStatus());
    }

    @Test
    void runAsStep_injectsGoldenWhenAcceptedSampleExists() {
        AiSqlGenLog golden = new AiSqlGenLog();
        golden.setSqlText("SELECT COUNT(1) AS totalCount FROM lc_progress WHERE status = 'done'");
        golden.setReviewStatus(AiSqlGenLog.REVIEW_ACCEPTED);
        golden.setFinalPass(1);
        golden.setRetryCount(0);
        // Java 侧二次门禁要求 fingerprint 非空（Mapper 结果不可盲信）
        golden.setSchemaFingerprint("fp-required");
        goldenRows.add(golden);

        LowcodeConversionContext ctx = buildCtx();
        StepResult<String> result = stepService.runAsStep(ctx, "{}");
        assertTrue(result.isSucceeded());
        String prompt = lastUserPrompt.get();
        assertTrue(prompt.contains("Golden SQL 只读参考"));
        // 数字常量脱敏后 COUNT(1) → COUNT(0)
        assertTrue(prompt.contains("SELECT COUNT(0) AS totalCount FROM lc_progress"));
        assertFalse(prompt.contains("'done'"));
        assertTrue(prompt.contains("'?'"));
    }

    @Test
    void runAsStep_noGoldenWhenPendingOnlyAndQueryFailureDegrades() {
        AiSqlGenLog pending = new AiSqlGenLog();
        pending.setSqlText("SELECT 1 AS totalCount FROM lc_progress");
        pending.setReviewStatus(AiSqlGenLog.REVIEW_PENDING);
        // mapper 层本就不会返回 pending；此处模拟“服务返回空”
        goldenRows.clear();

        LowcodeConversionContext ctx = buildCtx();
        assertTrue(stepService.runAsStep(ctx, "{}").isSucceeded());
        assertFalse(lastUserPrompt.get().contains("Golden SQL"));

        throwOnGoldenQuery = true;
        lastUserPrompt.set(null);
        assertTrue(stepService.runAsStep(buildCtx(), "{}").isSucceeded());
        assertFalse(lastUserPrompt.get().contains("Golden SQL"));
    }

    private LowcodeConversionContext buildCtx() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId("1001");
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "sess-w2");
        SysLcPageSource source = new SysLcPageSource();
        source.setId(1001L);
        source.setModelTableName("lc_progress");
        ctx.setSource(source);
        JSONObject mapping = new JSONObject();
        mapping.put("tableName", "lc_progress");
        mapping.put("services", List.of(Map.of(
                "serviceCode", "api_stats_overview",
                "valueKeys", List.of("totalCount"))));
        MappingPlan plan = new MappingPlan();
        plan.setMappingJson(mapping);
        plan.setOutputDigest(new LowcodeArtifactFingerprintHelper().digest(mapping));
        ctx.getArtifactStore().setMappingPlan(plan);
        return ctx;
    }

    private IPromptService promptServiceProxy() {
        return (IPromptService) Proxy.newProxyInstance(
                IPromptService.class.getClassLoader(),
                new Class<?>[] {IPromptService.class},
                (proxy, method, args) -> {
                    if ("prompt".equals(method.getName())) {
                        return "base-prompt";
                    }
                    Class<?> rt = method.getReturnType();
                    if (rt == boolean.class) {
                        return false;
                    }
                    if (rt == int.class || rt == long.class) {
                        return 0;
                    }
                    return null;
                });
    }

    private LowcodeAgentLlmClient llmClientStub() {
        return new LowcodeAgentLlmClient() {
            @Override
            public String generate(String step, String system, String user, int retry) {
                return generateMeasured(step, system, user, retry).getContent();
            }

            @Override
            public AiGenerationResult generateMeasured(String step, String system, String user, int retry) {
                llmHits.incrementAndGet();
                lastUserPrompt.set(user);
                AiGenerationResult result = new AiGenerationResult();
                result.setContent("<sql_block>\n-- service: api_stats_overview\n"
                        + "SELECT COUNT(1) AS totalCount FROM lc_progress;\n</sql_block>");
                result.setModel("stub-model");
                return result;
            }
        };
    }

    private LowcodeWriteSqlContractHelper contractHelperStub() {
        return new LowcodeWriteSqlContractHelper() {
            @Override
            public List<PlannedServiceSpec> collectPlannedServices(JSONObject mappingJson) {
                PlannedServiceSpec spec = new PlannedServiceSpec("api_stats_overview");
                spec.addExpectedKey("totalCount");
                return List.of(spec);
            }

            @Override
            public LinkedHashMap<String, String> parseServiceSqlMap(String sqlDesign) {
                LinkedHashMap<String, String> map = new LinkedHashMap<>();
                map.put("api_stats_overview", "SELECT COUNT(1) AS totalCount FROM lc_progress");
                return map;
            }

            @Override
            public String assembleSqlBlock(Map<String, String> serviceSqlMap) {
                return "<sql_block>\n-- service: api_stats_overview\n"
                        + "SELECT COUNT(1) AS totalCount FROM lc_progress;\n</sql_block>";
            }

            @Override
            public ValidationResult validateServiceBatch(List<PlannedServiceSpec> planned,
                    Map<String, String> actualSqlMap, SysLcPageSource source) {
                return forceSqlFail ? failResult() : ValidationResult.ok();
            }

            @Override
            public ValidationResult validateSingleService(PlannedServiceSpec spec, String sql,
                    SysLcPageSource source) {
                return forceSqlFail ? failResult() : ValidationResult.ok();
            }

            @Override
            public String buildFailedCodesHint(List<PlannedServiceSpec> planned,
                    ValidationResult validation, Map<String, String> failedSql) {
                return "retry-hint";
            }
        };
    }

    private static ValidationResult failResult() {
        return ValidationResult.fail(List.of(
                ValidationIssue.of("SQL_VALIDATION_FAILED", "services[api_stats_overview].sql",
                        "物理列校验失败：表 lc_progress 不存在以下列：fake",
                        "只修正该服务 SQL")));
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
