package com.huidiandian.ai.service.lowcode.helper;

/**
 * 页面优化结果判定：补丁结果与原文相同时，是否仍应发 success（仅数据服务草稿可审阅）。
 */
public final class PageOptimizeDraftOnlyOutcome {

    private PageOptimizeDraftOnlyOutcome() {
    }

    /**
     * Vue 与原文相同：本轮已成功写入 pending 草稿则应 success，否则 error「无实际变化」。
     * <p>
     * 不覆盖「补丁解析/应用失败」——那些路径仍应 error。
     *
     * @param draftSavedCount 本轮成功写入的 pending 草稿条数
     */
    public static boolean shouldSucceedWhenVueUnchanged(int draftSavedCount) {
        return draftSavedCount > 0;
    }
}
