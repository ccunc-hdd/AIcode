package com.huidiandian.ai.service.lowcode.helper;

import com.huidiandian.ai.adapter.AiGenerationResult;
import com.huidiandian.ai.service.lowcode.pipeline.StepErrorType;
import com.huidiandian.common.utils.StringUtils;

/**
 * 单步骤 LLM 调用指标累加器。
 */
public class StepLlmMetrics {

    private String promptId;
    private String promptVersion;
    private String model;
    private int inputTokens;
    private int outputTokens;
    private int totalTokens;
    private long llmElapsedMs;

    public void bindPrompt(String promptId, String promptVersion) {
        this.promptId = promptId;
        this.promptVersion = promptVersion;
    }

    /**
     * 累加一次 LLM 调用的 token 与耗时。
     */
    public void accumulate(AiGenerationResult result) {
        if (result == null) {
            return;
        }
        if (StringUtils.isNotEmpty(result.getModel())) {
            this.model = result.getModel();
        }
        if (result.getInputTokens() != null) {
            this.inputTokens += result.getInputTokens();
        }
        if (result.getOutputTokens() != null) {
            this.outputTokens += result.getOutputTokens();
        }
        if (result.getTotalTokens() != null) {
            this.totalTokens += result.getTotalTokens();
        }
        if (result.getElapsedMs() != null) {
            this.llmElapsedMs += result.getElapsedMs();
        }
    }

    public String getPromptId() {
        return promptId;
    }

    public String getPromptVersion() {
        return promptVersion;
    }

    public String getModel() {
        return model;
    }

    public int getInputTokens() {
        return inputTokens;
    }

    public int getOutputTokens() {
        return outputTokens;
    }

    public int getTotalTokens() {
        return totalTokens;
    }

    public long getLlmElapsedMs() {
        return llmElapsedMs;
    }

    /**
     * 将步骤错误类型映射为质量日志 error_type 字符串。
     */
    public static String mapErrorType(StepErrorType errorType) {
        if (errorType == null) {
            return "none";
        }
        return switch (errorType) {
            case VALIDATION_ERROR -> "validation_error";
            case RETRYABLE_MODEL_ERROR -> "retryable_model_error";
            case RETRYABLE_RUNTIME_ERROR -> "retryable_runtime_error";
            case USER_ACTION_REQUIRED -> "user_action_required";
            case FATAL_ERROR -> "fatal_error";
        };
    }
}
