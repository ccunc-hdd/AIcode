package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.AiSqlGenLogWriter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSchemaLinkingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteSqlContractHelper;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.SqlArtifact;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.ai.service.lowcode.pipeline.VueArtifact;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * W2 指纹复用、契约失效、字段映射合并与用户确认回写。
 */
class LowcodeWriteSqlStepServiceFingerprintTest {

    private final LowcodeWriteSqlStepService stepService = new LowcodeWriteSqlStepService();
    private final LowcodeArtifactFingerprintHelper fingerprintHelper = new LowcodeArtifactFingerprintHelper();
    private final AtomicInteger llmHits = new AtomicInteger();
    private int llmRound;
    private boolean failServiceB;

    @BeforeEach
    void setUp() throws Exception {
        llmHits.set(0);
        llmRound = 0;
        failServiceB = false;

        LowcodeAgentProperties props = new LowcodeAgentProperties();
        props.getWrite().setSchemaLinkingEnabled(false);
        props.getLlm().setMaxRetry(2);

        LowcodeAgentRetryPolicy retryPolicy = new LowcodeAgentRetryPolicy();
        inject(retryPolicy, "agentProperties", props);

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
        inject(stepService, "aiSqlGenLogWriter", new AiSqlGenLogWriter());
        inject(stepService, "goldenSqlSelectorHelper", null);
        inject(stepService, "schemaFingerprintHelper", null);
        inject(stepService, "artifactFingerprintHelper", fingerprintHelper);

        LowcodePromptVersionHelper versionHelper = new LowcodePromptVersionHelper();
        inject(versionHelper, "promptService", promptServiceProxy());
        inject(stepService, "promptVersionHelper", versionHelper);

        AiLowcodeStepQualityLogWriter qualityWriter = new AiLowcodeStepQualityLogWriter();
        inject(qualityWriter, "qualityLogService", noopQualityService());
        inject(stepService, "stepQualityLogWriter", qualityWriter);
    }

    @Test
    void runAsStep_reusesPassedServiceWhenPeerFailsRetry() {
        failServiceB = true;
        LowcodeConversionContext ctx = buildCtx();
        StepResult<String> result = stepService.runAsStep(ctx, w1Text());
        assertTrue(result.isSucceeded());
        assertEquals(2, llmHits.get());
        SqlArtifact a = ctx.getArtifactStore().getSqlArtifact("api_stats_a");
        SqlArtifact b = ctx.getArtifactStore().getSqlArtifact("api_stats_b");
        assertTrue(a.isValidated());
        assertTrue(b.isValidated());
        assertTrue(LowcodeArtifactFingerprintHelper.isValidDigest(a.getProducerInputDigest()));
        assertTrue(LowcodeArtifactFingerprintHelper.isValidDigest(a.getOutputDigest()));
        assertEquals("SELECT 1 AS totalA FROM lc_progress", a.getSql());
    }

    @Test
    void runAsStep_mergesFieldMappingsAcrossRetries() {
        failServiceB = true;
        LowcodeConversionContext ctx = buildCtx();
        StepResult<String> result = stepService.runAsStep(ctx, w1Text());
        assertTrue(result.isSucceeded());
        assertTrue(result.getOutput().contains("\"alias\":\"totalA\""));
        assertTrue(result.getOutput().contains("\"alias\":\"totalB\""));
    }

    @Test
    void refreshAfterUserConfirm_rejectsInvalidSqlAndInvalidatesVueOnChange() {
        LowcodeConversionContext ctx = buildCtx();
        VueArtifact oldVue = new VueArtifact("<template>old</template>");
        oldVue.setCompilePassed(true);
        oldVue.setProducerInputDigest("v1:" + "a".repeat(64));
        oldVue.setOutputDigest("v1:" + "b".repeat(64));
        ctx.getArtifactStore().setVueArtifact(oldVue);

        StepResult<String> rejected = stepService.refreshAfterUserConfirm(ctx, w1Text(),
                "<sql_block>\n-- service: api_stats_a\nSELECT bad AS totalA;\n"
                        + "-- service: api_stats_b\nSELECT bad AS totalB;\n</sql_block>");
        assertFalse(rejected.isSucceeded());
        assertNotNull(ctx.getArtifactStore().getVueArtifact());

        String validSql = "<sql_block>\n-- service: api_stats_a\nSELECT 1 AS totalA FROM lc_progress;\n"
                + "-- service: api_stats_b\nSELECT 2 AS totalB FROM lc_progress;\n</sql_block>";
        StepResult<String> accepted = stepService.refreshAfterUserConfirm(ctx, w1Text(), validSql);
        assertTrue(accepted.isSucceeded());
        assertTrue(LowcodeArtifactFingerprintHelper.isValidDigest(
                ctx.getArtifactStore().getSqlArtifact("api_stats_a").getOutputDigest()));
        assertNull(ctx.getArtifactStore().getVueArtifact());
    }

    private LowcodeConversionContext buildCtx() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId("1001");
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "sess-fp");
        SysLcPageSource source = new SysLcPageSource();
        source.setId(1001L);
        source.setModelTableName("lc_progress");
        ctx.setSource(source);

        JSONObject mapping = new JSONObject();
        mapping.put("tableName", "lc_progress");
        JSONArray services = new JSONArray();
        services.add(new JSONObject(Map.of(
                "serviceCode", "api_stats_a",
                "valueKeys", List.of("totalA"))));
        services.add(new JSONObject(Map.of(
                "serviceCode", "api_stats_b",
                "valueKeys", List.of("totalB"))));
        mapping.put("services", services);

        MappingPlan plan = new MappingPlan(w1Text(), mapping);
        plan.setOutputDigest(fingerprintHelper.digest(mapping));
        ctx.getArtifactStore().setMappingPlan(plan);
        return ctx;
    }

    private String w1Text() {
        return "<mapping_json>{\"tableName\":\"lc_progress\"}</mapping_json>";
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
                llmRound++;
                AiGenerationResult result = new AiGenerationResult();
                if (llmRound == 1) {
                    result.setContent("<sql_block>\n-- service: api_stats_a\n"
                            + "SELECT 1 AS totalA FROM lc_progress;\n"
                            + "-- service: api_stats_b\nSELECT bad AS totalB;\n</sql_block>\n"
                            + "<field_mappings>[{\"serviceCode\":\"api_stats_a\",\"alias\":\"totalA\"}]</field_mappings>");
                } else {
                    result.setContent("<sql_block>\n-- service: api_stats_b\n"
                            + "SELECT 2 AS totalB FROM lc_progress;\n</sql_block>\n"
                            + "<field_mappings>[{\"serviceCode\":\"api_stats_b\",\"alias\":\"totalB\"}]</field_mappings>");
                }
                result.setModel("stub-model");
                return result;
            }
        };
    }

    private LowcodeWriteSqlContractHelper contractHelperStub() {
        return new LowcodeWriteSqlContractHelper() {
            @Override
            public List<PlannedServiceSpec> collectPlannedServices(JSONObject mappingJson) {
                PlannedServiceSpec a = new PlannedServiceSpec("api_stats_a");
                a.addExpectedKey("totalA");
                PlannedServiceSpec b = new PlannedServiceSpec("api_stats_b");
                b.addExpectedKey("totalB");
                return List.of(a, b);
            }

            @Override
            public LinkedHashMap<String, String> parseServiceSqlMap(String sqlDesign) {
                LinkedHashMap<String, String> map = new LinkedHashMap<>();
                if (sqlDesign.contains("api_stats_a")) {
                    if (sqlDesign.contains("SELECT bad AS totalA")) {
                        map.put("api_stats_a", "SELECT bad AS totalA");
                    } else {
                        map.put("api_stats_a", "SELECT 1 AS totalA FROM lc_progress");
                    }
                }
                if (sqlDesign.contains("api_stats_b")) {
                    if (sqlDesign.contains("SELECT bad AS totalB")) {
                        map.put("api_stats_b", "SELECT bad AS totalB");
                    } else {
                        map.put("api_stats_b", "SELECT 2 AS totalB FROM lc_progress");
                    }
                }
                return map;
            }

            @Override
            public String assembleSqlBlock(Map<String, String> serviceSqlMap) {
                StringBuilder sb = new StringBuilder("<sql_block>\n");
                for (Map.Entry<String, String> entry : serviceSqlMap.entrySet()) {
                    sb.append("-- service: ").append(entry.getKey()).append("\n")
                            .append(entry.getValue()).append(";\n");
                }
                sb.append("</sql_block>");
                return sb.toString();
            }

            @Override
            public ValidationResult validateServiceBatch(List<PlannedServiceSpec> planned,
                    Map<String, String> actualSqlMap, SysLcPageSource source) {
                return ValidationResult.ok();
            }

            @Override
            public ValidationResult validateSingleService(PlannedServiceSpec spec, String sql,
                    SysLcPageSource source) {
                if (failServiceB && "api_stats_b".equals(spec.getServiceCode())
                        && sql != null && sql.contains("bad")) {
                    return ValidationResult.fail(List.of(
                            ValidationIssue.of("SQL_VALIDATION_FAILED", "sql", "bad sql", "fix")));
                }
                if (sql != null && (sql.contains("SELECT bad AS totalA") || sql.contains("SELECT bad AS totalB")
                        || sql.contains("SELECT bad;"))) {
                    return ValidationResult.fail(List.of(
                            ValidationIssue.of("SQL_VALIDATION_FAILED", "sql", "bad sql", "fix")));
                }
                if (StringUtils.isEmpty(sql)) {
                    return ValidationResult.fail(List.of(
                            ValidationIssue.of("MISSING_SQL", "sql", "missing", "fix")));
                }
                return ValidationResult.ok();
            }

            @Override
            public String buildFailedCodesHint(List<PlannedServiceSpec> planned,
                    ValidationResult validation, Map<String, String> failedSql) {
                return "retry";
            }
        };
    }

    private IAiLowcodeStepQualityLogService noopQualityService() {
        return new IAiLowcodeStepQualityLogService() {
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
            public List<Map<String, Object>> aggregateByStepModelPromptVersion(
                    java.util.Date startTime, java.util.Date endTime, String stepId, String model) {
                return List.of();
            }
        };
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
