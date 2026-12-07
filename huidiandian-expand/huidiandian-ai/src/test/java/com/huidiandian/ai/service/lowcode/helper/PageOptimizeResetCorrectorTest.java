package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PageOptimizeResetCorrectorTest {

    private static final String NAV_AND_RESET = ""
            + "<el-tree :data=\"navTreeData\" @node-click=\"handleNavTreeNodeClick\" />\n"
            + "<script setup>\n"
            + "const defaultQueryParams = ref({});\n"
            + "const handleNavTreeNodeClick = (data) => {\n"
            + "  defaultQueryParams.value = { reportyear: data.year };\n"
            + "};\n"
            + "const lc_lclist_1_resetQuery = () => {\n"
            + "  lc_lclist_1_queryColumns.value.forEach(col => {\n"
            + "    delete lc_lclist_1_queryParams[col.columnName];\n"
            + "  });\n"
            + "  lc_lclist_1_handleAdvancedReset();\n"
            + "  lc_lclist_1_queryParams.pageNum = 1;\n"
            + "  lc_lclist_1_getList();\n"
            + "};\n"
            + "</script>\n";

    /** 关联列表：仅有 prop_defaultQueryParams.value，不应触发外层导航树修正 */
    private static final String RELATE_LIST_ONLY = ""
            + "<el-tree :data=\"lc_lclist_1_treeData\" @node-click=\"lc_lclist_1_handleTreeNodeClick\" />\n"
            + "<script setup>\n"
            + "const lc_lclist_1_prop_defaultQueryParams = computed(() => ({ relateMainId: 1 }));\n"
            + "const lc_lclist_1_resetQuery = () => {\n"
            + "  lc_lclist_1_handleAdvancedReset();\n"
            + "  lc_lclist_1_getList();\n"
            + "};\n"
            + "</script>\n";

    @Test
    void shouldApply_whenResetMissingDefaultClear() {
        assertTrue(PageOptimizeResetCorrector.shouldApply(NAV_AND_RESET, "重置按钮无效"));
    }

    @Test
    void shouldNotApply_forRelateListPropDefaultQueryParams() {
        assertFalse(PageOptimizeResetCorrector.shouldApply(RELATE_LIST_ONLY, "重置"));
        String corrected = PageOptimizeResetCorrector.correct(RELATE_LIST_ONLY, "重置");
        assertFalse(corrected.contains("defaultQueryParams.value = {}"));
        assertTrue(corrected.contains("lc_lclist_1_handleAdvancedReset();"));
    }

    @Test
    void correct_injectsDefaultClearAndNavTreeRef() {
        String corrected = PageOptimizeResetCorrector.correct(NAV_AND_RESET, "重置后仍带节点过滤");
        assertTrue(corrected.contains("ref=\"navTreeRef\""));
        assertTrue(corrected.contains("const navTreeRef = ref(null);"));
        assertTrue(corrected.contains("defaultQueryParams.value = {};"));
        assertTrue(corrected.contains("navTreeRef.value?.setCurrentKey(null);"));
        assertTrue(corrected.contains("lc_lclist_1_handleAdvancedReset();"));
        assertFalse(corrected.contains("\n    _handleAdvancedReset();"));
    }

    @Test
    void correct_noOpWhenAlreadyFixed() {
        String fixed = NAV_AND_RESET.replace(
                "  lc_lclist_1_handleAdvancedReset();",
                "  defaultQueryParams.value = {};\n"
                        + "  navTreeRef.value?.setCurrentKey(null);\n"
                        + "  lc_lclist_1_handleAdvancedReset();");
        String corrected = PageOptimizeResetCorrector.correct(fixed, "重置");
        assertFalse(corrected.contains("defaultQueryParams.value = {};\n    defaultQueryParams.value = {}"));
    }

    @Test
    void repairCorruptedResetInjection_restoresHandleAdvancedReset() {
        String broken = ""
                + "const lc_lclist_1_resetQuery = () => {\n"
                + "  lc_lclist_1\n"
                + "    defaultQueryParams.value = {};\n"
                + "    navTreeRef.value?.setCurrentKey(null);\n"
                + "    _handleAdvancedReset();\n"
                + "  lc_lclist_1_queryParams.pageNum = 1;\n"
                + "  lc_lclist_1_getList();\n"
                + "};\n";
        String repaired = PageOptimizeResetCorrector.repairCorruptedResetInjection(broken);
        assertTrue(repaired.contains("lc_lclist_1_handleAdvancedReset();"));
        assertFalse(repaired.contains("\n    _handleAdvancedReset();"));
        assertFalse(repaired.contains("defaultQueryParams.value = {};"));
    }

    @Test
    void injectResetClear_doesNotSplitPrefixedHandleAdvancedReset() {
        String body = "\n  lc_lclist_1_handleAdvancedReset();\n  lc_lclist_1_getList();\n";
        String injection = "\n    defaultQueryParams.value = {};\n    navTreeRef.value?.setCurrentKey(null);";
        String result = PageOptimizeResetCorrector.injectResetClear(body, injection);
        assertTrue(result.contains("lc_lclist_1_handleAdvancedReset();"));
        assertEquals(1, result.split("lc_lclist_1_handleAdvancedReset", -1).length - 1);
        assertFalse(result.contains("\n    _handleAdvancedReset();"));
    }

    @Test
    void injectResetClear_supportsObjectBindingCalls() {
        String body = "\n  lc_lclist_1.handleAdvancedReset();\n  lc_lclist_1.getList();\n";
        String injection = "\n    defaultQueryParams.value = {};\n    navTreeRef.value?.setCurrentKey(null);";
        String result = PageOptimizeResetCorrector.injectResetClear(body, injection);
        assertTrue(result.contains("lc_lclist_1.handleAdvancedReset();"));
        assertTrue(result.contains("defaultQueryParams.value = {};"));
        assertFalse(result.contains("\n    .handleAdvancedReset();"));
    }

    @Test
    void correct_objectBinding_wrapsResetQuery() {
        String vue = ""
                + "<template>\n"
                + "  <el-tree :data=\"navTreeData\" @node-click=\"handleNavTreeNodeClick\" />\n"
                + "  <el-button @click=\"lc_lclist_1.resetQuery\">重置</el-button>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "const defaultQueryParams = ref({});\n"
                + "const handleNavTreeNodeClick = (data) => {\n"
                + "  defaultQueryParams.value = { reportyear: data.year };\n"
                + "};\n"
                + "const lc_lclist_1 = createLcListRuntime({ tableName: 'lc_a', defaultQueryParams });\n"
                + "</script>\n";
        String corrected = PageOptimizeResetCorrector.correct(vue, "重置后仍带节点过滤");
        assertTrue(corrected.contains("ref=\"navTreeRef\""));
        assertTrue(corrected.contains("const lc_lclist_1_navResetQuery = () => {"));
        assertTrue(corrected.contains("defaultQueryParams.value = {};"));
        assertTrue(corrected.contains("lc_lclist_1.resetQuery();"));
        assertTrue(corrected.contains("@click=\"lc_lclist_1_navResetQuery\""));
        assertFalse(corrected.contains("@click=\"lc_lclist_1.resetQuery\""));
    }

    @Test
    void correct_objectBinding_wrapsResetQuery_withGettersInCreateLcListRuntime() {
        String vue = ""
                + "<template>\n"
                + "  <el-tree :data=\"navTreeData\" @node-click=\"handleNavTreeNodeClick\" />\n"
                + "  <el-button @click=\"lc_lclist_1.resetQuery\">重置</el-button>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "const defaultQueryParams = ref({});\n"
                + "const handleNavTreeNodeClick = (data) => {\n"
                + "  defaultQueryParams.value = { reportyear: data.year };\n"
                + "};\n"
                + "const lc_lclist_1 = createLcListRuntime({\n"
                + "  tableName: 'lc_a',\n"
                + "  get toolbarButtons() { return __unpackNormalizeProp(\"toolbarButtons\", ['add']) }\n"
                + "});\n"
                + "</script>\n";
        String corrected = PageOptimizeResetCorrector.correct(vue, "重置后仍带节点过滤");
        assertFalse(corrected.contains("get toolbarButtons()\nconst lc_lclist_1_navResetQuery"));
        assertTrue(corrected.contains("const lc_lclist_1_navResetQuery = () => {"));
    }
}
