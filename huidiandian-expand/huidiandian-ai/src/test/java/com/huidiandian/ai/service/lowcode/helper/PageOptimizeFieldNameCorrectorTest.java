package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PageOptimizeFieldNameCorrectorTest {

    @Test
    void correct_replacesReportTypeWithInfotypeWhenCommentPresent() {
        String source = ""
                + "<el-form-item label=\"报送类型\">\n"
                + "  <el-select v-model=\"queryParams.reporttype\" />\n"
                + "</el-form-item>\n"
                + "params: { categoryType: 'lc_demo_reporttype' }\n";
        Map<String, String> commentToColumn = new LinkedHashMap<>();
        commentToColumn.put("报送类型", "infotype");
        Set<String> allowed = Set.of("infotype", "title");

        String corrected = PageOptimizeFieldNameCorrector.correct(
                source, commentToColumn, allowed, "增加报送类型筛选");

        assertTrue(corrected.contains("queryParams.infotype"));
        assertFalse(corrected.contains("queryParams.reporttype"));
        assertTrue(corrected.contains("lc_demo_infotype"));
        assertFalse(corrected.contains("lc_demo_reporttype"));
    }

    @Test
    void correct_usesRequirementHintWhenLabelAbsentInVue() {
        String source = "queryParams.reporttype = undefined\n"
                + "await metadataStore.getCategoryTree('lc_sb_reporttype')\n";
        Map<String, String> commentToColumn = new LinkedHashMap<>();
        commentToColumn.put("报送类型", "infotype");
        Set<String> allowed = Set.of("infotype");

        String corrected = PageOptimizeFieldNameCorrector.correct(
                source, commentToColumn, allowed, "左侧按报送类型分类树筛选");

        assertTrue(corrected.contains("queryParams.infotype"));
        assertTrue(corrected.contains("lc_sb_infotype"));
        assertFalse(corrected.contains("reporttype"));
    }

    @Test
    void correct_keepsUnknownWhenNoCommentHint() {
        String source = "queryParams.reporttype = '1'\n";
        Map<String, String> commentToColumn = new LinkedHashMap<>();
        commentToColumn.put("报送类型", "infotype");
        Set<String> allowed = Set.of("infotype");

        String corrected = PageOptimizeFieldNameCorrector.correct(
                source, commentToColumn, allowed, "");

        assertEquals(source, corrected);
    }
}
