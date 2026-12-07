package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class LowcodeFieldMappingHelperSelectFieldsTest {

    private final LowcodeFieldMappingHelper helper = new LowcodeFieldMappingHelper();

    @Test
    void extractSelectOutputFields_doesNotPolluteFromInListInsideIf() {
        String sql = "SELECT t.reportyear AS reportyear, t.infotype AS infotype, "
                + "IF(t.audit_status IN (1, 2), '已完成', '未开始') AS status "
                + "FROM lc_jcxxtbjd t";
        Set<String> fields = helper.extractSelectOutputFields(sql);
        assertEquals(Set.of("reportyear", "infotype", "status"), fields);
        assertFalse(fields.contains("audit_statusIN1"));
        assertFalse(fields.contains("2"));
    }

    @Test
    void extractSelectOutputFields_keepsBareColumns() {
        Set<String> fields = helper.extractSelectOutputFields(
                "SELECT t.reportyear, t.infotype, t.status FROM lc_jcxxtbjd t");
        assertTrue(fields.contains("reportyear"));
        assertTrue(fields.contains("infotype"));
        assertTrue(fields.contains("status"));
    }

    @Test
    void splitSelectItems_respectsParentheses() {
        List<String> items = LowcodeFieldMappingHelper.splitSelectItems(
                "a, IF(x IN (1, 2), 'y', 'z') AS status, b");
        assertEquals(3, items.size());
        assertTrue(items.get(1).contains("IN (1, 2)"));
    }
}
