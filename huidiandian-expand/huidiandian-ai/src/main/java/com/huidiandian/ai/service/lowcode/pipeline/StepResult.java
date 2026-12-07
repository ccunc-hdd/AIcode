package com.huidiandian.ai.service.lowcode.pipeline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 统一步骤结果外壳，供 W1/W2/W3 复用。
 *
 * @param <T> 步骤产出类型
 */
public class StepResult<T> {

    public static final String STEP_W1 = "W1";
    public static final String STEP_W2 = "W2";
    public static final String STEP_W3 = "W3";

    private String stepId;
    private StepStatus status;
    private int attempt;
    private T output;
    private StepErrorType errorType;
    private final List<ValidationIssue> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private long startedAt;
    private long finishedAt;
    private String model;
    private String promptId;
    private String promptVersion;
    private Integer tokenUsage;
    private String summary;

    public static <T> StepResult<T> succeeded(String stepId, int attempt, T output) {
        StepResult<T> result = new StepResult<>();
        result.stepId = stepId;
        result.status = StepStatus.SUCCEEDED;
        result.attempt = attempt;
        result.output = output;
        result.finishedAt = System.currentTimeMillis();
        return result;
    }

    public static <T> StepResult<T> retryableFailed(String stepId, int attempt, StepErrorType errorType,
            List<ValidationIssue> errors, String summary) {
        StepResult<T> result = new StepResult<>();
        result.stepId = stepId;
        result.status = StepStatus.RETRYABLE_FAILED;
        result.attempt = attempt;
        result.errorType = errorType != null ? errorType : StepErrorType.VALIDATION_ERROR;
        result.summary = summary;
        result.finishedAt = System.currentTimeMillis();
        if (errors != null) {
            result.errors.addAll(errors);
        }
        return result;
    }

    public static <T> StepResult<T> fatalFailed(String stepId, int attempt, String summary) {
        StepResult<T> result = new StepResult<>();
        result.stepId = stepId;
        result.status = StepStatus.FATAL_FAILED;
        result.attempt = attempt;
        result.errorType = StepErrorType.FATAL_ERROR;
        result.summary = summary;
        result.finishedAt = System.currentTimeMillis();
        return result;
    }

    public boolean isSucceeded() {
        return status == StepStatus.SUCCEEDED;
    }

    public long getElapsedMs() {
        if (startedAt <= 0 || finishedAt <= 0) {
            return 0L;
        }
        return Math.max(0L, finishedAt - startedAt);
    }

    public String getStepId() {
        return stepId;
    }

    public void setStepId(String stepId) {
        this.stepId = stepId;
    }

    public StepStatus getStatus() {
        return status;
    }

    public void setStatus(StepStatus status) {
        this.status = status;
    }

    public int getAttempt() {
        return attempt;
    }

    public void setAttempt(int attempt) {
        this.attempt = attempt;
    }

    public T getOutput() {
        return output;
    }

    public void setOutput(T output) {
        this.output = output;
    }

    public StepErrorType getErrorType() {
        return errorType;
    }

    public void setErrorType(StepErrorType errorType) {
        this.errorType = errorType;
    }

    public List<ValidationIssue> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public void addError(ValidationIssue issue) {
        if (issue != null) {
            errors.add(issue);
        }
    }

    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    public void addWarning(String warning) {
        if (warning != null && !warning.isEmpty()) {
            warnings.add(warning);
        }
    }

    public long getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(long startedAt) {
        this.startedAt = startedAt;
    }

    public long getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(long finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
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

    public Integer getTokenUsage() {
        return tokenUsage;
    }

    public void setTokenUsage(Integer tokenUsage) {
        this.tokenUsage = tokenUsage;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }
}
