package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcBuildArtifactCleanup;
import com.huidiandian.lowcode.mapper.SysLcBuildArtifactCleanupMapper;

/**
 * SysLcBuildArtifactCleanupServiceImpl：insertPending / markDone 最小单测（无 Spring 事务容器）。
 */
class SysLcBuildArtifactCleanupServiceImplTest {

    private final SysLcBuildArtifactCleanupServiceImpl service = new SysLcBuildArtifactCleanupServiceImpl();
    private final List<SysLcBuildArtifactCleanup> inserted = new ArrayList<>();
    private final AtomicInteger markDoneCalls = new AtomicInteger();

    @BeforeEach
    void setUp() throws Exception {
        inserted.clear();
        markDoneCalls.set(0);
        inject(service, "cleanupMapper", new SysLcBuildArtifactCleanupMapper() {
            @Override
            public int insert(SysLcBuildArtifactCleanup row) {
                inserted.add(row);
                return 1;
            }

            @Override
            public int markDone(Long id, Date updateTime) {
                markDoneCalls.incrementAndGet();
                return 1;
            }

            @Override
            public int bumpRetry(Long id, String lastError, Date updateTime) {
                return 1;
            }

            @Override
            public List<SysLcBuildArtifactCleanup> selectPending(int limit) {
                return List.of();
            }
        });
    }

    @Test
    void insertPending_fillsIdStatusAndTruncatesError() {
        String longErr = "e".repeat(1200);
        int rows = service.insertPending("art-1", "/modules/a/b/1/art-1/remoteEntry.js", longErr);
        assertEquals(1, rows);
        assertEquals(1, inserted.size());
        SysLcBuildArtifactCleanup row = inserted.get(0);
        assertNotNull(row.getId());
        assertEquals("art-1", row.getArtifactId());
        assertEquals(SysLcBuildArtifactCleanup.STATUS_PENDING, row.getStatus());
        assertEquals(0, row.getRetryCount());
        assertEquals(1000, row.getLastError().length());
        assertNotNull(row.getCreateTime());
    }

    @Test
    void insertPending_emptyArtifactId_returnsZero() {
        assertEquals(0, service.insertPending("", "/x", "err"));
        assertTrue(inserted.isEmpty());
    }

    @Test
    void markDone_delegatesToMapper() {
        assertEquals(1, service.markDone(99L));
        assertEquals(1, markDoneCalls.get());
        assertEquals(0, service.markDone(null));
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }
}
