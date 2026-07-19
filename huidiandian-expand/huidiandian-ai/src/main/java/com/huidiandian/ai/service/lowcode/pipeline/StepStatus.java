package com.huidiandian.ai.service.lowcode.pipeline;

/**
 * 流水线步骤执行状态。
 */
public enum StepStatus {

    /** 成功 */
    SUCCEEDED,

    /** 可重试失败（模型输出或校验未通过） */
    RETRYABLE_FAILED,

    /** 致命失败（鉴权、配额、环境不可用等） */
    FATAL_FAILED,

    /** 需要用户确认后再继续 */
    USER_ACTION_REQUIRED
}
