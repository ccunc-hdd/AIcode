package com.huidiandian.ai.service.lowcode.pipeline;

/**
 * 单条结构化校验问题，用于回灌模型。
 */
public class ValidationIssue {

    /** TABLE_NOT_IN_WHITELIST / COLUMN_NOT_IN_WHITELIST / TOO_MANY_SERVICES / INVALID_COMPONENT / MISSING_REQUIRED_FIELD */
    private String errorType;

    /** JSONPath，如 components[2].tableName */
    private String errorPath;

    /** 期望说明或候选摘要 */
    private String expected;

    /** 修复指令 */
    private String fixInstruction;

    public ValidationIssue() {
    }

    public ValidationIssue(String errorType, String errorPath, String expected, String fixInstruction) {
        this.errorType = errorType;
        this.errorPath = errorPath;
        this.expected = expected;
        this.fixInstruction = fixInstruction;
    }

    public static ValidationIssue of(String errorType, String errorPath, String expected, String fixInstruction) {
        return new ValidationIssue(errorType, errorPath, expected, fixInstruction);
    }

    public String getErrorType() {
        return errorType;
    }

    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    public String getErrorPath() {
        return errorPath;
    }

    public void setErrorPath(String errorPath) {
        this.errorPath = errorPath;
    }

    public String getExpected() {
        return expected;
    }

    public void setExpected(String expected) {
        this.expected = expected;
    }

    public String getFixInstruction() {
        return fixInstruction;
    }

    public void setFixInstruction(String fixInstruction) {
        this.fixInstruction = fixInstruction;
    }

    /**
     * 压缩为单行回灌文本。
     */
    public String toFeedbackLine() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(errorType).append("]");
        if (errorPath != null && !errorPath.isEmpty()) {
            sb.append(" path=").append(errorPath);
        }
        if (expected != null && !expected.isEmpty()) {
            sb.append(" expected=").append(expected);
        }
        if (fixInstruction != null && !fixInstruction.isEmpty()) {
            sb.append(" fix=").append(fixInstruction);
        }
        return sb.toString();
    }
}
