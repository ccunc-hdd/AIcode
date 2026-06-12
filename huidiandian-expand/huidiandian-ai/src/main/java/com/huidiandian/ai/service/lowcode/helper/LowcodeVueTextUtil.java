package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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

    private static final String LC_FILL_SYSTEM_FN = "async function __lcFillSystemDisplayFieldsForAdd()";
    private static final String LC_FILL_SYSTEM_WATCH = "watch(() => formMode.value";
    private static final String RECORD_ID_WATCH_SIG = "watch(() => [recordId.value, formMode.value]";
    private static final Pattern RECORD_ID_WATCH_TAIL = Pattern.compile(
            "\\s*,\\s*\\{\\s*immediate:\\s*true\\s*\\}\\s*\\)\\s*;");
    private static final Pattern RECORD_ID_WATCH_SIMPLE_TAIL = Pattern.compile("\\s*\\)\\s*;");

    /**
     * 提取 {@code const form = reactive({...})} 花括号内的对象字面量（线性扫描，避免正则回溯卡顿）。
     */
    public static String extractFormReactiveInnerBody(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("const form = reactive")) {
            return null;
        }
        Matcher decl = Pattern.compile("const\\s+form\\s*=\\s*reactive\\s*\\(", Pattern.MULTILINE).matcher(script);
        if (!decl.find()) {
            return null;
        }
        int cursor = decl.end();
        while (cursor < script.length() && Character.isWhitespace(script.charAt(cursor))) {
            cursor++;
        }
        if (cursor >= script.length() || script.charAt(cursor) != '{') {
            return null;
        }
        int closeBrace = findMatchingBraceEnd(script, cursor);
        if (closeBrace < 0) {
            return null;
        }
        return script.substring(cursor + 1, closeBrace);
    }

    /**
     * @return {@code const form = reactive({...})} 在 script 中的起止下标 [start, end)，未找到时返回 null
     */
    public static int[] findFormReactiveDeclarationSpan(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Matcher decl = Pattern.compile("const\\s+form\\s*=\\s*reactive\\s*\\(", Pattern.MULTILINE).matcher(script);
        if (!decl.find()) {
            return null;
        }
        int start = decl.start();
        int cursor = decl.end();
        while (cursor < script.length() && Character.isWhitespace(script.charAt(cursor))) {
            cursor++;
        }
        if (cursor >= script.length() || script.charAt(cursor) != '{') {
            return null;
        }
        int closeBrace = findMatchingBraceEnd(script, cursor);
        if (closeBrace < 0) {
            return null;
        }
        int end = closeBrace + 1;
        while (end < script.length() && Character.isWhitespace(script.charAt(end))) {
            end++;
        }
        if (end < script.length() && script.charAt(end) == ')') {
            end++;
        }
        return new int[] { start, end };
    }

    /**
     * {@code __lcFillSystemDisplayFieldsForAdd} 的 try 未闭合且 {@code watch(formMode)} 落入函数体内。
     */
    public static boolean hasUnclosedLcSystemInfoFillTry(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("__lcFillSystemDisplayFieldsForAdd")) {
            return false;
        }
        int fnStart = script.indexOf(LC_FILL_SYSTEM_FN);
        if (fnStart < 0) {
            return false;
        }
        int bodyOpen = script.indexOf('{', fnStart + LC_FILL_SYSTEM_FN.length());
        if (bodyOpen < 0) {
            return false;
        }
        int watchIdx = script.indexOf(LC_FILL_SYSTEM_WATCH, bodyOpen);
        if (watchIdx < 0) {
            return false;
        }
        int fnClose = findMatchingBraceEnd(script, bodyOpen);
        if (fnClose < 0 || watchIdx > fnClose) {
            return false;
        }
        String region = script.substring(bodyOpen + 1, watchIdx);
        return region.contains("try {") && !region.contains("} catch");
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
        if (!hasUnclosedLcSystemInfoFillTry(script)) {
            return script;
        }
        int watchIdx = script.indexOf(LC_FILL_SYSTEM_WATCH);
        if (watchIdx < 0) {
            return script;
        }
        return script.substring(0, watchIdx) + "  } catch (e) { /* ignore */ }\n}\n" + script.substring(watchIdx);
    }

    /**
     * 移除 Script 中全部 recordId/formMode watch 语句（含括号错位的残留块）。
     */
    public static String removeAllRecordIdWatchBlocks(String script) {
        if (StringUtils.isEmpty(script) || !script.contains(RECORD_ID_WATCH_SIG)) {
            return script;
        }
        StringBuilder out = new StringBuilder();
        int searchFrom = 0;
        while (true) {
            int idx = script.indexOf(RECORD_ID_WATCH_SIG, searchFrom);
            if (idx < 0) {
                out.append(script.substring(searchFrom));
                break;
            }
            int lineStart = idx;
            while (lineStart > 0 && script.charAt(lineStart - 1) != '\n') {
                lineStart--;
            }
            int end = findRecordIdWatchStatementEnd(script, idx);
            if (end < 0) {
                end = findRecordIdWatchStatementEndFallback(script, idx);
            }
            if (end < 0) {
                out.append(script, searchFrom, idx + 1);
                searchFrom = idx + 1;
                continue;
            }
            out.append(script, searchFrom, lineStart);
            searchFrom = end;
            while (searchFrom < script.length() && script.charAt(searchFrom) == '\n') {
                searchFrom++;
            }
        }
        return out.toString();
    }

    /**
     * @return watch 语句结束位置（不含），未识别时返回 -1
     */
    public static int findRecordIdWatchStatementEnd(String script, int watchIdx) {
        if (watchIdx < 0 || watchIdx >= script.length()) {
            return -1;
        }
        int callbackArrow = script.indexOf("=>", watchIdx);
        if (callbackArrow < 0) {
            return -1;
        }
        int bodyOpen = script.indexOf('{', callbackArrow);
        if (bodyOpen < 0) {
            return -1;
        }
        int bodyClose = findMatchingBraceEnd(script, bodyOpen);
        if (bodyClose < 0) {
            return -1;
        }
        String tail = script.substring(bodyClose + 1);
        Matcher immediateTail = RECORD_ID_WATCH_TAIL.matcher(tail);
        if (immediateTail.lookingAt()) {
            return bodyClose + 1 + immediateTail.end();
        }
        Matcher simpleTail = RECORD_ID_WATCH_SIMPLE_TAIL.matcher(tail);
        if (simpleTail.lookingAt()) {
            return bodyClose + 1 + simpleTail.end();
        }
        return -1;
    }

    private static int findRecordIdWatchStatementEndFallback(String script, int watchIdx) {
        int marker = script.indexOf("}, { immediate: true });", watchIdx);
        if (marker < 0) {
            return -1;
        }
        return marker + "}, { immediate: true });".length();
    }

    /**
     * 统计 Script 中 recordId/formMode 标准 watch 出现次数。
     */
    public static int countRecordIdWatchBlocks(String script) {
        if (StringUtils.isEmpty(script)) {
            return 0;
        }
        int count = 0;
        int idx = 0;
        while ((idx = script.indexOf(RECORD_ID_WATCH_SIG, idx)) >= 0) {
            count++;
            idx += RECORD_ID_WATCH_SIG.length();
        }
        return count;
    }

    /**
     * 检测同一来源模块被 import 多次（如两行 from 'vue'），会导致 Vite Identifier already declared。
     *
     * @return 错误描述；无问题时返回 null
     */
    public static String detectDuplicateModuleImports(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        Matcher matcher = IMPORT_LINE.matcher(script);
        Map<String, Integer> moduleLines = new LinkedHashMap<>();
        while (matcher.find()) {
            String module = extractModuleFromImportLine(matcher.group().trim());
            if (StringUtils.isNotEmpty(module)) {
                moduleLines.merge(module, 1, Integer::sum);
            }
        }
        List<String> duplicates = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : moduleLines.entrySet()) {
            if (entry.getValue() > 1) {
                duplicates.add(entry.getKey() + "(" + entry.getValue() + "行)");
            }
        }
        if (duplicates.isEmpty()) {
            return null;
        }
        return "Script 存在重复 import 来源模块，将导致 Vite Identifier already declared："
                + String.join("、", duplicates)
                + "。请确认已执行 hoistImportStatements / mergeImportLines。";
    }

    /**
     * 检测 recordId watch 重复、括号不匹配或回调体后存在无法解析的残留 token。
     *
     * @return 错误描述；无问题时返回 null
     */
    public static String detectRecordIdWatchStructureIssues(String script) {
        if (StringUtils.isEmpty(script) || !script.contains(RECORD_ID_WATCH_SIG)) {
            return null;
        }
        int count = countRecordIdWatchBlocks(script);
        if (count > 1) {
            return "Script 存在 " + count + " 个 recordId watch，仅允许 1 个（应由平台 normalizeRecordIdWatch 统一生成）";
        }
        int watchIdx = script.indexOf(RECORD_ID_WATCH_SIG);
        int statementEnd = findRecordIdWatchStatementEnd(script, watchIdx);
        if (statementEnd < 0) {
            return "recordId watch 语句结构不完整或括号不匹配，无法解析到 }, { immediate: true });";
        }
        int callbackArrow = script.indexOf("=>", watchIdx);
        int bodyOpen = script.indexOf('{', callbackArrow);
        int bodyClose = findMatchingBraceEnd(script, bodyOpen);
        if (bodyOpen < 0 || bodyClose < 0) {
            return "recordId watch 回调体花括号不匹配";
        }
        String afterBody = script.substring(bodyClose + 1, statementEnd).trim();
        if (!afterBody.startsWith(", { immediate: true })") && !afterBody.startsWith(")")) {
            return "recordId watch 回调体结束后存在多余 token，将导致 Vite Unexpected token";
        }
        String watchBody = script.substring(watchIdx, statementEnd);
        String outsideNewIdError = detectGetDetailOutsideNewIdBlock(watchBody);
        if (StringUtils.isNotEmpty(outsideNewIdError)) {
            return outsideNewIdError;
        }
        if (Pattern.compile("getDetail\\(\\);\\s*\\n\\s*\\}\\s*\\n\\s*else if \\(typeof loadDetail")
                .matcher(watchBody).find()) {
            return "recordId watch 结构错误：getDetail 与 else if(loadDetail) 之间存在多余 }";
        }
        return null;
    }

    private static String detectGetDetailOutsideNewIdBlock(String watchBody) {
        if (StringUtils.isEmpty(watchBody)) {
            return null;
        }
        int newIdIdx = watchBody.indexOf("if (newId && !['add', 'relate']");
        if (newIdIdx < 0) {
            return null;
        }
        int openBrace = watchBody.indexOf('{', newIdIdx);
        if (openBrace < 0) {
            return null;
        }
        int closeBrace = findMatchingBraceEnd(watchBody, openBrace);
        if (closeBrace < 0) {
            return null;
        }
        int loaderIdx = watchBody.indexOf("getDetail()");
        if (loaderIdx < 0) {
            loaderIdx = watchBody.indexOf("loadDetail()");
        }
        if (loaderIdx > closeBrace) {
            return "recordId watch 中 getDetail/loadDetail 位于 if(newId) 块之外，将导致 Vite Unexpected token";
        }
        return null;
    }

    private static String extractModuleFromImportLine(String line) {
        if (StringUtils.isEmpty(line)) {
            return null;
        }
        String trimmed = line.trim();
        Matcher named = NAMED_IMPORT.matcher(trimmed);
        if (named.matches()) {
            return named.group(2);
        }
        Matcher def = DEFAULT_IMPORT.matcher(trimmed);
        if (def.matches()) {
            return def.group(2);
        }
        Matcher ns = NAMESPACE_IMPORT.matcher(trimmed);
        if (ns.matches()) {
            return ns.group(2);
        }
        return null;
    }

    /**
     * 修复 recordId watch 被错误 patch 后产生的多余 {@code }}（兜底，优先使用 {@link LowcodeVueDetailPageInjector#normalizeRecordIdWatch}）。
     */
    public static String repairMalformedRecordIdWatch(String script) {
        if (StringUtils.isEmpty(script) || !script.contains(RECORD_ID_WATCH_SIG)) {
            return script;
        }
        String result = script;
        result = result.replaceAll(
                "(if \\(typeof getDetail === 'function'\\) getDetail\\(\\);)\\s*\\}\\s*(\\r?\\n\\s*else if \\(typeof loadDetail === 'function'\\) loadDetail\\(\\);)",
                "$1\n    $2");
        result = result.replaceAll(
                "(else if \\(typeof loadDetail === 'function'\\) loadDetail\\(\\);)\\s*\\}\\s*\\}\\s*(\\r?\\n\\}, \\{ immediate: true \\}\\);)",
                "$1\n  $2");
        return result;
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

    private static final Pattern IMPORT_LINE = Pattern.compile(
            "^[ \\t]*import\\s+[^;\\n]+;?[ \\t]*(?:\\r?\\n)?", Pattern.MULTILINE);
    private static final Pattern NAMED_IMPORT = Pattern.compile(
            "^import\\s*\\{([^}]*)\\}\\s*from\\s+['\"]([^'\"]+)['\"]\\s*;?\\s*$");
    private static final Pattern DEFAULT_IMPORT = Pattern.compile(
            "^import\\s+([\\w$]+)\\s+from\\s+['\"]([^'\"]+)['\"]\\s*;?\\s*$");
    private static final Pattern NAMESPACE_IMPORT = Pattern.compile(
            "^import\\s*\\*\\s+as\\s+([\\w$]+)\\s+from\\s+['\"]([^'\"]+)['\"]\\s*;?\\s*$");
    private static final Pattern SIDE_EFFECT_IMPORT = Pattern.compile(
            "^import\\s+['\"]([^'\"]+)['\"]\\s*;?\\s*$");

    private static final class MergedModuleImport {
        private String defaultBinding;
        private String namespaceBinding;
        private final LinkedHashMap<String, String> namedByLocal = new LinkedHashMap<>();
    }

    /**
     * 将所有 import 语句提升到 script 块顶部（紧跟 {@code <script setup>} 之后），
     * 并按来源模块合并同名绑定，避免 {@code ref}/{@code useRoute} 重复声明导致 Vite 编译失败。
     * 低代码构建会把 import 转成 const，若 import 落在 CRUD/watch 之后会触发 TDZ（如 request 未初始化）。
     */
    public static String hoistImportStatements(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Matcher matcher = IMPORT_LINE.matcher(script);
        LinkedHashSet<String> imports = new LinkedHashSet<>();
        while (matcher.find()) {
            imports.add(matcher.group().trim());
        }
        if (imports.isEmpty()) {
            return script;
        }
        String bodyWithoutImports = IMPORT_LINE.matcher(script).replaceAll("");
        List<String> mergedImports = mergeImportLines(imports);
        String importBlock = String.join("\n", mergedImports) + "\n";
        Matcher setup = Pattern.compile("(<script\\s+setup[^>]*>\\s*)", Pattern.CASE_INSENSITIVE)
                .matcher(bodyWithoutImports);
        if (setup.find()) {
            return setup.replaceFirst("$1" + Matcher.quoteReplacement(importBlock));
        }
        return importBlock + bodyWithoutImports;
    }

    /**
     * 合并多条 import（同模块的 named/default 去重），保持模块首次出现顺序。
     */
    public static List<String> mergeImportLines(Iterable<String> rawImports) {
        List<String> passthrough = new ArrayList<>();
        Map<String, MergedModuleImport> byModule = new LinkedHashMap<>();
        List<String> moduleOrder = new ArrayList<>();
        if (rawImports == null) {
            return passthrough;
        }
        for (String raw : rawImports) {
            if (StringUtils.isEmpty(raw)) {
                continue;
            }
            String line = raw.trim();
            if (!mergeSingleImportLine(line, byModule, moduleOrder, passthrough)) {
                passthrough.add(ensureImportSemicolon(line));
            }
        }
        List<String> merged = new ArrayList<>(passthrough);
        for (String module : moduleOrder) {
            String formatted = formatMergedModuleImport(module, byModule.get(module));
            if (StringUtils.isNotEmpty(formatted)) {
                merged.add(formatted);
            }
        }
        return merged;
    }

    private static boolean mergeSingleImportLine(String line, Map<String, MergedModuleImport> byModule,
            List<String> moduleOrder, List<String> passthrough) {
        Matcher named = NAMED_IMPORT.matcher(line);
        if (named.matches()) {
            mergeNamedImport(byModule, moduleOrder, named.group(2), named.group(1));
            return true;
        }
        Matcher ns = NAMESPACE_IMPORT.matcher(line);
        if (ns.matches()) {
            MergedModuleImport bucket = moduleBucket(byModule, moduleOrder, ns.group(2));
            if (bucket.namespaceBinding == null) {
                bucket.namespaceBinding = ns.group(1);
            }
            return true;
        }
        Matcher def = DEFAULT_IMPORT.matcher(line);
        if (def.matches()) {
            MergedModuleImport bucket = moduleBucket(byModule, moduleOrder, def.group(2));
            if (bucket.defaultBinding == null) {
                bucket.defaultBinding = def.group(1);
            }
            return true;
        }
        Matcher side = SIDE_EFFECT_IMPORT.matcher(line);
        if (side.matches()) {
            passthrough.add(ensureImportSemicolon(line));
            return true;
        }
        return false;
    }

    private static void mergeNamedImport(Map<String, MergedModuleImport> byModule, List<String> moduleOrder,
            String module, String namedList) {
        MergedModuleImport bucket = moduleBucket(byModule, moduleOrder, module);
        for (String part : namedList.split(",")) {
            String spec = part.trim();
            if (spec.isEmpty()) {
                continue;
            }
            String local = localNameFromNamedSpec(spec);
            bucket.namedByLocal.putIfAbsent(local, spec);
        }
    }

    private static MergedModuleImport moduleBucket(Map<String, MergedModuleImport> byModule, List<String> moduleOrder,
            String module) {
        if (!byModule.containsKey(module)) {
            byModule.put(module, new MergedModuleImport());
            moduleOrder.add(module);
        }
        return byModule.get(module);
    }

    private static String localNameFromNamedSpec(String spec) {
        int asIdx = spec.lastIndexOf(" as ");
        if (asIdx >= 0) {
            return spec.substring(asIdx + 4).trim();
        }
        return spec.trim();
    }

    private static String formatMergedModuleImport(String module, MergedModuleImport bucket) {
        if (bucket == null) {
            return null;
        }
        if (bucket.namespaceBinding != null) {
            return "import * as " + bucket.namespaceBinding + " from '" + module + "';";
        }
        if (bucket.defaultBinding != null && !bucket.namedByLocal.isEmpty()) {
            return "import " + bucket.defaultBinding + ", { "
                    + String.join(", ", bucket.namedByLocal.values()) + " } from '" + module + "';";
        }
        if (bucket.defaultBinding != null) {
            return "import " + bucket.defaultBinding + " from '" + module + "';";
        }
        if (!bucket.namedByLocal.isEmpty()) {
            return "import { " + String.join(", ", bucket.namedByLocal.values()) + " } from '" + module + "';";
        }
        return null;
    }

    private static String ensureImportSemicolon(String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.endsWith(";")) {
            return trimmed;
        }
        return trimmed + ";";
    }

    /**
     * named import 列表中是否已包含指定符号（按本地绑定名判断）。
     */
    public static boolean importLinesIncludeSymbol(Iterable<String> importLines, String module, String symbol) {
        if (importLines == null || StringUtils.isEmpty(module) || StringUtils.isEmpty(symbol)) {
            return false;
        }
        for (String raw : importLines) {
            if (StringUtils.isEmpty(raw)
                    || (!raw.contains("from '" + module + "'") && !raw.contains("from \"" + module + "\""))) {
                continue;
            }
            Matcher named = NAMED_IMPORT.matcher(raw.trim());
            if (!named.matches()) {
                continue;
            }
            for (String part : named.group(1).split(",")) {
                if (symbol.equals(localNameFromNamedSpec(part.trim()))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 在 script 顶部追加一条 import（若已存在则仅做提升排序）。
     */
    public static String prependImportLine(String script, String importLine) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(importLine)) {
            return script;
        }
        String line = importLine.trim();
        if (!line.endsWith(";")) {
            line = line + ";";
        }
        if (!script.contains(line)) {
            Matcher setup = Pattern.compile("(<script\\s+setup[^>]*>)", Pattern.CASE_INSENSITIVE).matcher(script);
            if (setup.find()) {
                script = setup.replaceFirst("$1\n" + Matcher.quoteReplacement(line + "\n"));
            } else {
                script = line + "\n" + script;
            }
        }
        return hoistImportStatements(script);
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
