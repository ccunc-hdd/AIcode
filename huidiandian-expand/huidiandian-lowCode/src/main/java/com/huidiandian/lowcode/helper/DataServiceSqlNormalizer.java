package com.huidiandian.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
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
        String fixed = fixEmptySelectFrom(sql);
        fixed = fixMissingKeywordSpaces(fixed);
        fixed = fixNamedParamSpaces(fixed);
        fixed = replaceInsertSelectQuestionMarks(fixed);
        fixed = replaceEqualityQuestionMarks(fixed);
        return fixed;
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
