package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * Accept 联合事务：Vue 保存 + 当前批次草稿合并；缺 batchId 拒绝。
 */
class PageOptimizeAcceptServiceTest {

    private final PageOptimizeAcceptService acceptService = new PageOptimizeAcceptService();

    private final AtomicInteger selectHits = new AtomicInteger();
    private final AtomicInteger saveHits = new AtomicInteger();
    private final AtomicInteger acceptHits = new AtomicInteger();
    private final AtomicInteger acceptFailAfter = new AtomicInteger(-1);
    private final AtomicReference<String> lastBatchId = new AtomicReference<>();

    private SysLcPageSource page;
    private String lastSavedVue;

    @BeforeEach
    void setUp() throws Exception {
        selectHits.set(0);
        saveHits.set(0);
        acceptHits.set(0);
        acceptFailAfter.set(-1);
        lastBatchId.set(null);
        lastSavedVue = null;

        page = new SysLcPageSource();
        page.setId(100L);
        page.setPageCode("demo_page");
        page.setVueSource("old-vue");

        inject("sysLcDynamicPageService", pageServiceProxy());
        inject("dataServicePersister", persisterStub());
    }

    @Test
    void acceptVueAndDrafts_callsSaveThenAcceptDraftsWithBatch() {
        int committed = acceptService.acceptVueAndDrafts(
                "sess-1", 100L, "batch-1", "<template>new</template>", "admin");

        assertEquals(3, committed);
        assertEquals(1, selectHits.get());
        assertEquals(1, saveHits.get());
        assertEquals(1, acceptHits.get());
        assertEquals("batch-1", lastBatchId.get());
        assertEquals("<template>new</template>", lastSavedVue);
        assertEquals("admin", page.getUpdateBy());
    }

    @Test
    void acceptVueAndDrafts_rejectsMissingBatchId() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> acceptService.acceptVueAndDrafts(
                        "sess-1", 100L, null, "<template>new</template>", "admin"));

        assertTrue(ex.getMessage().contains("batchId"));
        assertEquals(0, selectHits.get());
        assertEquals(0, saveHits.get());
        assertEquals(0, acceptHits.get());
    }

    @Test
    void acceptVueAndDrafts_propagatesDraftMergeFailure() {
        acceptFailAfter.set(0);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> acceptService.acceptVueAndDrafts(
                        "sess-1", 100L, "batch-1", "<template>x</template>", "admin"));

        assertTrue(ex.getMessage().contains("草稿合并失败"));
        assertEquals(1, saveHits.get());
        assertEquals(1, acceptHits.get());
    }

    @Test
    void acceptVueAndDrafts_propagatesSaveSourceFailure() throws Exception {
        inject("sysLcDynamicPageService", (SysLcDynamicPageService) Proxy.newProxyInstance(
                SysLcDynamicPageService.class.getClassLoader(),
                new Class<?>[] {SysLcDynamicPageService.class},
                (proxy, method, args) -> {
                    if ("selectSourceById".equals(method.getName())) {
                        selectHits.incrementAndGet();
                        return page;
                    }
                    if ("saveSource".equals(method.getName())) {
                        saveHits.incrementAndGet();
                        throw new ServiceException("页面保存失败");
                    }
                    return defaultReturn(method.getReturnType());
                }));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> acceptService.acceptVueAndDrafts(
                        "sess-1", 100L, "batch-1", "<template>x</template>", "admin"));

        assertTrue(ex.getMessage().contains("页面保存失败"));
        assertEquals(1, saveHits.get());
        assertEquals(0, acceptHits.get());
    }

    @Test
    void acceptVueAndDrafts_rejectsZeroAffectedRowsWithoutAcceptingDrafts() throws Exception {
        inject("sysLcDynamicPageService", (SysLcDynamicPageService) Proxy.newProxyInstance(
                SysLcDynamicPageService.class.getClassLoader(),
                new Class<?>[] {SysLcDynamicPageService.class},
                (proxy, method, args) -> {
                    if ("selectSourceById".equals(method.getName())) {
                        selectHits.incrementAndGet();
                        return page;
                    }
                    if ("saveSource".equals(method.getName())) {
                        saveHits.incrementAndGet();
                        return 0;
                    }
                    return defaultReturn(method.getReturnType());
                }));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> acceptService.acceptVueAndDrafts(
                        "sess-1", 100L, "batch-1", "<template>x</template>", "admin"));

        assertTrue(ex.getMessage().contains("未更新任何数据"));
        assertEquals(1, saveHits.get());
        assertEquals(0, acceptHits.get());
    }

    @Test
    void acceptVueAndDrafts_rejectsEmptyVueSource() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> acceptService.acceptVueAndDrafts("sess-1", 100L, "batch-1", "", "admin"));

        assertTrue(ex.getMessage().contains("vueSource"));
        assertEquals(0, selectHits.get());
        assertEquals(0, saveHits.get());
        assertEquals(0, acceptHits.get());
    }

    @Test
    void acceptVueAndDrafts_rejectsMissingPage() throws Exception {
        page = null;
        inject("sysLcDynamicPageService", pageServiceProxy());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> acceptService.acceptVueAndDrafts(
                        "sess-1", 999L, "batch-1", "<template>x</template>", "admin"));

        assertTrue(ex.getMessage().contains("未找到页面"));
        assertEquals(0, saveHits.get());
        assertEquals(0, acceptHits.get());
    }

    @Test
    void acceptVueAndDrafts_hasTransactionalAnnotation() throws Exception {
        Method method = PageOptimizeAcceptService.class.getMethod(
                "acceptVueAndDrafts", String.class, Long.class, String.class, String.class, String.class,
                Long.class);
        Transactional tx = method.getAnnotation(Transactional.class);
        assertNotNull(tx);
        assertEquals(Exception.class, tx.rollbackFor()[0]);
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field field = PageOptimizeAcceptService.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(acceptService, value);
    }

    private SysLcDynamicPageService pageServiceProxy() {
        return (SysLcDynamicPageService) Proxy.newProxyInstance(
                SysLcDynamicPageService.class.getClassLoader(),
                new Class<?>[] {SysLcDynamicPageService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("selectSourceById".equals(name)) {
                        selectHits.incrementAndGet();
                        return page;
                    }
                    if ("saveSource".equals(name)) {
                        saveHits.incrementAndGet();
                        SysLcPageSource source = (SysLcPageSource) args[0];
                        lastSavedVue = source.getVueSource();
                        return 1;
                    }
                    return defaultReturn(method.getReturnType());
                });
    }

    private PageOptimizeDataServicePersister persisterStub() {
        return new PageOptimizeDataServicePersister() {
            @Override
            public int acceptDrafts(String sessionId, Long pageId, String batchId, String username) {
                return acceptDrafts(sessionId, pageId, batchId, username, null);
            }

            @Override
            public int acceptDrafts(String sessionId, Long pageId, String batchId, String username,
                    Long ownerUserId) {
                acceptHits.incrementAndGet();
                lastBatchId.set(batchId);
                if (acceptFailAfter.get() >= 0 && acceptHits.get() > acceptFailAfter.get()) {
                    throw new ServiceException("草稿合并失败");
                }
                return 3;
            }
        };
    }

    private static Object defaultReturn(Class<?> rt) {
        if (rt == boolean.class) {
            return false;
        }
        if (rt == int.class) {
            return 0;
        }
        if (rt == long.class) {
            return 0L;
        }
        if (List.class.isAssignableFrom(rt)) {
            return Collections.emptyList();
        }
        return null;
    }
}
