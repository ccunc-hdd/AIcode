package com.huidiandian.ai.service.agent.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
