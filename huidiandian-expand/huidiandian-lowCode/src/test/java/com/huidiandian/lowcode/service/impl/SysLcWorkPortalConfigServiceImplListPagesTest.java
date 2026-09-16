package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 工作门户选主模块后，工作台下拉应按生成页的 model_id 查出，不能按未写入的 page_category。
 */
class SysLcWorkPortalConfigServiceImplListPagesTest {

    private static final Long MAIN_MODEL_ID = 100L;
    private static final Long CATEGORY_ID = 50L;

    private final SysLcWorkPortalConfigServiceImpl service = new SysLcWorkPortalConfigServiceImpl();
    private SysLcPageSource lastQuery;

    @BeforeEach
    void setUp() throws Exception {
        SysLcPageSource workbenchPage = new SysLcPageSource();
        workbenchPage.setId(9L);
        workbenchPage.setPageName("合同工作台");
        workbenchPage.setModelId(MAIN_MODEL_ID);
        workbenchPage.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);

        inject(service, "modelService", proxy(ISysLcModelService.class, (method, args) -> {
            if ("getModelTableById".equals(method.getName())) {
                SysLcModelTable model = new SysLcModelTable();
                model.setId((Long) args[0]);
                model.setCategoryId(CATEGORY_ID);
                return model;
            }
            return null;
        }));
        inject(service, "dynamicPageService", proxy(SysLcDynamicPageService.class, (method, args) -> {
            if (!"selectSourceList".equals(method.getName())) {
                return null;
            }
            lastQuery = (SysLcPageSource) args[0];
            if (!matches(workbenchPage, lastQuery)) {
                return List.of();
            }
            return List.of(workbenchPage);
        }));
    }

    @Test
    void listPages_workbench_findsPageBoundToMainModel() {
        List<SysLcPageSource> pages = service.listPages(null, MAIN_MODEL_ID, "workbench");

        assertFalse(pages.isEmpty(), "已生成的工作台页面应出现在下拉中");
        assertEquals(9L, pages.get(0).getId());
        assertEquals(MAIN_MODEL_ID, lastQuery.getModelId());
        assertEquals(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH, lastQuery.getPageFunctionType());
    }

    private static boolean matches(SysLcPageSource page, SysLcPageSource query) {
        if (query.getModelId() != null && !query.getModelId().equals(page.getModelId())) {
            return false;
        }
        if (query.getPageCategory() != null && !query.getPageCategory().equals(page.getPageCategory())) {
            return false;
        }
        if (query.getPageFunctionType() != null && !query.getPageFunctionType().equals(page.getPageFunctionType())) {
            return false;
        }
        return true;
    }

    @FunctionalInterface
    private interface Handler {
        Object invoke(java.lang.reflect.Method method, Object[] args);
    }

    private static Object proxy(Class<?> type, Handler handler) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class[] { type },
                (p, method, args) -> handler.invoke(method, args));
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
