package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;

/**
 * 确定性模板出码 PoC：9 fixture + 安全/契约回归。fixture 非纯模型基线。
 */
class DeterministicVueTemplateGeneratorTest {

    private static final String FIXTURE_DIR = "poc/templatecodegen/fixtures/";
    private static final String[] FIXTURE_FILES = {
            "standard_list_01_progress.json",
            "standard_list_02_notice.json",
            "standard_list_03_task_tree.json",
            "query_list_01_progress.json",
            "query_list_02_order.json",
            "query_list_03_material.json",
            "stats_card_01_progress_overview.json",
            "stats_card_02_order_summary.json",
            "stats_card_03_material_stock.json"
    };

    private final DeterministicVueTemplateGenerator generator = new DeterministicVueTemplateGenerator();
    private final LowcodeVueCodeValidator vueValidator = new LowcodeVueCodeValidator();

    static List<String> fixtureFiles() {
        List<String> list = new ArrayList<>();
        for (String name : FIXTURE_FILES) {
            list.add(name);
        }
        return list;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtureFiles")
    void fixture_generatesSafeDeterministicSkeleton(String fixtureFile) throws IOException {
        JSONObject fixture = loadFixture(fixtureFile);
        MappingPlan plan = new MappingPlan(null, fixture.getJSONObject("mapping"));
        JSONObject overlay = fixture.getJSONObject("overlay");

        TemplateCodegenSpec spec = TemplateCodegenAdapter.from(plan, overlay);
        assertEquals(TemplatePageKind.valueOf(fixture.getString("expectKind")), spec.getPageKind());

        TemplateCodegenResult first = generator.generate(spec);
        TemplateCodegenResult second = generator.generate(spec);
        String vue = first.getVueSource();

        assertEquals(first.getVueSource(), second.getVueSource());
        assertTrue(LowcodeVueTextUtil.looksLikeVueSfc(vue));
        assertTrue(DeterministicVueTemplateGenerator.isLcBlockBalanced(vue), "LC_BLOCK 须成对");
        assertTrue(vue.contains("<template>") && vue.contains("<script setup>") && vue.contains("<style scoped>"));
        assertTrue(first.getModelFillAnchorCount() >= 2);
        assertEquals(-1, first.getLineMultisetDistance());

        assertContainsAll(vue, fixture.getJSONArray("expectContains"), fixture.getString("id"));
        assertAbsentAll(vue, fixture.getJSONArray("expectAbsent"), fixture.getString("id"));

        // 静态规则：无 mapping 表白名单之外的表；无 mock/router/echarts
        String staticResult = vueValidator.validateGeneratedVue(vue, null, null, null, null,
                fixture.getJSONObject("mapping"));
        assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS, staticResult,
                () -> "LowcodeVueCodeValidator: " + staticResult);

        if (spec.getPageKind() == TemplatePageKind.QUERY_LIST) {
            assertTrue(vue.contains("'componentType':"));
            assertFalse(vue.contains("formType"));
        }
        if (spec.getPageKind() != TemplatePageKind.STATS_CARD) {
            assertTrue(vue.contains("table-name=\""));
            assertTrue(vue.contains("ref=\"lcListRef_"));
        } else {
            assertTrue(vue.contains("service-code=\""));
        }
    }

    @Test
    void sampleCoverage_threeKindsTimesThree() throws IOException {
        int standard = 0;
        int query = 0;
        int stats = 0;
        for (String file : FIXTURE_FILES) {
            TemplatePageKind kind = TemplatePageKind.valueOf(loadFixture(file).getString("expectKind"));
            switch (kind) {
                case STANDARD_LIST -> standard++;
                case QUERY_LIST -> query++;
                case STATS_CARD -> stats++;
            }
        }
        assertEquals(3, standard);
        assertEquals(3, query);
        assertEquals(3, stats);
    }

    @Test
    void multiList_refsAreUniqueAndStable() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_a",
                  "visualStyle":{"pageRootClass":"multi-list-page"},
                  "components":[
                    {"slot":"left","label":"左","component":"lc-list","tableName":"lc_a"},
                    {"slot":"right","label":"右","component":"lc-list","tableName":"lc_b"}
                  ],
                  "services":[]
                }
                """));
        String vue = generator.generate(TemplateCodegenAdapter.from(plan, null)).getVueSource();
        assertTrue(vue.contains("ref=\"lcListRef_left\""));
        assertTrue(vue.contains("ref=\"lcListRef_right\""));
        assertTrue(DeterministicVueTemplateGenerator.isLcBlockBalanced(vue));
        assertEquals(2, vue.split("<!-- LC_BLOCK:", -1).length - 1);
        assertEquals(2, vue.split("<!-- /LC_BLOCK -->", -1).length - 1);
    }

    @Test
    void requiredFields_neverBecomeQueryColumns() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-list-page"},
                  "components":[{
                    "slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress",
                    "requiredFields":["secret_col","another_col"]
                  }],
                  "services":[]
                }
                """));
        String vue = generator.generate(TemplateCodegenAdapter.from(plan, new JSONObject())).getVueSource();
        assertFalse(vue.contains("custom-query-columns"));
        assertFalse(vue.contains("secret_col"));
        assertTrue(vue.contains("query_columns"));
        assertEquals(TemplatePageKind.STANDARD_LIST, TemplateCodegenAdapter.from(plan, null).getPageKind());
    }

    @Test
    void stats_rejectsFirstServiceFallback() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-stats-page"},
                  "components":[{
                    "slot":"overview","label":"概览","component":"lc-stats","tableName":"lc_progress"
                  }],
                  "services":[
                    {"serviceCode":"api_stats_unrelated","type":"stats","valueKeys":["a"]},
                    {"serviceCode":"api_stats_other","type":"stats","slot":"other","valueKeys":["b"]}
                  ]
                }
                """));
        assertThrows(IllegalArgumentException.class, () -> TemplateCodegenAdapter.from(plan, null));
    }

    @Test
    void missingTableName_fails() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "visualStyle":{"pageRootClass":"x-page"},
                  "components":[{"slot":"main","label":"列表","component":"lc-list"}],
                  "services":[]
                }
                """));
        assertThrows(IllegalArgumentException.class, () -> TemplateCodegenAdapter.from(plan, null));
    }

    @Test
    void unsafePageRootClass_fallsBack() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"bad class{color:red}"},
                  "components":[{"slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress"}],
                  "services":[]
                }
                """));
        TemplateCodegenSpec spec = TemplateCodegenAdapter.from(plan, null);
        assertEquals(TemplateCodegenAdapter.FALLBACK_PAGE_CLASS, spec.getPageRootClass());
        String vue = generator.generate(spec).getVueSource();
        assertTrue(vue.contains("." + TemplateCodegenAdapter.FALLBACK_PAGE_CLASS));
        assertFalse(vue.contains("color:red"));
    }

    @Test
    void maliciousOverlay_escapedInJsLiteral() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"safe-page"},
                  "components":[{"slot":"main","label":"列表--hack","component":"lc-list","tableName":"lc_progress",
                    "defaultQueryParams":{"k\\"cut":"v\\"end"}}],
                  "services":[]
                }
                """));
        JSONObject overlay = JSON.parseObject("""
                {
                  "queryFields":[{
                    "columnName":"a\\"b",
                    "columnComment":"x'</script><img onerror=1>\\\\y\\nz\\"tail",
                    "componentType":"input"
                  }],
                  "valueLabels":{"totalCount":"标\\"签"}
                }
                """);
        TemplateCodegenSpec spec = TemplateCodegenAdapter.from(plan, overlay);
        String vue = generator.generate(spec).getVueSource();

        assertTrue(vue.contains("\\u0022"), "输入双引号须编为 \\\\u0022，避免 HTML 属性截断");
        assertTrue(vue.contains("\\u003c"));
        assertTrue(vue.contains("\\n"));
        assertFalse(vue.contains("</script><img"));
        // 绑定属性值内不得残留会截断双引号属性的输入片段
        assertFalse(attrBindingContainsBareInputQuote(vue, ":custom-query-columns"));
        assertFalse(attrBindingContainsBareInputQuote(vue, ":default-query-params"));
        assertFalse(vue.contains("a\"b"));
        assertFalse(vue.contains("k\"cut"));
        assertFalse(vue.contains("v\"end"));
        assertFalse(vue.contains("z\"tail"));
        assertFalse(vue.contains("列表--hack"));
        assertTrue(vue.contains("列表 - hack") || vue.contains(" - "));
        assertTrue(DeterministicVueTemplateGenerator.isLcBlockBalanced(vue));
        assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
                vueValidator.validateGeneratedVue(vue, null, null, null, null, plan.getMappingJson()));

        // labels-map 路径同样不得含裸双引号
        MappingPlan statsPlan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"safe-stats-page"},
                  "components":[{"slot":"overview","label":"概览","component":"lc-stats","tableName":"lc_progress",
                    "serviceCode":"api_stats_progress_overview"}],
                  "services":[{"serviceCode":"api_stats_progress_overview","type":"stats","valueKeys":["totalCount"]}]
                }
                """));
        String statsVue = generator.generate(TemplateCodegenAdapter.from(statsPlan,
                JSON.parseObject("{\"valueLabels\":{\"totalCount\":\"标\\\"签\"}}"))).getVueSource();
        assertTrue(statsVue.contains("\\u0022"));
        assertFalse(attrBindingContainsBareInputQuote(statsVue, ":labels-map"));
        assertFalse(statsVue.contains("标\"签"));
        assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
                vueValidator.validateGeneratedVue(statsVue, null, null, null, null, statsPlan.getMappingJson()));
    }

    /** 取出 `:prop="..."` 绑定内容，断言其中不存在未转义的输入双引号字符。 */
    private static boolean attrBindingContainsBareInputQuote(String vue, String attrName) {
        String marker = attrName + "=\"";
        int start = vue.indexOf(marker);
        if (start < 0) {
            return false;
        }
        int valueStart = start + marker.length();
        int end = vue.indexOf("\"\n", valueStart);
        if (end < 0) {
            end = vue.indexOf("\"", valueStart);
        }
        if (end < 0) {
            return true;
        }
        String binding = vue.substring(valueStart, end);
        // 合法内容只有 \\u0022，不应再出现裸 "
        return binding.indexOf('"') >= 0;
    }

    @Test
    void lineMultisetDistance_whenBaselineProvided() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-list-page"},
                  "components":[{"slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress"}],
                  "services":[]
                }
                """));
        TemplateCodegenResult result = generator.generate(TemplateCodegenAdapter.from(plan, null));
        TemplateCodegenResult withBase = result.withBaseline(result.getVueSource().replace("lc_progress", "lc_other"));
        assertTrue(withBase.getLineMultisetDistance() > 0);
    }

    @Test
    void valueKeysOrder_stable() {
        MappingPlan plan = new MappingPlan(null, JSON.parseObject("""
                {
                  "tableName":"lc_progress",
                  "visualStyle":{"pageRootClass":"progress-stats-page"},
                  "components":[{
                    "slot":"overview","label":"概览","component":"lc-stats","tableName":"lc_progress",
                    "serviceCode":"api_stats_progress_overview"
                  }],
                  "services":[{
                    "serviceCode":"api_stats_progress_overview","type":"stats",
                    "valueKeys":["alphaKey","betaKey","gammaKey"]
                  }]
                }
                """));
        String vue = generator.generate(TemplateCodegenAdapter.from(plan,
                JSON.parseObject("{\"valueLabels\":{\"alphaKey\":\"A\",\"betaKey\":\"B\",\"gammaKey\":\"C\"}}")))
                .getVueSource();
        int a = vue.indexOf("alphaKey");
        int b = vue.indexOf("betaKey");
        int c = vue.indexOf("gammaKey");
        assertTrue(a >= 0 && b > a && c > b);
    }

    @Test
    void statsPage_splitStatsInteractionAnchors() {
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
        String vue = generator.generate(TemplateCodegenAdapter.from(plan,
                JSON.parseObject("{\"valueLabels\":{\"totalCount\":\"总数\"}}"))).getVueSource();
        List<String> ids = DeterministicVueTemplateGenerator.collectAnchorIds(vue);
        assertTrue(ids.contains("stats_interaction_template"));
        assertTrue(ids.contains("stats_interaction_script"));
        assertEquals(ids.size(), new java.util.LinkedHashSet<>(ids).size(), "锚点 id 须唯一");
    }

    private static JSONObject loadFixture(String fileName) throws IOException {
        String path = FIXTURE_DIR + fileName;
        try (InputStream in = DeterministicVueTemplateGeneratorTest.class.getClassLoader()
                .getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("fixture 不存在: " + path);
            }
            return JSON.parseObject(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static void assertContainsAll(String source, JSONArray expected, String id) {
        if (expected == null) {
            return;
        }
        for (int i = 0; i < expected.size(); i++) {
            String token = expected.getString(i);
            assertTrue(source.contains(token), id + " 应包含: " + token);
        }
    }

    private static void assertAbsentAll(String source, JSONArray absent, String id) {
        if (absent == null) {
            return;
        }
        for (int i = 0; i < absent.size(); i++) {
            String token = absent.getString(i);
            assertFalse(source.contains(token), id + " 不应包含: " + token);
        }
    }
}
