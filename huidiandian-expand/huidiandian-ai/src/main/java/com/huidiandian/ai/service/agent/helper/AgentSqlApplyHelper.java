package com.huidiandian.ai.service.agent.helper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.helper.SuiteSqlHelper;

/**
 * Claude 任务成功后的 SQL 统一落库。
 * <p>
 * Agent 只负责生成 {@code dataServiceSql/<pageCode>.sql}，Java 在工作区清理前
 * 按子系统数据源统一执行，避免模型漏执行或重复执行。
 *
 * @author huidiandian
 */
@Component
public class AgentSqlApplyHelper {

    private static final Logger log = LoggerFactory.getLogger(AgentSqlApplyHelper.class);

    private static final Pattern PAGE_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_-]{0,127}$");

    private static final Pattern TASK_ID_PATTERN = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    /**
     * 执行工作区页面 SQL 文件；文件缺失视为任务未完整交付。
     *
     * @param appKey   子系统 Key（决定目标物理库）
     * @param pageCode 页面编码
     * @param taskId   任务 ID
     * @return 实际执行的语句数
     */
    public int applyRequired(String appKey, String pageCode, String taskId) {
        Path sqlFile = resolveSqlFile(taskId, pageCode);
        if (!Files.isRegularFile(sqlFile)) {
            throw new ServiceException("工作区未生成落库 SQL: dataServiceSql/" + pageCode + ".sql");
        }
        String sql;
        try {
            sql = Files.readString(sqlFile, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ServiceException("读取落库 SQL 失败: " + e.getMessage());
        }
        if (StringUtils.isEmpty(sql) || StringUtils.isEmpty(sql.trim())) {
            throw new ServiceException("落库 SQL 文件为空: " + sqlFile.getFileName());
        }
        List<String> statements = SuiteSqlHelper.splitSqlStatements(sql);
        if (statements.isEmpty()) {
            throw new ServiceException("落库 SQL 无可执行语句: " + sqlFile.getFileName());
        }

        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            tx.executeWithoutResult(status -> {
                for (String statement : statements) {
                    if (StringUtils.isEmpty(statement) || StringUtils.isEmpty(statement.trim())) {
                        continue;
                    }
                    jdbcTemplate.execute(statement);
                }
            });
            log.info("已统一执行落库 SQL: taskId={}, pageCode={}, statements={}, file={}",
                    taskId, pageCode, statements.size(), sqlFile.getFileName());
            return statements.size();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("执行落库 SQL 失败: " + e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    Path resolveSqlFile(String taskId, String pageCode) {
        validateTaskId(taskId);
        validatePageCode(pageCode);
        Path root = Path.of(workspaceRoot).toAbsolutePath().normalize();
        Path taskDir = root.resolve(taskId).normalize();
        if (!taskDir.startsWith(root)) {
            throw new ServiceException("任务工作区路径越界");
        }
        Path sqlFile = taskDir.resolve("dataServiceSql").resolve(pageCode + ".sql").normalize();
        if (!sqlFile.startsWith(taskDir)) {
            throw new ServiceException("落库 SQL 路径越界");
        }
        return sqlFile;
    }

    private void validateTaskId(String taskId) {
        if (taskId == null || !TASK_ID_PATTERN.matcher(taskId).matches()) {
            throw new ServiceException("taskId 参数非法");
        }
    }

    private void validatePageCode(String pageCode) {
        if (pageCode == null || !PAGE_CODE_PATTERN.matcher(pageCode).matches()) {
            throw new ServiceException("pageCode 参数非法");
        }
    }
}
