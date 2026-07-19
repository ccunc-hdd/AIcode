package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

/**
 * 模板出码资格判定（不抛异常，供对照实验记录 INELIGIBLE 原因）。
 */
public final class TemplateCodegenEligibility {

    private final boolean eligible;
    private final String rejectionReason;
    private final TemplatePageKind inferredKind;

    private TemplateCodegenEligibility(boolean eligible, String rejectionReason, TemplatePageKind inferredKind) {
        this.eligible = eligible;
        this.rejectionReason = rejectionReason;
        this.inferredKind = inferredKind;
    }

    public static TemplateCodegenEligibility eligible(TemplatePageKind kind) {
        return new TemplateCodegenEligibility(true, null, kind);
    }

    public static TemplateCodegenEligibility ineligible(String rejectionReason) {
        return new TemplateCodegenEligibility(false, rejectionReason, null);
    }

    public boolean isEligible() {
        return eligible;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public TemplatePageKind getInferredKind() {
        return inferredKind;
    }
}
