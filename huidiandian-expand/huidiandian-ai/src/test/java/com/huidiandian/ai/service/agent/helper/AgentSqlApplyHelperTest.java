package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 工作区 SQL 兜底落库：路径安全、缺文件跳过、语句拆分执行。
 *
 * @author huidiandian
 */
class AgentSqlApplyHelperTest {

    private static final String TASK_ID = "0a1b2c3d-4e5f-4678-8abc-0123456789ab";

    private static final String PAGE_CODE = "kcxx_4752_0";

    @TempDir
    private Path tempDir;

    private AgentSqlApplyHelper helper;

    private RecordingJdbcTemplate jdbcTemplate;

    private StubSqlHelper sqlHelper;

    @BeforeEach
    void setUp() throws Exception {
        helper = new AgentSqlApplyHelper();
        jdbcTemplate = new RecordingJdbcTemplate();
        sqlHelper = new StubSqlHelper();
        setField(helper, "workspaceRoot", tempDir.toString());
        setField(helper, "jdbcTemplate", jdbcTemplate);
        setField(helper, "transactionManager", new ImmediateTransactionManager());
        setField(helper, "sqlHelper", sqlHelper);
    }

    @AfterEach
    void tearDown() {
        DynamicDataSourceContextHolder.clearDataSourceType();
    }

    @Test
    void missingSqlFileFails() {
        assertThrows(ServiceException.class, () -> helper.applyRequired("main", PAGE_CODE, TASK_ID));
        assertTrue(jdbcTemplate.executed.isEmpty());
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    void executesSplitStatementsOnTargetDatasource() throws Exception {
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "DELETE FROM sys_lc_data_service WHERE id = 1 AND code = 'api_x';\n"
                + "UPDATE sys_lc_page_source SET vue_source = 'a;b' WHERE page_code = 'kcxx_4752_0';\n",
                StandardCharsets.UTF_8);

        int count = helper.applyRequired("train", PAGE_CODE, TASK_ID).getExecutedStatementCount();

        assertEquals(2, count);
        assertEquals(2, jdbcTemplate.executed.size());
        assertTrue(jdbcTemplate.executed.get(0).contains("DELETE FROM sys_lc_data_service"));
        assertTrue(jdbcTemplate.executed.get(1).contains("vue_source = 'a;b'"));
        assertEquals(List.of("train", "train"), jdbcTemplate.dataSources);
        assertNull(DynamicDataSourceContextHolder.getDataSourceType());
    }

    @Test
    void emptySqlFileFails() throws Exception {
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, "   \n", StandardCharsets.UTF_8);

        assertThrows(ServiceException.class, () -> helper.applyRequired("main", PAGE_CODE, TASK_ID));
        assertTrue(jdbcTemplate.executed.isEmpty());
    }

    @Test
    void onlineWriteUsesVueFileAndStripsAgentVueSourceUpdate() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>ok</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "DELETE FROM sys_lc_data_service WHERE id = 1 AND code = 'api_x';\n"
                + "UPDATE sys_lc_page_source SET vue_source = 'stale' WHERE page_code = 'kcxx_4752_0';\n",
                StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 99L);

        assertEquals(1, result.getWorkspaceStatementCount());
        assertEquals(2, result.getExecutedStatementCount());
        assertTrue(result.isIncludesVueSource());
        assertEquals(2, jdbcTemplate.executed.size());
        assertTrue(jdbcTemplate.executed.get(0).contains("DELETE FROM sys_lc_data_service"));
        assertTrue(jdbcTemplate.executed.get(1).contains("vue_source = '<template><div>ok</div></template>'"));
        assertTrue(jdbcTemplate.executed.get(1).contains("WHERE id = 99"));
        assertFalse(jdbcTemplate.executed.get(1).contains("stale"));
        assertEquals(0, result.getDataServiceCount());
        assertEquals("[系统] 已回写 vue_source", result.toUserLogMessage());
        assertFalse(result.toUserLogMessage().contains("0 个"));
        assertFalse(result.toUserLogMessage().contains("JDBC"));
    }

    @Test
    void onlineWriteFailsWhenVueReferencesMissingDataService() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, ""
                + "<template><lc-stats service-code=\"api_xygzmh_stats\" /></template>\n"
                + "<script setup>\n"
                + "import { getLcData } from '@/api/lc/dataService'\n"
                + "await getLcData('api_xygzmh_list')\n"
                + "</script>",
                StandardCharsets.UTF_8);

        ServiceException ex = assertThrows(ServiceException.class, () -> helper.applyRequired(
                "train", PAGE_CODE, TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 88L));
        assertTrue(ex.getMessage().contains("api_xygzmh_stats"));
        assertTrue(ex.getMessage().contains("api_xygzmh_list"));
        assertTrue(jdbcTemplate.executed.isEmpty());
    }

    @Test
    void onlineWritePassesWhenSqlCoversVueReferences() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, ""
                + "<template><lc-stats service-code=\"api_xygzmh_stats\" /></template>",
                StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) VALUES ("
                + "3412000000000000001, '统计', 'api_xygzmh_stats', '2', 1, 'SELECT 1 AS cnt', "
                + "'[]', '[]', '0', '0', 'admin', NOW());\n",
                StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 88L);

        assertEquals(1, result.getDataServiceCount());
        assertFalse(jdbcTemplate.executed.isEmpty());
    }

    @Test
    void extractVueReferencedServiceCodes_collectsTemplateAndScript() {
        String vue = "<template><lc-stats service-code=\"api_a\" /></template>"
                + "<script>getLcData('api_b'); request({url:'/api/lc/data-service/api_c'})</script>";
        Set<String> codes = AgentSqlApplyHelper.extractVueReferencedServiceCodes(vue);
        assertTrue(codes.contains("api_a"));
        assertTrue(codes.contains("api_b"));
        assertTrue(codes.contains("api_c"));
    }

    @Test
    void onlineWriteAllowsMissingSqlWhenVueExists() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>only</div></template>", StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired("main", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 88L);

        assertEquals(0, result.getWorkspaceStatementCount());
        assertEquals(1, result.getExecutedStatementCount());
        assertTrue(jdbcTemplate.executed.get(0).contains("<template><div>only</div></template>"));
        assertEquals("[系统] 已回写 vue_source", result.toUserLogMessage());
        assertFalse(result.toUserLogMessage().contains("0 个"));
        assertFalse(result.toUserLogMessage().contains("JDBC"));
    }

    @Test
    void onlineWriteRewritesLegacyDeleteInsertToUpsertByCode() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>safe</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "DELETE FROM sys_lc_data_service WHERE id = 3412000000000000001 AND code = 'api_stats_exam_overview';\n"
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, req_params_json, "
                + "res_params_json, status, is_cache, is_limit, del_flag, create_by, create_time, remark) VALUES ("
                + "3412000000000000001, '考场信息摘要', 'api_stats_exam_overview', '2', 337995134815834112, "
                + "'SELECT kc.id FROM lc_kcgl kc WHERE kc.id = :examId AND kc.del_flag = ''0''', "
                + "'[{\"name\":\"examId\",\"type\":\"Long\",\"required\":true,\"description\":\"考场ID\"}]', "
                + "'[]', '0', '0', '0', '0', 'admin', NOW(), '摘要');\n",
                StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 66L);

        // 工作区：DELETE + INSERT 共 2 条；实际：跳过 DELETE，INSERT→INSERT+UPDATE，再加 vue_source = 3
        assertEquals(2, result.getWorkspaceStatementCount());
        assertEquals(3, result.getExecutedStatementCount());
        assertEquals(3, jdbcTemplate.executed.size());
        assertTrue(jdbcTemplate.executed.get(0).contains("WHERE NOT EXISTS"));
        assertTrue(jdbcTemplate.executed.get(0).contains("code = 'api_stats_exam_overview'"));
        assertTrue(jdbcTemplate.executed.get(1).startsWith("UPDATE sys_lc_data_service SET"));
        assertFalse(jdbcTemplate.executed.stream().anyMatch(sql -> sql.startsWith("DELETE FROM sys_lc_data_service")));
        assertTrue(jdbcTemplate.executed.get(2).contains("WHERE id = 66"));
        assertEquals(1, result.getDataServiceCount());
        assertEquals("[系统] 已落库数据服务 1 个，并回写 vue_source", result.toUserLogMessage());
        assertFalse(result.toUserLogMessage().contains("JDBC"));
    }

    @Test
    void sixInsertValuesBecomeThirteenExecutedWithVueSource() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>six</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        StringBuilder sql = new StringBuilder();
        for (int i = 1; i <= 6; i++) {
            sql.append("INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, ")
                    .append("req_params_json, res_params_json, status, del_flag, create_by, create_time) VALUES (")
                    .append(3412000000000000000L + i)
                    .append(", 'svc").append(i).append("', 'api_svc_").append(i)
                    .append("', '2', 1, 'SELECT 1', '[]', '[]', '0', '0', 'admin', NOW());\n");
        }
        Files.writeString(sqlFile, sql.toString(), StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 77L);

        assertEquals(6, result.getWorkspaceStatementCount());
        assertEquals(6, result.getDataServiceCount());
        assertEquals(13, result.getExecutedStatementCount());
        assertEquals(13, jdbcTemplate.executed.size());
        assertEquals("[系统] 已落库数据服务 6 个，并回写 vue_source",
                result.toUserLogMessage());
        assertFalse(result.toUserLogMessage().contains("JDBC"));
    }

    @Test
    void countsInsertSelectUpsertWithLeadingComments() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>five</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        StringBuilder sql = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sql.append("-- api_svc_").append(i).append('\n')
                    .append("INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, ")
                    .append("req_params_json, res_params_json, status, del_flag, create_by, create_time) SELECT ")
                    .append(3412000000000000000L + i)
                    .append(", 'svc").append(i).append("', 'api_svc_").append(i)
                    .append("', '2', 1, 'SELECT 1', '[]', '[]', '0', '0', 'admin', NOW() ")
                    .append("WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_svc_")
                    .append(i).append("');\n")
                    .append("UPDATE sys_lc_data_service SET name = 'svc").append(i)
                    .append("' WHERE code = 'api_svc_").append(i).append("';\n");
        }
        Files.writeString(sqlFile, sql.toString(), StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 77L);

        assertEquals(5, result.getDataServiceCount());
        assertEquals(11, result.getExecutedStatementCount());
        assertEquals("[系统] 已落库数据服务 5 个，并回写 vue_source", result.toUserLogMessage());
        assertFalse(result.toUserLogMessage().contains("0 个"));
        assertFalse(result.toUserLogMessage().contains("JDBC"));
    }

    @Test
    void stripLeadingSqlNoiseRemovesBomAndComments() {
        assertEquals("INSERT INTO sys_lc_data_service (id) VALUES (1)",
                AgentSqlApplyHelper.stripLeadingSqlNoise(
                        "\uFEFF-- note\n/* block */\nINSERT INTO sys_lc_data_service (id) VALUES (1)"));
        assertEquals(1, AgentSqlApplyHelper.countDataServiceInserts(List.of(
                "-- svc\nINSERT INTO sys_lc_data_service (id, code) SELECT 1, 'a' WHERE NOT EXISTS (SELECT 1)")));
    }

    @Test
    void splitSqlCsvKeepsCommasInsideQuotedSqlAndJson() {
        List<String> parts = AgentSqlApplyHelper.splitSqlCsv(
                "3412000000000000001, '考场信息摘要', 'api_stats_exam_overview', "
                        + "'SELECT 1, 2 FROM dual WHERE x = ''a,b''', "
                        + "'[{\"name\":\"examId\",\"description\":\"a,b\"}]', NOW()");

        assertEquals(6, parts.size());
        assertEquals("'SELECT 1, 2 FROM dual WHERE x = ''a,b'''", parts.get(3));
        assertEquals("'[{\"name\":\"examId\",\"description\":\"a,b\"}]'", parts.get(4));
    }

    @Test
    void onlineWriteMissingVueFails() {
        assertThrows(ServiceException.class, () -> helper.applyRequired("main", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 88L));
        assertTrue(jdbcTemplate.executed.isEmpty());
    }

    @Test
    void resolveSqlFileRejectsIllegalPageCodeAndTaskId() {
        assertThrows(ServiceException.class, () -> helper.resolveSqlFile(TASK_ID, "../etc"));
        assertThrows(ServiceException.class, () -> helper.resolveSqlFile(TASK_ID, "a/b"));
        assertThrows(ServiceException.class, () -> helper.resolveSqlFile("not-a-uuid", PAGE_CODE));
    }

    @Test
    void resolveSqlFileStaysInsideTaskWorkspace() {
        Path resolved = helper.resolveSqlFile(TASK_ID, PAGE_CODE);
        Path taskDir = tempDir.resolve(TASK_ID).toAbsolutePath().normalize();
        assertTrue(resolved.startsWith(taskDir));
        assertEquals(PAGE_CODE + ".sql", resolved.getFileName().toString());
    }

    @Test
    void rejectsDataServiceInsertWhenCustomSqlFailsValidation() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>bad</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) VALUES ("
                + "3412000000000000001, '坏SQL', 'api_bad_col', '2', 1, "
                + "'SELECT t.cw_status FROM lc_cgsqd t', '[]', '[]', '0', '0', 'admin', NOW());\n",
                StandardCharsets.UTF_8);
        sqlHelper.failMessage = "物理列校验失败：表 lc_cgsqd 不存在以下列：cw_status";

        ServiceException ex = assertThrows(ServiceException.class, () -> helper.applyRequired(
                "train", PAGE_CODE, TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 55L));

        assertTrue(ex.getMessage().contains("api_bad_col"));
        assertTrue(ex.getMessage().contains("cw_status"));
        assertTrue(jdbcTemplate.executed.isEmpty());
        assertEquals(1, sqlHelper.validateCalls);
    }

    @Test
    void rejectsInsertSelectWhenCustomSqlFailsValidation() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>bad</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "-- api_bad_select\n"
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) SELECT "
                + "3412000000000000001, '坏SQL', 'api_bad_select', '2', 1, "
                + "'SELECT t.cw_status FROM lc_cgsqd t', '[]', '[]', '0', '0', 'admin', NOW() "
                + "WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_bad_select');\n"
                + "UPDATE sys_lc_data_service SET name = '坏SQL', "
                + "custom_sql = 'SELECT t.cw_status FROM lc_cgsqd t' "
                + "WHERE code = 'api_bad_select';\n",
                StandardCharsets.UTF_8);
        sqlHelper.failMessage = "物理列校验失败：表 lc_cgsqd 不存在以下列：cw_status";

        ServiceException ex = assertThrows(ServiceException.class, () -> helper.applyRequired(
                "train", PAGE_CODE, TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 55L));

        assertTrue(ex.getMessage().contains("api_bad_select"));
        assertTrue(ex.getMessage().contains("cw_status"));
        assertTrue(jdbcTemplate.executed.isEmpty());
        assertTrue(sqlHelper.validateCalls >= 1);
    }

    /**
     * 不做 fail-fast：两条 SQL 各错一处时必须一次报全，否则每处各耗一轮回灌。
     */
    @Test
    void aggregatesAllFailedCustomSqlIntoOneMessage() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>bad</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) VALUES ("
                + "3412000000000000001, '坏SQL一', 'api_bad_first', '2', 1, "
                + "'SELECT t.cw_status FROM lc_cgsqd t', '[]', '[]', '0', '0', 'admin', NOW());\n"
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) VALUES ("
                + "3412000000000000002, '坏SQL二', 'api_bad_second', '2', 1, "
                + "'SELECT t.cw_status FROM lc_kcgl t', '[]', '[]', '0', '0', 'admin', NOW());\n",
                StandardCharsets.UTF_8);
        sqlHelper.failMessage = "物理列校验失败：不存在以下列：cw_status";

        ServiceException ex = assertThrows(ServiceException.class, () -> helper.applyRequired(
                "train", PAGE_CODE, TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 55L));

        assertEquals(2, sqlHelper.validateCalls);
        assertTrue(ex.getMessage().contains("共 2 处问题"));
        assertTrue(ex.getMessage().contains("api_bad_first"));
        assertTrue(ex.getMessage().contains("api_bad_second"));
        assertTrue(jdbcTemplate.executed.isEmpty());
    }

    /**
     * 单条错误须保持原始文案：AgentTaskQueueManager 按关键词判定能否回灌。
     */
    @Test
    void formatValidationErrorsKeepsSingleMessageVerbatim() {
        String single = "数据服务 SQL 校验失败（code=api_x）：物理列校验失败";
        assertEquals(single, AgentSqlApplyHelper.formatValidationErrors(List.of(single)));
    }

    @Test
    void formatValidationErrorsCapsReportedCount() {
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < AgentSqlApplyHelper.MAX_REPORTED_VALIDATION_ERRORS; i++) {
            errors.add("数据服务 SQL 校验失败（code=api_" + i + "）：物理列校验失败");
        }
        String message = AgentSqlApplyHelper.formatValidationErrors(errors);

        assertTrue(message.contains("仅列出前 "
                + AgentSqlApplyHelper.MAX_REPORTED_VALIDATION_ERRORS + " 处"));
        assertTrue(message.contains("api_0"));
        assertTrue(message.contains("api_"
                + (AgentSqlApplyHelper.MAX_REPORTED_VALIDATION_ERRORS - 1)));
    }

    @Test
    void acceptsInsertSelectWhenCustomSqlPassesValidation() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>ok</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) SELECT "
                + "3412000000000000001, '好SQL', 'api_good_select', '2', 1, "
                + "'SELECT t.id FROM lc_cgsqd t WHERE t.del_flag = ''0''', "
                + "'[]', '[]', '0', '0', 'admin', NOW() "
                + "WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_good_select');\n"
                + "UPDATE sys_lc_data_service SET name = '好SQL', "
                + "custom_sql = 'SELECT t.id FROM lc_cgsqd t WHERE t.del_flag = ''0''' "
                + "WHERE code = 'api_good_select';\n",
                StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired(
                "train", PAGE_CODE, TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 55L);

        assertEquals(1, result.getDataServiceCount());
        assertEquals(3, result.getExecutedStatementCount());
        assertTrue(sqlHelper.validateCalls >= 1);
        assertTrue(sqlHelper.lastSql.contains("lc_cgsqd"));
    }

    @Test
    void parseDataServiceInsertSelectAndUpdateExtractCustomSql() {
        String insertSelect = ""
                + "INSERT INTO sys_lc_data_service (id, code, custom_sql, type) SELECT "
                + "1, 'api_x', 'SELECT t.a, t.b FROM t WHERE t.x = ''1''', '2' "
                + "WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_x')";
        Map<String, String> insertCols = AgentSqlApplyHelper.parseDataServiceWriteValues(insertSelect);
        assertEquals("'api_x'", insertCols.get("code"));
        assertEquals("'SELECT t.a, t.b FROM t WHERE t.x = ''1'''", insertCols.get("custom_sql"));
        assertEquals("SELECT t.a, t.b FROM t WHERE t.x = '1'",
                AgentSqlApplyHelper.unquoteSqlLiteral(insertCols.get("custom_sql")));

        String update = ""
                + "UPDATE sys_lc_data_service SET name = 'n', "
                + "custom_sql = 'SELECT 1 WHERE x = ''a''' WHERE code = 'api_x'";
        Map<String, String> updateCols = AgentSqlApplyHelper.parseDataServiceWriteValues(update);
        assertEquals("'api_x'", updateCols.get("code"));
        assertEquals("SELECT 1 WHERE x = 'a'",
                AgentSqlApplyHelper.unquoteSqlLiteral(updateCols.get("custom_sql")));
    }

    @Test
    void acceptsDataServiceInsertWhenCustomSqlPassesValidation() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>ok</div></template>", StandardCharsets.UTF_8);
        Path sqlFile = tempDir.resolve(TASK_ID).resolve("dataServiceSql").resolve(PAGE_CODE + ".sql");
        Files.createDirectories(sqlFile.getParent());
        Files.writeString(sqlFile, ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status, del_flag, create_by, create_time) VALUES ("
                + "3412000000000000001, '好SQL', 'api_good_col', '2', 1, "
                + "'SELECT t.id FROM lc_cgsqd t WHERE t.del_flag = ''0''', "
                + "'[]', '[]', '0', '0', 'admin', NOW());\n",
                StandardCharsets.UTF_8);

        AgentSqlApplyHelper.SqlApplyResult result = helper.applyRequired(
                "train", PAGE_CODE, TASK_ID, AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 55L);

        assertEquals(1, result.getWorkspaceStatementCount());
        assertEquals(3, result.getExecutedStatementCount());
        assertEquals(1, sqlHelper.validateCalls);
        assertTrue(sqlHelper.lastSql.contains("lc_cgsqd"));
        assertTrue(sqlHelper.lastSql.contains("del_flag = '0'"));
    }

    @Test
    void assignServerSideDataServiceIdOverwritesAgentWrittenId() {
        String insertSelect = ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql) SELECT "
                + "349840425625980931, '取消分配', 'api_kcfpgzt_cancel', '2', 349840425625980928, "
                + "'UPDATE lc_kskcfp SET del_flag = ''1'' WHERE room_id = :roomId' "
                + "WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_kcfpgzt_cancel')";
        String rewritten = AgentSqlApplyHelper.assignServerSideDataServiceId(insertSelect);

        assertFalse(rewritten.contains("349840425625980931"));
        assertTrue(rewritten.contains("'api_kcfpgzt_cancel'"));
        assertTrue(rewritten.contains("349840425625980928"));
        assertTrue(rewritten.contains("WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service"));
        Map<String, String> columns = AgentSqlApplyHelper.parseDataServiceWriteValues(rewritten);
        assertNotEquals("349840425625980931", columns.get("id"));
        assertEquals("UPDATE lc_kskcfp SET del_flag = '1' WHERE room_id = :roomId",
                AgentSqlApplyHelper.unquoteSqlLiteral(columns.get("custom_sql")));

        String insertValues = "INSERT INTO sys_lc_data_service (id, code, custom_sql, type) VALUES ("
                + "3412000000000000001, 'api_x', 'SELECT t.id FROM lc_x t', '2');";
        String rewrittenValues = AgentSqlApplyHelper.assignServerSideDataServiceId(insertValues);
        assertFalse(rewrittenValues.contains("3412000000000000001"));
        assertTrue(rewrittenValues.contains("'SELECT t.id FROM lc_x t'"));
    }

    @Test
    void assignServerSideDataServiceIdLeavesOtherStatementsUntouched() {
        String other = "UPDATE sys_lc_page_source SET vue_source = 'x' WHERE id = 1";
        assertEquals(other, AgentSqlApplyHelper.assignServerSideDataServiceId(other));

        String noIdColumn = "INSERT INTO sys_lc_data_service (code, custom_sql) VALUES ('api_x', 'SELECT 1')";
        assertEquals(noIdColumn, AgentSqlApplyHelper.assignServerSideDataServiceId(noIdColumn));
    }

    @Test
    void unquoteSqlLiteralRestoresEscapedQuotes() {
        assertEquals("SELECT t.id FROM t WHERE x = 'a'",
                AgentSqlApplyHelper.unquoteSqlLiteral("'SELECT t.id FROM t WHERE x = ''a'''"));
        assertEquals("plain", AgentSqlApplyHelper.unquoteSqlLiteral("plain"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class StubSqlHelper extends LowcodeSqlHelper {

        private String failMessage;

        private int validateCalls;

        private String lastSql;

        @Override
        public String validateSql(String sql) {
            return validateSql(sql, null);
        }

        @Override
        public String validateSql(String sql, SysLcPageSource source) {
            validateCalls++;
            lastSql = sql;
            if (failMessage != null) {
                return failMessage;
            }
            return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
        }
    }

    private static class RecordingJdbcTemplate extends JdbcTemplate {

        private final List<String> executed = new ArrayList<>();

        private final List<String> dataSources = new ArrayList<>();

        @Override
        public void execute(String sql) {
            executed.add(sql);
            dataSources.add(DynamicDataSourceContextHolder.getDataSourceType());
        }

        @Override
        public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
            if (sql != null && sql.contains("sys_lc_data_service")) {
                return requiredType.cast(0);
            }
            throw new UnsupportedOperationException("unexpected query: " + sql);
        }
    }

    private static class ImmediateTransactionManager implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // 单测立即提交语义，无实际连接
        }

        @Override
        public void rollback(TransactionStatus status) {
            // 单测无实际连接
        }
    }
}
