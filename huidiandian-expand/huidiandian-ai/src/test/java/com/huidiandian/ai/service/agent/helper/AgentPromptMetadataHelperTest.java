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
 * 预注入元数据：CLI 页面类 skill（一键编写/优化/静态转动态）追加白名单，其它 skill 原样返回。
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
        assertTrue(first.prompt().contains("以本清单为字段白名单"));
        assertTrue(first.prompt().contains("page_id=99"));
        assertTrue(first.prompt().contains("lc_demo"));
        assertTrue(first.prompt().contains("title(标题)"));
        assertTrue(first.prompt().contains("category_id(分类)"));
        assertTrue(!first.prompt().contains("title(标题):input:VARCHAR(255)"));
        assertTrue(!first.prompt().contains("[→sys_category_tree:select]"));
        assertTrue(first.prompt().contains("category_options:"));
        assertTrue(first.prompt().contains("lc_demo_category_id: 选项A="));
        assertTrue(first.prompt().contains("form_nav:"));
        assertTrue(first.prompt().contains("data_detail=/dynamic/lc_demo/demo_xqy"));
        assertTrue(first.prompt().contains("default_form=/dynamic/lc_demo/form"));
        assertTrue(first.prompt().contains("data_list=/dynamic/lc_demo/demo_list"));
        assertTrue(first.prompt().contains("default_list=/dynamic/lc_demo/list"));
        assertEquals("123", first.pageCategory());

        AgentPromptMetadataHelper.Enrichment second = helper.enrich(
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, "cfuqr1", 99L, "demo_0", first.prompt());
        int firstIdx = first.prompt().indexOf("【元数据已注入");
        int lastIdx = second.prompt().lastIndexOf("【元数据已注入");
        assertTrue(firstIdx >= 0 && firstIdx == lastIdx);
    }

    @Test
    void lightOptimizeSkipsWhitelistAndInjectsVueSource() {
        String prompt = AgentPromptMetadataHelper.LIGHT_OPTIMIZE_MARKER + " 把标题加粗\n【本次优化需求】把标题加粗";
        AgentPromptMetadataHelper.Enrichment result = helper.enrich(
                AgentPromptMetadataHelper.SKILL_PAGE_OPTIMIZE, "cfuqr1", 99L, "demo_0", prompt);
        assertTrue(result.prompt().startsWith(prompt));
        assertTrue(result.prompt().contains("【当前页面源码已注入"));
        assertTrue(result.prompt().contains("禁止 find/grep 全仓"));
        assertTrue(result.prompt().contains("vue_path=huidiandian-ui/src/views/pc/dynamic/123/demo_0.vue"));
        assertTrue(result.prompt().contains("【当前页面源码】"));
        assertTrue(result.prompt().contains("<div class=\"demo\">标题</div>"));
        assertTrue(!result.prompt().contains("【元数据已注入"));
        assertEquals("123", result.pageCategory());
        assertEquals("<template><div class=\"demo\">标题</div></template>", result.vueSource());
    }

    @Test
    void lightOptimizeUsesModelTableNameAsFolder() throws Exception {
        SysLcPageSource page = litePage();
        page.setModelTableName("lc_tzgg");
        setField(helper, "pageSourceMapper", stubPageSourceMapper(page));
        AgentPromptMetadataHelper.Enrichment result = helper.enrich(
                AgentPromptMetadataHelper.SKILL_PAGE_OPTIMIZE, "nlqp2t", 99L, "tzgggl_1626_0",
                AgentPromptMetadataHelper.LIGHT_OPTIMIZE_MARKER + " 卡片化");
        assertEquals("lc_tzgg", result.pageCategory());
        assertTrue(result.prompt().contains("vue_path=huidiandian-ui/src/views/pc/dynamic/lc_tzgg/demo_0.vue"));
    }

    @Test
    void fullOptimizeInjectsWhitelist() {
        AgentPromptMetadataHelper.Enrichment result = helper.enrich(
                AgentPromptMetadataHelper.SKILL_PAGE_OPTIMIZE, "cfuqr1", 99L, "demo_0", "增加状态筛选");
        assertTrue(result.prompt().contains("【元数据已注入"));
        assertEquals("123", result.pageCategory());
    }

    @Test
    void formNavFallsBackToDefaultFormAndListWhenNoCustomPage() throws Exception {
        setField(helper, "pageSourceMapper", stubPageSourceMapperWithoutDetail());
        AgentPromptMetadataHelper.Enrichment result = helper.enrich(
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, "cfuqr1", 99L, "demo_0", "需求：列表页");
        assertTrue(result.prompt().contains("form_nav:"));
        assertTrue(result.prompt().contains("data_detail=（无）"));
        assertTrue(result.prompt().contains("default_form=/dynamic/lc_demo/form"));
        assertTrue(result.prompt().contains("data_list=（无）"));
        assertTrue(result.prompt().contains("default_list=/dynamic/lc_demo/list"));
    }

    @Test
    void truncateWarnsMustRequeryColumns() {
        String truncated = AgentPromptMetadataHelper.truncate("abcdefghij", 5);
        assertTrue(truncated.startsWith("abcde"));
        assertTrue(truncated.contains("被截断的表必须补查 sys_lc_model_column"));
        assertTrue(truncated.contains("禁止臆造列名"));
        assertEquals("short", AgentPromptMetadataHelper.truncate("short", 100));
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
        page.setVueSource("<template><div class=\"demo\">标题</div></template>");
        return page;
    }

    private static SysLcPageSourceMapper stubPageSourceMapper() {
        return stubPageSourceMapper(litePage());
    }

    private static SysLcPageSourceMapper stubPageSourceMapper(SysLcPageSource page) {
        return (SysLcPageSourceMapper) Proxy.newProxyInstance(
                SysLcPageSourceMapper.class.getClassLoader(),
                new Class<?>[] {SysLcPageSourceMapper.class},
                (proxy, method, args) -> {
                    if ("selectList".equals(method.getName())) {
                        SysLcPageSource query = args != null && args.length > 0
                                ? (SysLcPageSource) args[0] : null;
                        if (query != null && query.getPageFunctionType() != null) {
                            if (Long.valueOf(2245L).equals(query.getPageFunctionType())) {
                                return List.of(listPage());
                            }
                            return List.of(detailPage());
                        }
                        return List.of(page);
                    }
                    if (method.getName().startsWith("select")) {
                        if (List.class.isAssignableFrom(method.getReturnType())) {
                            return List.of(page);
                        }
                        return page;
                    }
                    return 0;
                });
    }

    private static SysLcPageSourceMapper stubPageSourceMapperWithoutDetail() {
        return (SysLcPageSourceMapper) Proxy.newProxyInstance(
                SysLcPageSourceMapper.class.getClassLoader(),
                new Class<?>[] {SysLcPageSourceMapper.class},
                (proxy, method, args) -> {
                    if ("selectList".equals(method.getName())) {
                        return List.of();
                    }
                    if (method.getName().startsWith("select")) {
                        if (List.class.isAssignableFrom(method.getReturnType())) {
                            return List.of(litePage());
                        }
                        return litePage();
                    }
                    return 0;
                });
    }

    private static SysLcPageSource detailPage() {
        SysLcPageSource page = new SysLcPageSource();
        page.setId(88L);
        page.setPageCode("demo_xqy");
        page.setPageCategory(123L);
        page.setModelId(7L);
        page.setModelTableName("lc_demo");
        page.setTerminalType("pc");
        page.setPageFunctionType(2243L);
        return page;
    }

    private static SysLcPageSource listPage() {
        SysLcPageSource page = new SysLcPageSource();
        page.setId(89L);
        page.setPageCode("demo_list");
        page.setPageCategory(123L);
        page.setModelId(7L);
        page.setModelTableName("lc_demo");
        page.setTerminalType("pc");
        page.setPageFunctionType(2245L);
        return page;
    }

    private static SysLcPageRegistryMapper stubRegistryMapper() {
        SysLcPageRegistry route = new SysLcPageRegistry();
        route.setPageCode("demo_form");
        route.setRoutePath("/dynamic/123/demo_form");
        SysLcPageRegistry detailRoute = new SysLcPageRegistry();
        detailRoute.setPageCode("demo_xqy");
        detailRoute.setRoutePath("/dynamic/lc_demo/demo_xqy");
        SysLcPageRegistry listRoute = new SysLcPageRegistry();
        listRoute.setPageCode("demo_list");
        listRoute.setRoutePath("/dynamic/lc_demo/demo_list");
        return (SysLcPageRegistryMapper) Proxy.newProxyInstance(
                SysLcPageRegistryMapper.class.getClassLoader(),
                new Class<?>[] {SysLcPageRegistryMapper.class},
                (proxy, method, args) -> {
                    if ("selectList".equals(method.getName())) {
                        return List.of(route);
                    }
                    if ("selectByPageCode".equals(method.getName())) {
                        String pageCode = args != null && args.length > 0 ? String.valueOf(args[0]) : "";
                        if ("demo_xqy".equals(pageCode)) {
                            return detailRoute;
                        }
                        if ("demo_list".equals(pageCode)) {
                            return listRoute;
                        }
                        return null;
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
