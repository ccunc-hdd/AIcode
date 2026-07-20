package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcDataService;


class LowcodeDataServiceHelperTest {

    private final LowcodeDataServiceHelper helper = new LowcodeDataServiceHelper();

    @BeforeEach
    void injectHelpers() throws Exception {
        Field sqlHelperField = LowcodeDataServiceHelper.class.getDeclaredField("sqlHelper");
        sqlHelperField.setAccessible(true);
        sqlHelperField.set(helper, new LowcodeSqlHelper());

        Field fieldMappingField = LowcodeDataServiceHelper.class.getDeclaredField("fieldMappingHelper");
        fieldMappingField.setAccessible(true);
        fieldMappingField.set(helper, new LowcodeFieldMappingHelper());
    }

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

    @Test
    void resolveChineseServiceName_prefersCandidateWithChinese() {
        assertEquals("栏目发布概览", helper.resolveChineseServiceName("api_stats_xxx", "栏目发布概览"));
    }

    @Test
    void resolveChineseServiceName_fallsBackWhenNoChinese() {
        assertEquals("统计指标服务", helper.resolveChineseServiceName("api_stats_overview", "api_stats_overview"));
        assertEquals("图表数据服务", helper.resolveChineseServiceName("api_chart_trend", null));
        assertEquals("列表查询服务", helper.resolveChineseServiceName("api_list_main", "list"));
        assertEquals("数据查询服务", helper.resolveChineseServiceName("api_other_x", "englishOnly"));
    }

    @Test
    void buildDataServicesFromSqlDesign_parsesChineseNameAfterPipe() {
        String sqlBlock = "<sql_block>\n"
                + "-- service: api_stats_nrfb_overview | 栏目发布概览\n"
                + "SELECT COUNT(1) AS total FROM lc_demo t WHERE t.del_flag = '0';\n"
                + "\n"
                + "-- service: api_chart_nrfb_lanmu\n"
                + "SELECT t.col AS name, COUNT(1) AS value FROM lc_demo t GROUP BY t.col;\n"
                + "</sql_block>";

        List<SysLcDataService> services = helper.buildDataServicesFromSqlDesign(sqlBlock);

        assertEquals(2, services.size());
        assertEquals("api_stats_nrfb_overview", services.get(0).getCode());
        assertEquals("栏目发布概览", services.get(0).getName());
        assertEquals("api_chart_nrfb_lanmu", services.get(1).getCode());
        assertEquals("图表数据服务", services.get(1).getName());
    }

    @Test
    void buildDataServicesFromSqlDesign_stripsTrailingFieldMappingsWithoutSemicolon() {
        String raw = "-- service: api_native_nav_tree\n"
                + "SELECT\n"
                + "    t.reportyear,\n"
                + "    t.infotype,\n"
                + "    CASE\n"
                + "        WHEN SUM(CASE WHEN t.audit_status = 'submitted' THEN 1 ELSE 0 END) = COUNT(*) "
                + "THEN 'completed'\n"
                + "        ELSE 'not_started'\n"
                + "    END AS status\n"
                + "FROM lc_jcxxtbjd t\n"
                + "WHERE t.del_flag = '0'\n"
                + "GROUP BY t.reportyear, t.infotype\n"
                + "ORDER BY t.reportyear DESC, t.infotype ASC\n"
                + "\n"
                + "field_mappings\n"
                + "[\n"
                + "  {\n"
                + "    \"serviceCode\": \"api_native_nav_tree\",\n"
                + "    \"alias\": \"reportyear\"\n"
                + "  }\n"
                + "]";

        List<SysLcDataService> services = helper.buildDataServicesFromSqlDesign(raw);

        assertEquals(1, services.size());
        String sql = services.get(0).getCustomSql();
        assertTrue(sql.contains("FROM lc_jcxxtbjd t"));
        assertTrue(!sql.contains("field_mappings"));
        assertTrue(!sql.contains("serviceCode"));
    }

    @Test
    void isSqlTrailerLine_detectsFieldMappingsAndJson() {
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("field_mappings"));
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("<field_mappings>"));
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("```"));
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("["));
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("{"));
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("json"));
        assertTrue(LowcodeDataServiceHelper.isSqlTrailerLine("JSON"));
        assertTrue(!LowcodeDataServiceHelper.isSqlTrailerLine("FROM lc_demo t"));
        assertTrue(!LowcodeDataServiceHelper.isSqlTrailerLine(""));
    }

    @Test
    void buildDataServicesFromSqlDesign_stopsAtBareJsonLanguageTag() {
        // 复现 23:25 W2 失败：围栏剥离后残留 json，EXPLAIN near 'json'
        String raw = "-- service: api_native_nav_tree\n"
                + "SELECT\n"
                + "    t.reportyear,\n"
                + "    t.infotype,\n"
                + "    CASE WHEN COUNT(*) = 1 THEN '已完成' ELSE '未开始' END AS status\n"
                + "FROM lc_jcxxtbjd t\n"
                + "WHERE t.del_flag = '0'\n"
                + "GROUP BY t.reportyear, t.infotype\n"
                + "ORDER BY t.reportyear DESC, t.infotype\n"
                + "json\n"
                + "[\n"
                + "  {\"serviceCode\": \"api_native_nav_tree\", \"alias\": \"reportyear\"}\n"
                + "]";

        List<SysLcDataService> services = helper.buildDataServicesFromSqlDesign(raw);

        assertEquals(1, services.size());
        String sql = services.get(0).getCustomSql();
        assertTrue(sql.contains("FROM lc_jcxxtbjd t"));
        assertTrue(!sql.toLowerCase().contains("json"));
        assertTrue(!sql.contains("serviceCode"));
    }

    @Test
    void buildDataServicesFromSqlDesign_parsesWithCteAfterServiceHeader() {
        String raw = "-- service: api_native_nav_tree\n"
                + "WITH RECURSIVE tree AS (\n"
                + "  SELECT id, parent_id, name FROM lc_nav WHERE parent_id = 0\n"
                + "  UNION ALL\n"
                + "  SELECT c.id, c.parent_id, c.name FROM lc_nav c JOIN tree t ON c.parent_id = t.id\n"
                + ")\n"
                + "SELECT id, parent_id, name FROM tree;\n";

        List<SysLcDataService> services = helper.buildDataServicesFromSqlDesign(raw);

        assertEquals(1, services.size());
        assertEquals("api_native_nav_tree", services.get(0).getCode());
        assertTrue(services.get(0).getCustomSql().toUpperCase().startsWith("WITH"));
    }
}
