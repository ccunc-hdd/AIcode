package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class PageOptimizeClickBindingHelperTest {

    @Test
    void buildContext_mapsClickToHandlerAndRowActionDispatch() {
        String vue = ""
                + "<template>\n"
                + "  <el-button @click=\"lc_lclist_1_handleQuery\">搜索</el-button>\n"
                + "  <el-button @click.stop=\"lc_lclist_1_handleRowAction(btn.type || btn, row)\">操作</el-button>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "const lc_lclist_1_handleQuery = () => {}\n"
                + "const lc_lclist_1_handleEdit = (row) => {}\n"
                + "const lc_lclist_1_handleRowAction = (type, row) => {\n"
                + "  if (type === 'edit') lc_lclist_1_handleEdit(row)\n"
                + "  if (type === 'delete') lc_lclist_1_handleDelete(row)\n"
                + "}\n"
                + "const lc_lclist_1_handleDelete = (row) => {}\n"
                + "</script>\n";

        String ctx = PageOptimizeClickBindingHelper.buildContext(vue);

        assertTrue(ctx.contains("2.8 元素点击"));
        assertTrue(ctx.contains("lc_lclist_1_handleQuery"));
        assertTrue(ctx.contains("lc_lclist_1_handleRowAction"));
        assertTrue(ctx.contains("edit") && ctx.contains("lc_lclist_1_handleEdit"));
        assertTrue(ctx.contains("成对修改"));
    }

    @Test
    void extractPrimaryHandler_prefersHandleName() {
        assertEquals("lc_lclist_1_handleRowAction",
                PageOptimizeClickBindingHelper.extractPrimaryHandler(
                        "lc_lclist_1_handleRowAction(btn.type || btn, row)"));
        assertEquals("lc_lclist_1_handleQuery",
                PageOptimizeClickBindingHelper.extractPrimaryHandler("lc_lclist_1_handleQuery"));
    }

    @Test
    void extractPrimaryHandler_supportsObjectBinding() {
        assertEquals("lc_lclist_1.handleQuery",
                PageOptimizeClickBindingHelper.extractPrimaryHandler("lc_lclist_1.handleQuery"));
        assertEquals("lc_lclist_1.handleRowAction",
                PageOptimizeClickBindingHelper.extractPrimaryHandler(
                        "lc_lclist_1.handleRowAction(btn.type || btn, row)"));
    }

    @Test
    void buildContext_mapsObjectBindingClick() {
        String vue = ""
                + "<template>\n"
                + "  <el-button @click=\"lc_lclist_1.handleQuery\">搜索</el-button>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "const lc_lclist_1 = createLcListRuntime({ tableName: 'lc_a' });\n"
                + "</script>\n";
        String ctx = PageOptimizeClickBindingHelper.buildContext(vue);
        assertTrue(ctx.contains("lc_lclist_1.handleQuery"));
    }

    @Test
    void extractRowActionDispatch_readsTypeBranches() {
        String script = ""
                + "const lc_lclist_1_handleRowAction = (type, row) => {\n"
                + "  if (type === 'edit') lc_lclist_1_handleEdit(row)\n"
                + "  if (type === 'view') lc_lclist_1_handleView(row)\n"
                + "}\n";
        Map<String, String> map = PageOptimizeClickBindingHelper.extractRowActionDispatch(
                script, "lc_lclist_1_handleRowAction");
        assertEquals("lc_lclist_1_handleEdit", map.get("edit"));
        assertEquals("lc_lclist_1_handleView", map.get("view"));
    }

    @Test
    void extractRowActionDispatch_readsSwitchCaseAcrossLines() {
        String script = ""
                + "const lc_lclist_1_handleRowAction = (type, row) => {\n"
                + "  switch (type) {\n"
                + "    case 'edit':\n"
                + "      lc_lclist_1_handleEdit(row);\n"
                + "      break;\n"
                + "    case 'delete':\n"
                + "      lc_lclist_1_handleDelete(row);\n"
                + "      break;\n"
                + "  }\n"
                + "}\n";
        Map<String, String> map = PageOptimizeClickBindingHelper.extractRowActionDispatch(
                script, "lc_lclist_1_handleRowAction");
        assertEquals("lc_lclist_1_handleEdit", map.get("edit"));
        assertEquals("lc_lclist_1_handleDelete", map.get("delete"));
    }

    @Test
    void buildContext_emptyWhenNoBindings() {
        assertEquals("", PageOptimizeClickBindingHelper.buildContext("<template><div/></template>"));
    }
}
