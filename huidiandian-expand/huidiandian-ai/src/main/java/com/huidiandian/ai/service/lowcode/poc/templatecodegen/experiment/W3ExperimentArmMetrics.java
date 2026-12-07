package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

/**
 * 单臂 W3 生成结果（含 token / 门禁 / 耗时）。
 */
public final class W3ExperimentArmMetrics {

    private final W3GenerationMode mode;
    private final W3ExperimentArmStatus status;
    private final String rejectionReason;
    private final boolean firstRoundCompilePassed;
    private final boolean finalCompilePassed;
    private final String staticValidationError;
    private final String compileValidationError;
    private final int inputTokens;
    private final int outputTokens;
    private final long elapsedMs;
    /**
     * 相对 pure_model 的行多重集距离；-1 表示不适用（pure 组或无基线）。
     * 仅供客观对照，非 Git diff「无关改动行数」结论。
     */
    private final int lineMultisetDistance;
    private final String vueSource;

    private W3ExperimentArmMetrics(W3GenerationMode mode, W3ExperimentArmStatus status, String rejectionReason,
            boolean firstRoundCompilePassed, boolean finalCompilePassed, String staticValidationError,
            String compileValidationError, int inputTokens, int outputTokens, long elapsedMs,
            int lineMultisetDistance, String vueSource) {
        this.mode = mode;
        this.status = status;
        this.rejectionReason = rejectionReason;
        this.firstRoundCompilePassed = firstRoundCompilePassed;
        this.finalCompilePassed = finalCompilePassed;
        this.staticValidationError = staticValidationError;
        this.compileValidationError = compileValidationError;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.elapsedMs = elapsedMs;
        this.lineMultisetDistance = lineMultisetDistance;
        this.vueSource = vueSource;
    }

    public static W3ExperimentArmMetrics ineligible(W3GenerationMode mode, String rejectionReason) {
        return new W3ExperimentArmMetrics(mode, W3ExperimentArmStatus.INELIGIBLE, rejectionReason,
                false, false, null, null, 0, 0, 0L, -1, null);
    }

    public static W3ExperimentArmMetrics failed(W3GenerationMode mode, String rejectionReason) {
        return new W3ExperimentArmMetrics(mode, W3ExperimentArmStatus.FAILED, rejectionReason,
                false, false, null, null, 0, 0, 0L, -1, null);
    }

    public static Builder builder(W3GenerationMode mode) {
        return new Builder(mode);
    }

    public W3GenerationMode getMode() {
        return mode;
    }

    public W3ExperimentArmStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public boolean isFirstRoundCompilePassed() {
        return firstRoundCompilePassed;
    }

    public boolean isFinalCompilePassed() {
        return finalCompilePassed;
    }

    public String getStaticValidationError() {
        return staticValidationError;
    }

    public String getCompileValidationError() {
        return compileValidationError;
    }

    public int getInputTokens() {
        return inputTokens;
    }

    public int getOutputTokens() {
        return outputTokens;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public int getLineMultisetDistance() {
        return lineMultisetDistance;
    }

    public String getVueSource() {
        return vueSource;
    }

    public static final class Builder {
        private final W3GenerationMode mode;
        private W3ExperimentArmStatus status = W3ExperimentArmStatus.COMPLETED;
        private String rejectionReason;
        private boolean firstRoundCompilePassed;
        private boolean finalCompilePassed;
        private String staticValidationError;
        private String compileValidationError;
        private int inputTokens;
        private int outputTokens;
        private long elapsedMs;
        private int lineMultisetDistance = -1;
        private String vueSource;

        private Builder(W3GenerationMode mode) {
            this.mode = mode;
        }

        public Builder status(W3ExperimentArmStatus status) {
            this.status = status;
            return this;
        }

        public Builder rejectionReason(String rejectionReason) {
            this.rejectionReason = rejectionReason;
            return this;
        }

        public Builder firstRoundCompilePassed(boolean passed) {
            this.firstRoundCompilePassed = passed;
            return this;
        }

        public Builder finalCompilePassed(boolean passed) {
            this.finalCompilePassed = passed;
            return this;
        }

        public Builder staticValidationError(String staticValidationError) {
            this.staticValidationError = staticValidationError;
            return this;
        }

        public Builder compileValidationError(String compileValidationError) {
            this.compileValidationError = compileValidationError;
            return this;
        }

        public Builder inputTokens(int inputTokens) {
            this.inputTokens = inputTokens;
            return this;
        }

        public Builder outputTokens(int outputTokens) {
            this.outputTokens = outputTokens;
            return this;
        }

        public Builder elapsedMs(long elapsedMs) {
            this.elapsedMs = elapsedMs;
            return this;
        }

        public Builder lineMultisetDistance(int lineMultisetDistance) {
            this.lineMultisetDistance = lineMultisetDistance;
            return this;
        }

        public Builder vueSource(String vueSource) {
            this.vueSource = vueSource;
            return this;
        }

        public W3ExperimentArmMetrics build() {
            return new W3ExperimentArmMetrics(mode, status, rejectionReason, firstRoundCompilePassed,
                    finalCompilePassed, staticValidationError, compileValidationError, inputTokens, outputTokens,
                    elapsedMs, lineMultisetDistance, vueSource);
        }
    }
}
