package com.huidiandian.ai.service.lowcode.helper;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.utils.ExceptionUtil;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * SqlHelper 辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeSqlHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeSqlHelper.class);

    private static final Pattern FROM_MAIN_TABLE = Pattern.compile(
            "(?is)\\bFROM\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b");
    private static final Pattern T_COLUMN_REF = Pattern.compile("\\bt\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b");
    private static final Pattern MISJOIN_DEPT_ON_NAME = Pattern.compile(
            "(?is)LEFT\\s+JOIN\\s+sys_dept\\s+\\w+\\s+ON\\s+\\w+\\.dept_id\\s*=\\s*t\\.([a-zA-Z_][a-zA-Z0-9_]*)");
    private static final Pattern MISJOIN_USER_ON_NAME = Pattern.compile(
            "(?is)LEFT\\s+JOIN\\s+sys_user\\s+\\w+\\s+ON\\s+\\w+\\.user_id\\s*=\\s*t\\.([a-zA-Z_][a-zA-Z0-9_]*)");
    /**
     * 提取 FROM / JOIN / UPDATE 后的物理表名
     */
    private static final Pattern SQL_TABLE_REF = Pattern.compile(
            "(?is)\\b(?:FROM|JOIN|UPDATE)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b");
    /**
     * 工作门户阶段角标：标量子查询片段
     */
    private static final Pattern PORTAL_STAGE_SUBQUERY = Pattern.compile(
            "(?is)COALESCE\\(\\(SELECT\\s+COUNT\\(1\\)\\s+FROM\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s+t\\s+WHERE\\s+([^)]+?)\\)\\s*,\\s*0\\)\\s+AS\\s+([a-zA-Z_][a-zA-Z0-9_]*)");
    private static final Pattern PORTAL_STAGE_COUNT_SQL = Pattern.compile(
            "(?is)COALESCE\\(\\(SELECT\\s+COUNT\\(1\\)\\s+FROM\\s+[a-zA-Z_][a-zA-Z0-9_]*\\s+t\\s+WHERE");

    /**
     * SQL 中允许引用的平台系统表（非低代码业务表）
     */
    private static final Set<String> SYSTEM_SQL_TABLES = Set.of("sys_dept", "sys_user");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private LowcodeModelTableRegistry modelTableRegistry;

    @Autowired
    private LowcodePortalTableResolver portalTableResolver;

    public List<String> extractSqls(String content) {
        List<String> sqls = new ArrayList<>();
        if (StringUtils.isEmpty(content)) {
            return sqls;
        }
        String target = extractSqlsBlock(content);

        Pattern fenced = Pattern.compile("```(?:sql)?\\s*([\\s\\S]+?)\\s*```", Pattern.CASE_INSENSITIVE);
        Matcher matcher = fenced.matcher(target);
        while (matcher.find()) {
            appendSqlIfValid(sqls, matcher.group(1).trim());
        }

        if (sqls.isEmpty()) {
            Pattern labeled = Pattern.compile(
                    "(?is)SQL\\s*语句[：:]\\s*([\\s\\S]*?)(?=\\n\\s*-\\s*请求参数|\\n###\\s*服务|$)");
            matcher = labeled.matcher(target);
            while (matcher.find()) {
                appendSqlIfValid(sqls, matcher.group(1).trim());
            }
        }

        if (sqls.isEmpty()) {
            for (String scanned : extractSqlsByLineScan(target)) {
                appendSqlIfValid(sqls, scanned);
            }
        }
        return sqls;
    }

    /**
     * 步骤 1.1 接口方案表中是否存在「是否需要自定义服务 = 是」的行。
     */
    public boolean step11RequiresCustomSql(String step11Result) {
        if (StringUtils.isEmpty(step11Result)) {
            return true;
        }
        Pattern yesRow = Pattern.compile("\\|[^\\n]+\\|[^\\n]+\\|\\s*是\\s*\\|", Pattern.MULTILINE);
        if (yesRow.matcher(step11Result).find()) {
            return true;
        }
        if (step11Result.matches("(?is).*是否需要自定义服务[^\\n=]*=\\s*是.*")) {
            return true;
        }
        return false;
    }

    /**
     * AI 明确表示无需自定义 SQL（与步骤 1.1 全为默认列表/通用接口一致）。
     */
    public boolean isExplicitNoSqlResponse(String content) {
        if (StringUtils.isEmpty(content)) {
            return false;
        }
        String lower = content.toLowerCase();
        String[] keywords = {
            "无需自定义", "无需编写", "不需要自定义", "不需自定义", "不编写任何 sql", "不编写sql",
            "无自定义 sql", "无自定义sql", "no custom sql", "no sql", "无sql", "none", "无需", "不需"
        };
        for (String keyword : keywords) {
            if (lower.contains(keyword)) {
                return true;
            }
        }
        if (content.contains("<sqls>") && !content.toUpperCase().contains("SELECT")
                && !content.toUpperCase().contains("UPDATE")) {
            return content.contains("无需") || content.contains("默认列表") || content.contains("通用接口")
                    || content.contains("无需自定义");
        }
        return false;
    }

    private String extractSqlsBlock(String content) {
        int startIdx = content.indexOf("<sqls>");
        int endIdx = content.indexOf("</sqls>");
        if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
            return content.substring(startIdx + 6, endIdx);
        }
        startIdx = content.indexOf("<sql_block>");
        endIdx = content.indexOf("</sql_block>");
        if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
            return content.substring(startIdx + "<sql_block>".length(), endIdx);
        }
        return content;
    }

    private void appendSqlIfValid(List<String> sqls, String sql) {
        if (StringUtils.isEmpty(sql)) {
            return;
        }
        String cleaned = sql.replaceAll("(?m)^\\s*```(?:sql)?\\s*$", "")
                .replaceAll("(?m)^\\s*```\\s*$", "").trim();
        List<String> scanned = extractSqlsByLineScan(cleaned);
        if (!scanned.isEmpty()) {
            for (String item : scanned) {
                addSqlStatement(sqls, item);
            }
            return;
        }
        addSqlStatement(sqls, cleaned);
    }

    private void addSqlStatement(List<String> sqls, String sql) {
        String cleaned = cleanSqlStatement(sql);
        if (cleaned.toUpperCase().startsWith("SELECT") || cleaned.toUpperCase().startsWith("UPDATE")) {
            sqls.add(cleaned);
        }
    }

    private List<String> extractSqlsByLineScan(String target) {
        List<String> result = new ArrayList<>();
        String[] lines = target.split("\n");
        StringBuilder sb = new StringBuilder();
        boolean recording = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("-- service:")) {
                if (sb.length() > 0) {
                    addSqlStatement(result, sb.toString());
                    sb = new StringBuilder();
                }
                recording = false;
                continue;
            }
            if (isSqlSectionBoundary(trimmed)) {
                if (sb.length() > 0) {
                    addSqlStatement(result, sb.toString());
                    sb = new StringBuilder();
                }
                recording = false;
                continue;
            }
            if (trimmed.toUpperCase().startsWith("SELECT") || trimmed.toUpperCase().startsWith("UPDATE")) {
                recording = true;
            }
            if (recording) {
                sb.append(line).append("\n");
                if (trimmed.endsWith(";")) {
                    addSqlStatement(result, sb.toString());
                    sb = new StringBuilder();
                    recording = false;
                }
            }
        }
        if (sb.length() > 0) {
            addSqlStatement(result, sb.toString());
        }
        return result;
    }

    private String cleanSqlStatement(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return "";
        }
        String cleaned = sql.trim();
        while (cleaned.endsWith(";")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        return cleaned;
    }

    private boolean isSqlSectionBoundary(String trimmed) {
        if (StringUtils.isEmpty(trimmed)) {
            return false;
        }
        return trimmed.startsWith("###")
                || trimmed.startsWith("- 请求参数")
                || trimmed.startsWith("- 响应参数")
                || trimmed.startsWith("请求参数")
                || trimmed.startsWith("响应参数")
                || (trimmed.startsWith("-") && trimmed.contains("编码建议"));
    }

    /**
     * 校验前自动修正：将裸写的 {@code t.col = :col} 补全为可选参数模板， 与提示词 3.3 红线三保持一致。
     */
    public String autoFixSql(String sql) {
        return autoFixSql(sql, null);
    }

    public String autoFixSql(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        String fixed = resolveSqlTableNames(sql, source);
        fixed = wrapBareEqualityFilters(fixed);
        fixed = sanitizePortalStageCountSql(fixed);
        fixed = simplifyRedundantJoinsForDirectColumns(fixed, source);
        return fixed;
    }

    private String resolveSqlTableNames(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql) || source == null || portalTableResolver == null || modelTableRegistry == null) {
            return sql;
        }
        List<SysLcModelTable> scopedTables = modelTableRegistry.loadRegisteredModelTables(source, null);
        if (scopedTables == null || scopedTables.isEmpty()) {
            return sql;
        }
        Set<String> referenced = extractSqlTableNames(sql);
        Set<String> registered = modelTableRegistry.loadRegisteredTableNames(source, null);
        String result = sql;
        for (String table : referenced) {
            if (SYSTEM_SQL_TABLES.contains(table) || registered.contains(table)) {
                continue;
            }
            String resolved = portalTableResolver.resolveRegisteredTableName(table, null, scopedTables);
            if (StringUtils.isNotEmpty(resolved) && !resolved.equals(table)) {
                result = result.replaceAll("\\b" + Pattern.quote(table) + "\\b", resolved);
                log.info("SQL 自动纠错：将臆造表名 {} 映射为注册表名 {}", table, resolved);
            }
        }
        return result;
    }

    /**
     * 工作门户阶段角标 SQL：剥离子查询 WHERE 中不在白名单的臆造列（如按阶段语义拼出的日期列）。
     */
    public String sanitizePortalStageCountSql(String sql) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null
                || !PORTAL_STAGE_COUNT_SQL.matcher(sql).find()) {
            return sql;
        }
        Matcher matcher = PORTAL_STAGE_SUBQUERY.matcher(sql);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String tableName = matcher.group(1);
            String whereClause = matcher.group(2).trim();
            String alias = matcher.group(3);
            Set<String> allowed = modelTableRegistry.loadTableColumnsByName(tableName);
            String sanitizedWhere = sanitizePortalSubqueryWhere(whereClause, allowed);
            if (!whereClause.equals(sanitizedWhere)) {
                changed = true;
            }
            String replacement = "COALESCE((SELECT COUNT(1) FROM " + tableName + " t WHERE "
                    + sanitizedWhere + "), 0) AS " + alias;
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        if (changed) {
            log.info("已剥离工作门户阶段角标 SQL 中的臆造过滤列");
        }
        return changed ? sb.toString() : sql;
    }

    private String sanitizePortalSubqueryWhere(String whereClause, Set<String> allowed) {
        if (allowed == null || allowed.isEmpty()) {
            return "t.del_flag = '0'";
        }
        String[] parts = whereClause.split("(?i)\\s+AND\\s+");
        List<String> kept = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.matches("(?i)t\\.del_flag\\s*=.*")) {
                kept.add(trimmed);
                continue;
            }
            Matcher colMatcher = T_COLUMN_REF.matcher(trimmed);
            if (!colMatcher.find()) {
                continue;
            }
            String col = colMatcher.group(1);
            if (allowed.contains(col) || allowed.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                kept.add(trimmed);
            }
        }
        if (kept.isEmpty()) {
            return "t.del_flag = '0'";
        }
        return String.join(" AND ", kept);
    }

    /**
     * 对 &lt;sqls&gt; 块内每条 SQL 执行 {@link #autoFixSql}，并写回原文。
     */
    public String applyAutoFixToSqlBlock(String content) {
        return applyAutoFixToSqlBlock(content, null);
    }

    public String applyAutoFixToSqlBlock(String content, SysLcPageSource source) {
        if (StringUtils.isEmpty(content)) {
            return content;
        }
        List<String> sqls = extractSqls(content);
        String result = content;
        for (String sql : sqls) {
            String fixed = autoFixSql(sql, source);
            if (!sql.equals(fixed)) {
                log.info("已自动修正 SQL: {}", fixed);
                result = result.replace(sql, fixed);
            }
        }
        return result;
    }

    public String validateSql(String sql) {
        return validateSql(sql, null);
    }

    public String validateSql(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql)) {
            return "SQL语句为空";
        }

        sql = autoFixSql(sql, source);

        String tableNameError = validateReferencedTables(sql, source);
        if (tableNameError != null) {
            return tableNameError;
        }

        String physicalColumnError = validateMainTablePhysicalColumns(sql, source);
        if (physicalColumnError != null) {
            return physicalColumnError;
        }

        // 安全校验：先剥离注释和字符串字面量，再做关键字扫描，
        // 避免注释/字段值中含 delete 等词被误拦截。
        String sqlForCheck = stripCommentsAndStrings(sql);
        String firstToken = getFirstSqlToken(sqlForCheck);
        if (!"select".equalsIgnoreCase(firstToken)) {
            return "安全拦截：数据服务只允许 SELECT 查询语句，检测到非查询操作: " + firstToken.toUpperCase();
        }
        // 双重防护：对净 SQL token 再做关键字黑名单扫描
        String lowerSql = sqlForCheck.toLowerCase();
        String[] bannedKeywords = {
            "delete", "drop", "alter", "truncate", "create",
            "rollback", "rename", "grant", "revoke", "commit"
        };
        for (String keyword : bannedKeywords) {
            if (lowerSql.matches("(?s).*\\b" + keyword + "\\b.*")) {
                return "安全拦截：数据服务不允许执行修改数据库结构或高危管理操作！检测到敏感词: " + keyword;
            }
        }

        try {
            String explainSql = prepareExplainSql(sql);
            jdbcTemplate.execute("EXPLAIN " + explainSql);
            return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
        } catch (Exception e) {
            log.debug("SQL EXPLAIN 校验失败: {}", extractDbErrorMessage(e));
            return buildValidationErrorMessage(extractDbErrorMessage(e), sql);
        }
    }

    /**
     * EXPLAIN Dry-run：占位符替换为空字符串，避免 {@code col = NULL} 语法问题。
     */
    private String prepareExplainSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        String explainSql = sql;
        Set<String> params = extractSqlParams(sql);
        for (String param : params) {
            String replacement;
            String lower = param.toLowerCase();
            if (lower.contains("time") || lower.contains("date") || lower.contains("gmt") || lower.contains("day")) {
                replacement = "'2000-01-01 00:00:00'";
            } else {
                replacement = "''";
            }
            explainSql = explainSql.replaceAll(":" + Pattern.quote(param) + "\\b", replacement);
        }
        explainSql = explainSql.replaceAll(":[a-zA-Z_][a-zA-Z0-9_]*", "''");
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+\\d+(\\s*,\\s*\\d+)?", "");
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+''", "");
        explainSql = explainSql.replaceAll("(?i)\\bOFFSET\\b\\s+\\d+", "");
        explainSql = explainSql.replaceAll("(?i)\\bOFFSET\\b\\s+''", "");
        return explainSql;
    }

    /**
     * 将 {@code t.field = :param} 补全为
     * {@code ( :param IS NULL OR :param = '' OR t.field = :param )}。 已包含
     * {@code :param IS NULL} 前缀的片段不再重复包裹。
     */
    private String wrapBareEqualityFilters(String sql) {
        String alias = extractMainTableAlias(sql);
        Pattern pattern = Pattern.compile("\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*:([a-zA-Z_][a-zA-Z0-9_]*)\\b");
        Matcher matcher = pattern.matcher(sql);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String col = matcher.group(1);
            String param = matcher.group(2);
            int start = matcher.start();
            String prefix = sql.substring(Math.max(0, start - 80), start);
            String replacement;
            if (prefix.contains(":" + param + " IS NULL")) {
                replacement = matcher.group(0);
            } else {
                replacement = "( :" + param + " IS NULL OR :" + param + " = '' OR " + alias + "." + col + " = :" + param + " )";
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String buildValidationErrorMessage(String dbMessage, String sql) {
        String hint = "";
        if (dbMessage != null && dbMessage.contains("= NULL")) {
            hint = "\n【修正提示】Dry-run 将占位符替换后出现了 '= NULL'。"
                    + "请将所有 WHERE 过滤改为可选参数模板："
                    + "( :param IS NULL OR :param = '' OR t.field = :param )";
        } else if (dbMessage != null && isTableOrColumnNotExist(dbMessage)) {
            hint = "\n【修正提示】表或列不存在，请严格对照附录 B 物理表名与字段白名单（数据来源于 sys_lc_model_column）。"
                    + "如果该列在物理表中不存在但前端需要展示，在 SELECT 中必须改写为 '' AS 列名 或 NULL AS 列名，或者直接从 SELECT 中删除该列；"
                    + "如果是 WHERE/ON/GROUP BY/ORDER BY 等条件列在表中不存在，必须彻底从 SQL 中删除该过滤/排序/关联条件！"
                    + "禁止臆造 create_by/update_by 等未在模型中定义的列；"
                    + "禁止自行拼接英文表名（如 lc_person）；"
                    + "子表列表请用主表外键（如 gzjh_id）过滤，勿用主表字段（如 gzlc）；"
                    + "若 fzbmmc/fzr 等为子表物理列则直接 SELECT t.xxx，禁止 JOIN sys_dept/sys_user。";
            hint += buildUnknownColumnTableHint(sql);
        }
        return dbMessage + hint + "\nDry-run SQL: " + prepareExplainSql(sql);
    }

    /**
     * 从异常链提取数据库原始报错，避免 Spring 包装后只剩 bad SQL grammar。
     */
    private String extractDbErrorMessage(Exception e) {
        String root = ExceptionUtil.getRootErrorMessage(e);
        if (StringUtils.isNotEmpty(root) && !"null".equals(root) && isActionableDbMessage(root)) {
            return root;
        }
        Throwable current = e;
        while (current != null) {
            if (current instanceof SQLException sqlEx) {
                String sqlState = sqlEx.getSQLState();
                String msg = sqlEx.getMessage();
                if (StringUtils.isNotEmpty(msg)) {
                    return StringUtils.isNotEmpty(sqlState) ? msg + " [SQLState=" + sqlState + "]" : msg;
                }
            }
            if (current.getCause() == null || current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return StringUtils.isNotEmpty(root) && !"null".equals(root) ? root : e.getMessage();
    }

    private boolean isActionableDbMessage(String message) {
        if (StringUtils.isEmpty(message)) {
            return false;
        }
        return !message.startsWith("StatementCallback")
                || isTableOrColumnNotExist(message)
                || message.contains("= NULL");
    }

    private boolean isTableOrColumnNotExist(String message) {
        return message.contains("doesn't exist")
                || message.contains("Unknown column")
                || message.contains("不存在");
    }

    private String buildUnknownColumnTableHint(String sql) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null) {
            return "";
        }
        Set<String> tables = extractSqlTableNames(sql);
        if (tables.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String tableName : tables) {
            if (SYSTEM_SQL_TABLES.contains(tableName)) {
                continue;
            }
            Set<String> columns = modelTableRegistry.loadTableColumnsByName(tableName);
            if (columns.isEmpty()) {
                continue;
            }
            sb.append("\n表 ").append(tableName).append(" 在 sys_lc_model_column 中的可用列：")
                    .append(modelTableRegistry.formatColumnHint(columns, 40)).append("。");
        }
        return sb.toString();
    }

    /**
     * EXPLAIN 前校验 SQL 引用的物理表是否已在低代码模型中注册。
     */
    private String validateReferencedTables(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null) {
            return null;
        }
        Set<String> referenced = extractSqlTableNames(sql);
        if (referenced.isEmpty()) {
            return null;
        }
        Set<String> registered = modelTableRegistry.loadRegisteredTableNames(source, null);
        if (registered.isEmpty()) {
            return null;
        }
        List<String> unknown = new ArrayList<>();
        for (String table : referenced) {
            if (SYSTEM_SQL_TABLES.contains(table) || registered.contains(table)) {
                continue;
            }
            unknown.add(table);
        }
        if (unknown.isEmpty()) {
            return null;
        }
        return "物理表校验失败：以下表名不在低代码模型注册表中：" + String.join(", ", unknown)
                + buildUnknownTableHint(source);
    }

    private Set<String> extractSqlTableNames(String sql) {
        Set<String> tables = new LinkedHashSet<>();
        Matcher matcher = SQL_TABLE_REF.matcher(sql);
        while (matcher.find()) {
            tables.add(matcher.group(1));
        }
        return tables;
    }

    private String buildUnknownTableHint(SysLcPageSource source) {
        StringBuilder hint = new StringBuilder("。【修正提示】请严格使用附录 B 中的物理表名，禁止自行拼接英文表名");
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            hint.append("；当前页面主表为 ").append(source.getModelTableName());
        }
        hint.append("。");
        return hint.toString();
    }

    /**
     * 在 EXPLAIN 前校验 SQL 引用的物理列是否存在于 sys_lc_model_column。 工作门户标量子查询按各子查询 FROM
     * 表分别校验。
     */
    private static final Set<String> SQL_KEYWORDS = Set.of(
            "where", "join", "left", "right", "inner", "on", "group", "order", "limit", "union", "select", "and", "or", "as", "having"
    );

    private static boolean isSqlKeyword(String word) {
        return word != null && SQL_KEYWORDS.contains(word.toLowerCase());
    }

    private String extractMainTableAlias(String sql) {
        Matcher fromMatcher = FROM_MAIN_TABLE.matcher(sql);
        if (fromMatcher.find()) {
            String alias = fromMatcher.group(2);
            if (StringUtils.isNotEmpty(alias)) {
                String lowerAlias = alias.toLowerCase();
                if (!isSqlKeyword(lowerAlias)) {
                    return alias;
                }
            }
        }
        return "t";
    }

    private String validateMainTablePhysicalColumns(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null) {
            return null;
        }
        if (PORTAL_STAGE_COUNT_SQL.matcher(sql).find()) {
            return validatePortalStageCountColumns(sql);
        }
        Matcher fromMatcher = FROM_MAIN_TABLE.matcher(sql);
        if (!fromMatcher.find()) {
            return null;
        }
        String tableName = fromMatcher.group(1);
        String alias = extractMainTableAlias(sql);
        return validateTableColumnRefs(tableName, sql, collectUnknownColumns(sql, tableName, alias));
    }

    private String validatePortalStageCountColumns(String sql) {
        Matcher subqueryMatcher = PORTAL_STAGE_SUBQUERY.matcher(sql);
        Map<String, List<String>> unknownByTable = new LinkedHashMap<>();
        while (subqueryMatcher.find()) {
            String tableName = subqueryMatcher.group(1);
            String whereClause = subqueryMatcher.group(2);
            List<String> unknown = collectUnknownColumns(whereClause, tableName, "t");
            if (!unknown.isEmpty()) {
                unknownByTable.computeIfAbsent(tableName, key -> new ArrayList<>()).addAll(unknown);
            }
        }
        if (unknownByTable.isEmpty()) {
            return null;
        }
        StringBuilder message = new StringBuilder();
        for (Map.Entry<String, List<String>> entry : unknownByTable.entrySet()) {
            String tableName = entry.getKey();
            Set<String> allowed = modelTableRegistry.loadTableColumnsByName(tableName);
            if (!message.isEmpty()) {
                message.append("；");
            }
            message.append("表 ").append(tableName).append(" 不存在以下列：")
                    .append(String.join(", ", new LinkedHashSet<>(entry.getValue())));
            if (!allowed.isEmpty()) {
                message.append("。该表可用列：")
                        .append(modelTableRegistry.formatColumnHint(allowed, 40));
            }
        }
        return "物理列校验失败：" + message
                + "。请对照附录 B 删除或改写；角标统计默认仅保留 t.del_flag = ''0''，"
                + "禁止按阶段中文语义拼接列名（如 {表前缀}_语义拼音列名）；"
                + "额外过滤仅允许步骤 1.1 已映射的外键 _id 列。";
    }

    private List<String> collectUnknownColumns(String sqlFragment, String tableName) {
        return collectUnknownColumns(sqlFragment, tableName, "t");
    }

    private List<String> collectUnknownColumns(String sqlFragment, String tableName, String alias) {
        Set<String> allowed = modelTableRegistry.loadTableColumnsByName(tableName);
        if (allowed.isEmpty()) {
            return List.of();
        }
        List<String> unknown = new ArrayList<>();
        Pattern colPattern = Pattern.compile("\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b");
        Matcher colMatcher = colPattern.matcher(sqlFragment);
        while (colMatcher.find()) {
            String col = colMatcher.group(1);
            if (allowed.contains(col) || allowed.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                continue;
            }
            unknown.add(col);
        }
        return unknown;
    }

    private String validateTableColumnRefs(String tableName, String sql, List<String> unknown) {
        if (unknown == null || unknown.isEmpty()) {
            return null;
        }
        Set<String> allowed = modelTableRegistry.loadTableColumnsByName(tableName);
        return "物理列校验失败：表 " + tableName + " 不存在以下列：" + String.join(", ", unknown)
                + "。该表在 sys_lc_model_column 中的可用列："
                + modelTableRegistry.formatColumnHint(allowed, 40)
                + "。请对照附录 B 处理：如果是 SELECT 展示列，在 SQL 中必须改写为 '' AS 列名 或 NULL AS 列名，或者直接删除该列；"
                + "如果是 WHERE/ON/GROUP BY/ORDER BY 等条件列，则必须彻底从 SQL 中删除该过滤/排序/关联条件，绝对禁止引用不存在的列！"
                + "子表过滤请用外键列（如 gzjh_id），若展示列本身为物理列则禁止 JOIN 关联表做名称转换。";
    }

    /**
     * 当 JOIN 目标列实为子表物理列（如 fzbmmc 存部门名称）时，去掉多余 JOIN，改回 t.col。
     */
    private String simplifyRedundantJoinsForDirectColumns(String sql, SysLcPageSource source) {
        if (source == null || StringUtils.isEmpty(sql)) {
            return sql;
        }
        Matcher fromMatcher = FROM_MAIN_TABLE.matcher(sql);
        if (!fromMatcher.find()) {
            return sql;
        }
        String tableName = fromMatcher.group(1);
        Set<String> physicalCols = modelTableRegistry.loadTableColumnsByName(tableName);
        if (physicalCols.isEmpty()) {
            return sql;
        }
        String alias = extractMainTableAlias(sql);
        String result = sql;

        Pattern misjoinDeptPattern = Pattern.compile(
                "(?is)LEFT\\s+JOIN\\s+sys_dept\\s+\\w+\\s+ON\\s+\\w+\\.dept_id\\s*=\\s*" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)");
        Pattern misjoinUserPattern = Pattern.compile(
                "(?is)LEFT\\s+JOIN\\s+sys_user\\s+\\w+\\s+ON\\s+\\w+\\.user_id\\s*=\\s*" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)");

        Matcher deptJoin = misjoinDeptPattern.matcher(result);
        if (deptJoin.find()) {
            String col = deptJoin.group(1);
            if (physicalCols.contains(col)) {
                result = result.replaceAll("(?is)LEFT\\s+JOIN\\s+sys_dept\\s+\\w+\\s+ON\\s+\\w+\\.dept_id\\s*=\\s*" + Pattern.quote(alias) + "\\."
                        + Pattern.quote(col) + "\\s*", "");
                result = result.replaceAll("(?is)\\w+\\.dept_name\\s+AS\\s+" + Pattern.quote(col), alias + "." + col + " AS " + col);
                log.info("已移除子表多余 sys_dept JOIN，改回 {}.{}", alias, col);
            }
        }
        Matcher userJoin = misjoinUserPattern.matcher(result);
        if (userJoin.find()) {
            String col = userJoin.group(1);
            if (physicalCols.contains(col)) {
                result = result.replaceAll("(?is)LEFT\\s+JOIN\\s+sys_user\\s+\\w+\\s+ON\\s+\\w+\\.user_id\\s*=\\s*" + Pattern.quote(alias) + "\\."
                        + Pattern.quote(col) + "\\s*", "");
                result = result.replaceAll("(?is)\\w+\\.nick_name\\s+AS\\s+" + Pattern.quote(col), alias + "." + col + " AS " + col);
                result = result.replaceAll("(?is)\\w+\\.user_name\\s+AS\\s+" + Pattern.quote(col), alias + "." + col + " AS " + col);
                log.info("已移除子表多余 sys_user JOIN，改回 {}.{}", alias, col);
            }
        }
        return result;
    }

    /**
     * 合并 Template + Script + Style，并执行全部后处理规范化
     */
    public Set<String> extractSqlParams(String sql) {
        Set<String> params = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return params;
        }
        Pattern pattern = Pattern.compile("(?<!:):([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            String paramName = matcher.group(1);
            if (!"_limit".equals(paramName) && !"_offset".equals(paramName)) {
                params.add(paramName);
            }
        }
        return params;
    }

    /**
     * 从 SQL 设计文档块中构建请求参数 JSON，优先解析文档描述，兜底从 SQL 占位符提取
     */
    public String normalizeDataServiceSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        Map<String, String> paramRename = new LinkedHashMap<>();
        Pattern wherePattern = Pattern.compile(
                "t\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b[^:]*:([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = wherePattern.matcher(sql);
        while (matcher.find()) {
            String physicalCol = matcher.group(1);
            String paramName = matcher.group(2);
            if (paramName.equals(physicalCol)) {
                continue;
            }
            String context = matcher.group(0);
            String targetParam;
            if (context.matches("(?i).*(>=|>\\s).*") && isStartDateParam(paramName)) {
                targetParam = physicalCol + "_start";
            } else if (context.matches("(?i).*(<=|<\\s).*") && isEndDateParam(paramName)) {
                targetParam = physicalCol + "_end";
            } else {
                targetParam = physicalCol;
            }
            paramRename.put(paramName, targetParam);
        }
        if (paramRename.isEmpty()) {
            return sql;
        }
        String result = sql;
        for (Map.Entry<String, String> entry : paramRename.entrySet()) {
            result = result.replaceAll(":" + Pattern.quote(entry.getKey()) + "\\b", ":" + entry.getValue());
        }
        log.info("已规范化数据服务 SQL 入参占位符: {}", paramRename);
        return result;
    }

    public String buildReqParamsJson(Set<String> paramNames) {
        List<Map<String, String>> params = new ArrayList<>();
        for (String paramName : paramNames) {
            Map<String, String> item = new HashMap<>();
            item.put("name", paramName);
            item.put("type", "String");
            item.put("desc", "");
            params.add(item);
        }
        return JSON.toJSONString(params);
    }

    public String buildReqParamsJsonFromBlock(String block, String sql) {
        List<Map<String, String>> params = new ArrayList<>();
        int reqIdx = block.indexOf("请求参数");
        if (reqIdx != -1) {
            String section = block.substring(reqIdx);
            int resIdx = section.indexOf("响应参数");
            if (resIdx != -1) {
                section = section.substring(0, resIdx);
            }
            Pattern linePattern = Pattern.compile("`([a-zA-Z_][a-zA-Z0-9_]*)`");
            Matcher matcher = linePattern.matcher(section);
            Set<String> seen = new LinkedHashSet<>();
            while (matcher.find()) {
                String name = matcher.group(1);
                if (seen.add(name)) {
                    Map<String, String> item = new HashMap<>();
                    item.put("name", name);
                    item.put("type", "String");
                    item.put("desc", "");
                    params.add(item);
                }
            }
        }
        if (params.isEmpty()) {
            for (String paramName : extractSqlParams(sql)) {
                Map<String, String> item = new HashMap<>();
                item.put("name", paramName);
                item.put("type", "String");
                item.put("desc", "");
                params.add(item);
            }
        }
        return params.isEmpty() ? "[]" : JSON.toJSONString(params);
    }

    /**
     * 补全数据服务的 reqParamsJson（AI 输出或兜底构建时可能为空数组）
     */
    public boolean isStartDateParam(String paramName) {
        return "startDate".equals(paramName) || paramName.endsWith("Start") || paramName.endsWith("_start");
    }

    public boolean isEndDateParam(String paramName) {
        return "endDate".equals(paramName) || paramName.endsWith("End") || paramName.endsWith("_end");
    }


    /**
     * Strip SQL comments (-- line, block) and single-quoted string literals.
     * Returns only raw SQL tokens to avoid false positives during keyword scan.
     */
    private String stripCommentsAndStrings(String sql) {
        if (sql == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        int len = sql.length();
        while (i < len) {
            char c = sql.charAt(i);
            // Single-quoted string: replace with space
            if (c == '\'') {
                sb.append(' ');
                i++;
                while (i < len) {
                    char sc = sql.charAt(i);
                    i++;
                    if (sc == '\'') {
                        if (i < len && sql.charAt(i) == '\'') {
                            i++;
                        } else {
                            break;
                        }
                    }
                }
                continue;
            }
            // -- line comment: skip to end of line
            if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                while (i < len && sql.charAt(i) != '\n') {
                    i++;
                }
                sb.append(' ');
                continue;
            }
            // /* */ block comment: replace with space
            if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < len && !(sql.charAt(i) == '*' && sql.charAt(i + 1) == '/')) {
                    i++;
                }
                i += 2;
                sb.append(' ');
                continue;
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    /**
     * Extract the first letter-only token from the stripped SQL.
     * Used to confirm the statement starts with SELECT.
     */
    private String getFirstSqlToken(String cleanSql) {
        if (cleanSql == null) {
            return "";
        }
        String trimmed = cleanSql.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        int end = 0;
        while (end < trimmed.length() && Character.isLetter(trimmed.charAt(end))) {
            end++;
        }
        return end > 0 ? trimmed.substring(0, end) : trimmed.substring(0, 1);
    }

}
