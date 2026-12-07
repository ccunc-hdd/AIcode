package com.huidiandian.lowcode.service.impl.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 回归：资源分配业务模型随套件打包时，分配表只出建表 DDL、接口与页面按配置自动携带。
 */
class SuitePackerResourceAllocTest {

    @Test
    void appendResourceAllocTableDdls_dumpsRenamedCreateTableWithoutBusinessRows() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        Map<String, Object> createMap = new HashMap<>();
        createMap.put("Create Table",
                "CREATE TABLE `lc_kcxx_alloc` (\n  `id` bigint NOT NULL,\n  `use_duration` int NULL\n) ENGINE = InnoDB");
        when(jdbcTemplate.queryForMap("SHOW CREATE TABLE `lc_kcxx_alloc`")).thenReturn(createMap);

        Map<String, String> mapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        mapping.put("lc_kcxx", "lc_kcxx_demo");

        Map<String, Object> config = new HashMap<>();
        config.put("main_alloc_table", "lc_kcxx_alloc");
        config.put("sub_alloc_table", null);

        StringBuilder ddl = new StringBuilder("-- 应用套件物理建表脚本\n\n");
        ReflectionTestUtils.invokeMethod(packer(jdbcTemplate), "appendResourceAllocTableDdls", ddl,
                Collections.singletonList(config), mapping);

        String sql = ddl.toString();
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `lc_kcxx_demo_alloc`"), sql);
        assertFalse(sql.toUpperCase().contains("INSERT"), sql);
    }

    @Test
    void appendResourceAllocTableDdls_skipsMissingTable() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForMap("SHOW CREATE TABLE `lc_kcxx_alloc`"))
                .thenThrow(new RuntimeException("Table 'lc_kcxx_alloc' doesn't exist"));

        Map<String, Object> config = new HashMap<>();
        config.put("main_alloc_table", "lc_kcxx_alloc");

        StringBuilder ddl = new StringBuilder();
        ReflectionTestUtils.invokeMethod(packer(jdbcTemplate), "appendResourceAllocTableDdls", ddl,
                Collections.singletonList(config), new HashMap<String, String>());

        assertEquals("", ddl.toString());
    }

    @Test
    void appendResourceAllocTableDdls_leavesDdlUntouchedWithoutResourceAllocConfig() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        Map<String, String> mapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        mapping.put("lc_kcxx", "lc_kcxx_demo");

        StringBuilder ddl = new StringBuilder("-- 应用套件物理建表脚本\n\nCREATE TABLE IF NOT EXISTS `lc_kcxx_demo` (\n  `id` bigint NOT NULL\n);\n\n");
        String before = ddl.toString();
        ReflectionTestUtils.invokeMethod(packer(jdbcTemplate), "appendResourceAllocTableDdls", ddl,
                new ArrayList<Map<String, Object>>(), mapping);

        assertEquals(before, ddl.toString());
    }

    @Test
    void collectResourceAllocDataServices_takesOnlyServicesOfOwnConfig() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        Map<String, Object> ownService = serviceRow(1L, "api_ra_123_stat");
        Map<String, Object> otherConfigService = serviceRow(2L, "api_ra_1234_stat");
        when(jdbcTemplate.queryForList(anyString(), ArgumentMatchers.<Object>any()))
                .thenReturn(Arrays.asList(ownService, otherConfigService));

        List<SysLcDataService> dataServices = new ArrayList<>();
        ReflectionTestUtils.invokeMethod(packer(jdbcTemplate), "collectResourceAllocDataServices",
                Collections.singletonList(123L), dataServices, new HashSet<Long>());

        assertEquals(1, dataServices.size());
        assertEquals("api_ra_123_stat", dataServices.get(0).getCode());
    }

    @Test
    void collectResourceAllocPages_forcesGeneratedPagesAcrossTerminals() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        Map<String, Object> pcPage = pageRow(11L, "zyfp_gzt_123", "pc");
        Map<String, Object> mobilePage = pageRow(12L, "zyfp_gzt_123", "mobile");
        when(jdbcTemplate.queryForList(contains("page_code IN"), ArgumentMatchers.<Object>any(),
                ArgumentMatchers.<Object>any(), ArgumentMatchers.<Object>any(), ArgumentMatchers.<Object>any()))
                .thenReturn(Arrays.asList(pcPage, mobilePage));

        Map<String, Object> config = new HashMap<>();
        config.put("id", 123L);
        List<SysLcPageSource> pages = new ArrayList<>();
        Set<Long> mandatory = ReflectionTestUtils.invokeMethod(packer(jdbcTemplate), "collectResourceAllocPages",
                Collections.singletonList(config), pages);

        assertNotNull(mandatory);
        assertEquals(2, mandatory.size());
        assertTrue(mandatory.contains(11L));
        assertTrue(mandatory.contains(12L));
        assertEquals(2, pages.size());
        assertEquals("mobile", pages.get(1).getTerminalType());
        assertEquals(Long.valueOf(100L), pages.get(0).getModelId());
    }

    private SuitePacker packer(JdbcTemplate jdbcTemplate) {
        SuitePacker packer = new SuitePacker();
        ReflectionTestUtils.setField(packer, "jdbcTemplate", jdbcTemplate);
        return packer;
    }

    private Map<String, Object> serviceRow(Long id, String code) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("code", code);
        row.put("type", "2");
        row.put("custom_sql", "SELECT COUNT(*) FROM `lc_kcxx_alloc`");
        return row;
    }

    private Map<String, Object> pageRow(Long id, String pageCode, String terminalType) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("page_code", pageCode);
        row.put("terminal_type", terminalType);
        row.put("model_id", 100L);
        row.put("status", "0");
        return row;
    }
}
