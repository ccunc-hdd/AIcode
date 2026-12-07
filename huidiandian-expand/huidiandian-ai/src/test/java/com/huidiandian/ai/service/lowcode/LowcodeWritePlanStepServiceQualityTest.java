package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.AiLowcodeStepQualityLogWriter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptVersionHelper;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * W1 步骤结束时写入 first_pass / final_pass 质量遥测。
 */
class LowcodeWritePlanStepServiceQualityTest {

    private final LowcodeWritePlanStepService stepService = new LowcodeWritePlanStepService();
    private final List<AiLowcodeStepQualityLog> qualityLogs = new ArrayList<>();
    private final AtomicInteger llmCalls = new AtomicInteger();
    private boolean validationPass = true;

    @BeforeEach
    void setUp() throws Exception {
        qualityLogs.clear();
        llmCalls.set(0);
        validationPass = true;

        LowcodeAgentProperties props = new LowcodeAgentProperties();
        props.getLlm().setMaxRetry(1);

        LowcodeAgentRetryPolicy retryPolicy = new LowcodeAgentRetryPolicy();
        inject(retryPolicy, "agentProperties", props);

        AiLowcodeStepQualityLogWriter qualityWriter = new AiLowcodeStepQualityLogWriter();
        inject(qualityWriter, "qualityLogService", new IAiLowcodeStepQualityLogService() {
            @Override
            public int insert(AiLowcodeStepQualityLog log) {
                qualityLogs.add(log);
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

        LowcodePromptVersionHelper versionHelper = new LowcodePromptVersionHelper();
        inject(versionHelper, "promptService", promptServiceWithTemplate("raw-w1-template"));

        inject(stepService, "sseHelper", new LowcodeAgentSseHelper());
        inject(stepService, "promptService", promptServiceWithTemplate("ignored-after-replace"));
        inject(stepService, "agentLlmClient", llmClientStub());
        inject(stepService, "retryPolicy", retryPolicy);
        inject(stepService, "promptFactory", new LowcodeAgentPromptFactory());
        inject(stepService, "analysisValidator", validatorStub());
        inject(stepService, "componentDocHelper", new LowcodeComponentDocHelper() {
            @Override
            public String getWritePipelineComponentDocs() {
                return "docs";
            }
        });
        inject(stepService, "pageContextHelper", new LowcodePageContextHelper());
        inject(stepService, "pageFieldHelper", new LowcodePageFieldHelper() {
            @Override
            public String buildAnalysisRetryEnhancement(SysLcPageSource source,
                    AgentConvertReqVo vo, String extra) {
                return "";
            }
        });
        inject(stepService, "promptVersionHelper", versionHelper);
        inject(stepService, "stepQualityLogWriter", qualityWriter);
        inject(stepService, "artifactFingerprintHelper", new LowcodeArtifactFingerprintHelper());
    }

    @Test
    void runAsStep_firstAttemptSuccess_writesFirstPassOne() {
        validationPass = true;
        StepResult<?> result = stepService.runAsStep(buildCtx());
        assertTrue(result.isSucceeded());
        assertEquals(1, qualityLogs.size());
        assertEquals(1, qualityLogs.get(0).getFirstPass());
        assertEquals(1, qualityLogs.get(0).getFinalPass());
        assertEquals(0, qualityLogs.get(0).getAttemptCount());
        assertEquals(LowcodeAgentConstants.PROMPT_ID_WRITE_W1, qualityLogs.get(0).getPromptId());
        assertEquals(LowcodePromptVersionHelper.sha256Hex("raw-w1-template"),
                qualityLogs.get(0).getPromptVersion());
        assertEquals(1, llmCalls.get());
    }

    @Test
    void runAsStep_retryThenSuccess_writesFirstPassZeroFinalPassOne() throws Exception {
        AtomicInteger validationCalls = new AtomicInteger();

        inject(stepService, "analysisValidator", new LowcodeAnalysisValidator() {
            @Override
            public String ensureAnalysisWithMappingJson(String result, SysLcPageSource source) {
                return result;
            }

            @Override
            public String correctWritePageTypeFromMetadata(String result, SysLcPageSource source) {
                return result;
            }

            @Override
            public JSONObject extractMappingJson(String result) {
                return new JSONObject().fluentPut("pageType", "classic_list");
            }

            @Override
            public ValidationResult validateWriteMapping(JSONObject mapping, SysLcPageSource source,
                    AgentConvertReqVo vo) {
                return validationCalls.incrementAndGet() >= 2
                        ? ValidationResult.ok()
                        : ValidationResult.fail(List.of(
                                ValidationIssue.of("TEST", "mapping", "fail", "fix")));
            }
        });

        StepResult<?> result = stepService.runAsStep(buildCtx());
        assertTrue(result.isSucceeded());
        assertEquals(1, qualityLogs.size());
        assertEquals(0, qualityLogs.get(0).getFirstPass());
        assertEquals(1, qualityLogs.get(0).getFinalPass());
        assertEquals(1, qualityLogs.get(0).getAttemptCount());
        assertEquals(2, llmCalls.get());
    }

    private LowcodeConversionContext buildCtx() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId("9001");
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, null, "trace-w1");
        SysLcPageSource source = new SysLcPageSource();
        source.setId(9001L);
        source.setPageDescription("测试页面设计说明");
        ctx.setSource(source);
        return ctx;
    }

    private IPromptService promptServiceWithTemplate(String template) {
        return (IPromptService) Proxy.newProxyInstance(
                IPromptService.class.getClassLoader(),
                new Class<?>[] {IPromptService.class},
                (proxy, method, args) -> {
                    if ("prompt".equals(method.getName())) {
                        return "user-prompt";
                    }
                    if ("selectPromptById".equals(method.getName())) {
                        Prompt p = new Prompt();
                        p.setContent(template);
                        return p;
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
                llmCalls.incrementAndGet();
                AiGenerationResult r = new AiGenerationResult();
                r.setContent("<analysis>ok</analysis><mapping_json>{\"pageType\":\"classic_list\"}</mapping_json>");
                r.setModel("stub-model");
                r.setInputTokens(11);
                r.setOutputTokens(22);
                r.setTotalTokens(33);
                r.setElapsedMs(77L);
                return r;
            }
        };
    }

    private LowcodeAnalysisValidator validatorStub() {
        return new LowcodeAnalysisValidator() {
            @Override
            public String ensureAnalysisWithMappingJson(String result, SysLcPageSource source) {
                return result;
            }

            @Override
            public String correctWritePageTypeFromMetadata(String result, SysLcPageSource source) {
                return result;
            }

            @Override
            public JSONObject extractMappingJson(String result) {
                return new JSONObject().fluentPut("pageType", "classic_list");
            }

            @Override
            public ValidationResult validateWriteMapping(JSONObject mapping, SysLcPageSource source,
                    AgentConvertReqVo vo) {
                return validationPass ? ValidationResult.ok()
                        : ValidationResult.fail(List.of(
                                ValidationIssue.of("TEST", "mapping", "fail", "fix")));
            }
        };
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
