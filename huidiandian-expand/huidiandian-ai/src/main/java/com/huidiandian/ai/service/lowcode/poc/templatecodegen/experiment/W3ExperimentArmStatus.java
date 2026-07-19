package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

/**
 * 单臂实验执行状态。
 */
public enum W3ExperimentArmStatus {
    /** 已完成生成与门禁评估 */
    COMPLETED,
    /** mapping 不符合模板出码资格（不计入模板组成功率） */
    INELIGIBLE,
    /** 生成或填充失败 */
    FAILED
}
