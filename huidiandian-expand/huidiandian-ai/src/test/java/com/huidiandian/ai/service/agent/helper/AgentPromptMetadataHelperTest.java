package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.mapper.SysCategoryTreeMapper;

/**
 * 预注入元数据：仅在线一键编写追加白名单，其它 skill 原样返回。
 *
 * @author huidiandian
 */
class AgentPromptMetadataHelperTest {

    private AgentPromptMetadataHelper helper;

    @BeforeEach
    void setUp() throws Exception {
        helper = new AgentPromptMetadataHelper();
        setField(helper, "pageSourceMapper", stubPageSourceMapper());
        setField(helper, "pageRegistryMapper", stubRegistryMapper());
        setField(helper, "modelService", stubModelService());
        setField(helper, "categoryTreeMapper", stubCategoryTreeMapper());
    }

    @AfterEach
    void tearDown() {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    void otherSkillKeepsPromptUnchanged() {
        AgentPromptMetadataHelper.Enrichment result = helper.enrich(
                "suite-development", "cfuqr1", 1L, "demo_0", "原始提示词");
        assertEquals("原始提示词", result.prompt());
    }

    @Test
    void onlineWriteInjectsWhitelistAndSkipsRepeat() {
        AgentPromptMetadataHelper.Enrichment first = helper.enrich(
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, "cfuqr1", 99L, "demo_0", "需求：列表页");
        assertTrue(first.prompt().contains("【元数据已注入"));
        assertTrue(first.prompt().contains("page_id=99"));
        assertTrue(first.prompt().contains("lc_demo"));
        assertTrue(first.prompt().contains("title(标题):input:VARCHAR(255)"));
        assertTrue(first.prompt().contains("category_id(分类):select:BIGINT[→sys_category_tree:select]"));
        assertTrue(first.prompt().contains("category_options:"));
        assertTrue(first.prompt().contains("lc_demo_category_id: 选项A="));
        assertEquals("123", first.pageCategory());

        AgentPromptMetadataHelper.Enrichment second = helper.enrich(
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, "cfuqr1", 99L, "demo_0", first.prompt());
        int firstIdx = first.prompt().indexOf("【元数据已注入");
        int lastIdx = second.prompt().lastIndexOf("【元数据已注入");
        assertTrue(firstIdx >= 0 && firstIdx == lastIdx);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static SysLcPageSource litePage() {
        SysLcPageSource page = new SysLcPageSource();
        page.setId(99L);
        page.setPageCode("demo_0");
        page.setPageCategory(123L);
        page.setModelId(7L);
        page.setTerminalType("pc");
        return page;
    }

    private static SysLcPageSourceMapper stubPageSourceMapper() {
        return (SysLcPageSourceMapper) Proxy.newProxyInstance(
                SysLcPageSourceMapper.class.getClassLoader(),
                new Class<?>[] {SysLcPageSourceMapper.class},
                (proxy, method, args) -> {
                    if (method.getName().startsWith("select")) {
                        if (List.class.isAssignableFrom(method.getReturnType())) {
                            return List.of(litePage());
                        }
                        return litePage();
                    }
                    return 0;
                });
    }

    private static SysLcPageRegistryMapper stubRegistryMapper() {
        SysLcPageRegistry route = new SysLcPageRegistry();
        route.setPageCode("demo_form");
        route.setRoutePath("/dynamic/123/demo_form");
        return (SysLcPageRegistryMapper) Proxy.newProxyInstance(
                SysLcPageRegistryMapper.class.getClassLoader(),
                new Class<?>[] {SysLcPageRegistryMapper.class},
                (proxy, method, args) -> {
                    if ("selectList".equals(method.getName())) {
                        return List.of(route);
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    private static SysCategoryTreeMapper stubCategoryTreeMapper() {
        SysCategoryTree root = new SysCategoryTree();
        root.setId(1000L);
        root.setNodeName("分类根");
        root.setParentId(0L);
        root.setCategoryType("lc_demo_category_id");
        SysCategoryTree optA = new SysCategoryTree();
        optA.setId(1001L);
        optA.setNodeName("选项A");
        optA.setParentId(1000L);
        optA.setCategoryType("lc_demo_category_id");
        SysCategoryTree optB = new SysCategoryTree();
        optB.setId(1002L);
        optB.setNodeName("选项B");
        optB.setParentId(1000L);
        optB.setCategoryType("lc_demo_category_id");
        return (SysCategoryTreeMapper) Proxy.newProxyInstance(
                SysCategoryTreeMapper.class.getClassLoader(),
                new Class<?>[] {SysCategoryTreeMapper.class},
                (proxy, method, args) -> {
                    if ("selectSysCategoryTreeList".equals(method.getName())) {
                        return List.of(root, optA, optB);
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    private static ISysLcModelService stubModelService() {
        SysLcModelTable table = new SysLcModelTable();
        table.setId(7L);
        table.setTableName("lc_demo");
        table.setTableComment("演示");
        SysLcModelColumn col = new SysLcModelColumn();
        col.setColumnName("title");
        col.setColumnComment("标题");
        col.setComponentType("input");
        col.setColumnType("VARCHAR(255)");
        SysLcModelColumn col2 = new SysLcModelColumn();
        col2.setColumnName("category_id");
        col2.setColumnComment("分类");
        col2.setComponentType("select");
        col2.setColumnType("BIGINT");
        col2.setRelate("sys_category_tree");
        col2.setRelateType("select");
        return (ISysLcModelService) Proxy.newProxyInstance(
                ISysLcModelService.class.getClassLoader(),
                new Class<?>[] {ISysLcModelService.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getModelTableById" -> table;
                    case "selectModelTableListWithParam" -> List.of(table);
                    case "selectModelColumnList" -> List.of(col, col2);
                    default -> {
                        Class<?> type = method.getReturnType();
                        if (type == int.class) {
                            yield 0;
                        }
                        if (List.class.isAssignableFrom(type)) {
                            yield List.of();
                        }
                        yield null;
                    }
                });
    }
}
