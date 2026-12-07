package com.huidiandian.ai.service.lowcode.helper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.pipeline.StepResult;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * W1/W2/W3 步骤质量遥测安全写入：失败仅 warn，不阻断主流程。
 */
@Component
public class AiLowcodeStepQualityLogWriter {

    private static final Logger log = LoggerFactory.getLogger(AiLowcodeStepQualityLogWriter.class);

    @Autowired
    private IAiLowcodeStepQualityLogService qualityLogService;

    /**
     * 记录单步骤质量遥测；异常吞掉。
     *
     * @return true 表示落库成功
     */
    public boolean safeRecord(LowcodeConversionContext ctx, StepQualityRecord record) {
        if (ctx == null || record == null || StringUtils.isEmpty(record.getStepId())) {
            return false;
        }
        try {
            AiLowcodeStepQualityLog row = new AiLowcodeStepQualityLog();
            row.setTraceId(ctx.getTraceId());
            row.setTemplateId(resolveTemplateId(ctx));
            row.setStepId(record.getStepId());
            row.setModel(record.getModel());
            row.setPromptId(record.getPromptId());
            row.setPromptVersion(record.getPromptVersion());
            row.setFirstPass(record.isFirstPass() ? 1 : 0);
            row.setFinalPass(record.isFinalPass() ? 1 : 0);
            row.setAttemptCount(record.getAttemptCount());
            row.setInputTokens(nullIfZero(record.getInputTokens()));
            row.setOutputTokens(nullIfZero(record.getOutputTokens()));
            row.setTotalTokens(nullIfZero(record.getTotalTokens()));
            row.setLlmElapsedMs(record.getLlmElapsedMs() > 0 ? record.getLlmElapsedMs() : null);
            row.setStepElapsedMs(record.getStepElapsedMs() > 0 ? record.getStepElapsedMs() : null);
            row.setErrorType(StringUtils.isNotEmpty(record.getErrorType()) ? record.getErrorType() : "none");
            row.setGoldenSampleCount(record.getGoldenSampleCount());
            row.setSchemaLinkingEnabled(record.getSchemaLinkingEnabled());
            int rows = qualityLogService.insert(row);
            return rows > 0;
        } catch (Exception e) {
            log.warn("写入 ai_lowcode_step_quality_log 失败（不影响主流程）: stepId={}, err={}",
                    record.getStepId(), e.getMessage());
            return false;
        }
    }

    private static Integer nullIfZero(int value) {
        return value > 0 ? value : null;
    }

    private Long resolveTemplateId(LowcodeConversionContext ctx) {
        AgentConvertReqVo vo = ctx.getVo();
        if (vo != null && StringUtils.isNotEmpty(vo.getTemplateId())) {
            try {
                return Long.parseLong(vo.getTemplateId().trim());
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        SysLcPageSource source = ctx.getSource();
        return source != null ? source.getId() : null;
    }

    /**
     * 从 StepResult 与 LLM 指标构建并落库质量记录。
     */
    public void recordStepOutcome(LowcodeConversionContext ctx, StepResult<?> stepResult,
            StepLlmMetrics llmMetrics, long startedAt, Integer goldenSampleCount,
            Integer schemaLinkingEnabled) {
        if (stepResult == null) {
            return;
        }
        applyLlmMeta(stepResult, llmMetrics);
        StepQualityRecord record = new StepQualityRecord();
        record.setStepId(stepResult.getStepId());
        record.setPromptId(llmMetrics != null ? llmMetrics.getPromptId() : stepResult.getPromptId());
        record.setPromptVersion(llmMetrics != null ? llmMetrics.getPromptVersion() : stepResult.getPromptVersion());
        record.setModel(llmMetrics != null ? llmMetrics.getModel() : stepResult.getModel());
        record.setFirstPass(stepResult.isSucceeded() && stepResult.getAttempt() == 0);
        record.setFinalPass(stepResult.isSucceeded());
        record.setAttemptCount(stepResult.getAttempt());
        if (llmMetrics != null) {
            record.setInputTokens(llmMetrics.getInputTokens());
            record.setOutputTokens(llmMetrics.getOutputTokens());
            record.setTotalTokens(llmMetrics.getTotalTokens());
            record.setLlmElapsedMs(llmMetrics.getLlmElapsedMs());
        }
        record.setStepElapsedMs(stepResult.getElapsedMs() > 0
                ? stepResult.getElapsedMs()
                : Math.max(0L, System.currentTimeMillis() - startedAt));
        record.setErrorType(stepResult.isSucceeded()
                ? "none"
                : StepLlmMetrics.mapErrorType(stepResult.getErrorType()));
        record.setGoldenSampleCount(goldenSampleCount);
        record.setSchemaLinkingEnabled(schemaLinkingEnabled);
        safeRecord(ctx, record);
    }

    /**
     * 将 prompt/model/token 写入 StepResult。
     */
    public static void applyLlmMeta(StepResult<?> stepResult, StepLlmMetrics llmMetrics) {
        if (stepResult == null || llmMetrics == null) {
            return;
        }
        stepResult.setPromptId(llmMetrics.getPromptId());
        stepResult.setPromptVersion(llmMetrics.getPromptVersion());
        stepResult.setModel(llmMetrics.getModel());
        if (llmMetrics.getTotalTokens() > 0) {
            stepResult.setTokenUsage(llmMetrics.getTotalTokens());
        }
    }

    /**
     * 单步骤质量记录 DTO。
     */
    public static class StepQualityRecord {

        private String stepId;
        private String promptId;
        private String promptVersion;
        private String model;
        private boolean firstPass;
        private boolean finalPass;
        private int attemptCount;
        private int inputTokens;
        private int outputTokens;
        private int totalTokens;
        private long llmElapsedMs;
        private long stepElapsedMs;
        private String errorType;
        private Integer goldenSampleCount;
        private Integer schemaLinkingEnabled;

        public String getStepId() {
            return stepId;
        }

        public void setStepId(String stepId) {
            this.stepId = stepId;
        }

        public String getPromptId() {
            return promptId;
        }

        public void setPromptId(String promptId) {
            this.promptId = promptId;
        }

        public String getPromptVersion() {
            return promptVersion;
        }

        public void setPromptVersion(String promptVersion) {
            this.promptVersion = promptVersion;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public boolean isFirstPass() {
            return firstPass;
        }

        public void setFirstPass(boolean firstPass) {
            this.firstPass = firstPass;
        }

        public boolean isFinalPass() {
            return finalPass;
        }

        public void setFinalPass(boolean finalPass) {
            this.finalPass = finalPass;
        }

        public int getAttemptCount() {
            return attemptCount;
        }

        public void setAttemptCount(int attemptCount) {
            this.attemptCount = attemptCount;
        }

        public int getInputTokens() {
            return inputTokens;
        }

        public void setInputTokens(int inputTokens) {
            this.inputTokens = inputTokens;
        }

        public int getOutputTokens() {
            return outputTokens;
        }

        public void setOutputTokens(int outputTokens) {
            this.outputTokens = outputTokens;
        }

        public int getTotalTokens() {
            return totalTokens;
        }

        public void setTotalTokens(int totalTokens) {
            this.totalTokens = totalTokens;
        }

        public long getLlmElapsedMs() {
            return llmElapsedMs;
        }

        public void setLlmElapsedMs(long llmElapsedMs) {
            this.llmElapsedMs = llmElapsedMs;
        }

        public long getStepElapsedMs() {
            return stepElapsedMs;
        }

        public void setStepElapsedMs(long stepElapsedMs) {
            this.stepElapsedMs = stepElapsedMs;
        }

        public String getErrorType() {
            return errorType;
        }

        public void setErrorType(String errorType) {
            this.errorType = errorType;
        }

        public Integer getGoldenSampleCount() {
            return goldenSampleCount;
        }

        public void setGoldenSampleCount(Integer goldenSampleCount) {
            this.goldenSampleCount = goldenSampleCount;
        }

        public Integer getSchemaLinkingEnabled() {
            return schemaLinkingEnabled;
        }

        public void setSchemaLinkingEnabled(Integer schemaLinkingEnabled) {
            this.schemaLinkingEnabled = schemaLinkingEnabled;
        }
    }
}
