package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeUnpackMetadataHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptFixer;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWriteBlockMarkerHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWritePromptAssembler;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.VueArtifact;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * W3 指纹缓存命中、输入变化失效、失败不残留旧成功 Vue。
 */
class LowcodeWriteVueBuildServiceFingerprintTest {

    private final LowcodeWriteVueBuildService vueService = new LowcodeWriteVueBuildService();
    private final LowcodeArtifactFingerprintHelper fingerprintHelper = new LowcodeArtifactFingerprintHelper();
    private final AtomicInteger llmHits = new AtomicInteger();

    @BeforeEach
    void setUp() throws Exception {
        llmHits.set(0);
        LowcodeAgentProperties props = new LowcodeAgentProperties();
        props.getWrite().setVueAiRepairMax(0);
        props.getWrite().setAutoUnpackLcComponents(false);

        inject(vueService, "sseHelper", new LowcodeAgentSseHelper());
        inject(vueService, "promptService", promptServiceProxy());
        inject(vueService, "agentLlmClient", llmClientStub());
        inject(vueService, "promptFactory", new LowcodeAgentPromptFactory());
        inject(vueService, "analysisValidator", new LowcodeAnalysisValidator());
        inject(vueService, "writePromptAssembler", new LowcodeWritePromptAssembler() {
            @Override
            public String assembleVuePrompt(String basePrompt, JSONObject mapping, String defaultTableName) {
                return basePrompt;
            }
        });
        inject(vueService, "componentDocHelper", new LowcodeComponentDocHelper());
        inject(vueService, "vueCodeValidator", passingValidator());
        inject(vueService, "vueScriptFixer", new LowcodeVueScriptFixer());
        inject(vueService, "fieldMappingHelper", new LowcodeFieldMappingHelper());
        inject(vueService, "promptVarsUtil", new com.huidiandian.ai.util.PromptVarsUtil());
        inject(vueService, "buildServiceClient", passingBuildClient());
        inject(vueService, "agentProperties", props);
        inject(vueService, "unpackOptimizeService", null);
        inject(vueService, "unpackMetadataHelper", new LowcodeUnpackMetadataHelper());
        inject(vueService, "writeBlockMarkerHelper", new LowcodeWriteBlockMarkerHelper());
        inject(vueService, "artifactFingerprintHelper", fingerprintHelper);

        LowcodePromptVersionHelper versionHelper = new LowcodePromptVersionHelper();
        inject(versionHelper, "promptService", promptServiceProxy());
        inject(vueService, "promptVersionHelper", versionHelper);

        AiLowcodeStepQualityLogWriter qualityWriter = new AiLowcodeStepQualityLogWriter();
        inject(qualityWriter, "qualityLogService", noopQualityService());
        inject(vueService, "stepQualityLogWriter", qualityWriter);
    }

    @Test
    void runAsStep_skipsLlmWhenInputUnchanged() {
        LowcodeConversionContext ctx = buildCtx("mapping-a");
        seedCachedVue(ctx, "<template><lc-list/></template>");
        StepResult<VueArtifact> result = vueService.runAsStep(ctx, w1Text("mapping-a"), List.of());
        assertTrue(result.isSucceeded());
        assertEquals(0, llmHits.get());
        assertTrue(result.getOutput().isCompilePassed());
    }

    @Test
    void runAsStep_invalidatesStaleSuccessfulVueOnInputChange() {
        LowcodeConversionContext ctx = buildCtx("mapping-a");
        seedCachedVue(ctx, "<template><lc-list old/></template>");
        StepResult<VueArtifact> result = vueService.runAsStep(ctx, w1Text("mapping-b"), List.of());
        assertTrue(result.isSucceeded());
        assertEquals(1, llmHits.get());
        assertFalse(result.getOutput().getVueSource().contains("old"));
    }

    @Test
    void runAsStep_failureDoesNotRetainOldSuccessfulVue() throws Exception {
        LowcodeConversionContext ctx = buildCtx("mapping-a");
        seedCachedVue(ctx, "<template><lc-list/></template>");
        inject(vueService, "vueCodeValidator", failingValidator());
        StepResult<VueArtifact> result = vueService.runAsStep(ctx, w1Text("mapping-a"), List.of());
        assertFalse(result.isSucceeded());
        VueArtifact artifact = ctx.getArtifactStore().getVueArtifact();
        assertTrue(artifact == null || !artifact.isCompilePassed());
    }

    private void seedCachedVue(LowcodeConversionContext ctx, String source) {
        MappingPlan plan = ctx.getArtifactStore().getMappingPlan();
        String w1Digest = plan.getOutputDigest();
        String inputDigest = fingerprintHelper.digestVueAggregateInput(w1Digest, "[]", "");
        VueArtifact cached = new VueArtifact(source);
        cached.setCompilePassed(true);
        cached.setProducerInputDigest(inputDigest);
        cached.setOutputDigest(fingerprintHelper.digestText(source));
        ctx.getArtifactStore().setVueArtifact(cached);
    }

    private LowcodeConversionContext buildCtx(String mappingKey) {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId("1001");
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "sess-vue-fp");
        SysLcPageSource source = new SysLcPageSource();
        source.setId(1001L);
        source.setModelTableName("lc_progress");
        ctx.setSource(source);

        JSONObject mapping = new JSONObject();
        mapping.put("pageType", mappingKey);
        MappingPlan plan = new MappingPlan(w1Text(mappingKey), mapping);
        plan.setOutputDigest(fingerprintHelper.digest(mapping));
        ctx.getArtifactStore().setMappingPlan(plan);
        return ctx;
    }

    private String w1Text(String mappingKey) {
        return "<mapping_json>{\"pageType\":\"" + mappingKey + "\"}</mapping_json>";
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
                AiGenerationResult result = new AiGenerationResult();
                result.setContent("<template><lc-list/></template>\n<script setup></script>");
                result.setModel("stub-model");
                return result;
            }
        };
    }

    private LowcodeVueCodeValidator passingValidator() {
        return new LowcodeVueCodeValidator() {
            @Override
            public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
                    Map<String, String> fieldMapping, SysLcPageSource source, String existingVue,
                    JSONObject mappingJson) {
                return LowcodeAgentConstants.VUE_VALIDATE_SUCCESS;
            }
        };
    }

    private LowcodeVueCodeValidator failingValidator() {
        return new LowcodeVueCodeValidator() {
            @Override
            public String validateGeneratedVue(String vueCode, List<SysLcDataService> services,
                    Map<String, String> fieldMapping, SysLcPageSource source, String existingVue,
                    JSONObject mappingJson) {
                return "static fail";
            }
        };
    }

    private LowcodeBuildServiceClient passingBuildClient() {
        return new LowcodeBuildServiceClient() {
            @Override
            public String validateVueSource(String vueSource) {
                return VALIDATE_SUCCESS;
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
