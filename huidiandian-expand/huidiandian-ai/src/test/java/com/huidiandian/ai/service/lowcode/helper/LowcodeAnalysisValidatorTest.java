package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 步骤 1.1 fieldMappings 程序化校验与 UI 字段豁免测试。
 */
class LowcodeAnalysisValidatorTest {

    private final LowcodePageFieldHelper pageFieldHelper = new LowcodePageFieldHelper();
    private final LowcodeAnalysisValidator validator = new LowcodeAnalysisValidator();
    private final ConfigurableModelServiceStub modelServiceStub = new ConfigurableModelServiceStub();

    @BeforeEach
    void injectDependencies() throws Exception {
        injectField(validator, "pageFieldHelper", pageFieldHelper);

        LowcodeModelScopeHelper scopeHelper = new LowcodeModelScopeHelper();
        injectField(scopeHelper, "modelService", modelServiceStub);

        LowcodeModelTableRegistry registry = new LowcodeModelTableRegistry();
        injectField(registry, "modelService", modelServiceStub);
        injectField(registry, "modelScopeHelper", scopeHelper);

        injectField(pageFieldHelper, "modelTableRegistry", registry);
        injectField(pageFieldHelper, "modelService", modelServiceStub);
        injectField(pageFieldHelper, "portalTableResolver", new LowcodePortalTableResolver());
        injectField(pageFieldHelper, "modelScopeHelper", scopeHelper);

        injectField(validator, "pageContextHelper", new StubPageContextHelper());
    }

    private static void injectField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void isUiOnlyMappingPath_recognizesDateRangeAndStats() {
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("queryParams.apply_date_range"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("queryParams.apply_date_start"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("queryParams.apply_date_end"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("form.create_time_range"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("stageCard.count"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("queryParams.dateRange"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("stats.total"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("stageCounts.stage1"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("stageCounts.stage1_count"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("statsChart.person_count"));
        assertTrue(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("queryParams.date_range_start"));
        assertFalse(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("queryParams.status"));
        assertFalse(LowcodeFieldMappingScanUtil.isUiOnlyMappingPath("row.name"));
    }

    @Test
    void isInventedListRefPath_detectsLlmSemanticListPaths() {
        assertTrue(LowcodeFieldMappingScanUtil.isInventedListRefPath(
                "mockList." + Fixtures.INVENTED_COLUMN));
        assertTrue(LowcodeFieldMappingScanUtil.isInventedListRefPath(
                "itemList." + Fixtures.INVENTED_COLUMN));
        assertTrue(LowcodeFieldMappingScanUtil.isInventedListRefPath(
                "stageList." + Fixtures.INVENTED_COLUMN));
        assertFalse(LowcodeFieldMappingScanUtil.isInventedListRefPath(
                "row." + Fixtures.VALID_COLUMN));
        assertFalse(LowcodeFieldMappingScanUtil.isInventedListRefPath("queryParams.status"));
    }

    @Test
    void collectFieldMappingPaths_extractsVmodelAndTableProps() {
        String vue = """
                <template>
                  <el-input v-model="queryParams.status" />
                  <el-input v-model="form.title" />
                  <el-table-column prop="name" />
                  <el-table-column prop="id" />
                </template>
                """;
        var paths = LowcodeFieldMappingScanUtil.collectFieldMappingPaths(vue);
        assertTrue(paths.contains("queryParams.status"));
        assertTrue(paths.contains("form.title"));
        assertTrue(paths.contains("row.name"));
        assertFalse(paths.contains("row.id"));
    }

    @Test
    void isFieldMappingRatioError_detectsRatioFailureMessage() {
        assertTrue(validator.isFieldMappingRatioError(
                "- 字段映射中超过 25% 的物理列不存在（共 21/21 个）"));
        assertFalse(validator.isFieldMappingRatioError("- tabCount 不一致"));
    }

    @Test
    void normalizeFieldMappings_marksUiOnlyAsOkAndSkipsInRatio() {
        SysLcPageSource source = pageSourceWithMainTable();

        JSONObject mappingJson = mappingJsonWithTable(Fixtures.DEMO_TABLE);
        JSONArray fieldMappings = new JSONArray();
        fieldMappings.add(mappingItem("queryParams.apply_date_range", "apply_date_range", false, Fixtures.DEMO_TABLE));
        fieldMappings.add(mappingItem("row.name", "name", false, Fixtures.DEMO_TABLE));
        mappingJson.put("fieldMappings", fieldMappings);

        String vue = "<el-input v-model=\"queryParams.apply_date_range\" />"
                + "<el-table-column prop=\"name\" />";
        validator.normalizeFieldMappings(mappingJson, source, vue, null, null);

        JSONArray normalized = mappingJson.getJSONArray("fieldMappings");
        JSONObject dateRange = findByPath(normalized, "queryParams.apply_date_range");
        assertNotNull(dateRange);
        assertTrue(dateRange.getBoolean("ok"));
        assertTrue(dateRange.getBoolean("uiOnly"));

        JSONObject nameItem = findByPath(normalized, "row.name");
        assertNotNull(nameItem);
        assertFalse(nameItem.getBoolean("ok"));
    }

    @Test
    void normalizeFieldMappings_correctsFabricatedTableToRegisteredMain() {
        SysLcPageSource source = pageSourceWithMainTable();

        JSONObject mappingJson = mappingJsonWithTable(Fixtures.UNREGISTERED_TABLE);
        mappingJson.put("fieldMappings", new JSONArray());

        validator.normalizeFieldMappings(mappingJson, source, "", null, null);

        assertEquals(Fixtures.MAIN_TABLE, mappingJson.getString("tableName"));
    }

    @Test
    void enhanceSqlPromptForPhysicalTables_injectsRegisteredTables() {
        SysLcPageSource source = pageSourceWithMainTable();
        String prompt = pageFieldHelper.enhanceSqlPromptForPhysicalTables("base prompt", source, null);

        assertTrue(prompt.contains("sys_lc_model_table"));
        assertTrue(prompt.contains(Fixtures.MAIN_TABLE));
        assertTrue(prompt.contains(Fixtures.mainTableLabel()));
        assertTrue(prompt.contains("自行拼接英文语义表名"));
    }

    @Test
    void enhanceSqlPromptForPortalWorkbench_forbidsCurrentStageAndUsesScalarSubqueries() {
        SysLcPageSource source = pageSourceWithMainTable();
        String vue = portalWorkbenchVue(Fixtures.STAGE_BASIC, Fixtures.MAIN_TABLE,
                Fixtures.STAGE_ONE, Fixtures.SUB_TABLE);
        String prompt = pageFieldHelper.enhanceSqlPromptForPortalWorkbench("base", vue, source, null);

        assertTrue(prompt.contains("current_stage"));
        assertTrue(prompt.contains("绝对禁止"));
        assertTrue(prompt.contains("AS " + Fixtures.STAGE_BASIC));
        assertTrue(prompt.contains("AS " + Fixtures.STAGE_ONE));
        assertTrue(prompt.contains("FROM " + Fixtures.MAIN_TABLE));
        assertTrue(prompt.contains("FROM " + Fixtures.SUB_TABLE));
        assertTrue(prompt.contains("禁止 `stage1Count`"));
    }

    @Test
    void extractPortalStageTableMap_readsStageBlocks() {
        String vue = portalWorkbenchVue(Fixtures.STAGE_BASIC, Fixtures.STAGE_TABLE_A,
                Fixtures.STAGE_ONE, Fixtures.STAGE_TABLE_B);
        var map = LowcodeVueTextUtil.extractPortalStageTableMap(vue);
        assertTrue(map.containsKey(Fixtures.STAGE_BASIC));
        assertTrue(map.containsKey(Fixtures.STAGE_ONE));
        assertEquals(Fixtures.STAGE_TABLE_A, map.get(Fixtures.STAGE_BASIC));
        assertEquals(Fixtures.STAGE_TABLE_B, map.get(Fixtures.STAGE_ONE));
    }

    @Test
    void normalizeFieldMappings_apiFirstDiscardsInvalidLlmPaths() {
        SysLcPageSource source = pageSourceWithMainTable();
        source.setVueSource("");

        JSONObject mappingJson = mappingJsonWithTable(Fixtures.MAIN_TABLE);
        JSONArray fieldMappings = new JSONArray();
        fieldMappings.add(mappingItem("row." + Fixtures.INVENTED_COLUMN, Fixtures.INVENTED_COLUMN, false,
                Fixtures.MAIN_TABLE));
        fieldMappings.add(mappingItem("row." + Fixtures.VALID_COLUMN, Fixtures.VALID_COLUMN, true,
                Fixtures.MAIN_TABLE));
        mappingJson.put("fieldMappings", fieldMappings);

        validator.normalizeFieldMappings(mappingJson, source, "", null, null);

        JSONArray normalized = mappingJson.getJSONArray("fieldMappings");
        assertNotNull(findByPath(normalized, "row." + Fixtures.VALID_COLUMN));
        assertTrue(findByPath(normalized, "row." + Fixtures.VALID_COLUMN).getBoolean("ok"));
        assertNull(findByPath(normalized, "row." + Fixtures.INVENTED_COLUMN));
        assertTrue(normalized.size() >= 1);
    }

    @Test
    void normalizeFieldMappings_portalDiscardsInventedLlmPaths() {
        SysLcPageSource source = portalPageSource();
        String vue = portalWorkbenchVue(Fixtures.STAGE_BASIC, Fixtures.MAIN_TABLE, null, null);

        JSONObject mappingJson = mappingJsonWithTable(Fixtures.MAIN_TABLE);
        JSONArray fieldMappings = new JSONArray();
        fieldMappings.add(mappingItem("stageCounts.stage1_count", "stage1_count", false, Fixtures.MAIN_TABLE));
        fieldMappings.add(mappingItem("mockList." + Fixtures.INVENTED_COLUMN, Fixtures.INVENTED_COLUMN, false,
                Fixtures.MAIN_TABLE));
        fieldMappings.add(mappingItem("row." + Fixtures.VALID_COLUMN, Fixtures.VALID_COLUMN, true,
                Fixtures.MAIN_TABLE));
        mappingJson.put("fieldMappings", fieldMappings);

        validator.normalizeFieldMappings(mappingJson, source, vue, null, null);

        JSONArray normalized = mappingJson.getJSONArray("fieldMappings");
        assertNull(findByPath(normalized, "mockList." + Fixtures.INVENTED_COLUMN));
        JSONObject stageCount = findByPath(normalized, "stageCounts.stage1_count");
        if (stageCount != null) {
            assertTrue(stageCount.getBoolean("uiOnly"));
            assertTrue(stageCount.getBoolean("ok"));
        }
        assertNotNull(findByPath(normalized, "row." + Fixtures.VALID_COLUMN));
    }

    @Test
    void parseAppendixBColumnNames_extractsPhysicalColumns() {
        String prompt = appendixBPrompt(Fixtures.APPENDIX_TABLE, Fixtures.VALID_COLUMN, Fixtures.STATUS_COLUMN);
        Set<String> cols = LowcodeAppendixBColumnParser.parseColumnNames(prompt);
        assertTrue(cols.contains(Fixtures.VALID_COLUMN));
        assertTrue(cols.contains(Fixtures.STATUS_COLUMN));
    }

    private static SysLcPageSource pageSourceWithMainTable() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCategory(Fixtures.CATEGORY_ID);
        source.setModelTableName(Fixtures.MAIN_TABLE);
        return source;
    }

    private static SysLcPageSource portalPageSource() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageCategory(Fixtures.CATEGORY_ID);
        return source;
    }

    private static JSONObject mappingJsonWithTable(String tableName) {
        JSONObject mappingJson = new JSONObject();
        mappingJson.put("tableName", tableName);
        return mappingJson;
    }

    private static JSONObject mappingItem(String path, String physical, boolean ok, String table) {
        JSONObject item = new JSONObject();
        item.put("path", path);
        item.put("physical", physical);
        item.put("table", table);
        item.put("ok", ok);
        return item;
    }

    private static JSONObject findByPath(JSONArray array, String path) {
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (path.equals(item.getString("path"))) {
                return item;
            }
        }
        return null;
    }

    private static String portalWorkbenchVue(String stageBasic, String tableBasic, String stageOne, String tableOne) {
        StringBuilder vue = new StringBuilder();
        vue.append("<div data-lc-id=\"portal_workbench\">");
        vue.append("<div class=\"stage-nav-cards\"></div>");
        vue.append("<div v-if=\"activeStage === '").append(stageBasic).append("'\">");
        vue.append("<div data-lc-table=\"").append(tableBasic).append("\"></div></div>");
        if (stageOne != null && tableOne != null) {
            vue.append("<div v-if=\"activeStage === '").append(stageOne).append("'\">");
            vue.append("<div data-lc-table=\"").append(tableOne).append("\"></div></div>");
            vue.append("<div v-if=\"activeStage === 'stats'\">stats</div>");
        }
        vue.append("</div>");
        return vue.toString();
    }

    private static String appendixBPrompt(String tableName, String... columns) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 附录 B：数据库表结构\n");
        sb.append("- **测试模块(").append(tableName).append(")**：");
        for (int i = 0; i < columns.length; i++) {
            if (i > 0) {
                sb.append("、");
            }
            sb.append("字段").append(i + 1).append("[").append(columns[i]);
            if (i == columns.length - 1 && columns[i].equals(Fixtures.STATUS_COLUMN)) {
                sb.append(",varchar");
            }
            sb.append("]");
        }
        sb.append("\n## 附录 C：现有 Vue 源文件\n");
        return sb.toString();
    }

    /** 测试用常量，避免散落业务表名/列名硬编码。 */
    private static final class Fixtures {
        static final Long CATEGORY_ID = 100L;
        static final Long MAIN_TABLE_ID = 1L;
        static final Long SUB_TABLE_ID = 2L;
        static final String MAIN_TABLE = "lc_main";
        static final String SUB_TABLE = "lc_sub";
        static final String DEMO_TABLE = "lc_demo";
        static final String UNREGISTERED_TABLE = "lc_fabricated";
        static final String STAGE_TABLE_A = "lc_stage_a";
        static final String STAGE_TABLE_B = "lc_stage_b";
        static final String APPENDIX_TABLE = "lc_appendix";
        static final String MAIN_MODULE = "主模块";
        static final String SUB_MODULE = "子模块";
        static final String VALID_COLUMN = "col_alpha";
        static final String STATUS_COLUMN = "col_status";
        static final String INVENTED_COLUMN = "fabricated_name";
        static final String STAGE_BASIC = "basic";
        static final String STAGE_ONE = "stage1";

        static String mainTableLabel() {
            return MAIN_MODULE + "(" + MAIN_TABLE + ")";
        }
    }

    private static final class StubPageContextHelper extends LowcodePageContextHelper {
        @Override
        public String resolvePageTypeCode(SysLcPageSource source, String originalSource) {
            return "classic_list";
        }
    }

    /**
     * 可配置模型服务桩：按查询条件返回 Fixtures 中声明的表/列，不写死业务域数据。
     */
    private static final class ConfigurableModelServiceStub implements ISysLcModelService {

        @Override
        public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable query) {
            if (query != null && Fixtures.CATEGORY_ID.equals(query.getCategoryId())) {
                return List.of(mainTable(), subTable());
            }
            if (query != null && Fixtures.MAIN_TABLE.equals(query.getTableName())) {
                return List.of(mainTable());
            }
            if (query != null && Fixtures.SUB_TABLE.equals(query.getTableName())) {
                return List.of(subTable());
            }
            return List.of(mainTable(), subTable());
        }

        @Override
        public List<SysLcModelTable> selectModelTableList() {
            return selectModelTableListWithParam(new SysLcModelTable());
        }

        @Override
        public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
            if (Fixtures.MAIN_TABLE_ID.equals(tableId)) {
                return List.of(idColumn(), listColumn(Fixtures.VALID_COLUMN, true, true));
            }
            return List.of(idColumn());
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

        private static SysLcModelTable mainTable() {
            SysLcModelTable table = new SysLcModelTable();
            table.setId(Fixtures.MAIN_TABLE_ID);
            table.setCategoryId(Fixtures.CATEGORY_ID);
            table.setTableName(Fixtures.MAIN_TABLE);
            table.setModuleName(Fixtures.MAIN_MODULE);
            return table;
        }

        private static SysLcModelTable subTable() {
            SysLcModelTable table = new SysLcModelTable();
            table.setId(Fixtures.SUB_TABLE_ID);
            table.setCategoryId(Fixtures.CATEGORY_ID);
            table.setTableName(Fixtures.SUB_TABLE);
            table.setModuleName(Fixtures.SUB_MODULE);
            return table;
        }

        private static SysLcModelColumn idColumn() {
            SysLcModelColumn column = new SysLcModelColumn();
            column.setColumnName("id");
            return column;
        }

        private static SysLcModelColumn listColumn(String name, boolean list, boolean query) {
            SysLcModelColumn column = new SysLcModelColumn();
            column.setColumnName(name);
            if (list) {
                column.setIsList(1);
            }
            if (query) {
                column.setIsQuery(1);
            }
            return column;
        }
    }
}
