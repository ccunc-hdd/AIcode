package com.huidiandian.ai.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RoleSmartAuthServiceTest {

    private final RoleSmartAuthService service = new RoleSmartAuthService();

    @Test
    void parseMenuIdsFromObject() {
        Long[] ids = service.parseMenuIds("{\"menuIds\":[11,22,33]}");
        assertArrayEquals(new Long[] { 11L, 22L, 33L }, ids);
    }

    @Test
    void parseMenuIdsFromArrayAndFence() {
        Long[] ids = service.parseMenuIds("```json\n[100,200]\n```");
        assertArrayEquals(new Long[] { 100L, 200L }, ids);
    }

    @Test
    void parseMenuIdsEmptyWhenInvalid() {
        Long[] ids = service.parseMenuIds("sorry no json here");
        assertEquals(0, ids.length);
    }
}
