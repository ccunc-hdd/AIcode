package com.huidiandian.ai.service.lowcode.helper;

import com.huidiandian.common.utils.StringUtils;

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

    /**
     * 首轮无 SEARCH/REPLACE 且非整页 Vue 时，是否强制「格式纠正」重试。
     * <p>
     * 若已含可解析的数据服务 {@code ```json```}，禁止覆盖首轮输出——否则会丢掉「仅新建/改 SQL」草稿，
     * 页面却可能在后续轮次引用不存在的 {@code api_*}，访问时报「未找到数据服务」。
     *
     * @param aiOutput                 首轮 AI 原文
     * @param looksLikeFullVue         是否识别为完整 Vue SFC
     * @param hasParseableDataServiceJson 是否已解析出至少一条数据服务配置
     */
    public static boolean shouldForceFormatRetry(String aiOutput, boolean looksLikeFullVue,
            boolean hasParseableDataServiceJson) {
        if (StringUtils.isEmpty(aiOutput)) {
            return false;
        }
        if (!PageOptimizePatchApplier.parsePatches(aiOutput).isEmpty()) {
            return false;
        }
        if (looksLikeFullVue) {
            return false;
        }
        if (hasParseableDataServiceJson) {
            return false;
        }
        return true;
    }
}
