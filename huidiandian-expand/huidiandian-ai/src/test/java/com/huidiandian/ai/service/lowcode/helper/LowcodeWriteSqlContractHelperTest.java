package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * W2 服务码闭环与返回契约校验测试。
 */
class LowcodeWriteSqlContractHelperTest {

    private final LowcodeWriteSqlContractHelper helper = new LowcodeWriteSqlContractHelper();
    private final LowcodeAnalysisValidator analysisValidator = new LowcodeAnalysisValidator();
    private final LowcodeDataServiceHelper dataServiceHelper = new LowcodeDataServiceHelper();
    private final LowcodeFieldMappingHelper fieldMappingHelper = new LowcodeFieldMappingHelper();
    private final StubSqlHelper sqlHelper = new StubSqlHelper();

    @BeforeEach
    void inject() throws Exception {
        injectField(helper, "analysisValidator", analysisValidator);
        injectField(helper, "dataServiceHelper", dataServiceHelper);
        injectField(helper, "fieldMappingHelper", fieldMappingHelper);
        injectField(helper, "sqlHelper", sqlHelper);
        injectField(dataServiceHelper, "sqlHelper", sqlHelper);
        injectField(dataServiceHelper, "fieldMappingHelper", fieldMappingHelper);
    }

    @Test
    void collectPlannedServices_mergesServicesAndNativeBlocks() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "services": [
                    {"serviceCode":"api_stats_overview","type":"stats","valueKeys":["totalCount","doneCount"]}
                  ],
                  "nativeBlocks": [
                    {"serviceCode":"api_native_progress","dataKeys":["progressRate"]}
                  ]
                }
                """);
        List<PlannedServiceSpec> planned = helper.collectPlannedServices(mapping);
        assertEquals(2, planned.size());
        assertEquals("api_stats_overview", planned.get(0).getServiceCode());
        assertTrue(planned.get(0).getExpectedKeys().contains("totalCount"));
        assertEquals("api_native_progress", planned.get(1).getServiceCode());
        assertTrue(planned.get(1).getExpectedKeys().contains("progressRate"));
    }

    @Test
    void parseAndAssemble_roundTripServiceComments() {
        String block = """
                <sql_block>
                -- service: api_stats_overview
                SELECT COUNT(1) AS totalCount FROM lc_progress WHERE del_flag = '0';
                -- service: api_stats_done
                SELECT COUNT(1) AS doneCount FROM lc_progress WHERE status = '1';
                </sql_block>
                """;
        LinkedHashMap<String, String> map = helper.parseServiceSqlMap(block);
        assertEquals(2, map.size());
        assertTrue(map.get("api_stats_overview").toUpperCase().contains("SELECT"));
        String assembled = helper.assembleSqlBlock(map);
        assertTrue(assembled.contains("-- service: api_stats_overview"));
        assertTrue(assembled.contains("-- service: api_stats_done"));
    }

    @Test
    void validateServiceBatch_detectsMissingUnexpectedAndContract() {
        List<PlannedServiceSpec> planned = helper.collectPlannedServices(JSON.parseObject("""
                {
                  "services": [
                    {"serviceCode":"api_stats_overview","valueKeys":["totalCount","doneCount"]}
                  ]
                }
                """));
        LinkedHashMap<String, String> actual = new LinkedHashMap<>();
        actual.put("api_stats_overview", "SELECT COUNT(1) AS totalCount FROM lc_progress");
        actual.put("api_extra", "SELECT 1 AS x FROM lc_progress");

        ValidationResult result = helper.validateServiceBatch(planned, actual, new SysLcPageSource());
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> "SERVICE_CODE_UNEXPECTED".equals(e.getErrorType())));
        assertTrue(result.getErrors().stream().anyMatch(e -> "RETURN_CONTRACT_MISMATCH".equals(e.getErrorType())));
    }

    @Test
    void validateSingleService_passesWhenKeysCovered() {
        PlannedServiceSpec spec = new PlannedServiceSpec("api_stats_overview");
        spec.addExpectedKey("totalCount");
        ValidationResult result = helper.validateSingleService(spec,
                "SELECT COUNT(1) AS totalCount FROM lc_progress WHERE del_flag = '0'",
                new SysLcPageSource());
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void extractOutputAliases_includesBareColumnsWhenMixedWithAsAlias() {
        // 门户导航树常见写法：维度列无 AS，仅 status 表达式带 AS
        String sql = "SELECT\n"
                + "    t.reportyear,\n"
                + "    t.infotype,\n"
                + "    CASE\n"
                + "        WHEN SUM(CASE WHEN t.audit_status = '2' THEN 1 ELSE 0 END) = COUNT(*) "
                + "THEN 'completed'\n"
                + "        ELSE 'not_started'\n"
                + "    END AS status\n"
                + "FROM lc_jcxxtbjd t\n"
                + "WHERE t.del_flag = '0'\n"
                + "GROUP BY t.reportyear, t.infotype";
        var aliases = helper.extractOutputAliases(sql);
        assertTrue(aliases.contains("reportyear"), "应识别无 AS 的 reportyear，实际=" + aliases);
        assertTrue(aliases.contains("infotype"), "应识别无 AS 的 infotype，实际=" + aliases);
        assertTrue(aliases.contains("status"), "应识别 AS status，实际=" + aliases);
    }

    @Test
    void validateSingleService_passesWhenBareColumnsCoverContract() {
        PlannedServiceSpec spec = new PlannedServiceSpec("api_native_nav_tree");
        spec.addExpectedKey("reportyear");
        spec.addExpectedKey("infotype");
        ValidationResult result = helper.validateSingleService(spec,
                "SELECT t.reportyear, t.infotype, "
                        + "CASE WHEN 1=1 THEN 'completed' ELSE 'not_started' END AS status "
                        + "FROM lc_jcxxtbjd t",
                new SysLcPageSource());
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void validateSingleService_failsOnSqlHelperError() {
        sqlHelper.forceFail = true;
        PlannedServiceSpec spec = new PlannedServiceSpec("api_stats_overview");
        ValidationResult result = helper.validateSingleService(spec,
                "SELECT * FROM invent_table", new SysLcPageSource());
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream().anyMatch(e -> "SQL_VALIDATION_FAILED".equals(e.getErrorType())));
    }

    private static void injectField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class StubSqlHelper extends LowcodeSqlHelper {
        private boolean forceFail;

        @Override
        public String validateSql(String sql, SysLcPageSource source) {
            if (forceFail) {
                return "表 invent_table 未注册";
            }
            return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
        }

        @Override
        public String buildReqParamsJsonFromBlock(String block, String sql) {
            return "[]";
        }
    }
}
