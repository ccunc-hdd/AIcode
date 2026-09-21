package com.huidiandian.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 修正 AI 生成自定义 SQL 的常见语法毛刺：关键字粘连、空 SELECT、? 占位符。
 */
public final class DataServiceSqlNormalizer {

    private static final Pattern INSERT_SELECT = Pattern.compile(
            "(?is)(INSERT\\s+INTO\\s+[`\"\\w.]+\\s*\\()([^)]+)(\\)\\s*SELECT\\s+)(.+?)(\\s+FROM\\b)");

    private static final Pattern EQ_QUESTION = Pattern.compile(
            "\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*\\?");

    private DataServiceSqlNormalizer() {
    }

    /**
     * 规范化 AI 生成的数据服务 SQL。
     *
     * @param sql 原始 SQL
     * @return 规范化后的 SQL；入参为空则原样返回
     */
    public static String normalize(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        String         fixed = fixEmptySelectFrom(sql);
        fixed = fixMissingKeywordSpaces(fixed);
        fixed = fixNamedParamSpaces(fixed);
        fixed = replaceInsertSelectQuestionMarks(fixed);
        fixed = replaceEqualityQuestionMarks(fixed);
        // JDBC 预编译：CAST(:p AS CHAR) 无长度会被截成空串；IFNULL(:p,'') 对绑定 NULL 仍返回 NULL，空查询被滤成 0 行
        fixed = fixPreparedCastChar(fixed);
        fixed = fixPreparedIfNull(fixed);
        fixed = normalizeWhereParamAliases(fixed);
        return fixed;
    }

    /**
     * 将 WHERE 中误用 SELECT 别名（camelCase）的冒号入参，规范为对应物理下划线列名。
     * <p>仅在参数名与物理列存在别名关系（或日期起止后缀）时改名，
     * 禁止把 {@code t.del_flag = '0' ... :title} 跨条件误改成 {@code :del_flag}。
     */
    public static String normalizeWhereParamAliases(String sql) {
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
            String targetParam = null;
            if (context.matches("(?i).*(>=|>\\s).*") && isStartDateParam(paramName)) {
                targetParam = physicalCol + "_start";
            } else if (context.matches("(?i).*(<=|<\\s).*") && isEndDateParam(paramName)) {
                targetParam = physicalCol + "_end";
            } else if (isCamelAliasOfPhysical(paramName, physicalCol)) {
                targetParam = physicalCol;
            }
            if (targetParam != null) {
                paramRename.put(paramName, targetParam);
            }
        }
        if (paramRename.isEmpty()) {
            return sql;
        }
        String result = sql;
        for (Map.Entry<String, String> entry : paramRename.entrySet()) {
            result = result.replaceAll(":" + Pattern.quote(entry.getKey()) + "\\b", ":" + entry.getValue());
        }
        return result;
    }

    private static boolean isCamelAliasOfPhysical(String paramName, String physicalCol) {
        if (StringUtils.isEmpty(paramName) || StringUtils.isEmpty(physicalCol)) {
            return false;
        }
        if (physicalCol.equalsIgnoreCase(paramName)) {
            return true;
        }
        String snake = paramName.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        return physicalCol.equalsIgnoreCase(snake);
    }

    private static boolean isStartDateParam(String paramName) {
        return "startDate".equals(paramName) || paramName.endsWith("Start") || paramName.endsWith("_start");
    }

    private static boolean isEndDateParam(String paramName) {
        return "endDate".equals(paramName) || paramName.endsWith("End") || paramName.endsWith("_end");
    }

    /**
     * {@code CAST(:param AS CHAR)} → {@code CAST(:param AS CHAR(64))}，避免预编译把参数截成空串导致等值匹配失败。
     * 已带长度的 {@code CHAR(n)} 不改。
     */
    static String fixPreparedCastChar(String sql) {
        return sql.replaceAll(
                "(?i)CAST\\s*\\(\\s*(:[a-zA-Z_][a-zA-Z0-9_]*)\\s+AS\\s+CHAR\\s*\\)",
                "CAST($1 AS CHAR(64))");
    }

    /**
     * {@code IFNULL(:param, '')} → {@code CASE WHEN :param IS NULL THEN '' ELSE :param END}。
     * MySQL 预编译绑定 NULL 时 IFNULL 仍返回 NULL，{@code NULL = ''} 会把可选条件滤成 0 行。
     */
    static String fixPreparedIfNull(String sql) {
        return sql.replaceAll(
                "(?i)IFNULL\\s*\\(\\s*(:[a-zA-Z_][a-zA-Z0-9_]*)\\s*,\\s*''\\s*\\)",
                "(CASE WHEN $1 IS NULL THEN '' ELSE $1 END)");
    }

    /**
     * {@code : name} → {@code :name}（冒号与参数名之间误插空格）
     */
    static String fixNamedParamSpaces(String sql) {
        return sql.replaceAll("(?<!:):\\s+([a-zA-Z_][a-zA-Z0-9_]*)", ":$1");
    }

    /**
     * {@code SELECT FROM} → {@code SELECT 1 FROM}
     */
    static String fixEmptySelectFrom(String sql) {
        return sql.replaceAll("(?i)\\bSELECT\\s+FROM\\b", "SELECT 1 FROM");
    }

    /**
     * 修复关键字与前一 token 粘连，如 {@code NOW()FROM}、{@code DUALWHERE}、{@code )SELECT}、
     * {@code NULLGROUP BY}（WHERE 重建 trim 后常见）。
     */
    static String fixMissingKeywordSpaces(String sql) {
        String fixed = sql;
        fixed = fixed.replaceAll("([a-zA-Z0-9_'\"`)\\]])(?i)(FROM\\b)", "$1 $2");
        fixed = fixed.replaceAll("([a-zA-Z0-9_'\"`)\\]])(?i)(WHERE\\b)", "$1 $2");
        fixed = fixed.replaceAll("(\\))(?i)(SELECT\\b)", "$1 $2");
        fixed = fixed.replaceAll("([a-zA-Z0-9_'\"`)\\]])(?i)(GROUP\\s+BY\\b)", "$1 $2");
        fixed = fixed.replaceAll("([a-zA-Z0-9_'\"`)\\]])(?i)(ORDER\\s+BY\\b)", "$1 $2");
        fixed = fixed.replaceAll("([a-zA-Z0-9_'\"`)\\]])(?i)(HAVING\\b)", "$1 $2");
        fixed = fixed.replaceAll("([a-zA-Z0-9_'\"`)\\]])(?i)(LIMIT\\b)", "$1 $2");
        return fixed;
    }

    /**
     * INSERT ... (cols) SELECT ?, ? ... 按列名映射为 :col。
     */
    static String replaceInsertSelectQuestionMarks(String sql) {
        Matcher matcher = INSERT_SELECT.matcher(sql);
        if (!matcher.find()) {
            return sql;
        }
        String[] cols = matcher.group(2).split(",");
        List<String> selectItems = splitTopLevelCommaItems(matcher.group(4));
        List<String> rewritten = new ArrayList<>(selectItems.size());
        for (int i = 0; i < selectItems.size(); i++) {
            String item = selectItems.get(i).trim();
            if ("?".equals(item) && i < cols.length) {
                String col = cols[i].trim().replace("`", "").replace("\"", "");
                if (StringUtils.isNotEmpty(col)) {
                    rewritten.add(":" + col);
                    continue;
                }
            }
            rewritten.add(selectItems.get(i).trim());
        }
        String rebuilt = matcher.group(1) + matcher.group(2) + matcher.group(3)
                + String.join(", ", rewritten) + matcher.group(5);
        return sql.substring(0, matcher.start()) + rebuilt + sql.substring(matcher.end());
    }

    /**
     * {@code col = ?} → {@code col = :col}
     */
    static String replaceEqualityQuestionMarks(String sql) {
        Matcher matcher = EQ_QUESTION.matcher(sql);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String col = matcher.group(1);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(col + " = :" + col));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static List<String> splitTopLevelCommaItems(String clause) {
        List<String> items = new ArrayList<>();
        if (clause == null) {
            return items;
        }
        StringBuilder current = new StringBuilder();
        int depth = 0;
        boolean inSingle = false;
        for (int i = 0; i < clause.length(); i++) {
            char c = clause.charAt(i);
            if (inSingle) {
                current.append(c);
                if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (c == '\'') {
                inSingle = true;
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
        if (current.length() > 0) {
            items.add(current.toString());
        }
        return items;
    }
}
