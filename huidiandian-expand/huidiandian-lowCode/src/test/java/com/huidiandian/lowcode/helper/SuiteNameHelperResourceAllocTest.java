package com.huidiandian.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

/**
 * 回归：资源分配配置行里的分配表名必须随模型表名一起改写，且配置行指向页面/模型的 ID 不能被改动。
 */
class SuiteNameHelperResourceAllocTest {

    @Test
    void replaceMetadataTableNames_rewritesAllocTableColumns() {
        Map<String, String> mapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        mapping.put("lc_kcxx", "lc_kcxx_demo");

        Map<String, Object> config = new HashMap<>();
        config.put("id", 365693207935324160L);
        config.put("main_model_id", 362427463525076992L);
        config.put("sub_model_id", null);
        config.put("page_id", 111L);
        config.put("my_page_id", 112L);
        config.put("main_alloc_table", "lc_kcxx_alloc");
        config.put("sub_alloc_table", "lc_kczj_alloc");
        List<Map<String, Object>> configs = new ArrayList<>();
        configs.add(config);

        Map<String, Object> meta = new HashMap<>();
        meta.put("sys_lc_resource_alloc_config", configs);
        SuiteNameHelper.replaceMetadataTableNames(meta, mapping);

        assertEquals("lc_kcxx_demo_alloc", config.get("main_alloc_table"));
        assertEquals("lc_kczj_alloc", config.get("sub_alloc_table"));
        assertEquals(365693207935324160L, config.get("id"));
        assertEquals(362427463525076992L, config.get("main_model_id"));
        assertEquals(111L, config.get("page_id"));
        assertEquals(112L, config.get("my_page_id"));
        assertNull(config.get("sub_model_id"));
    }

    @Test
    void replaceMetadataTableNames_keepsAlreadyNamespacedAllocTable() {
        // 模型表已带套件后缀时，映射方向是「去掉后缀的表名 -> 实际表名」，
        // 此时分配表名已含后缀，不能被再追加一次。
        Map<String, String> mapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        mapping.put("lc_kcxx", "lc_kcxx_demo");

        Map<String, Object> config = new HashMap<>();
        config.put("main_alloc_table", "lc_kcxx_demo_alloc");
        List<Map<String, Object>> configs = new ArrayList<>();
        configs.add(config);

        Map<String, Object> meta = new HashMap<>();
        meta.put("sys_lc_resource_alloc_config", configs);
        SuiteNameHelper.replaceMetadataTableNames(meta, mapping);

        assertEquals("lc_kcxx_demo_alloc", config.get("main_alloc_table"));
    }
}
