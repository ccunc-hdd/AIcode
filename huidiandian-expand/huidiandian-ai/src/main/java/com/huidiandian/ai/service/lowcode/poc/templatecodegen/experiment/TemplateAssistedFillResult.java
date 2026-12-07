package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

/**
 * 模板辅助局部填充结果。
 */
public final class TemplateAssistedFillResult {

    private final boolean success;
    private final String rejectionReason;
    private final String vueSource;

    private TemplateAssistedFillResult(boolean success, String rejectionReason, String vueSource) {
        this.success = success;
        this.rejectionReason = rejectionReason;
        this.vueSource = vueSource;
    }

    public static TemplateAssistedFillResult succeeded(String vueSource) {
        return new TemplateAssistedFillResult(true, null, vueSource);
    }

    public static TemplateAssistedFillResult rejected(String reason) {
        return new TemplateAssistedFillResult(false, reason, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public String getVueSource() {
        return vueSource;
    }
}
