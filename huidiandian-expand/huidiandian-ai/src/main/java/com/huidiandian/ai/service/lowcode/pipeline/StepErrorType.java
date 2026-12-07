package com.huidiandian.ai.service.lowcode.pipeline;

/**
 * 步骤级错误分类（借鉴 OpenHands：可恢复 vs 致命）。
 */
public enum StepErrorType {

    /** 领域硬校验失败，可回灌模型重试 */
    VALIDATION_ERROR,

    /** 模型输出格式/内容问题，可重试 */
    RETRYABLE_MODEL_ERROR,

    /** 运行时瞬时故障（超时、限流等），可重试 */
    RETRYABLE_RUNTIME_ERROR,

    /** 需要用户确认或补充输入 */
    USER_ACTION_REQUIRED,

    /** 鉴权、配额、环境不可用等，应快速失败 */
    FATAL_ERROR
}
