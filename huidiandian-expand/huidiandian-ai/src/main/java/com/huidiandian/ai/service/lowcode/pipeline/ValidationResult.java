package com.huidiandian.ai.service.lowcode.pipeline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 校验结果：valid + 结构化错误集合（借鉴 VTJ ComponentValidator 返回形态）。
 */
public class ValidationResult {

    private boolean valid;
    private final List<ValidationIssue> errors = new ArrayList<>();
    private final List<String> illegalItems = new ArrayList<>();

    public static ValidationResult ok() {
        ValidationResult result = new ValidationResult();
        result.valid = true;
        return result;
    }

    public static ValidationResult fail(List<ValidationIssue> issues) {
        ValidationResult result = new ValidationResult();
        result.valid = false;
        if (issues != null) {
            result.errors.addAll(issues);
            for (ValidationIssue issue : issues) {
                if (issue != null && issue.getErrorPath() != null) {
                    result.illegalItems.add(issue.getErrorPath());
                }
            }
        }
        return result;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<ValidationIssue> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public void addError(ValidationIssue issue) {
        if (issue == null) {
            return;
        }
        this.valid = false;
        this.errors.add(issue);
        if (issue.getErrorPath() != null) {
            this.illegalItems.add(issue.getErrorPath());
        }
    }

    public List<String> getIllegalItems() {
        return Collections.unmodifiableList(illegalItems);
    }

    /**
     * 生成注入重试 Prompt 的结构化反馈（错误条数上限 10）。
     * <p>
     * 默认标题偏通用；W1/W2 等步骤应传入专属标题，避免互相串文案。
     */
    public String toRetryFeedback() {
        return toRetryFeedback("校验未通过，请只修正相关字段，不要重写其它部分");
    }

    /**
     * @param header 反馈标题（不含首尾【】）
     */
    public String toRetryFeedback(String header) {
        if (valid || errors.isEmpty()) {
            return "";
        }
        String title = header != null && !header.isEmpty()
                ? header
                : "校验未通过，请只修正相关字段，不要重写其它部分";
        StringBuilder sb = new StringBuilder();
        sb.append("【").append(title).append("】\n");
        int limit = Math.min(errors.size(), 10);
        for (int i = 0; i < limit; i++) {
            sb.append(i + 1).append(". ").append(errors.get(i).toFeedbackLine()).append("\n");
        }
        if (errors.size() > limit) {
            sb.append("... 另有 ").append(errors.size() - limit).append(" 条错误已省略\n");
        }
        return sb.toString();
    }
}
