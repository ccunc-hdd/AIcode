package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;

/**
 * Schema 指纹：规范化排序稳定性与漏表失败。
 */
class LowcodeSchemaFingerprintHelperTest {

    @Test
    void fingerprint_stableAcrossMapOrderAndCase() {
        Map<String, Set<String>> a = new LinkedHashMap<>();
        a.put("lc_progress", Set.of("status", "id", "name"));
        a.put("lc_task", Set.of("task_id", "title"));

        Map<String, Set<String>> b = new HashMap<>();
        b.put("LC_TASK", Set.of("TITLE", "TASK_ID"));
        b.put("Lc_Progress", Set.of("NAME", "ID", "STATUS"));

        String fpA = LowcodeSchemaFingerprintHelper.fingerprint(a);
        String fpB = LowcodeSchemaFingerprintHelper.fingerprint(b);
        assertFalse(fpA.isEmpty());
        assertEquals(64, fpA.length());
        assertEquals(fpA, fpB);
        assertEquals("lc_progress:id,name,status|lc_task:task_id,title",
                LowcodeSchemaFingerprintHelper.canonicalize(a));
    }

    @Test
    void fingerprint_emptyWhenNoColumns() {
        assertEquals("", LowcodeSchemaFingerprintHelper.fingerprint(Map.of()));
        Map<String, List<String>> emptyCols = new LinkedHashMap<>();
        emptyCols.put("t1", List.of());
        assertEquals("", LowcodeSchemaFingerprintHelper.fingerprint(emptyCols));
        assertTrue(LowcodeSchemaFingerprintHelper.fingerprint(null).isEmpty());
    }

    @Test
    void fingerprint_failsWhenAnyTableColumnsEmpty() {
        Map<String, Set<String>> partial = new LinkedHashMap<>();
        partial.put("lc_progress", Set.of("id", "name"));
        partial.put("lc_missing", Set.of());
        assertEquals("", LowcodeSchemaFingerprintHelper.fingerprint(partial));
    }

    @Test
    void fingerprintFromMapping_failsWhenAnySelectedTableLoadEmpty() throws Exception {
        LowcodeSchemaFingerprintHelper helper = new LowcodeSchemaFingerprintHelper();
        inject(helper, "modelTableRegistry", new LowcodeModelTableRegistry() {
            @Override
            public Set<String> loadTableColumnsByName(String tableName) {
                if ("lc_progress".equals(tableName)) {
                    return Set.of("id", "name");
                }
                // 第二张表加载失败/为空 → 整指纹失败，不得漏表
                return Set.of();
            }
        });
        JSONObject mapping = new JSONObject();
        mapping.put("tableName", "lc_progress");
        mapping.put("subTables", List.of(Map.of("tableName", "lc_orphan")));
        assertEquals("", helper.fingerprintFromMapping(mapping));
    }

    @Test
    void fingerprintFromMapping_okWhenAllTablesLoaded() throws Exception {
        LowcodeSchemaFingerprintHelper helper = new LowcodeSchemaFingerprintHelper();
        inject(helper, "modelTableRegistry", new LowcodeModelTableRegistry() {
            @Override
            public Set<String> loadTableColumnsByName(String tableName) {
                if ("lc_progress".equals(tableName)) {
                    return Set.of("id", "name");
                }
                if ("lc_task".equals(tableName)) {
                    return Set.of("task_id");
                }
                return Set.of();
            }
        });
        JSONObject mapping = new JSONObject();
        mapping.put("tableName", "lc_progress");
        mapping.put("subTables", List.of(Map.of("tableName", "lc_task")));
        String fp = helper.fingerprintFromMapping(mapping);
        assertEquals(64, fp.length());
        assertEquals(LowcodeSchemaFingerprintHelper.fingerprint(Map.of(
                "lc_progress", Set.of("id", "name"),
                "lc_task", Set.of("task_id"))), fp);
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
