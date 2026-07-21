package com.huidiandian.ai.service.lowcode.helper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化后处理：解包列表模板中 {@code !== null} 挡不住字符串 {@code 'null'} 的展示缺陷。
 */
public final class PageOptimizeDisplayNullCorrector {

    private static final String CARD_FIELD_OLD =
            "{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}";

    private static final String CARD_FIELD_NEW =
            "{{ (row[col.columnName] == null || row[col.columnName] === '' "
                    + "|| row[col.columnName] === 'null') ? '-' : row[col.columnName] }}";

    private static final Pattern ROW_NOT_NULL_TERNARY = Pattern.compile(
            "([\\w.\\[\\]'\"]+)\\s*!==\\s*null\\s*\\?\\s*\\1\\s*:\\s*('(?:[^']*)'|\"(?:[^\"]*)\"|\\([^)]*\\)|[^\\s{}]+)");

    private PageOptimizeDisplayNullCorrector() {
    }

    public static String correct(String vueSource, String requirement) {
        if (StringUtils.isEmpty(vueSource) || !shouldApply(vueSource, requirement)) {
            return vueSource;
        }
        String result = vueSource;
        if (result.contains(CARD_FIELD_OLD)) {
            result = result.replace(CARD_FIELD_OLD, CARD_FIELD_NEW);
        }
        result = fixRowNotNullTernary(result);
        return result;
    }

    static boolean shouldApply(String vueSource, String requirement) {
        if (StringUtils.isNotEmpty(requirement)
                && requirement.matches("(?s).*(null|空值|占位|--|-).*")) {
            return vueSource.contains("!== null") || vueSource.contains("== null");
        }
        return vueSource.contains("=== 'null'") && vueSource.contains("!== null");
    }

    private static String fixRowNotNullTernary(String vueSource) {
        Matcher matcher = ROW_NOT_NULL_TERNARY.matcher(vueSource);
        StringBuffer buffer = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String expr = matcher.group(1).trim();
            String fallback = matcher.group(2).trim();
            if (expr.contains("=== 'null'") || expr.contains("== null ||")) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String replacement = "((" + expr + " == null || " + expr + " === '' || " + expr
                    + " === 'null') ? " + fallback + " : " + expr + ")";
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
            changed = true;
        }
        if (!changed) {
            return vueSource;
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
