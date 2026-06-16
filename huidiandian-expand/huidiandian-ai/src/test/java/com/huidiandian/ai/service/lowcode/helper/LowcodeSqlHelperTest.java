package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcRelatedFieldConfigVo;
import com.huidiandian.lowcode.service.ISysLcModelService;

class LowcodeSqlHelperTest {

    private final LowcodeSqlHelper sqlHelper = new LowcodeSqlHelper();
    private final LowcodeModelTableRegistry modelTableRegistry = new LowcodeModelTableRegistry();

    @BeforeEach
    void injectDependencies() throws Exception {
        StubModelService stub = new StubModelService();
        Field registryModelField = LowcodeModelTableRegistry.class.getDeclaredField("modelService");
        registryModelField.setAccessible(true);
        registryModelField.set(modelTableRegistry, stub);

        Field scopeHelperField = LowcodeModelTableRegistry.class.getDeclaredField("modelScopeHelper");
        scopeHelperField.setAccessible(true);
        scopeHelperField.set(modelTableRegistry, new LowcodeModelScopeHelper() {
            @Override
            public java.util.List<SysLcModelTable> loadScopedModelTables(SysLcPageSource source, com.huidiandian.ai.domain.vo.AgentConvertReqVo vo) {
                return stub.selectModelTableListWithParam(null);
            }
        });

        Field registryField = LowcodeSqlHelper.class.getDeclaredField("modelTableRegistry");
        registryField.setAccessible(true);
        registryField.set(sqlHelper, modelTableRegistry);

        Field resolverField = LowcodeSqlHelper.class.getDeclaredField("portalTableResolver");
        resolverField.setAccessible(true);
        resolverField.set(sqlHelper, new LowcodePortalTableResolver());
    }

    @Test
    void sanitizePortalStageCountSql_stripsInventedSemanticColumns() {
        String sql = "SELECT COALESCE((SELECT COUNT(1) FROM lc_ryxx t WHERE t.del_flag = '0'), 0) AS basic, "
                + "COALESCE((SELECT COUNT(1) FROM lc_rdsqgl t WHERE t.del_flag = '0'), 0) AS stage1, "
                + "COALESCE((SELECT COUNT(1) FROM lc_ryxx t WHERE t.del_flag = '0' "
                + "AND t.ryxx_jiji_fenzi_queren_shijian IS NOT NULL), 0) AS stage2, "
                + "COALESCE((SELECT COUNT(1) FROM lc_ryxx t WHERE t.del_flag = '0' "
                + "AND t.ryxx_fazhan_duixiang_queren_shijian IS NOT NULL), 0) AS stage3";

        String fixed = sqlHelper.sanitizePortalStageCountSql(sql);

        assertTrue(!fixed.contains("ryxx_jiji_fenzi_queren_shijian"));
        assertTrue(!fixed.contains("ryxx_fazhan_duixiang_queren_shijian"));
        assertTrue(fixed.contains("AS stage2"));
        assertTrue(fixed.contains("FROM lc_ryxx t WHERE t.del_flag = '0'), 0) AS stage3"));
    }

    @Test
    void autoFixSql_sanitizesPortalStageCountBeforeColumnValidation() {
        SysLcPageSource source = sourceWithRyxx();
        String sql = "SELECT COALESCE((SELECT COUNT(1) FROM lc_ryxx t WHERE t.del_flag = '0' "
                + "AND t.ryxx_jiji_fenzi_queren_shijian IS NOT NULL), 0) AS stage2";

        String fixed = sqlHelper.autoFixSql(sql, source);

        assertTrue(!fixed.contains("ryxx_jiji_fenzi_queren_shijian"));
        assertTrue(fixed.contains("t.del_flag = '0'"));
    }

    @Test
    void autoFixSql_resolvesInventedTableNames() {
        SysLcPageSource source = sourceWithRyxx();
        String sql = "SELECT COALESCE((SELECT COUNT(1) FROM lc_application t WHERE t.del_flag = '0'), 0) AS stage1";
        String fixed = sqlHelper.autoFixSql(sql, source);
        assertTrue(fixed.contains("FROM lc_rdsqgl t"));
    }

    private SysLcPageSource sourceWithRyxx() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_ryxx");
        return source;
    }

    @Test
    void validateSql_rejectsColumnNotInModelMetadata() {
        SysLcPageSource source = sourceWithRyxx();

        String sql = "SELECT t.update_by AS deptName, t.del_flag AS stage, COALESCE(COUNT(1), 0) AS count "
                + "FROM lc_ryxx t WHERE t.del_flag = '0' GROUP BY t.update_by, t.del_flag";
        String result = sqlHelper.validateSql(sql, source);

        assertNotNull(result);
        assertTrue(result.contains("物理列校验失败"));
        assertTrue(result.contains("update_by"));
        assertTrue(result.contains("sys_lc_model_column"));
    }

    @Test
    void validateSql_withCustomAliasAndSubquery_success() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_nrmx");

        String sql = "SELECT mx.id AS id, mx.title AS title, mx.category_id AS category_id, mx.update_time AS update_time, mx.attachment AS attachment "
                + "FROM lc_nrmx mx WHERE mx.del_flag = '0' AND ( :nrfb_id IS NULL OR :nrfb_id = '' OR mx.id IN "
                + "(SELECT t.related_nrmx FROM lc_nrfb t WHERE t.id = :nrfb_id) ) ORDER BY mx.update_time DESC";

        String result = sqlHelper.validateSql(sql, source);

        if (result != null) {
            assertTrue(!result.contains("物理列校验失败"), "Should not throw physical column validation error for subquery alias: " + result);
        }
    }

    @Test
    void extractSqlTableNames_collectsFromJoinAndUpdate() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("extractSqlTableNames", String.class);
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        Set<String> tables = (Set<String>) method.invoke(sqlHelper,
                "SELECT t.id FROM lc_ryxx t LEFT JOIN sys_dept d ON d.dept_id = t.dept_id");

        assertEquals(2, tables.size());
        assertTrue(tables.contains("lc_ryxx"));
        assertTrue(tables.contains("sys_dept"));
    }

    @Test
    void extractDbErrorMessage_prefersSqlExceptionRootCause() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("extractDbErrorMessage", Exception.class);
        method.setAccessible(true);

        Exception wrapped = new org.springframework.jdbc.BadSqlGrammarException("task",
                "EXPLAIN SELECT 1 FROM lc_person t",
                new java.sql.SQLSyntaxErrorException("Table 'db.lc_person' doesn't exist"));

        String message = (String) method.invoke(sqlHelper, wrapped);
        assertTrue(message.contains("doesn't exist"));
    }

    @Test
    void buildValidationErrorMessage_addsHintForMissingTable() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("buildValidationErrorMessage", String.class, String.class);
        method.setAccessible(true);

        String message = (String) method.invoke(sqlHelper,
                "Table 'db.lc_person' doesn't exist",
                "SELECT 1 FROM lc_person t");

        assertTrue(message.contains("doesn't exist"));
        assertTrue(message.contains("禁止自行拼接英文表名"));
    }

    @Test
    void prepareExplainSql_replacesDatetimePlaceholdersWithValidDatetimeString() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("prepareExplainSql", String.class);
        method.setAccessible(true);

        String sql = "SELECT * FROM t WHERE t.create_time >= :create_time_start AND t.create_time <= :create_time_end AND t.title = :title";
        String prepared = (String) method.invoke(sqlHelper, sql);

        assertEquals("SELECT * FROM t WHERE t.create_time >= '2000-01-01 00:00:00' AND t.create_time <= '2000-01-01 00:00:00' AND t.title = ''", prepared);
    }

    @Test
    void extractSqls_splitsWriteSqlBlockByServiceAndSemicolon() {
        String sqlBlock = """
                <sql_block>
                -- service: api_stats_nrfb_overview
                -- type: stats
                -- description: 内容发布指标
                SELECT COUNT(CASE WHEN t.nrfb_shenhe_zhuangtai = '草稿' THEN 1 END) AS draftCount,
                       COUNT(CASE WHEN t.nrfb_shenhe_zhuangtai = '待审核' THEN 1 END) AS pendingCount
                FROM lc_nrfb t
                WHERE t.del_flag = '0';

                -- service: api_chart_nrfb_lanmu
                -- type: chart
                -- description: 按内容栏目统计发布量
                SELECT t.nrfb_lanmu AS lanmu, COUNT(*) AS count
                FROM lc_nrfb t
                WHERE t.del_flag = '0'
                GROUP BY t.nrfb_lanmu
                ORDER BY count DESC;
                </sql_block>
                """;

        List<String> sqls = sqlHelper.extractSqls(sqlBlock);

        assertEquals(2, sqls.size());
        assertTrue(sqls.get(0).startsWith("SELECT COUNT(CASE"));
        assertTrue(sqls.get(0).contains("AS draftCount"));
        assertTrue(sqls.get(1).startsWith("SELECT t.nrfb_lanmu"));
        assertTrue(sqls.get(1).contains("GROUP BY t.nrfb_lanmu"));
        assertTrue(!sqls.get(0).contains("api_chart_nrfb_lanmu"));
        assertTrue(!sqls.get(0).endsWith(";"));
        assertTrue(!sqls.get(1).endsWith(";"));
    }

    private static final class StubModelService implements ISysLcModelService {
        @Override
        public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable) {
            SysLcModelTable ryxx = new SysLcModelTable();
            ryxx.setId(1L);
            ryxx.setTableName("lc_ryxx");
            ryxx.setModuleName("人员信息");
            SysLcModelTable rdsq = new SysLcModelTable();
            rdsq.setId(2L);
            rdsq.setTableName("lc_rdsqgl");
            rdsq.setModuleName("入党申请管理");
            SysLcModelTable nrmx = new SysLcModelTable();
            nrmx.setId(3L);
            nrmx.setTableName("lc_nrmx");
            nrmx.setModuleName("内容明细");
            SysLcModelTable nrfb = new SysLcModelTable();
            nrfb.setId(4L);
            nrfb.setTableName("lc_nrfb");
            nrfb.setModuleName("内容发布");
            return List.of(ryxx, rdsq, nrmx, nrfb);
        }

        @Override
        public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
            if (tableId != null && tableId == 2L) {
                return List.of(column("id"), column("del_flag"));
            }
            if (tableId != null && tableId == 3L) {
                return List.of(
                        column("id"),
                        column("title"),
                        column("category_id"),
                        column("update_time"),
                        column("attachment"),
                        column("del_flag"));
            }
            if (tableId != null && tableId == 4L) {
                return List.of(
                        column("id"),
                        column("related_nrmx"),
                        column("del_flag"));
            }
            return List.of(
                    column("id"),
                    column("title"),
                    column("dept_id"),
                    column("audit_status"),
                    column("del_flag"));
        }

        private SysLcModelColumn column(String name) {
            SysLcModelColumn column = new SysLcModelColumn();
            column.setColumnName(name);
            return column;
        }

        @Override
        public List<SysLcModelTable> selectModelTableList() {
            return selectModelTableListWithParam(new SysLcModelTable());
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
    }
}
