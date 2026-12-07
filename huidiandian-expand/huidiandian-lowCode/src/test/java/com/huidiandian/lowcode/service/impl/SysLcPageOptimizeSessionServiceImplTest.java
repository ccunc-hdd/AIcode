package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcPageOptimizeSession;
import com.huidiandian.lowcode.mapper.SysLcPageOptimizeSessionMapper;

/**
 * 页面优化会话归属：绑定、page/owner 校验。
 */
class SysLcPageOptimizeSessionServiceImplTest {

    private final SysLcPageOptimizeSessionServiceImpl service = new SysLcPageOptimizeSessionServiceImpl();
    private final AtomicReference<SysLcPageOptimizeSession> store = new AtomicReference<>();

    @BeforeEach
    void setUp() throws Exception {
        store.set(null);
        SysLcPageOptimizeSessionMapper mapper = new SysLcPageOptimizeSessionMapper() {
            @Override
            public SysLcPageOptimizeSession selectBySessionId(String sessionId) {
                SysLcPageOptimizeSession s = store.get();
                return s != null && sessionId.equals(s.getSessionId()) ? s : null;
            }

            @Override
            public int insert(SysLcPageOptimizeSession session) {
                store.set(session);
                return 1;
            }

            @Override
            public int updateExpireTime(String sessionId, java.util.Date expireTime) {
                return 0;
            }
        };
        Field f = SysLcPageOptimizeSessionServiceImpl.class.getDeclaredField("sessionMapper");
        f.setAccessible(true);
        f.set(service, mapper);
    }

    @Test
    void bindOrValidate_createsSessionOnFirstCall() {
        SysLcPageOptimizeSession bound = service.bindOrValidate("sess-1", 100L, 7L, "alice");
        assertNotNull(bound.getId());
        assertEquals("sess-1", bound.getSessionId());
        assertEquals(100L, bound.getPageId());
        assertEquals(7L, bound.getOwnerUserId());
    }

    @Test
    void bindOrValidate_rejectsOtherOwner() {
        service.bindOrValidate("sess-1", 100L, 7L, "alice");
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.bindOrValidate("sess-1", 100L, 8L, "bob"));
        assertEquals(403, ex.getCode());
        assertTrue(ex.getMessage().contains("无权"));
    }

    @Test
    void bindOrValidate_rejectsPageMismatch() {
        service.bindOrValidate("sess-1", 100L, 7L, "alice");
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.bindOrValidate("sess-1", 200L, 7L, "alice"));
        assertEquals(403, ex.getCode());
        assertTrue(ex.getMessage().contains("不匹配"));
    }

    @Test
    void requireOwnedSession_allowsDataAdmin() {
        service.bindOrValidate("sess-1", 100L, 7L, "alice");
        SysLcPageOptimizeSession session = service.requireOwnedSession("sess-1", 100L, 99L, true);
        assertEquals(7L, session.getOwnerUserId());
    }

    @Test
    void requireOwnedSession_rejectsMissingSession() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.requireOwnedSession("missing", 100L, 7L, false));
        assertEquals(403, ex.getCode());
    }
}
