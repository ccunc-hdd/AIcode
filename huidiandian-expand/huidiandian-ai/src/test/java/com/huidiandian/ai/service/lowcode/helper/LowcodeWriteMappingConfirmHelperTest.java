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

        @Override
        public Set<String> loadRegisteredTableNames(SysLcPageSource source, AgentConvertReqVo vo) {
            return registered;
        }

        @Override
        public Set<String> resolveWhitelist(SysLcPageSource source, AgentConvertReqVo vo, String renderedPrompt) {
            return new LinkedHashSet<>();
        }

        @Override
        public JSONArray listColumnOptionsByTableNames(Set<String> tableNames) {
            return new JSONArray();
        }
    }
}
