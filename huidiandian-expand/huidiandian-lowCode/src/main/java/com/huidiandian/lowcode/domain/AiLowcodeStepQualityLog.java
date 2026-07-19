package com.huidiandian.lowcode.domain;

import java.util.Date;

/**
 * 低代码 AI 步骤质量遥测日志 ai_lowcode_step_quality_log
 */
public class AiLowcodeStepQualityLog {

    private Long id;

    /** 全链路追踪 ID */
    private String traceId;

    /** 页面模板 ID */
    private Long templateId;

    /** 步骤：W1 / W2 / W3 */
    private String stepId;

    /** LLM 模型名 */
    private String model;

    /** 提示词 ID */
    private String promptId;

    /** 原始模板内容 SHA-256 */
    private String promptVersion;

    /** 首次 attempt 是否通过：1 是 0 否 */
    private Integer firstPass;

    /** 步骤最终是否成功：1 是 0 否 */
    private Integer finalPass;

    /** 真实重试次数 */
    private Integer attemptCount;

    /** 累计输入 token */
    private Integer inputTokens;

    /** 累计输出 token */
    private Integer outputTokens;

    /** 累计总 token */
    private Integer totalTokens;

    /** LLM 调用累计耗时(ms) */
    private Long llmElapsedMs;

    /** 步骤总耗时(ms) */
    private Long stepElapsedMs;

    /** 失败错误分类 */
    private String errorType;

    /** W2 Golden SQL 样本数 */
    private Integer goldenSampleCount;

    /** W2 是否启用 Schema Linking：1 是 0 否 */
    private Integer schemaLinkingEnabled;

    private Date createTime;

    /** 查询条件：开始时间（非表字段） */
    private transient String beginTime;

    /** 查询条件：结束时间（非表字段） */
    private transient String endTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getStepId() {
        return stepId;
    }

    public void setStepId(String stepId) {
        this.stepId = stepId;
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

    public Integer getFirstPass() {
        return firstPass;
    }

    public void setFirstPass(Integer firstPass) {
        this.firstPass = firstPass;
    }

    public Integer getFinalPass() {
        return finalPass;
    }

    public void setFinalPass(Integer finalPass) {
        this.finalPass = finalPass;
    }

    public Integer getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(Integer attemptCount) {
        this.attemptCount = attemptCount;
    }

    public Integer getInputTokens() {
        return inputTokens;
    }

    public void setInputTokens(Integer inputTokens) {
        this.inputTokens = inputTokens;
    }

    public Integer getOutputTokens() {
        return outputTokens;
    }

    public void setOutputTokens(Integer outputTokens) {
        this.outputTokens = outputTokens;
    }

    public Integer getTotalTokens() {
        return totalTokens;
    }

    public void setTotalTokens(Integer totalTokens) {
        this.totalTokens = totalTokens;
    }

    public Long getLlmElapsedMs() {
        return llmElapsedMs;
    }

    public void setLlmElapsedMs(Long llmElapsedMs) {
        this.llmElapsedMs = llmElapsedMs;
    }

    public Long getStepElapsedMs() {
        return stepElapsedMs;
    }

    public void setStepElapsedMs(Long stepElapsedMs) {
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

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getBeginTime() {
        return beginTime;
    }

    public void setBeginTime(String beginTime) {
        this.beginTime = beginTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }
}
