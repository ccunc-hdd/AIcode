package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

class LowcodeWriteFinalCommitServiceTest {

    @Test
    void commit_savesVue_acceptsDraftsWithSessionAsBatch_thenPublishes() throws Exception {
        List<String> calls = new ArrayList<>();
        AtomicReference<String> acceptedBatch = new AtomicReference<>();
        SysLcPageSource page = page();
        LowcodeWriteFinalCommitService service = buildService(calls, page, 1, 2, false, acceptedBatch);

        int committed = service.commit("session-1", 100L, "<template><div /></template>", "tester");

        assertEquals(2, committed);
        assertEquals("session-1", acceptedBatch.get());
        assertEquals("<template><div /></template>", page.getVueSource());
        assertIterableEquals(
                List.of("select", "save", "hasPending", "accept", "buildPublish", "publish"),
                calls);
    }

    @Test
    void commit_saveSourceReturnsZero_stopsBeforeAccept() throws Exception {
        List<String> calls = new ArrayList<>();
        LowcodeWriteFinalCommitService service = buildService(calls, page(), 0, 1, false, new AtomicReference<>());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.commit("session-1", 100L, "<template><div /></template>", "tester"));

        assertTrue(ex.getMessage().contains("未更新任何数据"));
        assertIterableEquals(List.of("select", "save"), calls);
    }

    @Test
    void commit_pendingButCommittedZero_stopsBeforePublish() throws Exception {
        List<String> calls = new ArrayList<>();
        LowcodeWriteFinalCommitService service = buildService(calls, page(), 1, 0, false, new AtomicReference<>());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.commit("session-1", 100L, "<template><div /></template>", "tester"));

        assertTrue(ex.getMessage().contains("没有任何草稿成功提交"));
        assertIterableEquals(List.of("select", "save", "hasPending", "accept"), calls);
    }

    @Test
    void commit_publishFailure_propagatesAfterAccept() throws Exception {
        List<String> calls = new ArrayList<>();
        LowcodeWriteFinalCommitService service = buildService(calls, page(), 1, 1, true, new AtomicReference<>());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.commit("session-1", 100L, "<template><div /></template>", "tester"));

        assertTrue(ex.getMessage().contains("模拟发布失败"));
        assertIterableEquals(
                List.of("select", "save", "hasPending", "accept", "buildPublish", "publish"),
                calls);
    }

    private static LowcodeWriteFinalCommitService buildService(List<String> calls, SysLcPageSource page,
            int saveRows, int committedDrafts, boolean publishFails,
            AtomicReference<String> acceptedBatch) throws Exception {
        LowcodeWriteFinalCommitService service = new LowcodeWriteFinalCommitService();
        inject(service, "sysLcDynamicPageService", dynamicPageService(calls, page, saveRows, publishFails));
        inject(service, "dataServicePersister", persister(calls, committedDrafts, acceptedBatch));
        inject(service, "pageContextHelper", pageContextHelper(calls));
        return service;
    }

    private static SysLcDynamicPageService dynamicPageService(List<String> calls, SysLcPageSource page,
            int saveRows, boolean publishFails) {
        return (SysLcDynamicPageService) Proxy.newProxyInstance(
                SysLcDynamicPageService.class.getClassLoader(),
                new Class<?>[] {SysLcDynamicPageService.class},
                (proxy, method, args) -> {
                    if ("selectSourceById".equals(method.getName())) {
                        calls.add("select");
                        return page;
                    }
                    if ("saveSource".equals(method.getName())) {
                        calls.add("save");
                        return saveRows;
                    }
                    if ("publishVersion".equals(method.getName())) {
                        calls.add("publish");
                        if (publishFails) {
                            throw new ServiceException("模拟发布失败");
                        }
                        return false;
                    }
                    return defaultReturn(method.getReturnType());
                });
    }

    private static PageOptimizeDataServicePersister persister(List<String> calls, int committedDrafts,
            AtomicReference<String> acceptedBatch) {
        return new PageOptimizeDataServicePersister() {
            @Override
            public boolean hasPendingDrafts(String sessionId, Long pageId, String batchId) {
                calls.add("hasPending");
                return true;
            }

            @Override
            public int acceptDrafts(String sessionId, Long pageId, String batchId, String username) {
                calls.add("accept");
                acceptedBatch.set(batchId);
                return committedDrafts;
            }
        };
    }

    private static LowcodePageContextHelper pageContextHelper(List<String> calls) {
        return new LowcodePageContextHelper() {
            @Override
            public PagePublishDTO buildPublishDto(SysLcPageSource source) {
                calls.add("buildPublish");
                return new PagePublishDTO();
            }
        };
    }

    private static SysLcPageSource page() {
        SysLcPageSource page = new SysLcPageSource();
        page.setId(100L);
        page.setPageCode("demo");
        page.setTerminalType("pc");
        return page;
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object defaultReturn(Class<?> returnType) {
        if (returnType == boolean.class) {
            return false;
        }
        if (returnType == int.class) {
            return 0;
        }
        return null;
    }
}
