package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcDataServiceDraftService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 一键编写数据服务：生成只写草稿、成功才提交正式表、失败不落正式表、同 session 幂等。
 */
class LowcodeAgentDataServiceStepPersistTest {

    private final LowcodeAgentDataServiceStep step = new LowcodeAgentDataServiceStep();
    private final PageOptimizeDataServicePersister draftPersister = new PageOptimizeDataServicePersister();
    private final LowcodeDataServiceHelper dataServiceHelper = new LowcodeDataServiceHelper();

    private final List<SysLcDataServiceDraft> pendingStore = new ArrayList<>();
    private final List<SysLcDataService> formalInserts = new ArrayList<>();
    private final List<SysLcDataService> formalUpdates = new ArrayList<>();
    private final Map<String, SysLcDataService> existingByCode = new HashMap<>();
    private final AtomicInteger batchInsertCalls = new AtomicInteger();

    @BeforeEach
    void setUp() throws Exception {
        pendingStore.clear();
        formalInserts.clear();
        formalUpdates.clear();
        existingByCode.clear();
        batchInsertCalls.set(0);

        inject(step, "sseHelper", new LowcodeAgentSseHelper());
        inject(step, "dataServiceHelper", dataServiceHelper);
        inject(step, "draftPersister", draftPersister);

        inject(draftPersister, "sysLcDataServiceService", formalServiceProxy());
        inject(draftPersister, "draftService", draftServiceProxy());
        inject(draftPersister, "dataServiceHelper", dataServiceHelper);
        inject(draftPersister, "sqlHelper", sqlHelperStub());
    }

    @Test
    void saveDrafts_writesPendingWithSessionAsBatch() {
        SysLcDataService existing = newService("api_stats_keep", "已存在");
        existing.setId(1L);
        existingByCode.put("api_stats_keep", existing);

        LowcodeConversionContext ctx = buildCtx();
        int saved = step.saveDrafts(ctx, List.of(
                newService("api_stats_keep", "应跳过"),
                newService("api_stats_new", "新统计")));

        assertEquals(1, saved);
        assertEquals(1, pendingStore.size());
        assertEquals("api_stats_new", pendingStore.get(0).getServiceCode());
        assertEquals("test-session", pendingStore.get(0).getBatchId());
        assertEquals(Integer.valueOf(1), pendingStore.get(0).getVersionNo());
        assertEquals(PageOptimizeDataServicePersister.ACTION_ADD, pendingStore.get(0).getAction());
        assertTrue(formalInserts.isEmpty());
        assertTrue(formalUpdates.isEmpty());
        assertEquals(0, batchInsertCalls.get());
    }

    @Test
    void saveDrafts_sameSessionRetry_isIdempotentUpsert() {
        LowcodeConversionContext ctx = buildCtx();
        SysLcDataService neu = newService("api_stats_new", "新统计");

        assertEquals(1, step.saveDrafts(ctx, List.of(neu)));
        neu.setCustomSql("SELECT 2 AS v");
        assertEquals(1, step.saveDrafts(ctx, List.of(neu)));

        assertEquals(1, pendingStore.size());
        assertEquals(Integer.valueOf(1), pendingStore.get(0).getVersionNo());
        assertEquals("SELECT 2 AS v", pendingStore.get(0).getDraftSql());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void saveDrafts_emptyList_isNoOp() {
        LowcodeConversionContext ctx = buildCtx();
        assertEquals(0, step.saveDrafts(ctx, Collections.emptyList()));
        assertTrue(pendingStore.isEmpty());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void saveDrafts_nonEmptyButSavedZero_throws() {
        LowcodeConversionContext ctx = buildCtx();
        SysLcDataService invalid = new SysLcDataService();
        invalid.setCode("api_missing_sql_001");

        ServiceException ex = assertThrows(ServiceException.class,
                () -> step.saveDrafts(ctx, List.of(invalid)));

        assertTrue(ex.getMessage().contains("草稿未完整写入"));
        assertTrue(pendingStore.isEmpty());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void saveDrafts_partialFailure_throwsAndCanDiscardWholeBatch() {
        LowcodeConversionContext ctx = buildCtx();
        SysLcDataService invalid = new SysLcDataService();
        invalid.setCode("api_missing_sql_001");

        ServiceException ex = assertThrows(ServiceException.class,
                () -> step.saveDrafts(ctx, List.of(
                        newService("api_valid_001", "有效服务"),
                        invalid)));

        assertTrue(ex.getMessage().contains("草稿未完整写入"));
        assertEquals(1, pendingStore.size());
        step.discardDrafts(ctx);
        assertEquals(1, pendingStore.size());
        assertEquals("rejected", pendingStore.get(0).getStatus());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void saveDrafts_allSkippedExisting_isLegalSuccess() {
        SysLcDataService existing = newService("api_existing_001", "已存在");
        existing.setId(1L);
        existingByCode.put(existing.getCode(), existing);

        int saved = step.saveDrafts(buildCtx(), List.of(newService("api_existing_001", "重复")));

        assertEquals(0, saved);
        assertTrue(pendingStore.isEmpty());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void discardDrafts_marksRejectedWithoutFormalWrite() {
        LowcodeConversionContext ctx = buildCtx();
        step.saveDrafts(ctx, List.of(newService("api_stats_new", "新统计")));
        assertEquals(1, pendingStore.size());
        assertEquals("test-session", pendingStore.get(0).getBatchId());

        step.discardDrafts(ctx);

        assertEquals(1, pendingStore.size());
        assertEquals("rejected", pendingStore.get(0).getStatus());
        assertTrue(formalInserts.isEmpty());
        assertTrue(formalUpdates.isEmpty());
    }

    @Test
    void pipelineFailureSemantics_draftOnlyThenDiscard_noFormal() {
        LowcodeConversionContext ctx = buildCtx();
        step.saveDrafts(ctx, List.of(newService("api_fail_001", "失败场景")));
        assertEquals(1, pendingStore.size());
        assertTrue(formalInserts.isEmpty());

        // 模拟 W3 失败：标记 rejected，不写正式表
        step.discardDrafts(ctx);

        assertEquals("rejected", pendingStore.get(0).getStatus());
        assertTrue(formalInserts.isEmpty());
        assertEquals(0, batchInsertCalls.get());
    }

    private ISysLcDataServiceService formalServiceProxy() {
        return (ISysLcDataServiceService) Proxy.newProxyInstance(
                ISysLcDataServiceService.class.getClassLoader(),
                new Class<?>[] {ISysLcDataServiceService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("selectSysLcDataServiceByCode".equals(name)) {
                        return existingByCode.get((String) args[0]);
                    }
                    if ("insertSysLcDataService".equals(name)) {
                        SysLcDataService s = (SysLcDataService) args[0];
                        formalInserts.add(s);
                        existingByCode.put(s.getCode(), s);
                        return 1;
                    }
                    if ("updateSysLcDataService".equals(name)) {
                        formalUpdates.add((SysLcDataService) args[0]);
                        return 1;
                    }
                    if ("batchInsertSysLcDataService".equals(name)) {
                        batchInsertCalls.incrementAndGet();
                        fail("一键编写生成阶段不应再 batchInsert 正式表");
                        return 0;
                    }
                    Class<?> returnType = method.getReturnType();
                    if (returnType.equals(boolean.class)) {
                        return false;
                    }
                    if (returnType.equals(int.class) || returnType.equals(long.class)) {
                        return 0;
                    }
                    return null;
                });
    }

    private ISysLcDataServiceDraftService draftServiceProxy() {
        return (ISysLcDataServiceDraftService) Proxy.newProxyInstance(
                ISysLcDataServiceDraftService.class.getClassLoader(),
                new Class<?>[] {ISysLcDataServiceDraftService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("upsertPending".equals(name)) {
                        SysLcDataServiceDraft draft = (SysLcDataServiceDraft) args[0];
                        for (int i = 0; i < pendingStore.size(); i++) {
                            SysLcDataServiceDraft existing = pendingStore.get(i);
                            if ("pending".equals(existing.getStatus())
                                    && eq(existing.getBatchId(), draft.getBatchId())
                                    && eq(existing.getServiceCode(), draft.getServiceCode())) {
                                draft.setId(existing.getId());
                                draft.setVersionNo(existing.getVersionNo());
                                draft.setBaseJson(existing.getBaseJson());
                                draft.setStatus("pending");
                                pendingStore.set(i, draft);
                                return 1;
                            }
                        }
                        if (draft.getId() == null) {
                            draft.setId((long) (pendingStore.size() + 1));
                        }
                        int maxVer = pendingStore.stream()
                                .filter(d -> eq(d.getSessionId(), draft.getSessionId())
                                        && eqPage(d.getPageId(), draft.getPageId())
                                        && eq(d.getServiceCode(), draft.getServiceCode()))
                                .mapToInt(d -> d.getVersionNo() == null ? 0 : d.getVersionNo())
                                .max()
                                .orElse(0);
                        draft.setVersionNo(maxVer + 1);
                        draft.setStatus("pending");
                        pendingStore.add(draft);
                        return 1;
                    }
                    if ("selectPendingBySessionPageBatch".equals(name)
                            || "selectPendingBySessionPageBatchForUpdate".equals(name)
                            || "selectPendingBySessionAndPage".equals(name)) {
                        String sessionId = (String) args[0];
                        Long pageId = (Long) args[1];
                        String batchId = args.length > 2 ? (String) args[2] : null;
                        List<SysLcDataServiceDraft> matched = new ArrayList<>();
                        for (SysLcDataServiceDraft d : pendingStore) {
                            if (eq(d.getSessionId(), sessionId) && eqPage(d.getPageId(), pageId)
                                    && "pending".equals(d.getStatus())
                                    && (batchId == null || eq(d.getBatchId(), batchId))) {
                                matched.add(d);
                            }
                        }
                        return matched;
                    }
                    if ("markAcceptedBySessionPageBatch".equals(name)
                            || "markRejectedBySessionPageBatch".equals(name)) {
                        String sessionId = (String) args[0];
                        Long pageId = (Long) args[1];
                        String batchId = (String) args[2];
                        String to = name.startsWith("markAccepted") ? "accepted" : "rejected";
                        int n = 0;
                        for (SysLcDataServiceDraft d : pendingStore) {
                            if (eq(d.getSessionId(), sessionId) && eqPage(d.getPageId(), pageId)
                                    && eq(d.getBatchId(), batchId) && "pending".equals(d.getStatus())) {
                                d.setStatus(to);
                                n++;
                            }
                        }
                        return n;
                    }
                    if ("selectPendingBySessionPageBatchAndCode".equals(name)) {
                        String sessionId = (String) args[0];
                        Long pageId = (Long) args[1];
                        String batchId = (String) args[2];
                        String code = (String) args[3];
                        for (SysLcDataServiceDraft d : pendingStore) {
                            if (eq(d.getSessionId(), sessionId) && eqPage(d.getPageId(), pageId)
                                    && eq(d.getBatchId(), batchId) && eq(d.getServiceCode(), code)
                                    && "pending".equals(d.getStatus())) {
                                return d;
                            }
                        }
                        return null;
                    }
                    return 0;
                });
    }

    private static LowcodeSqlHelper sqlHelperStub() {
        return new LowcodeSqlHelper() {
            @Override
            public String validateSql(String sql) {
                return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
            }

            @Override
            public String validateSql(String sql, SysLcPageSource source) {
                return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
            }
        };
    }

    private static SysLcDataService newService(String code, String name) {
        SysLcDataService s = new SysLcDataService();
        s.setCode(code);
        s.setName(name);
        s.setCustomSql("SELECT 1 AS v");
        return s;
    }

    private static LowcodeConversionContext buildCtx() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, new SseEmitter(), "test-session");
        SysLcPageSource source = new SysLcPageSource();
        source.setId(100L);
        source.setCreateBy("admin");
        ctx.setSource(source);
        return ctx;
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static boolean eqPage(Long a, Long b) {
        return a == null ? b == null : a.equals(b);
    }
}
