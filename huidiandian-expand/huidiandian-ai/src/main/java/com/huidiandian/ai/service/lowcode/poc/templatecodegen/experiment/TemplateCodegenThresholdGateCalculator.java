package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.ArrayList;
import java.util.List;

/**
 * 确定性模板出码对照实验五项阈值门禁计算器（报告阈值不变）。
 */
public final class TemplateCodegenThresholdGateCalculator {

    /** 首轮编译通过率：模板组 ≥ 纯模型 + 15pp */
    public static final double MIN_FIRST_ROUND_COMPILE_DELTA = 0.15d;
    /** 平均输入 Token：模板组 ≤ 纯模型 70% */
    public static final double MAX_INPUT_TOKEN_RATIO = 0.70d;
    /** 行多重集距离：模板组 ≤ 纯模型 50%（非 Git 无关改动行数） */
    public static final double MAX_LINE_MULTSET_RATIO = 0.50d;
    /** P95 耗时：模板组 ≤ 纯模型 P95 + 10s */
    public static final long MAX_P95_EXTRA_MS = 10_000L;
    /** 人工验收通过率 ≥ 80% */
    public static final double MIN_MANUAL_ACCEPTANCE_RATE = 0.80d;

    public static final String LINE_MULTSET_LIMITATION =
            "lineMultisetDistance 为行多重集对称距离，仅供客观对照，非 Git diff 无关改动行数结论";

    private TemplateCodegenThresholdGateCalculator() {
    }

    /**
     * @param templateStats 模板组聚合指标（可含外部填入的人工验收字段）
     * @param pureStats     纯模型组聚合指标
     */
    public static TemplateCodegenThresholdGateResult evaluate(W3ExperimentAggregateMetrics templateStats,
            W3ExperimentAggregateMetrics pureStats) {
        List<TemplateCodegenThresholdCheck> checks = new ArrayList<>(5);

        double pureFirstRate = pureStats.firstRoundCompilePassRate();
        double templateFirstRate = templateStats.firstRoundCompilePassRate();
        double requiredFirstRate = pureFirstRate + MIN_FIRST_ROUND_COMPILE_DELTA;
        checks.add(new TemplateCodegenThresholdCheck(
                TemplateCodegenThresholdCheck.CHECK_FIRST_ROUND_COMPILE,
                templateFirstRate >= requiredFirstRate,
                String.format("template=%.2f%% pure=%.2f%%", templateFirstRate * 100, pureFirstRate * 100),
                String.format("template ≥ pure + %.0fpp (≥ %.2f%%)", MIN_FIRST_ROUND_COMPILE_DELTA * 100,
                        requiredFirstRate * 100),
                null));

        double pureAvgInput = pureStats.avgInputTokens();
        double templateAvgInput = templateStats.avgInputTokens();
        double maxAllowedInput = pureAvgInput * MAX_INPUT_TOKEN_RATIO;
        checks.add(new TemplateCodegenThresholdCheck(
                TemplateCodegenThresholdCheck.CHECK_AVG_INPUT_TOKENS,
                templateAvgInput <= maxAllowedInput,
                String.format("template=%.1f pure=%.1f", templateAvgInput, pureAvgInput),
                String.format("template ≤ pure × %.0f%% (≤ %.1f)", MAX_INPUT_TOKEN_RATIO * 100, maxAllowedInput),
                null));

        double pureAvgLine = pureStats.avgLineMultisetDistance();
        double templateAvgLine = templateStats.avgLineMultisetDistance();
        double maxAllowedLine = pureAvgLine * MAX_LINE_MULTSET_RATIO;
        boolean linePass = templateStats.getSampleCount() <= 0
                || templateStats.getLineMultisetSampleCount() <= 0
                || templateAvgLine <= maxAllowedLine;
        checks.add(new TemplateCodegenThresholdCheck(
                TemplateCodegenThresholdCheck.CHECK_LINE_MULTSET_DISTANCE,
                linePass,
                String.format("template=%.1f pure=%.1f", templateAvgLine, pureAvgLine),
                String.format("template ≤ pure × %.0f%% (≤ %.1f)", MAX_LINE_MULTSET_RATIO * 100, maxAllowedLine),
                LINE_MULTSET_LIMITATION));

        long pureP95 = pureStats.p95ElapsedMs();
        long templateP95 = templateStats.p95ElapsedMs();
        long maxAllowedP95 = pureP95 + MAX_P95_EXTRA_MS;
        checks.add(new TemplateCodegenThresholdCheck(
                TemplateCodegenThresholdCheck.CHECK_P95_ELAPSED,
                templateP95 <= maxAllowedP95,
                String.format("templateP95=%dms pureP95=%dms", templateP95, pureP95),
                String.format("templateP95 ≤ pureP95 + %ds (≤ %dms)", MAX_P95_EXTRA_MS / 1000, maxAllowedP95),
                null));

        Double manualRate = templateStats.manualAcceptanceRate();
        boolean manualPass = manualRate != null && manualRate >= MIN_MANUAL_ACCEPTANCE_RATE;
        checks.add(new TemplateCodegenThresholdCheck(
                TemplateCodegenThresholdCheck.CHECK_MANUAL_ACCEPTANCE,
                manualPass,
                manualRate == null ? "未填写（外部验收）" : String.format("%.2f%%", manualRate * 100),
                String.format("≥ %.0f%%", MIN_MANUAL_ACCEPTANCE_RATE * 100),
                manualRate == null ? "需外部人工验收数据填入 aggregate.manualAcceptance" : null));

        boolean allPassed = checks.stream().allMatch(TemplateCodegenThresholdCheck::isPassed);
        return new TemplateCodegenThresholdGateResult(allPassed, checks);
    }
}
