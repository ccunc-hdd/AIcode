package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * extractSqlBlock / cutBeforeFieldMappings / 单 pending 裸 SQL 归属回归。
 */
class LowcodeWriteSqlStepServiceExtractTest {

    @Test
    void cutBeforeFieldMappings_stripsBareFieldMappingsTrailer() {
        String raw = "SELECT t.reportyear, t.infotype FROM lc_jcxxtbjd t\n"
                + "ORDER BY t.reportyear DESC\n"
                + "\n"
                + "field_mappings\n"
                + "[\n"
                + "  {\"serviceCode\": \"api_native_nav_tree\"}\n"
                + "]";
        String cut = LowcodeWriteSqlStepService.cutBeforeFieldMappings(raw);
        assertTrue(cut.contains("FROM lc_jcxxtbjd t"));
        assertFalse(cut.contains("field_mappings"));
        assertFalse(cut.contains("serviceCode"));
    }

    @Test
    void cutBeforeFieldMappings_stripsTaggedFieldMappings() {
        String raw = "SELECT 1 AS a FROM t\n<field_mappings>[{\"a\":1}]</field_mappings>";
        assertEquals("SELECT 1 AS a FROM t", LowcodeWriteSqlStepService.cutBeforeFieldMappings(raw));
    }

    @Test
    void cutBeforeFieldMappings_stripsBareJsonLanguageTagLeftByFenceStrip() {
        // LLM 输出 ```sql ... ``` + ```json [...]，错误剥离会留下裸词 json
        String raw = "SELECT t.reportyear, t.infotype FROM lc_jcxxtbjd t\n"
                + "ORDER BY t.reportyear DESC, t.infotype\n"
                + "json\n"
                + "[\n"
                + "  {\"serviceCode\": \"api_native_nav_tree\"}\n"
                + "]";
        String cut = LowcodeWriteSqlStepService.cutBeforeFieldMappings(raw);
        assertTrue(cut.contains("FROM lc_jcxxtbjd t"));
        assertFalse(cut.contains("json"));
        assertFalse(cut.contains("serviceCode"));
    }

    @Test
    void stripMarkdownFences_removesJsonLanguageTagEntirely() {
        String llm = "```sql\n"
                + "-- service: api_native_nav_tree\n"
                + "SELECT t.reportyear FROM lc_jcxxtbjd t\n"
                + "ORDER BY t.reportyear DESC\n"
                + "```\n"
                + "```json\n"
                + "[{\"serviceCode\":\"api_native_nav_tree\"}]\n"
                + "```";
        String stripped = LowcodeWriteSqlStepService.stripMarkdownFences(llm);
        String cut = LowcodeWriteSqlStepService.cutBeforeFieldMappings(stripped);
        assertTrue(cut.contains("SELECT t.reportyear"));
        assertFalse(cut.toLowerCase().contains("json"));
        assertFalse(cut.contains("serviceCode"));
        assertFalse(cut.contains("["));
    }

    @Test
    void adoptOrphanSql_assignsBareSelectWhenSinglePending() {
        LinkedHashMap<String, String> parsed = new LinkedHashMap<>();
        String sqlBlock = "SELECT t.reportyear, t.infotype, 'ok' AS status\n"
                + "FROM lc_jcxxtbjd t\n"
                + "WHERE t.del_flag = '0';";

        LinkedHashMap<String, String> adopted = LowcodeWriteSqlStepService.adoptOrphanSqlForSinglePending(
                parsed, sqlBlock, List.of("api_native_nav_tree"));

        assertEquals(1, adopted.size());
        assertTrue(adopted.get("api_native_nav_tree").contains("FROM lc_jcxxtbjd t"));
    }

    @Test
    void adoptOrphanSql_skipsWhenServiceHeaderPresentOrMultiplePending() {
        LinkedHashMap<String, String> empty = new LinkedHashMap<>();
        String withHeader = "-- service: api_native_nav_tree\nSELECT 1 AS a FROM t;";
        assertTrue(LowcodeWriteSqlStepService.adoptOrphanSqlForSinglePending(
                empty, withHeader, List.of("api_native_nav_tree")).isEmpty());

        String bare = "SELECT 1 AS a FROM t;";
        assertTrue(LowcodeWriteSqlStepService.adoptOrphanSqlForSinglePending(
                empty, bare, List.of("api_a", "api_b")).isEmpty());
    }
}
