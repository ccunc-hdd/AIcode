package com.huidiandian.ai.service.lowcode;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

class LowcodeAgentDataServiceStepPersistTest {

    private final LowcodeAgentDataServiceStep step = new LowcodeAgentDataServiceStep();
    private final LowcodeDataServiceHelper dataServiceHelper = new LowcodeDataServiceHelper();
    private final List<SysLcDataService> inserted = new ArrayList<>();
    private final AtomicInteger deleteByPageCalls = new AtomicInteger();
    private final AtomicInteger deleteByCodesCalls = new AtomicInteger();
    private final Map<String, SysLcDataService> existingByCode = new HashMap<>();

    @BeforeEach
    void setUp() throws Exception {
        inserted.clear();
        deleteByPageCalls.set(0);
        deleteByCodesCalls.set(0);
        existingByCode.clear();

        ISysLcDataServiceService dataServiceService = (ISysLcDataServiceService) Proxy.newProxyInstance(
                ISysLcDataServiceService.class.getClassLoader(),
                new Class<?>[]{ISysLcDataServiceService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("selectSysLcDataServiceByCode".equals(name)) {
                        return existingByCode.get((String) args[0]);
                    }
                    if ("batchInsertSysLcDataService".equals(name)) {
                        @SuppressWarnings("unchecked")
                        List<SysLcDataService> list = (List<SysLcDataService>) args[0];
                        inserted.addAll(list);
                        return list.size();
                    }
                    if ("physicalDeleteByPageIdAndType".equals(name)) {
                        deleteByPageCalls.incrementAndGet();
                        fail("不应调用 physicalDeleteByPageIdAndType");
                        return 0;
                    }
                    if ("physicalDeleteByCodes".equals(name)) {
                        deleteByCodesCalls.incrementAndGet();
                        fail("不应调用 physicalDeleteByCodes");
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

        setField(step, "sysLcDataServiceService", dataServiceService);
        setField(step, "sseHelper", new LowcodeAgentSseHelper());
        setField(step, "dataServiceHelper", dataServiceHelper);
    }

    @Test
    void persist_skipsExistingCode_andDoesNotDelete() {
        SysLcDataService existing = new SysLcDataService();
        existing.setId(1L);
        existing.setCode("api_stats_keep");
        existingByCode.put("api_stats_keep", existing);

        SysLcDataService keep = newService("api_stats_keep", "应跳过");
        SysLcDataService neu = newService("api_stats_new", "新统计");

        LowcodeConversionContext ctx = buildCtx();
        step.persist(ctx, List.of(keep, neu));

        assertEquals(0, deleteByPageCalls.get());
        assertEquals(0, deleteByCodesCalls.get());
        assertEquals(1, inserted.size());
        assertEquals("api_stats_new", inserted.get(0).getCode());
        assertEquals("新统计", inserted.get(0).getName());
    }

    @Test
    void persist_emptyList_isNoOpWithoutDelete() {
        LowcodeConversionContext ctx = buildCtx();
        step.persist(ctx, Collections.emptyList());

        assertEquals(0, deleteByPageCalls.get());
        assertEquals(0, deleteByCodesCalls.get());
        assertTrue(inserted.isEmpty());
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

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = LowcodeAgentDataServiceStep.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
