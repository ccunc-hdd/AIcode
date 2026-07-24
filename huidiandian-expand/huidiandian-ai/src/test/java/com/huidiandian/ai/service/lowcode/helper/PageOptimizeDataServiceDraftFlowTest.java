package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.PageOptimizeDraftDiffVo;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceDraft;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcDataServiceDraftService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 数据服务草稿多版本 / 批次隔离 / Diff 快照 / Accept·Reject 流程单测。
 */
class PageOptimizeDataServiceDraftFlowTest {

    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_ACCEPTED = "accepted";
    private static final String STATUS_REJECTED = "rejected";

    private final PageOptimizeDataServicePersister persister = new PageOptimizeDataServicePersister();

    private final List<SysLcDataServiceDraft> store = new ArrayList<>();
    private final List<SysLcDataService> formalInserts = new ArrayList<>();
    private final List<SysLcDataService> formalUpdates = new ArrayList<>();
    private final List<List<String>> formalPhysicalDeleteByCodesCalls = new ArrayList<>();
    private final AtomicInteger formalSelectHits = new AtomicInteger();
    private final AtomicInteger markAcceptedCalls = new AtomicInteger();

    private SysLcDataService existingFormal;

    @BeforeEach
    void setUp() throws Exception {
        store.clear();
        formalInserts.clear();
        formalUpdates.clear();
        formalPhysicalDeleteByCodesCalls.clear();
        formalSelectHits.set(0);
        markAcceptedCalls.set(0);
        existingFormal = null;

        inject("sysLcDataServiceService", formalServiceProxy());
        inject("draftService", draftServiceProxy());
        inject("dataServiceHelper", new LowcodeDataServiceHelper());
        inject("sqlHelper", sqlHelperStub());
    }

    @Test
    void saveDraftsFromServices_insertOnly_skipsExistingFormal() {
        existingFormal = formal("api_old_001", "SELECT 0 AS cnt");

        SysLcDataService keep = service("api_old_001", "SELECT 2 AS cnt");
        SysLcDataService neu = service("api_new_001", "SELECT 1 AS a");
        neu.setName("新增");

        int saved = persister.saveDraftsFromServices(
                List.of(keep, neu), "sess-write", 500L, "sess-write", "admin", true, null);

        assertEquals(1, saved);
        assertEquals(1, store.size());
        assertEquals("api_new_001", store.get(0).getServiceCode());
        assertEquals(PageOptimizeDataServicePersister.ACTION_ADD, store.get(0).getAction());
        assertEquals("sess-write", store.get(0).getBatchId());
        assertEquals(Integer.valueOf(1), store.get(0).getVersionNo());
        assertEquals(0, formalInserts.size());
    }

    @Test
    void saveDrafts_writesPendingWithoutTouchingFormal() {
        String ai = "```json\n"
                + "{\"code\":\"api_new_stats_001\",\"name\":\"统计\",\"customSql\":\"SELECT 1 AS cnt\"}\n"
                + "```\n";

        int saved = persister.saveDraftsFromAiOutput(ai, "sess1", 100L, "batch-a", "admin", null);

        assertEquals(1, saved);
        assertEquals(1, store.size());
        assertEquals(PageOptimizeDataServicePersister.ACTION_ADD, store.get(0).getAction());
        assertEquals("api_new_stats_001", store.get(0).getServiceCode());
        assertEquals("batch-a", store.get(0).getBatchId());
        assertNull(store.get(0).getBaseJson());
        assertEquals(0, formalInserts.size());
    }

    @Test
    void saveDrafts_marksModifyAndSnapshotsBaseJson() {
        existingFormal = formal("api_old_001", "SELECT 0 AS cnt");
        existingFormal.setName("旧名");
        existingFormal.setRequirementDesc("旧需求");

        String ai = "```json\n"
                + "{\"code\":\"api_old_001\",\"customSql\":\"SELECT 2 AS cnt\",\"name\":\"新名\"}\n"
                + "```\n";

        int saved = persister.saveDraftsFromAiOutput(ai, "sess2", 200L, "batch-m", "admin", null);

        assertEquals(1, saved);
        SysLcDataServiceDraft draft = store.get(0);
        assertEquals(PageOptimizeDataServicePersister.ACTION_MODIFY, draft.getAction());
        assertEquals("SELECT 0 AS cnt", draft.getOriginSql());
        assertNotNull(draft.getBaseJson());
        JSONObject base = JSON.parseObject(draft.getBaseJson());
        assertEquals("旧名", base.getString("name"));
        assertEquals("SELECT 0 AS cnt", base.getString("customSql"));
        assertEquals(0, formalInserts.size());
    }

    @Test
    void saveDrafts_rejectsMissingResponseAliases() throws Exception {
        existingFormal = formal("api_native_nav_tree",
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype, t.category_id AS status FROM lc_jcxxtbjd t");
        existingFormal.setResParamsJson(
                "[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},{\"name\":\"status\"}]");

        List<String> progress = new ArrayList<>();
        SysLcDataService incoming = service("api_native_nav_tree",
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype FROM lc_jcxxtbjd t");
        int saved = persister.saveDraftsFromServices(
                List.of(incoming), "sess-alias", 11L, "batch-alias", "admin", false, progress::add);

        assertEquals(0, saved);
        assertTrue(store.isEmpty());
        assertTrue(progress.stream().anyMatch(msg -> msg.contains("草稿校验失败") && msg.contains("status")));
    }

    @Test
    void saveDrafts_acceptsCaseAliasStatusCoveringContract() {
        existingFormal = formal("api_native_nav_tree",
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype, t.category_id AS status FROM lc_jcxxtbjd t");
        existingFormal.setResParamsJson(
                "[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},{\"name\":\"status\"}]");

        String sql = "SELECT t.reportyear AS reportyear, t.infotype AS infotype, "
                + "CASE WHEN t.audit_status = '2' THEN '已完成' ELSE '未开始' END AS status "
                + "FROM lc_jcxxtbjd t WHERE t.del_flag = '0'";
        SysLcDataService incoming = service("api_native_nav_tree", sql);
        int saved = persister.saveDraftsFromServices(
                List.of(incoming), "sess-ok", 12L, "batch-ok", "admin", false, null);

        assertEquals(1, saved);
        assertEquals(1, store.size());
        assertEquals(PageOptimizeDataServicePersister.ACTION_MODIFY, store.get(0).getAction());
        assertEquals("api_native_nav_tree", store.get(0).getServiceCode());
        assertTrue(store.get(0).getDraftSql().contains("AS status"));
    }

    @Test
    void saveDrafts_rejectsPhysicalStatusColumnViaSqlHelper() throws Exception {
        inject("sqlHelper", new LowcodeSqlHelper() {
            @Override
            public String validateSql(String sql) {
                return validateSql(sql, null);
            }

            @Override
            public String validateSql(String sql, SysLcPageSource source) {
                if (sql != null && sql.matches("(?is).*\\bt\\.status\\b.*")) {
                    return "物理列校验失败：表 lc_jcxxtbjd 不存在以下列：status";
                }
                return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
            }
        });
        existingFormal = formal("api_native_nav_tree",
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype, t.category_id AS status FROM lc_jcxxtbjd t");
        existingFormal.setResParamsJson(
                "[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},{\"name\":\"status\"}]");

        List<String> progress = new ArrayList<>();
        SysLcDataService bad = service("api_native_nav_tree",
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype, t.status AS status FROM lc_jcxxtbjd t");
        int saved = persister.saveDraftsFromServices(
                List.of(bad), "sess-phys", 13L, "batch-phys", "admin", false, progress::add);

        assertEquals(0, saved);
        assertTrue(progress.stream().anyMatch(msg ->
                msg.contains("草稿校验失败") && msg.contains("status")));
    }

    @Test
    void rejectDrafts_doesNotTouchFormalService() {
        existingFormal = formal("api_keep", "SELECT 1 AS a");
        SysLcDataService incoming = service("api_keep", "SELECT 2 AS a");
        assertEquals(1, persister.saveDraftsFromServices(
                List.of(incoming), "sess-rj", 14L, "batch-rj", "admin", false, null));
        assertEquals(1, persister.rejectDrafts("sess-rj", 14L, "batch-rj", null));
        assertEquals(0, formalUpdates.size());
        assertEquals(STATUS_REJECTED, store.get(0).getStatus());
        assertEquals("SELECT 1 AS a", existingFormal.getCustomSql());
    }

    @Test
    void batchAAndB_sameCode_versionIncrements() {
        SysLcDataService svc = service("api_shared", "SELECT 1");

        assertEquals(1, persister.saveDraftsFromServices(
                List.of(svc), "sess", 1L, "batch-a", "u", false, null));
        // Accept A so batch B can create a new version (A remains as accepted history)
        assertEquals(1, persister.acceptDrafts("sess", 1L, "batch-a", "u"));

        svc.setCustomSql("SELECT 2");
        assertEquals(1, persister.saveDraftsFromServices(
                List.of(svc), "sess", 1L, "batch-b", "u", false, null));

        List<SysLcDataServiceDraft> all = store.stream()
                .filter(d -> "api_shared".equals(d.getServiceCode()))
                .collect(Collectors.toList());
        assertEquals(2, all.size());
        assertEquals(Integer.valueOf(1), all.get(0).getVersionNo());
        assertEquals("batch-a", all.get(0).getBatchId());
        assertEquals(STATUS_ACCEPTED, all.get(0).getStatus());
        assertEquals(Integer.valueOf(2), all.get(1).getVersionNo());
        assertEquals("batch-b", all.get(1).getBatchId());
        assertEquals(STATUS_PENDING, all.get(1).getStatus());
    }

    @Test
    void sameBatchRetry_doesNotCreateNewVersion_andKeepsBaseJson() {
        existingFormal = formal("api_retry", "SELECT 0");
        existingFormal.setName("base-name");

        SysLcDataService first = service("api_retry", "SELECT 1");
        first.setName("v1");
        assertEquals(1, persister.saveDraftsFromServices(
                List.of(first), "sess", 1L, "batch-r", "u", false, null));

        String baseSnapshot = store.get(0).getBaseJson();
        assertNotNull(baseSnapshot);

        // 模拟正式表已变：重试不得污染 base_json
        existingFormal.setCustomSql("SELECT 999");
        existingFormal.setName("changed-formal");

        SysLcDataService retry = service("api_retry", "SELECT 2");
        retry.setName("v2");
        assertEquals(1, persister.saveDraftsFromServices(
                List.of(retry), "sess", 1L, "batch-r", "u", false, null));

        assertEquals(1, store.size());
        assertEquals(Integer.valueOf(1), store.get(0).getVersionNo());
        assertEquals(STATUS_PENDING, store.get(0).getStatus());
        assertEquals(baseSnapshot, store.get(0).getBaseJson());
        assertTrue(store.get(0).getDraftJson().contains("SELECT 2"));
    }

    @Test
    void acceptBatchA_doesNotTouchBatchB() {
        SysLcDataService a = service("api_a", "SELECT 1");
        SysLcDataService b = service("api_b", "SELECT 2");
        persister.saveDraftsFromServices(List.of(a), "sess", 1L, "batch-a", "u", false, null);
        persister.saveDraftsFromServices(List.of(b), "sess", 1L, "batch-b", "u", false, null);

        int committed = persister.acceptDrafts("sess", 1L, "batch-a", "u");

        assertEquals(1, committed);
        assertEquals(1, formalInserts.size());
        assertEquals("api_a", formalInserts.get(0).getCode());

        SysLcDataServiceDraft draftA = find("batch-a", "api_a");
        SysLcDataServiceDraft draftB = find("batch-b", "api_b");
        assertEquals(STATUS_ACCEPTED, draftA.getStatus());
        assertEquals(STATUS_PENDING, draftB.getStatus());
    }

    @Test
    void rejectBatchB_keepsRejectedHistory() {
        SysLcDataService b = service("api_b", "SELECT 2");
        persister.saveDraftsFromServices(List.of(b), "sess", 1L, "batch-b", "u", false, null);

        int rejected = persister.rejectDrafts("sess", 1L, "batch-b");

        assertEquals(1, rejected);
        assertEquals(1, store.size());
        assertEquals(STATUS_REJECTED, store.get(0).getStatus());
        assertEquals(0, formalInserts.size());
        assertEquals(0, formalUpdates.size());
        // save 阶段会查正式表以判定 add/modify；Reject 本身不再查正式表
        assertTrue(formalSelectHits.get() >= 1);
    }

    @Test
    void acceptDrafts_mergesAddAndModifyIntoFormal() {
        SysLcDataServiceDraft addDraft = pendingDraft("sess3", 300L, "batch-3", "api_add_001",
                PageOptimizeDataServicePersister.ACTION_ADD,
                "{\"code\":\"api_add_001\",\"name\":\"新增\",\"customSql\":\"SELECT 1 AS a\"}",
                "SELECT 1 AS a", null, 1);
        store.add(addDraft);

        existingFormal = formal("api_mod_001", "SELECT 0 AS b");
        existingFormal.setId(7L);
        existingFormal.setConfigJson("{\"aiConfig\":{\"aiSql\":\"SELECT 0 AS b\"}}");

        store.add(pendingDraft("sess3", 300L, "batch-3", "api_mod_001",
                PageOptimizeDataServicePersister.ACTION_MODIFY,
                "{\"code\":\"api_mod_001\",\"customSql\":\"SELECT 9 AS b\"}",
                "SELECT 9 AS b", "{\"code\":\"api_mod_001\",\"customSql\":\"SELECT 0 AS b\"}", 1));

        int committed = persister.acceptDrafts("sess3", 300L, "batch-3", "admin");

        assertEquals(2, committed);
        assertEquals(1, formalInserts.size());
        assertEquals("api_add_001", formalInserts.get(0).getCode());
        assertEquals(1, formalUpdates.size());
        assertEquals("api_mod_001", formalUpdates.get(0).getCode());
        assertEquals("SELECT 9 AS b", formalUpdates.get(0).getCustomSql());
        assertTrue(store.stream().allMatch(d -> STATUS_ACCEPTED.equals(d.getStatus())));
        // add：正式查不到时须先清 uk_code 占用（软删行）；modify 不得物理删
        assertEquals(1, formalPhysicalDeleteByCodesCalls.size());
        assertEquals(List.of("api_add_001"), formalPhysicalDeleteByCodesCalls.get(0));
    }

    @Test
    void acceptDrafts_addClearsSoftDeletedUkCodeBeforeInsert() {
        // 复现：软删仍占 uk_code，selectByCode(del_flag=0) 返回 null，直接 insert 会 Duplicate entry
        store.add(pendingDraft("sess-soft", 700L, "batch-soft", "api_chart_monthly_trend",
                PageOptimizeDataServicePersister.ACTION_ADD,
                "{\"code\":\"api_chart_monthly_trend\",\"name\":\"月趋势\",\"customSql\":\"SELECT 1 AS cnt\"}",
                "SELECT 1 AS cnt", null, 1));

        int committed = persister.acceptDrafts("sess-soft", 700L, "batch-soft", "admin");

        assertEquals(1, committed);
        assertEquals(1, formalPhysicalDeleteByCodesCalls.size());
        assertEquals(List.of("api_chart_monthly_trend"), formalPhysicalDeleteByCodesCalls.get(0));
        assertEquals(1, formalInserts.size());
        assertEquals("api_chart_monthly_trend", formalInserts.get(0).getCode());
        assertTrue(formalUpdates.isEmpty());
    }

    @Test
    void acceptDrafts_emptyShellDraft_doesNotMarkAccepted() {
        store.add(pendingDraft("sess-empty", 600L, "batch-e", null,
                PageOptimizeDataServicePersister.ACTION_ADD, null, null, null, 1));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> persister.acceptDrafts("sess-empty", 600L, "batch-e", "admin"));

        assertTrue(ex.getMessage().contains("无效数据服务草稿"));
        assertEquals(0, markAcceptedCalls.get());
        assertEquals(STATUS_PENDING, store.get(0).getStatus());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void acceptDrafts_requiresBatchId() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> persister.acceptDrafts("sess", 1L, null, "admin"));
        assertTrue(ex.getMessage().contains("batchId"));
    }

    @Test
    void rejectDrafts_requiresBatchId() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> persister.rejectDrafts("sess", 1L, ""));
        assertTrue(ex.getMessage().contains("batchId"));
    }

    @Test
    void listDraftDiffs_exposesOnlySnapshotFields() {
        store.add(pendingDraft("sess", 1L, "batch-d", "api_diff",
                PageOptimizeDataServicePersister.ACTION_MODIFY,
                "{\"code\":\"api_diff\",\"name\":\"后\",\"customSql\":\"SELECT 2\","
                        + "\"requirementDesc\":\"r2\",\"reqParamsJson\":\"[]\",\"resParamsJson\":\"{}\","
                        + "\"secret\":\"should-not-appear\"}",
                "SELECT 2",
                "{\"code\":\"api_diff\",\"name\":\"前\",\"customSql\":\"SELECT 1\","
                        + "\"requirementDesc\":\"r1\",\"reqParamsJson\":\"[]\",\"resParamsJson\":\"{}\"}",
                3));

        List<PageOptimizeDraftDiffVo> diffs = persister.listDraftDiffs("sess", 1L, "batch-d");
        assertEquals(1, diffs.size());
        PageOptimizeDraftDiffVo vo = diffs.get(0);
        assertEquals(Long.valueOf(3L), vo.getDraftId());
        assertEquals(Integer.valueOf(3), vo.getVersionNo());
        assertEquals("batch-d", vo.getBatchId());
        assertEquals("api_diff", vo.getServiceCode());
        assertEquals("modify", vo.getAction());
        assertEquals(STATUS_PENDING, vo.getStatus());
        assertEquals("前", vo.getBefore().getName());
        assertEquals("SELECT 1", vo.getBefore().getCustomSql());
        assertEquals("后", vo.getAfter().getName());
        assertEquals("SELECT 2", vo.getAfter().getCustomSql());

        // Diff VO 不应通过 JSON 把草稿整包敏感字段透出
        String voJson = JSON.toJSONString(vo);
        assertFalse(voJson.contains("secret"));
        assertFalse(voJson.contains("createBy"));
        assertFalse(voJson.contains("draftJson"));
        assertFalse(voJson.contains("baseJson"));
    }

    @Test
    void saveDrafts_upsertConflict_propagatesHardFailure() {
        // 覆盖：并发冲突不得被 catch 后 skip 成假成功
        ISysLcDataServiceDraftService throwing = (ISysLcDataServiceDraftService) Proxy.newProxyInstance(
                ISysLcDataServiceDraftService.class.getClassLoader(),
                new Class<?>[] {ISysLcDataServiceDraftService.class},
                (proxy, method, args) -> {
                    if ("upsertPending".equals(method.getName())) {
                        throw new ServiceException("数据服务草稿写入冲突，重试已耗尽: code=api_x");
                    }
                    return defaultReturn(method.getReturnType());
                });
        try {
            inject("draftService", throwing);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        SysLcDataService svc = service("api_x", "SELECT 1");
        ServiceException ex = assertThrows(ServiceException.class,
                () -> persister.saveDraftsFromServices(
                        List.of(svc), "sess", 1L, "batch-x", "u", false, null));
        assertTrue(ex.getMessage().contains("写入冲突"));
        assertTrue(store.isEmpty());
        assertTrue(formalInserts.isEmpty());
    }

    @Test
    void toDiffVo_handlesAddWithEmptyBefore() {
        SysLcDataServiceDraft draft = pendingDraft("s", 1L, "b", "api_add",
                PageOptimizeDataServicePersister.ACTION_ADD,
                "{\"code\":\"api_add\",\"name\":\"新\",\"customSql\":\"SELECT 1\"}",
                "SELECT 1", null, 1);
        PageOptimizeDraftDiffVo vo = PageOptimizeDataServicePersister.toDiffVo(draft);
        assertEquals("add", vo.getAction());
        assertNull(vo.getBefore().getCustomSql());
        assertEquals("新", vo.getAfter().getName());
        assertEquals("SELECT 1", vo.getAfter().getCustomSql());
    }

    @Test
    void toDiffVo_modifyFallsBackToOriginSqlWhenBaseJsonEmpty() {
        SysLcDataServiceDraft draft = pendingDraft("s", 1L, "b", "api_mod",
                PageOptimizeDataServicePersister.ACTION_MODIFY,
                "{\"code\":\"api_mod\",\"name\":\"后\",\"customSql\":\"SELECT 2\"}",
                "SELECT 2", null, 1);
        draft.setOriginSql("SELECT 0 AS legacy");

        PageOptimizeDraftDiffVo vo = PageOptimizeDataServicePersister.toDiffVo(draft);

        assertEquals("modify", vo.getAction());
        assertEquals("SELECT 0 AS legacy", vo.getBefore().getCustomSql());
        assertEquals("api_mod", vo.getBefore().getName());
        assertEquals("SELECT 2", vo.getAfter().getCustomSql());
    }

    @Test
    void toDiffVo_modifyFallsBackWhenBaseJsonMissingCustomSql() {
        SysLcDataServiceDraft draft = pendingDraft("s", 1L, "b", "api_mod2",
                PageOptimizeDataServicePersister.ACTION_MODIFY,
                "{\"code\":\"api_mod2\",\"customSql\":\"SELECT 9\"}",
                "SELECT 9",
                "{\"code\":\"api_mod2\",\"name\":\"仅有名\"}",
                2);
        draft.setOriginSql("SELECT origin");

        PageOptimizeDraftDiffVo vo = PageOptimizeDataServicePersister.toDiffVo(draft);

        assertEquals("SELECT origin", vo.getBefore().getCustomSql());
        assertEquals("仅有名", vo.getBefore().getName());
    }

    private SysLcDataServiceDraft find(String batchId, String code) {
        return store.stream()
                .filter(d -> batchId.equals(d.getBatchId()) && code.equals(d.getServiceCode()))
                .findFirst()
                .orElseThrow();
    }

    private static SysLcDataService formal(String code, String sql) {
        SysLcDataService s = new SysLcDataService();
        s.setId(9L);
        s.setCode(code);
        s.setCustomSql(sql);
        return s;
    }

    private static SysLcDataService service(String code, String sql) {
        SysLcDataService s = new SysLcDataService();
        s.setCode(code);
        s.setCustomSql(sql);
        return s;
    }

    private static SysLcDataServiceDraft pendingDraft(String sessionId, Long pageId, String batchId,
            String code, String action, String draftJson, String draftSql, String baseJson, int version) {
        SysLcDataServiceDraft d = new SysLcDataServiceDraft();
        d.setId((long) version);
        d.setSessionId(sessionId);
        d.setPageId(pageId);
        d.setBatchId(batchId);
        d.setServiceCode(code);
        d.setAction(action);
        d.setDraftJson(draftJson);
        d.setDraftSql(draftSql);
        d.setBaseJson(baseJson);
        d.setVersionNo(version);
        d.setStatus(STATUS_PENDING);
        return d;
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field field = PageOptimizeDataServicePersister.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(persister, value);
    }

    private LowcodeSqlHelper sqlHelperStub() {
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

    private ISysLcDataServiceService formalServiceProxy() {
        return (ISysLcDataServiceService) Proxy.newProxyInstance(
                ISysLcDataServiceService.class.getClassLoader(),
                new Class<?>[] {ISysLcDataServiceService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("selectSysLcDataServiceByCode".equals(name)) {
                        formalSelectHits.incrementAndGet();
                        String code = (String) args[0];
                        if (existingFormal != null && code.equals(existingFormal.getCode())) {
                            return existingFormal;
                        }
                        if ("api_mod_001".equals(code)) {
                            SysLcDataService exist = new SysLcDataService();
                            exist.setId(7L);
                            exist.setCode("api_mod_001");
                            exist.setCustomSql("SELECT 0 AS b");
                            exist.setConfigJson("{\"aiConfig\":{\"aiSql\":\"SELECT 0 AS b\"}}");
                            return exist;
                        }
                        return null;
                    }
                    if ("insertSysLcDataService".equals(name)) {
                        formalInserts.add((SysLcDataService) args[0]);
                        return 1;
                    }
                    if ("updateSysLcDataService".equals(name)) {
                        formalUpdates.add((SysLcDataService) args[0]);
                        return 1;
                    }
                    if ("physicalDeleteByCodes".equals(name)) {
                        @SuppressWarnings("unchecked")
                        List<String> codes = (List<String>) args[0];
                        formalPhysicalDeleteByCodesCalls.add(new ArrayList<>(codes));
                        return codes == null ? 0 : codes.size();
                    }
                    return defaultReturn(method.getReturnType());
                });
    }

    private ISysLcDataServiceDraftService draftServiceProxy() {
        return (ISysLcDataServiceDraftService) Proxy.newProxyInstance(
                ISysLcDataServiceDraftService.class.getClassLoader(),
                new Class<?>[] {ISysLcDataServiceDraftService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("upsertPending".equals(name)) {
                        return upsertPending((SysLcDataServiceDraft) args[0]);
                    }
                    if ("selectPendingBySessionPageBatchAndCode".equals(name)) {
                        String sessionId = (String) args[0];
                        Long pageId = (Long) args[1];
                        String batchId = (String) args[2];
                        String code = (String) args[3];
                        return store.stream()
                                .filter(d -> STATUS_PENDING.equals(d.getStatus())
                                        && sessionId.equals(d.getSessionId())
                                        && pageId.equals(d.getPageId())
                                        && batchId.equals(d.getBatchId())
                                        && code.equals(d.getServiceCode()))
                                .findFirst()
                                .orElse(null);
                    }
                    if ("selectPendingBySessionPageBatch".equals(name)
                            || "selectPendingBySessionPageBatchForUpdate".equals(name)) {
                        return filterPending((String) args[0], (Long) args[1], (String) args[2]);
                    }
                    if ("selectBySessionPageBatch".equals(name)) {
                        String sessionId = (String) args[0];
                        Long pageId = (Long) args[1];
                        String batchId = (String) args[2];
                        return store.stream()
                                .filter(d -> sessionId.equals(d.getSessionId())
                                        && pageId.equals(d.getPageId())
                                        && batchId.equals(d.getBatchId()))
                                .collect(Collectors.toList());
                    }
                    if ("markAcceptedBySessionPageBatch".equals(name)) {
                        markAcceptedCalls.incrementAndGet();
                        return markStatus((String) args[0], (Long) args[1], (String) args[2], STATUS_ACCEPTED);
                    }
                    if ("markRejectedBySessionPageBatch".equals(name)) {
                        return markStatus((String) args[0], (Long) args[1], (String) args[2], STATUS_REJECTED);
                    }
                    if ("markRejectedBySessionAndPage".equals(name)) {
                        String sessionId = (String) args[0];
                        Long pageId = (Long) args[1];
                        int n = 0;
                        for (SysLcDataServiceDraft d : store) {
                            if (sessionId.equals(d.getSessionId()) && pageId.equals(d.getPageId())
                                    && STATUS_PENDING.equals(d.getStatus())) {
                                d.setStatus(STATUS_REJECTED);
                                n++;
                            }
                        }
                        return n;
                    }
                    return defaultReturn(method.getReturnType());
                });
    }

    private int upsertPending(SysLcDataServiceDraft draft) {
        for (int i = 0; i < store.size(); i++) {
            SysLcDataServiceDraft existing = store.get(i);
            if (STATUS_PENDING.equals(existing.getStatus())
                    && eq(existing.getSessionId(), draft.getSessionId())
                    && eqPage(existing.getPageId(), draft.getPageId())
                    && eq(existing.getBatchId(), draft.getBatchId())
                    && eq(existing.getServiceCode(), draft.getServiceCode())) {
                draft.setId(existing.getId());
                draft.setVersionNo(existing.getVersionNo());
                draft.setBaseJson(existing.getBaseJson());
                draft.setStatus(STATUS_PENDING);
                store.set(i, draft);
                return 1;
            }
        }
        int maxVer = store.stream()
                .filter(d -> eq(d.getSessionId(), draft.getSessionId())
                        && eqPage(d.getPageId(), draft.getPageId())
                        && eq(d.getServiceCode(), draft.getServiceCode()))
                .mapToInt(d -> d.getVersionNo() == null ? 0 : d.getVersionNo())
                .max()
                .orElse(0);
        draft.setVersionNo(maxVer + 1);
        if (draft.getId() == null) {
            draft.setId((long) (store.size() + 1));
        }
        draft.setStatus(STATUS_PENDING);
        store.add(draft);
        return 1;
    }

    private List<SysLcDataServiceDraft> filterPending(String sessionId, Long pageId, String batchId) {
        return store.stream()
                .filter(d -> STATUS_PENDING.equals(d.getStatus())
                        && sessionId.equals(d.getSessionId())
                        && pageId.equals(d.getPageId())
                        && batchId.equals(d.getBatchId()))
                .collect(Collectors.toList());
    }

    private int markStatus(String sessionId, Long pageId, String batchId, String toStatus) {
        int n = 0;
        for (SysLcDataServiceDraft d : store) {
            if (STATUS_PENDING.equals(d.getStatus())
                    && sessionId.equals(d.getSessionId())
                    && pageId.equals(d.getPageId())
                    && batchId.equals(d.getBatchId())) {
                d.setStatus(toStatus);
                n++;
            }
        }
        return n;
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static boolean eqPage(Long a, Long b) {
        return a == null ? b == null : a.equals(b);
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
