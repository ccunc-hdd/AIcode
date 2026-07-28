package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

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
    void apply_doesNotThrowWhenCrlfMatchWouldExceedSourceLength() {
        // 回归：换行规范化命中后若错误用 find 长度回退，会触发
        // StringIndexOutOfBoundsException: begin X, end Y, length Y
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 2000; i++) {
            sb.append("prefix-").append(i).append("\r\n");
        }
        sb.append("TARGET_LINE_A\r\nTARGET_LINE_B\r\n");
        for (int i = 0; i < 2000; i++) {
            sb.append("suffix-").append(i).append("\r\n");
        }
        String source = sb.toString();
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "TARGET_LINE_A\n"
                + "TARGET_LINE_B\n"
                + "=======\n"
                + "REPLACED_A\n"
                + "REPLACED_B\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getAppliedCount());
        assertTrue(result.getSource().contains("REPLACED_A"));
        assertFalse(result.getSource().contains("TARGET_LINE_A"));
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

    @Test
    void apply_statusesAllSuccess() {
        String source = "aaa\nbbb\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "aaa\n"
                + "=======\n"
                + "AAA\n"
                + ">>>>>>> REPLACE\n"
                + "<<<<<<< SEARCH\n"
                + "bbb\n"
                + "=======\n"
                + "BBB\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);
        assertEquals(2, result.getStatuses().size());
        assertTrue(result.getStatuses().get(0).isSuccess());
        assertTrue(result.getStatuses().get(1).isSuccess());
        assertEquals(1, result.getStatuses().get(0).getIndex());
        assertEquals(2, result.getStatuses().get(1).getIndex());

        Map<String, Object> payload = PageOptimizePatchApplier.buildPatchStatusPayload(result);
        assertEquals("patch", payload.get("mode"));
        assertEquals(2, payload.get("total"));
        assertEquals(2, payload.get("successCount"));
        assertEquals(0, payload.get("failCount"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("patches");
        assertEquals(2, items.size());
        assertEquals(1, items.get(0).get("index"));
        assertEquals(Boolean.TRUE, items.get(0).get("success"));
        assertEquals("aaa", items.get(0).get("searchSummary"));
        assertEquals("AAA", items.get(0).get("replaceSummary"));
        assertFalse(items.get(0).containsKey("reason"));
        assertEquals(2, items.get(1).get("index"));
        assertEquals("bbb", items.get(1).get("searchSummary"));
        assertEquals("BBB", items.get(1).get("replaceSummary"));
    }

    @Test
    void apply_statusesPartialFailureKeepsSuccess() {
        String source = "aaa\nbbb\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "aaa\n"
                + "=======\n"
                + "AAA\n"
                + ">>>>>>> REPLACE\n"
                + "<<<<<<< SEARCH\n"
                + "missing\n"
                + "=======\n"
                + "x\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);
        assertEquals("AAA\nbbb\n", result.getSource());
        assertEquals(2, result.getStatuses().size());
        assertTrue(result.getStatuses().get(0).isSuccess());
        assertFalse(result.getStatuses().get(1).isSuccess());
        assertTrue(result.getStatuses().get(1).getReason().contains("未在源码中匹配"));

        Map<String, Object> payload = PageOptimizePatchApplier.buildPatchStatusPayload(result);
        assertEquals(1, payload.get("successCount"));
        assertEquals(1, payload.get("failCount"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("patches");
        assertEquals(Boolean.TRUE, items.get(0).get("success"));
        assertEquals("aaa", items.get(0).get("searchSummary"));
        assertEquals("AAA", items.get(0).get("replaceSummary"));
        assertEquals(Boolean.FALSE, items.get(1).get("success"));
        assertEquals("missing", items.get(1).get("searchSummary"));
        assertTrue(String.valueOf(items.get(1).get("reason")).contains("未在源码中匹配"));
    }

    @Test
    void apply_statusesAllFailure() {
        String source = "hello\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "nope\n"
                + "=======\n"
                + "x\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);
        assertFalse(result.isSuccess());
        assertEquals(1, result.getStatuses().size());
        assertFalse(result.getStatuses().get(0).isSuccess());

        Map<String, Object> payload = PageOptimizePatchApplier.buildPatchStatusPayload(result);
        assertEquals(0, payload.get("successCount"));
        assertEquals(1, payload.get("failCount"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("patches");
        assertEquals(1, items.get(0).get("index"));
        assertEquals(Boolean.FALSE, items.get(0).get("success"));
        assertEquals("nope", items.get(0).get("searchSummary"));
        assertEquals("x", items.get(0).get("replaceSummary"));
        assertTrue(items.get(0).containsKey("reason"));
    }

    @Test
    void safeSummary_truncatesAndStripsControlChars() {
        String longText = "line1\nline2\t" + "x".repeat(200) + "\u0001hidden";
        String summary = PageOptimizePatchApplier.safeSummary(longText, PageOptimizePatchApplier.SUMMARY_MAX_CHARS);
        assertTrue(summary.length() <= PageOptimizePatchApplier.SUMMARY_MAX_CHARS + 1);
        assertTrue(summary.endsWith("…"));
        assertFalse(summary.contains("\n"));
        assertFalse(summary.contains("\u0001"));
        assertTrue(summary.startsWith("line1 line2"));
    }

    @Test
    void buildFullPageStatusPayload_doesNotFakePatches() {
        Map<String, Object> payload = PageOptimizePatchApplier.buildFullPageStatusPayload();
        assertEquals("full_page", payload.get("mode"));
        assertEquals(0, payload.get("total"));
        assertTrue(((List<?>) payload.get("patches")).isEmpty());
    }

    @Test
    void buildPatchStatusPayload_includesParseErrorWhenNoPatches() {
        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply("src", "no markers");
        Map<String, Object> payload = PageOptimizePatchApplier.buildPatchStatusPayload(result);
        assertEquals(0, payload.get("total"));
        assertTrue(payload.containsKey("parseError"));
    }

    @Test
    void containsPatchMarkers_detectsSearchReplaceDelimiters() {
        assertTrue(PageOptimizePatchApplier.containsPatchMarkers(
                "foo\n<<<<<<< SEARCH\nbar\n=======\nbaz\n>>>>>>> REPLACE\n"));
        assertTrue(PageOptimizePatchApplier.containsPatchMarkers("x\n>>>>>>> REPLACE\ny"));
        assertTrue(PageOptimizePatchApplier.containsPatchMarkers("<<<<<<< SEARCH alone"));
        assertFalse(PageOptimizePatchApplier.containsPatchMarkers("<template>\n  <div>ok</div>\n</template>\n"));
    }

    @Test
    void apply_recoversMissingReplaceDelimiterBetweenBlocks() {
        // AI 漏写中间的 >>>>>>> REPLACE，解析器应自动补全后再应用
        String source = "aaa\nbbb\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "aaa\n"
                + "=======\n"
                + "AAA\n"
                + "<<<<<<< SEARCH\n"
                + "bbb\n"
                + "=======\n"
                + "BBB\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getAppliedCount());
        assertEquals("AAA\nBBB\n", result.getSource());
        assertFalse(PageOptimizePatchApplier.containsPatchMarkers(result.getSource()));
    }

    @Test
    void insertMissingReplaceDelimiters_insertsBeforeNestedSearch() {
        String malformed = ""
                + "<<<<<<< SEARCH\n"
                + "aaa\n"
                + "=======\n"
                + "AAA\n"
                + "<<<<<<< SEARCH\n"
                + "bbb\n"
                + "=======\n"
                + "BBB\n"
                + ">>>>>>> REPLACE\n";
        String fixed = PageOptimizePatchApplier.insertMissingReplaceDelimiters(malformed);
        assertTrue(fixed.contains("AAA\n>>>>>>> REPLACE\n<<<<<<< SEARCH"));
        assertEquals(2, PageOptimizePatchApplier.parsePatches(fixed).size());
    }

    @Test
    void apply_handlesGluedReplaceAndSearchOnSameLine() {
        String source = ""
                + "<el-button type=\"info\" plain icon=\"Search\" @click=\"show = true\"></el-button>\n"
                + "<!-- drawer -->\n"
                + "<el-drawer v-model=\"show\">old</el-drawer>\n";
        String ai = ""
                + "<<<<<<< SEARCH<el-button type=\"info\" plain icon=\"Search\" @click=\"show = true\"></el-button>\n"
                + "=======\n"
                + "<el-button type=\"primary\" icon=\"Search\" @click=\"show = true\"></el-button>\n"
                + ">>>>>>> REPLACE <<<<<<< SEARCH\n"
                + "<!-- drawer -->\n"
                + "<el-drawer v-model=\"show\">old</el-drawer>\n"
                + "=======\n"
                + "<!-- drawer -->\n"
                + "<el-drawer v-model=\"show\">new</el-drawer>\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getAppliedCount());
        assertTrue(result.getSource().contains("type=\"primary\""));
        assertTrue(result.getSource().contains(">new</el-drawer>"));
        assertFalse(PageOptimizePatchApplier.containsPatchMarkers(result.getSource()));
        assertTrue(result.getStatuses().stream().allMatch(PageOptimizePatchApplier.PatchStatus::isSuccess));
    }

    @Test
    void apply_handlesGluedScriptPatchesAcrossBlocks() {
        String source = ""
                + "// 高级搜索状态\n"
                + "const showAdvancedQuery = ref(false);\n"
                + "const advancedParams = reactive({});\n"
                + "// init\n"
                + "advancedSearchFields.value.forEach(col => { init(col); });\n";
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "// 高级搜索状态\n"
                + "const showAdvancedQuery = ref(false);\n"
                + "=======\n"
                + "// 高级搜索状态\n"
                + "const showAdvancedQuery = ref(true);\n"
                + ">>>>>>> REPLACE <<<<<<< SEARCH\n"
                + "const advancedParams = reactive({});\n"
                + "=======\n"
                + "const advancedParams = reactive({ keyword: '' });\n"
                + ">>>>>>> REPLACE <<<<<<< SEARCH\n"
                + "// init\n"
                + "advancedSearchFields.value.forEach(col => { init(col); });\n"
                + "=======\n"
                + "// init\n"
                + "handleAdvancedReset();\n"
                + ">>>>>>> REPLACE\n";

        PageOptimizePatchApplier.ApplyResult result = PageOptimizePatchApplier.apply(source, ai);

        assertTrue(result.isSuccess());
        assertEquals(3, result.getAppliedCount());
        assertTrue(result.getSource().contains("ref(true)"));
        assertTrue(result.getSource().contains("keyword: ''"));
        assertTrue(result.getSource().contains("handleAdvancedReset()"));
        assertFalse(result.getStatuses().stream().anyMatch(s -> !s.isSuccess()));
    }
}
