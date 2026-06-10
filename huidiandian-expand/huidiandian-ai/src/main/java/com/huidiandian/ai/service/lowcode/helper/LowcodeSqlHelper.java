package com.huidiandian.ai.service.lowcode.helper;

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
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelService;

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

    private static final Set<String> SYSTEM_TABLE_COLUMNS = Set.of(
            "id", "create_by", "create_time", "update_by", "update_time", "del_flag", "remark",
            "dept_id", "user_name", "nick_name", "dept_name", "parent_id", "ancestors", "order_num", "status");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ISysLcModelService modelService;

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
        return content;
    }

    private void appendSqlIfValid(List<String> sqls, String sql) {
        if (StringUtils.isEmpty(sql)) {
            return;
        }
        String cleaned = sql.replaceAll("(?m)^\\s*```(?:sql)?\\s*$", "")
                .replaceAll("(?m)^\\s*```\\s*$", "").trim();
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
            if (isSqlSectionBoundary(trimmed)) {
                if (sb.length() > 0) {
                    result.add(sb.toString().trim());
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
            }
        }
        if (sb.length() > 0) {
            result.add(sb.toString().trim());
        }
        return result;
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
     * 校验前自动修正：将裸写的 {@code t.col = :col} 补全为可选参数模板，
     * 与提示词 3.3 红线三保持一致。
     */
    public String autoFixSql(String sql) {
        return autoFixSql(sql, null);
    }

    public String autoFixSql(String sql, SysLcPageSource source) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        String fixed = wrapBareEqualityFilters(sql);
        fixed = simplifyRedundantJoinsForDirectColumns(fixed, source);
        return fixed;
    }

    /**
     * 对 &lt;sqls&gt; 块内每条 SQL 执行 {@link #autoFixSql}，并写回原文。
     */
    public String applyAutoFixToSqlBlock(String content) {
        if (StringUtils.isEmpty(content)) {
            return content;
        }
        List<String> sqls = extractSqls(content);
        String result = content;
        for (String sql : sqls) {
            String fixed = autoFixSql(sql);
            if (!sql.equals(fixed)) {
                log.info("已自动补全 SQL 可选参数过滤: {}", fixed);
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

        String physicalColumnError = validateMainTablePhysicalColumns(sql, source);
        if (physicalColumnError != null) {
            return physicalColumnError;
        }

        String lowerSql = sql.toLowerCase();
        String[] bannedKeywords = {
            "delete", "drop", "alter", "truncate", "create",
            "rollback", "rename", "comment", "grant", "revoke", "commit"
        };
        for (String keyword : bannedKeywords) {
            if (lowerSql.matches(".*\\b" + keyword + "\\b.*")) {
                return "安全规则拦截：包含禁止使用的敏感词 [" + keyword + "]";
            }
        }

        try {
            String explainSql = prepareExplainSql(sql);
            jdbcTemplate.execute("EXPLAIN " + explainSql);
            return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
        } catch (Exception e) {
            return buildValidationErrorMessage(e.getMessage(), sql);
        }
    }

    /**
     * EXPLAIN Dry-run：占位符替换为空字符串，避免 {@code col = NULL} 语法问题。
     */
    private String prepareExplainSql(String sql) {
        String explainSql = sql.replaceAll(":[a-zA-Z0-9_]+", "''");
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+\\d+(\\s*,\\s*\\d+)?", "");
        explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+''", "");
        return explainSql;
    }

    /**
     * 将 {@code t.field = :param} 补全为
     * {@code ( :param IS NULL OR :param = '' OR t.field = :param )}。
     * 已包含 {@code :param IS NULL} 前缀的片段不再重复包裹。
     */
    private String wrapBareEqualityFilters(String sql) {
        Pattern pattern = Pattern.compile("\\bt\\.([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*:([a-zA-Z_][a-zA-Z0-9_]*)\\b");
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
                replacement = "( :" + param + " IS NULL OR :" + param + " = '' OR t." + col + " = :" + param + " )";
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
        } else if (dbMessage != null && (dbMessage.contains("doesn't exist")
                || dbMessage.contains("Unknown column"))) {
            hint = "\n【修正提示】表或列不存在，请严格对照附录 B 物理字段白名单，删除不存在的列。"
                    + "子表列表请用主表外键（如 gzjh_id）过滤，勿用主表字段（如 gzlc）；"
                    + "若 fzbmmc/fzr 等为子表物理列则直接 SELECT t.xxx，禁止 JOIN sys_dept/sys_user。";
        }
        return dbMessage + hint + "\nDry-run SQL: " + prepareExplainSql(sql);
    }

    /**
     * 在 EXPLAIN 前校验主表别名 t 引用的物理列是否存在于模型白名单。
     */
    private String validateMainTablePhysicalColumns(String sql, SysLcPageSource source) {
        if (source == null || StringUtils.isEmpty(sql)) {
            return null;
        }
        Matcher fromMatcher = FROM_MAIN_TABLE.matcher(sql);
        if (!fromMatcher.find()) {
            return null;
        }
        String tableName = fromMatcher.group(1);
        Set<String> allowed = loadTableColumnsByName(tableName);
        if (allowed.isEmpty()) {
            return null;
        }
        List<String> unknown = new ArrayList<>();
        Matcher colMatcher = T_COLUMN_REF.matcher(sql);
        while (colMatcher.find()) {
            String col = colMatcher.group(1);
            if (allowed.contains(col) || allowed.contains(LowcodeVueTextUtil.toCamelCase(col))) {
                continue;
            }
            unknown.add(col);
        }
        if (unknown.isEmpty()) {
            return null;
        }
        return "物理列校验失败：表 " + tableName + " 不存在以下列：" + String.join(", ", unknown)
                + "。请对照附录 B 删除或改写；子表过滤请用外键列（如 gzjh_id），"
                + "若展示列本身为物理列则禁止 JOIN 关联表做名称转换。";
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
        Set<String> physicalCols = loadTableColumnsByName(tableName);
        if (physicalCols.isEmpty()) {
            return sql;
        }
        String result = sql;
        Matcher deptJoin = MISJOIN_DEPT_ON_NAME.matcher(result);
        if (deptJoin.find()) {
            String col = deptJoin.group(1);
            if (physicalCols.contains(col)) {
                result = result.replaceAll("(?is)LEFT\\s+JOIN\\s+sys_dept\\s+\\w+\\s+ON\\s+\\w+\\.dept_id\\s*=\\s*t\\."
                        + Pattern.quote(col) + "\\s*", "");
                result = result.replaceAll("(?is)\\w+\\.dept_name\\s+AS\\s+" + Pattern.quote(col), "t." + col + " AS " + col);
                log.info("已移除子表多余 sys_dept JOIN，改回 t.{}", col);
            }
        }
        Matcher userJoin = MISJOIN_USER_ON_NAME.matcher(result);
        if (userJoin.find()) {
            String col = userJoin.group(1);
            if (physicalCols.contains(col)) {
                result = result.replaceAll("(?is)LEFT\\s+JOIN\\s+sys_user\\s+\\w+\\s+ON\\s+\\w+\\.user_id\\s*=\\s*t\\."
                        + Pattern.quote(col) + "\\s*", "");
                result = result.replaceAll("(?is)\\w+\\.nick_name\\s+AS\\s+" + Pattern.quote(col), "t." + col + " AS " + col);
                result = result.replaceAll("(?is)\\w+\\.user_name\\s+AS\\s+" + Pattern.quote(col), "t." + col + " AS " + col);
                log.info("已移除子表多余 sys_user JOIN，改回 t.{}", col);
            }
        }
        return result;
    }

    private Set<String> loadTableColumnsByName(String tableName) {
        Set<String> columns = new LinkedHashSet<>(SYSTEM_TABLE_COLUMNS);
        if (StringUtils.isEmpty(tableName) || modelService == null) {
            return columns;
        }
        SysLcModelTable query = new SysLcModelTable();
        query.setTableName(tableName);
        List<SysLcModelTable> tables = modelService.selectModelTableListWithParam(query);
        if (tables == null) {
            return columns;
        }
        for (SysLcModelTable table : tables) {
            List<SysLcModelColumn> modelColumns = modelService.selectModelColumnList(table.getId());
            if (modelColumns == null) {
                continue;
            }
            for (SysLcModelColumn column : modelColumns) {
                if (column != null && StringUtils.isNotEmpty(column.getColumnName())) {
                    columns.add(column.getColumnName());
                }
            }
        }
        return columns;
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

}