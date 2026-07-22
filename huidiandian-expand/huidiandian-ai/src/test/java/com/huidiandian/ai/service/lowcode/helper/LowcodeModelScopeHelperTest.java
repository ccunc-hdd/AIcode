package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 工作门户页（modelId 为空、pageCategory 有值）模型作用域解析测试。
 */
class LowcodeModelScopeHelperTest {

    private final LowcodeModelScopeHelper scopeHelper = new LowcodeModelScopeHelper();
    private final StubModelService stub = new StubModelService();

    @BeforeEach
    void injectModelService() throws Exception {
        Field field = LowcodeModelScopeHelper.class.getDeclaredField("modelService");
        field.setAccessible(true);
        field.set(scopeHelper, stub);
    }

    @Test
    void isCategoryPortalPage_whenModelIdNullAndPageCategorySet() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCategory(100L);
        assertTrue(scopeHelper.isCategoryPortalPage(source, null));
    }

    @Test
    void isCategoryPortalPage_falseWhenModelIdPresent() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelId(1L);
        source.setPageCategory(100L);
        assertFalse(scopeHelper.isCategoryPortalPage(source, null));
    }

    @Test
    void resolveEffectiveCategoryId_usesPageCategoryWhenModelIdEmpty() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCategory(100L);
        assertEquals(100L, scopeHelper.resolveEffectiveCategoryId(source, null));
    }

    @Test
    void resolveEffectiveCategoryId_usesModelCategoryWhenModelIdPresent() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelId(1L);
        source.setPageCategory(999L);
        assertEquals(100L, scopeHelper.resolveEffectiveCategoryId(source, null));
    }

    @Test
    void loadScopedModelTables_portalPageLoadsCategoryTablesOnly() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCategory(100L);
        List<SysLcModelTable> tables = scopeHelper.loadScopedModelTables(source, null);
        assertEquals(2, tables.size());
        assertEquals("lc_a", tables.get(0).getTableName());
        assertEquals("lc_b", tables.get(1).getTableName());
    }

    @Test
    void resolvePageCategoryId_fallsBackToVo() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setPageCategory("200");
        assertEquals(200L, scopeHelper.resolvePageCategoryId(null, vo));
    }

    private static final class StubModelService implements ISysLcModelService {
        @Override
        public SysLcModelTable getModelTableById(Long id) {
            if (Long.valueOf(1L).equals(id)) {
                SysLcModelTable table = new SysLcModelTable();
                table.setId(1L);
                table.setCategoryId(100L);
                table.setTableName("lc_single");
                return table;
            }
            return null;
        }

        @Override
        public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable query) {
            if (query.getCategoryId() != null && query.getCategoryId().equals(100L)) {
                SysLcModelTable a = new SysLcModelTable();
                a.setId(10L);
                a.setCategoryId(100L);
                a.setTableName("lc_a");
                a.setModuleName("表A");
                SysLcModelTable b = new SysLcModelTable();
                b.setId(11L);
                b.setCategoryId(100L);
                b.setTableName("lc_b");
                b.setModuleName("表B");
                return List.of(a, b);
            }
            SysLcModelTable other = new SysLcModelTable();
            other.setId(99L);
            other.setTableName("lc_other_cat");
            return List.of(other);
        }

        @Override
        public List<SysLcModelTable> selectModelTableList() {
            return selectModelTableListWithParam(new SysLcModelTable());
        }

        @Override
        public List<com.huidiandian.lowcode.domain.SysLcModelColumn> selectModelColumnList(Long tableId) {
            return List.of();
        }

        @Override
        public List<com.huidiandian.lowcode.domain.SysLcModelColumn> selectModelColumnListWithParam(
                com.huidiandian.lowcode.domain.SysLcModelColumn sysLcModelColumn) {
            return List.of();
        }

        @Override
        public SysLcModelTable getModelTableByTableName(String tableName) {
            return null;
        }

        @Override
        public com.huidiandian.lowcode.domain.SysLcModelColumn getModelColumnById(Long id) {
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
        public int insertModelColumn(com.huidiandian.lowcode.domain.SysLcModelColumn modelColumn) {
            return 0;
        }

        @Override
        public int updateModelColumn(com.huidiandian.lowcode.domain.SysLcModelColumn modelColumn) {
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
        public void updateModelColumnSort(List<com.huidiandian.lowcode.domain.SysLcModelColumn> columns) {
        }

        @Override
        public void initModelCategoryTree(SysLcModelTable modelTable,
                com.huidiandian.lowcode.domain.SysLcModelColumn modelColumn) {
        }

        @Override
        public void batchSaveModelColumn(List<com.huidiandian.lowcode.domain.SysLcModelColumn> columns) {
        }

        @Override
        public void syncTextOptionsFromCategoryTypeIfNeeded(String categoryType) {
        }

        @Override
        public com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo getRelatedFieldConfig(String tableName,
                String columnName) {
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
