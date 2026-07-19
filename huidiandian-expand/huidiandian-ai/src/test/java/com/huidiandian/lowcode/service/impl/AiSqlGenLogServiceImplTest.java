package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.mapper.AiSqlGenLogMapper;

/**
 * AiSqlGenLogServiceImpl：强制 pending、审核采纳门禁与 Golden 查询参数。
 */
class AiSqlGenLogServiceImplTest {

    private final AiSqlGenLogServiceImpl service = new AiSqlGenLogServiceImpl();
    private final List<AiSqlGenLog> inserted = new ArrayList<>();
    private final AtomicReference<Object[]> lastSelectArgs = new AtomicReference<>();
    private final AtomicReference<AiSqlGenLog> lastReviewQuery = new AtomicReference<>();
    private final AtomicReference<Object[]> lastReviewArgs = new AtomicReference<>();
    private final Map<Long, AiSqlGenLog> byId = new HashMap<>();
    private List<AiSqlGenLog> selectResult = List.of();

    @BeforeEach
    void setUp() throws Exception {
        inserted.clear();
        byId.clear();
        lastSelectArgs.set(null);
        lastReviewQuery.set(null);
        lastReviewArgs.set(null);
        selectResult = List.of();
        inject(service, "aiSqlGenLogMapper", new AiSqlGenLogMapper() {
            @Override
            public int insert(AiSqlGenLog log) {
                inserted.add(log);
                return 1;
            }

            @Override
            public AiSqlGenLog selectById(Long id) {
                return byId.get(id);
            }

            @Override
            public List<AiSqlGenLog> selectReviewList(AiSqlGenLog query) {
                lastReviewQuery.set(query);
                return selectResult;
            }

            @Override
            public List<AiSqlGenLog> selectAcceptedGoldenCandidates(String tableName, String dbDialect,
                    String schemaFingerprint, int limit) {
                lastSelectArgs.set(new Object[] {tableName, dbDialect, schemaFingerprint, limit});
                return selectResult;
            }

            @Override
            public int updateReviewStatus(Long id, String reviewStatus, String reviewBy, Date reviewTime) {
                lastReviewArgs.set(new Object[] {id, reviewStatus, reviewBy, reviewTime});
                return 1;
            }
        });
    }

    @Test
    void insert_fillsIdCreateTimeAndPendingReview() {
        AiSqlGenLog log = new AiSqlGenLog();
        log.setServiceCode("api_stats_x");
        log.setFinalPass(1);
        log.setErrorType("none");
        int rows = service.insert(log);
        assertEquals(1, rows);
        assertEquals(1, inserted.size());
        assertNotNull(inserted.get(0).getId());
        assertTrue(inserted.get(0).getId() > 0);
        assertNotNull(inserted.get(0).getCreateTime());
        assertEquals(1, inserted.get(0).getFinalPass());
        assertEquals(AiSqlGenLog.REVIEW_PENDING, inserted.get(0).getReviewStatus());
    }

    @Test
    void insert_forcesPendingEvenIfCallerPassesAccepted() {
        AiSqlGenLog log = new AiSqlGenLog();
        log.setServiceCode("api_stats_x");
        log.setFinalPass(1);
        log.setReviewStatus(AiSqlGenLog.REVIEW_ACCEPTED);
        service.insert(log);
        assertEquals(AiSqlGenLog.REVIEW_PENDING, inserted.get(0).getReviewStatus());
    }

    @Test
    void insert_nullReturnsZero() {
        assertEquals(0, service.insert(null));
        assertTrue(inserted.isEmpty());
    }

    @Test
    void selectAcceptedGoldenCandidates_requiresExactKeys() {
        assertTrue(service.selectAcceptedGoldenCandidates(null, "mysql", "fp", 20).isEmpty());
        assertTrue(service.selectAcceptedGoldenCandidates("t", null, "fp", 20).isEmpty());
        assertTrue(service.selectAcceptedGoldenCandidates("t", "mysql", "", 20).isEmpty());
        assertTrue(service.selectAcceptedGoldenCandidates("t", "mysql", "fp", 0).isEmpty());
        assertNullSafe(lastSelectArgs.get());

        AiSqlGenLog accepted = new AiSqlGenLog();
        accepted.setReviewStatus(AiSqlGenLog.REVIEW_ACCEPTED);
        accepted.setSqlText("SELECT 1");
        selectResult = List.of(accepted);
        List<AiSqlGenLog> rows = service.selectAcceptedGoldenCandidates("lc_progress", "mysql", "fp-1", 20);
        assertEquals(1, rows.size());
        Object[] args = lastSelectArgs.get();
        assertEquals("lc_progress", args[0]);
        assertEquals("mysql", args[1]);
        assertEquals("fp-1", args[2]);
        assertEquals(20, args[3]);
    }

    @Test
    void selectReviewList_passesFiltersAndNormalizesNullResult() {
        AiSqlGenLog query = new AiSqlGenLog();
        query.setReviewStatus(AiSqlGenLog.REVIEW_PENDING);
        selectResult = null;
        assertTrue(service.selectReviewList(query).isEmpty());
        assertEquals(query, lastReviewQuery.get());

        AiSqlGenLog pending = eligible(8L);
        selectResult = List.of(pending);
        assertEquals(List.of(pending), service.selectReviewList(query));
    }

    @Test
    void updateReviewStatus_acceptRequiresFinalPassRetryFingerprint() {
        assertEquals(0, service.updateReviewStatus(1L, "weird", "u1"));
        assertNullSafe(lastReviewArgs.get());

        AiSqlGenLog ok = eligible(9L);
        byId.put(9L, ok);
        assertEquals(1, service.updateReviewStatus(9L, AiSqlGenLog.REVIEW_ACCEPTED, "reviewer"));
        Object[] args = lastReviewArgs.get();
        assertEquals(9L, args[0]);
        assertEquals(AiSqlGenLog.REVIEW_ACCEPTED, args[1]);
        assertEquals("reviewer", args[2]);
        assertNotNull(args[3]);

        AiSqlGenLog failPass = eligible(10L);
        failPass.setFinalPass(0);
        byId.put(10L, failPass);
        assertThrows(ServiceException.class,
                () -> service.updateReviewStatus(10L, AiSqlGenLog.REVIEW_ACCEPTED, "r"));

        AiSqlGenLog retryHigh = eligible(11L);
        retryHigh.setRetryCount(2);
        byId.put(11L, retryHigh);
        assertThrows(ServiceException.class,
                () -> service.updateReviewStatus(11L, AiSqlGenLog.REVIEW_ACCEPTED, "r"));

        AiSqlGenLog noFp = eligible(12L);
        noFp.setSchemaFingerprint("");
        byId.put(12L, noFp);
        assertThrows(ServiceException.class,
                () -> service.updateReviewStatus(12L, AiSqlGenLog.REVIEW_ACCEPTED, "r"));

        assertThrows(ServiceException.class,
                () -> service.updateReviewStatus(999L, AiSqlGenLog.REVIEW_ACCEPTED, "r"));
    }

    @Test
    void updateReviewStatus_rejectDoesNotRequireGoldenGate() {
        AiSqlGenLog fail = eligible(20L);
        fail.setFinalPass(0);
        byId.put(20L, fail);
        assertEquals(1, service.updateReviewStatus(20L, AiSqlGenLog.REVIEW_REJECTED, "r"));
        assertEquals(AiSqlGenLog.REVIEW_REJECTED, lastReviewArgs.get()[1]);
    }

    private static AiSqlGenLog eligible(Long id) {
        AiSqlGenLog log = new AiSqlGenLog();
        log.setId(id);
        log.setFinalPass(1);
        log.setRetryCount(0);
        log.setSchemaFingerprint("fp-ok");
        log.setReviewStatus(AiSqlGenLog.REVIEW_PENDING);
        return log;
    }

    private static void assertNullSafe(Object value) {
        org.junit.jupiter.api.Assertions.assertNull(value);
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
