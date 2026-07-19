package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.ai.service.lowcode.poc.templatecodegen.DeterministicVueTemplateGenerator;
import com.huidiandian.common.utils.StringUtils;

/**
 * 将模型返回的结构化锚点填充应用到确定性模板骨架。
 * <p>
 * 未知/越界锚点拒绝；禁止改动 LC_BLOCK、表名、serviceCode。
 */
public final class TemplateAssistedAnchorFiller {

    private static final Pattern HTML_ANCHOR = Pattern.compile(
            "<!--\\s*" + Pattern.quote(DeterministicVueTemplateGenerator.MODEL_FILL)
                    + "\\s+([A-Za-z0-9_]+)\\s+-\\s+.*?\\s*-->",
            Pattern.DOTALL);
    private static final Pattern SCRIPT_ANCHOR = Pattern.compile(
            "/\\*\\s*" + Pattern.quote(DeterministicVueTemplateGenerator.MODEL_FILL)
                    + "\\s+([A-Za-z0-9_]+)\\s+-\\s+.*?\\s*\\*/",
            Pattern.DOTALL);

    private TemplateAssistedAnchorFiller() {
    }

    /**
     * @param skeleton      确定性模板 Vue 源码
     * @param anchorFills   锚点 id → 填充片段（不含锚点注释本身）
     */
    public static TemplateAssistedFillResult apply(String skeleton, Map<String, String> anchorFills) {
        if (StringUtils.isEmpty(skeleton)) {
            return TemplateAssistedFillResult.rejected("模板骨架为空");
        }
        Map<String, String> fills = anchorFills == null ? Map.of() : anchorFills;
        List<String> allowedAnchors = DeterministicVueTemplateGenerator.collectAnchorIds(skeleton);
        if (hasDuplicateAnchors(allowedAnchors)) {
            return TemplateAssistedFillResult.rejected("模板骨架存在重复锚点 id，拒绝填充");
        }
        Set<String> allowedSet = new LinkedHashSet<>(allowedAnchors);

        for (String anchorId : fills.keySet()) {
            if (!allowedSet.contains(anchorId)) {
                return TemplateAssistedFillResult.rejected("未知或越界锚点: " + anchorId);
            }
        }

        for (Map.Entry<String, String> entry : fills.entrySet()) {
            String rejection = validateFillContent(entry.getKey(), entry.getValue());
            if (rejection != null) {
                return TemplateAssistedFillResult.rejected(rejection);
            }
        }

        String filled = replaceAnchors(skeleton, fills, allowedSet);
        String protectedRejection = validateProtectedRegionsUnchanged(skeleton, filled);
        if (protectedRejection != null) {
            return TemplateAssistedFillResult.rejected(protectedRejection);
        }
        return TemplateAssistedFillResult.succeeded(filled);
    }

    static boolean hasDuplicateAnchors(List<String> anchorIds) {
        if (anchorIds == null || anchorIds.isEmpty()) {
            return false;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String id : anchorIds) {
            if (!seen.add(id)) {
                return true;
            }
        }
        return false;
    }

    private static String validateFillContent(String anchorId, String content) {
        if (content == null) {
            return "锚点 " + anchorId + " 填充内容为空";
        }
        if (content.contains("<!-- LC_BLOCK:") || content.contains("<!-- /LC_BLOCK -->")) {
            return "锚点 " + anchorId + " 禁止修改 LC_BLOCK 标记";
        }
        if (content.contains("table-name=\"") || content.contains("service-code=\"")) {
            return "锚点 " + anchorId + " 禁止修改 table-name / service-code";
        }
        return null;
    }

    private static String replaceAnchors(String skeleton, Map<String, String> fills, Set<String> allowedSet) {
        String result = skeleton;
        for (String anchorId : allowedSet) {
            if (!fills.containsKey(anchorId)) {
                continue;
            }
            String fill = fills.get(anchorId);
            result = replaceHtmlAnchor(result, anchorId, fill);
            result = replaceScriptAnchor(result, anchorId, fill);
        }
        return result;
    }

    private static String replaceHtmlAnchor(String source, String anchorId, String fill) {
        Matcher matcher = HTML_ANCHOR.matcher(source);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            if (anchorId.equals(matcher.group(1))) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(normalizeReplacement(fill)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String replaceScriptAnchor(String source, String anchorId, String fill) {
        Matcher matcher = SCRIPT_ANCHOR.matcher(source);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            if (anchorId.equals(matcher.group(1))) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(normalizeReplacement(fill)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String normalizeReplacement(String fill) {
        if (StringUtils.isEmpty(fill)) {
            return "";
        }
        return fill;
    }

    private static String validateProtectedRegionsUnchanged(String before, String after) {
        List<String> lcBlocksBefore = extractLcBlockMarkers(before);
        List<String> lcBlocksAfter = extractLcBlockMarkers(after);
        if (!lcBlocksBefore.equals(lcBlocksAfter)) {
            return "填充后 LC_BLOCK 标记发生变化";
        }
        List<String> tableNamesBefore = extractAttrValues(before, "table-name");
        List<String> tableNamesAfter = extractAttrValues(after, "table-name");
        if (!tableNamesBefore.equals(tableNamesAfter)) {
            return "填充后 table-name 发生变化";
        }
        List<String> serviceCodesBefore = extractAttrValues(before, "service-code");
        List<String> serviceCodesAfter = extractAttrValues(after, "service-code");
        if (!serviceCodesBefore.equals(serviceCodesAfter)) {
            return "填充后 service-code 发生变化";
        }
        return null;
    }

    private static List<String> extractLcBlockMarkers(String source) {
        List<String> markers = new ArrayList<>();
        int from = 0;
        while (from < source.length()) {
            int openIdx = source.indexOf("<!-- LC_BLOCK:", from);
            int closeIdx = source.indexOf("<!-- /LC_BLOCK -->", from);
            if (openIdx < 0 && closeIdx < 0) {
                break;
            }
            if (openIdx >= 0 && (closeIdx < 0 || openIdx < closeIdx)) {
                int lineEnd = source.indexOf("-->", openIdx);
                if (lineEnd < 0) {
                    break;
                }
                markers.add(source.substring(openIdx, lineEnd + 3));
                from = lineEnd + 3;
            } else {
                markers.add("<!-- /LC_BLOCK -->");
                from = closeIdx + 18;
            }
        }
        return markers;
    }

    private static List<String> extractAttrValues(String source, String attrName) {
        if (StringUtils.isEmpty(source)) {
            return List.of();
        }
        String marker = attrName + "=\"";
        List<String> values = new ArrayList<>();
        int from = 0;
        while (true) {
            int start = source.indexOf(marker, from);
            if (start < 0) {
                break;
            }
            int valueStart = start + marker.length();
            int valueEnd = source.indexOf('"', valueStart);
            if (valueEnd < 0) {
                break;
            }
            values.add(source.substring(valueStart, valueEnd));
            from = valueEnd + 1;
        }
        return Collections.unmodifiableList(values);
    }
}
