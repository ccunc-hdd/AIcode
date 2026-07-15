package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化后处理：把 AI 按中文意译出的假字段名（如 reporttype）纠回模型真实物理名（如 infotype）。
 * <p>
 * 依据：中文注释/标签出现在上下文中，且对应物理列未使用时，将非法标识符替换为该物理列。
 */
public final class PageOptimizeFieldNameCorrector {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeFieldNameCorrector.class);

    private static final Pattern FIELD_ACCESS = Pattern.compile(
            "\\b(queryParams|form|row|advancedParams|record|detail|reportInfo)\\.([a-zA-Z_][a-zA-Z0-9_]*)");

    private static final Pattern CATEGORY_TYPE = Pattern.compile(
            "(categoryType\\s*[:=]\\s*['\"]|getCategoryTree\\(\\s*['\"])([^'\"]+)(['\"])");

    private static final Pattern PROP_BINDING = Pattern.compile(
            "\\b(?:prop|v-model|label-prop|value-key)\\s*=\\s*[\"']([a-zA-Z_][a-zA-Z0-9_]*)[\"']");

    private static final Set<String> RESERVED = Set.of(
            "value", "label", "children", "id", "key", "index", "item", "row", "scope",
            "data", "type", "name", "code", "status", "title", "total", "pageNum", "pageSize",
            "loading", "disabled", "visible", "options", "params", "query", "form", "rules");

    private PageOptimizeFieldNameCorrector() {
    }

    /**
     * @param vueSource        已应用补丁后的源码
     * @param commentToColumn  中文注释 → 物理列名（同表多列注释相同时后者覆盖）
     * @param allowedColumns   允许的物理列名集合（小写比对用）
     * @param hintContext      额外上下文（修改需求等），用于补充中文命中
     */
    public static String correct(String vueSource, Map<String, String> commentToColumn,
            Set<String> allowedColumns, String hintContext) {
        if (StringUtils.isEmpty(vueSource) || commentToColumn == null || commentToColumn.isEmpty()
                || allowedColumns == null || allowedColumns.isEmpty()) {
            return vueSource;
        }
        Set<String> allowedLower = toLowerSet(allowedColumns);
        String context = vueSource + "\n" + StringUtils.defaultString(hintContext);

        Map<String, String> inventToPhysical = new LinkedHashMap<>();
        collectUnknownTokens(vueSource).forEach(token -> {
            if (allowedLower.contains(token.toLowerCase(Locale.ROOT)) || RESERVED.contains(token)) {
                return;
            }
            String physical = resolvePhysicalByComment(token, context, commentToColumn, allowedLower, inventToPhysical);
            if (StringUtils.isNotEmpty(physical) && !physical.equals(token)) {
                inventToPhysical.put(token, physical);
            }
        });

        if (inventToPhysical.isEmpty()) {
            // 兜底：上下文有中文注释但其物理列完全未出现，且仅有一个非法字段令牌
            inventToPhysical.putAll(resolveLonelyUnknown(vueSource, context, commentToColumn, allowedLower));
        }

        if (inventToPhysical.isEmpty()) {
            return vueSource;
        }

        String corrected = vueSource;
        for (Map.Entry<String, String> entry : inventToPhysical.entrySet()) {
            corrected = replaceFieldToken(corrected, entry.getKey(), entry.getValue());
            log.info("页面优化字段纠错：{} → {}", entry.getKey(), entry.getValue());
        }
        return corrected;
    }

    private static Set<String> collectUnknownTokens(String source) {
        Set<String> tokens = new LinkedHashSet<>();
        Matcher access = FIELD_ACCESS.matcher(source);
        while (access.find()) {
            tokens.add(access.group(2));
        }
        Matcher props = PROP_BINDING.matcher(source);
        while (props.find()) {
            tokens.add(props.group(1));
        }
        Matcher cats = CATEGORY_TYPE.matcher(source);
        while (cats.find()) {
            String categoryType = cats.group(2);
            int idx = categoryType.lastIndexOf('_');
            if (idx >= 0 && idx < categoryType.length() - 1) {
                tokens.add(categoryType.substring(idx + 1));
            } else {
                tokens.add(categoryType);
            }
        }
        return tokens;
    }

    private static String resolvePhysicalByComment(String inventedToken, String context,
            Map<String, String> commentToColumn, Set<String> allowedLower,
            Map<String, String> alreadyMapped) {
        List<String> candidates = new ArrayList<>();
        for (Map.Entry<String, String> entry : commentToColumn.entrySet()) {
            String comment = entry.getKey();
            String column = entry.getValue();
            if (StringUtils.isEmpty(comment) || StringUtils.isEmpty(column)) {
                continue;
            }
            if (!context.contains(comment)) {
                continue;
            }
            if (!allowedLower.contains(column.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (alreadyMapped.containsValue(column)) {
                continue;
            }
            // 物理列已作为字段出现则不再把别的 token 映射过去
            if (sourceUsesColumn(context, column)) {
                continue;
            }
            candidates.add(column);
        }
        if (candidates.size() == 1) {
            return candidates.get(0);
        }
        // 多个候选：选与 inventedToken「意译」最像的（长度接近/包含 type 等弱信号），否则放弃以免误伤
        if (candidates.size() > 1) {
            String lowerInvented = inventedToken.toLowerCase(Locale.ROOT).replace("_", "");
            for (String column : candidates) {
                String comment = findCommentForColumn(commentToColumn, column);
                if (StringUtils.isEmpty(comment)) {
                    continue;
                }
                // 报送类型 ↔ reporttype：注释含「类型」且臆造名以 type 结尾
                if (comment.contains("类型") && lowerInvented.endsWith("type")) {
                    return column;
                }
                if (comment.contains("状态") && (lowerInvented.endsWith("status") || lowerInvented.endsWith("state"))) {
                    return column;
                }
                if (comment.contains("标题") && lowerInvented.contains("title")) {
                    return column;
                }
                if (comment.contains("名称") && lowerInvented.contains("name")) {
                    return column;
                }
            }
        }
        return null;
    }

    private static Map<String, String> resolveLonelyUnknown(String vueSource, String context,
            Map<String, String> commentToColumn, Set<String> allowedLower) {
        Map<String, String> result = new LinkedHashMap<>();
        List<String> unknown = new ArrayList<>();
        for (String token : collectUnknownTokens(vueSource)) {
            if (!allowedLower.contains(token.toLowerCase(Locale.ROOT)) && !RESERVED.contains(token)) {
                unknown.add(token);
            }
        }
        if (unknown.size() != 1) {
            return result;
        }
        List<String> unusedComments = new ArrayList<>();
        for (Map.Entry<String, String> entry : commentToColumn.entrySet()) {
            if (context.contains(entry.getKey()) && !sourceUsesColumn(vueSource, entry.getValue())
                    && allowedLower.contains(entry.getValue().toLowerCase(Locale.ROOT))) {
                unusedComments.add(entry.getKey());
            }
        }
        if (unusedComments.size() == 1) {
            result.put(unknown.get(0), commentToColumn.get(unusedComments.get(0)));
        }
        return result;
    }

    private static boolean sourceUsesColumn(String source, String column) {
        if (StringUtils.isEmpty(source) || StringUtils.isEmpty(column)) {
            return false;
        }
        Pattern used = Pattern.compile("\\b" + Pattern.quote(column) + "\\b");
        return used.matcher(source).find();
    }

    private static String findCommentForColumn(Map<String, String> commentToColumn, String column) {
        for (Map.Entry<String, String> entry : commentToColumn.entrySet()) {
            if (column.equals(entry.getValue())) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static String replaceFieldToken(String source, String from, String to) {
        String result = source;
        // queryParams.reporttype → queryParams.infotype
        result = result.replaceAll(
                "\\b((?:queryParams|form|row|advancedParams|record|detail|reportInfo)\\.)"
                        + Pattern.quote(from) + "\\b",
                "$1" + to);
        // prop="reporttype" / v-model 已覆盖部分；单独 prop/label
        result = result.replaceAll(
                "((?:prop|v-model|label-prop|value-key)\\s*=\\s*[\"'])"
                        + Pattern.quote(from) + "([\"'])",
                "$1" + to + "$2");
        // categoryType: 'lc_xxx_reporttype' → '..._infotype'
        result = result.replaceAll(
                "((?:categoryType\\s*[:=]\\s*['\"]|getCategoryTree\\(\\s*['\"])[^'\"]*_)"
                        + Pattern.quote(from) + "(['\"])",
                "$1" + to + "$2");
        // 裸 categoryType 意译码
        result = result.replaceAll(
                "((?:categoryType\\s*[:=]\\s*['\"]|getCategoryTree\\(\\s*['\"]))"
                        + Pattern.quote(from) + "(['\"])",
                "$1" + to + "$2");
        return result;
    }

    private static Set<String> toLowerSet(Set<String> values) {
        Set<String> lower = new LinkedHashSet<>();
        for (String value : values) {
            if (StringUtils.isNotEmpty(value)) {
                lower.add(value.toLowerCase(Locale.ROOT));
            }
        }
        return lower;
    }
}
