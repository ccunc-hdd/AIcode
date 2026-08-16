package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.framework.config.MultiAppRedisCacheManager;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;

/**
 * 快照文件读写、路径逃逸与过期清理验证（不涉及数据库补偿路径）。
 *
 * @author huidiandian
 */
class AgentSnapshotHelperTest {

    private static final String TASK_ID = "0a1b2c3d-4e5f-4678-8abc-0123456789ab";

    @TempDir
    private Path tempDir;

    private AgentSnapshotHelper helper;

    private Path snapshotRoot;

    @BeforeEach
    void setUp() throws Exception {
        helper = new AgentSnapshotHelper();
        setField(helper, "hostSourcePath", tempDir.toString());
        setField(helper, "snapshotDir", ".agent-snapshot");
        setField(helper, "retainDays", 3);
        snapshotRoot = tempDir.resolve(".agent-snapshot");
    }

    @AfterEach
    void tearDown() {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    void snapshotFileRoundTrips() throws Exception {
        JSONObject snapshot = new JSONObject();
        snapshot.put("taskId", TASK_ID);
        snapshot.put("pageCode", "kcxx_list");

        invoke("writeSnapshotFile", new Class<?>[] {String.class, JSONObject.class}, TASK_ID, snapshot);
        assertTrue(Files.exists(snapshotRoot.resolve(TASK_ID).resolve("snapshot.json")));

        JSONObject loaded = (JSONObject) invoke("readSnapshotFile", new Class<?>[] {String.class}, TASK_ID);
        assertEquals("kcxx_list", loaded.getString("pageCode"));
    }

    @Test
    void readSnapshotFileReturnsNullWhenMissing() throws Exception {
        assertNull(invoke("readSnapshotFile", new Class<?>[] {String.class},
                "ffffffff-ffff-4fff-8fff-ffffffffffff"));
    }

    @Test
    void snapshotPathRejectsEscapeOutsideRoot() throws Exception {
        InvocationTargetException error = assertThrows(InvocationTargetException.class,
                () -> invoke("snapshotPath", new Class<?>[] {String.class}, "../../etc"));
        assertTrue(error.getCause() instanceof ServiceException);
    }

    @Test
    void cleanExpiredSnapshotsKeepsFreshAndRemovesExpired() throws Exception {
        JSONObject snapshot = new JSONObject();
        snapshot.put("taskId", TASK_ID);
        invoke("writeSnapshotFile", new Class<?>[] {String.class, JSONObject.class}, TASK_ID, snapshot);

        helper.cleanExpiredSnapshots();
        assertTrue(Files.exists(snapshotRoot.resolve(TASK_ID)), "保留期内的快照不应被清理");

        // 保留天数为负数时阈值落在未来，等价于「全部已过期」，用于验证递归删除生效
        setField(helper, "retainDays", -1);
        helper.cleanExpiredSnapshots();
        assertFalse(Files.exists(snapshotRoot.resolve(TASK_ID)));
        assertTrue(Files.exists(snapshotRoot));
    }

    @Test
    void cleanExpiredSnapshotsSkipsMissingRoot() throws Exception {
        setField(helper, "snapshotDir", ".not-exists");
        helper.cleanExpiredSnapshots();
        assertFalse(Files.exists(tempDir.resolve(".not-exists")));
    }

    @Test
    void mainAppKeysResolveToMasterDataSource() {
        assertEquals("master", AgentSnapshotHelper.resolveDataSourceKey(null));
        assertEquals("master", AgentSnapshotHelper.resolveDataSourceKey(""));
        assertEquals("master", AgentSnapshotHelper.resolveDataSourceKey("main"));
        assertEquals("master", AgentSnapshotHelper.resolveDataSourceKey("master"));
        assertEquals("master", AgentSnapshotHelper.resolveDataSourceKey("_MAIN_"));
        assertEquals("app001", AgentSnapshotHelper.resolveDataSourceKey("app001"));
    }

    @Test
    void mainAppEvictionUsesUnprefixedCacheName() {
        MultiAppRedisCacheManager cacheManager = new MultiAppRedisCacheManager(
                RedisCacheWriter.nonLockingRedisCacheWriter(new LettuceConnectionFactory()),
                RedisCacheConfiguration.defaultCacheConfig());

        for (String appKey : new String[] {null, "", "main", "master", "_MAIN_"}) {
            DynamicDataSourceContextHolder.push(AgentSnapshotHelper.resolveDataSourceKey(appKey));
            try {
                assertEquals("lcDataServiceCode",
                        cacheManager.getCache("lcDataServiceCode").getName(),
                        "主库驱逐不得带 appKey 前缀: appKey=" + appKey);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }

        DynamicDataSourceContextHolder.push(AgentSnapshotHelper.resolveDataSourceKey("app001"));
        try {
            assertTrue(cacheManager.getCache("lcDataServiceCode").getName().startsWith("app001:"),
                    "子应用仍必须命名空间隔离");
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    @Test
    void restoresPageRecreatedWithNewIdByDeletingAndReinsertingSnapshotId() throws Exception {
        List<String> calls = new ArrayList<>();
        setField(helper, "pageSourceMapper", pageMapper(calls, page(999L, "kcxx_list"), 1, 1));
        setField(helper, "componentMapper", componentMapper(calls, null, 1, 1, 1));
        setField(helper, "dataServiceMapper", dataServiceMapper(calls, null, 1, 1, 1));

        restoreDatabase(new JSONObject(), 100L, "kcxx_list", List.of(),
                page(100L, "kcxx_list"), List.of(), List.of());

        assertEquals(List.of("selectById:100", "deleteById:999", "insert:100"), calls);
    }

    @Test
    void restoresDataServiceRecreatedWithNewIdByPhysicalDeleteThenInsert() throws Exception {
        List<String> calls = new ArrayList<>();
        setField(helper, "pageSourceMapper", pageMapper(calls, null, 1, 1));
        setField(helper, "componentMapper", componentMapper(calls, null, 1, 1, 1));
        setField(helper, "dataServiceMapper",
                dataServiceMapper(calls, dataService(777L, "svc_kcxx"), 0, 1, 1));

        restoreDatabase(new JSONObject(), 100L, "kcxx_list", List.of(), null,
                List.of(dataService(10L, "svc_kcxx")), List.of());

        assertEquals(List.of("selectById:100", "updateSysLcDataService:10",
                "selectSysLcDataServiceByCode:svc_kcxx", "physicalDeleteByCodes:[svc_kcxx]",
                "insertSysLcDataService:10"), calls);
    }

    @Test
    void rollsBackWholeRestoreWhenAffectedRowsAreUnexpected() throws Exception {
        List<String> calls = new ArrayList<>();
        setField(helper, "pageSourceMapper", pageMapper(calls, null, 1, 0));
        setField(helper, "componentMapper", componentMapper(calls, null, 1, 1, 1));
        setField(helper, "dataServiceMapper", dataServiceMapper(calls, null, 1, 1, 1));

        InvocationTargetException error = assertThrows(InvocationTargetException.class,
                () -> restoreDatabase(new JSONObject(), 100L, "kcxx_list", List.of(),
                        page(100L, "kcxx_list"), List.of(), List.of()));

        assertTrue(error.getCause() instanceof ServiceException);
    }

    @Test
    void restoresComponentRecreatedWithNewIdOntoCurrentRow() throws Exception {
        List<String> calls = new ArrayList<>();
        setField(helper, "pageSourceMapper", pageMapper(calls, null, 1, 1));
        setField(helper, "componentMapper", componentMapper(calls, component(66L, "LcDemo"), 1, 1, 1));
        setField(helper, "dataServiceMapper", dataServiceMapper(calls, null, 1, 1, 1));

        JSONObject snapshot = new JSONObject();
        snapshot.put("components", List.of(component(5L, "LcDemo")));

        restoreDatabase(snapshot, 100L, "kcxx_list", List.of("LcDemo"), null, List.of(), List.of());

        assertEquals(List.of("selectById:100", "checkComponentCodeUnique:LcDemo",
                "updateSysLcComponent:66"), calls);
    }

    private void restoreDatabase(JSONObject snapshot, Long pageId, String pageCode,
                                 List<String> componentCodes, SysLcPageSource oldPage,
                                 List<SysLcDataService> oldServices, List<String> addedCodes)
            throws Exception {
        Method method = AgentSnapshotHelper.class.getDeclaredMethod("restoreDatabase",
                JSONObject.class, Long.class, String.class, List.class, SysLcPageSource.class,
                List.class, List.class);
        method.setAccessible(true);
        method.invoke(helper, snapshot, pageId, pageCode, componentCodes, oldPage, oldServices,
                addedCodes);
    }

    private static SysLcPageSource page(Long id, String pageCode) {
        SysLcPageSource page = new SysLcPageSource();
        page.setId(id);
        page.setPageCode(pageCode);
        return page;
    }

    private static SysLcDataService dataService(Long id, String code) {
        SysLcDataService service = new SysLcDataService();
        service.setId(id);
        service.setCode(code);
        return service;
    }

    private static SysLcComponent component(Long id, String componentCode) {
        SysLcComponent component = new SysLcComponent();
        component.setId(id);
        component.setComponentCode(componentCode);
        return component;
    }

    private static SysLcPageSourceMapper pageMapper(List<String> calls, SysLcPageSource current,
                                                    int deleteRows, int insertRows) {
        return proxy(SysLcPageSourceMapper.class, (name, args) -> switch (name) {
            case "selectById" -> record(calls, "selectById:" + args[0], current);
            case "deleteById" -> record(calls, "deleteById:" + args[0], deleteRows);
            case "insert" -> record(calls, "insert:" + ((SysLcPageSource) args[0]).getId(), insertRows);
            case "update" -> record(calls, "update:" + ((SysLcPageSource) args[0]).getId(), 1);
            default -> null;
        });
    }

    private static SysLcDataServiceMapper dataServiceMapper(List<String> calls, SysLcDataService current,
                                                            int updateRows, int insertRows,
                                                            int deleteRows) {
        return proxy(SysLcDataServiceMapper.class, (name, args) -> switch (name) {
            case "updateSysLcDataService" -> record(calls,
                    "updateSysLcDataService:" + ((SysLcDataService) args[0]).getId(), updateRows);
            case "selectSysLcDataServiceByCode" -> record(calls,
                    "selectSysLcDataServiceByCode:" + args[0], current);
            case "physicalDeleteByCodes" -> record(calls,
                    "physicalDeleteByCodes:" + args[0], deleteRows);
            case "insertSysLcDataService" -> record(calls,
                    "insertSysLcDataService:" + ((SysLcDataService) args[0]).getId(), insertRows);
            default -> null;
        });
    }

    private static SysLcComponentMapper componentMapper(List<String> calls, SysLcComponent current,
                                                        int updateRows, int insertRows, int deleteRows) {
        return proxy(SysLcComponentMapper.class, (name, args) -> switch (name) {
            case "checkComponentCodeUnique" -> record(calls, "checkComponentCodeUnique:" + args[0], current);
            case "updateSysLcComponent" -> record(calls,
                    "updateSysLcComponent:" + ((SysLcComponent) args[0]).getId(), updateRows);
            case "insertSysLcComponent" -> record(calls,
                    "insertSysLcComponent:" + ((SysLcComponent) args[0]).getComponentCode(), insertRows);
            case "deleteSysLcComponentById" -> record(calls,
                    "deleteSysLcComponentById:" + args[0], deleteRows);
            default -> null;
        });
    }

    private static Object record(List<String> calls, String call, Object result) {
        calls.add(call);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, MapperStub stub) {
        InvocationHandler handler = (proxy, method, args) -> stub.invoke(method.getName(), args);
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
    }

    @FunctionalInterface
    private interface MapperStub {
        Object invoke(String methodName, Object[] args);
    }

    private Object invoke(String name, Class<?>[] parameterTypes, Object... args) throws Exception {
        Method method = AgentSnapshotHelper.class.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method.invoke(helper, args);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
