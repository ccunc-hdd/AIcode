package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.Collections;
import java.util.List;

/**
 * 五项阈值门禁汇总结果。
 */
public final class TemplateCodegenThresholdGateResult {

    private final boolean passed;
    private final List<TemplateCodegenThresholdCheck> checks;

    public TemplateCodegenThresholdGateResult(boolean passed, List<TemplateCodegenThresholdCheck> checks) {
        this.passed = passed;
        this.checks = checks == null ? List.of() : Collections.unmodifiableList(checks);
    }

    public boolean isPassed() {
        return passed;
    }

    public List<TemplateCodegenThresholdCheck> getChecks() {
        return checks;
    }
}
