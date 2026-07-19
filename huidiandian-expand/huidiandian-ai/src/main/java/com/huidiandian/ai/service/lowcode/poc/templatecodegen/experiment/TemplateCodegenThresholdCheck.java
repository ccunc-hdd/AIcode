package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 单项阈值检查结果。
 */
public final class TemplateCodegenThresholdCheck {

    public static final String CHECK_FIRST_ROUND_COMPILE = "first_round_compile_pass_rate";
    public static final String CHECK_AVG_INPUT_TOKENS = "avg_input_tokens";
    public static final String CHECK_LINE_MULTSET_DISTANCE = "line_multiset_distance";
    public static final String CHECK_P95_ELAPSED = "p95_elapsed_ms";
    public static final String CHECK_MANUAL_ACCEPTANCE = "manual_acceptance_rate";

    private final String name;
    private final boolean passed;
    private final String actualDescription;
    private final String thresholdDescription;
    private final String limitationNote;

    public TemplateCodegenThresholdCheck(String name, boolean passed, String actualDescription,
            String thresholdDescription, String limitationNote) {
        this.name = name;
        this.passed = passed;
        this.actualDescription = actualDescription;
        this.thresholdDescription = thresholdDescription;
        this.limitationNote = limitationNote;
    }

    public String getName() {
        return name;
    }

    public boolean isPassed() {
        return passed;
    }

    public String getActualDescription() {
        return actualDescription;
    }

    public String getThresholdDescription() {
        return thresholdDescription;
    }

    public String getLimitationNote() {
        return limitationNote;
    }
}
