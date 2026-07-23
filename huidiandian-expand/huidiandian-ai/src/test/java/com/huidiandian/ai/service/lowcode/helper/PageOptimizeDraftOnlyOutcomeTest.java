package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * 仅数据服务草稿可审阅：Vue 未变或零补丁时的 success/error 判定。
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

    /**
     * 仅改数据服务 SQL：AI 只输出 ```json```、appliedCount=0 时，有草稿仍应 success。
     */
    @Test
    void jsonOnlyModifyDataService_withDrafts_shouldSucceed() {
        int draftSavedCount = 1; // 已写入 api_infotype_list 等 modify 草稿
        assertTrue(PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(draftSavedCount));
    }

    /**
     * 首轮仅 ```json```（新建/改 SQL）：禁止强制格式重试覆盖，否则草稿永不落库。
     */
    @Test
    void jsonOnlyOutput_shouldNotForceFormatRetry() {
        assertFalse(PageOptimizeDraftOnlyOutcome.shouldForceFormatRetry(
                "```json\n[{\"code\":\"api_demo_insert_001\"}]\n```", false, true));
    }

    @Test
    void emptyPatchesAndNoJson_shouldForceFormatRetry() {
        assertTrue(PageOptimizeDraftOnlyOutcome.shouldForceFormatRetry(
                "这里只有一段说明文字，没有补丁也没有 json", false, false));
    }

    @Test
    void hasPatches_shouldNotForceFormatRetry() {
        String withPatch = "<<<<<<< SEARCH\na\n=======\nb\n>>>>>>> REPLACE\n";
        assertFalse(PageOptimizeDraftOnlyOutcome.shouldForceFormatRetry(withPatch, false, false));
    }
}
