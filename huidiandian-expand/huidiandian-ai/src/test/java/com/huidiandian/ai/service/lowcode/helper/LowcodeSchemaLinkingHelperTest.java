package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * W2 按需 Schema linking 单元测试。
 */
class LowcodeSchemaLinkingHelperTest {

    private final LowcodeSchemaLinkingHelper helper = new LowcodeSchemaLinkingHelper();

    @BeforeEach
    void injectModelService() throws Exception {
        ISysLcModelService stub = (ISysLcModelService) Proxy.newProxyInstance(
                ISysLcModelService.class.getClassLoader(),
                new Class<?>[] {ISysLcModelService.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("selectModelTableListWithParam".equals(name)) {
                        SysLcModelTable query = (SysLcModelTable) args[0];
                        if (query != null && "lc_progress".equals(query.getTableName())) {
                            SysLcModelTable table = new SysLcModelTable();
                            table.setId(1L);
                            table.setTableName("lc_progress");
                            table.setModuleName("进度");
                            return List.of(table);
                        }
                        return Collections.emptyList();
                    }
                    if ("selectModelColumnList".equals(name) && args[0] instanceof Long
                            && Long.valueOf(1L).equals(args[0])) {
                        SysLcModelColumn col = new SysLcModelColumn();
                        col.setColumnName("status");
                        col.setColumnComment("状态");
                        col.setColumnType("varchar");
                        col.setColumnCategory("business");
                        return List.of(col);
                    }
                    Class<?> rt = method.getReturnType();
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
                });
        Field field = LowcodeSchemaLinkingHelper.class.getDeclaredField("modelService");
        field.setAccessible(true);
        field.set(helper, stub);
    }

    @Test
    void collectSelectedTables_coversZonesComponentsSubTablesAndRoot() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "tableName": "lc_progress",
                  "zoneTableMappings": [{"tableName": "lc_task"}],
                  "components": [{"tableName": "lc_progress"}],
                  "nativeBlocks": [{"tableName": "lc_stat"}],
                  "subTables": [{"tableName": "lc_item"}],
                  "fieldMappings": [{"table": "lc_extra"}]
                }
                """);
        Set<String> tables = LowcodeSchemaLinkingHelper.collectSelectedTables(mapping);
        assertEquals(5, tables.size());
        assertTrue(tables.contains("lc_progress"));
        assertTrue(tables.contains("lc_task"));
        assertTrue(tables.contains("lc_stat"));
        assertTrue(tables.contains("lc_item"));
        assertTrue(tables.contains("lc_extra"));
    }

    @Test
    void replaceAppendixBBody_keepsHeaderAndFollowingAppendix() {
        String prompt = """
                前文
                ## 附录 B：物理字段白名单
                - **全量无关表(lc_noise)**：噪声[noise_col]
                ## 附录 C：其它
                后续
                """;
        String replaced = LowcodeSchemaLinkingHelper.replaceAppendixBBody(prompt,
                "- **进度(lc_progress)**：状态[status,varchar]\n");
        assertTrue(replaced.contains("- **进度(lc_progress)**：状态[status,varchar]"));
        assertFalse(replaced.contains("lc_noise"));
        assertTrue(replaced.contains("## 附录 C：其它"));
        assertTrue(replaced.contains("后续"));
    }

    @Test
    void narrowAppendixB_onlyIncludesSelectedTables() {
        JSONObject mapping = JSON.parseObject("""
                {"tableName":"lc_progress","components":[{"tableName":"lc_progress"}]}
                """);
        String prompt = """
                ## 附录 B：物理字段白名单
                - **噪声(lc_noise)**：噪声列[noise_col]
                ## 附录 C：结束
                """;
        String narrowed = helper.narrowAppendixB(prompt, mapping);
        assertTrue(narrowed.contains("lc_progress"));
        assertTrue(narrowed.contains("status"));
        assertFalse(narrowed.contains("lc_noise"));
        assertTrue(narrowed.contains("## 附录 C：结束"));
    }
}
