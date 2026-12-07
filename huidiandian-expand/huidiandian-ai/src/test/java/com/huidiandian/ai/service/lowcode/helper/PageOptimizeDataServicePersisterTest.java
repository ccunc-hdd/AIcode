package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.lowcode.domain.SysLcDataService;

class PageOptimizeDataServicePersisterTest {

    @Test
    void parseFromAiOutput_readsJsonFenceArray() {
        String ai = ""
                + "<<<<<<< SEARCH\n"
                + "a\n"
                + "=======\n"
                + "b\n"
                + ">>>>>>> REPLACE\n"
                + "```json\n"
                + "[{\"name\":\"统计\",\"code\":\"api_demo_stats_001\",\"customSql\":\"SELECT 1 AS cnt\"}]\n"
                + "```\n";

        List<SysLcDataService> list = PageOptimizeDataServicePersister.parseFromAiOutput(ai, null);

        assertEquals(1, list.size());
        assertEquals("api_demo_stats_001", list.get(0).getCode());
        assertEquals("SELECT 1 AS cnt", list.get(0).getCustomSql());
    }

    @Test
    void parseFromAiOutput_readsSingleObjectFence() {
        String ai = "```json\n{\"code\":\"api_x_list_001\",\"customSql\":\"SELECT id FROM t\"}\n```";

        List<SysLcDataService> list = PageOptimizeDataServicePersister.parseFromAiOutput(ai, null);

        assertEquals(1, list.size());
        assertEquals("api_x_list_001", list.get(0).getCode());
    }

    @Test
    void mergeForUpdate_onlyOverridesNonEmptyFields_andPreservesConfigWhenSqlUnchanged() {
        SysLcDataService exist = new SysLcDataService();
        exist.setId(100L);
        exist.setCode("api_demo_stats_001");
        exist.setName("旧名称");
        exist.setCustomSql("SELECT 1 AS cnt");
        exist.setReqParamsJson("[{\"name\":\"id\"}]");
        exist.setResParamsJson("[{\"name\":\"cnt\"}]");
        exist.setRequirementDesc("旧描述");
        exist.setConfigJson("{\"aiConfig\":{\"aiSql\":\"SELECT 1 AS cnt\",\"pageSize\":20},\"other\":1}");

        SysLcDataService incoming = new SysLcDataService();
        incoming.setCode("api_demo_stats_001");
        incoming.setCustomSql("SELECT 2 AS cnt");
        incoming.setName("");
        incoming.setReqParamsJson(null);
        incoming.setRequirementDesc("新描述");

        SysLcDataService merged = PageOptimizeDataServicePersister.mergeForUpdate(exist, incoming, "tester");

        assertEquals(100L, merged.getId());
        assertEquals("api_demo_stats_001", merged.getCode());
        assertNull(merged.getName());
        assertEquals("SELECT 2 AS cnt", merged.getCustomSql());
        assertNull(merged.getReqParamsJson());
        assertEquals("新描述", merged.getRequirementDesc());
        assertEquals("tester", merged.getUpdateBy());

        JSONObject config = JSON.parseObject(merged.getConfigJson());
        assertEquals(1, config.getIntValue("other"));
        assertEquals("SELECT 2 AS cnt", config.getJSONObject("aiConfig").getString("aiSql"));
        assertEquals(20, config.getJSONObject("aiConfig").getIntValue("pageSize"));
    }

    @Test
    void mergeForUpdate_doesNotTouchConfigWhenSqlEmpty() {
        SysLcDataService exist = new SysLcDataService();
        exist.setId(1L);
        exist.setCode("api_a");
        exist.setConfigJson("{\"keep\":true}");

        SysLcDataService incoming = new SysLcDataService();
        incoming.setCode("api_a");
        incoming.setName("新名称");

        SysLcDataService merged = PageOptimizeDataServicePersister.mergeForUpdate(exist, incoming, "u");

        assertEquals("新名称", merged.getName());
        assertNull(merged.getCustomSql());
        assertNull(merged.getConfigJson());
    }

    @Test
    void buildDefaultConfigJson_containsAiConfig() {
        String json = PageOptimizeDataServicePersister.buildDefaultConfigJson("SELECT 1");
        JSONObject obj = JSON.parseObject(json);
        assertNotNull(obj.getJSONObject("aiConfig"));
        assertEquals("SELECT 1", obj.getJSONObject("aiConfig").getString("aiSql"));
        assertEquals("select", obj.getJSONObject("aiConfig").getString("functionType"));
    }

    @Test
    void buildDefaultConfigJson_detectsInsertFunctionType() {
        String sql = "INSERT INTO lc_demo (id, title) SELECT :id, 'x' FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM lc_demo WHERE title='x')";
        String json = PageOptimizeDataServicePersister.buildDefaultConfigJson(sql);
        JSONObject obj = JSON.parseObject(json);
        assertEquals("insert", obj.getJSONObject("aiConfig").getString("functionType"));
        assertEquals(sql, obj.getJSONObject("aiConfig").getString("aiSql"));
    }

    @Test
    void syncAiSqlInConfig_updatesFunctionTypeForInsert() {
        String existing = "{\"aiConfig\":{\"aiSql\":\"SELECT 1\",\"functionType\":\"select\",\"pageSize\":10}}";
        String insertSql = "INSERT INTO t (id) SELECT :id FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM t WHERE id=1)";
        String synced = PageOptimizeDataServicePersister.syncAiSqlInConfig(existing, insertSql);
        JSONObject ai = JSON.parseObject(synced).getJSONObject("aiConfig");
        assertEquals(insertSql, ai.getString("aiSql"));
        assertEquals("insert", ai.getString("functionType"));
    }

    @Test
    void validateResponseContract_skipsInsertSql() {
        SysLcDataService exist = new SysLcDataService();
        exist.setResParamsJson("[{\"name\":\"reportyear\"},{\"name\":\"infotype\"}]");
        String insertSql = "INSERT INTO lc_jcxxtbjd (id, reportyear, infotype) "
                + "SELECT :id, YEAR(CURDATE()), :infotype FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM lc_jcxxtbjd t "
                + "WHERE t.reportyear=YEAR(CURDATE()) AND t.infotype=:infotype)";
        assertNull(PageOptimizeDataServicePersister.validateResponseContract(
                "api_seed_year", insertSql, new SysLcDataService(), exist));
    }

    @Test
    void syncAiSqlInConfig_createsDefaultWhenEmpty() {
        String synced = PageOptimizeDataServicePersister.syncAiSqlInConfig(null, "SELECT 9");
        assertTrue(synced.contains("SELECT 9"));
        assertTrue(synced.contains("aiConfig"));
    }

    @Test
    void enrichForInsert_setsDefaults() {
        SysLcDataService incoming = new SysLcDataService();
        incoming.setCode("api_new_001");
        incoming.setCustomSql("SELECT 1 AS a");

        SysLcDataService created = PageOptimizeDataServicePersister.enrichForInsert(incoming, 88L, "admin");

        assertNotNull(created.getId());
        assertEquals(88L, created.getPageId());
        assertEquals("2", created.getType());
        assertEquals("0", created.getStatus());
        assertEquals("0", created.getDelFlag());
        assertEquals("api_new_001", created.getName());
        assertEquals("admin", created.getCreateBy());
        assertFalse(created.getConfigJson().isEmpty());
    }

    @Test
    void actionConstants_areAddAndModify() {
        assertEquals("add", PageOptimizeDataServicePersister.ACTION_ADD);
        assertEquals("modify", PageOptimizeDataServicePersister.ACTION_MODIFY);
    }

    @Test
    void extractGetLcDataCodes_readsLiterals() {
        String vue = "await getLcData('api_jcxxtbjd_insert_001', { infotype: id })\n"
                + "await getLcData(\"api_other_list_002\", {})\n";
        Set<String> codes = PageOptimizeDataServicePersister.extractGetLcDataCodes(vue);
        assertEquals(2, codes.size());
        assertTrue(codes.contains("api_jcxxtbjd_insert_001"));
        assertTrue(codes.contains("api_other_list_002"));
    }

    @Test
    void validateResponseContract_rejectsMissingAlias() {
        SysLcDataService exist = new SysLcDataService();
        exist.setResParamsJson("[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},{\"name\":\"status\"}]");
        String err = PageOptimizeDataServicePersister.validateResponseContract(
                "api_native_nav_tree",
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype FROM t",
                new SysLcDataService(),
                exist);
        assertNotNull(err);
        assertTrue(err.contains("status"));
    }

    @Test
    void validateResponseContract_skipsWhenExistNull_evenIfResParamsHasBareColumn() {
        // 复现一键编写：新建 api_chart_xc_status，resParams 含裸列 xczt，SQL 仅 AS count/status
        SysLcDataService incoming = new SysLcDataService();
        incoming.setResParamsJson("[{\"name\":\"xczt\"},{\"name\":\"count\"},{\"name\":\"status\"}]");
        String sql = "SELECT t.xczt AS status, COUNT(*) AS count FROM lc_xtsb t GROUP BY t.xczt";
        assertNull(PageOptimizeDataServicePersister.validateResponseContract(
                "api_chart_xc_status", sql, incoming, null));
    }

    @Test
    void validateResponseContract_acceptsBareColumnWhenExistHasSameContract() {
        SysLcDataService exist = new SysLcDataService();
        exist.setResParamsJson("[{\"name\":\"xczt\"},{\"name\":\"count\"}]");
        exist.setCustomSql("SELECT t.xczt, COUNT(*) AS count FROM lc_xtsb t GROUP BY t.xczt");
        String sql = "SELECT t.xczt, COUNT(1) AS count FROM lc_xtsb t WHERE t.del_flag='0' GROUP BY t.xczt";
        assertNull(PageOptimizeDataServicePersister.validateResponseContract(
                "api_chart_xc_status", sql, new SysLcDataService(), exist));
    }

    @Test
    void extractSelectOutputNames_includesBareColumns() {
        Set<String> names = PageOptimizeDataServicePersister.extractSelectOutputNames(
                "SELECT t.xczt, COUNT(*) AS count FROM lc_xtsb t GROUP BY t.xczt");
        assertTrue(names.contains("xczt"));
        assertTrue(names.contains("count"));
    }

    @Test
    void validateResponseContract_acceptsCaseAsStatus() {
        SysLcDataService exist = new SysLcDataService();
        exist.setResParamsJson("[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},{\"name\":\"status\"}]");
        String sql = "SELECT t.reportyear AS reportyear, t.infotype AS infotype, "
                + "CASE WHEN t.audit_status='2' THEN '已完成' ELSE '未开始' END AS status FROM t";
        assertNull(PageOptimizeDataServicePersister.validateResponseContract(
                "api_native_nav_tree", sql, new SysLcDataService(), exist));
    }

    @Test
    void validateResponseContract_ignoresPollutedResParamsFromInListSplit() {
        SysLcDataService exist = new SysLcDataService();
        // 历史污染：IF(... IN (1,2) ...) 被按逗号误拆进 resParamsJson
        exist.setResParamsJson("[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},"
                + "{\"name\":\"status\"},{\"name\":\"audit_statusIN1\"},{\"name\":\"2\"}]");
        exist.setCustomSql("SELECT t.reportyear AS reportyear, t.infotype AS infotype, "
                + "IF(t.audit_status IN (1, 2), '已完成', '未开始') AS status FROM lc_jcxxtbjd t");
        String sql = "SELECT t.reportyear AS reportyear, t.infotype AS infotype, "
                + "CASE WHEN t.audit_status IN (1, 2) THEN '已完成' ELSE '未开始' END AS status "
                + "FROM lc_jcxxtbjd t";
        assertNull(PageOptimizeDataServicePersister.validateResponseContract(
                "api_native_nav_tree", sql, new SysLcDataService(), exist));
    }

    @Test
    void extractSelectAliases_readsAsAliases() {
        Set<String> aliases = PageOptimizeDataServicePersister.extractSelectAliases(
                "SELECT a AS reportyear, CASE WHEN 1=1 THEN 2 END AS status FROM t");
        assertTrue(aliases.contains("reportyear"));
        assertTrue(aliases.contains("status"));
    }

    @Test
    void buildMissingCodesBackfillPrompt_listsExactCodesAndJsonOnly() {
        String prompt = PageOptimizeDataServicePersister.buildMissingCodesBackfillPrompt(
                List.of("api_lc_jcxxtbjd_findInfotypeId", "api_lc_jcxxtbjd_ensureDefault"),
                "按报送类别初始化");
        assertTrue(prompt.contains("api_lc_jcxxtbjd_findInfotypeId"));
        assertTrue(prompt.contains("api_lc_jcxxtbjd_ensureDefault"));
        assertTrue(prompt.contains("```json```") || prompt.contains("json"));
        assertTrue(prompt.contains("禁止 SEARCH/REPLACE"));
        assertTrue(prompt.contains("按报送类别初始化"));
        assertTrue(prompt.contains("允许多条服务搭配"));
        assertTrue(prompt.contains("sys_category_tree"));
        assertTrue(prompt.contains("禁止 SELECT id FROM 业务表")
                || prompt.contains("冒充查分类树"));
        assertTrue(prompt.contains("两个服务") || prompt.contains("SELECT+INSERT"));
        assertTrue(prompt.contains("禁止默认写 year") || prompt.contains("reportyear"));
        assertTrue(prompt.contains("WITH RECURSIVE") || prompt.contains("CTE"));
    }

    @Test
    void buildMissingCodesBackfillPrompt_includesPriorValidationErrors() {
        Map<String, String> errors = Map.of(
                "api_lc_jcxxtbjd_findInfotypeId", "Unknown column 't.del_flag' in 'where clause'");
        String prompt = PageOptimizeDataServicePersister.buildMissingCodesBackfillPrompt(
                List.of("api_lc_jcxxtbjd_findInfotypeId"),
                "补齐",
                errors);
        assertTrue(prompt.contains("上次草稿校验失败"));
        assertTrue(prompt.contains("Unknown column 't.del_flag'"));
        assertTrue(prompt.contains("白名单无 del_flag"));
    }
}
