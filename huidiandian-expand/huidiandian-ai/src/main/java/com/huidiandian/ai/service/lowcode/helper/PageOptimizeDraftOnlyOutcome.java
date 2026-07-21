package com.huidiandian.ai.service.lowcode.helper;

/**
 * 页面优化结果判定：Vue 未变（或无可用补丁）时，是否仍应发 success（仅数据服务草稿可审阅）。
 */
public final class PageOptimizeDraftOnlyOutcome {

    private PageOptimizeDraftOnlyOutcome() {
    }

    /**
     * Vue 与原文相同，或本轮无 SEARCH/REPLACE 可应用：只要已成功写入 pending 草稿则应 success，否则 error。
     * <p>
     * 覆盖场景：仅改数据服务 SQL（AI 只输出 ```json```、零补丁）、补丁命中但替换结果与原文相同。
     *
     * @param draftSavedCount 本轮成功写入的 pending 草稿条数
     */
    public static boolean shouldSucceedWhenVueUnchanged(int draftSavedCount) {
        return draftSavedCount > 0;
    }
}
