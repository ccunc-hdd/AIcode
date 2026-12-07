package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;

class TemplateCodegenAdapterEligibilityTest {

    @Test
    void mixedListAndStats_ineligibleWithReason() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "components":[
                    {"slot":"main","component":"lc-list","tableName":"lc_progress"},
                    {"slot":"overview","component":"lc-stats","tableName":"lc_progress","serviceCode":"api_x"}
                  ],
                  "services":[{"serviceCode":"api_x","type":"stats","valueKeys":["a"]}]
                }
                """));
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(plan, null);
        assertFalse(eligibility.isEligible());
        assertEquals("PoC 不支持同一 mapping 同时含 lc-list 与 lc-stats", eligibility.getRejectionReason());
    }

    @Test
    void missingTableName_ineligibleWithReason() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "components":[{"slot":"main","component":"lc-list"}],
                  "services":[]
                }
                """));
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(plan, null);
        assertFalse(eligibility.isEligible());
        assertTrue(eligibility.getRejectionReason().contains("tableName"));
    }

    @Test
    void requiredFields_neverInferQueryList() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "components":[{
                    "slot":"main","component":"lc-list","tableName":"lc_progress",
                    "requiredFields":["secret_col"]
                  }],
                  "services":[]
                }
                """));
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(plan, new JSONObject());
        assertTrue(eligibility.isEligible());
        assertEquals(TemplatePageKind.STANDARD_LIST, eligibility.getInferredKind());
    }

    @Test
    void overlayQueryFields_eligibleAsQueryList() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "components":[{"slot":"main","component":"lc-list","tableName":"lc_progress"}],
                  "services":[]
                }
                """));
        JSONObject overlay = JSON.parseObject("""
                {"queryFields":[{"columnName":"name","columnComment":"名称","componentType":"input"}]}
                """);
        TemplateCodegenEligibility eligibility = TemplateCodegenAdapter.checkEligibility(plan, overlay);
        assertTrue(eligibility.isEligible());
        assertEquals(TemplatePageKind.QUERY_LIST, eligibility.getInferredKind());
    }
}
