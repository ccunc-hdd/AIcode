package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcDataService;


class LowcodeDataServiceHelperTest {

    private final LowcodeDataServiceHelper helper = new LowcodeDataServiceHelper();

    @Test
    void extractDataServiceCodesFromScript_extractsAllValidFormats() {
        String script = "<template>\n"
                + "  <div>\n"
                + "    <lc-stats service-code=\"api_stats_nrmx_summary\" />\n"
                + "    <lc-chart :service-code=\"'api_chart_nrmx_trend'\" />\n"
                + "  </div>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "import { getLcData } from '@/api/lc/dataService';\n"
                + "const res1 = await request({ url: '/api/lc/data-service/api_list_db_pool', method: 'post' });\n"
                + "const res2 = await getLcData('api_stats_category');\n"
                + "const placeholder = 'placeholder';\n"
                + "const randomVal = 'random_api_value';\n"
                + "</script>";

        Set<String> codes = helper.extractDataServiceCodesFromScript(script);

        assertNotNull(codes);
        assertEquals(4, codes.size());
        assertTrue(codes.contains("api_stats_nrmx_summary"));
        assertTrue(codes.contains("api_chart_nrmx_trend"));
        assertTrue(codes.contains("api_list_db_pool"));
        assertTrue(codes.contains("api_stats_category"));

        assertTrue(!codes.contains("placeholder"));
        assertTrue(!codes.contains("random_api_value"));
    }

    @Test
    void reconcileServicesFromScriptChecked_reconcilesNativeServices() {
        List<SysLcDataService> services = new java.util.ArrayList<>();
        String script = "const res = await getLcData('api_native_plan_progress');";

        List<String> unresolved = helper.reconcileServicesFromScriptChecked(services, script, "");

        assertTrue(unresolved.isEmpty());
        assertEquals(1, services.size());
        assertEquals("api_native_plan_progress", services.get(0).getCode());
        assertEquals("原生展示占位服务(api_native_plan_progress)", services.get(0).getName());
        assertEquals("SELECT 1 AS placeholder WHERE 1 = 0", services.get(0).getCustomSql());
    }
}
