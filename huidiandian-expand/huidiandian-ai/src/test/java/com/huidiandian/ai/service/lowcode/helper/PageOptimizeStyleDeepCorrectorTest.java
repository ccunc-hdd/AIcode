package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PageOptimizeStyleDeepCorrectorTest {

    @Test
    void correct_wrapsBareElSelectorsInScopedStyle() {
        String vue = ""
                + "<template><div class=\"zone-left\"/></template>\n"
                + "<style scoped>\n"
                + ".zone-left .el-tree-node__content {\n"
                + "  height: auto;\n"
                + "}\n"
                + ".el-card__body { padding: 8px; }\n"
                + "</style>\n";

        String out = PageOptimizeStyleDeepCorrector.correct(vue);
        String style = LowcodeVueTextUtil.extractVueBlock(out, "style");

        assertTrue(style.contains(":deep(.el-tree-node__content)"));
        assertTrue(style.contains(":deep(.el-card__body)"));
        assertFalse(style.contains(".zone-left .el-tree-node__content {"));
        assertTrue(PageOptimizeStyleDeepCorrector.findBareElSelectors(out).isEmpty());
    }

    @Test
    void correct_doesNotDoubleWrapExistingDeep() {
        String vue = ""
                + "<template><div/></template>\n"
                + "<style scoped>\n"
                + ".zone-left :deep(.el-tree-node__content) { height: auto; }\n"
                + "</style>\n";

        String out = PageOptimizeStyleDeepCorrector.correct(vue);
        String style = LowcodeVueTextUtil.extractVueBlock(out, "style");

        assertEquals(1, countOccurrences(style, ":deep(.el-tree-node__content)"));
        assertFalse(style.contains(":deep(:deep("));
    }

    @Test
    void correct_skipsNonScopedStyle() {
        String vue = ""
                + "<template><div/></template>\n"
                + "<style>\n"
                + ".el-tree-node__content { height: auto; }\n"
                + "</style>\n";

        assertEquals(vue, PageOptimizeStyleDeepCorrector.correct(vue));
    }

    @Test
    void findBareElSelectors_detectsUnwrapped() {
        String vue = ""
                + "<style scoped>\n"
                + ".box .el-table__cell { padding: 0; }\n"
                + "</style>\n";
        List<String> bare = PageOptimizeStyleDeepCorrector.findBareElSelectors(vue);
        assertTrue(bare.contains(".el-table__cell"));
    }

    @Test
    void postApplyHelper_appliesDeepFix() {
        String vue = ""
                + "<template><div/></template>\n"
                + "<style scoped>\n"
                + ".el-tabs__item { font-size: 14px; }\n"
                + "</style>\n";
        PageOptimizePostApplyHelper.CorrectResult result =
                PageOptimizePostApplyHelper.correctAllDetailed(vue, null, null, "加大页签字号");
        assertTrue(result.isStyleDeepFixed());
        assertTrue(result.getSource().contains(":deep(.el-tabs__item)"));
    }

    private static int countOccurrences(String text, String sub) {
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(sub, from)) >= 0) {
            count++;
            from += sub.length();
        }
        return count;
    }
}
