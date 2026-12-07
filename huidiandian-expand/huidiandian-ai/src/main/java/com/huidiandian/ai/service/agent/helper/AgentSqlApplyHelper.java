package com.huidiandian.ai.service.agent.helper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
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

import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.Snowflake;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.helper.SuiteSqlHelper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;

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

    /**
     * 单轮回灌最多告知 Agent 的校验问题数。
     * <p>
     * 聚合可减少回灌轮次，但 Agent 幻觉生成几十条错误语句时全量回灌会白烧上下文；
     * 10 条足够一轮修完，剩余的下一轮再报。
     */
    static final int MAX_REPORTED_VALIDATION_ERRORS = 10;

    private static final Pattern TASK_ID_PATTERN = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    private static final Pattern DATA_SERVICE_DELETE_PATTERN = Pattern.compile(
            "^delete\\s+from\\s+`?sys_lc_data_service`?\\b.*$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** INSERT INTO sys_lc_data_service 前缀。 */
    private static final Pattern DATA_SERVICE_INSERT_TABLE_PATTERN = Pattern.compile(
            "^insert\\s+into\\s+`?sys_lc_data_service`?\\s*",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern DATA_SERVICE_UPDATE_HEAD_PATTERN = Pattern.compile(
            "^update\\s+`?sys_lc_data_service`?\\s+set\\s+",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern WHERE_NOT_EXISTS_TOKEN = Pattern.compile(
            "(?i)\\bwhere\\s+not\\s+exists\\b");

    private static final Pattern WHERE_TOKEN = Pattern.compile("(?i)\\bwhere\\b");

    private static final Pattern SELECT_TOKEN = Pattern.compile("(?i)\\bselect\\b");

    private static final Pattern VALUES_TOKEN = Pattern.compile("(?i)\\bvalues\\b");

    private static final Pattern FROM_TOKEN = Pattern.compile("(?i)\\bfrom\\b");

    private static final Pattern VUE_GET_LC_DATA_CODE = Pattern.compile(
            "\\b(?:getLcData|useDataService)\\s*\\(\\s*['\"](api_[a-zA-Z0-9_]+)['\"]");

    private static final Pattern VUE_SERVICE_CODE_ATTR = Pattern.compile(
            "service-code\\s*=\\s*[\"'](api_[a-zA-Z0-9_]+)[\"']", Pattern.CASE_INSENSITIVE);

    private static final Pattern VUE_DATA_SERVICE_URL = Pattern.compile(
            "/api/lc/data-service/(api_[a-zA-Z0-9_]+)");

    private static final Pattern SQL_DATA_SERVICE_CODE_LITERAL = Pattern.compile(
            "(?i)\\bcode\\s*=\\s*'([^']*(?:''[^']*)*)'");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired(required = false)
    private SysLcPageSourceMapper pageSourceMapper;

    @Value("${agent.claude.workspace-root:/data/ai-agent/workspaces}")
    private String workspaceRoot;

    /**
     * 落库执行结果：区分「数据服务个数」与「JDBC 语句条数」。
     * <p>
     * 工作区 1 条 {@code INSERT ... VALUES} 会幂等改写为 2 条 JDBC（INSERT+UPDATE）；
     * 在线编写再追加 1 条 {@code vue_source} UPDATE。用户查库应按数据服务 code 数核对，
     * 不要拿 JDBC 执行条数去对 {@code sys_lc_data_service} 行数。
     */
    public static final class SqlApplyResult {

        /** 工作区脚本中拟写入的数据服务条数（按 INSERT 计，约等于落库后的服务个数） */
        private final int dataServiceCount;

        /** 工作区原始 SQL 语句条数（含可能被跳过的 DELETE 等） */
        private final int workspaceStatementCount;

        /** 实际提交给 JDBC 的语句条数（含幂等改写与 vue_source） */
        private final int executedStatementCount;

        private final boolean includesVueSource;

        public SqlApplyResult(int dataServiceCount, int workspaceStatementCount, int executedStatementCount,
                              boolean includesVueSource) {
            this.dataServiceCount = dataServiceCount;
            this.workspaceStatementCount = workspaceStatementCount;
            this.executedStatementCount = executedStatementCount;
            this.includesVueSource = includesVueSource;
        }

        public int getDataServiceCount() {
            return dataServiceCount;
        }

        public int getWorkspaceStatementCount() {
            return workspaceStatementCount;
        }

        public int getExecutedStatementCount() {
            return executedStatementCount;
        }

        public boolean isIncludesVueSource() {
            return includesVueSource;
        }

        /**
         * 面向任务日志的中文摘要。
         * 仅在识别到数据服务 INSERT 时展示个数；识别不到则不写「0 个」，也不展示 JDBC 条数（易与库行数混淆）。
         */
        public String toUserLogMessage() {
            StringBuilder sb = new StringBuilder("[系统] ");
            if (dataServiceCount > 0) {
                sb.append("已落库数据服务 ").append(dataServiceCount).append(" 个");
                if (includesVueSource) {
                    sb.append("，并回写 vue_source");
                }
            } else if (includesVueSource) {
                sb.append("已回写 vue_source");
            } else if (executedStatementCount > 0) {
                sb.append("已执行落库 SQL");
            } else {
                sb.append("落库完成");
            }
            return sb.toString();
        }
    }

    public SqlApplyResult applyRequired(String appKey, String pageCode, String taskId) {
        return applyRequired(appKey, pageCode, taskId, null, null);
    }

    /**
     * @param skillCode 在线一键编写时从工作区 Vue 生成 vue_source UPDATE，并剔除 Agent SQL 中的同类语句
     * @param pageId    页面主键，供 UPDATE WHERE id
     */
    public SqlApplyResult applyRequired(String appKey, String pageCode, String taskId, String skillCode,
                                        Long pageId) {
        if (AgentPromptMetadataHelper.isOnlinePageSkill(skillCode)) {
            return applyOnlineWrite(appKey, pageCode, taskId, pageId);
        }
        return applySqlFileRequired(appKey, pageCode, taskId);
    }

    SqlApplyResult applyOnlineWrite(String appKey, String pageCode, String taskId, Long pageId) {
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
        String repairedVueSource = LowcodeVueTextUtil.repairVueSourceMultilineStringLiterals(vueSource);
        if (!repairedVueSource.equals(vueSource)) {
            try {
                Files.writeString(vueFile, repairedVueSource, StandardCharsets.UTF_8);
                log.info("已自动修复 Vue script 跨行字符串字面量: {}", vueFile.getFileName());
            } catch (Exception e) {
                throw new ServiceException("回写修复后的 Vue 源码失败: " + e.getMessage());
            }
            vueSource = repairedVueSource;
        }
        String scriptBlock = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
        String stringLiteralError = LowcodeVueTextUtil.detectUnterminatedStringLiterals(scriptBlock);
        if (StringUtils.isNotEmpty(stringLiteralError)) {
            throw new ServiceException("Vue 源码语法校验失败: " + stringLiteralError);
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
        int workspaceStatementCount = statements.size();
        int dataServiceCount = countDataServiceInserts(statements);
        assertVueDataServicesCovered(appKey, pageCode, vueSource, statements);
        statements.add(buildVueSourceUpdate(pageId, vueSource));
        return executeStatements(appKey, pageCode, taskId, "vue_source+" + pageCode, statements,
                dataServiceCount, workspaceStatementCount, true, pageId);
    }

    /**
     * 落库前门禁：Vue 已引用 {@code api_*} 数据服务时，必须在 dataServiceSql 中 upsert 或库中已存在，
     * 禁止只回写 vue_source 导致运行时「未找到编码」。
     */
    void assertVueDataServicesCovered(String appKey, String pageCode, String vueSource,
                                      List<String> statements) {
        List<String> missing = findUnresolvedVueServiceCodes(appKey, vueSource, statements);
        if (missing.isEmpty()) {
            return;
        }
        throw new ServiceException("Vue 引用了未落库的数据服务编码: " + String.join(", ", missing)
                + "。请在 dataServiceSql/" + pageCode + ".sql 中为每个 code 补充 "
                + "INSERT ... WHERE NOT EXISTS(code) + UPDATE ... WHERE code，且 code 与 Vue 完全一致。");
    }

    /**
     * 从 Vue 源码提取自定义数据服务编码（getLcData / service-code / 数据服务 URL）。
     */
    static Set<String> extractVueReferencedServiceCodes(String vueSource) {
        Set<String> codes = new LinkedHashSet<>();
        if (StringUtils.isEmpty(vueSource)) {
            return codes;
        }
        collectPatternMatches(VUE_GET_LC_DATA_CODE, vueSource, codes);
        collectPatternMatches(VUE_SERVICE_CODE_ATTR, vueSource, codes);
        collectPatternMatches(VUE_DATA_SERVICE_URL, vueSource, codes);
        return codes;
    }

    private static void collectPatternMatches(Pattern pattern, String text, Set<String> target) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            target.add(matcher.group(1));
        }
    }

    /**
     * 从落库语句中提取拟写入/更新的数据服务 code。
     */
    static Set<String> extractStatementServiceCodes(List<String> statements) {
        Set<String> codes = new LinkedHashSet<>();
        if (statements == null) {
            return codes;
        }
        for (String statement : statements) {
            String code = extractCodeFromDataServiceStatement(statement);
            if (StringUtils.isNotEmpty(code)) {
                codes.add(code);
            }
        }
        return codes;
    }

    static String extractCodeFromDataServiceStatement(String statement) {
        if (StringUtils.isEmpty(statement)) {
            return null;
        }
        Map<String, String> valueByColumn = parseDataServiceWriteValues(statement);
        if (valueByColumn != null && valueByColumn.containsKey("code")) {
            return unquoteSqlLiteral(valueByColumn.get("code"));
        }
        Matcher matcher = SQL_DATA_SERVICE_CODE_LITERAL.matcher(statement);
        if (matcher.find()) {
            return matcher.group(1).replace("''", "'");
        }
        return null;
    }

    List<String> findUnresolvedVueServiceCodes(String appKey, String vueSource, List<String> statements) {
        Set<String> referenced = extractVueReferencedServiceCodes(vueSource);
        if (referenced.isEmpty()) {
            return List.of();
        }
        Set<String> coveredBySql = extractStatementServiceCodes(statements);
        List<String> missing = new ArrayList<>();
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        DynamicDataSourceContextHolder.push(dsKey);
        try {
            for (String code : referenced) {
                if (coveredBySql.contains(code) || dataServiceExistsInDb(code)) {
                    continue;
                }
                missing.add(code);
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
        return missing;
    }

    private boolean dataServiceExistsInDb(String code) {
        if (jdbcTemplate == null || StringUtils.isEmpty(code)) {
            return false;
        }
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM sys_lc_data_service WHERE code = ? "
                            + "AND (del_flag = '0' OR del_flag IS NULL)",
                    Integer.class, code);
            return count != null && count > 0;
        } catch (Exception e) {
            log.warn("查询数据服务是否存在失败: code={}", code, e);
            return false;
        }
    }

    private SqlApplyResult applySqlFileRequired(String appKey, String pageCode, String taskId) {
        Path sqlFile = resolveSqlFile(taskId, pageCode);
        if (!Files.isRegularFile(sqlFile)) {
            throw new ServiceException("工作区未生成落库 SQL: dataServiceSql/" + pageCode + ".sql");
        }
        List<String> statements = SuiteSqlHelper.splitSqlStatements(readSql(sqlFile));
        if (statements.isEmpty()) {
            throw new ServiceException("落库 SQL 无可执行语句: " + sqlFile.getFileName());
        }
        int dataServiceCount = countDataServiceInserts(statements);
        return executeStatements(appKey, pageCode, taskId, sqlFile.getFileName().toString(), statements,
                dataServiceCount, statements.size(), false, null);
    }

    private SqlApplyResult executeStatements(String appKey, String pageCode, String taskId, String fileName,
                                             List<String> statements, int dataServiceCount,
                                             int workspaceStatementCount, boolean includesVueSource,
                                             Long pageId) {
        if (statements == null || statements.isEmpty()) {
            throw new ServiceException("落库 SQL 无可执行语句: " + fileName);
        }
        List<String> normalizedStatements = normalizeStatements(statements);
        String dsKey = AgentSnapshotHelper.resolveDataSourceKey(appKey);
        try {
            DynamicDataSourceContextHolder.push(dsKey);
            validateDataServiceCustomSql(statements, pageId);
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            int[] executedHolder = {0};
            tx.executeWithoutResult(status -> {
                for (String statement : normalizedStatements) {
                    if (StringUtils.isEmpty(statement) || StringUtils.isEmpty(statement.trim())) {
                        continue;
                    }
                    jdbcTemplate.execute(statement);
                    executedHolder[0]++;
                }
            });
            int executed = executedHolder[0];
            log.info("已统一执行落库 SQL: taskId={}, pageCode={}, dataServices={}, workspaceStatements={}, "
                            + "executedStatements={}, includesVueSource={}, file={}",
                    taskId, pageCode, dataServiceCount, workspaceStatementCount, executed,
                    includesVueSource, fileName);
            return new SqlApplyResult(dataServiceCount, workspaceStatementCount, executed, includesVueSource);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("执行落库 SQL 失败: " + e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private static final Pattern DATA_SERVICE_INSERT_ANY_PATTERN = Pattern.compile(
            "^insert\\s+into\\s+`?sys_lc_data_service`?\\b",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /**
     * 去掉 BOM 与前导 SQL 注释，便于识别以 {@code -- 说明} 开头的幂等脚本。
     */
    static String stripLeadingSqlNoise(String statement) {
        if (statement == null) {
            return "";
        }
        String s = statement.trim();
        if (!s.isEmpty() && s.charAt(0) == '\uFEFF') {
            s = s.substring(1).trim();
        }
        while (!s.isEmpty()) {
            if (s.startsWith("--")) {
                int nl = s.indexOf('\n');
                if (nl < 0) {
                    return "";
                }
                s = s.substring(nl + 1).trim();
                continue;
            }
            if (s.startsWith("/*")) {
                int end = s.indexOf("*/");
                if (end < 0) {
                    return "";
                }
                s = s.substring(end + 2).trim();
                continue;
            }
            break;
        }
        return s;
    }

    /** 统计工作区中写入 sys_lc_data_service 的 INSERT 条数（含 VALUES / SELECT 两种幂等写法）。 */
    static int countDataServiceInserts(List<String> statements) {
        if (statements == null || statements.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String statement : statements) {
            String body = stripLeadingSqlNoise(statement);
            if (!body.isEmpty() && DATA_SERVICE_INSERT_ANY_PATTERN.matcher(body).find()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 落库前对 dataService 写入语句中的 custom_sql 做物理列 + EXPLAIN 校验（与 W2 同源）。
     * 覆盖 {@code INSERT...VALUES}、线上 Skill 的 {@code INSERT...SELECT}、以及 {@code UPDATE ... SET custom_sql}。
     * 看起来像数据服务写入却解析不出 custom_sql 时拒绝落库（失败封闭，避免 Unknown column 漏到运行时）。
     * <p>
     * 校验失败不在此确定性改写 SQL；由 {@code AgentTaskQueueManager} 回灌 Agent 修复后重试落库。
     * <p>
     * 不做 fail-fast：一次校验完所有语句并聚合全部问题再抛出，让 Agent 一轮修完。
     * 逐条抛出会使「3 条 SQL 各错 1 处」耗掉 3 轮回灌（每轮一次完整 CLI 调用），
     * 而回灌上限只有 {@code agent.claude.sql-apply-repair-max} 次，极易直接判失败。
     */
    void validateDataServiceCustomSql(List<String> statements, Long pageId) {
        if (statements == null || statements.isEmpty() || sqlHelper == null) {
            return;
        }
        SysLcPageSource pageSource = loadPageSource(pageId);
        List<String> errors = new ArrayList<>();
        for (String statement : statements) {
            String body = stripLeadingSqlNoise(statement);
            if (body.isEmpty()) {
                continue;
            }
            boolean looksLikeInsert = DATA_SERVICE_INSERT_ANY_PATTERN.matcher(body).find();
            boolean looksLikeUpdate = body.toLowerCase(Locale.ROOT).startsWith("update")
                    && body.toLowerCase(Locale.ROOT).contains("sys_lc_data_service");
            if (!looksLikeInsert && !looksLikeUpdate) {
                continue;
            }
            if (errors.size() >= MAX_REPORTED_VALIDATION_ERRORS) {
                break;
            }
            Map<String, String> valueByColumn = parseDataServiceWriteValues(statement);
            if (valueByColumn == null) {
                if (looksLikeInsert || body.toLowerCase(Locale.ROOT).contains("custom_sql")) {
                    String preview = body.length() > 180 ? body.substring(0, 180) + "…" : body;
                    errors.add("无法解析数据服务落库语句中的 custom_sql，禁止落库"
                            + "（支持 INSERT VALUES / INSERT SELECT [WHERE NOT EXISTS] / UPDATE SET WHERE）"
                            + "；语句预览: " + preview.replace('\n', ' '));
                }
                continue;
            }
            if (!valueByColumn.containsKey("custom_sql")) {
                if (looksLikeInsert) {
                    errors.add("数据服务 INSERT 缺少 custom_sql 列，禁止落库"
                            + formatCodeSuffix(valueByColumn.get("code")));
                }
                continue;
            }
            String customSql = unquoteSqlLiteral(valueByColumn.get("custom_sql"));
            String codeLiteral = valueByColumn.get("code");
            if (StringUtils.isEmpty(customSql)) {
                errors.add("数据服务 custom_sql 为空，禁止落库" + formatCodeSuffix(codeLiteral));
                continue;
            }
            String check = sqlHelper.validateSql(customSql, pageSource);
            if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(check)) {
                String code = unquoteSqlLiteral(codeLiteral);
                log.warn("落库前 custom_sql 校验失败: code={}, detail={}", code, check);
                errors.add("数据服务 SQL 校验失败" + formatCodeSuffix(codeLiteral) + "：" + check);
            }
        }
        if (!errors.isEmpty()) {
            throw new ServiceException(formatValidationErrors(errors));
        }
    }

    /**
     * 聚合校验错误为单条消息。
     * <p>
     * 单条时保持原始文案不变（{@code AgentTaskQueueManager#isRepairableApplyFailure}
     * 按关键词判定是否可回灌，逐条原文均保留，聚合后关键词仍可命中）。
     */
    static String formatValidationErrors(List<String> errors) {
        if (errors.size() == 1) {
            return errors.get(0);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("数据服务 SQL 校验失败：共 ").append(errors.size())
                .append(" 处问题，请一次性全部修复后再结束本轮：\n");
        for (int i = 0; i < errors.size(); i++) {
            sb.append(i + 1).append(") ").append(errors.get(i)).append('\n');
        }
        if (errors.size() >= MAX_REPORTED_VALIDATION_ERRORS) {
            sb.append("（仅列出前 ").append(MAX_REPORTED_VALIDATION_ERRORS)
                    .append(" 处，修完后平台会重新校验剩余语句）\n");
        }
        return sb.toString();
    }

    private static String formatCodeSuffix(String codeLiteral) {
        String code = unquoteSqlLiteral(codeLiteral);
        return StringUtils.isEmpty(code) ? "" : "（code=" + code + "）";
    }

    private SysLcPageSource loadPageSource(Long pageId) {
        if (pageId == null || pageId <= 0L || pageSourceMapper == null) {
            return null;
        }
        try {
            return pageSourceMapper.selectById(pageId);
        } catch (Exception e) {
            log.warn("加载页面源码失败，validateSql 将不带 pageSource: pageId={}", pageId, e);
            return null;
        }
    }

    /**
     * 解析数据服务写入语句中的列值（VALUES / SELECT / UPDATE SET）。
     * 解析失败返回 null。
     */
    static Map<String, String> parseDataServiceWriteValues(String statement) {
        Map<String, String> values = parseDataServiceInsertValues(statement);
        if (values != null) {
            return values;
        }
        values = parseDataServiceInsertSelect(statement);
        if (values != null) {
            return values;
        }
        return parseDataServiceUpdateSet(statement);
    }

    /**
     * 解析 INSERT INTO sys_lc_data_service (...) VALUES (...) 的列值映射；解析失败返回 null。
     * 列清单与 VALUES 括号均按引号/括号深度扫描，避免 custom_sql 内嵌套 {@code ) SELECT}/{@code ) VALUES} 误伤。
     */
    static Map<String, String> parseDataServiceInsertValues(String statement) {
        String body = stripLeadingSqlNoise(statement);
        Matcher table = DATA_SERVICE_INSERT_TABLE_PATTERN.matcher(body);
        if (!table.find() || table.start() != 0) {
            return null;
        }
        int colsOpen = indexOfCharOutsideQuotes(body, '(', table.end());
        if (colsOpen < 0) {
            return null;
        }
        int colsClose = findMatchingParen(body, colsOpen);
        if (colsClose < 0) {
            return null;
        }
        int valuesKw = indexOfKeywordOutsideQuotes(body.substring(colsClose + 1), VALUES_TOKEN);
        if (valuesKw < 0) {
            return null;
        }
        int valuesKwAbs = colsClose + 1 + valuesKw;
        Matcher valuesMatcher = VALUES_TOKEN.matcher(body);
        valuesMatcher.region(valuesKwAbs, body.length());
        if (!valuesMatcher.lookingAt()) {
            return null;
        }
        int valsOpen = indexOfCharOutsideQuotes(body, '(', valuesMatcher.end());
        if (valsOpen < 0) {
            return null;
        }
        int valsClose = findMatchingParen(body, valsOpen);
        if (valsClose < 0) {
            return null;
        }
        String trailing = body.substring(valsClose + 1).trim();
        if (!trailing.isEmpty() && !trailing.equals(";")) {
            return null;
        }
        return zipColumnsAndValues(
                body.substring(colsOpen + 1, colsClose),
                body.substring(valsOpen + 1, valsClose));
    }

    /**
     * 解析 INSERT INTO sys_lc_data_service (...) SELECT ... [WHERE NOT EXISTS ...] 的列值映射。
     * <p>
     * {@code custom_sql} 常含业务侧 {@code WHERE NOT EXISTS} 与嵌套 {@code (...) SELECT}，
     * 必须按引号外层 + 括号深度截取，禁止非引号感知正则贪婪匹配。
     */
    static Map<String, String> parseDataServiceInsertSelect(String statement) {
        String body = stripLeadingSqlNoise(statement);
        Matcher table = DATA_SERVICE_INSERT_TABLE_PATTERN.matcher(body);
        if (!table.find() || table.start() != 0) {
            return null;
        }
        int colsOpen = indexOfCharOutsideQuotes(body, '(', table.end());
        if (colsOpen < 0) {
            return null;
        }
        int colsClose = findMatchingParen(body, colsOpen);
        if (colsClose < 0) {
            return null;
        }
        String afterCols = body.substring(colsClose + 1);
        int selectKw = indexOfKeywordOutsideQuotes(afterCols, SELECT_TOKEN);
        if (selectKw < 0) {
            return null;
        }
        Matcher selectMatcher = SELECT_TOKEN.matcher(afterCols);
        selectMatcher.region(selectKw, afterCols.length());
        if (!selectMatcher.lookingAt()) {
            return null;
        }
        String afterSelect = afterCols.substring(selectMatcher.end());
        int cut = indexOfKeywordOutsideQuotes(afterSelect, WHERE_NOT_EXISTS_TOKEN);
        String valuesCsv = cut < 0 ? afterSelect.trim() : afterSelect.substring(0, cut).trim();
        if (valuesCsv.isEmpty()) {
            return null;
        }
        return zipColumnsAndValues(body.substring(colsOpen + 1, colsClose), valuesCsv);
    }

    /**
     * 解析 UPDATE sys_lc_data_service SET ... WHERE ...；至少能取出 custom_sql / code。
     * SET 与 WHERE 的分界按引号外层 {@code WHERE} 截取，避免 custom_sql 内 WHERE 误伤。
     */
    static Map<String, String> parseDataServiceUpdateSet(String statement) {
        String body = stripLeadingSqlNoise(statement);
        Matcher head = DATA_SERVICE_UPDATE_HEAD_PATTERN.matcher(body);
        if (!head.find() || head.start() != 0) {
            return null;
        }
        String afterSet = body.substring(head.end());
        int whereAt = indexOfKeywordOutsideQuotes(afterSet, WHERE_TOKEN);
        if (whereAt < 0) {
            return null;
        }
        Matcher whereMatcher = WHERE_TOKEN.matcher(afterSet);
        whereMatcher.region(whereAt, afterSet.length());
        if (!whereMatcher.lookingAt()) {
            return null;
        }
        String setClause = afterSet.substring(0, whereAt).trim();
        String whereClause = afterSet.substring(whereMatcher.end()).trim();
        if (setClause.isEmpty()) {
            return null;
        }
        Map<String, String> valueByColumn = new LinkedHashMap<>();
        for (String assignment : splitSqlCsv(setClause)) {
            int eq = indexOfAssignmentEquals(assignment);
            if (eq <= 0) {
                continue;
            }
            String column = normalizeColumnName(assignment.substring(0, eq));
            String value = assignment.substring(eq + 1).trim();
            if (!column.isEmpty()) {
                valueByColumn.put(column, value);
            }
        }
        Matcher codeMatcher = Pattern.compile(
                "(?i)\\bcode\\s*=\\s*('[^']*(?:''[^']*)*'|\"[^\"]*\"|`[^`]*`|[A-Za-z0-9_]+)")
                .matcher(whereClause);
        if (codeMatcher.find() && !valueByColumn.containsKey("code")) {
            valueByColumn.put("code", codeMatcher.group(1).trim());
        }
        return valueByColumn.isEmpty() ? null : valueByColumn;
    }

    /**
     * 从 {@code openParenIndex} 指向的 {@code '('} 起，找到与之匹配的右括号（跳过字符串）。
     */
    static int findMatchingParen(String sql, int openParenIndex) {
        if (sql == null || openParenIndex < 0 || openParenIndex >= sql.length()
                || sql.charAt(openParenIndex) != '(') {
            return -1;
        }
        boolean inQuote = false;
        int depth = 0;
        for (int i = openParenIndex; i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (ch == '\'') {
                if (inQuote && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                    i++;
                    continue;
                }
                inQuote = !inQuote;
                continue;
            }
            if (inQuote) {
                continue;
            }
            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** 从 {@code from} 起找第一个不在单引号内的目标字符。 */
    static int indexOfCharOutsideQuotes(String sql, char target, int from) {
        if (sql == null || from >= sql.length()) {
            return -1;
        }
        boolean inQuote = false;
        for (int i = Math.max(0, from); i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (ch == '\'') {
                if (inQuote && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                    i++;
                    continue;
                }
                inQuote = !inQuote;
                continue;
            }
            if (!inQuote && ch == target) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 在 SQL 片段中查找关键字首次出现位置（跳过单引号字符串，支持 {@code ''} 转义）。
     * 找不到返回 -1。
     */
    static int indexOfKeywordOutsideQuotes(String sql, Pattern keyword) {
        if (sql == null || sql.isEmpty() || keyword == null) {
            return -1;
        }
        boolean inQuote = false;
        for (int i = 0; i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (ch == '\'') {
                if (inQuote && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                    i++;
                    continue;
                }
                inQuote = !inQuote;
                continue;
            }
            if (inQuote) {
                continue;
            }
            Matcher m = keyword.matcher(sql);
            m.region(i, sql.length());
            if (m.lookingAt()) {
                return i;
            }
        }
        return -1;
    }

    private static Map<String, String> zipColumnsAndValues(String columnsCsv, String valuesCsv) {
        List<String> columns = splitSqlCsv(columnsCsv);
        List<String> values = splitSqlCsv(valuesCsv);
        if (columns.isEmpty() || columns.size() != values.size()) {
            return null;
        }
        Map<String, String> valueByColumn = new LinkedHashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            valueByColumn.put(normalizeColumnName(columns.get(i)), values.get(i).trim());
        }
        return valueByColumn;
    }

    /** SET 子句中第一个不在引号内的 {@code =}。 */
    static int indexOfAssignmentEquals(String assignment) {
        if (assignment == null) {
            return -1;
        }
        boolean inQuote = false;
        for (int i = 0; i < assignment.length(); i++) {
            char ch = assignment.charAt(i);
            if (ch == '\'') {
                if (i + 1 < assignment.length() && assignment.charAt(i + 1) == '\'') {
                    i++;
                    continue;
                }
                inQuote = !inQuote;
                continue;
            }
            if (!inQuote && ch == '=') {
                return i;
            }
        }
        return -1;
    }

    /** 去掉 SQL 字符串字面量外层引号，并将 '' 还原为 '。 */
    static String unquoteSqlLiteral(String literal) {
        if (literal == null) {
            return null;
        }
        String trimmed = literal.trim();
        if (trimmed.length() >= 2 && trimmed.charAt(0) == '\'' && trimmed.charAt(trimmed.length() - 1) == '\'') {
            return trimmed.substring(1, trimmed.length() - 1).replace("''", "'");
        }
        return trimmed;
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
            String prepared = assignServerSideDataServiceId(statement);
            if (isDataServiceInsert(prepared)) {
                normalized.addAll(rewriteDataServiceInsert(prepared));
                continue;
            }
            normalized.add(prepared);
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
        return statement != null
                && DATA_SERVICE_DELETE_PATTERN.matcher(stripLeadingSqlNoise(statement)).matches();
    }

    private boolean isDataServiceInsert(String statement) {
        return statement != null && parseDataServiceInsertValues(statement) != null;
    }

    /**
     * 把数据服务 INSERT 的 {@code id} 覆盖为服务端雪花 id。
     * <p>
     * Agent 无从得知库中已占用的主键，只能按 {@code page_id} 递推臆造 id，撞 PRIMARY 后整轮回灌重跑
     * （一次 CLI 调用 + 一次上下文压缩）。{@code WHERE NOT EXISTS(code)} 只防 code 重复，防不住 id 重复，
     * 故主键改由平台在落库前统一接管；同 code 已存在时 INSERT 被跳过、UPDATE 不改 id，幂等语义不变。
     * <p>
     * 兼容 {@code INSERT ... VALUES (...)} 与 {@code INSERT ... SELECT ... [WHERE NOT EXISTS ...]} 两种写法；
     * 非数据服务 INSERT、无 id 列或解析失败时原样返回。
     */
    static String assignServerSideDataServiceId(String statement) {
        if (StringUtils.isEmpty(statement)) {
            return statement;
        }
        String body = stripLeadingSqlNoise(statement);
        Matcher table = DATA_SERVICE_INSERT_TABLE_PATTERN.matcher(body);
        if (!table.find() || table.start() != 0) {
            return statement;
        }
        int colsOpen = indexOfCharOutsideQuotes(body, '(', table.end());
        if (colsOpen < 0) {
            return statement;
        }
        int colsClose = findMatchingParen(body, colsOpen);
        if (colsClose < 0) {
            return statement;
        }
        List<String> columns = splitSqlCsv(body.substring(colsOpen + 1, colsClose));
        int idIndex = -1;
        for (int i = 0; i < columns.size(); i++) {
            if ("id".equals(normalizeColumnName(columns.get(i)))) {
                idIndex = i;
                break;
            }
        }
        if (idIndex < 0) {
            return statement;
        }
        int[] segment = locateDataServiceValueSegment(body, colsClose);
        if (segment == null) {
            return statement;
        }
        List<String> values = splitSqlCsv(body.substring(segment[0], segment[1]));
        if (values.size() != columns.size()) {
            return statement;
        }
        // id 项附着 FROM 子句（如唯一列 + FROM DUAL）时无法安全替换，交由原语句执行
        if (indexOfKeywordOutsideQuotes(values.get(idIndex), FROM_TOKEN) >= 0) {
            return statement;
        }
        values.set(idIndex, Long.toString(Snowflake.getInstance().nextId()));
        // 值区间两侧的空白已被 splitSqlCsv 去掉，需补回，否则会拼出 SELECT1234 / 'x'WHERE
        return body.substring(0, segment[0]) + " " + String.join(", ", values) + " "
                + body.substring(segment[1]);
    }

    /**
     * 定位数据服务 INSERT 的值 CSV 区间 {@code [start, end)}：VALUES 括号内层，或 SELECT 到 WHERE NOT EXISTS 之间。
     */
    private static int[] locateDataServiceValueSegment(String body, int colsClose) {
        String afterCols = body.substring(colsClose + 1);
        int valuesKw = indexOfKeywordOutsideQuotes(afterCols, VALUES_TOKEN);
        if (valuesKw >= 0) {
            Matcher valuesMatcher = VALUES_TOKEN.matcher(body);
            valuesMatcher.region(colsClose + 1 + valuesKw, body.length());
            if (!valuesMatcher.lookingAt()) {
                return null;
            }
            int valsOpen = indexOfCharOutsideQuotes(body, '(', valuesMatcher.end());
            if (valsOpen < 0) {
                return null;
            }
            int valsClose = findMatchingParen(body, valsOpen);
            return valsClose < 0 ? null : new int[]{valsOpen + 1, valsClose};
        }
        int selectKw = indexOfKeywordOutsideQuotes(afterCols, SELECT_TOKEN);
        if (selectKw < 0) {
            return null;
        }
        Matcher selectMatcher = SELECT_TOKEN.matcher(afterCols);
        selectMatcher.region(selectKw, afterCols.length());
        if (!selectMatcher.lookingAt()) {
            return null;
        }
        int start = colsClose + 1 + selectMatcher.end();
        int cut = indexOfKeywordOutsideQuotes(body.substring(start), WHERE_NOT_EXISTS_TOKEN);
        return new int[]{start, cut < 0 ? body.length() : start + cut};
    }

    List<String> rewriteDataServiceInsert(String statement) {
        String body = stripLeadingSqlNoise(statement);
        Map<String, String> valueByColumn = parseDataServiceInsertValues(body);
        if (valueByColumn == null) {
            log.warn("sys_lc_data_service INSERT 解析失败，保留原语句执行");
            return List.of(statement);
        }
        Matcher table = DATA_SERVICE_INSERT_TABLE_PATTERN.matcher(body);
        if (!table.find() || table.start() != 0) {
            return List.of(statement);
        }
        int colsOpen = indexOfCharOutsideQuotes(body, '(', table.end());
        int colsClose = findMatchingParen(body, colsOpen);
        int valuesKw = indexOfKeywordOutsideQuotes(body.substring(colsClose + 1), VALUES_TOKEN);
        int valuesKwAbs = colsClose + 1 + valuesKw;
        Matcher valuesMatcher = VALUES_TOKEN.matcher(body);
        valuesMatcher.region(valuesKwAbs, body.length());
        if (!valuesMatcher.lookingAt()) {
            return List.of(statement);
        }
        int valsOpen = indexOfCharOutsideQuotes(body, '(', valuesMatcher.end());
        int valsClose = findMatchingParen(body, valsOpen);
        List<String> columns = splitSqlCsv(body.substring(colsOpen + 1, colsClose));
        List<String> values = splitSqlCsv(body.substring(valsOpen + 1, valsClose));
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
