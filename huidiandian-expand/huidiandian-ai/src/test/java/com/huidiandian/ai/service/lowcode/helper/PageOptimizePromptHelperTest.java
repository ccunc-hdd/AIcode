package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Field;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PageOptimizePromptHelperTest {

    private PageOptimizePromptHelper helper;

    @BeforeEach
    void setUp() throws Exception {
        helper = new PageOptimizePromptHelper();
        PromptTemplateLoader loader = new PromptTemplateLoader();
        setField(loader, "externalDir", "");
        setField(loader, "hotReload", false);
        setField(helper, "promptTemplateLoader", loader);
    }

    @Test
    void buildPageOutline_extractsBlockAndSectionComments() {
        String vue = ""
                + "<!-- LC_BLOCK: lc_form_1 -->\n"
                + "<!-- 上方报送基本信息栏 -->\n"
                + "<div class=\"info\">x</div>\n"
                + "<!-- /LC_BLOCK -->\n"
                + "<!-- 解包自 lc-form 实例 1 -->\n";

        String outline = helper.buildPageOutline(vue);

        assertTrue(outline.contains("lc_form_1"));
        assertTrue(outline.contains("上方报送基本信息栏"));
        assertTrue(!outline.contains("解包自"));
    }

    @Test
    void buildExpandUserPrompt_replacesPlaceholders() {
        String prompt = helper.buildExpandUserPrompt("把标题改成只读", "- 区块标记: lc_form_1", "标题[title]");
        assertTrue(prompt.contains("把标题改成只读"));
        assertTrue(prompt.contains("lc_form_1"));
        assertTrue(prompt.contains("标题[title]"));
    }

    @Test
    void buildExpandUserPrompt_appendsErrorContextWhenPresent() {
        String prompt = helper.buildExpandUserPrompt(
                "修一下报错", "- 区块标记: lc_form_1", "标题[title]", "xxx is not defined");
        assertTrue(prompt.contains("修一下报错"));
        assertTrue(prompt.contains("用户粘贴的报错原文"));
        assertTrue(prompt.contains("xxx is not defined"));
    }

    @Test
    void buildTreeClickContext_extractsUnpackedListTreeHandler() {
        String vue = ""
                + "<el-tree @node-click=\"lc_lclist_1_handleTreeNodeClick\" />\n"
                + "const lc_lclist_1_prop_treeRelationField = ref('infotype');\n"
                + "const lc_lclist_1_handleTreeNodeClick = (nodeData) => {};\n";

        String context = helper.buildTreeClickContext(vue);

        assertTrue(context.contains("2.6 左树点击联动说明"));
        assertTrue(context.contains("lc_lclist_1_handleTreeNodeClick"));
        assertTrue(context.contains("infotype"));
        assertTrue(context.contains("queryParams["));
    }

    @Test
    void buildTreeClickContext_returnsEmptyWhenNoTree() {
        assertFalse(helper.buildTreeClickContext("<div>plain</div>").contains("2.6"));
    }

    @Test
    void buildTreeClickContext_warnsUnpackedLcListRef() {
        String vue = ""
                + "<div ref=\"lcListRef\" class=\"lc_lclist_1-wrapper\"></div>\n"
                + "const lc_lclist_1_queryParams = reactive({});\n"
                + "const handleNavNodeClick = (node) => {};\n"
                + "@node-click=\"handleNavNodeClick\"\n";

        String context = helper.buildTreeClickContext(vue);

        assertTrue(context.contains("ref 说明"));
        assertTrue(context.contains("禁止"));
        assertTrue(context.contains("lc_lclist_1_handleQuery"));
    }

    @Test
    void buildUserPrompt_appendsErrorContextWhenPresent() {
        String prompt = helper.buildUserPrompt("改标题", "", "<template></template>", "", "Unexpected token");
        assertTrue(prompt.contains("改标题"));
        assertTrue(prompt.contains("Unexpected token"));
        assertTrue(prompt.contains("优先采信"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
