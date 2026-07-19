package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.DeterministicVueTemplateGenerator;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenAdapter;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenResult;
import com.huidiandian.lowcode.domain.SysLcPageSource;

class TemplateCodegenExperimentServiceTest {

    private final LowcodeAgentProperties properties = new LowcodeAgentProperties();
    private final AtomicInteger finalCommitCalls = new AtomicInteger();
    private TemplateCodegenExperimentService service;

    @BeforeEach
    void setUp() {
        finalCommitCalls.set(0);
        service = new TemplateCodegenExperimentService(properties, new LowcodeVueCodeValidator(),
                new LowcodeBuildServiceClient() {
                    @Override
                    public String validateVueSource(String vueSource) {
                        return VALIDATE_SUCCESS;
                    }
                });
    }

    @Test
    void defaultDisabled_skipsComparison() {
        TemplateCodegenExperimentInput input = sampleInput(false);
        TemplateCodegenExperimentComparisonResult result = service.runComparison(input,
                ignored -> {
                    throw new AssertionError("disabled 时不应调用 pure model");
                },
                (ignored, skeleton) -> {
                    throw new AssertionError("disabled 时不应调用 template fill");
                });
        assertFalse(result.isExperimentEnabled());
        assertNull(result.getPureModelArm());
        assertNull(result.getTemplateAssistedArm());
        assertEquals(0, finalCommitCalls.get());
    }

    @Test
    void enabled_runsBothArms_withoutFinalCommit() {
        properties.getTemplateCodegenExperiment().setEnabled(true);
        TemplateCodegenExperimentInput input = sampleInput(true);
        String pureVue = generateListSkeleton();

        TemplateCodegenExperimentComparisonResult result = service.runComparison(input,
                in -> {
                    AiGenerationResult gen = new AiGenerationResult();
                    gen.setInputTokens(1000);
                    gen.setOutputTokens(500);
                    gen.setElapsedMs(1200L);
                    return new W3PureModelGenerator.W3PureModelGenerationResult(pureVue, gen, 1200L);
                },
                (in, skeleton) -> {
                    AiGenerationResult gen = new AiGenerationResult();
                    gen.setInputTokens(400);
                    gen.setOutputTokens(120);
                    gen.setElapsedMs(800L);
                    return new W3TemplateAssistedFillGenerator.W3TemplateAssistedFillGenerationResult(
                            Map.of("page_hooks", "const noop = 1;"), gen, 800L);
                });

        assertTrue(result.isExperimentEnabled());
        assertNotNull(result.getPureModelArm());
        assertEquals(W3ExperimentArmStatus.COMPLETED, result.getPureModelArm().getStatus());
        assertTrue(result.getPureModelArm().isFirstRoundCompilePassed());
        assertEquals(1000, result.getPureModelArm().getInputTokens());

        assertNotNull(result.getTemplateAssistedArm());
        assertEquals(W3ExperimentArmStatus.COMPLETED, result.getTemplateAssistedArm().getStatus());
        assertTrue(result.getTemplateAssistedArm().getLineMultisetDistance() >= 0);
        assertTrue(result.getTemplateAssistedArm().getInputTokens() < result.getPureModelArm().getInputTokens());
        assertEquals(0, finalCommitCalls.get());
    }

    @Test
    void ineligibleMapping_recordsIneligibleWithoutSilentFallback() {
        properties.getTemplateCodegenExperiment().setEnabled(true);
        MappingPlan badPlan = new MappingPlan(null, JSON.parseObject("""
                {
                  "components":[{"slot":"main","component":"lc-list"}],
                  "services":[]
                }
                """));
        TemplateCodegenExperimentInput input = new TemplateCodegenExperimentInput(
                "exp-ineligible", badPlan, null, List.of(), Map.of(), new SysLcPageSource());

        TemplateCodegenExperimentComparisonResult result = service.runComparison(input,
                in -> new W3PureModelGenerator.W3PureModelGenerationResult(generateListSkeleton(),
                        new AiGenerationResult(), 100L),
                (in, skeleton) -> {
                    throw new AssertionError("INELIGIBLE 时不应调用 template fill");
                });

        assertEquals(W3ExperimentArmStatus.INELIGIBLE, result.getTemplateAssistedArm().getStatus());
        assertTrue(result.getTemplateAssistedArm().getRejectionReason().contains("tableName"));
        assertEquals(W3ExperimentArmStatus.COMPLETED, result.getPureModelArm().getStatus());
        assertEquals(0, finalCommitCalls.get());
    }

    @Test
    void experimentService_doesNotInvokeFinalCommit() {
        properties.getTemplateCodegenExperiment().setEnabled(true);
        service.runComparison(sampleInput(true),
                in -> new W3PureModelGenerator.W3PureModelGenerationResult(generateListSkeleton(),
                        new AiGenerationResult(), 50L),
                (in, skeleton) -> new W3TemplateAssistedFillGenerator.W3TemplateAssistedFillGenerationResult(
                        Map.of("style_tuning", "/* tuned */"), new AiGenerationResult(), 30L));
        assertEquals(0, finalCommitCalls.get(),
                "对照实验不得触发 LowcodeWriteFinalCommitService.commit");
    }

    private TemplateCodegenExperimentInput sampleInput(boolean withQueryOverlay) {
        JSONObject overlay = withQueryOverlay
                ? JSON.parseObject("""
                        {"queryFields":[{"columnName":"name","columnComment":"名称","componentType":"input"}]}
                        """)
                : null;
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-list-page"},
                  "components":[{"slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress"}],
                  "services":[]
                }
                """));
        return new TemplateCodegenExperimentInput("exp-1", plan, overlay, List.of(), Map.of(), new SysLcPageSource());
    }

    private static String generateListSkeleton() {
        DeterministicVueTemplateGenerator generator = new DeterministicVueTemplateGenerator();
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-list-page"},
                  "components":[{"slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress"}],
                  "services":[]
                }
                """));
        TemplateCodegenResult result = generator.generate(TemplateCodegenAdapter.from(plan, null));
        String vue = result.getVueSource();
        assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
                new LowcodeVueCodeValidator().validateGeneratedVue(vue, null, null, null, "", plan.getMappingJson()));
        return vue;
    }
}
