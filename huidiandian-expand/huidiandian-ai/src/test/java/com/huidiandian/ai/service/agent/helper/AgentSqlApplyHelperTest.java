package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;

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

    @BeforeEach
    void setUp() throws Exception {
        helper = new AgentSqlApplyHelper();
        jdbcTemplate = new RecordingJdbcTemplate();
        setField(helper, "workspaceRoot", tempDir.toString());
        setField(helper, "jdbcTemplate", jdbcTemplate);
        setField(helper, "transactionManager", new ImmediateTransactionManager());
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

        int count = helper.applyRequired("train", PAGE_CODE, TASK_ID);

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

        int count = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 99L);

        assertEquals(2, count);
        assertEquals(2, jdbcTemplate.executed.size());
        assertTrue(jdbcTemplate.executed.get(0).contains("DELETE FROM sys_lc_data_service"));
        assertTrue(jdbcTemplate.executed.get(1).contains("vue_source = '<template><div>ok</div></template>'"));
        assertTrue(jdbcTemplate.executed.get(1).contains("WHERE id = 99"));
        assertFalse(jdbcTemplate.executed.get(1).contains("stale"));
    }

    @Test
    void onlineWriteAllowsMissingSqlWhenVueExists() throws Exception {
        Path vueFile = tempDir.resolve(TASK_ID).resolve("huidiandian-ui").resolve("src")
                .resolve("views").resolve("pc").resolve("dynamic").resolve("123")
                .resolve(PAGE_CODE + ".vue");
        Files.createDirectories(vueFile.getParent());
        Files.writeString(vueFile, "<template><div>only</div></template>", StandardCharsets.UTF_8);

        int count = helper.applyRequired("main", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 88L);

        assertEquals(1, count);
        assertTrue(jdbcTemplate.executed.get(0).contains("<template><div>only</div></template>"));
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

        int count = helper.applyRequired("train", PAGE_CODE, TASK_ID,
                AgentPromptMetadataHelper.SKILL_ONLINE_WRITE, 66L);

        assertEquals(3, count);
        assertEquals(3, jdbcTemplate.executed.size());
        assertTrue(jdbcTemplate.executed.get(0).contains("WHERE NOT EXISTS"));
        assertTrue(jdbcTemplate.executed.get(0).contains("code = 'api_stats_exam_overview'"));
        assertTrue(jdbcTemplate.executed.get(1).startsWith("UPDATE sys_lc_data_service SET"));
        assertFalse(jdbcTemplate.executed.stream().anyMatch(sql -> sql.startsWith("DELETE FROM sys_lc_data_service")));
        assertTrue(jdbcTemplate.executed.get(2).contains("WHERE id = 66"));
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

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class RecordingJdbcTemplate extends JdbcTemplate {

        private final List<String> executed = new ArrayList<>();

        private final List<String> dataSources = new ArrayList<>();

        @Override
        public void execute(String sql) {
            executed.add(sql);
            dataSources.add(DynamicDataSourceContextHolder.getDataSourceType());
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
