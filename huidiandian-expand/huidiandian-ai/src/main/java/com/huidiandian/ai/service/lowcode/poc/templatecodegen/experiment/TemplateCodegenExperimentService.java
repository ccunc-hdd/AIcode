package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.DeterministicVueTemplateGenerator;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenAdapter;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenEligibility;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenResult;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenSpec;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.W3PureModelGenerator.W3PureModelGenerationResult;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.W3TemplateAssistedFillGenerator.W3TemplateAssistedFillGenerationResult;
import com.huidiandian.common.utils.StringUtils;

/**
 * 确定性模板出码对照实验服务：同一冻结输入跑 pure_model + template_assisted。
 * <p>
 * 默认关闭；永不调用 {@code LowcodeWriteFinalCommitService.commit}，不影响生产 W3。
 */
@Service
public class TemplateCodegenExperimentService {

    private final LowcodeAgentProperties agentProperties;
    private final DeterministicVueTemplateGenerator templateGenerator;
    private final LowcodeVueCodeValidator vueCodeValidator;
    private final LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    public TemplateCodegenExperimentService(LowcodeAgentProperties agentProperties,
            LowcodeVueCodeValidator vueCodeValidator, LowcodeBuildServiceClient buildServiceClient) {
        this.agentProperties = agentProperties;
        this.templateGenerator = new DeterministicVueTemplateGenerator();
        this.vueCodeValidator = vueCodeValidator;
        this.buildServiceClient = buildServiceClient;
    }

    /**
     * 执行单样本对照。实验未启用时直接返回 disabled，不触发任何 LLM / 构建调用。
     */
    public TemplateCodegenExperimentComparisonResult runComparison(TemplateCodegenExperimentInput input,
            W3PureModelGenerator pureModelGenerator, W3TemplateAssistedFillGenerator templateFillGenerator) {
        String experimentId = input != null ? input.getExperimentId() : null;
        if (!agentProperties.getTemplateCodegenExperiment().isEnabled()) {
            return TemplateCodegenExperimentComparisonResult.disabled(experimentId);
        }
        if (input == null || input.getMappingPlan() == null) {
            throw new IllegalArgumentException("实验输入缺少 MappingPlan");
        }
        if (pureModelGenerator == null || templateFillGenerator == null) {
            throw new IllegalArgumentException("实验生成器不能为空");
        }

        W3ExperimentArmMetrics pureArm = runPureModelArm(input, pureModelGenerator);
        W3ExperimentArmMetrics templateArm = runTemplateAssistedArm(input, templateFillGenerator, pureArm);
        return new TemplateCodegenExperimentComparisonResult(true, experimentId, pureArm, templateArm);
    }

    private W3ExperimentArmMetrics runPureModelArm(TemplateCodegenExperimentInput input,
            W3PureModelGenerator pureModelGenerator) {
        long started = System.currentTimeMillis();
        W3PureModelGenerationResult generated = pureModelGenerator.generate(input);
        long elapsed = generated.getElapsedMs() > 0 ? generated.getElapsedMs()
                : System.currentTimeMillis() - started;
        if (StringUtils.isEmpty(generated.getVueSource())) {
            return W3ExperimentArmMetrics.failed(W3GenerationMode.PURE_MODEL, "纯模型未返回 Vue 源码");
        }
        GateEvaluation gate = evaluateGates(input, generated.getVueSource());
        AiGenerationResult llm = generated.getGenerationResult();
        return W3ExperimentArmMetrics.builder(W3GenerationMode.PURE_MODEL)
                .status(W3ExperimentArmStatus.COMPLETED)
                .firstRoundCompilePassed(gate.compilePassed())
                .finalCompilePassed(gate.compilePassed())
                .staticValidationError(gate.staticError())
                .compileValidationError(gate.compileError())
                .inputTokens(tokensOf(llm, true))
                .outputTokens(tokensOf(llm, false))
                .elapsedMs(elapsed)
                .vueSource(generated.getVueSource())
                .build();
    }

    private W3ExperimentArmMetrics runTemplateAssistedArm(TemplateCodegenExperimentInput input,
            W3TemplateAssistedFillGenerator templateFillGenerator, W3ExperimentArmMetrics pureArm) {
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(
                input.getMappingPlan(), input.getOverlay());
        if (!eligibility.isEligible()) {
            return W3ExperimentArmMetrics.ineligible(W3GenerationMode.TEMPLATE_ASSISTED,
                    eligibility.getRejectionReason());
        }

        long skeletonStarted = System.currentTimeMillis();
        TemplateCodegenSpec spec = TemplateCodegenAdapter.from(input.getMappingPlan(), input.getOverlay());
        TemplateCodegenResult skeleton = templateGenerator.generate(spec);
        long skeletonElapsed = System.currentTimeMillis() - skeletonStarted;

        W3TemplateAssistedFillGenerationResult fillGeneration = templateFillGenerator.generateFills(input, skeleton);
        TemplateAssistedFillResult fillResult = TemplateAssistedAnchorFiller.apply(
                skeleton.getVueSource(), fillGeneration.getAnchorFills());
        if (!fillResult.isSuccess()) {
            return W3ExperimentArmMetrics.failed(W3GenerationMode.TEMPLATE_ASSISTED, fillResult.getRejectionReason());
        }

        GateEvaluation gate = evaluateGates(input, fillResult.getVueSource());
        AiGenerationResult llm = fillGeneration.getGenerationResult();
        long elapsed = skeletonElapsed + (fillGeneration.getElapsedMs() > 0 ? fillGeneration.getElapsedMs() : 0L);
        int lineDistance = -1;
        if (pureArm != null && StringUtils.isNotEmpty(pureArm.getVueSource())) {
            lineDistance = DeterministicVueTemplateGenerator.lineMultisetDistance(
                    pureArm.getVueSource(), fillResult.getVueSource());
        }
        return W3ExperimentArmMetrics.builder(W3GenerationMode.TEMPLATE_ASSISTED)
                .status(W3ExperimentArmStatus.COMPLETED)
                .firstRoundCompilePassed(gate.compilePassed())
                .finalCompilePassed(gate.compilePassed())
                .staticValidationError(gate.staticError())
                .compileValidationError(gate.compileError())
                .inputTokens(tokensOf(llm, true))
                .outputTokens(tokensOf(llm, false))
                .elapsedMs(elapsed)
                .lineMultisetDistance(lineDistance)
                .vueSource(fillResult.getVueSource())
                .build();
    }

    private GateEvaluation evaluateGates(TemplateCodegenExperimentInput input, String vueSource) {
        String staticError = vueCodeValidator.validateGeneratedVue(
                vueSource,
                input.getServices(),
                input.getFieldMapping(),
                input.getPageSource(),
                "",
                input.getMappingJson());
        boolean staticPassed = LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticError);
        if (!staticPassed) {
            return new GateEvaluation(false, staticError, null);
        }
        String compileError = buildServiceClient.validateVueSource(vueSource);
        boolean compilePassed = LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(compileError);
        return new GateEvaluation(compilePassed, null, compilePassed ? null : compileError);
    }

    private static int tokensOf(AiGenerationResult result, boolean input) {
        if (result == null) {
            return 0;
        }
        Integer tokens = input ? result.getInputTokens() : result.getOutputTokens();
        return tokens != null ? tokens : 0;
    }

    private record GateEvaluation(boolean compilePassed, String staticError, String compileError) {
    }
}
