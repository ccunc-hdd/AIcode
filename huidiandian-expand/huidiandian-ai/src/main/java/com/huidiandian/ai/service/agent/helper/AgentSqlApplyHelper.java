package com.huidiandian.ai.service.agent.helper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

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
 * Agent 负责生成 {@code dataServiceSql/<pageCode>.sql}（数据服务）与 {@code .vue} 文件；
 * 在线一键编写的 {@code vue_source} UPDATE 由本类根据工作区 Vue 文件生成，避免 Agent 重复转义。
 *
 * @author huidiandian
 */
@Component
public class AgentSqlApplyHelper {

    private static final Logger log = LoggerFactory.getLogger(AgentSqlApplyHelper.class);

    private static final Pattern PAGE_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_-]{0,127}$");

    private static final Pattern TASK_ID_PATTERN = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    private static final Pattern DATA_SERVICE_DELETE_PATTERN = Pattern.compile(
            "^delete\\s+from\\s+`?sys_lc_data_service`?\\b.*$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern DATA_SERVICE_INSERT_PATTERN = Pattern.compile(
            "^insert\\s+into\\s+`?sys_lc_data_service`?\\s*\\((.*)\\)\\s*values\\s*\\((.*)\\)\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    public int applyRequired(String appKey, String pageCode, String taskId) {
        return applyRequired(appKey, pageCode, taskId, null, null);
    }

    /**
     * @param skillCode 在线一键编写时从工作区 Vue 生成 vue_source UPDATE，并剔除 Agent SQL 中的同类语句
     * @param pageId    页面主键，供 UPDATE WHERE id
     */
    public int applyRequired(String appKey, String pageCode, String taskId, String skillCode, Long pageId) {
        if (AgentPromptMetadataHelper.SKILL_ONLINE_WRITE.equals(skillCode)) {
            return applyOnlineWrite(appKey, pageCode, taskId, pageId);
        }
        return applySqlFileRequired(appKey, pageCode, taskId);
    }

    int applyOnlineWrite(String appKey, String pageCode, String taskId, Long pageId) {
        Path vueFile = resolveVueFile(taskId, pageCode);
        if (!Files.isRegularFile(vueFile)) {
            throw new ServiceException("工作区未生成 Vue 源码: " + vueFile.getFileName());
        }
        String vueSource;
        try {
            vueSource = Files.readString(vueFile, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ServiceException("读取 Vue 源码失败: " + e.getMessage());
        }
        if (StringUtils.isEmpty(vueSource) || !vueSource.contains("<template")) {
            throw new ServiceException("Vue 源码不完整，缺少 template");
        }
        if (pageId == null || pageId <= 0L) {
            throw new ServiceException("pageId 不能为空，无法回写 vue_source");
        }

        List<String> statements = new ArrayList<>();
        Path sqlFile = resolveSqlFile(taskId, pageCode);
        if (Files.isRegularFile(sqlFile)) {
            String sql = readSqlLenient(sqlFile);
            if (StringUtils.isNotEmpty(sql)) {
                statements.addAll(filterAgentStatements(sql));
            }
        }
        statements.add(buildVueSourceUpdate(pageId, vueSource));
        return executeStatements(appKey, pageCode, taskId, "vue_source+" + pageCode, statements);
    }

    private int applySqlFileRequired(String appKey, String pageCode, String taskId) {
        Path sqlFile = resolveSqlFile(taskId, pageCode);
        if (!Files.isRegularFile(sqlFile)) {
            throw new ServiceException("工作区未生成落库 SQL: dataServiceSql/" + pageCode + ".sql");
        }
        List<String> statements = SuiteSqlHelper.splitSqlStatements(readSql(sqlFile));
        if (statements.isEmpty()) {
            throw new ServiceException("落库 SQL 无可执行语句: " + sqlFile.getFileName());
        }
        return executeStatements(appKey, pageCode, taskId, sqlFile.getFileName().toString(), statements);
    }

    private int executeStatements(String appKey, String pageCode, String taskId, String fileName,
                                  List<String> statements) {
        if (statements == null || statements.isEmpty()) {
            throw new ServiceException("落库 SQL 无可执行语句: " + fileName);
        }
        List<String> normalizedStatements = normalizeStatements(statements);
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            tx.executeWithoutResult(status -> {
                for (String statement : normalizedStatements) {
                    if (StringUtils.isEmpty(statement) || StringUtils.isEmpty(statement.trim())) {
                        continue;
                    }
                    jdbcTemplate.execute(statement);
                }
            });
            log.info("已统一执行落库 SQL: taskId={}, pageCode={}, statements={}, file={}",
                    taskId, pageCode, normalizedStatements.size(), fileName);
            return normalizedStatements.size();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("执行落库 SQL 失败: " + e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    List<String> normalizeStatements(List<String> statements) {
        List<String> normalized = new ArrayList<>();
        if (statements == null || statements.isEmpty()) {
            return normalized;
        }
        for (int i = 0; i < statements.size(); i++) {
            String statement = statements.get(i);
            if (StringUtils.isEmpty(statement) || StringUtils.isEmpty(statement.trim())) {
                continue;
            }
            if (isDataServiceDelete(statement) && hasFollowingDataServiceInsert(statements, i + 1)) {
                continue;
            }
            if (isDataServiceInsert(statement)) {
                normalized.addAll(rewriteDataServiceInsert(statement));
                continue;
            }
            normalized.add(statement);
        }
        return normalized;
    }

    private boolean hasFollowingDataServiceInsert(List<String> statements, int startIndex) {
        for (int i = startIndex; i < statements.size(); i++) {
            String next = statements.get(i);
            if (StringUtils.isEmpty(next) || StringUtils.isEmpty(next.trim())) {
                continue;
            }
            return isDataServiceInsert(next);
        }
        return false;
    }

    private boolean isDataServiceDelete(String statement) {
        return statement != null && DATA_SERVICE_DELETE_PATTERN.matcher(statement.trim()).matches();
    }

    private boolean isDataServiceInsert(String statement) {
        return statement != null && DATA_SERVICE_INSERT_PATTERN.matcher(statement.trim()).matches();
    }

    List<String> rewriteDataServiceInsert(String statement) {
        Matcher matcher = DATA_SERVICE_INSERT_PATTERN.matcher(statement == null ? "" : statement.trim());
        if (!matcher.matches()) {
            return List.of(statement);
        }
        List<String> columns = splitSqlCsv(matcher.group(1));
        List<String> values = splitSqlCsv(matcher.group(2));
        if (columns.isEmpty() || columns.size() != values.size()) {
            log.warn("sys_lc_data_service INSERT 解析失败，保留原语句执行");
            return List.of(statement);
        }
        Map<String, String> valueByColumn = new LinkedHashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            valueByColumn.put(normalizeColumnName(columns.get(i)), values.get(i).trim());
        }
        String codeValue = valueByColumn.get("code");
        if (StringUtils.isEmpty(codeValue)) {
            log.warn("sys_lc_data_service INSERT 缺少 code 列，保留原语句执行");
            return List.of(statement);
        }
        String insertSql = "INSERT INTO sys_lc_data_service (" + String.join(", ", columns) + ") SELECT "
                + String.join(", ", values)
                + " WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = " + codeValue + ")";
        StringBuilder updateSql = new StringBuilder("UPDATE sys_lc_data_service SET ");
        boolean first = true;
        for (int i = 0; i < columns.size(); i++) {
            String columnName = normalizeColumnName(columns.get(i));
            if ("id".equals(columnName) || "code".equals(columnName) || "create_time".equals(columnName)) {
                continue;
            }
            if (!first) {
                updateSql.append(", ");
            }
            first = false;
            updateSql.append(columnName).append(" = ").append(values.get(i).trim());
        }
        if (first) {
            return List.of(insertSql);
        }
        updateSql.append(" WHERE code = ").append(codeValue);
        return List.of(insertSql, updateSql.toString());
    }

    static List<String> splitSqlCsv(String raw) {
        List<String> parts = new ArrayList<>();
        if (raw == null) {
            return parts;
        }
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        int depth = 0;
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch == '\'') {
                current.append(ch);
                if (i + 1 < raw.length() && raw.charAt(i + 1) == '\'') {
                    current.append(raw.charAt(i + 1));
                    i++;
                    continue;
                }
                inQuote = !inQuote;
                continue;
            }
            if (!inQuote) {
                if (ch == '(') {
                    depth++;
                } else if (ch == ')' && depth > 0) {
                    depth--;
                } else if (ch == ',' && depth == 0) {
                    parts.add(current.toString().trim());
                    current.setLength(0);
                    continue;
                }
            }
            current.append(ch);
        }
        if (current.length() > 0) {
            parts.add(current.toString().trim());
        }
        return parts;
    }

    static String normalizeColumnName(String column) {
        if (column == null) {
            return "";
        }
        return column.trim().replace("`", "").toLowerCase(Locale.ROOT);
    }

    List<String> filterAgentStatements(String sql) {
        List<String> filtered = new ArrayList<>();
        for (String statement : SuiteSqlHelper.splitSqlStatements(sql)) {
            if (isVueSourceUpdate(statement)) {
                continue;
            }
            if (StringUtils.isNotEmpty(statement) && StringUtils.isNotEmpty(statement.trim())) {
                filtered.add(statement);
            }
        }
        return filtered;
    }

    static boolean isVueSourceUpdate(String statement) {
        if (statement == null) {
            return false;
        }
        String normalized = statement.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return normalized.contains("update sys_lc_page_source") && normalized.contains("vue_source");
    }

    static String buildVueSourceUpdate(Long pageId, String vueSource) {
        String escaped = vueSource.replace("'", "''");
        return "UPDATE sys_lc_page_source SET vue_source = '" + escaped
                + "', is_customized = '1', update_time = NOW() WHERE id = " + pageId;
    }

    Path resolveVueFile(String taskId, String pageCode) {
        validateTaskId(taskId);
        validatePageCode(pageCode);
        Path root = Path.of(workspaceRoot).toAbsolutePath().normalize();
        Path taskDir = root.resolve(taskId).normalize();
        if (!taskDir.startsWith(root)) {
            throw new ServiceException("任务工作区路径越界");
        }
        Path dynamicRoot = taskDir.resolve("huidiandian-ui").resolve("src").resolve("views")
                .resolve("pc").resolve("dynamic");
        if (Files.isDirectory(dynamicRoot)) {
            try (Stream<Path> walk = Files.walk(dynamicRoot, 2)) {
                Path found = walk
                        .filter(Files::isRegularFile)
                        .filter(path -> (pageCode + ".vue").equals(path.getFileName().toString()))
                        .findFirst()
                        .orElse(null);
                if (found != null) {
                    Path normalized = found.normalize();
                    if (!normalized.startsWith(taskDir)) {
                        throw new ServiceException("Vue 路径越界");
                    }
                    return normalized;
                }
            } catch (ServiceException e) {
                throw e;
            } catch (Exception e) {
                throw new ServiceException("查找 Vue 源码失败: " + e.getMessage());
            }
        }
        return dynamicRoot.resolve(pageCode).resolve(pageCode + ".vue").normalize();
    }

    private String readSqlLenient(Path sqlFile) {
        try {
            String sql = Files.readString(sqlFile, StandardCharsets.UTF_8);
            return sql == null ? "" : sql.trim();
        } catch (Exception e) {
            throw new ServiceException("读取落库 SQL 失败: " + e.getMessage());
        }
    }

    private String readSql(Path sqlFile) {
        try {
            String sql = Files.readString(sqlFile, StandardCharsets.UTF_8);
            if (StringUtils.isEmpty(sql) || StringUtils.isEmpty(sql.trim())) {
                throw new ServiceException("落库 SQL 文件为空: " + sqlFile.getFileName());
            }
            return sql;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("读取落库 SQL 失败: " + e.getMessage());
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
