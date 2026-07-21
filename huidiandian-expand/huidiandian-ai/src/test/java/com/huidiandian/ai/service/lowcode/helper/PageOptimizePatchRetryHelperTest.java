package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PageOptimizePatchRetryHelperTest {

    private static final String SOURCE = ""
            + "<template>\n"
            + "  <span>{{ row.name !== null ? row.name : '-' }}</span>\n"
            + "</template>\n";

    private static final String BAD_PATCH = ""
            + "<<<<<<< SEARCH\n"
            + "{{ row.title !== null ? row.title : '-' }}\n"
            + "=======\n"
            + "{{ row.title || '-' }}\n"
            + ">>>>>>> REPLACE\n";

    @Test
    void shouldRetry_whenNoPatchApplied() {
        PageOptimizePatchApplier.ApplyResult applyResult =
                PageOptimizePatchApplier.apply(SOURCE, BAD_PATCH);
        assertTrue(PageOptimizePatchRetryHelper.shouldRetry(
                applyResult, SOURCE, SOURCE, BAD_PATCH));
    }

    @Test
    void shouldRetry_falseWhenNoPatchesParsed() {
        PageOptimizePatchApplier.ApplyResult applyResult =
                PageOptimizePatchApplier.apply(SOURCE, "just text");
        assertFalse(PageOptimizePatchRetryHelper.shouldRetry(
                applyResult, SOURCE, SOURCE, "just text"));
    }

    @Test
    void buildRetryPrompt_containsDiagnostics() {
        PageOptimizePatchApplier.ApplyResult applyResult =
                PageOptimizePatchApplier.apply(SOURCE, BAD_PATCH);
        String prompt = PageOptimizePatchRetryHelper.buildRetryPrompt(
                "base prompt", SOURCE, applyResult, BAD_PATCH);
        assertTrue(prompt.contains("base prompt"));
        assertTrue(prompt.contains("补丁匹配失败"));
        assertTrue(prompt.contains("SEARCH 未在源码中匹配"));
    }
}
