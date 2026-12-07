package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * API 优先生成（0a）步骤 1.1 Prompt 增强测试。
 */
class LowcodePageFieldHelperApiFirstTest {

    private final LowcodePageFieldHelper pageFieldHelper = new LowcodePageFieldHelper();

    @BeforeEach
    void injectDependencies() throws Exception {
        StubModelService stub = new StubModelService();
        LowcodeModelTableRegistry registry = new LowcodeModelTableRegistry();
        Field registryModelField = LowcodeModelTableRegistry.class.getDeclaredField("modelService");
        registryModelField.setAccessible(true);
        registryModelField.set(registry, stub);

        Field registryField = LowcodePageFieldHelper.class.getDeclaredField("modelTableRegistry");
        registryField.setAccessible(true);
        registryField.set(pageFieldHelper, registry);

        Field modelField = LowcodePageFieldHelper.class.getDeclaredField("modelService");
        modelField.setAccessible(true);
        modelField.set(pageFieldHelper, stub);

        LowcodeModelScopeHelper scopeHelper = new LowcodeModelScopeHelper();
        Field scopeModelField = LowcodeModelScopeHelper.class.getDeclaredField("modelService");
        scopeModelField.setAccessible(true);
        scopeModelField.set(scopeHelper, stub);

        Field scopeField = LowcodePageFieldHelper.class.getDeclaredField("modelScopeHelper");
        scopeField.setAccessible(true);
        scopeField.set(pageFieldHelper, scopeHelper);
    }

    @Test
    void enhanceAnalysisPromptForPhysicalPage_injectsWhitelistWhenVueEmpty() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_dyfz");

        String prompt = """
                ## 附录 B：数据库表结构
                - **党员发展(lc_dyfz)**：申请人[sqrxm,varchar]、状态[sqzt,varchar]
                ## 附录 C：现有 Vue 源文件
                """;

        String enhanced = pageFieldHelper.enhanceAnalysisPromptForPhysicalPage(prompt, source, null, null);

        assertTrue(enhanced.contains("可用物理字段"));
        assertTrue(enhanced.contains("sqrxm"));
        assertTrue(enhanced.contains("API 优先生成"));
        assertFalse(enhanced.contains("平台预扫描：主列表"));
    }

    @Test
    void buildFieldMappings_apiFirstUsesModelColumnNames() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_dyfz");

        var mappings = pageFieldHelper.buildFieldMappings(source, "", null, null);

        assertTrue(mappings.size() >= 4);
        assertTrue(findPath(mappings, "row.sqrxm"));
        assertTrue(findPath(mappings, "queryParams.sqzt"));
        assertTrue(findPath(mappings, "form.sqrxm"));
    }

    @Test
    void buildFieldMappings_portalPageLoadsAllCategoryTables() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCategory(100L);

        var mappings = pageFieldHelper.buildFieldMappings(source, "", null, null);

        assertTrue(findMappingTable(mappings, "row.col_a", "lc_a"));
        assertTrue(findMappingTable(mappings, "row.col_b", "lc_b"));
    }

    private boolean findMappingTable(com.alibaba.fastjson2.JSONArray array, String path, String table) {
        for (int i = 0; i < array.size(); i++) {
            com.alibaba.fastjson2.JSONObject item = array.getJSONObject(i);
            if (path.equals(item.getString("path")) && table.equals(item.getString("table"))) {
                return true;
            }
        }
        return false;
    }

    private boolean findPath(com.alibaba.fastjson2.JSONArray array, String path) {
        for (int i = 0; i < array.size(); i++) {
            if (path.equals(array.getJSONObject(i).getString("path"))) {
                return true;
            }
        }
        return false;
    }

    private static final class StubModelService implements ISysLcModelService {
        @Override
        public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable) {
            if (sysLcModelTable != null && Long.valueOf(100L).equals(sysLcModelTable.getCategoryId())) {
                SysLcModelTable a = new SysLcModelTable();
                a.setId(10L);
                a.setCategoryId(100L);
                a.setTableName("lc_a");
                SysLcModelTable b = new SysLcModelTable();
                b.setId(11L);
                b.setCategoryId(100L);
                b.setTableName("lc_b");
                return List.of(a, b);
            }
            SysLcModelTable table = new SysLcModelTable();
            table.setId(1L);
            table.setTableName("lc_dyfz");
            table.setModuleName("党员发展");
            return List.of(table);
        }

        @Override
        public List<SysLcModelTable> selectModelTableList() {
            return selectModelTableListWithParam(new SysLcModelTable());
        }

        @Override
        public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
            if (Long.valueOf(10L).equals(tableId)) {
                SysLcModelColumn colA = new SysLcModelColumn();
                colA.setColumnName("col_a");
                colA.setIsList(1);
                return List.of(colA);
            }
            if (Long.valueOf(11L).equals(tableId)) {
                SysLcModelColumn colB = new SysLcModelColumn();
                colB.setColumnName("col_b");
                colB.setIsList(1);
                return List.of(colB);
            }
            SysLcModelColumn sqrxm = new SysLcModelColumn();
            sqrxm.setColumnName("sqrxm");
            sqrxm.setIsList(1);
            sqrxm.setIsQuery(1);
            sqrxm.setIsEdit(1);
            SysLcModelColumn sqzt = new SysLcModelColumn();
            sqzt.setColumnName("sqzt");
            sqzt.setIsList(1);
            sqzt.setIsQuery(1);
            return List.of(sqrxm, sqzt);
        }

        @Override
        public List<SysLcModelColumn> selectModelColumnListWithParam(SysLcModelColumn sysLcModelColumn) {
            return List.of();
        }

        @Override
        public SysLcModelTable getModelTableByTableName(String tableName) {
            return null;
        }

        @Override
        public SysLcModelTable getModelTableById(Long id) {
            return null;
        }

        @Override
        public SysLcModelColumn getModelColumnById(Long id) {
            return null;
        }

        @Override
        public int insertModelTable(SysLcModelTable modelTable) {
            return 0;
        }

        @Override
        public int updateModelTable(SysLcModelTable modelTable) {
            return 0;
        }

        @Override
        public int insertModelColumn(SysLcModelColumn modelColumn) {
            return 0;
        }

        @Override
        public int updateModelColumn(SysLcModelColumn modelColumn) {
            return 0;
        }

        @Override
        public int deleteModelTableById(Long id) {
            return 0;
        }

        @Override
        public int deleteModelColumnById(Long id) {
            return 0;
        }

        @Override
        public void updateModelColumnSort(List<SysLcModelColumn> columns) {
        }

        @Override
        public void initModelCategoryTree(SysLcModelTable modelTable, SysLcModelColumn modelColumn) {
        }

        @Override
        public void batchSaveModelColumn(List<SysLcModelColumn> columns) {
        }

        @Override
        public void syncTextOptionsFromCategoryTypeIfNeeded(String categoryType) {
        }

        @Override
        public SysLcRelatedFieldConfigVo getRelatedFieldConfig(String tableName, String columnName) {
            return null;
        }

        @Override
        public int countByCategoryId(Long categoryId) {
            return 0;
        }

        @Override
        public void executeCreateTableDdl(String tableName, String tableComment) {
        }

        @Override
        public void executeAddColumnDdl(String tableName, String columnName, String columnType, String columnComment) {
        }

        @Override
        public List<com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo> selectBusinessColumnSimpleList(String tableName) {
            return List.of();
        }
    }
}
