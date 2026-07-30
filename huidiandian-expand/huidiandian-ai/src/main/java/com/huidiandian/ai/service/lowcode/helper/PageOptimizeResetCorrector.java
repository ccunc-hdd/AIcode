package com.huidiandian.ai.service.lowcode.helper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化后处理：外层导航树通过 defaultQueryParams 过滤时，重置须同步清空。
 * <p>
 * 仅针对「宿主可变的 defaultQueryParams ref」，不得误伤解包后的
 * {@code lc_lclist_N_prop_defaultQueryParams}（关联列表过滤条件）。
 */
public final class PageOptimizeResetCorrector {

    private static final Pattern RESET_FN = Pattern.compile(
            "(const\\s+(lc_lclist_\\d+)_resetQuery\\s*=\\s*\\(\\)\\s*=>\\s*\\{)([\\s\\S]*?)(\\n\\s*\\};)");

    private static final Pattern RESET_CLEARS_DEFAULT = Pattern.compile(
            "(?<![\\w$])defaultQueryParams\\.value\\s*=\\s*\\{\\s*\\}");

    /** 外层导航树写入可变 defaultQueryParams（排除 prop_defaultQueryParams） */
    private static final Pattern MUTABLE_DEFAULT_ASSIGN = Pattern.compile(
            "(?<![\\w$])defaultQueryParams\\.value\\s*=");

    private static final Pattern NAV_TREE_WITHOUT_REF = Pattern.compile(
            "(<el-tree\\s+)(?!ref=)([^>]*@node-click\\s*=\\s*\"([\\w]+)\"[^>]*>)");

    /** 误注入把 lc_lclist_N_handleAdvancedReset 拆成前缀 + 注入块 + _handleAdvancedReset */
    private static final Pattern CORRUPTED_RESET_INJECTION = Pattern.compile(
            "(lc_lclist_\\d+)\\s*\\r?\\n\\s*defaultQueryParams\\.value\\s*=\\s*\\{\\s*\\};\\s*\\r?\\n"
                    + "\\s*navTreeRef\\.value\\?\\.setCurrentKey\\(null\\);\\s*\\r?\\n"
                    + "\\s*_handleAdvancedReset\\(\\);");

    private static final Pattern ADVANCED_RESET_CALL = Pattern.compile(
            "\\b((?:lc_lclist_\\d+_)?handleAdvancedReset)\\(\\)");

    private static final Pattern GET_LIST_CALL = Pattern.compile(
            "\\b((?:lc_lclist_\\d+_)?getList)\\(\\)");

    private PageOptimizeResetCorrector() {
    }

    /**
     * 当源码存在「导航树写 defaultQueryParams + 列表 resetQuery」结构缺陷时自动补齐；
     * 同时修复历史误注入导致的 resetQuery 语法破损。
     */
    public static String correct(String vueSource, String requirement) {
        if (StringUtils.isEmpty(vueSource) || !vueSource.contains("defaultQueryParams")) {
            return vueSource;
        }
        String result = repairCorruptedResetInjection(vueSource);
        if (!shouldApply(result, requirement)) {
            return result;
        }
        result = ensureNavTreeRef(result);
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
        // 必须是可变 defaultQueryParams.value = ...，不能把 prop_defaultQueryParams.value 当成外层过滤
        if (!MUTABLE_DEFAULT_ASSIGN.matcher(vueSource).find()) {
            return false;
        }
        return vueSource.contains("handleNavTreeNodeClick")
                || hasNodeClickWritingDefaultQueryParams(vueSource);
    }

    static boolean hasResetWithoutDefaultClear(String vueSource) {
        Matcher matcher = RESET_FN.matcher(vueSource);
        if (!matcher.find()) {
            return false;
        }
        return !RESET_CLEARS_DEFAULT.matcher(matcher.group(3)).find();
    }

    /** 修复历史误注入：lc_lclist_N + 清空块 + _handleAdvancedReset → lc_lclist_N_handleAdvancedReset() */
    static String repairCorruptedResetInjection(String vueSource) {
        Matcher matcher = CORRUPTED_RESET_INJECTION.matcher(vueSource);
        if (!matcher.find()) {
            return vueSource;
        }
        return matcher.replaceAll("$1_handleAdvancedReset();");
    }

    private static boolean hasNodeClickWritingDefaultQueryParams(String vueSource) {
        Matcher matcher = Pattern.compile("@node-click\\s*=\\s*\"([\\w]+)\"").matcher(vueSource);
        while (matcher.find()) {
            String handler = matcher.group(1);
            if ("handleNavTreeNodeClick".equals(handler)) {
                return true;
            }
            int handlerIdx = vueSource.indexOf("const " + handler);
            if (handlerIdx < 0) {
                continue;
            }
            int bodyEnd = Math.min(vueSource.length(), handlerIdx + 800);
            String handlerSnippet = vueSource.substring(handlerIdx, bodyEnd);
            if (MUTABLE_DEFAULT_ASSIGN.matcher(handlerSnippet).find()) {
                return true;
            }
        }
        return false;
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
            if (MUTABLE_DEFAULT_ASSIGN.matcher(handlerSnippet).find()) {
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

    /**
     * 在完整函数调用前插入清空逻辑，禁止用 {@code _handleAdvancedReset} 子串切开
     * {@code lc_lclist_N_handleAdvancedReset}。
     */
    static String injectResetClear(String body, String injection) {
        Matcher advanced = ADVANCED_RESET_CALL.matcher(body);
        if (advanced.find()) {
            return body.substring(0, advanced.start())
                    + injection.trim() + "\n    "
                    + advanced.group(0)
                    + body.substring(advanced.end());
        }
        Matcher getList = GET_LIST_CALL.matcher(body);
        if (getList.find()) {
            return body.substring(0, getList.start())
                    + injection.trim() + "\n    "
                    + getList.group(0)
                    + body.substring(getList.end());
        }
        return body + injection;
    }
}
