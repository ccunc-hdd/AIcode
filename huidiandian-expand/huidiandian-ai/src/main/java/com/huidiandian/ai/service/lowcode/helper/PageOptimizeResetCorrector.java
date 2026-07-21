package com.huidiandian.ai.service.lowcode.helper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化后处理：外层导航树通过 defaultQueryParams 过滤时，重置须同步清空。
 */
public final class PageOptimizeResetCorrector {

    private static final Pattern RESET_FN = Pattern.compile(
            "(const\\s+(lc_lclist_\\d+)_resetQuery\\s*=\\s*\\(\\)\\s*=>\\s*\\{)([\\s\\S]*?)(\\n\\s*\\};)");

    private static final Pattern RESET_CLEARS_DEFAULT = Pattern.compile(
            "defaultQueryParams\\.value\\s*=\\s*\\{\\s*\\}");

    private static final Pattern NAV_TREE_WITHOUT_REF = Pattern.compile(
            "(<el-tree\\s+)(?!ref=)([^>]*@node-click\\s*=\\s*\"([\\w]+)\"[^>]*>)");

    private PageOptimizeResetCorrector() {
    }

    /**
     * 当源码存在「导航树写 defaultQueryParams + 列表 resetQuery」结构缺陷时自动补齐。
     */
    public static String correct(String vueSource, String requirement) {
        if (StringUtils.isEmpty(vueSource) || !vueSource.contains("defaultQueryParams")) {
            return vueSource;
        }
        if (!shouldApply(vueSource, requirement)) {
            return vueSource;
        }
        String result = ensureNavTreeRef(vueSource);
        result = ensureResetClearsDefaultQueryParams(result);
        return result;
    }

    static boolean shouldApply(String vueSource, String requirement) {
        if (!hasNavTreeDefaultQueryParamsPattern(vueSource)) {
            return false;
        }
        if (StringUtils.isNotEmpty(requirement)
                && requirement.matches("(?s).*(重置|reset|清空.*过滤|清除.*节点|节点.*过滤|defaultQueryParams).*")) {
            return true;
        }
        return hasResetWithoutDefaultClear(vueSource);
    }

    static boolean hasNavTreeDefaultQueryParamsPattern(String vueSource) {
        return vueSource.contains("defaultQueryParams.value")
                && (vueSource.contains("@node-click") || vueSource.contains("handleNavTreeNodeClick"));
    }

    static boolean hasResetWithoutDefaultClear(String vueSource) {
        Matcher matcher = RESET_FN.matcher(vueSource);
        if (!matcher.find()) {
            return false;
        }
        return !RESET_CLEARS_DEFAULT.matcher(matcher.group(3)).find();
    }

    private static String ensureNavTreeRef(String vueSource) {
        if (vueSource.contains("navTreeRef")) {
            return vueSource;
        }
        String handler = resolveNavClickHandler(vueSource);
        if (StringUtils.isEmpty(handler)) {
            return vueSource;
        }
        Matcher treeMatcher = NAV_TREE_WITHOUT_REF.matcher(vueSource);
        if (!treeMatcher.find() || !handler.equals(treeMatcher.group(3))) {
            return vueSource;
        }
        String withRef = treeMatcher.replaceFirst("$1ref=\"navTreeRef\" $2");
        if (withRef.equals(vueSource)) {
            return vueSource;
        }
        if (!withRef.contains("const navTreeRef")) {
            if (withRef.contains("const lcListRef = ref(null);")) {
                withRef = withRef.replaceFirst(
                        "(const lcListRef = ref\\(null\\);)",
                        "$1\n  const navTreeRef = ref(null);");
            } else if (withRef.contains("const defaultQueryParams = ref({});")) {
                withRef = withRef.replaceFirst(
                        "(const defaultQueryParams = ref\\(\\{\\}\\);)",
                        "$1\n  const navTreeRef = ref(null);");
            }
        }
        return withRef;
    }

    private static String resolveNavClickHandler(String vueSource) {
        if (vueSource.contains("handleNavTreeNodeClick")) {
            return "handleNavTreeNodeClick";
        }
        Matcher matcher = Pattern.compile("@node-click\\s*=\\s*\"([\\w]+)\"").matcher(vueSource);
        while (matcher.find()) {
            String handler = matcher.group(1);
            int handlerIdx = vueSource.indexOf("const " + handler);
            if (handlerIdx < 0) {
                continue;
            }
            int bodyEnd = Math.min(vueSource.length(), handlerIdx + 800);
            String handlerSnippet = vueSource.substring(handlerIdx, bodyEnd);
            if (handlerSnippet.contains("defaultQueryParams.value")) {
                return handler;
            }
        }
        return "";
    }

    private static String ensureResetClearsDefaultQueryParams(String vueSource) {
        Matcher matcher = RESET_FN.matcher(vueSource);
        StringBuffer buffer = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String body = matcher.group(3);
            if (RESET_CLEARS_DEFAULT.matcher(body).find()) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            String injection = "\n    defaultQueryParams.value = {};\n    navTreeRef.value?.setCurrentKey(null);";
            String newBody = injectResetClear(body, injection);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(1) + newBody + matcher.group(4)));
            changed = true;
        }
        if (!changed) {
            return vueSource;
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private static String injectResetClear(String body, String injection) {
        int advancedIdx = body.indexOf("_handleAdvancedReset()");
        if (advancedIdx >= 0) {
            return body.substring(0, advancedIdx) + injection + "\n    " + body.substring(advancedIdx);
        }
        int getListIdx = body.indexOf("_getList()");
        if (getListIdx >= 0) {
            return body.substring(0, getListIdx) + injection + "\n    " + body.substring(getListIdx);
        }
        return body + injection;
    }
}
