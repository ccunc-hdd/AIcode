package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;

class LowcodeWriteBlockMarkerHelperTest {

    private final LowcodeWriteBlockMarkerHelper helper = new LowcodeWriteBlockMarkerHelper();

    @Test
    void ensureBusinessBlockMarkers_wrapsLcListWithSlotLabel() {
        String vue = "<template>\n"
                + "  <div class=\"page\">\n"
                + "    <lc-list table-name=\"lc_demo\" />\n"
                + "  </div>\n"
                + "</template>\n";
        JSONObject mapping = JSONObject.parseObject("""
                {
                  "components": [
                    { "slot": "main", "label": "主列表区", "component": "lc-list", "tableName": "lc_demo" }
                  ]
                }
                """);
        String out = helper.ensureBusinessBlockMarkers(vue, mapping);
        assertTrue(out.contains("<!-- 业务区域：主列表区 -->"));
        assertTrue(out.contains("<!-- LC_BLOCK: main -->"));
        assertTrue(out.contains("<!-- /LC_BLOCK -->"));
        assertTrue(out.contains("<lc-list table-name=\"lc_demo\" />"));
    }

    @Test
    void ensureBusinessBlockMarkers_skipsWhenAlreadyPresent() {
        String vue = "<template>\n"
                + "  <!-- 业务区域：主列表区 -->\n"
                + "  <!-- LC_BLOCK: main -->\n"
                + "  <lc-list table-name=\"lc_demo\" />\n"
                + "  <!-- /LC_BLOCK -->\n"
                + "</template>\n";
        JSONObject mapping = JSONObject.parseObject("""
                {
                  "components": [
                    { "slot": "main", "label": "主列表区", "component": "lc-list" }
                  ]
                }
                """);
        String out = helper.ensureBusinessBlockMarkers(vue, mapping);
        int count = out.split("LC_BLOCK: main", -1).length - 1;
        assertTrue(count == 1);
    }
}
