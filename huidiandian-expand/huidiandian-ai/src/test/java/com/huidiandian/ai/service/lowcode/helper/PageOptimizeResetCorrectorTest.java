package com.huidiandian.ai.service.lowcode.helper;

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

    @Test
    void shouldApply_whenResetMissingDefaultClear() {
        assertTrue(PageOptimizeResetCorrector.shouldApply(NAV_AND_RESET, "重置按钮无效"));
    }

    @Test
    void correct_injectsDefaultClearAndNavTreeRef() {
        String corrected = PageOptimizeResetCorrector.correct(NAV_AND_RESET, "重置后仍带节点过滤");
        assertTrue(corrected.contains("ref=\"navTreeRef\""));
        assertTrue(corrected.contains("const navTreeRef = ref(null);"));
        assertTrue(corrected.contains("defaultQueryParams.value = {};"));
        assertTrue(corrected.contains("navTreeRef.value?.setCurrentKey(null);"));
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
}
