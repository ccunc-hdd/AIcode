package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchApplier.NearestSnippet;

/**
 * W3 阶段二：错误压缩、领域静态规则、SEARCH 最近似诊断。
 */
class LowcodeVueStage2GateTest {

    private final LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();

    @Test
    void compressor_limitsAndExtractsSnippet() {
        String raw = "error: src/App.vue:12:5 Unexpected token\n"
                + "error: foo\nerror: bar\nerror: baz\nerror: a\nerror: b\n"
                + "error: c\nerror: d\nerror: e\nerror: f\nerror: g\nerror: h\nerror: i";
        String vue = "L1\nL2\nL3\nL4\nL5\nL6\nL7\nL8\nL9\nL10\nL11\nBAD_LINE\nL13\nL14";
        String compressed = LowcodeVueBuildErrorCompressor.compress(raw, vue);
        assertTrue(compressed.contains("最多 10 条"));
        assertTrue(compressed.contains("另有"));
        assertTrue(compressed.contains("相关源码片段"));
        assertTrue(compressed.contains("12|"));
        assertTrue(compressed.contains("只修复上述错误"));
    }

    @Test
    void compressor_prefersFrameAbsoluteLineOverScriptRelativeLoc() {
        // Vite (80:13) 是 script 相对行；frame 的 231| 才是整文件绝对行
        String raw = "[vue/compiler-sfc] Unexpected token, expected \",\" (80:13)\n\n"
                + "Page.vue\n"
                + "231|      lcListRef.value.queryParams = {\n"
                + "232|        ...lcListRef.value.queryParams,\n"
                + "233|      lcListRef.value.fetchData();\n";
        StringBuilder vue = new StringBuilder();
        for (int i = 1; i <= 235; i++) {
            if (i == 233) {
                vue.append("BAD_FETCH\n");
            } else {
                vue.append("L").append(i).append("\n");
            }
        }
        String compressed = LowcodeVueBuildErrorCompressor.compress(raw, vue.toString());
        assertTrue(compressed.contains("约第 231 行附近"));
        assertTrue(compressed.contains("BAD_FETCH"));
        assertFalse(compressed.contains("约第 80 行附近"));
    }

    @Test
    void writeRules_rejectEchartsAndRouterPushAndMock() {
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\nimport * as echarts from 'echarts'\n</script>", null)
                .contains("echarts"));
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\nrouter.push('/x')\n</script>", null)
                .contains("router.push"));
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\nconst mockList = ref([{ id: 1, name: 'a' }])\n</script>", null)
                .contains("mock"));
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\ngetLcData('lc_xxx/' + id)\n</script>", null)
                .contains("路径拼接"));
    }

    @Test
    void rewriteHardcodedMockRefArrays_emptiesNamedAndLongObjectArrays() {
        String vue = "<template><div/></template>\n<script setup>\n"
                + "const mockList = ref([{ id: 1, name: 'a' }])\n"
                + "const chartRows = ref([\n"
                + "  { status: '待处理', count: 12 },\n"
                + "  { status: '已完成', count: 34 }\n"
                + "])\n"
                + "const tiny = ref([{ a: 1 }])\n"
                + "const ids = ref([1, 2, 3])\n"
                + "</script>";
        String fixed = validator.rewriteHardcodedMockRefArrays(vue);
        assertTrue(fixed.contains("const mockList = ref([])"), fixed);
        assertTrue(fixed.contains("const chartRows = ref([])"), fixed);
        // 短对象数组（<40）且非命名 mock：保留
        assertTrue(fixed.contains("const tiny = ref([{ a: 1 }])"), fixed);
        // 非对象数组：保留
        assertTrue(fixed.contains("const ids = ref([1, 2, 3])"), fixed);
        assertEquals(null, validator.validateWritePipelineRules(fixed, null));
    }

    @Test
    void rewriteHardcodedMockRefArrays_keepsUiNavArrays() {
        String vue = "<template><div/></template>\n<script setup>\n"
                + "const stageList = ref([\n"
                + "  { key: 'create', label: '课程创建', badge: 0 },\n"
                + "  { key: 'relate', label: '课程关联', badge: 0 },\n"
                + "  { key: 'apply', label: '课程申请', badge: 2 }\n"
                + "])\n"
                + "</script>";
        String fixed = validator.rewriteHardcodedMockRefArrays(vue);
        assertTrue(fixed.contains("课程创建"), fixed);
        assertTrue(fixed.contains("stageList"), fixed);
        assertEquals(null, validator.validateWritePipelineRules(fixed, null));
    }

    @Test
    void writeRules_rejectTableNotRegisteredInModelDb() throws Exception {
        injectRegistry(table -> false);
        JSONObject mapping = JSON.parseObject("""
                {"tableName":"lc_progress","components":[{"tableName":"lc_progress"}]}
                """);
        String vue = "<template><lc-form table-name=\"lc_invented\" /></template><script setup></script>";
        String err = validator.validateWritePipelineRules(vue, mapping);
        assertTrue(err.contains("lc_invented"));
        assertTrue(err.contains("未在 sys_lc_model_table 中注册"));
    }

    @Test
    void writeRules_allowsRegisteredTableOutsideW1Mapping() throws Exception {
        injectRegistry(table -> "lc_xtqd".equals(table) || "lc_sxyxsj".equals(table) || "lc_xcgzjz".equals(table));
        JSONObject mapping = JSON.parseObject("""
                {"tableName":"lc_sxyxsj","components":[{"tableName":"lc_sxyxsj"},{"tableName":"lc_xcgzjz"}]}
                """);
        String vue = "<template><lc-list table-name=\"lc_xtqd\" /></template><script setup></script>";
        assertEquals(null, validator.validateWritePipelineRules(vue, mapping));
    }

    @Test
    void rewriteIllegalStaticTableNames_singleAllowed_rewritesColumnMistakenAsTable() {
        JSONObject mapping = JSON.parseObject("""
                {"tableName":"lc_jcxxtbjd","components":[{"tableName":"lc_jcxxtbjd"}]}
                """);
        String vue = "<template>\n"
                + "  <lc-list table-name=\"reportyear\" tree-table-name=\"reportyear\" />\n"
                + "  <lc-form table-name=\"reportyear\" />\n"
                + "</template><script setup></script>";
        String fixed = validator.rewriteIllegalStaticTableNames(vue, mapping);
        assertTrue(fixed.contains("table-name=\"lc_jcxxtbjd\""));
        assertTrue(fixed.contains("tree-table-name=\"lc_jcxxtbjd\""));
        assertFalse(fixed.contains("table-name=\"reportyear\""));
        assertFalse(fixed.contains("tree-table-name=\"reportyear\""));
        assertEquals(null, validator.validateWritePipelineRules(fixed, mapping));
    }

    @Test
    void rewriteIllegalStaticTableNames_keepsRegisteredTableOutsideW1() throws Exception {
        injectRegistry(table -> "lc_xtqd".equals(table) || "lc_jcxxtbjd".equals(table));
        JSONObject mapping = JSON.parseObject("{\"tableName\":\"lc_jcxxtbjd\"}");
        String vue = "<template><lc-list table-name=\"lc_xtqd\" /></template><script setup></script>";
        String fixed = validator.rewriteIllegalStaticTableNames(vue, mapping);
        assertTrue(fixed.contains("table-name=\"lc_xtqd\""));
        assertEquals(null, validator.validateWritePipelineRules(fixed, mapping));
    }

    @Test
    void rewriteIllegalStaticTableNames_keepsSysTreeAndDynamicBind() {
        JSONObject mapping = JSON.parseObject("{\"tableName\":\"lc_jcxxtbjd\"}");
        String vue = "<template>\n"
                + "  <lc-list table-name=\"lc_jcxxtbjd\" tree-table-name=\"sys_dept\" />\n"
                + "  <RelatedField :table-name=\"propTable\" table-name=\"lc_jcxxtbjd\" />\n"
                + "</template><script setup></script>";
        String fixed = validator.rewriteIllegalStaticTableNames(vue, mapping);
        assertTrue(fixed.contains("tree-table-name=\"sys_dept\""));
        assertTrue(fixed.contains(":table-name=\"propTable\""));
        assertEquals(null, validator.validateWritePipelineRules(fixed, mapping));
    }

    @Test
    void rewriteIllegalStaticTableNames_multiAllowed_doesNotGuess() {
        JSONObject mapping = JSON.parseObject("""
                {"tableName":"lc_a","components":[{"tableName":"lc_a"},{"tableName":"lc_b"}]}
                """);
        String vue = "<template><lc-list table-name=\"reportyear\" /></template>";
        String fixed = validator.rewriteIllegalStaticTableNames(vue, mapping);
        assertTrue(fixed.contains("table-name=\"reportyear\""));
    }

    @Test
    void writeRules_allowsSysTreeTableNameOutsideWhitelist() {
        JSONObject mapping = JSON.parseObject("{\"tableName\":\"lc_jcxxtbjd\"}");
        String vue = "<template><lc-list table-name=\"lc_jcxxtbjd\" tree-table-name=\"sys_dept\" /></template>";
        assertEquals(null, validator.validateWritePipelineRules(vue, mapping));
    }

    @Test
    void writeRules_allowEmptySidebarZoneWithShowTree() {
        String vue = "<template>\n"
                + "  <!-- 业务区域：报送年度树 -->\n"
                + "  <!-- BLOCK: left_tree -->\n"
                + "  <div class=\"zone-left_tree\" style=\"width: 220px;\"></div>\n"
                + "  <!-- /BLOCK -->\n"
                + "  <div class=\"zone-right_main\">\n"
                + "    <lc-list table-name=\"lc_progress\" show-tree tree-relation-field=\"reportyear\" />\n"
                + "  </div>\n"
                + "</template><script setup></script>";
        String err = validator.validateWritePipelineRules(vue, null);
        assertNull(err, err);
    }

    @Test
    void stripEmptyOuterSidebarZones_whenShowTree_removesEmptyLeftZone() {
        String vue = "<template>\n"
                + "  <!-- 业务区域：报送年度树 -->\n"
                + "  <!-- BLOCK: left_tree -->\n"
                + "  <div class=\"zone-left_tree\" style=\"width: 220px; background: #f5f7fa;\"></div>\n"
                + "  <!-- /BLOCK -->\n"
                + "  <div class=\"zone-right_main\">\n"
                + "    <lc-list table-name=\"lc_progress\" :show-tree=\"true\" />\n"
                + "  </div>\n"
                + "</template><script setup></script>";
        String fixed = validator.stripEmptyOuterSidebarZonesWhenLcListShowTree(vue);
        assertFalse(fixed.contains("zone-left_tree"), fixed);
        assertFalse(fixed.contains("BLOCK: left_tree"), fixed);
        assertTrue(fixed.contains("show-tree"), fixed);
        assertEquals(null, validator.validateWritePipelineRules(fixed, null));
    }

    @Test
    void stripEmptyOuterSidebarZones_keepsFilledSidebar() {
        String vue = "<template>\n"
                + "  <div class=\"zone-left_tree\"><el-tree :data=\"treeData\" /></div>\n"
                + "  <lc-list table-name=\"lc_progress\" show-tree />\n"
                + "</template><script setup></script>";
        String fixed = validator.stripEmptyOuterSidebarZonesWhenLcListShowTree(vue);
        assertTrue(fixed.contains("zone-left_tree"), fixed);
        assertTrue(fixed.contains("<el-tree"), fixed);
    }

    @Test
    void writeRules_allowEmptySidebarEvenWithoutShowTree() {
        String vue = "<template>\n"
                + "  <div class=\"zone-left_nav\" style=\"width:200px\"></div>\n"
                + "  <lc-list table-name=\"lc_progress\" />\n"
                + "</template><script setup></script>";
        String err = validator.validateWritePipelineRules(vue, null);
        assertNull(err, err);
    }

    @Test
    void writeRules_rejectStandaloneFormWorkbenchShellWithoutLcForm() {
        JSONObject mapping = JSON.parseObject("{\"pageType\":\"standalone_form\",\"tableName\":\"lc_demo\"}");
        String vue = "<template>\n"
                + "  <div class=\"header-info\">摘要</div>\n"
                + "  <lc-relate-form-list table-name=\"lc_demo\" />\n"
                + "</template><script setup>\nconst recordId = computed(() => route.query.id)\n</script>";
        String err = validator.validateWritePipelineRules(vue, mapping);
        assertTrue(err != null && err.contains("工作台详情壳"), err);
    }

    @Test
    void writeRules_acceptStandaloneFormWithLcFormAndRecordId() {
        JSONObject mapping = JSON.parseObject("{\"pageType\":\"standalone_form\",\"tableName\":\"lc_demo\","
                + "\"components\":[{\"component\":\"lc-form\",\"tableName\":\"lc_demo\"}]}");
        String vue = "<template>\n"
                + "  <lc-form table-name=\"lc_demo\" :id=\"recordId\" :mode=\"formMode\" />\n"
                + "</template><script setup>\n"
                + "const recordId = computed(() => props.id || route.query.id || '')\n"
                + "</script>";
        assertEquals(null, validator.validateWritePipelineRules(vue, mapping));
    }

    @Test
    void writeRules_rejectStandaloneFormRelateWhenMappingOmitsIt() {
        JSONObject mapping = JSON.parseObject("{\"pageType\":\"standalone_form\",\"tableName\":\"lc_demo\","
                + "\"components\":[{\"component\":\"lc-form\",\"tableName\":\"lc_demo\"}]}");
        String vue = "<template>\n"
                + "  <lc-form table-name=\"lc_demo\" :id=\"recordId\" :mode=\"formMode\" />\n"
                + "  <lc-relate-form-list table-name=\"lc_demo\" />\n"
                + "</template><script setup>\n"
                + "const recordId = computed(() => props.id || route.query.id || '')\n"
                + "</script>";
        String err = validator.validateWritePipelineRules(vue, mapping);
        assertTrue(err != null && err.contains("默认不生成 lc-relate-form-list"), err);
    }

    @Test
    void writeRules_acceptStandaloneFormRelateWhenMappingIncludesIt() {
        JSONObject mapping = JSON.parseObject("{\"pageType\":\"standalone_form\",\"tableName\":\"lc_demo\","
                + "\"components\":["
                + "{\"component\":\"lc-form\",\"tableName\":\"lc_demo\"},"
                + "{\"component\":\"lc-relate-form-list\",\"tableName\":\"lc_demo\"}"
                + "]}");
        String vue = "<template>\n"
                + "  <lc-form table-name=\"lc_demo\" :id=\"recordId\" :mode=\"formMode\" />\n"
                + "  <lc-relate-form-list table-name=\"lc_demo\" />\n"
                + "</template><script setup>\n"
                + "const recordId = computed(() => props.id || route.query.id || '')\n"
                + "</script>";
        assertEquals(null, validator.validateWritePipelineRules(vue, mapping));
    }

    @Test
    void nearestSnippet_reportsSimilarityWithoutApplying() {
        String source = "line1\nconst a = 1\nconst b = 2\nline4\n";
        String find = "const a = 1\nconst b = 3\n";
        NearestSnippet nearest = PageOptimizePatchApplier.findNearestSnippet(source, find);
        assertTrue(nearest.similarity >= 0.5);
        assertEquals(2, nearest.startLine);
        String diag = PageOptimizePatchApplier.diagnoseSearchMiss(source, find, 0);
        assertTrue(diag.contains("最近似片段"));
        assertTrue(diag.contains("未自动替换"));
        assertFalse(diag.contains("已替换"));
    }

    private void injectRegistry(java.util.function.Predicate<String> registered) throws Exception {
        LowcodeModelTableRegistry registry = new LowcodeModelTableRegistry() {
            @Override
            public boolean isRegisteredModelTable(String tableName) {
                return registered.test(tableName);
            }
        };
        java.lang.reflect.Field field = LowcodeVueCodeValidator.class.getDeclaredField("modelTableRegistry");
        field.setAccessible(true);
        field.set(validator, registry);
    }
}
