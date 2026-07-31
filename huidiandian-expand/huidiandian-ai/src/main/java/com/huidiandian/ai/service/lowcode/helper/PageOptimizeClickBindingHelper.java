package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 从解包 Vue 源码提取「元素事件 → 实际函数」绑定表，供页面优化提示词注入。
 * 解决线上「改了方法但点击仍走旧逻辑」：模型常改错函数或只新建未绑定函数。
 */
public final class PageOptimizeClickBindingHelper {

    private static final Pattern EVENT_BINDING = Pattern.compile(
            "@(?:click|node-click|dblclick|change|input)(?:\\.[\\w]+)*\\s*=\\s*[\"']([^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern HANDLER_NAME = Pattern.compile(
            "\\b((?:lc_[a-z]+_\\d+)(?:\\.[A-Za-z_][\\w]*|_[A-Za-z_][\\w]*)|(?:lc_[a-z]+_\\d+_)?[A-Za-z_][\\w]*)\\s*(?:\\(|$)");

    private static final Pattern CONST_FN = Pattern.compile(
            "const\\s+((?:lc_[a-z]+_\\d+_)?handle[A-Za-z0-9_]*)\\s*=");

    private static final Pattern ROW_ACTION_DISPATCH = Pattern.compile(
            "(?:type\\s*===?\\s*['\"](\\w+)['\"]|case\\s+['\"](\\w+)['\"])[\\s\\S]{0,160}?"
                    + "((?:lc_[a-z]+_\\d+[._])?handle[A-Za-z0-9_]*)\\s*\\(",
            Pattern.CASE_INSENSITIVE);

    private static final int MAX_BINDINGS = 40;

    private PageOptimizeClickBindingHelper() {
    }

    /**
     * 生成注入提示词的绑定表章节；无绑定时返回空串。
     */
    public static String buildContext(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "";
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueSource, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
        if (StringUtils.isEmpty(template)) {
            template = vueSource;
        }

        List<String> lines = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        Matcher eventMatcher = EVENT_BINDING.matcher(template);
        while (eventMatcher.find() && lines.size() < MAX_BINDINGS) {
            String expr = eventMatcher.group(1).trim();
            if (expr.isEmpty() || expr.startsWith("!") || expr.contains("=") && !expr.contains("(")) {
                // 跳过纯赋值式，如 isCollapsed = !isCollapsed（仍可收录若含 handle）
                if (!expr.contains("handle") && !expr.contains("Handle")) {
                    continue;
                }
            }
            String primary = extractPrimaryHandler(expr);
            if (StringUtils.isEmpty(primary) || !seen.add(expr + "->" + primary)) {
                continue;
            }
            StringBuilder line = new StringBuilder();
            line.append("- `@…=\"").append(abbrev(expr, 80)).append("\"` → 入口函数 `")
                    .append(primary).append("`");
            if (primary.contains("handleRowAction") && StringUtils.isNotEmpty(script)) {
                Map<String, String> dispatch = extractRowActionDispatch(script, primary);
                if (!dispatch.isEmpty()) {
                    line.append("；内部分发：");
                    List<String> parts = new ArrayList<>();
                    for (Map.Entry<String, String> e : dispatch.entrySet()) {
                        parts.add("`" + e.getKey() + "`→`" + e.getValue() + "`");
                    }
                    line.append(String.join("，", parts));
                } else {
                    line.append("（改行按钮行为时优先改此函数体内对应 type 分支，或其调用的 handleEdit/handleDelete 等）");
                }
            }
            lines.add(line.toString());
        }

        Set<String> declaredHandlers = new LinkedHashSet<>();
        if (StringUtils.isNotEmpty(script)) {
            Matcher fnMatcher = CONST_FN.matcher(script);
            while (fnMatcher.find()) {
                declaredHandlers.add(fnMatcher.group(1));
            }
        }

        if (lines.isEmpty() && declaredHandlers.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("### 2.8 元素点击/事件绑定表（修改方法函数时必读 — CRITICAL）\n");
        sb.append("修改交互逻辑时必须改「实际被调用的 const」，禁止只新建未绑定函数。\n");
        sb.append("template 上的 @click/@node-click 与 script 中对应 `const` **必须同轮成对修改**。\n\n");
        if (!lines.isEmpty()) {
            sb.append("已识别绑定：\n");
            for (String line : lines) {
                sb.append(line).append("\n");
            }
            sb.append("\n");
        }
        if (!declaredHandlers.isEmpty()) {
            sb.append("script 中已声明的 handle*：`");
            sb.append(String.join("`、`", limit(declaredHandlers, 30)));
            sb.append("`\n");
        }
        sb.append("- ❌ 禁止：新建 `myHandleXxx` 却不改 template 绑定\n");
        sb.append("- ❌ 禁止：只改 `handleEdit` 文案/注释，而点击实际走 `handleRowAction('edit', row)`\n");
        sb.append("- ✅ 正确：按上表找到入口函数，整段替换该 `const … = (…) => { … }`（或同步改 @click 与新函数）\n");
        return sb.toString();
    }

    static String extractPrimaryHandler(String expr) {
        if (StringUtils.isEmpty(expr)) {
            return "";
        }
        // 优先匹配对象绑定 / 扁平前缀 handleXxx(
        Matcher prefer = Pattern.compile(
                "\\b((?:lc_[a-z]+_\\d+)(?:\\.|_)handle[A-Za-z0-9_]*|handle[A-Za-z0-9_]*)\\s*\\(")
                .matcher(expr);
        if (prefer.find()) {
            return prefer.group(1);
        }
        // 无括号：@click="lc_lclist_1.handleQuery" / lc_lclist_1_handleQuery
        Matcher bare = Pattern.compile(
                "\\b((?:lc_[a-z]+_\\d+)(?:\\.|_)handle[A-Za-z0-9_]*|handle[A-Za-z0-9_]*)\\b")
                .matcher(expr);
        if (bare.find()) {
            return bare.group(1);
        }
        Matcher m = HANDLER_NAME.matcher(expr);
        while (m.find()) {
            String name = m.group(1);
            if ("true".equals(name) || "false".equals(name) || "null".equals(name)
                    || "undefined".equals(name) || "row".equals(name) || "btn".equals(name)
                    || "type".equals(name) || "nodeData".equals(name) || "item".equals(name)) {
                continue;
            }
            if (name.startsWith("lc_") || name.startsWith("handle") || name.startsWith("on")
                    || name.contains("Handle") || name.contains("Click") || name.contains("Query")
                    || name.contains("Reset") || name.contains("Submit") || name.contains("Action")) {
                return name;
            }
        }
        return "";
    }

    static Map<String, String> extractRowActionDispatch(String script, String rowActionFn) {
        Map<String, String> map = new LinkedHashMap<>();
        int idx = script.indexOf("const " + rowActionFn);
        if (idx < 0 && rowActionFn.contains(".")) {
            // 对象绑定：方法在 createLcListRuntime 内，尝试按短名定位
            String shortName = rowActionFn.substring(rowActionFn.lastIndexOf('.') + 1);
            idx = script.indexOf("function " + shortName);
            if (idx < 0) {
                idx = script.indexOf("const " + shortName);
            }
            if (idx < 0) {
                return map;
            }
        } else if (idx < 0) {
            return map;
        }
        int brace = script.indexOf('{', idx);
        if (brace < 0) {
            return map;
        }
        int end = findMatchingBrace(script, brace);
        if (end < 0) {
            end = Math.min(script.length(), brace + 2500);
        }
        String body = script.substring(brace, end);
        Matcher m = ROW_ACTION_DISPATCH.matcher(body);
        while (m.find()) {
            String type = m.group(1) != null ? m.group(1) : m.group(2);
            String target = m.group(3);
            if (StringUtils.isNotEmpty(type) && StringUtils.isNotEmpty(target)
                    && !target.equals(rowActionFn) && !target.equals(
                    rowActionFn.contains(".")
                            ? rowActionFn.substring(rowActionFn.lastIndexOf('.') + 1)
                            : rowActionFn)) {
                map.putIfAbsent(type, target);
            }
        }
        return map;
    }

    private static int findMatchingBrace(String text, int openIdx) {
        int depth = 0;
        for (int i = openIdx; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static String abbrev(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, max - 1) + "…";
    }

    private static List<String> limit(Set<String> set, int max) {
        List<String> list = new ArrayList<>();
        for (String s : set) {
            if (list.size() >= max) {
                break;
            }
            list.add(s);
        }
        return list;
    }
}
