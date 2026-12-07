package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.util.LcQueryOpSupport;

class LcQueryOpSupportTest {

    @Test
    void putCompareOpParams_passesWhitelistedSuffixKeys() {
        Map<String, Object> data = new HashMap<>();
        data.put("status_ne", "0");
        data.put("score_gt", 60);
        data.put("score_gte", 60);
        data.put("score_lt", 100);
        data.put("score_lte", 100);
        data.put("amount_start", 1);
        data.put("amount_end", 9);
        data.put("unknown_ne", "x");

        Map<String, Object> safe = new HashMap<>();
        LcQueryOpSupport.putCompareOpParams("status", data, safe);
        LcQueryOpSupport.putCompareOpParams("score", data, safe);
        LcQueryOpSupport.putCompareOpParams("amount", data, safe);

        assertEquals("0", safe.get("status_ne"));
        assertEquals(60, safe.get("score_gt"));
        assertEquals(60, safe.get("score_gte"));
        assertEquals(100, safe.get("score_lt"));
        assertEquals(100, safe.get("score_lte"));
        assertEquals(1, safe.get("amount_start"));
        assertEquals(9, safe.get("amount_end"));
        assertFalse(safe.containsKey("unknown_ne"));
    }

    @Test
    void putCompareOpParams_skipsEmptyString() {
        Map<String, Object> data = new HashMap<>();
        data.put("status_ne", "");
        Map<String, Object> safe = new HashMap<>();
        LcQueryOpSupport.putCompareOpParams("status", data, safe);
        assertTrue(safe.isEmpty());
    }

    @Test
    void putCompareOpParams_keepsCollectionForNotIn() {
        Map<String, Object> data = new HashMap<>();
        data.put("status_ne", List.of("0", "3"));
        Map<String, Object> safe = new HashMap<>();
        LcQueryOpSupport.putCompareOpParams("status", data, safe);
        assertEquals(List.of("0", "3"), safe.get("status_ne"));
    }

    @Test
    void resolveBaseColumn_parsesLongerSuffixFirst() {
        assertEquals("score", LcQueryOpSupport.resolveBaseColumn("score_gte"));
        assertEquals("score", LcQueryOpSupport.resolveBaseColumn("score_gt"));
        assertEquals("status", LcQueryOpSupport.resolveBaseColumn("status_ne"));
        assertEquals("create_time", LcQueryOpSupport.resolveBaseColumn("create_time_start"));
        assertNull(LcQueryOpSupport.resolveBaseColumn("status"));
        assertNull(LcQueryOpSupport.resolveBaseColumn("_ne"));
    }
}
