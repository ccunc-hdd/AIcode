package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PageOptimizeDisplayNullCorrectorTest {

    @Test
    void shouldApply_whenRequirementMentionsNull() {
        String vue = "{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}";
        assertTrue(PageOptimizeDisplayNullCorrector.shouldApply(vue, "过滤null字符串"));
    }

    @Test
    void correct_fixesCardFieldPattern() {
        String vue = "<span>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>";
        String corrected = PageOptimizeDisplayNullCorrector.correct(vue, "过滤null字符串");
        assertTrue(corrected.contains("=== 'null'"));
        assertFalse(corrected.contains("!== null ? row[col.columnName]"));
    }

    @Test
    void correct_noOpWhenAlreadyHandlesNullString() {
        String vue = "{{ (data.label == null || data.label === 'null') ? '--' : data.label }}";
        String corrected = PageOptimizeDisplayNullCorrector.correct(vue, "过滤null字符串");
        assertTrue(corrected.contains("=== 'null'"));
        assertFalse(corrected.contains("=== 'null' ? '--' : data.label === 'null'"));
    }
}
