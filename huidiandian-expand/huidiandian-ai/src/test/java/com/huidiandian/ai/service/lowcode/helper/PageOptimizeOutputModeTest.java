package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PageOptimizeOutputModeTest {

    @Test
    void fromConfig_defaultsToAuto() {
        assertEquals(PageOptimizeOutputMode.AUTO, PageOptimizeOutputMode.fromConfig(null));
        assertEquals(PageOptimizeOutputMode.AUTO, PageOptimizeOutputMode.fromConfig(""));
        assertEquals(PageOptimizeOutputMode.AUTO, PageOptimizeOutputMode.fromConfig("auto"));
    }

    @Test
    void fromConfig_parsesPatchAndFull() {
        assertEquals(PageOptimizeOutputMode.PATCH, PageOptimizeOutputMode.fromConfig("patch"));
        assertEquals(PageOptimizeOutputMode.FULL, PageOptimizeOutputMode.fromConfig("full"));
        assertEquals(PageOptimizeOutputMode.FULL, PageOptimizeOutputMode.fromConfig("full_page"));
    }

    @Test
    void allowsFullPage_onlyForFullAndAuto() {
        assertFalse(PageOptimizeOutputMode.PATCH.allowsFullPage());
        assertTrue(PageOptimizeOutputMode.FULL.allowsFullPage());
        assertTrue(PageOptimizeOutputMode.AUTO.allowsFullPage());
    }
}
