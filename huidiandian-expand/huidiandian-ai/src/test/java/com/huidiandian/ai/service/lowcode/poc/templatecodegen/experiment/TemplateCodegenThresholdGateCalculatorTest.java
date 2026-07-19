package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class TemplateCodegenThresholdGateCalculatorTest {

    @Test
    void allFiveChecksMustPass() {
        W3ExperimentAggregateMetrics pure = new W3ExperimentAggregateMetrics(
                W3GenerationMode.PURE_MODEL, 10, 5, 10_000L, 200L, 10,
                List.of(20_000L, 25_000L, 30_000L, 35_000L, 40_000L, 45_000L, 50_000L, 55_000L, 60_000L, 65_000L),
                null, null);
        W3ExperimentAggregateMetrics template = new W3ExperimentAggregateMetrics(
                W3GenerationMode.TEMPLATE_ASSISTED, 10, 8, 6_000L, 80L, 10,
                List.of(22_000L, 26_000L, 31_000L, 36_000L, 41_000L, 46_000L, 51_000L, 56_000L, 61_000L, 70_000L),
                null, null)
                .withManualAcceptance(9, 10);

        TemplateCodegenThresholdGateResult result = TemplateCodegenThresholdGateCalculator.evaluate(template, pure);
        assertTrue(result.isPassed());
        assertEquals(5, result.getChecks().size());
        assertTrue(result.getChecks().stream().allMatch(TemplateCodegenThresholdCheck::isPassed));
    }

    @Test
    void failingOneCheckFailsGate() {
        W3ExperimentAggregateMetrics pure = new W3ExperimentAggregateMetrics(
                W3GenerationMode.PURE_MODEL, 10, 8, 10_000L, 200L, 10,
                List.of(30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L),
                null, null);
        W3ExperimentAggregateMetrics template = new W3ExperimentAggregateMetrics(
                W3GenerationMode.TEMPLATE_ASSISTED, 10, 8, 6_000L, 80L, 10,
                List.of(30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L),
                null, null)
                .withManualAcceptance(9, 10);

        TemplateCodegenThresholdGateResult result = TemplateCodegenThresholdGateCalculator.evaluate(template, pure);
        assertFalse(result.isPassed());
        TemplateCodegenThresholdCheck firstRound = result.getChecks().stream()
                .filter(c -> TemplateCodegenThresholdCheck.CHECK_FIRST_ROUND_COMPILE.equals(c.getName()))
                .findFirst()
                .orElseThrow();
        assertFalse(firstRound.isPassed());
    }

    @Test
    void manualAcceptanceMissing_failsGate() {
        W3ExperimentAggregateMetrics pure = new W3ExperimentAggregateMetrics(
                W3GenerationMode.PURE_MODEL, 10, 5, 10_000L, 200L, 10,
                List.of(30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L),
                null, null);
        W3ExperimentAggregateMetrics template = new W3ExperimentAggregateMetrics(
                W3GenerationMode.TEMPLATE_ASSISTED, 10, 8, 6_000L, 80L, 10,
                List.of(30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L, 30_000L),
                null, null);

        TemplateCodegenThresholdGateResult result = TemplateCodegenThresholdGateCalculator.evaluate(template, pure);
        assertFalse(result.isPassed());
        TemplateCodegenThresholdCheck manual = result.getChecks().stream()
                .filter(c -> TemplateCodegenThresholdCheck.CHECK_MANUAL_ACCEPTANCE.equals(c.getName()))
                .findFirst()
                .orElseThrow();
        assertFalse(manual.isPassed());
        assertTrue(manual.getActualDescription().contains("未填写"));
    }
}
