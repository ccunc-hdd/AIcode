package com.huidiandian.ai.service.lowcode.helper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * Vue 源码文本处理工具类
 *
 * @author huidiandian
 */
public final class LowcodeVueTextUtil {

    private LowcodeVueTextUtil() {
    }

    public static int countOccurrences(String text, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    public static String cleanCodeBlock(String code) {
        if (code == null) {
            return "";
        }
        String cleaned = code.replaceAll("(?i)```(vue|html|javascript|js)?", "").replace("```", "").trim();
        return cleaned.replace("\\\"", "\"");
    }

    public static String extractVueBlock(String source, String blockName) {
        if (StringUtils.isEmpty(source)) {
            return "";
        }
        if ("template".equalsIgnoreCase(blockName)) {
            int start = source.toLowerCase().indexOf("<template");
            int end = source.toLowerCase().lastIndexOf("</template>");
            if (start >= 0 && end > start) {
                int startTagClose = source.indexOf('>', start);
                if (startTagClose >= 0 && startTagClose < end) {
                    return source.substring(startTagClose + 1, end).trim();
                }
            }
            return "";
        }
        Pattern pattern = Pattern.compile("<" + blockName + "[^>]*>([\\s\\S]*?)</" + blockName + ">",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    public static String wrapVueBlock(String blockName, String inner) {
        return "<" + blockName + ">\n" + inner + "\n</" + blockName + ">";
    }

    public static String extractFirstElDialog(String templateContent) {
        Pattern pattern = Pattern.compile("(?is)(<el-dialog.*?</el-dialog>)");
        Matcher matcher = pattern.matcher(templateContent);
        return matcher.find() ? matcher.group(1) : "";
    }

    public static String extractPrimaryTableName(String source) {
        Pattern tablePattern = Pattern.compile("data-lc-table=\"([^\"]+)\"");
        Matcher matcher = tablePattern.matcher(source);
        return matcher.find() ? matcher.group(1) : "";
    }

    public static String extractStyleBlock(String sourceCode) {
        if (StringUtils.isEmpty(sourceCode)) {
            return defaultIframeStyle();
        }
        StringBuilder sb = new StringBuilder();
        Pattern pattern = Pattern.compile("<style[^>]*>[\\s\\S]*?</style>", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(sourceCode);
        boolean hasStyle = false;
        while (matcher.find()) {
            hasStyle = true;
            sb.append(matcher.group(0)).append("\n\n");
        }
        if (hasStyle) {
            String allStyles = sb.toString().trim();
            if (!allStyles.contains(".iframe-container")) {
                allStyles += "\n\n" + defaultIframeStyle();
            }
            return allStyles;
        }
        return defaultIframeStyle();
    }

    public static String toCamelCase(String snake) {
        if (StringUtils.isEmpty(snake)) {
            return snake;
        }
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : snake.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else if (upper) {
                sb.append(Character.toUpperCase(c));
                upper = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String capitalize(String s) {
        if (StringUtils.isEmpty(s)) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String toKebabCase(String input) {
        if (StringUtils.isEmpty(input)) {
            return input;
        }
        return input.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase();
    }

    public static String toSnakeCase(String input) {
        if (StringUtils.isEmpty(input)) {
            return input;
        }
        return input.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    /**
     * 从 openBraceIndex 处的 {@code {} 起匹配闭合 {@code }}，忽略字符串/模板/注释中的花括号。
     */
    public static int findMatchingBraceEnd(String text, int openBraceIndex) {
        if (text == null || openBraceIndex < 0 || openBraceIndex >= text.length()) {
            return -1;
        }
        int depth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        for (int i = openBraceIndex; i < text.length(); i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            char prev = i > 0 ? text.charAt(i - 1) : '\0';
            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (!inSingle && !inDouble && !inTemplate) {
                if (c == '/' && next == '/') {
                    inLineComment = true;
                    i++;
                    continue;
                }
                if (c == '/' && next == '*') {
                    inBlockComment = true;
                    i++;
                    continue;
                }
            }
            if (prev == '\\' && (inSingle || inDouble)) {
                continue;
            }
            if (c == '\'' && !inDouble && !inTemplate) {
                inSingle = !inSingle;
                continue;
            }
            if (c == '"' && !inSingle && !inTemplate) {
                inDouble = !inDouble;
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inTemplate = !inTemplate;
                continue;
            }
            if (inSingle || inDouble || inTemplate) {
                continue;
            }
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

    /**
     * 判断 {@code closeBraceIndex} 处的 {@code }} 是否为无对应 try 的孤立 catch 闭合括号。
     */
    public static boolean isOrphanedCatchClose(String script, int closeBraceIndex) {
        if (StringUtils.isEmpty(script) || closeBraceIndex < 0 || closeBraceIndex >= script.length()) {
            return false;
        }
        if (script.charAt(closeBraceIndex) != '}') {
            return false;
        }
        int i = closeBraceIndex + 1;
        while (i < script.length() && Character.isWhitespace(script.charAt(i))) {
            i++;
        }
        if (i + 4 >= script.length() || !script.regionMatches(i, "catch", 0, 5)) {
            return false;
        }
        if (i + 5 < script.length() && Character.isJavaIdentifierPart(script.charAt(i + 5))) {
            return false;
        }
        int openIdx = findMatchingBraceStartSimple(script, closeBraceIndex);
        if (openIdx < 0) {
            return true;
        }
        int j = openIdx - 1;
        while (j >= 0 && Character.isWhitespace(script.charAt(j))) {
            j--;
        }
        return !regionEndsWithKeyword(script, j, "try");
    }

    /**
     * 移除函数剥离后残留的孤立 catch/finally 块（如仅余 {@code } catch (e) { ... } };）。
     */
    public static String repairOrphanedCatchFragments(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script;
        boolean changed;
        do {
            changed = false;
            Matcher matcher = Pattern.compile("\\}\\s*catch\\s*\\(").matcher(result);
            while (matcher.find()) {
                int closeBrace = matcher.start();
                if (!isOrphanedCatchClose(result, closeBrace)) {
                    continue;
                }
                int removeEnd = endOfCatchClause(result, closeBrace);
                if (removeEnd <= closeBrace) {
                    continue;
                }
                result = result.substring(0, closeBrace) + result.substring(removeEnd);
                changed = true;
                break;
            }
        } while (changed);
        return result;
    }

    public static boolean containsOrphanedCatchFragment(String script) {
        if (StringUtils.isEmpty(script)) {
            return false;
        }
        Matcher matcher = Pattern.compile("\\}\\s*catch\\s*\\(").matcher(script);
        while (matcher.find()) {
            if (isOrphanedCatchClose(script, matcher.start())) {
                return true;
            }
        }
        return false;
    }

    public static int endOfCatchClause(String script, int closeBraceBeforeCatch) {
        int pos = closeBraceBeforeCatch;
        if (pos < script.length() && script.charAt(pos) == '}') {
            pos++;
            while (pos < script.length() && Character.isWhitespace(script.charAt(pos))) {
                pos++;
            }
        }
        if (pos + 4 >= script.length() || !script.regionMatches(pos, "catch", 0, 5)) {
            return closeBraceBeforeCatch;
        }
        int bodyOpen = script.indexOf('{', pos);
        if (bodyOpen < 0) {
            return closeBraceBeforeCatch;
        }
        int bodyClose = findMatchingBraceEnd(script, bodyOpen);
        if (bodyClose < 0) {
            return closeBraceBeforeCatch;
        }
        int removeEnd = skipTrailingSemicolon(script, bodyClose + 1);
        return skipOrphanFinally(script, removeEnd);
    }

    private static int findMatchingBraceStartSimple(String text, int closeBraceIndex) {
        int depth = 0;
        for (int i = closeBraceIndex; i >= 0; i--) {
            char c = text.charAt(i);
            if (c == '}') {
                depth++;
            } else if (c == '{') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static boolean regionEndsWithKeyword(String script, int endInclusive, String keyword) {
        if (endInclusive < keyword.length() - 1) {
            return false;
        }
        int start = endInclusive - keyword.length() + 1;
        if (!script.regionMatches(start, keyword, 0, keyword.length())) {
            return false;
        }
        return start <= 0 || !Character.isJavaIdentifierPart(script.charAt(start - 1));
    }

    private static int skipTrailingSemicolon(String script, int pos) {
        while (pos < script.length() && Character.isWhitespace(script.charAt(pos))) {
            pos++;
        }
        if (pos < script.length() && script.charAt(pos) == ';') {
            pos++;
        }
        return pos;
    }

    private static int skipOrphanFinally(String script, int pos) {
        int i = pos;
        while (i < script.length() && Character.isWhitespace(script.charAt(i))) {
            i++;
        }
        if (i + 6 >= script.length() || !script.regionMatches(i, "finally", 0, 7)) {
            return pos;
        }
        if (i + 7 < script.length() && Character.isJavaIdentifierPart(script.charAt(i + 7))) {
            return pos;
        }
        int open = script.indexOf('{', i);
        if (open < 0) {
            return pos;
        }
        int close = findMatchingBraceEnd(script, open);
        if (close < 0) {
            return pos;
        }
        return skipTrailingSemicolon(script, close + 1);
    }

    /**
     * 剥离 AI 误写的 TypeScript 类型断言；&lt;script setup&gt; 按纯 JavaScript 编译，不支持 {@code as string}。
     */
    public static String stripTypeScriptAssertions(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script;
        result = result.replaceAll(
                "\\(\\s*([^)]+?)\\s+as\\s+(?:string|number|boolean|any|unknown|never|object)\\s*\\)",
                "($1)");
        result = result.replaceAll(
                "([\\w.$]+)\\s+as\\s+(?:string|number|boolean|any|unknown|never|object)\\b",
                "$1");
        return result;
    }

    /**
     * 修复系统信息注入块中 {@code __lcFillSystemDisplayFieldsForAdd} 的 try 未闭合，
     * 导致 {@code watch(() => formMode.value} 落入 try 内引发 Vite Unexpected token。
     */
    public static String repairUnclosedLcSystemInfoFill(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("__lcFillSystemDisplayFieldsForAdd")) {
            return script;
        }
        Pattern broken = Pattern.compile(
                "(async function __lcFillSystemDisplayFieldsForAdd\\(\\) \\{[\\s\\S]*?"
                        + "Object\\.keys\\(form \\|\\| \\{\\}\\)\\.forEach\\(\\(key\\) => \\{[\\s\\S]*?"
                        + "__lcTryFillDisplayFromId\\(tree, key, idVal\\);\\s*\\}\\);)"
                        + "(\\s*\\n\\s*watch\\(\\(\\) => formMode\\.value)");
        Matcher matcher = broken.matcher(script);
        if (!matcher.find()) {
            return script;
        }
        if (matcher.group(1).contains("} catch")) {
            return script;
        }
        return matcher.replaceFirst("$1\n  } catch (e) { /* ignore */ }\n}$2");
    }

    /**
     * 检测 script 中是否已声明 ref 变量（const/let/var xxx = ref(...)）
     */
    public static boolean hasRefDeclaration(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return false;
        }
        Pattern pattern = Pattern.compile(
                "(?:^|\\n|\\r)\\s*(?:const|let|var)\\s+" + Pattern.quote(varName) + "\\s*=\\s*ref\\s*\\(",
                Pattern.MULTILINE);
        return pattern.matcher(script).find();
    }

    private static String defaultIframeStyle() {
        return "<style scoped>\n.iframe-container {\n  max-height: 70vh;\n  overflow-y: auto;\n}\n</style>";
    }

    /**
     * 在 {@code </script>} 前注入片段；无 script 闭合标签时追加到末尾。
     */
    public static String injectBeforeScriptClose(String script, String snippet) {
        if (StringUtils.isEmpty(snippet)) {
            return script;
        }
        String block = snippet.startsWith("\n") ? snippet : "\n" + snippet;
        int scriptEnd = script.lastIndexOf("</script>");
        if (scriptEnd > 0) {
            return script.substring(0, scriptEnd) + block + script.substring(scriptEnd);
        }
        return script + block;
    }

    /**
     * 将误追加在 {@code </script>} 之后的 JS 移回 script 块内（历史 inject 追加到末尾的兜底修复）。
     */
    public static String repairOrphanedScriptAfterCloseTag(String fragment) {
        if (StringUtils.isEmpty(fragment)) {
            return fragment;
        }
        int closeIdx = fragment.lastIndexOf("</script>");
        if (closeIdx < 0) {
            return fragment;
        }
        int afterClose = closeIdx + "</script>".length();
        String tail = fragment.substring(afterClose);
        int styleIdx = tail.toLowerCase().indexOf("<style");
        String orphanPart = styleIdx >= 0 ? tail.substring(0, styleIdx) : tail;
        String rest = styleIdx >= 0 ? tail.substring(styleIdx) : "";
        String orphan = orphanPart.trim();
        if (orphan.isEmpty()) {
            return fragment;
        }
        if (!orphan.contains("const ") && !orphan.contains("function ") && !orphan.contains("import ")) {
            return fragment;
        }
        return fragment.substring(0, closeIdx) + "\n" + orphan + "\n</script>" + rest;
    }
}
