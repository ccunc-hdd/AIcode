package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PageOptimizeRelateQueryParamsCorrectorTest {

    @Test
    void correct_restoresEmptyRelateDefaultQueryParams() {
        String vue = ""
                + "const lc_lcrelateformlist_1_prop_tableName = ref('main');\n"
                + "const lc_lclist_1_prop_tableName = computed(() => __unpackNormalizeProp(\"tableName\", "
                + "lc_lcrelateformlist_1_activeField.value?.relate));\n"
                + "const lc_lclist_1_prop_defaultQueryParams = computed(() => __unpackNormalizeProp(\"defaultQueryParams\", {\n"
                + "}));\n";
        String corrected = PageOptimizeRelateQueryParamsCorrector.correct(vue);
        assertTrue(corrected.contains("relateMainTable: lc_lcrelateformlist_1_prop_tableName.value"));
        assertTrue(corrected.contains("relateMainId: lc_lcrelateformlist_1_currentMainId.value"));
        assertTrue(corrected.contains("relateFieldName: lc_lcrelateformlist_1_activeField.value?.columnName"));
    }

    @Test
    void correct_noOpWhenAlreadyHasRelateParams() {
        String vue = ""
                + "const lc_lclist_1_prop_defaultQueryParams = computed(() => __unpackNormalizeProp(\"defaultQueryParams\", {\n"
                + "  relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,\n"
                + "  relateMainId: lc_lcrelateformlist_1_currentMainId.value,\n"
                + "  relateFieldName: lc_lcrelateformlist_1_activeField.value?.columnName\n"
                + "}));\n";
        String corrected = PageOptimizeRelateQueryParamsCorrector.correct(vue);
        assertTrue(corrected.contains("relateMainTable"));
        assertFalse(corrected.contains("relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,\n"
                + "  relateMainTable:"));
    }
}
