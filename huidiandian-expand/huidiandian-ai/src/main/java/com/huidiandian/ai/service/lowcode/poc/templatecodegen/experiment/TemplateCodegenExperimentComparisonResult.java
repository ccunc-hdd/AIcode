package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

/**
 * 单次对照实验输出：pure_model + template_assisted（或 INELIGIBLE）。
 */
public final class TemplateCodegenExperimentComparisonResult {

    private final boolean experimentEnabled;
    private final String experimentId;
    private final W3ExperimentArmMetrics pureModelArm;
    private final W3ExperimentArmMetrics templateAssistedArm;

    public TemplateCodegenExperimentComparisonResult(boolean experimentEnabled, String experimentId,
            W3ExperimentArmMetrics pureModelArm, W3ExperimentArmMetrics templateAssistedArm) {
        this.experimentEnabled = experimentEnabled;
        this.experimentId = experimentId;
        this.pureModelArm = pureModelArm;
        this.templateAssistedArm = templateAssistedArm;
    }

    public static TemplateCodegenExperimentComparisonResult disabled(String experimentId) {
        return new TemplateCodegenExperimentComparisonResult(false, experimentId, null, null);
    }

    public boolean isExperimentEnabled() {
        return experimentEnabled;
    }

    public String getExperimentId() {
        return experimentId;
    }

    public W3ExperimentArmMetrics getPureModelArm() {
        return pureModelArm;
    }

    public W3ExperimentArmMetrics getTemplateAssistedArm() {
        return templateAssistedArm;
    }
}
