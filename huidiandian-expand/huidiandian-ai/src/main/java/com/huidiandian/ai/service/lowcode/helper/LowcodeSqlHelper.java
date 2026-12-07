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
import com.huidiandian.lowcode.helper.DataServiceSqlNormalizer;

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
     * INSERT INTO 表 (col1, col2, ...) —— 用于校验列清单（FROM DUAL 时主表校验扫不到这些列）。
     */
    private static final Pattern INSERT_INTO_COLUMN_LIST = Pattern.compile(
            "(?is)\\bINSERT\\s+INTO\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(([^)]+)\\)");
    /**
     * 提取 FROM / JOIN / UPDATE / INSERT INTO 后的物理表名
     */
    private static final Pattern SQL_TABLE_REF = Pattern.compile(
            "(?is)\\b(?:FROM|JOIN|UPDATE|INSERT\\s+INTO)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b");
    /**
     * 工作门户阶段角标：标量子查询片段
     */
    private static final Pattern PORTAL_STAGE_SUBQUERY = Pattern.compile(
            "(?is)COALESCE\\(\\(SELECT\\s+COUNT\\(1\\)\\s+FROM\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s+t\\s+WHERE\\s+([^)]+?)\\)\\s*,\\s*0\\)\\s+AS\\s+([a-zA-Z_][a-zA-Z0-9_]*)");
    private static final Pattern PORTAL_STAGE_COUNT_SQL = Pattern.compile(
            "(?is)COALESCE\\(\\(SELECT\\s+COUNT\\(1\\)\\s+FROM\\s+[a-zA-Z_][a-zA-Z0-9_]*\\s+t\\s+WHERE");

    /**
     * SQL 中允许引用的平台系统表（非低代码业务表）；DUAL 用于 INSERT ... SELECT ... FROM DUAL。
     */
    private static final Set<String> SYSTEM_SQL_TABLES = Set.of(
            "sys_dept", "sys_user", "sys_category_tree", "dual");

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
        // LLM 常臆造 sys_category_tree.node_code（表无此列）→ EXPLAIN Unknown column in on clause
        fixed = fixCategoryTreePhantomNodeCode(fixed);
        // 多标量子查询须按「每个 FROM 表」各自白名单剥 WHERE，避免首表列误放行到次表
        fixed = sanitizePerTableFromWhere(fixed);
        fixed = autoFixUnknownColumns(fixed, source);
        fixed = fixMissingSpaceBeforeFrom(fixed);
        fixed = stripPaginationClauses(fixed);
        fixed = DataServiceSqlNormalizer.normalize(fixed);
        return fixed;
    }

    /**
     * 统计/图表/原生区块 SQL 禁止分页：剥除尾部 LIMIT/OFFSET（含参数占位符）。
     * MySQL 不支持单独的 OFFSET（必须配合 LIMIT），AI 常误生成 {@code ORDER BY ... OFFSET :n}。
     */
    String stripPaginationClauses(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        String fixed = sql;
        // LIMIT n / LIMIT n,m / LIMIT :a OFFSET :b 等尾部子句
        fixed = fixed.replaceAll(
                "(?is)\\s+LIMIT\\s+(?::[a-zA-Z_][a-zA-Z0-9_]*|\\d+|''|\"\")"
                        + "(?:\\s*,\\s*(?::[a-zA-Z_][a-zA-Z0-9_]*|\\d+|''|\"\"))?"
                        + "(?:\\s+OFFSET\\s+(?::[a-zA-Z_][a-zA-Z0-9_]*|\\d+|''|\"\"))?\\s*;?\\s*$",
                "");
        // 裸 OFFSET（无 LIMIT）——MySQL 语法非法
        fixed = fixed.replaceAll(
                "(?is)\\s+OFFSET\\s+(?::[a-zA-Z_][a-zA-Z0-9_]*|\\d+|''|\"\")\\s*;?\\s*$",
                "");
        return fixed.trim();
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
            if (SYSTEM_SQL_TABLES.contains(table.toLowerCase()) || registered.contains(table)) {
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

        // 参数占位符格式校验：仅允许 :paramName 格式，禁止 #{} 格式
        // #{} 在 MySQL 中 # 是注释符，会导致 EXPLAIN 校验失败
        if (sql.matches("(?s).*#\\{[a-zA-Z_][a-zA-Z0-9_]*\\}.*")) {
            return "参数占位符格式错误：SQL 中检测到 MyBatis 风格的 #{} 占位符，"
                    + "必须改为 :paramName 格式。例如 #{reportId} 应改为 :reportId。"
                    + "\nDry-run SQL: " + sql;
        }

        String identifierParamError = validateNoParametrizedIdentifiers(sql);
        if (identifierParamError != null) {
            return identifierParamError;
        }

        sql = autoFixSql(sql, source);

        String categoryTreeJoinError = validateCategoryTreeJoinUsage(sql);
        if (categoryTreeJoinError != null) {
            return categoryTreeJoinError;
        }

        String tableNameError = validateReferencedTables(sql, source);
        if (tableNameError != null) {
            return tableNameError;
        }

        String physicalColumnError = validateMainTablePhysicalColumns(sql, source);
        if (physicalColumnError != null) {
            return physicalColumnError;
        }

        String insertColumnError = validateInsertIntoColumns(sql);
        if (insertColumnError != null) {
            return insertColumnError;
        }

        // 安全校验：先剥离注释和字符串字面量，再做关键字扫描，
        // 避免注释/字段值中含 delete 等词被误拦截。
        // 允许 SELECT / WITH…SELECT（CTE）/ INSERT（条件写入）/ UPDATE（须带 WHERE）。
        String sqlForCheck = stripCommentsAndStrings(sql);
        String firstToken = getFirstSqlToken(sqlForCheck);
        if (!isAllowedSqlStartToken(firstToken)) {
            return "安全拦截：数据服务只允许 SELECT 查询、INSERT 条件写入或带 WHERE 的 UPDATE，检测到非允许操作: "
                    + firstToken.toUpperCase();
        }
        if ("update".equalsIgnoreCase(firstToken) && !hasWhereClauseOutsideQuotes(sqlForCheck)) {
            return "安全拦截：UPDATE 必须带 WHERE 条件，禁止无条件全表更新";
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

        // 时间函数独立表达式校验：DATE_ADD/DATE_SUB 等必须有比较列
        String timeFuncError = validateTimeFunctionUsage(sql);
        if (timeFuncError != null) {
            return timeFuncError;
        }

        // 括号平衡校验：提前发现因 LLM token 截断导致的不完整 SQL
        String parenBalanceError = validateParenBalance(sql);
        if (parenBalanceError != null) {
            return parenBalanceError;
        }

        try {
            String explainSql = prepareExplainSql(sql);
            // EXPLAIN 仅做语法/依赖校验，临时禁用 ONLY_FULL_GROUP_BY 避免底层 GROUP BY 语义限制拦截
            String originalSqlMode = jdbcTemplate.queryForObject(
                    "SELECT @@SESSION.sql_mode", String.class);
            jdbcTemplate.execute(
                    "SET SESSION sql_mode = REPLACE(@@SESSION.sql_mode, 'ONLY_FULL_GROUP_BY', '')");
            try {
                jdbcTemplate.execute("EXPLAIN " + explainSql);
                return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
            } finally {
                if (originalSqlMode != null) {
                    jdbcTemplate.execute("SET SESSION sql_mode = '" + originalSqlMode.replace("'", "\\'") + "'");
                }
            }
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
        // 替换标准命名参数 :paramName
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
        
        // LIMIT/OFFSET 占位符：转为可 EXPLAIN 的合法形式；裸 OFFSET 直接剥离（MySQL 要求 OFFSET 必须跟在 LIMIT 后）
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+''\\s*,\\s*''", "LIMIT 0, 1");
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+\\d+\\s*,\\s*''", "LIMIT 0, 1");
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+''", "LIMIT 1");
        explainSql = explainSql.replaceAll("(?i)\\s+\\bOFFSET\\b\\s+(?:''|\\d+)", "");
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

    private static final Pattern PARAMETRIZED_TABLE_OR_JOIN = Pattern.compile(
            "(?is)\\b(?:FROM|JOIN|UPDATE|INSERT\\s+INTO)\\s+:([a-zA-Z_][a-zA-Z0-9_]*)\\b");

    private String validateNoParametrizedIdentifiers(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return null;
        }
        Matcher matcher = PARAMETRIZED_TABLE_OR_JOIN.matcher(sql);
        if (matcher.find()) {
            String paramName = matcher.group(1);
            return "SQL 语法错误：检测到表名使用了参数占位符 :" + paramName
                    + "。物理表名必须在 SQL 中硬编码写死，禁止把表名做参数传入！"
                    + "\nDry-run SQL: " + sql;
        }
        return null;
    }

    private String validateCategoryTreeJoinUsage(String sql) {
        if (StringUtils.isEmpty(sql) || !sql.toLowerCase().contains("sys_category_tree")) {
            return null;
        }
        Pattern joinPattern = Pattern.compile(
                "(?is)(?:LEFT|RIGHT|INNER|CROSS)?\\s*JOIN\\s+sys_category_tree(?:\\s+([a-zA-Z_][a-zA-Z0-9_]*))?\\s+ON\\s+"
                        + "(.+?)(?=\\s*(?:(?:LEFT|RIGHT|INNER|CROSS)?\\s+JOIN|WHERE|GROUP\\s+BY|ORDER\\s+BY|LIMIT|UNION)|$)");
        Matcher matcher = joinPattern.matcher(sql);
        boolean found = false;
        while (matcher.find()) {
            found = true;
            String onBody = matcher.group(2);
            if (onBody == null || !onBody.toLowerCase().contains("category_type")) {
                return "分类树关联语法错误：LEFT JOIN sys_category_tree 时 ON 条件缺少 category_type 约束。"
                        + "\n正确格式：LEFT JOIN sys_category_tree cat ON cat.node_value = t.column AND cat.category_type = 'lc_xxx_column'。"
                        + "\n必须同时匹配 node_value 与 category_type，否则会跨分类串数据！"
                        + "\nDry-run SQL: " + prepareExplainSql(sql);
            }
        }
        // 无标准 JOIN…ON 形态但仍引用分类树（如子查询）时，整段须出现 category_type
        if (!found && !sql.toLowerCase().contains("category_type")) {
            return "分类树关联语法错误：LEFT JOIN sys_category_tree 时 ON 条件缺少 category_type 约束。"
                    + "\n正确格式：LEFT JOIN sys_category_tree cat ON cat.node_value = t.column AND cat.category_type = 'lc_xxx_column'。"
                    + "\n必须同时匹配 node_value 与 category_type，否则会跨分类串数据！"
                    + "\nDry-run SQL: " + prepareExplainSql(sql);
        }
        return null;
    }

    /**
     * 校验 WHERE/ON 子句中时间函数（DATE_ADD、DATE_SUB、DATEDIFF 等）是否缺少比较列。
     * 典型错误：{@code AND DATE_ADD(CURDATE(), INTERVAL 3 DAY)} -- 没有与任何列比较。
     * 正确写法：{@code AND t.deadline <= DATE_ADD(CURDATE(), INTERVAL 3 DAY)}。
     * <p>
     * 注意：{@code BETWEEN x AND DATE_ADD(...)} 中的 AND 不是布尔连接符，须排除以免误杀。
     */
    private static final Pattern STANDALONE_TIME_FUNC = Pattern.compile(
            "(?i)(AND|OR|WHERE|ON|NOT)\\s+(DATE_ADD|DATE_SUB|DATEDIFF|TIMESTAMPDIFF)\\s*\\(");

    private String validateTimeFunctionUsage(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return null;
        }
        Matcher matcher = STANDALONE_TIME_FUNC.matcher(sql);
        while (matcher.find()) {
            String keyword = matcher.group(1);
            if ("AND".equalsIgnoreCase(keyword) && isBetweenSecondOperandAnd(sql, matcher.start())) {
                continue;
            }
            String funcName = matcher.group(2).toUpperCase();
            return "时间函数语法错误：" + funcName + "() 紧跟在 AND/OR/WHERE/NOT 之后，缺少比较列。"
                    + "MySQL 不允许时间函数作为独立布尔表达式。"
                    + "\n例如 'AND DATE_ADD(CURDATE(), INTERVAL 3 DAY)' 是错误的，"
                    + "应改为 'AND t.deadline_date <= DATE_ADD(CURDATE(), INTERVAL 3 DAY)'。"
                    + "\n如果表中没有 deadline_date 等时间字段，请直接移除该过滤条件。"
                    + "\nDry-run SQL: " + prepareExplainSql(sql);
        }
        return null;
    }

    /**
     * 判断 {@code andIndex} 处的 AND 是否属于 {@code BETWEEN ... AND ...} 的第二个操作数连接符。
     */
    private static boolean isBetweenSecondOperandAnd(String sql, int andIndex) {
        int depth = 0;
        int i = andIndex - 1;
        while (i >= 0) {
            char c = sql.charAt(i);
            if (c == ')') {
                depth++;
                i--;
                continue;
            }
            if (c == '(') {
                if (depth == 0) {
                    return false;
                }
                depth--;
                i--;
                continue;
            }
            if (depth != 0) {
                i--;
                continue;
            }
            if (Character.isLetter(c)) {
                int end = i + 1;
                while (i >= 0 && Character.isLetter(sql.charAt(i))) {
                    i--;
                }
                String word = sql.substring(i + 1, end);
                if ("BETWEEN".equalsIgnoreCase(word)) {
                    return true;
                }
                if ("AND".equalsIgnoreCase(word) || "OR".equalsIgnoreCase(word)
                        || "WHERE".equalsIgnoreCase(word) || "HAVING".equalsIgnoreCase(word)
                        || "ON".equalsIgnoreCase(word)) {
                    return false;
                }
                continue;
            }
            i--;
        }
        return false;
    }

    /**
     * 检测 SQL 括号是否平衡，提前发现因 LLM token 输出截断导致的不完整 SQL。
     * 典型问题：单行超长多子查询 SQL 在中间被截断，最后一个子查询缺右括号和别名。
     */
    private String validateParenBalance(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return null;
        }
        int depth = 0;
        boolean inQuote = false;
        boolean prevEscape = false;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (inQuote) {
                if (c == '\\' && !prevEscape) {
                    prevEscape = true;
                    continue;
                }
                if (c == '\'' && !prevEscape) {
                    inQuote = false;
                }
                prevEscape = false;
                continue;
            }
            if (c == '\'') {
                inQuote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth < 0) {
                    return "SQL 语法错误：右括号多于左括号（括号不平衡）。"
                            + "请检查 SQL 语句括号是否完整闭合。"
                            + "\nDry-run SQL: " + prepareExplainSql(sql);
                }
            }
        }
        if (inQuote) {
            return "SQL 语法错误：单引号字符串未闭合（SQL 可能在末尾被 Token 截断）。"
                    + "\n【修正提示】当前 SQL 可能因字数超限被截断，请将多表子查询拆分为多个独立的 api_stats_* / api_chart_* 服务，"
                    + "每个 -- service: 下最多包含 2 个物理表的子查询。"
                    + "\nDry-run SQL: " + prepareExplainSql(sql);
        }
        if (depth > 0) {
            return "SQL 语法错误：左括号未闭合（缺失 " + depth + " 个右括号），SQL 可能在末尾被 Token 截断。"
                    + "\n【修正提示】当前 SQL 字数可能超限被截断，导致末尾右括号和别名缺失。"
                    + "请将多表子查询拆分为多个独立的 api_stats_* / api_chart_* 服务，"
                    + "每个 -- service: 下最多包含 2 个物理表的子查询，严禁将超过 2 个表的统计写入同一个服务。"
                    + "\nDry-run SQL: " + prepareExplainSql(sql);
        }
        return null;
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
            if (SYSTEM_SQL_TABLES.contains(tableName.toLowerCase())) {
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
            if (SYSTEM_SQL_TABLES.contains(table.toLowerCase()) || registered.contains(table)) {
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

    /**
     * 校验 INSERT INTO 表 (列清单) 中的列是否存在于模型白名单。
     * <p>
     * 条件写入常用 {@code INSERT ... SELECT ... FROM DUAL}，主表 FROM 校验扫不到 INSERT 列清单，
     * 若不单独校验，臆造列（如示例里的 year）会漏到 MySQL EXPLAIN 才报 Unknown column。
     */
    String validateInsertIntoColumns(String sql) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null) {
            return null;
        }
        Matcher matcher = INSERT_INTO_COLUMN_LIST.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String tableName = matcher.group(1);
        if (SYSTEM_SQL_TABLES.contains(tableName.toLowerCase())) {
            return null;
        }
        Set<String> allowed = modelTableRegistry.loadTableColumnsByName(tableName);
        if (allowed == null || allowed.isEmpty()) {
            return null;
        }
        List<String> unknown = new ArrayList<>();
        for (String raw : matcher.group(2).split(",")) {
            String col = raw == null ? "" : raw.trim();
            if (col.isEmpty()) {
                continue;
            }
            if (col.startsWith("`") && col.endsWith("`") && col.length() > 1) {
                col = col.substring(1, col.length() - 1).trim();
            }
            int dot = col.lastIndexOf('.');
            if (dot >= 0 && dot < col.length() - 1) {
                col = col.substring(dot + 1).trim();
            }
            if (col.isEmpty()) {
                continue;
            }
            if (allowed.contains(col) || allowed.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                continue;
            }
            unknown.add(col);
        }
        if (unknown.isEmpty()) {
            return null;
        }
        return "物理列校验失败：表 " + tableName + " 不存在以下列：" + String.join(", ", unknown)
                + "。该表在 sys_lc_model_column 中的可用列："
                + modelTableRegistry.formatColumnHint(allowed, 40)
                + "。INSERT 列清单必须逐字来自字段白名单，禁止照抄提示示例中的 year 等列名"
                + "（年度列常见为 reportyear，以白名单为准）。";
    }

    /**
     * 数据服务允许的语句首词：SELECT / WITH（CTE 查询）/ INSERT（条件写入）/ UPDATE（须另校验 WHERE）。
     */
    static boolean isAllowedSqlStartToken(String firstToken) {
        if (firstToken == null || firstToken.isEmpty()) {
            return false;
        }
        String lower = firstToken.toLowerCase();
        return "select".equals(lower) || "with".equals(lower)
                || "insert".equals(lower) || "update".equals(lower);
    }

    /**
     * 在已剥离字符串/注释的 SQL 上判断是否存在 WHERE 子句（词边界）。
     */
    static boolean hasWhereClauseOutsideQuotes(String sqlForCheck) {
        if (sqlForCheck == null || sqlForCheck.isEmpty()) {
            return false;
        }
        return Pattern.compile("(?is)\\bwhere\\b").matcher(sqlForCheck).find();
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
     * 纠错 LLM 臆造的 {@code sys_category_tree.node_code}（物理表无此列）。
     * <p>
     * 正确约定：联接键用 {@code id}，展示名用 {@code node_name}。
     * 典型失败：{@code LEFT JOIN sys_category_tree sct ON sct.node_code = t.xczt}
     * → EXPLAIN {@code Unknown column 'sct.node_code' in 'on clause'}。
     * <p>
     * 缺 {@code category_type} 不在此确定性修补：由平台落库校验失败后回灌 Agent 修复。
     */
    String fixCategoryTreePhantomNodeCode(String sql) {
        if (StringUtils.isEmpty(sql) || !sql.toLowerCase().contains("sys_category_tree")) {
            return sql;
        }
        Set<String> aliases = collectCategoryTreeAliases(sql);
        String result = sql;
        boolean changed = false;
        for (String alias : aliases) {
            // 1) ON 子句内：node_code → id（联接键）
            String withOnFixed = rewriteCategoryTreeOnNodeCode(result, alias);
            if (!withOnFixed.equals(result)) {
                changed = true;
                result = withOnFixed;
            }
            // 2) 其余位置（SELECT / GROUP BY / ORDER BY / WHERE）：node_code → node_name
            Pattern remaining = Pattern.compile(
                    "\\b" + Pattern.quote(alias) + "\\.node_code\\b", Pattern.CASE_INSENSITIVE);
            String replaced = remaining.matcher(result)
                    .replaceAll(Matcher.quoteReplacement(alias + ".node_name"));
            if (!replaced.equals(result)) {
                result = replaced;
                changed = true;
            }
        }
        // 无别名的 sys_category_tree.node_code（联接键场景居多）
        Pattern bare = Pattern.compile(
                "\\bsys_category_tree\\.node_code\\b", Pattern.CASE_INSENSITIVE);
        String bareFixed = bare.matcher(result).replaceAll("sys_category_tree.id");
        if (!bareFixed.equals(result)) {
            result = bareFixed;
            changed = true;
        }
        if (changed) {
            log.info("已纠错 sys_category_tree 臆造列 node_code（ON→id，其余→node_name）");
        }
        return result;
    }

    private Set<String> collectCategoryTreeAliases(String sql) {
        Set<String> aliases = new LinkedHashSet<>();
        Pattern joinOrFrom = Pattern.compile(
                "(?is)\\b(?:FROM|JOIN)\\s+sys_category_tree\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b");
        Matcher m = joinOrFrom.matcher(sql);
        while (m.find()) {
            String alias = m.group(1);
            if (!isSqlKeyword(alias)) {
                aliases.add(alias);
            }
        }
        return aliases;
    }

    /**
     * 将某个分类树别名在其 JOIN ON 条件体内的 {@code alias.node_code} 改为 {@code alias.id}。
     */
    private String rewriteCategoryTreeOnNodeCode(String sql, String alias) {
        Pattern joinPattern = Pattern.compile(
                "(?is)((?:LEFT|RIGHT|INNER|CROSS)?\\s*JOIN\\s+sys_category_tree\\s+"
                        + Pattern.quote(alias)
                        + "\\s+ON\\s+)(.+?)(?=\\s*(?:(?:LEFT|RIGHT|INNER|CROSS)?\\s+JOIN|WHERE|GROUP\\s+BY|ORDER\\s+BY|LIMIT|UNION)|$)");
        Matcher matcher = joinPattern.matcher(sql);
        StringBuffer sb = new StringBuffer();
        boolean any = false;
        while (matcher.find()) {
            String prefix = matcher.group(1);
            String onBody = matcher.group(2);
            Pattern col = Pattern.compile(
                    "\\b" + Pattern.quote(alias) + "\\.node_code\\b", Pattern.CASE_INSENSITIVE);
            String fixedOn = col.matcher(onBody).replaceAll(Matcher.quoteReplacement(alias + ".id"));
            if (!fixedOn.equals(onBody)) {
                any = true;
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(prefix + fixedOn));
        }
        if (!any) {
            return sql;
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 按每个 {@code FROM 业务表 alias} 各自白名单剥离其 WHERE 中的未知列。
     * <p>
     * 典型失败：api_stats_overview 多标量子查询首表有 {@code jhwcrq}、次表没有，
     * 旧逻辑用首表白名单误放行次表 {@code t.jhwcrq}，EXPLAIN 报 Unknown column。
     */
    String sanitizePerTableFromWhere(String sql) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null) {
            return sql;
        }
        Matcher matcher = FROM_MAIN_TABLE.matcher(sql);
        List<int[]> hits = new ArrayList<>();
        List<String> tables = new ArrayList<>();
        List<String> aliases = new ArrayList<>();
        while (matcher.find()) {
            String table = matcher.group(1);
            String alias = matcher.group(2);
            if (SYSTEM_SQL_TABLES.contains(table.toLowerCase()) || isSqlKeyword(alias)) {
                continue;
            }
            hits.add(new int[] { matcher.start(), matcher.end() });
            tables.add(table);
            aliases.add(alias);
        }
        if (hits.isEmpty()) {
            return sql;
        }
        String result = sql;
        boolean changed = false;
        // 从后往前改，避免下标漂移
        for (int i = hits.size() - 1; i >= 0; i--) {
            String table = tables.get(i);
            String alias = aliases.get(i);
            Set<String> allowed = modelTableRegistry.loadTableColumnsByName(table);
            if (allowed == null || allowed.isEmpty()) {
                continue;
            }
            int fromEnd = hits.get(i)[1];
            // 在当前 result 中重定位该 FROM（内容可能已被后面的 hit 改过长度，但更靠后的已处理完）
            // 因从后往前，fromEnd 之前的文本未改，下标仍有效
            if (fromEnd > result.length()) {
                continue;
            }
            int wherePos = findKeywordPositionFrom(result, "WHERE", fromEnd);
            if (wherePos < 0) {
                continue;
            }
            // WHERE 必须仍属于本 FROM 片段：中间不能再出现另一层同深度的 FROM... 简化：WHERE 前到 fromEnd 之间括号深度归零前有效
            if (!isWhereBelongingToFrom(result, fromEnd, wherePos)) {
                continue;
            }
            int bodyStart = wherePos + 5;
            int bodyEnd = findWhereBodyEnd(result, bodyStart);
            if (bodyEnd < bodyStart) {
                continue;
            }
            String whereBody = result.substring(bodyStart, bodyEnd);
            String fixedBody = removeConditionsWithUnknownColumns(whereBody, alias, allowed);
            fixedBody = removeConditionsWithBareUnknownColumns(fixedBody, allowed);
            if (fixedBody.trim().equals(whereBody.trim())) {
                continue;
            }
            changed = true;
            if (fixedBody.trim().isEmpty()) {
                result = result.substring(0, wherePos) + result.substring(bodyEnd);
            } else {
                result = spliceWhereClause(result, wherePos, bodyEnd, fixedBody.trim());
            }
        }
        if (changed) {
            log.info("已按各 FROM 表白名单剥离 WHERE 中的未知列");
        }
        return result;
    }

    /** FROM 与 WHERE 之间未提前闭合到外层（子查询内 WHERE 紧跟本 FROM）。 */
    private boolean isWhereBelongingToFrom(String sql, int fromEnd, int wherePos) {
        int depth = 0;
        boolean inQuote = false;
        for (int i = fromEnd; i < wherePos; i++) {
            char c = sql.charAt(i);
            if (inQuote) {
                if (c == '\'') {
                    inQuote = false;
                }
                continue;
            }
            if (c == '\'') {
                inQuote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth < 0) {
                    return false;
                }
            }
        }
        return depth >= 0;
    }

    private int findKeywordPositionFrom(String sql, String keyword, int startPos) {
        if (StringUtils.isEmpty(sql) || startPos >= sql.length()) {
            return -1;
        }
        String lowerSql = sql.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();
        int pos = startPos;
        int depth = 0;
        boolean inQuote = false;
        while (pos < sql.length()) {
            char c = sql.charAt(pos);
            if (inQuote) {
                if (c == '\'') {
                    inQuote = false;
                }
                pos++;
                continue;
            }
            if (c == '\'') {
                inQuote = true;
                pos++;
                continue;
            }
            if (c == '(') {
                depth++;
                pos++;
                continue;
            }
            if (c == ')') {
                depth--;
                if (depth < 0) {
                    return -1;
                }
                pos++;
                continue;
            }
            if (depth == 0 && lowerSql.startsWith(lowerKeyword, pos)) {
                boolean isWordStart = pos == 0 || !Character.isLetterOrDigit(sql.charAt(pos - 1));
                boolean isWordEnd = pos + lowerKeyword.length() >= sql.length()
                        || !Character.isLetterOrDigit(sql.charAt(pos + lowerKeyword.length()));
                if (isWordStart && isWordEnd) {
                    return pos;
                }
            }
            pos++;
        }
        return -1;
    }

    /** WHERE 体结束：同层 ) / GROUP|ORDER|LIMIT|UNION / ; / 文末。 */
    private int findWhereBodyEnd(String sql, int bodyStart) {
        int depth = 0;
        boolean inQuote = false;
        for (int i = bodyStart; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (inQuote) {
                if (c == '\'') {
                    inQuote = false;
                }
                continue;
            }
            if (c == '\'') {
                inQuote = true;
                continue;
            }
            if (c == '(') {
                depth++;
                continue;
            }
            if (c == ')') {
                if (depth == 0) {
                    return i;
                }
                depth--;
                continue;
            }
            if (depth == 0) {
                if (c == ';'
                        || startsWithIgnoreCaseWord(sql, i, "GROUP")
                        || startsWithIgnoreCaseWord(sql, i, "ORDER")
                        || startsWithIgnoreCaseWord(sql, i, "LIMIT")
                        || startsWithIgnoreCaseWord(sql, i, "UNION")) {
                    return i;
                }
            }
        }
        return sql.length();
    }

    /**
     * 删除条件中「无表别名」且不在白名单的裸列比较（如 {@code jhwcrq >= CURDATE()}）。
     */
    private String removeConditionsWithBareUnknownColumns(String clause, Set<String> allowedCols) {
        if (clause == null || clause.trim().isEmpty() || allowedCols == null || allowedCols.isEmpty()) {
            return clause == null ? "" : clause;
        }
        String stripped = stripOuterBrackets(clause);
        List<ConditionSegment> segments = splitTopLevelConditions(stripped);
        List<ConditionSegment> kept = new ArrayList<>();
        for (ConditionSegment seg : segments) {
            if (!hasBareUnknownColumn(seg.condition, allowedCols)) {
                kept.add(seg);
            } else {
                log.info("条件子句检测到不存在的裸列，所在条件段为: {}", seg.condition.trim());
            }
        }
        if (kept.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kept.size(); i++) {
            ConditionSegment seg = kept.get(i);
            sb.append(seg.condition);
            if (i < kept.size() - 1) {
                sb.append(" ").append(seg.nextOperator != null ? seg.nextOperator : "AND").append(" ");
            }
        }
        return sb.toString();
    }

    private static final Set<String> BARE_COL_SKIP_WORDS = Set.of(
            "and", "or", "not", "null", "true", "false", "is", "in", "like", "between", "exists",
            "case", "when", "then", "else", "end", "curdate", "now", "current_date", "current_timestamp",
            "date", "year", "month", "day", "count", "sum", "avg", "max", "min", "if", "ifnull",
            "coalesce", "cast", "convert", "distinct", "as", "select", "from", "where");

    private boolean hasBareUnknownColumn(String condition, Set<String> allowedCols) {
        if (StringUtils.isEmpty(condition)) {
            return false;
        }
        // 已有 alias.col 的交给 hasUnknownColumn；此处只抓裸标识符作比较左值
        Pattern bare = Pattern.compile(
                "(?<![.\\w:])([a-zA-Z_][a-zA-Z0-9_]*)\\s*(?:=|<>|!=|>=|<=|>|<|IS\\b|LIKE\\b|IN\\b|BETWEEN\\b)",
                Pattern.CASE_INSENSITIVE);
        Matcher m = bare.matcher(condition);
        while (m.find()) {
            String col = m.group(1);
            if (BARE_COL_SKIP_WORDS.contains(col.toLowerCase())) {
                continue;
            }
            if (allowedCols.contains(col) || allowedCols.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                continue;
            }
            return true;
        }
        return false;
    }

    /**
     * 自动修复不存在的列：
     * - SELECT 展示列：改写为 '' AS 列名
     * - WHERE/ON/GROUP BY/ORDER BY 等条件列：彻底删除该条件
     */
    private String autoFixUnknownColumns(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql) || modelTableRegistry == null) {
            return sql;
        }

        Matcher fromMatcher = FROM_MAIN_TABLE.matcher(sql);
        if (!fromMatcher.find()) {
            return sql;
        }

        String tableName = fromMatcher.group(1);
        String rawAlias = fromMatcher.group(2);
        // FROM table WHERE ... 时第二段会被误当成别名，跳过以免错误重写 WHERE 导致 NULLGROUP BY
        if (isSqlKeyword(rawAlias)) {
            return sql;
        }
        String alias = extractMainTableAlias(sql);
        Set<String> allowedCols = modelTableRegistry.loadTableColumnsByName(tableName);

        if (allowedCols.isEmpty()) {
            return sql;
        }

        String fixedSql = sql;

        // 1. 先处理 SELECT 子句中的不存在列
        fixedSql = fixSelectClauseUnknownColumns(fixedSql, alias, allowedCols);

        // 2. 再处理 WHERE/ON/GROUP BY/ORDER BY 中的不存在列条件
        fixedSql = fixConditionClauseUnknownColumns(fixedSql, alias, allowedCols);

        if (!fixedSql.equals(sql)) {
            log.info("已自动修复不存在的列引用");
        }

        return fixedSql;
    }

    /**
     * 修复 SELECT 子句中的不存在列：将 t.unknown_col 替换为 '' AS unknown_col
     */
    private String fixSelectClauseUnknownColumns(String sql, String alias, Set<String> allowedCols) {
        // 找到 SELECT 和主句 FROM 之间的部分
        // 注意：必须使用 findMainFromPosition 跳过括号内的 FROM（如 SUBSTRING(t.col FROM 1 FOR 4)）
        int selectEnd = findKeywordPosition(sql, "SELECT") + 6;
        int fromStart = findMainFromPosition(sql, selectEnd);

        if (selectEnd >= fromStart || fromStart == -1) {
            return sql;
        }

        String selectClause = sql.substring(selectEnd, fromStart);
        List<String> items = splitSelectItems(selectClause);
        List<String> fixedItems = new ArrayList<>();

        for (String item : items) {
            Pattern colPattern = Pattern.compile("\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b");
            Matcher matcher = colPattern.matcher(item);
            boolean hasUnknownColumn = false;
            while (matcher.find()) {
                String col = matcher.group(1);
                if (!allowedCols.contains(col) && !allowedCols.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                    hasUnknownColumn = true;
                    log.info("SELECT 子句：检测到不存在的列 {}.{}", alias, col);
                    break;
                }
            }

            if (hasUnknownColumn) {
                String aliasName = extractItemAlias(item, alias);
                fixedItems.add(" '' AS " + aliasName);
                log.info("SELECT 子句：将包含不存在列的整个投影项 \"{}\" 替换为 '' AS {}", item.trim(), aliasName);
            } else {
                fixedItems.add(item);
            }
        }

        String fixedSelectClause = String.join(",", fixedItems);
        return sql.substring(0, selectEnd) + fixedSelectClause + sql.substring(fromStart);
    }

    /**
     * 修复 SELECT 列与 FROM 之间缺少空格的问题（如 {@code modifydateFROM}），
     * 避免 MySQL EXPLAIN 语法错误。
     */
    private String fixMissingSpaceBeforeFrom(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        // 匹配：标识符字符（字母/数字/下划线/引号/反引号）+ FROM（大小写不敏感），中间无空格
        // 排除 SQL 关键字结尾（如 SET FROM、CASE FROM 等）
        String fixed = sql.replaceAll("([a-zA-Z0-9_'\")`])(?i)(FROM\\b)", "$1 $2");
        if (!fixed.equals(sql)) {
            log.info("已自动修复 FROM 前缺少的空格");
        }
        return fixed;
    }

    private List<String> splitSelectItems(String selectClause) {
        List<String> items = new ArrayList<>();
        int depth = 0;
        boolean inQuote = false;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < selectClause.length(); i++) {
            char c = selectClause.charAt(i);
            if (inQuote) {
                current.append(c);
                if (c == '\'') {
                    if (i > 0 && selectClause.charAt(i - 1) == '\\') {
                        // 转义的单引号，不结束
                    } else {
                        inQuote = false;
                    }
                }
            } else {
                if (c == '\'') {
                    inQuote = true;
                    current.append(c);
                } else if (c == '(') {
                    depth++;
                    current.append(c);
                } else if (c == ')') {
                    depth--;
                    current.append(c);
                } else if (c == ',' && depth == 0) {
                    items.add(current.toString());
                    current = new StringBuilder();
                } else {
                    current.append(c);
                }
            }
        }
        if (current.length() > 0) {
            items.add(current.toString());
        }
        return items;
    }

    private String extractItemAlias(String item, String alias) {
        String trimmed = item.trim();

        // 1. 匹配 AS aliasName
        Pattern asPattern = Pattern.compile("(?is)\\bAS\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*$", Pattern.CASE_INSENSITIVE);
        Matcher asMatcher = asPattern.matcher(trimmed);
        if (asMatcher.find()) {
            return asMatcher.group(1);
        }

        // 2. 如果是单纯的 t.columnName
        Pattern simplePattern = Pattern.compile("^\\s*" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\s*$", Pattern.CASE_INSENSITIVE);
        Matcher simpleMatcher = simplePattern.matcher(trimmed);
        if (simpleMatcher.find()) {
            return simpleMatcher.group(1);
        }

        // 3. 如果是 "t.col aliasName" 形式（不用 AS）
        // 排除 SQL 关键字作为别名，比如 END, THEN, ELSE, NULL 等
        Pattern spacePattern = Pattern.compile("\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*$", Pattern.CASE_INSENSITIVE);
        Matcher spaceMatcher = spacePattern.matcher(trimmed);
        if (spaceMatcher.find()) {
            String candidate = spaceMatcher.group(1);
            Set<String> sqlKeywords = Set.of(
                "end", "then", "else", "null", "desc", "asc", "true", "false", "when", "case"
            );
            if (!sqlKeywords.contains(candidate.toLowerCase())) {
                return candidate;
            }
        }

        // 4. 降级方案：如果什么都没匹配到，并且该项中含有 t.xxx，我们可以尝试提取第一个未知字段名作为别名
        Pattern anyColPattern = Pattern.compile("\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b");
        Matcher anyColMatcher = anyColPattern.matcher(trimmed);
        if (anyColMatcher.find()) {
            return anyColMatcher.group(1);
        }

        return "temp_column";
    }

    /**
     * 查找 SQL 中主句的 FROM 关键字位置（跳过括号内的 FROM，如函数参数或子查询中的 FROM）。
     * 通过括号深度追踪实现：只有括号深度为 0 时的 FROM 才是主句的 FROM。
     *
     * @param sql      待扫描的 SQL 字符串
     * @param startPos 开始扫描的起始位置（通常是 SELECT 关键字结束位置）
     * @return 主句 FROM 关键字的起始位置；未找到则返回 -1
     */
    private int findMainFromPosition(String sql, int startPos) {
        if (sql == null || startPos >= sql.length()) {
            return -1;
        }
        String upper = sql.toUpperCase();
        int depth = 0;
        int i = startPos;
        while (i < upper.length()) {
            char c = upper.charAt(i);
            if (c == '(') {
                depth++;
                i++;
            } else if (c == ')') {
                depth--;
                i++;
            } else if (c == '\'' ) {
                // 跳过字符串字面量
                i++;
                while (i < upper.length() && upper.charAt(i) != '\'') {
                    i++;
                }
                i++;
            } else if (depth == 0 && upper.startsWith("FROM", i)) {
                // 确认 FROM 是独立关键字（前后不能是字母/数字/下划线）
                boolean validStart = i == 0 || !Character.isLetterOrDigit(upper.charAt(i - 1)) && upper.charAt(i - 1) != '_';
                boolean validEnd = i + 4 >= upper.length() || !Character.isLetterOrDigit(upper.charAt(i + 4)) && upper.charAt(i + 4) != '_';
                if (validStart && validEnd) {
                    return i;
                }
                i += 4;
            } else {
                i++;
            }
        }
        return -1;
    }

    /**
     * 修复条件子句（WHERE/ON/GROUP BY/ORDER BY）中的不存在列：删除相关条件
     */
    private String fixConditionClauseUnknownColumns(String sql, String alias, Set<String> allowedCols) {
        String result = sql;
        
        // 处理 WHERE 子句
        result = fixWhereClauseUnknownColumns(result, alias, allowedCols);
        
        // 处理 JOIN ON 子句
        result = fixOnClauseUnknownColumns(result, alias, allowedCols);
        
        // 处理 ORDER BY 子句
        result = fixOrderByClauseUnknownColumns(result, alias, allowedCols);
        
        // 处理 GROUP BY 子句
        result = fixGroupByClauseUnknownColumns(result, alias, allowedCols);
        
        return result;
    }

    /**
     * 修复 WHERE 子句中的不存在列
     */
    private String fixWhereClauseUnknownColumns(String sql, String alias, Set<String> allowedCols) {
        int wherePos = findKeywordPosition(sql, "WHERE");
        if (wherePos == -1) {
            return sql;
        }

        int bodyStart = wherePos + 5;
        int bodyEnd = findWhereBodyEnd(sql, bodyStart);
        String whereClause = sql.substring(bodyStart, bodyEnd);

        String fixedWhereClause = removeConditionsWithUnknownColumns(whereClause, alias, allowedCols);
        fixedWhereClause = removeConditionsWithBareUnknownColumns(fixedWhereClause, allowedCols);

        if (fixedWhereClause.trim().equals(whereClause.trim())) {
            return sql;
        }

        if (fixedWhereClause.trim().isEmpty()) {
            return sql.substring(0, wherePos) + sql.substring(bodyEnd);
        }

        return spliceWhereClause(sql, wherePos, bodyEnd, fixedWhereClause.trim());
    }

    /**
     * 重写 WHERE 体：前缀去尾空白避免 {@code t  WHERE}；后缀仅在需要时补空格，
     * 避免 {@code '0' )}，同时防止 {@code NULLGROUP BY}。
     */
    private static String spliceWhereClause(String sql, int wherePos, int bodyEnd, String whereBody) {
        String before = sql.substring(0, wherePos).replaceAll("\\s+$", "");
        String after = sql.substring(bodyEnd);
        String gap = "";
        if (!after.isEmpty()) {
            char c = after.charAt(0);
            if (c != ')' && !Character.isWhitespace(c)) {
                gap = " ";
            }
        }
        return before + " WHERE " + whereBody + gap + after;
    }

    /**
     * 修复 ON 子句中的不存在列：逐段识别完整 JOIN 子句（含 LEFT/RIGHT/INNER 前缀），
     * 若 ON 条件中引用了主表不存在的列，则删除整个 JOIN 子句。
     * 原正则方案因 [^\n]+ 无法跨行、$ 在多行模式下只匹配行尾而频繁漏删，改为逐字符/逐词扫描。
     */
    private String fixOnClauseUnknownColumns(String sql, String alias, Set<String> allowedCols) {
        // 匹配完整 JOIN 子句：可选的 LEFT/RIGHT/INNER/CROSS + JOIN + 表名 + 可选别名 + ON + 条件（到下一 JOIN/WHERE/GROUP/ORDER/LIMIT/UNION 或末尾）
        // (?is) 模式：大小写不敏感 + DOTALL（. 匹配换行）
        Pattern joinPattern = Pattern.compile(
                "(?is)(?:LEFT|RIGHT|INNER|CROSS)?\\s*JOIN\\s+[a-zA-Z_][a-zA-Z0-9_]*\\s+[a-zA-Z_][a-zA-Z0-9_]*\\s+ON\\s+(.+?)(?=\\s*(?:(?:LEFT|RIGHT|INNER|CROSS)?\\s+JOIN|WHERE|GROUP\\s+BY|ORDER\\s+BY|LIMIT|UNION)|$)");
        Matcher matcher = joinPattern.matcher(sql);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String onCondition = matcher.group(1).trim();
            boolean hasUnknownCol = false;
            Pattern colPat = Pattern.compile("\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b");
            Matcher colM = colPat.matcher(onCondition);
            while (colM.find()) {
                String col = colM.group(1);
                if (!allowedCols.contains(col) && !allowedCols.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                    hasUnknownCol = true;
                    log.info("ON 子句：删除包含不存在列 {}.{} 的 JOIN", alias, col);
                    break;
                }
            }
            if (hasUnknownCol) {
                matcher.appendReplacement(sb, "");
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group()));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 修复 ORDER BY 子句中的不存在列
     */
    private String fixOrderByClauseUnknownColumns(String sql, String alias, Set<String> allowedCols) {
        int orderByPos = findKeywordPosition(sql, "ORDER BY");
        if (orderByPos == -1) {
            return sql;
        }

        int orderByEnd = findNextKeywordPosition(sql, orderByPos + 8, 
                new String[]{"LIMIT", "UNION"});
        String orderByClause = orderByEnd == -1 
                ? sql.substring(orderByPos + 8) 
                : sql.substring(orderByPos + 8, orderByEnd);
        
        String fixedOrderBy = removeOrderByUnknownColumns(orderByClause, alias, allowedCols);
        
        if (fixedOrderBy.trim().isEmpty()) {
            return sql.substring(0, orderByPos) + (orderByEnd == -1 ? "" : " " + sql.substring(orderByEnd));
        }
        
        return sql.substring(0, orderByPos) + " ORDER BY " + fixedOrderBy.trim() + 
               (orderByEnd == -1 ? "" : " " + sql.substring(orderByEnd));
    }

    /**
     * 修复 GROUP BY 子句中的不存在列
     */
    private String fixGroupByClauseUnknownColumns(String sql, String alias, Set<String> allowedCols) {
        int groupByPos = findKeywordPosition(sql, "GROUP BY");
        if (groupByPos == -1) {
            return sql;
        }

        int groupByEnd = findNextKeywordPosition(sql, groupByPos + 8, 
                new String[]{"HAVING", "ORDER", "LIMIT", "UNION"});
        String groupByClause = groupByEnd == -1 
                ? sql.substring(groupByPos + 8) 
                : sql.substring(groupByPos + 8, groupByEnd);
        
        String fixedGroupBy = removeGroupByUnknownColumns(groupByClause, alias, allowedCols);
        
        if (fixedGroupBy.trim().isEmpty()) {
            return sql.substring(0, groupByPos) + (groupByEnd == -1 ? "" : " " + sql.substring(groupByEnd));
        }
        
        return sql.substring(0, groupByPos) + " GROUP BY " + fixedGroupBy.trim() + 
               (groupByEnd == -1 ? "" : " " + sql.substring(groupByEnd));
    }

    /**
     * 从条件中删除包含不存在列的部分（顶级 AND/OR 分割，防止括号不匹配与语义篡改）
     */
    private String removeConditionsWithUnknownColumns(String clause, String alias, Set<String> allowedCols) {
        if (clause == null || clause.trim().isEmpty()) {
            return "";
        }
        
        // 1. 剥离外层匹配括号
        String stripped = stripOuterBrackets(clause);
        
        // 2. 按顶级 AND/OR 分割条件
        List<ConditionSegment> segments = splitTopLevelConditions(stripped);
        List<ConditionSegment> keptConditions = new ArrayList<>();
        
        for (ConditionSegment seg : segments) {
            if (!hasUnknownColumn(seg.condition, alias, allowedCols)) {
                keptConditions.add(seg);
            }
        }
        
        if (keptConditions.isEmpty()) {
            return "";
        }
        
        // 3. 重组保留的条件
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keptConditions.size(); i++) {
            ConditionSegment seg = keptConditions.get(i);
            sb.append(seg.condition);
            if (i < keptConditions.size() - 1) {
                String op = seg.nextOperator != null ? seg.nextOperator : "AND";
                sb.append(" ").append(op).append(" ");
            }
        }
        
        return sb.toString();
    }

    private String stripOuterBrackets(String s) {
        if (s == null) {
            return null;
        }
        s = s.trim();
        Pattern optionalParamPattern = Pattern.compile(
                "^\\s*:[a-zA-Z_][a-zA-Z0-9_]*\\s+IS\\s+NULL\\s+OR\\s+", Pattern.CASE_INSENSITIVE);
        
        while (s.startsWith("(") && s.endsWith(")")) {
            // 检查首尾的括号是否匹配
            int depth = 0;
            boolean match = true;
            for (int i = 0; i < s.length() - 1; i++) {
                char c = s.charAt(i);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                }
                if (depth == 0) {
                    match = false;
                    break;
                }
            }
            if (match && depth == 1) {
                String potentialStripped = s.substring(1, s.length() - 1).trim();
                // 如果剥离后是可选参数模板的结构，我们不要剥离它，以保留为整体块
                if (optionalParamPattern.matcher(potentialStripped).find()) {
                    break;
                }
                s = potentialStripped;
            } else {
                break;
            }
        }
        return s;
    }

    private List<ConditionSegment> splitTopLevelConditions(String clause) {
        List<ConditionSegment> segments = new ArrayList<>();
        if (clause == null || clause.trim().isEmpty()) {
            return segments;
        }

        int depth = 0;
        boolean inQuote = false;
        int lastStart = 0;
        int len = clause.length();

        for (int i = 0; i < len; i++) {
            char c = clause.charAt(i);
            if (c == '\'') {
                if (i > 0 && clause.charAt(i - 1) == '\\') {
                    // 转义引号，不改变状态
                } else {
                    inQuote = !inQuote;
                }
            } else if (!inQuote) {
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (depth == 0) {
                    String op = null;
                    int opLen = 0;
                    if (startsWithIgnoreCaseWord(clause, i, "AND")) {
                        op = "AND";
                        opLen = 3;
                    } else if (startsWithIgnoreCaseWord(clause, i, "OR")) {
                        op = "OR";
                        opLen = 2;
                    }

                    if (op != null) {
                        String cond = clause.substring(lastStart, i).trim();
                        segments.add(new ConditionSegment(cond, op));
                        i += opLen - 1;
                        lastStart = i + 1;
                    }
                }
            }
        }

        if (lastStart < len) {
            String cond = clause.substring(lastStart).trim();
            segments.add(new ConditionSegment(cond, null));
        }

        return segments;
    }

    private boolean startsWithIgnoreCaseWord(String s, int index, String keyword) {
        int keyLen = keyword.length();
        if (index + keyLen > s.length()) {
            return false;
        }
        if (index > 0) {
            char prev = s.charAt(index - 1);
            if (Character.isLetterOrDigit(prev) || prev == '_') {
                return false;
            }
        }
        int nextIndex = index + keyLen;
        if (nextIndex < s.length()) {
            char next = s.charAt(nextIndex);
            if (Character.isLetterOrDigit(next) || next == '_') {
                return false;
            }
        }
        return s.substring(index, nextIndex).equalsIgnoreCase(keyword);
    }

    private boolean hasUnknownColumn(String condition, String alias, Set<String> allowedCols) {
        if (condition == null || condition.trim().isEmpty()) {
            return false;
        }
        Matcher colMatcher = Pattern.compile(
                "\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b").matcher(condition);
        while (colMatcher.find()) {
            String col = colMatcher.group(1);
            if (!allowedCols.contains(col) && !allowedCols.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                log.info("条件子句检测到不存在的列 {}.{}，所在条件段为: {}", alias, col, condition.trim());
                return true;
            }
        }
        return false;
    }

    private static class ConditionSegment {
        String condition;
        String nextOperator;

        ConditionSegment(String condition, String nextOperator) {
            this.condition = condition;
            this.nextOperator = nextOperator;
        }
    }


    /**
     * 从 ORDER BY 中删除不存在的列
     */
    private String removeOrderByUnknownColumns(String clause, String alias, Set<String> allowedCols) {
        String[] items = clause.split(",");
        List<String> keptItems = new ArrayList<>();
        
        for (String item : items) {
            String trimmed = item.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            
            // 提取列名
            Matcher colMatcher = Pattern.compile(
                    "\\b" + Pattern.quote(alias) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b").matcher(trimmed);
            
            boolean keep = true;
            while (colMatcher.find()) {
                String col = colMatcher.group(1);
                if (!allowedCols.contains(col) && !allowedCols.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                    keep = false;
                    log.info("ORDER BY 子句：删除不存在的列 {}.{}", alias, col);
                    break;
                }
            }
            
            if (keep) {
                keptItems.add(trimmed);
            }
        }
        
        return String.join(", ", keptItems);
    }

    /**
     * 从 GROUP BY 中删除不存在的列
     */
    private String removeGroupByUnknownColumns(String clause, String alias, Set<String> allowedCols) {
        return removeOrderByUnknownColumns(clause, alias, allowedCols); // 复用相同逻辑
    }

    /**
     * 查找关键字在 SQL 中的位置（不区分大小写）
     */
    private int findKeywordPosition(String sql, String keyword) {
        String lowerSql = sql.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();
        int pos = 0;
        
        while ((pos = lowerSql.indexOf(lowerKeyword, pos)) != -1) {
            // 检查是否为独立单词
            boolean isWordStart = pos == 0 || !Character.isLetterOrDigit(sql.charAt(pos - 1));
            boolean isWordEnd = pos + lowerKeyword.length() >= sql.length() 
                    || !Character.isLetterOrDigit(sql.charAt(pos + lowerKeyword.length()));
            
            if (isWordStart && isWordEnd) {
                return pos;
            }
            pos += lowerKeyword.length();
        }
        
        return -1;
    }

    /**
     * 查找下一个关键字的位置
     */
    private int findNextKeywordPosition(String sql, int startPos, String[] keywords) {
        int minPos = -1;
        for (String keyword : keywords) {
            int pos = findKeywordPosition(sql.substring(startPos), keyword);
            if (pos != -1) {
                int absolutePos = startPos + pos;
                if (minPos == -1 || absolutePos < minPos) {
                    minPos = absolutePos;
                }
            }
        }
        return minPos;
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
     * Used to confirm the statement starts with SELECT、WITH、INSERT 或 UPDATE.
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
