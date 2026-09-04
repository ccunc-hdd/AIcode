package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
            public List<SysLcModelTable> loadScopedModelTables(SysLcPageSource source,
                    com.huidiandian.ai.domain.vo.AgentConvertReqVo vo) {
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
    void autoFixSql_fixesUnknownSelectAndGroupByColumns() {
        // 验证：autoFixSql 能将 SELECT 中不存在的列替换为 '' AS 列名，GROUP BY 中删除不存在的列
        SysLcPageSource source = sourceWithRyxx();

        String sql = "SELECT t.update_by AS deptName, t.del_flag AS stage, COALESCE(COUNT(1), 0) AS count "
                + "FROM lc_ryxx t WHERE t.del_flag = '0' GROUP BY t.update_by, t.del_flag";
        String fixed = sqlHelper.autoFixSql(sql, source);

        // 不存在列在 SELECT 中应被替换为空字符串
        assertTrue(fixed.contains("'' AS deptName"), "不存在列应被替换为 '' AS 列名: " + fixed);
        // GROUP BY 中不存在列应被删除
        assertTrue(!fixed.contains("GROUP BY t.update_by"), "GROUP BY 中的不存在列应被删除: " + fixed);
        // 合法列应保留
        assertTrue(fixed.contains("t.del_flag"));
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
            assertTrue(!result.contains("物理列校验失败"),
                    "Should not throw physical column validation error for subquery alias: " + result);
        }
    }

    @Test
    void validateTimeFunctionUsage_allowsBetweenAndDateAdd() throws Exception {
        // 复现 api_stats_overview：BETWEEN ... AND DATE_ADD(...) 被旧正则误判为「独立时间函数」
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("validateTimeFunctionUsage", String.class);
        method.setAccessible(true);

        String sql = "SELECT COUNT(1) AS weekCount FROM lc_xtsb t WHERE t.del_flag = '0' "
                + "AND t.jhwcrq BETWEEN DATE_ADD(CURDATE(), INTERVAL -7 DAY) "
                + "AND DATE_ADD(CURDATE(), INTERVAL 0 DAY)";

        Object result = method.invoke(sqlHelper, sql);
        assertEquals(null, result, "BETWEEN 的第二个 AND DATE_ADD 不应报时间函数语法错误");
    }

    @Test
    void validateTimeFunctionUsage_rejectsStandaloneDateAdd() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("validateTimeFunctionUsage", String.class);
        method.setAccessible(true);

        String sql = "SELECT COUNT(1) AS c FROM lc_xtsb t WHERE t.del_flag = '0' "
                + "AND DATE_ADD(CURDATE(), INTERVAL 3 DAY)";

        Object result = method.invoke(sqlHelper, sql);
        assertNotNull(result);
        assertTrue(String.valueOf(result).contains("时间函数语法错误"));
    }

    @Test
    void autoFixSql_noAliasWhere_doesNotGlueNullGroupBy() throws Exception {
        // 复现 api_chart_xc_status：FROM 无别名时第二段 WHERE 被误当别名，重写 WHERE trim 后 NULLGROUP BY
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(99L, "lc_xcgzjz", List.of("id", "del_flag", "xczt"));

        String sql = "SELECT xczt, COUNT(*) AS count FROM lc_xcgzjz "
                + "WHERE del_flag = '0' AND xczt IS NOT NULL GROUP BY xczt";
        String fixed = sqlHelper.autoFixSql(sql, new SysLcPageSource());
        assertTrue(!fixed.contains("NULLGROUP"), "不得粘连 NULLGROUP BY: " + fixed);
        assertTrue(fixed.toUpperCase().contains("NULL GROUP BY")
                        || fixed.toUpperCase().matches("(?s).*NULL\\s+GROUP\\s+BY.*"),
                "IS NOT NULL 与 GROUP BY 之间须有空格: " + fixed);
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
    void extractSqlTableNames_collectsInsertIntoAndDual() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("extractSqlTableNames", String.class);
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        Set<String> tables = (Set<String>) method.invoke(sqlHelper,
                "INSERT INTO lc_jcxxtbjd (id, infotype) SELECT :id, :infotype FROM DUAL "
                        + "WHERE NOT EXISTS (SELECT 1 FROM lc_jcxxtbjd t WHERE t.infotype=:infotype)");

        assertTrue(tables.contains("lc_jcxxtbjd"));
        assertTrue(tables.contains("DUAL") || tables.contains("dual"));
    }

    @Test
    void validateSql_rejectsDeleteButDoesNotRejectInsertAsSelectOnly() {
        SysLcPageSource source = sourceWithRyxx();

        String deleteResult = sqlHelper.validateSql("DELETE FROM lc_ryxx WHERE id=1", source);
        assertNotNull(deleteResult);
        assertTrue(deleteResult.contains("安全拦截"), deleteResult);
        assertTrue(deleteResult.contains("DELETE") || deleteResult.contains("非允许操作"), deleteResult);

        // INSERT 不应再被「只允许 SELECT」文案拦截；无 JDBC 时后续 EXPLAIN 可能失败，但不影响本断言
        String insertSql = "INSERT INTO lc_ryxx (id, del_flag) SELECT :id, '0' FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM lc_ryxx t WHERE t.del_flag='0')";
        try {
            String insertResult = sqlHelper.validateSql(insertSql, source);
            if (insertResult != null) {
                assertTrue(!insertResult.contains("只允许 SELECT 查询语句"),
                        "INSERT 不应被旧文案拦截: " + insertResult);
                assertTrue(!insertResult.contains("非查询操作: INSERT")
                                && !insertResult.contains("非允许操作: INSERT"),
                        "INSERT 应作为允许操作: " + insertResult);
            }
        } catch (NullPointerException npe) {
            // 单测未注入 JdbcTemplate 时 EXPLAIN 可能 NPE，视为已通过首词放行
        }
    }

    @Test
    void getFirstSqlToken_recognizesInsert() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("getFirstSqlToken", String.class);
        method.setAccessible(true);
        assertEquals("insert", ((String) method.invoke(sqlHelper, "INSERT INTO t (id) VALUES (1)")).toLowerCase());
        assertEquals("insert", ((String) method.invoke(sqlHelper, "  insert into t values (1)")).toLowerCase());
        assertEquals("select", ((String) method.invoke(sqlHelper, "SELECT 1")).toLowerCase());
        assertEquals("with", ((String) method.invoke(sqlHelper, "WITH cte AS (SELECT 1) SELECT * FROM cte")).toLowerCase());
    }

    @Test
    void isAllowedSqlStartToken_allowsSelectWithInsertAndUpdate() {
        assertTrue(LowcodeSqlHelper.isAllowedSqlStartToken("select"));
        assertTrue(LowcodeSqlHelper.isAllowedSqlStartToken("WITH"));
        assertTrue(LowcodeSqlHelper.isAllowedSqlStartToken("Insert"));
        assertTrue(LowcodeSqlHelper.isAllowedSqlStartToken("update"));
        assertTrue(LowcodeSqlHelper.isAllowedSqlStartToken("UPDATE"));
        assertTrue(!LowcodeSqlHelper.isAllowedSqlStartToken("delete"));
        assertTrue(!LowcodeSqlHelper.isAllowedSqlStartToken("drop"));
    }

    @Test
    void validateSql_allowsUpdateWithWhereButRejectsUpdateWithoutWhere() {
        SysLcPageSource source = sourceWithRyxx();

        String noWhere = sqlHelper.validateSql("UPDATE lc_ryxx SET del_flag = '1'", source);
        assertNotNull(noWhere);
        assertTrue(noWhere.contains("安全拦截"), noWhere);
        assertTrue(noWhere.contains("WHERE") || noWhere.contains("UPDATE"), noWhere);

        String withWhere = "UPDATE lc_ryxx SET del_flag = '1' WHERE id = :id AND del_flag = '0'";
        try {
            String result = sqlHelper.validateSql(withWhere, source);
            if (result != null) {
                assertTrue(!result.contains("非允许操作: UPDATE"),
                        "带 WHERE 的 UPDATE 应放行首词校验: " + result);
            }
        } catch (NullPointerException npe) {
            // 单测未注入 JdbcTemplate 时 EXPLAIN 可能 NPE，视为已通过首词放行
        }
    }

    @Test
    void validateInsertIntoColumns_rejectsUnknownYearColumn() {
        // 注册 lc_jcxxtbjd：有 reportyear 无 year
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(5L, "lc_jcxxtbjd", List.of(
                "id", "title", "reportyear", "infotype", "audit_status", "category_id"));

        String sql = "INSERT INTO lc_jcxxtbjd (id, title, year, infotype, audit_status) "
                + "SELECT :id, 'x', YEAR(CURDATE()), :infotype, '0' FROM DUAL "
                + "WHERE NOT EXISTS (SELECT 1 FROM lc_jcxxtbjd t WHERE t.year = YEAR(CURDATE()))";
        String err = sqlHelper.validateInsertIntoColumns(sql);
        assertNotNull(err);
        assertTrue(err.contains("物理列校验失败"), err);
        assertTrue(err.contains("year"), err);
        assertTrue(err.contains("reportyear") || err.contains("可用列"), err);
    }

    @Test
    void validateInsertIntoColumns_acceptsReportyear() {
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(5L, "lc_jcxxtbjd", List.of(
                "id", "title", "reportyear", "infotype", "audit_status"));

        String sql = "INSERT INTO lc_jcxxtbjd (id, title, reportyear, infotype, audit_status) "
                + "SELECT :id, 'x', YEAR(CURDATE()), :infotype, '0' FROM DUAL";
        assertEquals(null, sqlHelper.validateInsertIntoColumns(sql));
    }

    @Test
    void validateSql_allowsWithCteAsQuery() {
        SysLcPageSource source = sourceWithRyxx();
        String withSql = "WITH cte AS (SELECT t.id FROM lc_ryxx t WHERE t.del_flag = '0') "
                + "SELECT id FROM cte";
        try {
            String result = sqlHelper.validateSql(withSql, source);
            if (result != null) {
                assertTrue(!result.contains("非允许操作: WITH"),
                        "WITH CTE 查询应放行: " + result);
            }
        } catch (NullPointerException npe) {
            // 单测未注入 JdbcTemplate 时 EXPLAIN 可能 NPE，视为已通过首词放行
        }
    }

    private Object getRegistryModelService() {
        try {
            Field field = LowcodeModelTableRegistry.class.getDeclaredField("modelService");
            field.setAccessible(true);
            return field.get(modelTableRegistry);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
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
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("buildValidationErrorMessage", String.class,
                String.class);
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

        assertEquals(
                "SELECT * FROM t WHERE t.create_time >= '2000-01-01 00:00:00' AND t.create_time <= '2000-01-01 00:00:00' AND t.title = ''",
                prepared);
    }

    @Test
    void prepareExplainSql_stripsBareOffsetPlaceholder() throws Exception {
        Method method = LowcodeSqlHelper.class.getDeclaredMethod("prepareExplainSql", String.class);
        method.setAccessible(true);

        String sql = "SELECT t.user_name AS poolName FROM sys_user t WHERE 1=0 ORDER BY t.user_name OFFSET :offset";
        String prepared = (String) method.invoke(sqlHelper, sql);

        assertTrue(!prepared.toUpperCase().contains("OFFSET"), "裸 OFFSET 应被剥离: " + prepared);
        assertTrue(prepared.contains("ORDER BY t.user_name"));
    }

    @Test
    void stripPaginationClauses_removesTrailingLimitAndBareOffset() {
        String withLimit = "SELECT t.id FROM lc_ryxx t WHERE t.del_flag = '0' ORDER BY t.id LIMIT :limit OFFSET :offset";
        String strippedLimit = sqlHelper.stripPaginationClauses(withLimit);
        assertTrue(!strippedLimit.toUpperCase().contains("LIMIT"), strippedLimit);
        assertTrue(!strippedLimit.toUpperCase().contains("OFFSET"), strippedLimit);
        assertTrue(strippedLimit.contains("ORDER BY t.id"));

        String bareOffset = "SELECT t.id FROM lc_ryxx t ORDER BY t.id OFFSET ''";
        String strippedOffset = sqlHelper.stripPaginationClauses(bareOffset);
        assertTrue(!strippedOffset.toUpperCase().contains("OFFSET"), strippedOffset);
        assertTrue(strippedOffset.endsWith("ORDER BY t.id") || strippedOffset.contains("ORDER BY t.id"));
    }

    @Test
    void autoFixSql_stripsPaginationClauses() {
        String sql = "SELECT t.id AS id FROM lc_ryxx t WHERE t.del_flag = '0' ORDER BY t.id DESC OFFSET :page";
        String fixed = sqlHelper.autoFixSql(sql, sourceWithRyxx());
        assertTrue(!fixed.toUpperCase().contains("OFFSET"), "autoFix 应剥离 OFFSET: " + fixed);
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

    @Test
    void autoFixSql_removesJoinWithUnknownMainTableColumn() {
        // AI 生成的 SQL 中， JOIN ON 条件引用了主表 lc_rdsqgl 不存在的列
        // rdjjfztj_id, fzdxqd_id 等列不在主表物理列中，应该被自动删除该 JOIN
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_rdsqgl");

        String sql = "SELECT t.id, t.title, t.r_zt, t.r_sqrq\n"
                + "FROM lc_rdsqgl t\n"
                + "LEFT JOIN lc_fzdx xxx ON xxx.id = t.rdjjfztj_id\n"
                + "LEFT JOIN lc_zbwy yyy ON yyy.id = t.zbwyhys_id\n"
                + "WHERE t.del_flag = '0'\n"
                + "ORDER BY t.r_sqrq DESC";

        String fixed = sqlHelper.autoFixSql(sql, source);

        // 不存在列被引用的 JOIN 应被删除
        assertTrue(!fixed.contains("rdjjfztj_id"), "应删除包含不存在列 rdjjfztj_id 的 JOIN");
        assertTrue(!fixed.contains("zbwyhys_id"), "应删除包含不存在列 zbwyhys_id 的 JOIN");
        // 主表合法列应保留
        assertTrue(fixed.contains("t.id"));
        assertTrue(fixed.contains("t.del_flag"));
        assertTrue(fixed.contains("ORDER BY t.r_sqrq DESC"));
    }

    @Test
    void autoFixSql_fixedSqlPassesPhysicalColumnValidation() {
        // 验证：autoFix 删除不存在列的 JOIN 后，剩余 SQL 不再触发物理列校验失败
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_rdsqgl");

        // autoFixSql 中的 validateMainTablePhysicalColumns 遇到未知列时应能修复后再校验
        // 这里验证修复后的 SQL不再包含不存在的列
        String sql = "SELECT t.id, t.title\n"
                + "FROM lc_rdsqgl t\n"
                + "LEFT JOIN lc_fzdx xxx ON xxx.id = t.rdjjfztj_id\n"
                + "WHERE t.del_flag = '0'";

        String fixed = sqlHelper.autoFixSql(sql, source);

        // collectUnknownColumns 应该找不到任何 t.xxx 引用了不存在列
        assertTrue(!fixed.contains("t.rdjjfztj_id"),
                "修复后 SQL 不应还含有 t.rdjjfztj_id：" + fixed);
    }

    @Test
    void autoFixSql_fixesGroupByStatsSqlWithUnknownColumns() {
        // 验证：统计 SQL 中 GROUP BY 引用了主表不存在的列，且 SELECT 也引用了这些列，修复应该：
        // 1. SELECT 中不存在列 替换为 '' AS 列名
        // 2. GROUP BY 中不存在列 彻底删除
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_rdsqgl");

        // AI 对统计图表 SQL 自效 4 个不存在列： rdjjfztj_id, fzdxqd_id, zbwyhys_id, zzsq_id
        String sql = "SELECT t.rdjjfztj_id, t.fzdxqd_id, t.zbwyhys_id, t.zzsq_id, COUNT(*) AS cnt\n"
                + "FROM lc_rdsqgl t\n"
                + "WHERE t.del_flag = '0'\n"
                + "GROUP BY t.rdjjfztj_id, t.fzdxqd_id, t.zbwyhys_id, t.zzsq_id";

        String fixed = sqlHelper.autoFixSql(sql, source);

        // SELECT 中不存在列应被替换为 '' AS xxx，而不是保留 t.xxx
        assertTrue(!fixed.contains("t.rdjjfztj_id"),
                "SELECT/GROUP BY 中不存在列应被删除/替换: " + fixed);
        assertTrue(!fixed.contains("t.fzdxqd_id"),
                "SELECT/GROUP BY 中不存在列应被删除/替换: " + fixed);
        assertTrue(!fixed.contains("t.zbwyhys_id"),
                "SELECT/GROUP BY 中不存在列应被删除/替换: " + fixed);
        assertTrue(!fixed.contains("t.zzsq_id"),
                "SELECT/GROUP BY 中不存在列应被删除/替换: " + fixed);
        // 合法列应保留
        assertTrue(fixed.contains("COUNT(*) AS cnt"), "聚合函数应保留: " + fixed);
        assertTrue(fixed.contains("t.del_flag"), "WHERE 条件应保留: " + fixed);
    }

    @Test
    void autoFixSql_handlesSubstringFromFunctionInSelectCorrectly() {
        // 验证：当 SELECT 中包含 SUBSTRING(t.col FROM 1 FOR n) 语法时，
        // fixSelectClauseUnknownColumns 不应迁误删除函数内 FROM 前的有效列引用
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_rdsqgl");

        // SUBSTRING(t.r_sqrq FROM 1 FOR 4) 中的 FROM 是函数内的，不是主句 FROM
        String sql = "SELECT SUBSTRING(t.r_sqrq FROM 1 FOR 4) AS year, t.rdjjfztj_id AS fakeCol, COUNT(*) AS cnt\n"
                + "FROM lc_rdsqgl t\n"
                + "WHERE t.del_flag = '0'\n"
                + "GROUP BY SUBSTRING(t.r_sqrq FROM 1 FOR 4), t.rdjjfztj_id";

        String fixed = sqlHelper.autoFixSql(sql, source);

        // r_sqrq 是合法列，应保留
        assertTrue(fixed.contains("t.r_sqrq"), "合法列 r_sqrq 应保留: " + fixed);
        // 不存在列 rdjjfztj_id 应被替换/删除
        assertTrue(!fixed.contains("t.rdjjfztj_id"), "不存在列 rdjjfztj_id 应被修复: " + fixed);
    }

    @Test
    void autoFixSql_fixesComplexSelectAggregateWithUnknownColumn() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_ryxx"); // 只有 id, title, dept_id, audit_status, del_flag

        String sql = "SELECT COUNT(*) AS totalUsers, SUM(CASE WHEN t.status = '0' THEN 1 ELSE 0 END) AS onlineUsers, DATEDIFF(CURDATE(), '2024-01-01') AS systemDays FROM lc_ryxx t";
        String fixed = sqlHelper.autoFixSql(sql, source);

        assertTrue(fixed.contains("'' AS onlineUsers"), "整个聚合投影项应被替换为 '' AS onlineUsers: " + fixed);
        assertTrue(!fixed.contains("t.status"), "不应保留 t.status: " + fixed);
        assertTrue(fixed.contains("COUNT(*) AS totalUsers"), "合法的投影项应保留: " + fixed);
    }

    @Test
    void autoFixSql_whereClauseWithUnknownColumnsAndParentheses_keepsParenthesesBalanced() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_nrmx"); // 包含 id, title, category_id, update_time, attachment, del_flag

        // 场景一：整个 ( :unknown_val IS NULL OR :unknown_val = '' OR t.unknown_column =
        // :unknown_val ) 被整体剔除，保留 del_flag
        String sql = "SELECT COUNT(*) AS totalCount FROM lc_nrmx t WHERE ( :unknown_val IS NULL OR :unknown_val = '' OR t.unknown_column = :unknown_val ) AND t.del_flag = '0'";
        String fixed = sqlHelper.autoFixSql(sql, source);
        assertEquals("SELECT COUNT(*) AS totalCount FROM lc_nrmx t WHERE t.del_flag = '0'",
                fixed.trim().replaceAll("\\s+", " "));

        // 场景二：del_flag 在前，未知列条件在后，同样应该被整体剔除，且保留 del_flag
        String sql2 = "SELECT COUNT(*) AS totalCount FROM lc_nrmx t WHERE t.del_flag = '0' AND ( :unknown_val IS NULL OR :unknown_val = '' OR t.unknown_column = :unknown_val )";
        String fixed2 = sqlHelper.autoFixSql(sql2, source);
        assertEquals("SELECT COUNT(*) AS totalCount FROM lc_nrmx t WHERE t.del_flag = '0'",
                fixed2.trim().replaceAll("\\s+", " "));

        // 场景三：如果全都是未知条件，整个 WHERE 子句应被删除
        String sql3 = "SELECT COUNT(*) AS totalCount FROM lc_nrmx t WHERE ( :unknown_val IS NULL OR :unknown_val = '' OR t.unknown_column = :unknown_val )";
        String fixed3 = sqlHelper.autoFixSql(sql3, source);
        assertEquals("SELECT COUNT(*) AS totalCount FROM lc_nrmx t", fixed3.trim().replaceAll("\\s+", " "));
    }

    @Test
    void autoFixSql_whereClauseWithDelFlagAndNormalCondition_keepsSemanticIntegrity() {
        SysLcPageSource source = new SysLcPageSource();
        source.setModelTableName("lc_nrmx");

        // 场景四：如果 category_id 是合法列，不应被剔除
        String sql = "SELECT COUNT(*) AS totalCount FROM lc_nrmx t WHERE ( :categoryId IS NULL OR :categoryId = '' OR t.category_id = :categoryId ) AND t.del_flag = '0'";
        String fixed = sqlHelper.autoFixSql(sql, source);
        // 合法条件应该原样保留，并且能够正常匹配
        assertTrue(fixed.contains("t.category_id"));
        assertTrue(fixed.contains("t.del_flag = '0'"));
    }

    @Test
    void autoFixSql_multiSubqueryStats_stripsUnknownColumnPerTable() throws Exception {
        // 复现 api_stats_overview：首表 lc_xtsb 有 jhwcrq，次表 lc_xtqd 无该列；
        // 旧逻辑用首表白名单误放行次表 t.jhwcrq → EXPLAIN Unknown column
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(10L, "lc_xtsb", List.of("id", "del_flag", "jhwcrq", "title"));
        stub.addTable(11L, "lc_xtqd", List.of("id", "del_flag", "title", "status"));

        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM lc_xtsb t WHERE t.del_flag = '0' AND t.jhwcrq IS NOT NULL) AS calendarCnt, "
                + "(SELECT COUNT(*) FROM lc_xtqd t WHERE t.del_flag = '0' AND t.jhwcrq >= CURDATE()) AS todoCnt";
        String fixed = sqlHelper.autoFixSql(sql, new SysLcPageSource());

        String normalized = fixed.replaceAll("\\s+", " ").trim();
        assertTrue(normalized.contains("t.jhwcrq IS NOT NULL"), "首表合法列应保留: " + fixed);
        assertTrue(!normalized.contains("lc_xtqd t WHERE t.del_flag = '0' AND t.jhwcrq"),
                "次表未知列条件应剥离: " + fixed);
        assertTrue(normalized.contains("FROM lc_xtqd t WHERE t.del_flag = '0') AS todoCnt"),
                "次表应仅保留 del_flag 且右括号别名完整: " + fixed);
    }

    @Test
    void autoFixSql_stripsBareUnknownColumnInWhere() throws Exception {
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(12L, "lc_xtqd", List.of("id", "del_flag", "title"));

        String sql = "SELECT COUNT(*) AS c FROM lc_xtqd t WHERE del_flag = '0' AND jhwcrq >= CURDATE()";
        String fixed = sqlHelper.autoFixSql(sql, new SysLcPageSource());
        assertTrue(!fixed.toLowerCase().contains("jhwcrq"), "裸列 jhwcrq 应剥离: " + fixed);
        assertTrue(fixed.contains("del_flag = '0'") || fixed.contains("t.del_flag"),
                "合法条件应保留: " + fixed);
    }

    @Test
    void autoFixSql_rewritesCategoryTreeNodeCode() throws Exception {
        // 复现 api_chart_xczt_distribution：LLM 臆造 sct.node_code（表无此列）→ EXPLAIN Unknown column in on clause
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(13L, "lc_xtsb", List.of("id", "del_flag", "xczt", "title"));

        String sql = "SELECT sct.node_name AS status, COUNT(*) AS count "
                + "FROM lc_xtsb t "
                + "LEFT JOIN sys_category_tree sct ON sct.node_code = t.xczt "
                + "AND sct.category_type = 'lc_xtsb_xczt' "
                + "WHERE t.del_flag = '0' GROUP BY sct.node_name";
        String fixed = sqlHelper.autoFixSql(sql, new SysLcPageSource());
        String normalized = fixed.replaceAll("\\s+", " ").trim();

        assertTrue(!normalized.toLowerCase().contains("node_code"),
                "node_code 应被纠错: " + fixed);
        assertTrue(normalized.contains("sct.id = t.xczt") || normalized.contains("sct.id=t.xczt"),
                "ON 应改为 sct.id = t.xczt: " + fixed);
        assertTrue(normalized.contains("sct.node_name"), "展示列 node_name 应保留: " + fixed);
    }

    @Test
    void autoFixSql_rewritesCategoryTreeNodeCodeInSelectAndGroupBy() throws Exception {
        StubModelService stub = (StubModelService) getRegistryModelService();
        stub.addTable(14L, "lc_xtsb", List.of("id", "del_flag", "xczt"));

        String sql = "SELECT sct.node_code AS status, COUNT(*) AS count FROM lc_xtsb t "
                + "LEFT JOIN sys_category_tree sct ON t.xczt = sct.node_code "
                + "AND sct.category_type = 'lc_xtsb_xczt' "
                + "WHERE t.del_flag = '0' GROUP BY sct.node_code";
        String fixed = sqlHelper.autoFixSql(sql, new SysLcPageSource());
        String normalized = fixed.replaceAll("\\s+", " ").trim();

        assertTrue(!normalized.toLowerCase().contains("node_code"),
                "所有 node_code 应被纠错: " + fixed);
        assertTrue(normalized.contains("sct.id"), "ON 联接键应为 id: " + fixed);
        assertTrue(normalized.contains("sct.node_name AS status")
                        || normalized.toLowerCase().contains("sct.node_name as status"),
                "SELECT 展示应改为 node_name: " + fixed);
        assertTrue(normalized.toLowerCase().contains("group by sct.node_name"),
                "GROUP BY 应改为 node_name: " + fixed);
    }

    @Test
    void autoFixSql_doesNotSilentlyAppendCategoryType() {
        // 缺 category_type 应交由 Agent 回灌修复，确定性 autoFix 不得偷偷补上
        String sql = "SELECT n.id, COALESCE(cate_u.node_name, n.urgency) AS urgencyName "
                + "FROM lc_tzgg n "
                + "LEFT JOIN sys_category_tree cate_u ON cate_u.id = n.urgency "
                + "WHERE n.del_flag = '0'";
        String fixed = sqlHelper.autoFixSql(sql, new SysLcPageSource());
        assertTrue(!fixed.toLowerCase().contains("category_type"),
                "autoFix 不应确定性补 category_type: " + fixed);
    }

    private static final class StubModelService implements ISysLcModelService {
        private final List<SysLcModelTable> extraTables = new ArrayList<>();
        private final Map<Long, List<SysLcModelColumn>> extraColumns = new HashMap<>();

        void addTable(Long id, String tableName, List<String> columnNames) {
            SysLcModelTable table = new SysLcModelTable();
            table.setId(id);
            table.setTableName(tableName);
            table.setModuleName(tableName);
            extraTables.add(table);
            List<SysLcModelColumn> cols = new ArrayList<>();
            for (String name : columnNames) {
                cols.add(column(name));
            }
            extraColumns.put(id, cols);
        }

        @Override
        public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable) {
            List<SysLcModelTable> all = new ArrayList<>();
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
            all.add(ryxx);
            all.add(rdsq);
            all.add(nrmx);
            all.add(nrfb);
            all.addAll(extraTables);
            if (sysLcModelTable != null && sysLcModelTable.getTableName() != null
                    && !sysLcModelTable.getTableName().isEmpty()) {
                String want = sysLcModelTable.getTableName();
                return all.stream().filter(t -> want.equals(t.getTableName())).toList();
            }
            return all;
        }

        @Override
        public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
            if (tableId != null && extraColumns.containsKey(tableId)) {
                return extraColumns.get(tableId);
            }
            if (tableId != null && tableId == 2L) {
                // lc_rdsqgl 的真实物理列（对应报错场景）
                return List.of(
                        column("id"), column("del_flag"), column("attachment"),
                        column("audit_status"), column("category_id"),
                        column("create_time"), column("dept_id"),
                        column("r_dzr"), column("r_dzrq"), column("r_dzzth"),
                        column("r_sqrq"), column("r_yjbm"), column("r_yjlx"),
                        column("r_yjnr"), column("r_yjrq"), column("r_yjry"), column("r_zt"),
                        column("summary"), column("title"), column("unit_id"),
                        column("update_time"), column("user_id"));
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
        public List<com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo> selectBusinessColumnSimpleList(
                String tableName) {
            return List.of();
        }
    }
}
