package com.huidiandian.lowcode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.domain.SysLcComponentSubApp;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.mapper.SysLcComponentSubAppMapper;

/**
 * 回归：套件安装到其他子应用后，组件 owner_app 仍为源应用且未上架市场时，执行网关误报无权访问。
 */
@ExtendWith(MockitoExtension.class)
class ComponentExecutionDispatcherTest {

    private static final String COMPONENT_CODE = "ptglygzt_1912_0";
    private static final String ACTION = "queryQyyhzcList";
    private static final String SOURCE_APP = "source_app";
    private static final String TARGET_APP = "target_app";

    @Mock
    private SysLcComponentMapper sysLcComponentMapper;

    @Mock
    private SysLcComponentSubAppMapper sysLcComponentSubAppMapper;

    @Mock
    private GroovyScriptExecutor groovyScriptExecutor;

    @InjectMocks
    private ComponentExecutionDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @AfterEach
    void tearDown() {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    void dispatch_suiteInstalledOnTenant_ownerMismatch_allows() {
        DynamicDataSourceContextHolder.push(TARGET_APP);
        SysLcComponent component = groovyComponent(SOURCE_APP, "0");
        when(sysLcComponentMapper.checkComponentCodeUnique(COMPONENT_CODE)).thenReturn(component);
        when(groovyScriptExecutor.execute(eq(component), eq(ACTION), any())).thenReturn(Collections.singletonMap("ok", true));

        Object result = dispatcher.dispatch(COMPONENT_CODE, ACTION, new HashMap<>(), TARGET_APP);

        assertEquals(Boolean.TRUE, ((java.util.Map<?, ?>) result).get("ok"));
        verify(groovyScriptExecutor).execute(eq(component), eq(ACTION), any());
    }

    @Test
    void dispatch_sharedMain_ownerMismatch_noRelation_denies() {
        DynamicDataSourceContextHolder.push("MASTER");
        when(sysLcComponentMapper.checkComponentCodeUnique(COMPONENT_CODE))
                .thenReturn(groovyComponent(SOURCE_APP, "0"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> dispatcher.dispatch(COMPONENT_CODE, ACTION, new HashMap<>(), TARGET_APP));
        assertEquals("您无权访问该自定义组件", ex.getMessage());
    }

    @Test
    void dispatch_sharedMain_ownerMismatch_withEnableRelation_allows() {
        DynamicDataSourceContextHolder.push("MASTER");
        SysLcComponent component = groovyComponent(SOURCE_APP, "0");
        when(sysLcComponentMapper.checkComponentCodeUnique(COMPONENT_CODE)).thenReturn(component);
        SysLcComponentSubApp relation = new SysLcComponentSubApp();
        relation.setStatus("1");
        when(sysLcComponentSubAppMapper.selectByAppAndCode(TARGET_APP, COMPONENT_CODE)).thenReturn(relation);
        when(groovyScriptExecutor.execute(eq(component), eq(ACTION), any())).thenReturn("ok");

        assertEquals("ok", dispatcher.dispatch(COMPONENT_CODE, ACTION, new HashMap<>(), TARGET_APP));
    }

    @Test
    void dispatch_ownerApp_allows() {
        DynamicDataSourceContextHolder.push(SOURCE_APP);
        SysLcComponent component = groovyComponent(SOURCE_APP, "0");
        when(sysLcComponentMapper.checkComponentCodeUnique(COMPONENT_CODE)).thenReturn(component);
        when(groovyScriptExecutor.execute(eq(component), eq(ACTION), any())).thenReturn("ok");

        assertEquals("ok", dispatcher.dispatch(COMPONENT_CODE, ACTION, new HashMap<>(), SOURCE_APP));
    }

    @Test
    void dispatch_marketComponentNotEnabled_denies() {
        DynamicDataSourceContextHolder.push("MASTER");
        when(sysLcComponentMapper.checkComponentCodeUnique(COMPONENT_CODE))
                .thenReturn(groovyComponent(SOURCE_APP, "1"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> dispatcher.dispatch(COMPONENT_CODE, ACTION, new HashMap<>(), TARGET_APP));
        assertEquals("该自定义组件在当前子应用中未启用，请在组件市场激活后重试", ex.getMessage());
    }

    private static SysLcComponent groovyComponent(String ownerApp, String isMarket) {
        SysLcComponent component = new SysLcComponent();
        component.setComponentCode(COMPONENT_CODE);
        component.setOwnerApp(ownerApp);
        component.setIsMarket(isMarket);
        component.setStatus("0");
        component.setBackendType("GROOVY");
        return component;
    }
}
