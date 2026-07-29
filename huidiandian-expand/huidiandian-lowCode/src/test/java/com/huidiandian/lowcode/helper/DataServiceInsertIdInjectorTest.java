package com.huidiandian.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * 回归：INSERT VALUES 自动注入 id 时列括号定位错误，导致只改 VALUES、不改列清单。
 */
class DataServiceInsertIdInjectorTest {

    @Test
    void injectIfNeeded_insertsIdIntoBothColumnAndValueLists() {
        // 复现用户报错：sys_lc_data_relation INSERT
        String sql = "INSERT INTO sys_lc_data_relation (main_table, main_id, field_name, relate_table, relate_id, sort_order) "
                + "VALUES ('lc_jcxxtbjd', :main_id, 'xccpjdcgqk_id', 'lc_xccpjdcgqk', :relate_id, 1)";
        Map<String, Object> params = new HashMap<>();
        params.put("main_id", 100L);
        params.put("relate_id", 200L);

        String fixed = DataServiceInsertIdInjector.injectIfNeeded(sql, params);

        assertTrue(fixed.contains("( id,main_table") || fixed.contains("( id, main_table")
                || fixed.matches("(?is).*\\(\\s*id\\s*,\\s*main_table.*"),
                "列清单应注入 id: " + fixed);
        assertTrue(fixed.matches("(?is).*VALUES\\s*\\(\\s*:id\\s*,.*"),
                "VALUES 应注入 :id: " + fixed);
        // 回归：不得把 id 只塞进 VALUES（旧 bug 形态：VALUES ( id, :id, ...)）
        assertFalse(fixed.matches("(?is).*VALUES\\s*\\(\\s*id\\s*,.*"),
                "VALUES 中不应出现裸标识符 id: " + fixed);
        assertNotNull(params.get("id"));
    }

    @Test
    void injectIfNeeded_skipsWhenColonIdAlreadyPresent() {
        String sql = "INSERT INTO t (id, name) VALUES (:id, :name)";
        Map<String, Object> params = new HashMap<>();

        String fixed = DataServiceInsertIdInjector.injectIfNeeded(sql, params);

        assertEquals(sql, fixed);
        assertNotNull(params.get("id"));
    }

    @Test
    void injectIfNeeded_skipsWhenColumnListAlreadyHasId() {
        String sql = "INSERT INTO t (id, name) VALUES (123, :name)";
        Map<String, Object> params = new HashMap<>();

        String fixed = DataServiceInsertIdInjector.injectIfNeeded(sql, params);

        assertEquals(sql, fixed);
        assertFalse(params.containsKey("id"));
    }
}
