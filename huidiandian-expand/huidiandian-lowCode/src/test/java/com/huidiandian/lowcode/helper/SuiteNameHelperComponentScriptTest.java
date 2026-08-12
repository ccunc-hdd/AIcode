package com.huidiandian.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

/**
 * 回归：套件安装表名加后缀后，Groovy backend_script 未替换，执行 SQL 仍指向原表名。
 */
class SuiteNameHelperComponentScriptTest {

    @Test
    void replaceMetadataTableNames_rewritesComponentBackendScript() {
        Map<String, String> mapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        mapping.put("lc_qyyhzc", "lc_qyyhzc_ptglygzt");

        Map<String, Object> component = new HashMap<>();
        component.put("component_code", "ptglygzt_1912_0");
        component.put("backend_script",
                "SELECT COUNT(*) FROM lc_qyyhzc WHERE del_flag = '0' AND shzt = '待审核'");
        component.put("ddl_script", "CREATE TABLE IF NOT EXISTS lc_qyyhzc (id BIGINT)");
        List<Map<String, Object>> components = new ArrayList<>();
        components.add(component);

        Map<String, Object> meta = new HashMap<>();
        meta.put("components", components);

        SuiteNameHelper.replaceMetadataTableNames(meta, mapping);

        String script = (String) component.get("backend_script");
        assertTrue(script.contains("lc_qyyhzc_ptglygzt"), script);
        assertFalse(script.matches("(?s).*\\blc_qyyhzc\\b.*"), script);
        assertEquals("CREATE TABLE IF NOT EXISTS lc_qyyhzc_ptglygzt (id BIGINT)",
                component.get("ddl_script"));
    }

    @Test
    void replaceComponentTableNames_handlesCamelCaseKeys() {
        Map<String, String> mapping = new HashMap<>();
        mapping.put("lc_qyyhzc", "lc_qyyhzc_ptglygzt");

        Map<String, Object> component = new HashMap<>();
        component.put("backendScript", "FROM lc_qyyhzc JOIN lc_other");
        List<Map<String, Object>> components = new ArrayList<>();
        components.add(component);

        SuiteNameHelper.replaceComponentTableNames(components, mapping);

        assertEquals("FROM lc_qyyhzc_ptglygzt JOIN lc_other", component.get("backendScript"));
    }
}
