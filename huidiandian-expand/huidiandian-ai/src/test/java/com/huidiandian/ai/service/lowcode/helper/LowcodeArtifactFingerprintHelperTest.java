package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONObject;

/**
 * 产物指纹：规范化 JSON 稳定性与版本前缀。
 */
class LowcodeArtifactFingerprintHelperTest {

    private final LowcodeArtifactFingerprintHelper helper = new LowcodeArtifactFingerprintHelper();

    @Test
    void digest_stableAcrossMapOrderAndKeyCase() {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("b", 2);
        a.put("a", List.of("x", "y"));

        Map<String, Object> b = new HashMap<>();
        b.put("A", List.of("x", "y"));
        b.put("B", 2);

        String digestA = helper.digest(a);
        String digestB = helper.digest(b);
        assertTrue(LowcodeArtifactFingerprintHelper.isValidDigest(digestA));
        assertEquals(digestA, digestB);
        assertTrue(digestA.startsWith(LowcodeArtifactFingerprintHelper.VERSION_PREFIX));
    }

    @Test
    void digestText_trimsAndPrefixes() {
        String d1 = helper.digestText("  SELECT 1  ");
        String d2 = helper.digestText("SELECT 1");
        assertEquals(d1, d2);
        assertTrue(LowcodeArtifactFingerprintHelper.isValidDigest(d1));
    }

    @Test
    void digest_changesWhenContentChanges() {
        JSONObject first = new JSONObject();
        first.put("pageType", "classic_list");
        JSONObject second = new JSONObject();
        second.put("pageType", "portal");
        assertNotEquals(helper.digest(first), helper.digest(second));
    }

    @Test
    void isValidDigest_rejectsLegacyWithoutPrefix() {
        assertFalse(LowcodeArtifactFingerprintHelper.isValidDigest(""));
        assertFalse(LowcodeArtifactFingerprintHelper.isValidDigest("deadbeef"));
        assertFalse(LowcodeArtifactFingerprintHelper.isValidDigest("v1:short"));
    }

    @Test
    void digestSqlServiceInput_requiresValidW1Digest() {
        var spec = new LowcodeArtifactFingerprintHelper.PlannedServiceInputSpec(
                "api_stats_1", "stats", List.of("totalCount"));
        assertEquals("", helper.digestSqlServiceInput("", spec));
        String w1 = helper.digest(Map.of("pageType", "classic_list"));
        String input = helper.digestSqlServiceInput(w1, spec);
        assertTrue(LowcodeArtifactFingerprintHelper.isValidDigest(input));
    }
}
