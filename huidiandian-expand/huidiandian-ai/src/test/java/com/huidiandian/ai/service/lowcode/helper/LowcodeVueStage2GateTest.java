package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchApplier.NearestSnippet;

/**
 * W3 阶段二：错误压缩、领域静态规则、SEARCH 最近似诊断。
 */
class LowcodeVueStage2GateTest {

    private final LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();

    @Test
    void compressor_limitsAndExtractsSnippet() {
        String raw = "error: src/App.vue:12:5 Unexpected token\n"
                + "error: foo\nerror: bar\nerror: baz\nerror: a\nerror: b\n"
                + "error: c\nerror: d\nerror: e\nerror: f\nerror: g\nerror: h\nerror: i";
        String vue = "L1\nL2\nL3\nL4\nL5\nL6\nL7\nL8\nL9\nL10\nL11\nBAD_LINE\nL13\nL14";
        String compressed = LowcodeVueBuildErrorCompressor.compress(raw, vue);
        assertTrue(compressed.contains("最多 10 条"));
        assertTrue(compressed.contains("另有"));
        assertTrue(compressed.contains("相关源码片段"));
        assertTrue(compressed.contains("12|"));
        assertTrue(compressed.contains("只修复上述错误"));
    }

    @Test
    void compressor_prefersFrameAbsoluteLineOverScriptRelativeLoc() {
        // Vite (80:13) 是 script 相对行；frame 的 231| 才是整文件绝对行
        String raw = "[vue/compiler-sfc] Unexpected token, expected \",\" (80:13)\n\n"
                + "Page.vue\n"
                + "231|      lcListRef.value.queryParams = {\n"
                + "232|        ...lcListRef.value.queryParams,\n"
                + "233|      lcListRef.value.fetchData();\n";
        StringBuilder vue = new StringBuilder();
        for (int i = 1; i <= 235; i++) {
            if (i == 233) {
                vue.append("BAD_FETCH\n");
            } else {
                vue.append("L").append(i).append("\n");
            }
        }
        String compressed = LowcodeVueBuildErrorCompressor.compress(raw, vue.toString());
        assertTrue(compressed.contains("约第 231 行附近"));
        assertTrue(compressed.contains("BAD_FETCH"));
        assertFalse(compressed.contains("约第 80 行附近"));
    }

    @Test
    void writeRules_rejectEchartsAndRouterPushAndMock() {
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\nimport * as echarts from 'echarts'\n</script>", null)
                .contains("echarts"));
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\nrouter.push('/x')\n</script>", null)
                .contains("router.push"));
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\nconst mockList = ref([{ id: 1, name: 'a' }])\n</script>", null)
                .contains("mock"));
        assertTrue(validator.validateWritePipelineRules(
                "<script setup>\ngetLcData('lc_xxx/' + id)\n</script>", null)
                .contains("路径拼接"));
    }

    @Test
    void writeRules_rejectTableNotInMapping() {
        JSONObject mapping = JSON.parseObject("""
                {"tableName":"lc_progress","components":[{"tableName":"lc_progress"}]}
                """);
        String vue = "<template><lc-form table-name=\"lc_invented\" /></template><script setup></script>";
        String err = validator.validateWritePipelineRules(vue, mapping);
        assertTrue(err.contains("lc_invented"));
        assertTrue(err.contains("表白名单"));
    }

    @Test
    void nearestSnippet_reportsSimilarityWithoutApplying() {
        String source = "line1\nconst a = 1\nconst b = 2\nline4\n";
        String find = "const a = 1\nconst b = 3\n";
        NearestSnippet nearest = PageOptimizePatchApplier.findNearestSnippet(source, find);
        assertTrue(nearest.similarity >= 0.5);
        assertEquals(2, nearest.startLine);
        String diag = PageOptimizePatchApplier.diagnoseSearchMiss(source, find, 0);
        assertTrue(diag.contains("最近似片段"));
        assertTrue(diag.contains("未自动替换"));
        assertFalse(diag.contains("已替换"));
    }
}
