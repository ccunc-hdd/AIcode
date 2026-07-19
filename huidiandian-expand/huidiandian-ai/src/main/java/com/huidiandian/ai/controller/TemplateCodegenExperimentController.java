package com.huidiandian.ai.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.TemplateCodegenExperimentReqVo;
import com.huidiandian.ai.domain.vo.TemplateCodegenExperimentReqVo.AggregateArm;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.DeterministicVueTemplateGenerator;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenAdapter;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenEligibility;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenResult;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenSpec;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.TemplateCodegenThresholdCheck;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.TemplateCodegenThresholdGateCalculator;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.TemplateCodegenThresholdGateResult;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.W3ExperimentAggregateMetrics;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment.W3GenerationMode;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.utils.StringUtils;

/**
 * 确定性模板出码对照实验控制台（默认关闭；不触发生产提交）。
 */
@RestController
@RequestMapping("/ai/templateCodegenExperiment")
public class TemplateCodegenExperimentController extends BaseController {

    @Autowired
    private LowcodeAgentProperties agentProperties;

    private final DeterministicVueTemplateGenerator templateGenerator = new DeterministicVueTemplateGenerator();

    /**
     * 实验开关与阈值说明。
     */
    @PreAuthorize("@ss.hasPermi('ai:templateCodegenExperiment:list')")
    @GetMapping("/status")
    public AjaxResult status() {
        Map<String, Object> data = new HashMap<>(8);
        data.put("enabled", agentProperties.getTemplateCodegenExperiment().isEnabled());
        data.put("minFirstRoundCompileDelta", TemplateCodegenThresholdGateCalculator.MIN_FIRST_ROUND_COMPILE_DELTA);
        data.put("maxInputTokenRatio", TemplateCodegenThresholdGateCalculator.MAX_INPUT_TOKEN_RATIO);
        data.put("maxLineMultisetRatio", TemplateCodegenThresholdGateCalculator.MAX_LINE_MULTSET_RATIO);
        data.put("maxP95ExtraMs", TemplateCodegenThresholdGateCalculator.MAX_P95_EXTRA_MS);
        data.put("minManualAcceptanceRate", TemplateCodegenThresholdGateCalculator.MIN_MANUAL_ACCEPTANCE_RATE);
        data.put("lineMultisetLimitation", TemplateCodegenThresholdGateCalculator.LINE_MULTSET_LIMITATION);
        data.put("note", "本接口不调用 LowcodeWriteFinalCommitService；达标前不得接入生产 W3");
        return success(data);
    }

    /**
     * 校验 mapping 是否具备模板出码资格。
     */
    @PreAuthorize("@ss.hasPermi('ai:templateCodegenExperiment:list')")
    @PostMapping("/eligibility")
    public AjaxResult eligibility(@RequestBody TemplateCodegenExperimentReqVo req) {
        MappingPlan plan = toMappingPlan(req);
        JSONObject overlay = toJsonObject(req.getOverlay());
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(plan, overlay);
        Map<String, Object> data = new HashMap<>(4);
        data.put("eligible", eligibility.isEligible());
        data.put("rejectionReason", eligibility.getRejectionReason());
        data.put("pageKind", eligibility.getInferredKind() == null ? null : eligibility.getInferredKind().name());
        return success(data);
    }

    /**
     * 确定性骨架预览（不调用 LLM，不提交）。
     */
    @PreAuthorize("@ss.hasPermi('ai:templateCodegenExperiment:list')")
    @PostMapping("/previewSkeleton")
    public AjaxResult previewSkeleton(@RequestBody TemplateCodegenExperimentReqVo req) {
        MappingPlan plan = toMappingPlan(req);
        JSONObject overlay = toJsonObject(req.getOverlay());
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(plan, overlay);
        if (!eligibility.isEligible()) {
            return error("不符合模板出码资格: " + eligibility.getRejectionReason());
        }
        TemplateCodegenSpec spec = TemplateCodegenAdapter.from(plan, overlay);
        TemplateCodegenResult result = templateGenerator.generate(spec);
        if (StringUtils.isNotEmpty(req.getBaselineVue())) {
            result = result.withBaseline(req.getBaselineVue());
        }
        Map<String, Object> data = new HashMap<>(8);
        data.put("pageKind", result.getPageKind() == null ? null : result.getPageKind().name());
        data.put("vueSource", result.getVueSource());
        data.put("modelFillAnchorIds", result.getModelFillAnchorIds());
        data.put("modelFillAnchorCount", result.getModelFillAnchorCount());
        data.put("generationDurationMs", result.getGenerationDurationMs());
        data.put("outputLengthChars", result.getOutputLengthChars());
        data.put("lineMultisetDistance", result.getLineMultisetDistance());
        return success(data);
    }

    /**
     * 五项阈值门禁评估（人工填入聚合指标）。
     */
    @PreAuthorize("@ss.hasPermi('ai:templateCodegenExperiment:list')")
    @PostMapping("/evaluateGate")
    public AjaxResult evaluateGate(@RequestBody TemplateCodegenExperimentReqVo req) {
        if (req.getPure() == null || req.getTemplate() == null) {
            return error("pure / template 聚合指标不能为空");
        }
        W3ExperimentAggregateMetrics pure = toAggregate(W3GenerationMode.PURE_MODEL, req.getPure());
        W3ExperimentAggregateMetrics template = toAggregate(W3GenerationMode.TEMPLATE_ASSISTED, req.getTemplate());
        if (req.getTemplate().getManualAcceptPassCount() != null
                && req.getTemplate().getManualAcceptSampleCount() != null) {
            template = template.withManualAcceptance(
                    req.getTemplate().getManualAcceptPassCount(),
                    req.getTemplate().getManualAcceptSampleCount());
        }
        TemplateCodegenThresholdGateResult gate = TemplateCodegenThresholdGateCalculator.evaluate(template, pure);
        Map<String, Object> data = new HashMap<>(4);
        data.put("passed", gate.isPassed());
        data.put("checks", gate.getChecks().stream().map(this::toCheckMap).collect(Collectors.toList()));
        return success(data);
    }

    private Map<String, Object> toCheckMap(TemplateCodegenThresholdCheck check) {
        Map<String, Object> row = new HashMap<>(8);
        row.put("name", check.getName());
        row.put("passed", check.isPassed());
        row.put("actualDescription", check.getActualDescription());
        row.put("thresholdDescription", check.getThresholdDescription());
        row.put("limitationNote", check.getLimitationNote());
        return row;
    }

    private static W3ExperimentAggregateMetrics toAggregate(W3GenerationMode mode, AggregateArm arm) {
        List<Long> elapsed = arm.getElapsedMsSamples() == null ? List.of() : arm.getElapsedMsSamples();
        return new W3ExperimentAggregateMetrics(
                mode,
                arm.getSampleCount(),
                arm.getFirstRoundCompilePassCount(),
                arm.getTotalInputTokens(),
                arm.getTotalLineMultisetDistance(),
                arm.getLineMultisetSampleCount(),
                elapsed,
                null,
                null);
    }

    private static MappingPlan toMappingPlan(TemplateCodegenExperimentReqVo req) {
        if (req == null || req.getMappingJson() == null) {
            throw new IllegalArgumentException("mappingJson 不能为空");
        }
        JSONObject mapping = toJsonObject(req.getMappingJson());
        if (mapping == null || mapping.isEmpty()) {
            throw new IllegalArgumentException("mappingJson 解析失败或为空");
        }
        return new MappingPlan(null, mapping);
    }

    @SuppressWarnings("unchecked")
    private static JSONObject toJsonObject(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONObject) {
            return (JSONObject) raw;
        }
        if (raw instanceof Map) {
            return new JSONObject((Map<String, Object>) raw);
        }
        if (raw instanceof String) {
            String text = ((String) raw).trim();
            if (text.isEmpty()) {
                return null;
            }
            return JSON.parseObject(text);
        }
        return JSON.parseObject(JSON.toJSONString(raw));
    }
}
