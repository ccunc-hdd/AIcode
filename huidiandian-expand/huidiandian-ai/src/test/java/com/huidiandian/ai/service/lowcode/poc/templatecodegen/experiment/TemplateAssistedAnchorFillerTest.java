package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.DeterministicVueTemplateGenerator;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenAdapter;
import com.huidiandian.ai.service.lowcode.poc.templatecodegen.TemplateCodegenResult;

class TemplateAssistedAnchorFillerTest {

    private final DeterministicVueTemplateGenerator generator = new DeterministicVueTemplateGenerator();

    @Test
    void statsPage_anchorIdsAreUnique() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-stats-page"},
                  "components":[{
                    "slot":"overview","label":"概览","component":"lc-stats","tableName":"lc_progress",
                    "serviceCode":"api_stats_progress_overview"
                  }],
                  "services":[{
                    "serviceCode":"api_stats_progress_overview","type":"stats","valueKeys":["totalCount"]
                  }]
                }
                """));
        TemplateCodegenResult skeleton = generator.generate(
                TemplateCodegenAdapter.from(plan, JSON.parseObject("{\"valueLabels\":{\"totalCount\":\"总数\"}}")));
        List<String> anchorIds = skeleton.getModelFillAnchorIds();
        Set<String> unique = new LinkedHashSet<>(anchorIds);
        assertEquals(anchorIds.size(), unique.size());
        assertTrue(anchorIds.contains("stats_interaction_template"));
        assertTrue(anchorIds.contains("stats_interaction_script"));
        assertFalse(anchorIds.contains("stats_interaction"));
    }

    @Test
    void unknownAnchor_rejected() {
        String skeleton = listSkeleton();
        TemplateAssistedFillResult result = TemplateAssistedAnchorFiller.apply(skeleton,
                Map.of("unknown_anchor", "// noop"));
        assertFalse(result.isSuccess());
        assertTrue(result.getRejectionReason().contains("unknown_anchor"));
    }

    @Test
    void fillCannotModifyLcBlockOrTableName() {
        String skeleton = listSkeleton();
        TemplateAssistedFillResult lcBlock = TemplateAssistedAnchorFiller.apply(skeleton,
                Map.of("page_hooks", "<!-- LC_BLOCK: hacked -->"));
        assertFalse(lcBlock.isSuccess());
        assertTrue(lcBlock.getRejectionReason().contains("LC_BLOCK"));

        TemplateAssistedFillResult tableName = TemplateAssistedAnchorFiller.apply(skeleton,
                Map.of("row_actions", "<div table-name=\"hacked\"></div>"));
        assertFalse(tableName.isSuccess());
        assertTrue(tableName.getRejectionReason().contains("table-name"));
    }

    @Test
    void knownAnchorFill_succeedsWithoutProtectedChanges() {
        String skeleton = listSkeleton();
        TemplateAssistedFillResult result = TemplateAssistedAnchorFiller.apply(skeleton,
                Map.of("page_hooks", "const refreshed = () => lcListRef_main.value?.refresh?.();"));
        assertTrue(result.isSuccess());
        assertTrue(result.getVueSource().contains("refreshed"));
        assertTrue(result.getVueSource().contains("table-name=\"lc_progress\""));
        assertTrue(result.getVueSource().contains("<!-- LC_BLOCK: main -->"));
    }

    private static String listSkeleton() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-list-page"},
                  "components":[{"slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress"}],
                  "services":[]
                }
                """));
        DeterministicVueTemplateGenerator gen = new DeterministicVueTemplateGenerator();
        return gen.generate(TemplateCodegenAdapter.from(plan, null)).getVueSource();
    }
}
