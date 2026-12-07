package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * {@link LowcodeVueTextUtil#looksLikeVueSfc}：整页降级判定，避免解释文本误判。
 */
class LowcodeVueSfcDetectTest {

    @Test
    void looksLikeVueSfc_acceptsStandardSfc() {
        String vue = ""
                + "<template>\n"
                + "  <div>hi</div>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "const a = 1\n"
                + "</script>\n";
        assertTrue(LowcodeVueTextUtil.looksLikeVueSfc(vue));
    }

    @Test
    void looksLikeVueSfc_acceptsFencedSfcWithBomAndWhitespace() {
        String vue = "\uFEFF  \n```vue\n<template>\n  <div/>\n</template>\n"
                + "<style scoped>\n.x{}\n</style>\n```\n";
        assertTrue(LowcodeVueTextUtil.looksLikeVueSfc(vue));
    }

    @Test
    void looksLikeVueSfc_acceptsPureTemplate() {
        String vue = "<template>\n  <div>only</div>\n</template>\n";
        assertTrue(LowcodeVueTextUtil.looksLikeVueSfc(vue));
    }

    @Test
    void looksLikeVueSfc_rejectsExplanationMentioningTags() {
        String text = ""
                + "建议在 <template> 中增加按钮，并在 <script setup> 里写逻辑。\n"
                + "不要输出完整页面，只给 SEARCH/REPLACE。\n";
        assertFalse(LowcodeVueTextUtil.looksLikeVueSfc(text));
    }

    @Test
    void looksLikeVueSfc_rejectsProseThenTagsMidText() {
        String text = ""
                + "如下示例仅供参考：\n"
                + "你可以写 <template><div/></template> 和 <script></script>，\n"
                + "但本次请输出差异块。\n";
        assertFalse(LowcodeVueTextUtil.looksLikeVueSfc(text));
    }

    @Test
    void looksLikeVueSfc_rejectsIncompleteTemplate() {
        String vue = "<template>\n  <div>no close\n";
        assertFalse(LowcodeVueTextUtil.looksLikeVueSfc(vue));
    }

    @Test
    void looksLikeVueSfc_rejectsIncompleteScriptAfterTemplate() {
        String vue = ""
                + "<template>\n  <div/>\n</template>\n"
                + "<script setup>\nconst a = 1\n";
        assertFalse(LowcodeVueTextUtil.looksLikeVueSfc(vue));
    }
}
