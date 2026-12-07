package com.huidiandian.ai.service.lowcode.helper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化后处理：恢复 lc-relate-form-list 内层 lc-list 被掏空的 defaultQueryParams。
 * <p>
 * 关联列表依赖 relateMainTable / relateMainId / relateFieldName 过滤；
 * AI 补丁或误修正若写成空对象 {@code {}}，关闭弹窗触发 getList 会查出全表。
 * <p>
 * 当前仍匹配历史扁平 {@code lc_lclist_N_prop_defaultQueryParams}；
 * 对象绑定页若将 defaultQueryParams 放在 {@code createLcListRuntime} opts 内且被掏空，
 * 需依赖提示词约束 AI 保留 relate 三元组（本 Corrector 不改 opts 字面量，避免误伤）。
 */
public final class PageOptimizeRelateQueryParamsCorrector {

    private static final Pattern EMPTY_DQP = Pattern.compile(
            "(const\\s+(lc_lclist_\\d+)_prop_defaultQueryParams\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*"
                    + "__unpackNormalizeProp\\(\"defaultQueryParams\",\\s*)\\{\\s*\\}(\\s*\\)\\);)");

    private static final Pattern TABLE_RELATE_PREFIX = Pattern.compile(
            "const\\s+%sprop_tableName\\s*=\\s*computed\\(\\(\\)\\s*=>\\s*"
                    + "__unpackNormalizeProp\\(\"tableName\",\\s*(lc_lcrelateformlist_\\d+)_activeField");

    private PageOptimizeRelateQueryParamsCorrector() {
    }

    public static String correct(String vueSource) {
        if (StringUtils.isEmpty(vueSource) || !vueSource.contains("prop_defaultQueryParams")) {
            return vueSource;
        }
        if (!vueSource.contains("lcrelateformlist") && !vueSource.contains("relateMainTable")) {
            return vueSource;
        }
        Matcher matcher = EMPTY_DQP.matcher(vueSource);
        StringBuffer buffer = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String listPrefix = matcher.group(2) + "_";
            String relatePrefix = resolveRelatePrefix(vueSource, listPrefix);
            if (StringUtils.isEmpty(relatePrefix)) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String restored = matcher.group(1) + "{\n"
                    + "  relateMainTable: " + relatePrefix + "prop_tableName.value,\n"
                    + "  relateMainId: " + relatePrefix + "currentMainId.value,\n"
                    + "  relateFieldName: " + relatePrefix + "activeField.value?.columnName\n"
                    + "}" + matcher.group(3);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(restored));
            changed = true;
        }
        if (!changed) {
            return vueSource;
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private static String resolveRelatePrefix(String vueSource, String listPrefix) {
        Pattern tablePat = Pattern.compile(String.format(TABLE_RELATE_PREFIX.pattern(),
                Pattern.quote(listPrefix)));
        Matcher m = tablePat.matcher(vueSource);
        if (m.find()) {
            return m.group(1) + "_";
        }
        // 拆面板静态 table-name 场景：从 extraFormData / extraFormDataForField 反推
        Pattern extraPat = Pattern.compile(
                "const\\s+" + Pattern.quote(listPrefix)
                        + "prop_extraFormData\\s*=\\s*computed\\([\\s\\S]{0,400}?"
                        + "(lc_lcrelateformlist_\\d+)_extraFormDataForField");
        Matcher em = extraPat.matcher(vueSource);
        if (em.find()) {
            return em.group(1) + "_";
        }
        Matcher any = Pattern.compile("(lc_lcrelateformlist_\\d+)_").matcher(vueSource);
        if (any.find()) {
            return any.group(1) + "_";
        }
        return "";
    }
}
