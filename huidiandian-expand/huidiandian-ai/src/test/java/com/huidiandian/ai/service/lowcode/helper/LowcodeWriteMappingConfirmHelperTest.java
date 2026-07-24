package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConfirmReqVo;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 分区表 / SQL 字段映射确认载荷构建测试（无 Mockito）。
 */
class LowcodeWriteMappingConfirmHelperTest {

    private final LowcodeWriteMappingConfirmHelper helper = new LowcodeWriteMappingConfirmHelper();
    private final LowcodeAnalysisValidator analysisValidator = new LowcodeAnalysisValidator();
    private StubPageFieldHelper pageFieldHelper;

    @BeforeEach
    void injectDependencies() throws Exception {
        pageFieldHelper = new StubPageFieldHelper();
        setField(helper, "analysisValidator", analysisValidator);
        setField(helper, "pageFieldHelper", pageFieldHelper);
    }

    @Test
    void enrichMarksMissingTableAsUnresolved() {
        pageFieldHelper.registered.add("lc_progress");
        pageFieldHelper.registered.add("lc_report");

        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"classic_list","components":[{"slot":"main","label":"报送进度","component":"lc-list","tableName":""}],"services":[]}
                </mapping_json>
                """;

        Object[] result = helper.enrichAndBuildZoneConfirm(w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONObject payload = (JSONObject) result[1];
        assertTrue(payload.getBooleanValue("hasUnresolved"));
        JSONArray zones = payload.getJSONArray("zones");
        assertEquals(1, zones.size());
        assertFalse(zones.getJSONObject(0).getBooleanValue("tableResolved"));
        assertTrue(zones.getJSONObject(0).getString("warnReason").contains("未检测到"));
    }

    @Test
    void enrichAcceptsWhitelistedTable() {
        pageFieldHelper.registered.add("lc_progress");
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"classic_list","components":[{"slot":"main","label":"列表","component":"lc-list","tableName":"lc_progress"}],"services":[]}
                </mapping_json>
                """;

        Object[] result = helper.enrichAndBuildZoneConfirm(w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONObject payload = (JSONObject) result[1];
        assertFalse(payload.getBooleanValue("hasUnresolved"));
        assertTrue(payload.getJSONArray("zones").getJSONObject(0).getBooleanValue("tableResolved"));
    }

    @Test
    void enrichAllowsStatsComponentBackedByServiceWithoutTable() {
        pageFieldHelper.registered.add("lc_xtqd");
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","components":[
                  {"slot":"top_stats","label":"顶部指标卡片区","component":"lc-stats","tableName":"","serviceCode":"api_stats_overview","tableResolved":false,"warnReason":"多表聚合由服务提供"},
                  {"slot":"todo_1","label":"待办","component":"lc-todo-list","tableName":"lc_xtqd"}
                ],"services":[{"serviceCode":"api_stats_overview","type":"stats"}]}
                </mapping_json>
                """;

        Object[] result = helper.enrichAndBuildZoneConfirm(w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONObject payload = (JSONObject) result[1];
        assertFalse(payload.getBooleanValue("hasUnresolved"), "有 serviceCode 的分区不应阻断确认");
        JSONArray zones = payload.getJSONArray("zones");
        JSONObject statsZone = null;
        for (int i = 0; i < zones.size(); i++) {
            JSONObject z = zones.getJSONObject(i);
            if ("top_stats".equals(z.getString("slot"))) {
                statsZone = z;
                break;
            }
        }
        assertTrue(statsZone != null);
        assertTrue(statsZone.getBooleanValue("optionalTable"));
        assertTrue(statsZone.getBooleanValue("tableResolved"));
        assertEquals("api_stats_overview", statsZone.getString("serviceCode"));
        assertTrue(statsZone.getString("warnReason").contains("api_stats_overview"));
    }

    @Test
    void enrichAllowsChartComponentBackedByServiceWithoutTable() {
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","components":[
                  {"slot":"chart1","label":"信创状态","component":"lc-chart","serviceCode":"api_chart_xc_status"}
                ],"services":[]}
                </mapping_json>
                """;

        Object[] result = helper.enrichAndBuildZoneConfirm(w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONObject payload = (JSONObject) result[1];
        assertFalse(payload.getBooleanValue("hasUnresolved"));
        JSONObject zone = payload.getJSONArray("zones").getJSONObject(0);
        assertTrue(zone.getBooleanValue("optionalTable"));
        assertTrue(zone.getBooleanValue("tableResolved"));
    }

    @Test
    void enrichAllowsStatsEvenWithoutServiceCodeOnComponent() {
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","components":[
                  {"slot":"top_stats","label":"顶部指标","component":"lc-stats","tableName":""}
                ],"services":[]}
                </mapping_json>
                """;

        Object[] result = helper.enrichAndBuildZoneConfirm(w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONObject payload = (JSONObject) result[1];
        assertFalse(payload.getBooleanValue("hasUnresolved"));
        assertTrue(payload.getJSONArray("zones").getJSONObject(0).getBooleanValue("optionalTable"));
    }

    @Test
    void fillServiceCodeFromServices_bySlot() {
        JSONObject item = new JSONObject();
        item.put("slot", "top_stats");
        JSONArray services = JSONArray.parseArray(
                "[{\"slot\":\"top_stats\",\"serviceCode\":\"api_stats_overview\"}]");
        LowcodeWriteMappingConfirmHelper.fillServiceCodeFromServices(item, services);
        assertEquals("api_stats_overview", item.getString("serviceCode"));
    }

    @Test
    void markOptionalIfServiceBacked_noopWithoutService() {
        JSONObject zone = new JSONObject();
        zone.put("tableName", "");
        zone.put("tableResolved", false);
        LowcodeWriteMappingConfirmHelper.markOptionalIfServiceBacked(zone, new JSONObject());
        assertFalse(zone.getBooleanValue("optionalTable"));
        assertFalse(zone.getBooleanValue("tableResolved"));
    }

    @Test
    void extractFieldMappingsFromSqlBlock() {
        String sql = "<sql_block>\n-- service: api_stats_x\nSELECT 1 AS pendingCount;\n</sql_block>\n"
                + "<field_mappings>[{\"serviceCode\":\"api_stats_x\",\"alias\":\"pendingCount\","
                + "\"physicalColumn\":\"t.id\",\"expr\":\"COUNT(*)\",\"mapped\":false,"
                + "\"warnReason\":\"物理列不在白名单\"}]</field_mappings>";
        JSONArray mappings = helper.extractFieldMappings(sql);
        assertEquals(1, mappings.size());
        assertEquals("pendingCount", mappings.getJSONObject(0).getString("alias"));
        assertFalse(mappings.getJSONObject(0).getBooleanValue("mapped"));
    }

    @Test
    void buildSqlFieldConfirmMarksEmptyPhysicalColumnUnresolved() {
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","components":[{"slot":"nav","label":"导航","component":"lc-list","tableName":"lc_report"}],"services":[]}
                </mapping_json>
                """;
        String sql = "<sql_block>\n-- service: api_native_nav_tree\n"
                + "SELECT reportyear AS reportyear, COUNT(*) AS totalCount FROM lc_report;\n"
                + "</sql_block>";

        JSONObject payload = helper.buildSqlFieldConfirm(sql, w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONArray mappings = payload.getJSONArray("fieldMappings");
        assertTrue(mappings.size() >= 1);
        assertTrue(payload.getBooleanValue("hasUnresolved"));
        assertFalse(mappings.getJSONObject(0).getBooleanValue("mapped"));
        assertTrue(mappings.getJSONObject(0).getString("warnReason").contains("请选择"));
    }

    @Test
    void buildSqlFieldConfirm_acceptsAuditStatusAsCoreSystemColumn() {
        pageFieldHelper.whitelist.add("reportyear");
        pageFieldHelper.whitelist.add("infotype");
        // 故意不含 audit_status：应仍由平台 CORE_SYSTEM_COLUMNS 认可
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","nativeBlocks":[{"slot":"nav","serviceCode":"api_native_nav_tree","tableName":"lc_jcxxtbjd"}],"services":[]}
                </mapping_json>
                """;
        String sql = "<sql_block>\n-- service: api_native_nav_tree\n"
                + "SELECT t.reportyear,\n"
                + "CASE WHEN SUM(CASE WHEN t.audit_status = '2' THEN 1 ELSE 0 END) = COUNT(*) "
                + "THEN 'completed' ELSE 'not_started' END AS status\n"
                + "FROM lc_jcxxtbjd t WHERE t.del_flag = '0'\n"
                + "GROUP BY t.reportyear;\n"
                + "</sql_block>\n"
                + "<field_mappings>[{\"serviceCode\":\"api_native_nav_tree\",\"alias\":\"status\","
                + "\"physicalColumn\":\"t.audit_status\","
                + "\"expr\":\"SUM(CASE WHEN t.audit_status = '2' THEN 1 ELSE 0 END)\","
                + "\"mapped\":false,\"warnReason\":\"物理列不在白名单\"}]</field_mappings>";

        JSONObject payload = helper.buildSqlFieldConfirm(sql, w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONArray mappings = payload.getJSONArray("fieldMappings");
        assertEquals(1, mappings.size());
        assertTrue(mappings.getJSONObject(0).getBooleanValue("mapped"),
                "audit_status 应为平台默认列，mapped=true");
        assertEquals("", mappings.getJSONObject(0).getString("warnReason"));
        assertFalse(payload.getBooleanValue("hasUnresolved"));
    }

    @Test
    void buildSqlFieldConfirm_acceptsCamelCaseWhenModelHasSnake() {
        pageFieldHelper.whitelist.add("report_year");
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"classic_list","tableName":"lc_report","components":[{"slot":"main","tableName":"lc_report"}],"services":[]}
                </mapping_json>
                """;
        String sql = "<sql_block>\n-- service: api_stats_x\nSELECT t.report_year AS reportYear FROM lc_report t;\n"
                + "</sql_block>\n"
                + "<field_mappings>[{\"serviceCode\":\"api_stats_x\",\"alias\":\"reportYear\","
                + "\"physicalColumn\":\"t.reportYear\",\"expr\":\"t.report_year\","
                + "\"mapped\":false,\"warnReason\":\"物理列不在白名单\"}]</field_mappings>";

        JSONObject payload = helper.buildSqlFieldConfirm(sql, w1, new SysLcPageSource(), new AgentConvertReqVo());
        assertTrue(payload.getJSONArray("fieldMappings").getJSONObject(0).getBooleanValue("mapped"));
    }

    @Test
    void buildSqlFieldConfirm_acceptsSumCaseExprAsPhysicalColumn() {
        pageFieldHelper.whitelist.add("audit_status");
        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","nativeBlocks":[{"slot":"nav","tableName":"lc_jcxxtbjd"}],"services":[]}
                </mapping_json>
                """;
        String sql = "<sql_block>\n-- service: api_native_nav_tree\nSELECT 1 AS status;\n</sql_block>\n"
                + "<field_mappings>[{\"serviceCode\":\"api_native_nav_tree\",\"alias\":\"status\","
                + "\"physicalColumn\":\"SUM(CASE WHEN t.audit_status = '已提交' THEN 1 ELSE 0 END)\","
                + "\"expr\":\"\",\"mapped\":false,\"warnReason\":\"物理列不在白名单\"}]</field_mappings>";

        JSONObject payload = helper.buildSqlFieldConfirm(sql, w1, new SysLcPageSource(), new AgentConvertReqVo());
        assertTrue(payload.getJSONArray("fieldMappings").getJSONObject(0).getBooleanValue("mapped"));
    }

    @Test
    void buildSqlFieldConfirm_acceptsColumnsPresentInAllowedDropdown() {
        pageFieldHelper.whitelist.add("id");
        pageFieldHelper.tableColumns.add("reportyear");
        pageFieldHelper.tableColumns.add("infotype");
        pageFieldHelper.columnOptions.add(opt("reportyear", "lc_jcxtbjd", "报送年度"));
        pageFieldHelper.columnOptions.add(opt("infotype", "lc_jcxtbjd", "报送类型"));

        String w1 = """
                <analysis>x</analysis>
                <mapping_json>
                {"pageType":"portal","nativeBlocks":[{"slot":"nav","tableName":"lc_jcxtbjd"}],"services":[]}
                </mapping_json>
                """;
        String sql = "<sql_block>\n-- service: api_native_nav_tree_status\n"
                + "SELECT t.reportyear AS reportyear, t.infotype AS infotype FROM lc_jcxtbjd t;\n"
                + "</sql_block>\n"
                + "<field_mappings>["
                + "{\"serviceCode\":\"api_native_nav_tree_status\",\"alias\":\"reportyear\","
                + "\"physicalColumn\":\"t.reportyear\",\"expr\":\"t.reportyear\",\"mapped\":false,"
                + "\"warnReason\":\"物理列不在白名单\"},"
                + "{\"serviceCode\":\"api_native_nav_tree_status\",\"alias\":\"infotype\","
                + "\"physicalColumn\":\"t.infotype\",\"expr\":\"t.infotype\",\"mapped\":false,"
                + "\"warnReason\":\"物理列不在白名单\"}"
                + "]</field_mappings>";

        JSONObject payload = helper.buildSqlFieldConfirm(sql, w1, new SysLcPageSource(), new AgentConvertReqVo());
        JSONArray mappings = payload.getJSONArray("fieldMappings");
        assertEquals(2, mappings.size());
        assertTrue(mappings.getJSONObject(0).getBooleanValue("mapped"), "reportyear 应已映射");
        assertTrue(mappings.getJSONObject(1).getBooleanValue("mapped"), "infotype 应已映射");
        assertFalse(payload.getBooleanValue("hasUnresolved"));
    }

    private static JSONObject opt(String columnName, String tableName, String comment) {
        JSONObject o = new JSONObject();
        o.put("value", columnName);
        o.put("columnName", columnName);
        o.put("tableName", tableName);
        o.put("label", comment + "（" + tableName + "." + columnName + "）");
        return o;
    }

    @Test
    void applySqlConfirmRewritesFieldMappings() {
        String sql = "<sql_block>SELECT 1 AS a</sql_block>\n"
                + "<field_mappings>[{\"serviceCode\":\"api_x\",\"alias\":\"a\",\"physicalColumn\":\"\",\"mapped\":false}]</field_mappings>";
        AgentConfirmReqVo confirm = new AgentConfirmReqVo();
        AgentConfirmReqVo.SqlFieldMappingItem item = new AgentConfirmReqVo.SqlFieldMappingItem();
        item.setServiceCode("api_x");
        item.setAlias("a");
        item.setPhysicalColumn("lc_report.report_year");
        item.setMapped(true);
        confirm.setFieldMappings(java.util.List.of(item));

        String applied = helper.applySqlConfirm(sql, confirm);
        assertTrue(applied.contains("lc_report.report_year"));
        assertTrue(applied.contains("<field_mappings>"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        var field = LowcodeWriteMappingConfirmHelper.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /** 仅覆盖本测试所需方法 */
    private static final class StubPageFieldHelper extends LowcodePageFieldHelper {
        private final Set<String> registered = new LinkedHashSet<>();
        private final Set<String> whitelist = new LinkedHashSet<>();
        private final Set<String> tableColumns = new LinkedHashSet<>();
        private final JSONArray columnOptions = new JSONArray();

        @Override
        public Set<String> loadRegisteredTableNames(SysLcPageSource source, AgentConvertReqVo vo) {
            return registered;
        }

        @Override
        public Set<String> resolveWhitelist(SysLcPageSource source, AgentConvertReqVo vo, String renderedPrompt) {
            return new LinkedHashSet<>(whitelist);
        }

        @Override
        public Set<String> loadTableColumnsByName(String tableName) {
            return new LinkedHashSet<>(tableColumns);
        }

        @Override
        public JSONArray listColumnOptionsByTableNames(Set<String> tableNames) {
            return columnOptions;
        }
    }
}
