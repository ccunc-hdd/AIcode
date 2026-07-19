package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * 仅数据服务草稿可审阅：Vue 未变时的 success/error 判定。
 */
class PageOptimizeDraftOnlyOutcomeTest {

    @Test
    void shouldSucceedWhenVueUnchanged_withDrafts() {
        assertTrue(PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(1));
        assertTrue(PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(3));
    }

    @Test
    void shouldSucceedWhenVueUnchanged_withoutDrafts_isFalse() {
        assertFalse(PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(0));
        assertFalse(PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(-1));
    }
}
