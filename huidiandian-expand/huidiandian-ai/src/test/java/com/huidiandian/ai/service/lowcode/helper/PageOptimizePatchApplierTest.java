package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PageOptimizePatchApplierTest {

    @Test
    void apply_replacesSingleSearchBlock() {
        String source = "<template>\n  <div>旧标题</div>\n</template>\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "  <div>旧标题</div>\n"
                + "=======\n"
                + "  <div>新标题</div>\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getAppliedCount());
        assertEquals("<template>\n  <div>新标题</div>\n</template>\n", result.getSource());
    }

    @Test
    void apply_appliesMultipleBlocksInOrder() {
        String source = "aaa\nbbb\nccc\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "aaa\n"
                + "=======\n"
                + "AAA\n"
                + ">>>>>>> REPLACE\n"
                + "<<<<<<< SEARCH\n"
                + "ccc\n"
                + "=======\n"
                + "CCC\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getAppliedCount());
        assertEquals("AAA\nbbb\nCCC\n", result.getSource());
    }

    @Test
    void apply_reportsErrorWhenSearchMissing() {
        String source = "hello\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "not-exist\n"
                + "=======\n"
                + "x\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertFalse(result.isSuccess());
        assertEquals(0, result.getAppliedCount());
        assertFalse(result.getErrors().isEmpty());
        assertEquals(source, result.getSource());
    }

    @Test
    void apply_keepsSuccessfulPatchesWhenSomeFail() {
        String source = "aaa\nbbb\nccc\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "aaa\n"
                + "=======\n"
                + "AAA\n"
                + ">>>>>>> REPLACE\n"
                + "<<<<<<< SEARCH\n"
                + "not-exist\n"
                + "=======\n"
                + "x\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getAppliedCount());
        assertEquals(1, result.getErrors().size());
        assertEquals("AAA\nbbb\nccc\n", result.getSource());
    }

    @Test
    void apply_matchesIgnoringTrailingWhitespace() {
        String source = "  <div>旧</div>  \n  <span>x</span>\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "  <div>旧</div>\n"
                + "=======\n"
                + "  <div>新</div>\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertTrue(result.getSource().contains("<div>新</div>"));
        assertTrue(result.getSource().contains("<span>x</span>"));
    }

    @Test
    void apply_skipsNoopPatch() {
        String source = "hello\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "hello\n"
                + "=======\n"
                + "hello\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertFalse(result.isSuccess());
        assertEquals(0, result.getAppliedCount());
        assertEquals(source, result.getSource());
    }

    @Test
    void apply_handlesCrlfSourceWithLfSearch() {
        String source = "line1\r\nline2\r\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "line1\n"
                + "line2\n"
                + "=======\n"
                + "LINE1\n"
                + "LINE2\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getAppliedCount());
        assertTrue(result.getSource().contains("LINE1"));
    }

    @Test
    void parsePatches_ignoresJsonDataServiceBlocks() {
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "a\n"
                + "=======\n"
                + "b\n"
                + ">>>>>>> REPLACE\n"
                + "```json\n[{}]\n```\n";

        assertEquals(1, PageOptimizePatchApplier.parsePatches(ai).size());
    }

    @Test
    void parsePatches_normalizesSplitMarkerAndHtmlEntities() {
        String ai = ""
                + "&lt;&lt;&lt;&lt;&lt;&lt;&lt;\n"
                + "SEARCH\n"
                + "old-line\n"
                + "=======\n"
                + "new-line\n"
                + ">>>>>>>\n"
                + "REPLACE\n";

        List<PageOptimizePatchApplier.Patch> patches = PageOptimizePatchApplier.parsePatches(ai);
        assertEquals(1, patches.size());
        assertEquals("old-line", patches.get(0).getFind());
        assertEquals("new-line", patches.get(0).getReplace());
    }

    @Test
    void parsePatches_acceptsFullwidthChevrons() {
        String ai = ""
                + "＜＜＜＜＜＜＜ SEARCH\n"
                + "foo\n"
                + "=======\n"
                + "bar\n"
                + "＞＞＞＞＞＞＞ REPLACE\n";

        assertEquals(1, PageOptimizePatchApplier.parsePatches(ai).size());
    }

    @Test
    void parsePatches_handlesSearchMarkerWithInlineContent() {
        String ai = ""
                + "<<<<<<< SEARCH <!-- 第二行：操作按钮区 --> <div class=\"toolbar-buttons-row\">\n"
                + "  <div>old</div>\n"
                + "=======\n"
                + "<!-- 第二行：操作按钮区 --> <div class=\"toolbar-buttons-row\">\n"
                + "  <div>new</div>\n"
                + ">>>>>>> REPLACE\n";

        List<PageOptimizePatchApplier.Patch> patches = PageOptimizePatchApplier.parsePatches(ai);
        assertEquals(1, patches.size());
        assertTrue(patches.get(0).getFind().contains("toolbar-buttons-row"));
        assertTrue(patches.get(0).getReplace().contains("<div>new</div>"));
    }

    @Test
    void parsePatches_acceptsReplaceMarkerWithoutReplaceWord() {
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "old\n"
                + "=======\n"
                + "new\n"
                + ">>>>>>>\n";

        assertEquals(1, PageOptimizePatchApplier.parsePatches(ai).size());
    }

    @Test
    void diagnoseParseFailure_detectsTruncatedOutput() {
        String ai = "<<<<<<< SEARCH\nfoo\n";
        String msg = PageOptimizePatchApplier.diagnoseParseFailure(ai);
        assertTrue(msg.contains("缺少 ======="));
    }

    @Test
    void parsePatches_anchorFallbackForSingleLinePatch() {
        String ai = "<<<<<<< SEARCH <div>a</div> ======= <div>b</div> >>>>>>> REPLACE";

        List<PageOptimizePatchApplier.Patch> patches = PageOptimizePatchApplier.parsePatches(ai);
        assertEquals(1, patches.size());
        assertEquals("<div>a</div>", patches.get(0).getFind());
        assertEquals("<div>b</div>", patches.get(0).getReplace());
    }

    @Test
    void apply_anchorFallbackAppliesSingleLinePatch() {
        String source = "<template>\n  <div>a</div>\n</template>\n";
        String ai = "<<<<<<< SEARCH   <div>a</div> ======= <div>b</div> >>>>>>> REPLACE";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertTrue(result.getSource().contains("<div>b</div>"));
    }

    @Test
    void parsePatches_anchorFallbackMultipleInlineBlocks() {
        String ai = ""
                + "<<<<<<< SEARCH aaa ======= AAA >>>>>>> REPLACE\n"
                + "<<<<<<< SEARCH bbb ======= BBB >>>>>>> REPLACE\n";

        List<PageOptimizePatchApplier.Patch> patches = PageOptimizePatchApplier.parsePatches(ai);
        assertEquals(2, patches.size());
        assertEquals("aaa", patches.get(0).getFind());
        assertEquals("BBB", patches.get(1).getReplace());
    }
}
