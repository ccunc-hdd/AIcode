package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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

    /**
     * 页面级查询模型名（与 {@code LowcodeVueCodeValidator} 对齐；AI 常把 queryParams 改名为 searchParams 等）。
     */
    private static final String[] PAGE_QUERY_MODEL_NAMES = {
            "queryParams", "searchParams", "searchForm", "filterForm", "queryForm", "searchParamsRef"
    };

    public static int countOccurrences(String text, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    /**
     * 解包/优化后可能残留 './DynamicRenderer.vue' 等同目录相对路径；
     * 宿主页面在 build workspace 中无对应文件，改写为平台别名。
     */
    private static final Pattern RELATIVE_VUE_COMPONENT_IMPORT = Pattern.compile(
            "from\\s+(['\"])\\.\\.?/([^'\"]+\\.vue)\\1");

    public static String rewriteRelativeVueComponentImports(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return vueSource;
        }
        Matcher m = RELATIVE_VUE_COMPONENT_IMPORT.matcher(vueSource);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String quote = m.group(1);
            String filePath = m.group(2).replace('\\', '/');
            int slash = filePath.lastIndexOf('/');
            String base = slash >= 0 ? filePath.substring(slash + 1) : filePath;
            m.appendReplacement(sb,
                    Matcher.quoteReplacement("from " + quote + "@/components/lowCode/" + base + quote));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String cleanCodeBlock(String code) {
        if (code == null) {
            return "";
        }
        String cleaned = code.replaceAll("(?i)```(vue|html|javascript|js)?", "").replace("```", "").trim();
        return cleaned.replace("\\\"", "\"");
    }

    /**
     * 判断模型输出是否像完整 Vue SFC（用于页面优化整页降级）。
     * <p>
     * 清理代码围栏后须以 {@code <template} 起始（允许 BOM/前导空白），
     * 且具备完整 {@code </template>}；并满足以下之一：
     * 完整 {@code <script>...</script>}、完整 {@code <style>...</style>}、或纯 template（无残缺 script/style 开标签）。
     * 解释文本中偶然出现 {@code <template}/{@code <script} 字样不会误判为真。
     */
    public static boolean looksLikeVueSfc(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return false;
        }
        String cleaned = cleanCodeBlock(raw);
        if (!cleaned.isEmpty() && cleaned.charAt(0) == '\uFEFF') {
            cleaned = cleaned.substring(1);
        }
        cleaned = stripLeadingWhitespace(cleaned);
        if (cleaned.isEmpty()) {
            return false;
        }
        String lower = cleaned.toLowerCase();
        if (!lower.startsWith("<template")) {
            return false;
        }
        char afterTemplateKeyword = lower.length() > "<template".length()
                ? lower.charAt("<template".length())
                : ' ';
        if (afterTemplateKeyword != '>' && afterTemplateKeyword != ' '
                && afterTemplateKeyword != '\t' && afterTemplateKeyword != '\n'
                && afterTemplateKeyword != '\r' && afterTemplateKeyword != '/') {
            return false;
        }
        int openTagEnd = lower.indexOf('>');
        if (openTagEnd < 0) {
            return false;
        }
        int templateClose = lower.indexOf("</template>", openTagEnd);
        if (templateClose < 0) {
            return false;
        }
        if (hasCompleteVueBlock(lower, "script") || hasCompleteVueBlock(lower, "style")) {
            return true;
        }
        // 纯 template：允许；但若出现未闭合的 script/style 开标签则视为不合法
        return !hasIncompleteVueBlock(lower, "script") && !hasIncompleteVueBlock(lower, "style");
    }

    private static String stripLeadingWhitespace(String text) {
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u00A0') {
                i++;
            } else {
                break;
            }
        }
        return i == 0 ? text : text.substring(i);
    }

    private static boolean hasCompleteVueBlock(String lowerSource, String blockName) {
        int open = indexOfVueBlockOpen(lowerSource, blockName);
        if (open < 0) {
            return false;
        }
        int openEnd = lowerSource.indexOf('>', open);
        if (openEnd < 0) {
            return false;
        }
        return lowerSource.indexOf("</" + blockName + ">", openEnd) >= 0;
    }

    private static boolean hasIncompleteVueBlock(String lowerSource, String blockName) {
        int open = indexOfVueBlockOpen(lowerSource, blockName);
        if (open < 0) {
            return false;
        }
        int openEnd = lowerSource.indexOf('>', open);
        if (openEnd < 0) {
            return true;
        }
        return lowerSource.indexOf("</" + blockName + ">", openEnd) < 0;
    }

    private static int indexOfVueBlockOpen(String lowerSource, String blockName) {
        String needle = "<" + blockName;
        int from = 0;
        while (from < lowerSource.length()) {
            int idx = lowerSource.indexOf(needle, from);
            if (idx < 0) {
                return -1;
            }
            int next = idx + needle.length();
            char c = next < lowerSource.length() ? lowerSource.charAt(next) : '>';
            if (c == '>' || c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '/') {
                return idx;
            }
            from = next;
        }
        return -1;
    }

    public static String extractVueBlock(String source, String blockName) {
        if (StringUtils.isEmpty(source)) {
            return "";
        }
        if ("template".equalsIgnoreCase(blockName)) {
            return extractRootTemplateInner(source);
        }
        Pattern pattern = Pattern.compile("<" + blockName + "[^>]*>([\\s\\S]*?)</" + blockName + ">",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    /**
     * 检测 script 中单/双引号字符串跨行（远程 build 常见 Unterminated string constant）。
     */
    public static String detectUnterminatedStringLiterals(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        int line = 1;
        int stringStartLine = 1;
        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            if (c == '\n') {
                if (inSingle || inDouble) {
                    return "Script 存在未闭合的字符串字面量（约第 " + stringStartLine + " 行起）："
                            + "禁止用 ' 或 \" 跨行写多行文案；请改用反引号 ` 模板字符串，或在同一行内用 \\n 换行";
                }
                line++;
                continue;
            }
            if (inSingle) {
                if (c == '\\' && i + 1 < script.length()) {
                    i++;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\' && i + 1 < script.length()) {
                    i++;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\' && i + 1 < script.length()) {
                    i++;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
            if (c == '\'') {
                inSingle = true;
                stringStartLine = line;
            } else if (c == '"') {
                inDouble = true;
                stringStartLine = line;
            } else if (c == '`') {
                inTemplate = true;
                stringStartLine = line;
            }
        }
        if (inSingle || inDouble) {
            return "Script 末尾存在未闭合的字符串字面量（约第 " + stringStartLine + " 行起）："
                    + "禁止用 ' 或 \" 跨行写多行文案；请改用反引号 ` 模板字符串，或在同一行内用 \\n 换行";
        }
        return null;
    }

    /**
     * 将 script 中单/双引号跨行字符串合并为单行（换行转为 {@code \\n}），避免 Vite {@code Unterminated string constant}。
     * 模板字符串 {@code `} 保持不变。
     */
    public static String repairMultilineStringLiterals(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        StringBuilder out = new StringBuilder(script.length() + 16);
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            if (inSingle || inDouble) {
                if (c == '\r') {
                    out.append("\\n");
                    if (i + 1 < script.length() && script.charAt(i + 1) == '\n') {
                        i++;
                    }
                    continue;
                }
                if (c == '\n') {
                    out.append("\\n");
                    continue;
                }
                if (c == '\\' && i + 1 < script.length()) {
                    out.append(c);
                    out.append(script.charAt(++i));
                    continue;
                }
                if (inSingle && c == '\'') {
                    inSingle = false;
                } else if (inDouble && c == '"') {
                    inDouble = false;
                }
                out.append(c);
                continue;
            }
            if (inTemplate) {
                if (c == '\\' && i + 1 < script.length()) {
                    out.append(c);
                    out.append(script.charAt(++i));
                    continue;
                }
                if (c == '`') {
                    inTemplate = false;
                }
                out.append(c);
                continue;
            }
            if (c == '\'') {
                inSingle = true;
            } else if (c == '"') {
                inDouble = true;
            } else if (c == '`') {
                inTemplate = true;
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * 修复 SFC script 中单/双引号跨行字符串，并回写 script 块。
     */
    public static String repairVueSourceMultilineStringLiterals(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return vueSource;
        }
        String script = extractVueBlock(vueSource, "script");
        if (StringUtils.isEmpty(script)) {
            return vueSource;
        }
        String repaired = repairBrokenNewlineRegexLiterals(repairMultilineStringLiterals(script));
        if (repaired.equals(script)) {
            return vueSource;
        }
        return replaceVueBlockInner(vueSource, "script", repaired);
    }

    /**
     * 修复被二次转义打穿的换行正则字面量（{@code /\r?\n/} → 真实 CR/LF 跨行）。
     * 改写为 {@code /\u000d?\u000a/}，语义等价且不易再被 {@code \r}/{@code \n} 打穿。
     */
    public static String repairBrokenNewlineRegexLiterals(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String out = script.replaceAll("/\\r\\?\\n/", "/\\\\u000d?\\\\u000a/");
        out = out.replaceAll("/\\r\\n/", "/\\\\u000d\\\\u000a/");
        out = out.replaceAll("/\\n/", "/\\\\u000a/");
        // 单独 CR（如 replace(/\r/g,'')）须在组合形态之后处理，否则会把 /\r\n/ 拆坏
        out = out.replaceAll("/\\r/", "/\\\\u000d/");
        return out;
    }

    private static final Pattern TEMPLATE_TAG_PATTERN = Pattern.compile(
            "</?template\\b[^>]*>", Pattern.CASE_INSENSITIVE);

    /**
     * 提取 SFC 根 {@code <template>} 内文。按开闭标签深度匹配，避免：
     * <ul>
     *   <li>插槽 {@code <template #xxx>} 的 {@code </template>} 被当成根闭合；</li>
     *   <li>{@code lastIndexOf} 吃进 AI 尾部重复的 {@code </template>}，把合法根闭合吞进内文，
     *       重建后触发 Vite {@code Invalid end tag}。</li>
     * </ul>
     */
    static String extractRootTemplateInner(String source) {
        if (StringUtils.isEmpty(source)) {
            return "";
        }
        String lower = source.toLowerCase(Locale.ROOT);
        int start = lower.indexOf("<template");
        if (start < 0) {
            return "";
        }
        int startTagClose = source.indexOf('>', start);
        if (startTagClose < 0) {
            return "";
        }
        int scriptIdx = lower.indexOf("<script");
        int scanEnd = scriptIdx >= 0 ? scriptIdx : source.length();
        if (scanEnd <= start) {
            return "";
        }
        Matcher matcher = TEMPLATE_TAG_PATTERN.matcher(source);
        matcher.region(start, scanEnd);
        int depth = 0;
        int innerStart = startTagClose + 1;
        while (matcher.find()) {
            String tag = matcher.group();
            boolean closing = tag.length() >= 2 && tag.charAt(1) == '/';
            boolean selfClosing = tag.length() >= 2 && tag.charAt(tag.length() - 2) == '/';
            if (closing) {
                depth--;
                if (depth == 0) {
                    return source.substring(innerStart, matcher.start()).trim();
                }
            } else if (selfClosing) {
                if (depth == 0) {
                    return "";
                }
            } else {
                depth++;
            }
        }
        return "";
    }

    private static final Pattern STYLE_BLOCK_PATTERN = Pattern.compile("<style[^>]*>[\\s\\S]*?</style>",
            Pattern.CASE_INSENSITIVE);

    /**
     * 提取页面中全部 &lt;style&gt; 区块原文（用于 W4 优化后合并）。
     */
    public static String extractStyleBlocksRaw(String source) {
        if (StringUtils.isEmpty(source)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        Matcher matcher = STYLE_BLOCK_PATTERN.matcher(source);
        while (matcher.find()) {
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append(matcher.group(0).trim());
        }
        return sb.toString();
    }

    /**
     * 从 SFC 中移除 &lt;style&gt; 区块（W4 提示词瘦身：样式由解包引擎生成，一般无需 AI 重写）。
     */
    public static String stripStyleBlocks(String source) {
        if (StringUtils.isEmpty(source)) {
            return source;
        }
        return STYLE_BLOCK_PATTERN.matcher(source).replaceAll("").trim();
    }

    /**
     * 若优化结果未含 style，则追加解包前的 style 区块。
     */
    public static String mergeStyleBlocksIfMissing(String optimized, String originalStyleBlocks) {
        if (StringUtils.isEmpty(optimized) || StringUtils.isEmpty(originalStyleBlocks)) {
            return optimized;
        }
        if (STYLE_BLOCK_PATTERN.matcher(optimized).find()) {
            return optimized;
        }
        return optimized.trim() + "\n\n" + originalStyleBlocks.trim() + "\n";
    }

    public static String wrapVueBlock(String blockName, String inner) {
        return "<" + blockName + ">\n" + inner + "\n</" + blockName + ">";
    }

    /**
     * 替换 SFC 中首个 {@code <blockName>} 区块的内部文本，保留开闭标签。
     */
    public static String replaceVueBlockInner(String source, String blockName, String newInner) {
        if (StringUtils.isEmpty(source)) {
            return source;
        }
        Pattern pattern = Pattern.compile(
                "(<" + blockName + "[^>]*>)([\\s\\S]*?)(</" + blockName + ">)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(source);
        if (!matcher.find()) {
            return source;
        }
        String inner = newInner != null ? newInner : "";
        if (StringUtils.isNotEmpty(inner) && !inner.startsWith("\n")) {
            inner = "\n" + inner;
        }
        if (StringUtils.isNotEmpty(inner) && !inner.endsWith("\n")) {
            inner = inner + "\n";
        }
        return matcher.replaceFirst(Matcher.quoteReplacement(matcher.group(1) + inner + matcher.group(3)));
    }

    /**
     * 页面优化后脚本规范化：import/route 提升、解包 prop 提升、TDZ 修复等（仅处理 script 内文）。
     */
    public static String normalizeOptimizeScript(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String normalized = repairMultilineStringLiterals(script);
        normalized = hoistImportStatements(normalized);
        normalized = hoistRouteAndRouterSetup(normalized);
        normalized = hoistPropsAndEmits(normalized);
        normalized = hoistUnpackedPropsBeforeBody(normalized);
        normalized = repairScriptTdzOrder(normalized);
        normalized = repairOrphanFormReactiveOpenings(normalized);
        normalized = repairDuplicateObjectPropertyLines(normalized);
        normalized = repairStatementIntrudingObjectLiterals(normalized);
        // SEARCH/REPLACE 截断函数体后留下多余 }, 再接顶层 const
        normalized = repairTruncatedClosingsBeforeTopLevelDecl(normalized);
        // 饼图 tooltip 未闭合就写 series → Vite Unexpected token, expected ","
        normalized = repairUnclosedTooltipBeforeSeries(normalized);
        normalized = deduplicateConstDeclarations(normalized);
        // 解包列表 getList 内请求参数局部变量被误删时补回
        normalized = repairMissingGetListSearchParams(normalized);
        // 解包列表 getList/export：空串 queryParams 不得覆盖 defaultQueryParams
        normalized = repairGetListEmptyQueryOverride(normalized);
        // 解包列表左树点击 handler 被 AI 改样式时误删 queryParams 传参时补回
        normalized = repairUnpackedTreeClickHandlers(normalized);
        // 解包后 lcListRef 绑定 div，经 ref 访问 lc_lclist_N_* 无效，改回同作用域直接调用
        normalized = repairUnpackedLcListRefAccess(normalized);
        return normalized;
    }

    /**
     * 删除重复的 const 声明（保留最后一次完整块）。
     * 覆盖 ref/reactive/computed/shallowRef/对象/数组字面量等多行声明。
     */
    public static String deduplicateConstDeclarations(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Pattern declPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*"
                        + "(?:(?:shallowRef|shallowReactive|ref|reactive|computed)\\s*\\(|\\{|\\[)");
        Matcher matcher = declPattern.matcher(script);
        List<int[]> ranges = new ArrayList<>();
        List<String> names = new ArrayList<>();
        while (matcher.find()) {
            String name = matcher.group(1);
            int blockStart = indexOfLineStart(script, matcher.start());
            // 仅去重脚本顶层声明；getList/handleExport 内同名局部变量必须保留
            if (braceDepthAt(script, blockStart) != 0) {
                continue;
            }
            int end = resolveConstDeclEnd(script, matcher.start());
            if (end < 0) {
                continue;
            }
            ranges.add(new int[] { blockStart, end });
            names.add(name);
        }
        if (ranges.size() <= 1) {
            return script;
        }
        Map<String, Integer> lastIndexByName = new LinkedHashMap<>();
        for (int i = 0; i < names.size(); i++) {
            lastIndexByName.put(names.get(i), i);
        }
        if (lastIndexByName.size() == names.size()) {
            return script;
        }
        Set<Integer> removeIndexes = new LinkedHashSet<>();
        for (int i = 0; i < names.size(); i++) {
            if (lastIndexByName.get(names.get(i)) != i) {
                removeIndexes.add(i);
            }
        }
        if (removeIndexes.isEmpty()) {
            return script;
        }
        StringBuilder body = new StringBuilder(script);
        List<Integer> ordered = new ArrayList<>(removeIndexes);
        ordered.sort((a, b) -> Integer.compare(b, a));
        for (int idx : ordered) {
            int[] r = ranges.get(idx);
            body.delete(r[0], r[1]);
        }
        return body.toString();
    }

    private static int resolveConstDeclEnd(String script, int matchStart) {
        int eq = script.indexOf('=', matchStart);
        if (eq < 0) {
            return -1;
        }
        int i = eq + 1;
        while (i < script.length() && Character.isWhitespace(script.charAt(i))) {
            i++;
        }
        if (i >= script.length()) {
            return -1;
        }
        // shallowRef(...) / reactive(...) / ref(...) / computed(...)
        if (script.startsWith("shallowRef", i) || script.startsWith("shallowReactive", i)
                || script.startsWith("reactive", i) || script.startsWith("computed", i)
                || script.startsWith("ref", i)) {
            int paren = script.indexOf('(', i);
            if (paren < 0) {
                return -1;
            }
            int close = findMatchingParenEnd(script, paren);
            if (close < 0) {
                return -1;
            }
            return endOfConstStatement(script, close + 1);
        }
        if (script.charAt(i) == '{') {
            int close = findMatchingBraceEnd(script, i);
            if (close < 0) {
                return -1;
            }
            return endOfConstStatement(script, close + 1);
        }
        if (script.charAt(i) == '[') {
            int close = findMatchingBracketEnd(script, i);
            if (close < 0) {
                return -1;
            }
            return endOfConstStatement(script, close + 1);
        }
        return -1;
    }

    /**
     * 循环提升晚于首次引用的 const 声明，修复 queryFilters / lc_*_prop_* 等 TDZ。
     */
    public static String repairScriptTdzOrder(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String current = script;
        for (int round = 0; round < 6; round++) {
            current = hoistUnpackedPropsBeforeBody(current);
            String hoisted = hoistLateConstDeclarationsBeforeFirstUse(current);
            if (detectConstUseBeforeDeclaration(hoisted) == null) {
                return hoisted;
            }
            if (hoisted.equals(current)) {
                break;
            }
            current = hoisted;
        }
        return current;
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
     * 从 openParenIndex 处的 {@code (} 起匹配闭合 {@code )}，忽略字符串/模板/注释中的圆括号。
     */
    public static int findMatchingParenEnd(String text, int openParenIndex) {
        if (text == null || openParenIndex < 0 || openParenIndex >= text.length()) {
            return -1;
        }
        int depth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        for (int i = openParenIndex; i < text.length(); i++) {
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
            if (c == '(') {
                depth++;
            } else if (c == ')') {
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
     * @return {@code const form = reactive({...})} 在 script 中的起止下标 [start,
     *         end)，未找到时返回 null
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
     * {@code __lcFillSystemDisplayFieldsForAdd} 的 try 未闭合且 {@code watch(formMode)}
     * 落入函数体内。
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
        if (text == null || closeBraceIndex < 0 || closeBraceIndex >= text.length()) {
            return -1;
        }
        if (text.charAt(closeBraceIndex) != '}') {
            return -1;
        }
        int[] stack = new int[closeBraceIndex + 1];
        int top = 0;

        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = 0; i <= closeBraceIndex; i++) {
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
                stack[top++] = i;
            } else if (c == '}') {
                if (top > 0) {
                    int openIdx = stack[--top];
                    if (i == closeBraceIndex) {
                        return openIdx;
                    }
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
     * 剥离 AI 误写的 TypeScript 类型断言；&lt;script setup&gt; 按纯 JavaScript 编译，不支持
     * {@code as string}。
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
     * 修复 recordId watch 被错误 patch 后产生的多余 {@code }}（兜底，优先使用
     * LowcodeVueDetailPageInjector.normalizeRecordIdWatch）。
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

    private static final Pattern SIMPLE_VMODEL_DOUBLE = Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)\"");
    private static final Pattern SIMPLE_VMODEL_SINGLE = Pattern.compile("v-model='([a-zA-Z_][a-zA-Z0-9_]*)'");

    /** 列表/表单页 reactive 模型名，simple v-model 不应为其注入 ref 兜底 */
    private static final Set<String> SIMPLE_VMODEL_REACTIVE_MODELS = Set.of(
            "form", "formData", "queryParams", "advancedParams", "batchForm");

    /**
     * 收集模板中 simple v-model（非 v-model:page 等修饰符）绑定的标识符。
     */
    public static Set<String> collectSimpleVmodelBindingNames(String template) {
        Set<String> names = new LinkedHashSet<>();
        if (StringUtils.isEmpty(template)) {
            return names;
        }
        collectSimpleVmodelMatches(template, SIMPLE_VMODEL_DOUBLE, names);
        collectSimpleVmodelMatches(template, SIMPLE_VMODEL_SINGLE, names);
        return names;
    }

    private static void collectSimpleVmodelMatches(String template, Pattern pattern, Set<String> names) {
        Matcher matcher = pattern.matcher(template);
        while (matcher.find()) {
            String name = matcher.group(1);
            if (StringUtils.isNotEmpty(name) && !SIMPLE_VMODEL_REACTIVE_MODELS.contains(name)) {
                names.add(name);
            }
        }
    }

    /**
     * 模板中是否存在 {@code <el-tabs v-model="vmodelVar">}。
     */
    public static boolean isElTabsSimpleVmodel(String template, String vmodelVar) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(vmodelVar)) {
            return false;
        }
        String quoted = Pattern.quote(vmodelVar);
        return Pattern.compile("<el-tabs\\b[^>]*\\bv-model=\"\\s*" + quoted + "\\s*\"",
                Pattern.CASE_INSENSITIVE).matcher(template).find()
                || Pattern.compile("<el-tabs\\b[^>]*\\bv-model='\\s*" + quoted + "\\s*'",
                        Pattern.CASE_INSENSITIVE).matcher(template).find();
    }

    /**
     * 取与 {@code v-model} 变量绑定的 {@code el-tabs} 内第一个 {@code el-tab-pane} 的 name。
     */
    public static String extractFirstTabPaneNameForElTabsVmodel(String template, String vmodelVar) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(vmodelVar)) {
            return null;
        }
        String quoted = Pattern.quote(vmodelVar);
        Pattern tabsPattern = Pattern.compile(
                "<el-tabs\\b[^>]*\\bv-model=\"\\s*" + quoted + "\\s*\"[^>]*>([\\s\\S]*?)</el-tabs>",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = tabsPattern.matcher(template);
        if (!matcher.find()) {
            tabsPattern = Pattern.compile(
                    "<el-tabs\\b[^>]*\\bv-model='\\s*" + quoted + "\\s*'[^>]*>([\\s\\S]*?)</el-tabs>",
                    Pattern.CASE_INSENSITIVE);
            matcher = tabsPattern.matcher(template);
            if (!matcher.find()) {
                return null;
            }
        }
        Matcher paneMatcher = Pattern.compile("<el-tab-pane[^>]+\\bname=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                .matcher(matcher.group(1));
        if (paneMatcher.find()) {
            return paneMatcher.group(1);
        }
        paneMatcher = Pattern.compile("<el-tab-pane[^>]+\\bname='([^']+)'", Pattern.CASE_INSENSITIVE)
                .matcher(matcher.group(1));
        if (paneMatcher.find()) {
            return paneMatcher.group(1);
        }
        return null;
    }

    /**
     * Script 中将变量声明为箭头函数（非 ref/reactive），会导致 v-model 编译失败。
     */
    public static boolean isConstArrowFunctionDeclaration(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return false;
        }
        if (hasRefDeclaration(script, varName)) {
            return false;
        }
        Pattern reactivePattern = Pattern.compile(
                "(?:^|[\\n\\r])\\s*(?:const|let|var)\\s+" + Pattern.quote(varName)
                        + "\\s*=\\s*reactive\\s*\\(",
                Pattern.MULTILINE);
        if (reactivePattern.matcher(script).find()) {
            return false;
        }
        Pattern computedPattern = Pattern.compile(
                "(?:^|[\\n\\r])\\s*const\\s+" + Pattern.quote(varName) + "\\s*=\\s*computed\\s*\\(",
                Pattern.MULTILINE);
        if (computedPattern.matcher(script).find()) {
            return false;
        }
        Pattern arrowPattern = Pattern.compile(
                "(?:^|[\\n\\r])\\s*(?:const|let|var)\\s+" + Pattern.quote(varName)
                        + "\\s*=\\s*(?:async\\s*)?\\([^)]*\\)\\s*=>",
                Pattern.MULTILINE);
        return arrowPattern.matcher(script).find();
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

    private static final Pattern ROUTE_DECL_LINE = Pattern.compile(
            "(?m)^[ \\t]*const\\s+route\\s*=\\s*useRoute\\(\\s*\\)\\s*;?[ \\t]*(?:\\r?\\n)?");
    private static final Pattern ROUTER_DECL_LINE = Pattern.compile(
            "(?m)^[ \\t]*const\\s+router\\s*=\\s*useRouter\\(\\s*\\)\\s*;?[ \\t]*(?:\\r?\\n)?");
    private static final Pattern ROUTE_MEMBER_USE = Pattern.compile("\\broute\\.");
    private static final Pattern ROUTER_MEMBER_USE = Pattern.compile("\\brouter\\.");
    private static final Pattern USE_ROUTE_CALL = Pattern.compile("\\buseRoute\\s*\\(");
    private static final Pattern USE_ROUTER_CALL = Pattern.compile("\\buseRouter\\s*\\(");
    private static final Pattern VUE_ROUTER_NAMED_IMPORT = Pattern.compile(
            "import\\s*\\{([^}]*)\\}\\s*from\\s*['\"]vue-router['\"]");

    /**
     * 将 {@code const route/router = useRoute/useRouter()} 提升到所有 import 之后、
     * 任何 {@code route.}/{@code router.} 引用之前，避免 TDZ（AI 自定义块常把 route 放在 CRUD 块末尾）。
     */
    public static String hoistRouteAndRouterSetup(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        boolean hasRouteDecl = ROUTE_DECL_LINE.matcher(script).find();
        boolean hasRouterDecl = ROUTER_DECL_LINE.matcher(script).find();
        boolean usesRoute = scriptNeedsUseRoute(script);
        boolean usesRouter = scriptNeedsUseRouter(script);
        if (!hasRouteDecl && !hasRouterDecl && !usesRoute && !usesRouter) {
            return script;
        }

        script = ensureVueRouterImports(script);
        script = hoistImportStatements(script);
        String body = script;
        if (hasRouteDecl) {
            body = ROUTE_DECL_LINE.matcher(body).replaceAll("");
        }
        if (hasRouterDecl) {
            body = ROUTER_DECL_LINE.matcher(body).replaceAll("");
        }

        StringBuilder decls = new StringBuilder();
        if (usesRoute || hasRouteDecl) {
            decls.append("const route = useRoute();\n");
        }
        if (usesRouter || hasRouterDecl) {
            decls.append("const router = useRouter();\n");
        }
        if (decls.length() == 0) {
            return script;
        }

        Matcher importMatcher = IMPORT_LINE.matcher(body);
        int lastImportEnd = 0;
        while (importMatcher.find()) {
            lastImportEnd = importMatcher.end();
        }
        if (lastImportEnd > 0) {
            return body.substring(0, lastImportEnd) + decls + body.substring(lastImportEnd);
        }
        return decls + body;
    }

    private static String removeRanges(String text, int s1, int e1, int s2, int e2) {
        List<int[]> ranges = new ArrayList<>(2);
        addValidRange(ranges, text, s1, e1);
        addValidRange(ranges, text, s2, e2);
        if (ranges.isEmpty()) {
            return text;
        }
        // 合并重叠/相邻区间，再从后往前删除，避免旧下标越界
        ranges.sort(Comparator.comparingInt(a -> a[0]));
        List<int[]> merged = new ArrayList<>();
        int[] cur = ranges.get(0);
        for (int i = 1; i < ranges.size(); i++) {
            int[] next = ranges.get(i);
            if (next[0] <= cur[1]) {
                cur[1] = Math.max(cur[1], next[1]);
            } else {
                merged.add(cur);
                cur = next;
            }
        }
        merged.add(cur);
        StringBuilder sb = new StringBuilder(text);
        for (int i = merged.size() - 1; i >= 0; i--) {
            int[] r = merged.get(i);
            if (r[0] >= 0 && r[1] <= sb.length() && r[0] <= r[1]) {
                sb.delete(r[0], r[1]);
            }
        }
        return sb.toString();
    }

    private static void addValidRange(List<int[]> ranges, String text, int start, int end) {
        if (text == null || start < 0 || end < 0 || start > end || end > text.length()) {
            return;
        }
        ranges.add(new int[]{start, end});
    }

    /**
     * 解包后的 lc-list / lc-form prop 声明（如 {@code const lc_lclist_1_prop_showSearch = computed(...)}）
     * 可能被页面优化 AI 补丁打散到 body 代码之后，导致 TDZ 异常。
     * 此方法将所有 {@code lc_lc(list|form)_N_prop_*} 声明收集并提升到 import/route 之后、body 之前。
     */
    public static String hoistUnpackedPropsBeforeBody(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        // 匹配 const lc_lclist_N_prop_xxx = ref/reactive/computed(... 或 const lc_lcform_N_prop_xxx = ...
        Pattern pattern = Pattern.compile(
                "\\bconst\\s+(lc_lc(?:list|form)_\\d+_prop_\\w+)\\s*=\\s*(?:shallowRef|shallowReactive|ref|reactive|computed)\\s*\\(");
        Matcher matcher = pattern.matcher(script);

        // 收集所有 prop 声明的位置和文本
        List<int[]> ranges = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        while (matcher.find()) {
            int blockStart = indexOfLineStart(script, matcher.start());
            int openParen = script.indexOf('(', matcher.start());
            if (openParen < 0) {
                continue;
            }
            int closeParen = findMatchingParenEnd(script, openParen);
            if (closeParen < 0) {
                continue;
            }
            int end = closeParen + 1;
            if (end < script.length() && script.charAt(end) == ';') {
                end++;
            }
            // 跳过尾部空白/换行
            while (end < script.length() && (script.charAt(end) == ' ' || script.charAt(end) == '\t')) {
                end++;
            }
            if (end < script.length() && (script.charAt(end) == '\n' || script.charAt(end) == '\r')) {
                end++;
            }
            String text = script.substring(blockStart, end);
            ranges.add(new int[]{blockStart, end});
            texts.add(text);
        }

        if (ranges.isEmpty()) {
            return script;
        }

        // 从后往前删除（避免索引偏移）
        StringBuilder body = new StringBuilder(script);
        for (int i = ranges.size() - 1; i >= 0; i--) {
            int[] r = ranges.get(i);
            body.delete(r[0], r[1]);
        }

        // 所有 prop 声明拼在一起，插入到 import/route 之后
        StringBuilder hoisted = new StringBuilder();
        for (String text : texts) {
            hoisted.append(text);
            if (!text.endsWith("\n")) {
                hoisted.append('\n');
            }
        }
        int insertAt = indexAfterImportAndRouteSetup(body.toString());
        return body.substring(0, insertAt) + hoisted + body.substring(insertAt);
    }

    /**
     * 将 defineProps 与 defineEmits 声明段提升到最后的 import 语句之后，任何 route 或 ref/computed 之前。
     */
    public static String hoistPropsAndEmits(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }

        String propsBlock = "";
        String emitsBlock = "";

        // 匹配 props
        Pattern propsPattern = Pattern.compile("const\\s+props\\s*=\\s*defineProps\\s*\\(");
        Matcher propsMatcher = propsPattern.matcher(script);
        int propsStart = -1;
        int propsEnd = -1;
        if (propsMatcher.find()) {
            propsStart = propsMatcher.start();
            int openParen = script.indexOf('(', propsStart);
            if (openParen >= 0) {
                int closeParen = findMatchingParenEnd(script, openParen);
                if (closeParen >= 0) {
                    propsEnd = closeParen + 1;
                    if (propsEnd < script.length() && script.charAt(propsEnd) == ';') {
                        propsEnd++;
                    }
                    propsBlock = script.substring(propsStart, propsEnd).trim() + "\n";
                }
            }
        } else {
            Pattern propsDirectPattern = Pattern.compile("defineProps\\s*\\(");
            Matcher propsDirectMatcher = propsDirectPattern.matcher(script);
            if (propsDirectMatcher.find()) {
                propsStart = propsDirectMatcher.start();
                int openParen = script.indexOf('(', propsStart);
                if (openParen >= 0) {
                    int closeParen = findMatchingParenEnd(script, openParen);
                    if (closeParen >= 0) {
                        propsEnd = closeParen + 1;
                        if (propsEnd < script.length() && script.charAt(propsEnd) == ';') {
                            propsEnd++;
                        }
                        propsBlock = script.substring(propsStart, propsEnd).trim() + "\n";
                    }
                }
            }
        }

        // 匹配 emit
        Pattern emitPattern = Pattern.compile("const\\s+emit\\s*=\\s*defineEmits\\s*\\(");
        Matcher emitMatcher = emitPattern.matcher(script);
        int emitStart = -1;
        int emitEnd = -1;
        if (emitMatcher.find()) {
            emitStart = emitMatcher.start();
            int openParen = script.indexOf('(', emitStart);
            if (openParen >= 0) {
                int closeParen = findMatchingParenEnd(script, openParen);
                if (closeParen >= 0) {
                    emitEnd = closeParen + 1;
                    if (emitEnd < script.length() && script.charAt(emitEnd) == ';') {
                        emitEnd++;
                    }
                    emitsBlock = script.substring(emitStart, emitEnd).trim() + "\n";
                }
            }
        } else {
            Pattern emitDirectPattern = Pattern.compile("defineEmits\\s*\\(");
            Matcher emitDirectMatcher = emitDirectPattern.matcher(script);
            if (emitDirectMatcher.find()) {
                emitStart = emitDirectMatcher.start();
                int openParen = script.indexOf('(', emitStart);
                if (openParen >= 0) {
                    int closeParen = findMatchingParenEnd(script, openParen);
                    if (closeParen >= 0) {
                        emitEnd = closeParen + 1;
                        if (emitEnd < script.length() && script.charAt(emitEnd) == ';') {
                            emitEnd++;
                        }
                        emitsBlock = script.substring(emitStart, emitEnd).trim() + "\n";
                    }
                }
            }
        }

        if (propsStart == -1 && emitStart == -1) {
            return script;
        }
        // 未配对到闭合括号时 start 有值但 end=-1，禁止带残缺区间进入删除
        if (propsStart >= 0 && propsEnd < 0) {
            propsStart = -1;
            propsBlock = "";
        }
        if (emitStart >= 0 && emitEnd < 0) {
            emitStart = -1;
            emitsBlock = "";
        }
        if (propsStart == -1 && emitStart == -1) {
            return script;
        }

        String body = script;
        body = removeRanges(body, propsStart, propsEnd, emitStart, emitEnd);

        Matcher importMatcher = IMPORT_LINE.matcher(body);
        int insertAt = 0;
        while (importMatcher.find()) {
            insertAt = importMatcher.end();
        }

        StringBuilder insertText = new StringBuilder();
        if (!propsBlock.isEmpty()) {
            insertText.append(propsBlock);
        }
        if (!emitsBlock.isEmpty()) {
            insertText.append(emitsBlock);
        }

        return body.substring(0, insertAt) + insertText.toString() + body.substring(insertAt);
    }

    public static boolean scriptNeedsUseRoute(String script) {
        return StringUtils.isNotEmpty(script)
                && (USE_ROUTE_CALL.matcher(script).find() || ROUTE_MEMBER_USE.matcher(script).find());
    }

    public static boolean scriptNeedsUseRouter(String script) {
        return StringUtils.isNotEmpty(script)
                && (USE_ROUTER_CALL.matcher(script).find() || ROUTER_MEMBER_USE.matcher(script).find());
    }

    public static boolean scriptImportsVueRouterSymbol(String script, String symbol) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(symbol)) {
            return false;
        }
        Matcher matcher = VUE_ROUTER_NAMED_IMPORT.matcher(script);
        while (matcher.find()) {
            if (Pattern.compile("\\b" + Pattern.quote(symbol) + "\\b").matcher(matcher.group(1)).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 补全 vue-router 的 useRoute/useRouter import（与是否已有 const route 声明无关）。
     */
    public static String ensureVueRouterImports(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        boolean needsRouteImport = scriptNeedsUseRoute(script) && !scriptImportsVueRouterSymbol(script, "useRoute");
        boolean needsRouterImport = scriptNeedsUseRouter(script) && !scriptImportsVueRouterSymbol(script, "useRouter");
        if (!needsRouteImport && !needsRouterImport) {
            return script;
        }
        Matcher matcher = VUE_ROUTER_NAMED_IMPORT.matcher(script);
        if (matcher.find()) {
            List<String> toAdd = new ArrayList<>();
            if (needsRouteImport) {
                toAdd.add("useRoute");
            }
            if (needsRouterImport) {
                toAdd.add("useRouter");
            }
            String patched = matcher.group(0).replaceFirst("\\{", "{ " + String.join(", ", toAdd) + ", ");
            return script.replace(matcher.group(0), patched);
        }
        List<String> symbols = new ArrayList<>();
        if (needsRouteImport) {
            symbols.add("useRoute");
        }
        if (needsRouterImport) {
            symbols.add("useRouter");
        }
        return "import { " + String.join(", ", symbols) + " } from 'vue-router';\n" + script;
    }

    /**
     * 检测 useRoute()/route. 或 useRouter()/router. 使用但缺少 vue-router import。
     */
    public static String detectMissingVueRouterImports(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        if (scriptNeedsUseRoute(script) && !scriptImportsVueRouterSymbol(script, "useRoute")) {
            return "Script 使用了 useRoute 或 route，但未 import { useRoute } from 'vue-router'，运行时会 ReferenceError";
        }
        if (scriptNeedsUseRouter(script) && !scriptImportsVueRouterSymbol(script, "useRouter")) {
            return "Script 使用了 useRouter 或 router，但未 import { useRouter } from 'vue-router'，运行时会 ReferenceError";
        }
        return null;
    }

    /**
     * 检测 {@code route.} 首次引用是否位于 {@code const route = useRoute()} 之前（会触发 TDZ）。
     */
    public static String detectRouteUseBeforeDeclaration(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        if (!ROUTE_MEMBER_USE.matcher(script).find()) {
            return null;
        }
        int routeDeclPos = indexOfRouteDeclaration(script);
        if (routeDeclPos < 0) {
            return "Script 使用了 route 但未声明 const route = useRoute()";
        }
        int firstUsePos = indexOfFirstRouteMemberUse(script);
        if (firstUsePos >= 0 && firstUsePos < routeDeclPos) {
            return "const route = useRoute() 位于首次 route 引用之后，会导致 Cannot access 'route' before initialization";
        }
        return null;
    }

    private static int indexOfRouteDeclaration(String script) {
        Matcher matcher = ROUTE_DECL_LINE.matcher(script);
        return matcher.find() ? matcher.start() : -1;
    }

    public static boolean isInsideCommentLine(String script, int pos) {
        int lineStart = script.lastIndexOf('\n', pos);
        lineStart = lineStart < 0 ? 0 : lineStart + 1;
        int lineEnd = script.indexOf('\n', pos);
        if (lineEnd < 0) {
            lineEnd = script.length();
        }
        String line = script.substring(lineStart, lineEnd).trim();
        return line.startsWith("//") || line.startsWith("/*") || line.startsWith("*");
    }

    private static int indexOfFirstRouteMemberUse(String script) {
        Matcher matcher = ROUTE_MEMBER_USE.matcher(script);
        while (matcher.find()) {
            int pos = matcher.start();
            if (!isInsideImportLine(script, pos) && !isInsideCommentLine(script, pos)) {
                return pos;
            }
        }
        return -1;
    }

    private static final Pattern SINGLE_LINE_REACTIVE_CONST_DECL = Pattern.compile(
            "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*(?:ref|reactive|computed)\\s*\\([^\\n]*;?[ \\t]*(?:\\r?\\n)?");
    private static final Set<String> HOIST_TDZ_SKIP_NAMES = Set.of("route", "router");
    private static final Pattern REACTIVE_OPEN = Pattern.compile(
            "const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*reactive\\s*\\(", Pattern.MULTILINE);
    private static final Pattern TOP_LEVEL_CONST_LINE = Pattern.compile(
            "^[ \\t]*(?:const|let|var)\\s+[a-zA-Z_$][\\w$]*\\s*=");
    private static final Pattern ORPHAN_OBJECT_PROPERTY_LINE = Pattern.compile(
            "^[ \\t]*[a-zA-Z_$][\\w$]*\\s*:\\s*.+$");
    /** 对象简写属性残留行，如 {@code status,}（Vite: Unexpected keyword 'const'）。 */
    private static final Pattern ORPHAN_OBJECT_SHORTHAND_LINE = Pattern.compile(
            "^[ \\t]*[a-zA-Z_$][\\w$]*\\s*,[ \\t]*(?://.*)?$");
    private static final Pattern ORPHAN_REACTIVE_TAIL_LINE = Pattern.compile("^[ \\t]*(?:\\}\\);|\\}\\)|\\};)[ \\t]*$");
    /** 普通对象赋值开口：{@code const xxx = {}（不含 reactive）。 */
    private static final Pattern PLAIN_OBJECT_ASSIGN_OPEN = Pattern.compile(
            "^[ \\t]*(?:const|let|var)\\s+[a-zA-Z_$][\\w$]*\\s*=\\s*\\{", Pattern.MULTILINE);

    /**
     * 检测任意
     * {@code const xxx = reactive({} 或 {@code const xxx = {} 对象字面量内误写入顶层 const（Vite: Unexpected keyword 'const'）。
     */
    public static String detectInvalidConstInsideReactiveObjects(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        if (script.contains("reactive")) {
            Matcher decl = REACTIVE_OPEN.matcher(script);
            while (decl.find()) {
                String varName = decl.group(1);
                int cursor = decl.end();
                while (cursor < script.length() && Character.isWhitespace(script.charAt(cursor))) {
                    cursor++;
                }
                if (cursor >= script.length() || script.charAt(cursor) != '{') {
                    continue;
                }
                int closeBrace = findMatchingBraceEnd(script, cursor);
                if (hasEmbeddedTopLevelConstInReactiveBody(script, cursor + 1, closeBrace)) {
                    if (closeBrace < 0) {
                        return varName + " reactive 未闭合且对象内存在 const 声明，将导致 Vite Unexpected keyword 'const'";
                    }
                    return varName + " reactive 对象字面量内误写入 const 声明，将导致 Vite Unexpected keyword 'const'";
                }
            }
        }
        Matcher plain = PLAIN_OBJECT_ASSIGN_OPEN.matcher(script);
        while (plain.find()) {
            int openBrace = plain.end() - 1;
            if (openBrace < 0 || script.charAt(openBrace) != '{') {
                continue;
            }
            int closeBrace = findMatchingBraceEnd(script, openBrace);
            if (hasEmbeddedTopLevelConstInReactiveBody(script, openBrace + 1, closeBrace)) {
                String snippet = script.substring(plain.start(), Math.min(plain.end() + 1, script.length())).trim();
                if (closeBrace < 0) {
                    return "对象赋值未闭合且对象内存在 const 声明（" + snippet + "），将导致 Vite Unexpected keyword 'const'";
                }
                return "对象字面量内误写入 const 声明（" + snippet + "），将导致 Vite Unexpected keyword 'const'";
            }
        }
        return null;
    }

    /**
     * 检测
     * {@code const form = reactive({} 对象字面量内误写入顶层 const（Vite: Unexpected keyword 'const'）。
     */
    public static String detectInvalidConstInsideFormReactive(String script) {
        String error = detectInvalidConstInsideReactiveObjects(script);
        if (StringUtils.isEmpty(error) || !error.startsWith("form ")) {
            return null;
        }
        return error;
    }

    /**
     * reactive 声明是否已正确闭合（{@code reactive({ ... })}）。
     */
    public static boolean isCompleteReactiveDeclaration(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return false;
        }
        Pattern pattern = Pattern.compile(
                "(?:^|[\\n\\r])\\s*const\\s+" + Pattern.quote(varName) + "\\s*=\\s*reactive\\s*\\(\\s*\\{",
                Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(script);
        while (matcher.find()) {
            int braceStart = script.indexOf('{', matcher.end() - 1);
            if (braceStart >= 0 && findMatchingBraceEnd(script, braceStart) >= 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从 Template 提取 {@code queryParams.xxx} 字段名（含 pagination 的 pageNum/pageSize）。
     */
    public static Set<String> extractQueryParamFieldsFromTemplate(String template) {
        return extractQueryModelFieldsFromTemplate(template, "queryParams");
    }

    /**
     * 从 Template 提取 {@code modelName.xxx} 字段名。
     */
    public static Set<String> extractQueryModelFieldsFromTemplate(String template, String modelName) {
        Set<String> fields = new LinkedHashSet<>();
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(modelName)) {
            return fields;
        }
        Matcher matcher = Pattern.compile(
                Pattern.quote(modelName) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (matcher.find()) {
            fields.add(matcher.group(1));
        }
        return fields;
    }

    /**
     * 是否已通过 {@code toRefs(data)} 解构暴露 queryParams（pc-list 契约）。
     */
    public static boolean hasToRefsQueryParamsBinding(String script) {
        return hasToRefsModelBinding(script, "queryParams");
    }

    /**
     * 是否已通过 {@code toRefs(...)} 解构暴露指定查询模型名。
     */
    public static boolean hasToRefsModelBinding(String script, String modelName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(modelName)) {
            return false;
        }
        return Pattern.compile(
                "(?:^|[\\n\\r])\\s*(?:const|let|var)\\s*\\{[^}]*\\b" + Pattern.quote(modelName)
                        + "\\b[^}]*\\}\\s*=\\s*toRefs\\s*\\(",
                Pattern.MULTILINE).matcher(script).find();
    }

    /**
     * 工作门户 Template 特征（阶段卡片导航）。
     */
    public static boolean isPortalStageNavTemplate(String template) {
        if (StringUtils.isEmpty(template)) {
            return false;
        }
        return template.contains("stage-nav-cards")
                || template.contains("portal_workbench")
                || template.contains("data-lc-id=\"portal_workbench\"")
                || (template.contains("activeStage") && template.contains("stage-content"))
                || template.contains("handleStageSwitch")
                || (template.contains("activeStage") && template.contains("stageList"))
                || (template.contains("currentStage") && template.contains("stageList"))
                || template.contains("switchStage")
                || template.contains("handleStageChange")
                || template.contains("loadStageData")
                || (template.contains("activeStage") && template.contains("stages"))
                || (template.contains("activeStage") && template.contains("selectStage"))
                || (template.contains("stages") && template.contains("selectStage"))
                || template.contains("stage-nav")
                || template.contains("stage-card");
    }

    /**
     * 工作门户阶段变量：AI 常混用 currentStage，平台统一为 activeStage。
     */
    public static String normalizePortalStageVariableInText(String text) {
        if (StringUtils.isEmpty(text) || !text.contains("currentStage")) {
            return text;
        }
        return text.replaceAll("(?<!\\.)\\bcurrentStage\\b", "activeStage");
    }

    /**
     * 从 Template 提取首个阶段 key（activeStage / currentStage === 'xxx'）。
     */
    public static String extractPortalFirstStageKey(String template) {
        if (StringUtils.isEmpty(template)) {
            return "basic";
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?:activeStage|currentStage)\\s*===\\s*['\"]([^'\"]+)['\"]")
                .matcher(template);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "basic";
    }

    /**
     * 从 Template 提取工作门户阶段 key（activeStage === 'xxx'），保持出现顺序。
     */
    public static List<String> extractPortalStageKeys(String template) {
        java.util.LinkedHashSet<String> keys = new java.util.LinkedHashSet<>();
        if (StringUtils.isEmpty(template)) {
            return java.util.List.of("basic");
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?:activeStage|currentStage)\\s*===\\s*['\"]([^'\"]+)['\"]")
                .matcher(template);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        if (keys.isEmpty()) {
            keys.add("basic");
        }
        return new java.util.ArrayList<>(keys);
    }

    /**
     * 从工作门户 Template 提取阶段 key → data-lc-table 映射（stats 阶段除外）。
     */
    public static java.util.Map<String, String> extractPortalStageTableMap(String template) {
        java.util.LinkedHashMap<String, String> map = new java.util.LinkedHashMap<>();
        if (StringUtils.isEmpty(template)) {
            return map;
        }
        java.util.regex.Pattern stageBlock = java.util.regex.Pattern.compile(
                "(?:activeStage|currentStage)\\s*===\\s*['\"]([^'\"]+)['\"][^>]*>([\\s\\S]*?)"
                        + "(?=(?:activeStage|currentStage)\\s*===|</template>|$)",
                java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher blockMatcher = stageBlock.matcher(template);
        while (blockMatcher.find()) {
            String stageKey = blockMatcher.group(1);
            if ("stats".equals(stageKey)) {
                continue;
            }
            String block = blockMatcher.group(2);
            java.util.regex.Matcher tableMatcher = java.util.regex.Pattern
                    .compile("data-lc-table=\"([^\"]+)\"").matcher(block);
            if (tableMatcher.find()) {
                map.putIfAbsent(stageKey, tableMatcher.group(1));
            }
        }
        return map;
    }

    /**
     * 从 Script 中提取 stageList 已声明的 key → label（AI/提示词决定阶段文案，平台不写死）。
     */
    public static java.util.Map<String, String> extractPortalStageLabelsFromScript(String script) {
        java.util.LinkedHashMap<String, String> labels = new java.util.LinkedHashMap<>();
        if (StringUtils.isEmpty(script) || !script.contains("stageList")) {
            return labels;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
                "\\{\\s*key:\\s*['\"]([^'\"]+)['\"]\\s*,\\s*label:\\s*['\"]([^'\"]+)['\"]",
                java.util.regex.Pattern.MULTILINE).matcher(script);
        while (matcher.find()) {
            labels.putIfAbsent(matcher.group(1), matcher.group(2));
        }
        return labels;
    }

    private static boolean referencesPortalStageName(String text) {
        if (StringUtils.isEmpty(text)) {
            return false;
        }
        return java.util.regex.Pattern.compile("(?<!\\.)\\b(?:activeStage|currentStage)\\b(?!\\s*:)")
                .matcher(text).find();
    }

    public static boolean scriptReferencesPortalStageName(String script) {
        return referencesPortalStageName(script);
    }

    public static boolean templateReferencesPortalStageName(String template) {
        return referencesPortalStageName(template);
    }

    /**
     * 工作门户页：阶段导航 + 源/当前 Script 已有 getList，平台 CRUD 不应 strip/inject 覆盖。
     */
    public static boolean shouldPreservePortalOwnedScript(String script, String template, String originalVueSource) {
        String effectiveTemplate = template;
        if (!isPortalStageNavTemplate(effectiveTemplate)) {
            effectiveTemplate = extractVueBlock(originalVueSource, "template");
            if (!isPortalStageNavTemplate(effectiveTemplate)) {
                return false;
            }
        }
        String originalScript = extractVueBlock(originalVueSource, "script");
        boolean hasList = hasGetListDeclaration(script) || hasGetListDeclaration(originalScript);
        boolean hasStage = StringUtils.isNotEmpty(script)
                && (script.contains("activeStage") || script.contains("currentStage"))
                || StringUtils.isNotEmpty(originalScript) && (originalScript.contains("activeStage")
                        || originalScript.contains("currentStage"));
        return hasList && hasStage;
    }

    private static boolean hasReactiveQueryParamsDeclaration(String script) {
        if (StringUtils.isEmpty(script)) {
            return false;
        }
        return Pattern.compile("(?:^|[\\n\\r])\\s*const\\s+queryParams\\s*=\\s*reactive\\s*\\(",
                Pattern.MULTILINE).matcher(script).find();
    }

    /**
     * 工作门户页：阶段导航 + 源 Script 已手写 getList/queryParams，平台 CRUD 不应覆盖。
     */
    public static boolean isPortalWorkbenchPage(String script, String template) {
        if (StringUtils.isEmpty(script) || (!script.contains("activeStage") && !script.contains("currentStage"))) {
            return false;
        }
        if (!isPortalStageNavTemplate(template) && !script.contains("switchStage")
                && !script.contains("handleStageChange") && !script.contains("handleStageSwitch")) {
            return false;
        }
        return hasGetListDeclaration(script) && hasReactiveQueryParamsDeclaration(script);
    }

    private static boolean hasGetListDeclaration(String script) {
        return Pattern.compile("(?:^|[\\n\\r])\\s*(?:const|async\\s+function|function)\\s+getList\\s*[=\\(]",
                Pattern.MULTILINE).matcher(script).find();
    }

    /**
     * 向已有 {@code const queryParams = reactive({...})} 合并 Template 引用但 Script 缺失的字段。
     */
    public static String mergeQueryParamsFieldsFromTemplate(String script, String template) {
        return mergeQueryModelFieldsFromTemplate(script, template, "queryParams");
    }

    /**
     * 向已有 {@code const modelName = reactive({...})} 合并 Template 引用但 Script 缺失的字段。
     */
    public static String mergeQueryModelFieldsFromTemplate(String script, String template, String modelName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(template) || StringUtils.isEmpty(modelName)
                || !template.contains(modelName)) {
            return script;
        }
        if (hasToRefsModelBinding(script, modelName) || !isCompleteReactiveDeclaration(script, modelName)) {
            return script;
        }
        Set<String> templateFields = extractQueryModelFieldsFromTemplate(template, modelName);
        if (templateFields.isEmpty()) {
            return script;
        }
        Pattern pattern = Pattern.compile(
                "(?:^|[\\n\\r])(\\s*)const\\s+" + Pattern.quote(modelName) + "\\s*=\\s*reactive\\s*\\(\\s*\\{",
                Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(script);
        if (!matcher.find()) {
            return script;
        }
        int braceStart = script.indexOf('{', matcher.end() - 1);
        int closeBrace = findMatchingBraceEnd(script, braceStart);
        if (closeBrace < 0) {
            return script;
        }
        String body = script.substring(braceStart + 1, closeBrace);
        Set<String> existing = parseReactiveObjectKeys(body);
        String indent = matcher.group(1) + "  ";
        StringBuilder insert = new StringBuilder();
        for (String field : templateFields) {
            if (existing.contains(field)) {
                continue;
            }
            insert.append(",\n").append(indent).append(field).append(": ")
                    .append(defaultQueryParamFieldLiteral(field));
        }
        if (insert.length() == 0) {
            return script;
        }
        return script.substring(0, closeBrace) + insert + script.substring(closeBrace);
    }

    /**
     * repairOrphan 删除畸形 queryParams 后兜底：Template 仍引用则 re-inject 完整 reactive 声明。
     */
    public static String ensureQueryParamsBindingClosure(String script, String template) {
        return ensureQueryModelBindingClosure(script, template, "queryParams");
    }

    /**
     * Template/Script 仍引用查询模型但缺少完整 reactive 声明时，re-inject。
     */
    public static String ensureQueryModelBindingClosure(String script, String template, String modelName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(modelName)) {
            return script;
        }
        boolean templateHas = StringUtils.isNotEmpty(template) && template.contains(modelName);
        boolean scriptHas = script.contains(modelName);
        if (!templateHas && !scriptHas) {
            return script;
        }
        if (hasToRefsModelBinding(script, modelName)) {
            return script;
        }
        if (isCompleteReactiveDeclaration(script, modelName)) {
            return script;
        }
        script = removeIncompleteReactiveDeclaration(script, modelName);
        if (isCompleteReactiveDeclaration(script, modelName)) {
            return script;
        }
        // 已有非 reactive 的 const 声明（如 ref）时不覆盖，避免重复定义
        if (hasTopLevelConstBinding(script, modelName)) {
            return script;
        }
        Set<String> fields = extractQueryModelFieldsFromTemplate(template, modelName);
        if (scriptHas) {
            Matcher matcher = Pattern.compile(
                    Pattern.quote(modelName) + "\\.([a-zA-Z_][a-zA-Z0-9_]*)").matcher(script);
            while (matcher.find()) {
                fields.add(matcher.group(1));
            }
        }
        StringBuilder body = new StringBuilder("  pageNum: 1,\n  pageSize: 10");
        for (String field : fields) {
            if (!"pageNum".equals(field) && !"pageSize".equals(field)) {
                body.append(",\n  ").append(field).append(": ''");
            }
        }
        String inject = "const " + modelName + " = reactive({\n" + body + "\n});\n";
        if (indexOfFirstBindingUseBefore(script, modelName, script.length()) >= 0) {
            int insertAt = indexAfterImportAndRouteSetup(script);
            return script.substring(0, insertAt) + inject + script.substring(insertAt);
        }
        return injectBeforeScriptClose(script, inject);
    }

    /**
     * 是否存在脚本顶层 {@code const modelName = ...}（不含函数/块内局部变量）。
     */
    public static boolean hasTopLevelConstBinding(String script, String modelName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(modelName)) {
            return false;
        }
        Matcher matcher = Pattern.compile(
                "(?:^|[\\n\\r])[ \\t]*const\\s+" + Pattern.quote(modelName) + "\\s*=",
                Pattern.MULTILINE).matcher(script);
        while (matcher.find()) {
            // 跳过 match 开头的换行，定位到 const 关键字
            int constPos = matcher.start();
            while (constPos < script.length()
                    && (script.charAt(constPos) == '\n' || script.charAt(constPos) == '\r'
                    || script.charAt(constPos) == ' ' || script.charAt(constPos) == '\t')) {
                constPos++;
            }
            if (braceDepthAt(script, constPos) == 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 计算位置前的花括号深度（粗略忽略字符串；用于区分顶层/局部声明）。
     */
    static int braceDepthAt(String text, int pos) {
        int depth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        for (int i = 0; i < pos && i < text.length(); i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            if (inLineComment) {
                if (c == '\n') {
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
            if (inSingle) {
                if (c == '\\') {
                    i++;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\') {
                    i++;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\') {
                    i++;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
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
            if (c == '\'') {
                inSingle = true;
            } else if (c == '"') {
                inDouble = true;
            } else if (c == '`') {
                inTemplate = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}' && depth > 0) {
                depth--;
            }
        }
        return depth;
    }

    /**
     * 修复解包后 getList 内请求参数局部变量声明被误删的情况
     *（{@code searchParams} / {@code listRequestParams}）。
     */
    public static String repairMissingGetListSearchParams(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("getList")) {
            return script;
        }
        if (!script.contains("searchParams") && !script.contains("listRequestParams")) {
            return script;
        }
        Pattern getListPattern = Pattern.compile(
                "(?m)^([ \\t]*)const\\s+((?:[\\w$]+_)?getList)\\s*=\\s*async\\s*\\(\\s*\\)\\s*=>\\s*\\{");
        Matcher matcher = getListPattern.matcher(script);
        StringBuilder out = new StringBuilder();
        int last = 0;
        boolean changed = false;
        while (matcher.find()) {
            int bodyStart = matcher.end();
            int openBrace = bodyStart - 1;
            int bodyEnd = findMatchingBraceEnd(script, openBrace);
            if (bodyEnd < 0) {
                continue;
            }
            String body = script.substring(bodyStart, bodyEnd);
            String varName = null;
            // 优先识别 getList 内 request({ params: xxx }) 的真实入参变量
            boolean requestUsesList = Pattern.compile("\\bparams\\s*:\\s*listRequestParams\\b").matcher(body).find();
            boolean requestUsesSearch = Pattern.compile("\\bparams\\s*:\\s*searchParams\\b").matcher(body).find();
            if (requestUsesList) {
                varName = "listRequestParams";
            } else if (requestUsesSearch) {
                varName = "searchParams";
            } else if (Pattern.compile("\\blistRequestParams\\b").matcher(body).find()
                    && !Pattern.compile("\\bconst\\s+listRequestParams\\s*=").matcher(body).find()) {
                // 兜底：AI 误删了 const 声明，但仍在 request 中引用
                varName = "listRequestParams";
            } else if (Pattern.compile("\\bsearchParams\\b").matcher(body).find()
                    && !Pattern.compile("\\bconst\\s+searchParams\\s*=").matcher(body).find()) {
                varName = "searchParams";
            }
            if (varName == null) {
                continue;
            }
            String fnName = matcher.group(2);
            String prefix = "";
            if (fnName.endsWith("getList") && fnName.length() > "getList".length()) {
                prefix = fnName.substring(0, fnName.length() - "getList".length());
            }
            String queryParamsExpr = prefix.isEmpty() ? "queryParams" : prefix + "queryParams";
            String indent = matcher.group(1);
            boolean hasConstDecl = Pattern.compile("\\bconst\\s+" + Pattern.quote(varName) + "\\s*=")
                    .matcher(body).find();

            if (hasConstDecl) {
                // const 声明存在但可能漏了 ...defaultQueryParams 合并：直接补入
                Pattern declPattern = Pattern.compile("\\bconst\\s+" + Pattern.quote(varName) + "\\s*=\\s*\\{");
                Matcher declMatcher = declPattern.matcher(body);
                if (!declMatcher.find()) {
                    continue;
                }
                int declStart = declMatcher.start();
                int braceStart = body.indexOf('{', declMatcher.end() - 1);
                if (braceStart < 0) {
                    continue;
                }
                int braceEnd = findMatchingBraceEnd(body, braceStart);
                if (braceEnd < 0) {
                    continue;
                }
                String objLiteral = body.substring(braceStart, braceEnd + 1);

                boolean hasDefaultMerge;
                if (prefix.isEmpty()) {
                    hasDefaultMerge = objLiteral.contains("props.defaultQueryParams");
                } else {
                    hasDefaultMerge = objLiteral.contains(prefix + "prop_defaultQueryParams.value");
                }
                if (hasDefaultMerge) {
                    continue;
                }
                // 只在对象字面量内容里明确包含 queryParams 合并时才补，避免误改非标准写法
                if (!objLiteral.contains(queryParamsExpr)) {
                    continue;
                }

                int innerStart = braceStart + 1;
                int innerEnd = braceEnd;
                String inner = body.substring(innerStart, innerEnd);
                String innerTrim = inner.trim();
                int firstNonWs = -1;
                for (int i = 0; i < inner.length(); i++) {
                    if (!Character.isWhitespace(inner.charAt(i))) {
                        firstNonWs = i;
                        break;
                    }
                }
                if (firstNonWs < 0) {
                    continue;
                }
                int lastNonWs = -1;
                for (int i = inner.length() - 1; i >= 0; i--) {
                    if (!Character.isWhitespace(inner.charAt(i))) {
                        lastNonWs = i;
                        break;
                    }
                }
                if (lastNonWs < 0) {
                    continue;
                }
                String leading = inner.substring(0, firstNonWs);
                String trailing = inner.substring(lastNonWs + 1);

                String defaultEntryExpr;
                if (prefix.isEmpty()) {
                    defaultEntryExpr = "...(props.defaultQueryParams || {})";
                } else {
                    defaultEntryExpr = "..." + prefix + "prop_defaultQueryParams.value";
                }
                String queryEntryExpr = filteredQueryParamsSpread(queryParamsExpr);

                String newInner;
                if (innerTrim.isEmpty()) {
                    newInner = leading + defaultEntryExpr + ", " + queryEntryExpr + trailing;
                } else if (innerTrim.equals("..." + queryParamsExpr)
                        || innerTrim.equals("..." + queryParamsExpr + ",")) {
                    newInner = leading + defaultEntryExpr + ", " + queryEntryExpr + trailing;
                } else {
                    // 保证用逗号分隔；如果 original inner 已经带了首个逗号，这里仍会多一个，但通常 innerTrim 不是以逗号开头
                    newInner = leading + defaultEntryExpr + ", " + innerTrim + trailing;
                }

                String newBody = body.substring(0, innerStart) + newInner + body.substring(innerEnd);
                out.append(script, last, bodyStart);
                out.append(newBody);
                last = bodyEnd;
                changed = true;
                continue;
            }

            // const 声明缺失：注入标准合并逻辑
            String inject;
            int insertInBody = 0;
            int tryIdx = body.indexOf("try");
            if (tryIdx >= 0) {
                int brace = body.indexOf('{', tryIdx);
                if (brace >= 0) {
                    insertInBody = brace + 1;
                    if (insertInBody < body.length() && body.charAt(insertInBody) == '\n') {
                        insertInBody++;
                    }
                    if (prefix.isEmpty()) {
                        inject = indent + "    const " + varName
                                + " = { ...(props.defaultQueryParams || {}), "
                                + filteredQueryParamsSpread(queryParamsExpr) + " };\n";
                    } else {
                        inject = indent + "    const " + varName + " = {\n"
                                + indent + "      ..." + prefix + "prop_defaultQueryParams.value,\n"
                                + indent + "      " + filteredQueryParamsSpread(queryParamsExpr) + "\n"
                                + indent + "    };\n";
                    }
                    String newBody = body.substring(0, insertInBody) + inject + body.substring(insertInBody);
                    out.append(script, last, bodyStart);
                    out.append(newBody);
                    last = bodyEnd;
                    changed = true;
                    continue;
                }
            }
            if (prefix.isEmpty()) {
                inject = indent + "  const " + varName
                        + " = { ...(props.defaultQueryParams || {}), "
                        + filteredQueryParamsSpread(queryParamsExpr) + " };\n";
            } else {
                inject = indent + "  const " + varName + " = {\n"
                        + indent + "    ..." + prefix + "prop_defaultQueryParams.value,\n"
                        + indent + "    " + filteredQueryParamsSpread(queryParamsExpr) + "\n"
                        + indent + "  };\n";
            }
            out.append(script, last, bodyStart);
            out.append(inject).append(body);
            last = bodyEnd;
            changed = true;
        }
        if (!changed) {
            return script;
        }
        out.append(script, last, script.length());
        return out.toString();
    }

    /**
     * 空串 queryParams 不覆盖 defaultQueryParams（与 tansParams 跳过空串语义对齐）。
     * 覆盖解包后 getList / export 中 {@code ...defaultQueryParams, ...queryParams} 裸合并。
     */
    public static String repairGetListEmptyQueryOverride(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("defaultQueryParams") || !script.contains("queryParams")) {
            return script;
        }
        Pattern spreadPattern = Pattern.compile(
                "\\.\\.\\.("
                        + "(?:\\((?:lc_lclist_\\d+_)?prop_defaultQueryParams\\.value\\s*\\|\\|\\s*\\{\\}\\))"
                        + "|(?:(?:lc_lclist_\\d+_)?prop_defaultQueryParams\\.value)"
                        + "|(?:\\(props\\.defaultQueryParams\\s*\\|\\|\\s*\\{\\}\\))"
                        + "|(?:props\\.defaultQueryParams)"
                        + ")\\s*,\\s*"
                        + "\\.\\.\\.((?:lc_lclist_\\d+_)?queryParams)\\b");
        Matcher matcher = spreadPattern.matcher(script);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String defaultExpr = matcher.group(1);
            String queryExpr = matcher.group(2);
            String replacement = "..." + defaultExpr + ", " + filteredQueryParamsSpread(queryExpr);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            changed = true;
        }
        if (!changed) {
            return script;
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /** {@code ...Object.fromEntries(Object.entries(query).filter(...))} */
    private static String filteredQueryParamsSpread(String queryParamsExpr) {
        return "...Object.fromEntries(Object.entries(" + queryParamsExpr
                + ").filter(([, v]) => v !== '' && v != null && v !== undefined))";
    }

    private static final Pattern UNPACKED_TREE_CLICK_HANDLER = Pattern.compile("(lc_lclist_\\d+)_handleTreeNodeClick");

    /**
     * 修复解包列表左树点击 handler：AI 只改样式/交互时可能删掉 queryParams 传参，此处补回标准逻辑。
     * 与 lowcode-build-service/unpack.js {@code fixLcListTreeHandlers} 对齐。
     */
    public static String repairUnpackedTreeClickHandlers(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("handleTreeNodeClick")) {
            return script;
        }
        Set<String> prefixes = new LinkedHashSet<>();
        Matcher matcher = UNPACKED_TREE_CLICK_HANDLER.matcher(script);
        while (matcher.find()) {
            prefixes.add(matcher.group(1) + "_");
        }
        String result = script;
        for (String prefix : prefixes) {
            result = repairOneUnpackedTreeClickHandler(result, prefix);
        }
        return result;
    }

    private static String repairOneUnpackedTreeClickHandler(String script, String prefix) {
        String fnName = prefix + "handleTreeNodeClick";
        if (!script.contains("const " + fnName)) {
            return script;
        }
        String queryAssignMarker = prefix + "queryParams[" + prefix + "prop_treeRelationField";
        if (script.contains(queryAssignMarker)) {
            return script;
        }
        Pattern handlerPattern = Pattern.compile(
                "const\\s+" + Pattern.quote(fnName) + "\\s*=\\s*\\([^)]*\\)\\s*=>\\s*\\{[\\s\\S]*?"
                        + Pattern.quote(prefix + "handleQuery();") + "\\s*\\n\\};?",
                Pattern.MULTILINE);
        Matcher matcher = handlerPattern.matcher(script);
        if (!matcher.find()) {
            return script;
        }
        return matcher.replaceFirst(buildCanonicalUnpackedTreeClickHandler(prefix));
    }

    private static String buildCanonicalUnpackedTreeClickHandler(String prefix) {
        return "const " + prefix + "handleTreeNodeClick = (nodeData) => {\n"
                + "  if (!nodeData) return;\n"
                + "  const treeValKey = " + prefix + "prop_treeProps.value?.value;\n"
                + "  const selectedVal = (treeValKey && treeValKey !== 'label' && nodeData[treeValKey] != null)\n"
                + "    ? nodeData[treeValKey]\n"
                + "    : (nodeData.id ?? nodeData.value);\n"
                + "  " + prefix + "queryParams[" + prefix + "prop_treeRelationField.value] = selectedVal;\n"
                + "  " + prefix + "handleQuery();\n"
                + "}";
    }

    /**
     * 解包后 ref="lcListRef" 绑定的是 div 容器，不是 LcList 组件实例。
     * AI 常误写 lcListRef.value.lc_lclist_N_queryParams / listInstance.lc_lclist_N_handleQuery()，
     * 导致左树点击无法传参。此处改回同 script 作用域的直接访问。
     */
    public static String repairUnpackedLcListRefAccess(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("lcListRef") || !script.contains("lc_lclist_")) {
            return script;
        }
        String result = script;
        // lcListRef.value[?].lc_lclist_N_queryParams|handleQuery|getList（含条件判断与调用）
        result = result.replaceAll(
                "lcListRef\\.value\\??\\.((?:lc_lclist_\\d+)_(?:queryParams|handleQuery|getList))",
                "$1");
        // listInstance.lc_lclist_N_*（AI 常用别名）
        result = result.replaceAll(
                "listInstance\\.((?:lc_lclist_\\d+)_)",
                "$1");
        return result;
    }

    /**
     * 移除未闭合或畸形的 {@code const varName = reactive({} 声明，便于 closure 重新 inject。
     */
    public static String removeIncompleteReactiveDeclaration(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return script;
        }
        Pattern pattern = Pattern.compile(
                "(?:^|[\\n\\r])(\\s*)const\\s+" + Pattern.quote(varName) + "\\s*=\\s*reactive\\s*\\(\\s*\\{",
                Pattern.MULTILINE);
        String result = script;
        boolean changed;
        do {
            changed = false;
            Matcher matcher = pattern.matcher(result);
            while (matcher.find()) {
                int braceStart = result.indexOf('{', matcher.end() - 1);
                if (braceStart < 0) {
                    continue;
                }
                if (findMatchingBraceEnd(result, braceStart) >= 0) {
                    continue;
                }
                int lineStart = indexOfLineStart(result, matcher.start());
                int removeEnd = findMalformedUnclosedReactiveEnd(result, braceStart + 1);
                result = result.substring(0, lineStart) + result.substring(removeEnd);
                changed = true;
                break;
            }
        } while (changed);
        return result;
    }

    /**
     * dedup/repair 后统一修补查询模型：合并 Template 字段 + 缺失时 re-inject + hoist 防 TDZ。
     * 覆盖 queryParams / searchParams 等 AI 常用换名。
     */
    public static String finalizeQueryParamsBinding(String script, String template) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        for (String modelName : PAGE_QUERY_MODEL_NAMES) {
            boolean templateHas = StringUtils.isNotEmpty(template) && template.contains(modelName);
            boolean scriptHas = script.contains(modelName);
            if (!templateHas && !scriptHas) {
                continue;
            }
            script = removeIncompleteReactiveDeclaration(script, modelName);
            script = repairOrphanReactiveOpenings(script);
            script = mergeQueryModelFieldsFromTemplate(script, template, modelName);
            script = ensureQueryModelBindingClosure(script, template, modelName);
        }
        script = hoistLateConstDeclarationsBeforeFirstUse(script);
        return script;
    }

    private static Set<String> parseReactiveObjectKeys(String body) {
        Set<String> keys = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*)\\s*:").matcher(body);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        return keys;
    }

    private static String defaultQueryParamFieldLiteral(String field) {
        if ("pageNum".equals(field)) {
            return "1";
        }
        if ("pageSize".equals(field)) {
            return "10";
        }
        return "''";
    }

    /**
     * 判断 {@code reactive({} 对象体内是否误写入顶层 const（不限首行）。
     */
    public static boolean hasEmbeddedTopLevelConstInReactiveBody(String script, int bodyStart, int closeBrace) {
        int pos = bodyStart;
        int limit = closeBrace >= 0 ? closeBrace : script.length();
        while (pos < limit) {
            int lineEnd = script.indexOf('\n', pos);
            if (lineEnd < 0 || lineEnd > limit) {
                lineEnd = limit;
            }
            String line = script.substring(pos, lineEnd);
            if (!line.trim().isEmpty() && TOP_LEVEL_CONST_LINE.matcher(line).find()) {
                return true;
            }
            pos = lineEnd < script.length() ? lineEnd + 1 : lineEnd;
        }
        return false;
    }

    /**
     * 判断 {@code reactive({} 开口处对象字面量首行是否为误写入的顶层 const。
     */
    public static boolean isMalformedFormReactiveAtOpenBrace(String script, int openBraceIndex) {
        return hasEmbeddedTopLevelConstInReactiveBody(script, openBraceIndex + 1,
                findMatchingBraceEnd(script, openBraceIndex));
    }

    /**
     * 移除畸形 {@code const xxx = reactive({}：剥离整块并保留内部顶层 const。
     * 同时处理未闭合的普通对象赋值 {@code const xxx = {} 内误写顶层 const，
     * 以及剥离后残留的简写属性行（如 {@code status,}）。
     */
    public static String repairOrphanReactiveOpenings(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script;
        if (result.contains("reactive")) {
            boolean changed;
            do {
                changed = false;
                Matcher decl = REACTIVE_OPEN.matcher(result);
                while (decl.find()) {
                    int cursor = decl.end();
                    while (cursor < result.length() && Character.isWhitespace(result.charAt(cursor))) {
                        cursor++;
                    }
                    if (cursor >= result.length() || result.charAt(cursor) != '{') {
                        continue;
                    }
                    int closeBrace = findMatchingBraceEnd(result, cursor);
                    if (!hasEmbeddedTopLevelConstInReactiveBody(result, cursor + 1, closeBrace)) {
                        continue;
                    }
                    int lineStart = indexOfLineStart(result, decl.start());
                    if (closeBrace < 0) {
                        int removeEnd = findMalformedUnclosedReactiveEnd(result, cursor + 1);
                        String preserved = extractTopLevelConstLinesFromRegion(result, cursor + 1, removeEnd);
                        result = result.substring(0, lineStart) + preserved + result.substring(removeEnd);
                    } else {
                        String preserved = extractTopLevelConstLinesFromRegion(result, cursor + 1, closeBrace);
                        int removeEnd = computeReactiveDeclEndAfterBrace(result, closeBrace);
                        result = result.substring(0, lineStart) + preserved + result.substring(removeEnd);
                    }
                    changed = true;
                    break;
                }
            } while (changed);
        }
        result = repairOrphanPlainObjectOpenings(result);
        return repairOrphanObjectPropertyLines(result);
    }

    /**
     * 移除畸形 {@code const xxx = {}：对象内误写顶层 const（Vite: Unexpected keyword 'const'）。
     */
    public static String repairOrphanPlainObjectOpenings(String script) {
        if (StringUtils.isEmpty(script) || !script.contains("{")) {
            return script;
        }
        String result = script;
        boolean changed;
        do {
            changed = false;
            Matcher decl = PLAIN_OBJECT_ASSIGN_OPEN.matcher(result);
            while (decl.find()) {
                int openBrace = decl.end() - 1;
                if (openBrace < 0 || result.charAt(openBrace) != '{') {
                    continue;
                }
                int closeBrace = findMatchingBraceEnd(result, openBrace);
                if (!hasEmbeddedTopLevelConstInReactiveBody(result, openBrace + 1, closeBrace)) {
                    continue;
                }
                int lineStart = indexOfLineStart(result, decl.start());
                if (closeBrace < 0) {
                    int removeEnd = findMalformedUnclosedReactiveEnd(result, openBrace + 1);
                    String preserved = extractTopLevelConstLinesFromRegion(result, openBrace + 1, removeEnd);
                    result = result.substring(0, lineStart) + preserved + result.substring(removeEnd);
                } else {
                    String preserved = extractTopLevelConstLinesFromRegion(result, openBrace + 1, closeBrace);
                    int removeEnd = computePlainObjectDeclEndAfterBrace(result, closeBrace);
                    result = result.substring(0, lineStart) + preserved + result.substring(removeEnd);
                }
                changed = true;
                break;
            }
        } while (changed);
        return result;
    }

    /**
     * 移除畸形 {@code const form = reactive({}：未闭合时删开口行；已闭合时剥离整块并保留内部顶层 const。
     */
    public static String repairOrphanFormReactiveOpenings(String script) {
        return repairOrphanReactiveOpenings(script);
    }

    private static int findMalformedUnclosedReactiveEnd(String script, int bodyStart) {
        int pos = bodyStart;
        while (pos < script.length()) {
            int lineEnd = script.indexOf('\n', pos);
            if (lineEnd < 0) {
                lineEnd = script.length();
            }
            String line = script.substring(pos, lineEnd);
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                pos = lineEnd < script.length() ? lineEnd + 1 : lineEnd;
                continue;
            }
            if (isOrphanReactiveTailLine(line)) {
                pos = lineEnd < script.length() ? lineEnd + 1 : lineEnd;
                continue;
            }
            // 对象字段行（key: value）仍属未闭合 reactive 的残留
            if (isOrphanObjectPropertyLine(line)) {
                pos = lineEnd < script.length() ? lineEnd + 1 : lineEnd;
                continue;
            }
            // 顶层 const/let/var 是 reactive 外的兄弟声明，不可吞掉（如 getList / dataList）
            if (TOP_LEVEL_CONST_LINE.matcher(line).find()) {
                return pos;
            }
            return pos;
        }
        return script.length();
    }

    /**
     * 检测 form reactive 剥离后残留的孤立对象字段行（Vite: Missing semicolon）。
     */
    public static String detectOrphanObjectPropertyLines(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        String[] lines = script.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            if (!isOrphanObjectPropertyLine(lines[i])) {
                continue;
            }
            if (!hasObjectLiteralOpeningAbove(lines, i)) {
                return "Script 存在孤立的对象字段行（form reactive 剥离残留），将导致 Vite Missing semicolon";
            }
        }
        return null;
    }

    /**
     * 移除顶层孤立的对象字段行及多余的 {@code });} 尾行。
     */
    public static String repairOrphanObjectPropertyLines(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String[] lines = script.split("\\R", -1);
        StringBuilder sb = new StringBuilder();
        boolean changed = false;
        for (int i = 0; i < lines.length; i++) {
            if (isOrphanObjectPropertyLine(lines[i])) {
                if (!hasObjectLiteralOpeningAbove(lines, i)) {
                    changed = true;
                    while (i < lines.length
                            && (isOrphanObjectPropertyLine(lines[i]) || isOrphanReactiveTailLine(lines[i]))) {
                        i++;
                    }
                    i--;
                    continue;
                }
            }
            if (isOrphanReactiveTailLine(lines[i])) {
                int prev = indexOfPreviousNonEmptyLine(lines, i - 1);
                if (prev >= 0 && isOrphanObjectPropertyLine(lines[prev])
                        && !hasObjectLiteralOpeningAbove(lines, prev)) {
                    changed = true;
                    continue;
                }
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(lines[i]);
        }
        if (changed) {
            return sb.toString();
        }
        return script;
    }

    private static final Pattern OBJECT_LITERAL_PROPERTY_KEY = Pattern.compile(
            "^[ \\t]*([a-zA-Z_$][\\w$]*)\\s*:");

    /**
     * 修复 SEARCH/REPLACE 在同一对象内重复插入同名属性（如连续两个 label:），
     * 保留后者、删除前者，避免 Vite Unexpected token, expected ","。
     */
    public static String repairDuplicateObjectPropertyLines(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String[] lines = script.split("\\R", -1);
        int depth = 0;
        Map<Integer, Map<String, Integer>> keyLineByDepth = new HashMap<>();
        Set<Integer> removeLines = new LinkedHashSet<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int depthAtLine = depth;
            Matcher keyMatcher = OBJECT_LITERAL_PROPERTY_KEY.matcher(line);
            if (keyMatcher.find() && isLikelyObjectPropertyLine(line)) {
                String key = keyMatcher.group(1);
                Map<String, Integer> atDepth = keyLineByDepth.computeIfAbsent(depthAtLine, k -> new LinkedHashMap<>());
                if (atDepth.containsKey(key)) {
                    removeLines.add(atDepth.get(key));
                }
                atDepth.put(key, i);
            }
            depth = applyLineBraceDelta(line, depth, keyLineByDepth);
        }

        if (removeLines.isEmpty()) {
            return script;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (removeLines.contains(i)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(lines[i]);
        }
        return sb.toString();
    }

    /**
     * 去掉 lc-list 内部全部插槽/子节点，统一改为自闭合标签。
     * <p>
     * 一键编写禁止自定义 {@code #card}/{@code #toolbar} 等插槽；AI 常写后触发 Vite Invalid end tag。
     * 卡片外观由 LcList 内置渲染。
     */
    public static String stripLcListInnerSlots(String template) {
        if (StringUtils.isEmpty(template) || !LC_LIST_TAG.matcher(template).find()) {
            return template;
        }
        Matcher matcher = LC_LIST_WITH_BODY.matcher(template);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (matcher.find()) {
            String attrs = matcher.group(1) != null ? matcher.group(1) : "";
            if (attrs.endsWith("/")) {
                attrs = attrs.substring(0, attrs.length() - 1);
            }
            String replacement = "<lc-list" + attrs + " />";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            changed = true;
        }
        if (!changed) {
            return template;
        }
        matcher.appendTail(sb);
        return sb.toString().replaceAll("(\\r?\\n){3,}", "\n\n");
    }

    /**
     * 去掉 lc-list 上禁止的 {@code show-search=false} / {@code :show-search="false"} 等写法。
     * <p>
     * lc-list 内置查询面板默认开启；AI 常误关后外挂查询栏，静态校验会失败。确定性删除该属性即可恢复默认。
     */
    public static String stripForbiddenLcListShowSearchFalse(String template) {
        if (StringUtils.isEmpty(template)) {
            return template;
        }
        if (!SHOW_SEARCH_FALSE_ATTR.matcher(template).find()) {
            return template;
        }
        return SHOW_SEARCH_FALSE_ATTR.matcher(template).replaceAll("");
    }

    /**
     * 去掉 lc-list 外部的页面级查询区（AI 常手写 el-form + queryParams/searchForm 等，与内置查询面板重复）。
     * <p>
     * 仅当页面存在 {@code <lc-list>} 时生效；lc-list 内部槽位内容保留。
     */
    public static String stripRedundantPageLevelQueryFormsOutsideLcList(String template) {
        if (StringUtils.isEmpty(template) || !LC_LIST_TAG.matcher(template).find()) {
            return template;
        }
        List<String> preserved = new ArrayList<>();
        Matcher listMatcher = LC_LIST_BLOCK.matcher(template);
        StringBuffer masked = new StringBuffer();
        while (listMatcher.find()) {
            String token = "___LC_LIST_BLOCK_" + preserved.size() + "___";
            preserved.add(listMatcher.group());
            listMatcher.appendReplacement(masked, Matcher.quoteReplacement(token));
        }
        listMatcher.appendTail(masked);

        String outside = masked.toString();
        String stripped = PAGE_QUERY_EL_FORM_BLOCK.matcher(outside).replaceAll("");
        // 残留的 v-model="queryParams.xxx" 控件（无包 el-form 时）
        stripped = PAGE_QUERY_CONTROL_BLOCK.matcher(stripped).replaceAll("");
        // 清理因删除查询区留下的空行过多
        stripped = stripped.replaceAll("(\\r?\\n){3,}", "\n\n");

        for (int i = 0; i < preserved.size(); i++) {
            stripped = stripped.replace("___LC_LIST_BLOCK_" + i + "___", preserved.get(i));
        }
        return stripped;
    }

    /**
     * lc-list 已开启 {@code show-tree} 时，去掉外层空白侧栏占位区（如空的 {@code .zone-left_tree}）。
     * <p>
     * AI 常同时规划外置 left_tree zone 与内置 show-tree，留下仅占宽度的空壳。
     */
    public static String stripEmptyOuterSidebarZonesWhenLcListShowTree(String template) {
        if (StringUtils.isEmpty(template) || !hasLcListWithShowTree(template)) {
            return template;
        }
        String stripped = EMPTY_OUTER_SIDEBAR_ZONE_BLOCK.matcher(template).replaceAll("");
        if (stripped.equals(template)) {
            return template;
        }
        return stripped.replaceAll("(\\r?\\n){3,}", "\n\n");
    }

    /**
     * 是否存在带 show-tree（非 false）的 lc-list。
     */
    public static boolean hasLcListWithShowTree(String template) {
        if (StringUtils.isEmpty(template)) {
            return false;
        }
        Matcher listMatcher = LC_LIST_OPEN_TAG.matcher(template);
        while (listMatcher.find()) {
            String attrs = listMatcher.group(1);
            if (StringUtils.isEmpty(attrs)) {
                continue;
            }
            if (SHOW_TREE_FALSE_ATTR.matcher(attrs).find()) {
                continue;
            }
            if (SHOW_TREE_ATTR.matcher(attrs).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检测空白外层侧栏占位（.zone-left_* / left-panel 等无子内容 div）。
     *
     * @return 错误说明；无问题返回 null
     */
    public static String detectEmptyOuterSidebarZones(String template) {
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        if (!EMPTY_OUTER_SIDEBAR_ZONE_BLOCK.matcher(template).find()) {
            return null;
        }
        if (hasLcListWithShowTree(template)) {
            return "检测到空白侧栏占位区（如 .zone-left_tree 空 div）：lc-list 已用 show-tree 承载左树，"
                    + "禁止再画外层空壳。请删除该空区；左树仅保留 lc-list 的 show-tree/tree-* props。";
        }
        return "检测到空白侧栏占位区（无子内容的 .zone-left_* / left-panel 等）："
                + "禁止预留空壳，请填充真实树/导航内容，或删除该区域。";
    }

    private static final Pattern SHOW_SEARCH_FALSE_ATTR = Pattern.compile(
            "\\s*(?::show-search|show-search|:showSearch|showSearch)\\s*=\\s*(?:[\"']false[\"']|false)(?=[\\s/>]|$)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_LIST_TAG = Pattern.compile("<lc-list\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_LIST_OPEN_TAG = Pattern.compile(
            "<lc-list\\b((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_LIST_BLOCK = Pattern.compile(
            "<lc-list\\b(?:[^>\"']|\"[^\"]*\"|'[^']*')*(?:/>|>[\\s\\S]*?</lc-list\\s*>)",
            Pattern.CASE_INSENSITIVE);

    /** 带正文的 lc-list（非自闭合），用于剥离插槽 */
    private static final Pattern LC_LIST_WITH_BODY = Pattern.compile(
            "<lc-list\\b((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>[\\s\\S]*?</lc-list\\s*>",
            Pattern.CASE_INSENSITIVE);

    /** show-tree / :show-tree / showTree（排除 =false，由配套 FALSE 模式过滤） */
    private static final Pattern SHOW_TREE_ATTR = Pattern.compile(
            "(?::show-tree|show-tree|:showTree|showTree)(?:\\s*=\\s*(?:[\"'][^\"']*[\"']|[^\\s\"'/>]+))?",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern SHOW_TREE_FALSE_ATTR = Pattern.compile(
            "(?::show-tree|show-tree|:showTree|showTree)\\s*=\\s*(?:[\"']false[\"']|false)\\b",
            Pattern.CASE_INSENSITIVE);

    /**
     * 空白外层侧栏：可选业务区域/BLOCK 注释 + class 含 zone-left_* / left-panel 等 + 仅空白或注释的空 div。
     */
    private static final Pattern EMPTY_OUTER_SIDEBAR_ZONE_BLOCK = Pattern.compile(
            "(?:[ \\t]*<!--\\s*业务区域：[^>]*-->\\s*\\r?\\n?)?"
                    + "(?:[ \\t]*<!--\\s*(?:BLOCK|NATIVE_BLOCK)\\s*:\\s*[\\w_-]+\\s*-->\\s*\\r?\\n?)?"
                    + "[ \\t]*<div\\b([^>]*\\bclass\\s*=\\s*[\"'][^\"']*\\b"
                    + "(?:zone-left[\\w-]*|zone-[\\w-]*tree|left-panel|left_nav|left-nav|side-tree|side_tree)"
                    + "\\b[^\"']*[\"'][^>]*)>"
                    + "\\s*(?:<!--[\\s\\S]*?-->\\s*)*"
                    + "</div\\s*>"
                    + "(?:\\s*<!--\\s*/(?:BLOCK|NATIVE_BLOCK)\\s*-->)?",
            Pattern.CASE_INSENSITIVE);

    private static final String PAGE_QUERY_MODEL_ALT =
            "queryParams|searchForm|filterForm|searchParams|queryForm|searchParamsRef";

    private static final Pattern PAGE_QUERY_EL_FORM_BLOCK = Pattern.compile(
            "<el-form\\b(?:[^>\"']|\"[^\"]*\"|'[^']*')*:model\\s*=\\s*[\"'](?:" + PAGE_QUERY_MODEL_ALT
                    + ")[\"'](?:[^>\"']|\"[^\"]*\"|'[^']*')*>[\\s\\S]*?</el-form\\s*>",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern PAGE_QUERY_CONTROL_BLOCK = Pattern.compile(
            "<(?:el-form-item|el-input|el-select|el-cascader|el-date-picker|el-button)\\b"
                    + "(?:[^>\"']|\"[^\"]*\"|'[^']*')*v-model\\s*=\\s*[\"'](?:" + PAGE_QUERY_MODEL_ALT
                    + ")\\.[^\"']*[\"'](?:[^>\"']|\"[^\"]*\"|'[^']*')*(?:/>|>[\\s\\S]*?</(?:el-form-item|el-input|el-select|el-cascader|el-date-picker|el-button)\\s*>)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern OBJECT_LITERAL_ASSIGN_OPEN_LINE = Pattern.compile(
            "^[ \\t]*(?:(?:const|let|var)\\s+)?[\\w$.\\[\\]]+\\s*=\\s*\\{[ \\t]*$");
    private static final Pattern OBJECT_SPREAD_LINE = Pattern.compile("^[ \\t]*\\.\\.\\.");
    private static final Pattern STATEMENT_CALL_LINE = Pattern.compile(
            "^[ \\t]*[\\w$.]+\\([^\\n]*\\);[ \\t]*(?://.*)?$");

    /**
     * SEARCH/REPLACE 截断函数/对象后留下连续孤立 {@code },}，再直接出现顶层 {@code const}，
     * 将导致 Vite Unexpected token。删除孤立闭合行，按未闭合深度补全 {@code };}/{@code }}。
     */
    public static String repairTruncatedClosingsBeforeTopLevelDecl(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String[] lines = script.split("\\R", -1);
        int[] depthBefore = new int[lines.length];
        int depth = 0;
        for (int i = 0; i < lines.length; i++) {
            depthBefore[i] = depth;
            depth = applyLineBraceDelta(lines[i], depth, null);
        }

        List<String> out = new ArrayList<>(lines.length + 8);
        boolean changed = false;
        for (int i = 0; i < lines.length; i++) {
            if (!isTopLevelDeclLine(lines[i])) {
                out.add(lines[i]);
                continue;
            }
            int end = i - 1;
            while (end >= 0 && lines[end].trim().isEmpty()) {
                end--;
            }
            int start = end;
            while (start >= 0 && isOrphanBraceOnlyLine(lines[start])) {
                start--;
            }
            int orphanCount = end - start;
            int depthAtOrphans = start + 1 >= 0 && start + 1 < lines.length
                    ? depthBefore[start + 1] : 0;
            String lastOrphan = end >= 0 ? lines[end].trim() : "";
            // 末行仍是 "},"：语句级非法拖尾逗号，才视为截断残留（避免误伤正常嵌套对象的 "}," + "}"）
            boolean trailingCommaClose = "},".equals(lastOrphan) || "}),".equals(lastOrphan);
            if (orphanCount >= 1 && depthAtOrphans > 0 && trailingCommaClose && start >= 0) {
                // 回滚已写入的孤立闭合与空行
                while (!out.isEmpty()) {
                    String last = out.get(out.size() - 1).trim();
                    if (last.isEmpty() || isOrphanBraceOnlyLine(out.get(out.size() - 1))) {
                        out.remove(out.size() - 1);
                        continue;
                    }
                    break;
                }
                // 饼图 return 被截断时补最小 series，避免空 option
                if (shouldCompleteTruncatedPieReturn(lines, start)) {
                    int returnBodyDepth = findNearestReturnBodyDepth(lines, start, depthBefore);
                    if (returnBodyDepth < 1) {
                        returnBodyDepth = Math.max(1, depthAtOrphans - 1);
                    }
                    // 先闭合嵌套对象（如 tooltip），再在 return 同级写 series
                    for (int d = depthAtOrphans; d > returnBodyDepth; d--) {
                        out.add("  ".repeat(Math.max(0, d - 1)) + "},");
                    }
                    out.add("  ".repeat(returnBodyDepth)
                            + "series: [{ type: 'pie', radius: ['45%', '70%'], data: pieData }]");
                    for (int k = 0; k < returnBodyDepth; k++) {
                        int indentUnits = Math.max(0, returnBodyDepth - 1 - k);
                        String ind = "  ".repeat(indentUnits);
                        boolean withSemi = (k == 0) || (k == returnBodyDepth - 1);
                        out.add(ind + (withSemi ? "};" : "}"));
                    }
                } else {
                    for (int k = 0; k < depthAtOrphans; k++) {
                        int indentUnits = Math.max(0, depthAtOrphans - 1 - k);
                        String ind = "  ".repeat(indentUnits);
                        boolean withSemi = (k == 0) || (k == depthAtOrphans - 1);
                        out.add(ind + (withSemi ? "};" : "}"));
                    }
                }
                changed = true;
            }
            out.add(lines[i]);
        }
        return changed ? String.join("\n", out) : script;
    }

    /**
     * 向上查找最近的 {@code return {} 体深度（属性所在层）。
     */
    private static int findNearestReturnBodyDepth(String[] lines, int fromInclusive, int[] depthBefore) {
        if (lines == null || depthBefore == null || fromInclusive < 0) {
            return -1;
        }
        for (int i = Math.min(fromInclusive, lines.length - 1); i >= 0; i--) {
            String t = lines[i] == null ? "" : lines[i].trim();
            if (t.equals("return {") || t.startsWith("return {")) {
                return applyLineBraceDelta(lines[i], depthBefore[i], null);
            }
        }
        return -1;
    }

    /**
     * 修复 {@code tooltip: { ... formatter } 未闭合就出现 {@code series:} 的残缺结构，
     * 避免 Vite {@code Unexpected token, expected ","}。
     */
    public static String repairUnclosedTooltipBeforeSeries(String script) {
        if (StringUtils.isEmpty(script)
                || !script.contains("tooltip")
                || !script.contains("series:")) {
            return script;
        }
        String[] lines = script.split("\\R", -1);
        List<String> out = new ArrayList<>(lines.length + 4);
        boolean changed = false;
        boolean inTooltip = false;
        String tooltipIndent = "";
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line == null ? "" : line.trim();
            if (trimmed.startsWith("tooltip:") && trimmed.contains("{")) {
                // 单行 tooltip: { ... } 不进入未闭合状态
                int open = 0;
                int close = 0;
                for (int c = 0; c < trimmed.length(); c++) {
                    char ch = trimmed.charAt(c);
                    if (ch == '{') {
                        open++;
                    } else if (ch == '}') {
                        close++;
                    }
                }
                if (open > close) {
                    inTooltip = true;
                    tooltipIndent = leadingIndent(line);
                }
            } else if (inTooltip && isOrphanBraceOnlyLine(line)) {
                inTooltip = false;
            } else if (inTooltip && trimmed.startsWith("series:")) {
                out.add(tooltipIndent + "},");
                inTooltip = false;
                changed = true;
            }
            out.add(line);
        }
        return changed ? String.join("\n", out) : script;
    }

    private static boolean isOrphanBraceOnlyLine(String line) {
        if (line == null) {
            return false;
        }
        String t = line.trim();
        return "},".equals(t) || "}".equals(t) || "};".equals(t)
                || ");".equals(t) || "})".equals(t) || "}),".equals(t);
    }

    private static boolean isTopLevelDeclLine(String line) {
        if (line == null) {
            return false;
        }
        String t = line.trim();
        return t.startsWith("const ") || t.startsWith("let ") || t.startsWith("var ")
                || t.startsWith("function ") || t.startsWith("async function ")
                || t.startsWith("defineExpose(") || t.startsWith("defineProps(")
                || t.startsWith("defineEmits(");
    }

    /** 截断点上方有 pieData 与 return {/tooltip，且未写 series 时补最小饼图 series。 */
    private static boolean shouldCompleteTruncatedPieReturn(String[] lines, int lastRealLine) {
        boolean hasPieData = false;
        boolean hasReturnOpen = false;
        boolean hasTooltip = false;
        boolean hasSeries = false;
        int from = Math.max(0, lastRealLine - 40);
        for (int i = from; i <= lastRealLine; i++) {
            String t = lines[i];
            if (t.contains("pieData")) {
                hasPieData = true;
            }
            if (t.trim().startsWith("return {") || t.trim().equals("return {")) {
                hasReturnOpen = true;
            }
            if (t.contains("tooltip")) {
                hasTooltip = true;
            }
            if (t.contains("series:")) {
                hasSeries = true;
            }
        }
        return hasPieData && hasReturnOpen && hasTooltip && !hasSeries;
    }

    /**
     * 检测对象字面量内误写入语句（如 {@code fetchData();}），将导致 Vite Unexpected token, expected ","。
     */
    public static String detectStatementIntrudingObjectLiterals(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        int idx = findStatementIntrudingObjectLiteral(script);
        if (idx < 0) {
            return null;
        }
        String[] lines = script.split("\\R", -1);
        String line = lines[idx].trim();
        return "对象字面量内误写入语句（" + truncateForMsg(line, 60)
                + "），将导致 Vite Unexpected token, expected \",\"";
    }

    /**
     * 修复对象赋值未闭合就写入语句的残缺结构：
     * {@code x = { ...x, stmt(); }} → {@code x = { ...x }; stmt();}
     */
    public static String repairStatementIntrudingObjectLiterals(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = script;
        boolean changed;
        do {
            changed = false;
            String[] lines = result.split("\\R", -1);
            int stmtLine = findStatementIntrudingObjectLiteral(result);
            if (stmtLine < 0) {
                break;
            }
            int openLine = findObjectAssignOpenLineAbove(lines, stmtLine);
            if (openLine < 0) {
                break;
            }
            String openIndent = leadingIndent(lines[openLine]);
            List<String> out = new ArrayList<>();
            for (int i = 0; i < lines.length; i++) {
                if (i == stmtLine) {
                    out.add(openIndent + "};");
                }
                out.add(lines[i]);
            }
            result = String.join("\n", out);
            changed = true;
        } while (changed);
        return result;
    }

    private static int findStatementIntrudingObjectLiteral(String script) {
        String[] lines = script.split("\\R", -1);
        int depth = 0;
        int objectOpenDepth = -1;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (objectOpenDepth < 0 && OBJECT_LITERAL_ASSIGN_OPEN_LINE.matcher(line).matches()) {
                // 进入对象赋值体；开口行的 { 计入 depth+1
                depth = applyLineBraceDelta(line, depth, null);
                objectOpenDepth = depth;
                continue;
            }
            if (objectOpenDepth < 0) {
                depth = applyLineBraceDelta(line, depth, null);
                continue;
            }
            if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                depth = applyLineBraceDelta(line, depth, null);
                if (depth < objectOpenDepth) {
                    objectOpenDepth = -1;
                }
                continue;
            }
            if (OBJECT_SPREAD_LINE.matcher(line).find() || isLikelyObjectPropertyLine(line)
                    || ORPHAN_OBJECT_SHORTHAND_LINE.matcher(line).matches()) {
                depth = applyLineBraceDelta(line, depth, null);
                if (depth < objectOpenDepth) {
                    objectOpenDepth = -1;
                }
                continue;
            }
            if (STATEMENT_CALL_LINE.matcher(line).matches()) {
                return i;
            }
            // 赋值语句侵入：foo.bar = ...（仍在对象体内）
            if (!ORPHAN_REACTIVE_TAIL_LINE.matcher(line).matches()
                    && depth >= objectOpenDepth && !trimmed.startsWith("}")
                    && trimmed.matches("[\\w$.]+\\s*=\\s*.+") && !trimmed.contains(":")) {
                return i;
            }
            depth = applyLineBraceDelta(line, depth, null);
            if (depth < objectOpenDepth) {
                objectOpenDepth = -1;
            }
        }
        return -1;
    }

    private static int findObjectAssignOpenLineAbove(String[] lines, int stmtLine) {
        for (int i = stmtLine - 1; i >= 0; i--) {
            if (OBJECT_LITERAL_ASSIGN_OPEN_LINE.matcher(lines[i]).matches()) {
                return i;
            }
        }
        return -1;
    }

    private static String leadingIndent(String line) {
        if (line == null) {
            return "";
        }
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return line.substring(0, i);
    }

    private static String truncateForMsg(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "…";
    }

    private static boolean isLikelyObjectPropertyLine(String line) {
        if (StringUtils.isEmpty(line)) {
            return false;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
            return false;
        }
        if (trimmed.startsWith("case ") || trimmed.startsWith("default:")) {
            return false;
        }
        return ORPHAN_OBJECT_PROPERTY_LINE.matcher(line).matches();
    }

    private static void clearKeyMapsAboveDepth(Map<Integer, Map<String, Integer>> keyLineByDepth, int depth) {
        if (keyLineByDepth == null) {
            return;
        }
        keyLineByDepth.entrySet().removeIf(e -> e.getKey() > depth);
    }

    /** 逐字符更新花括号深度；每遇到 {@code }} 先清对应深度的属性键缓存（支持 {@code }, {} 同行）。 */
    private static int applyLineBraceDelta(String line, int depth,
            Map<Integer, Map<String, Integer>> keyLineByDepth) {
        if (StringUtils.isEmpty(line)) {
            return depth;
        }
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean escape = false;
        boolean inLineComment = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inLineComment) {
                continue;
            }
            if (escape) {
                escape = false;
                continue;
            }
            if (inSingle) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
            if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                inLineComment = true;
                continue;
            }
            if (c == '\'') {
                inSingle = true;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                continue;
            }
            if (c == '`') {
                inTemplate = true;
                continue;
            }
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth = Math.max(0, depth - 1);
                clearKeyMapsAboveDepth(keyLineByDepth, depth);
            }
        }
        return depth;
    }

    /** 统计一行中花括号增减（忽略字符串/模板/注释内字符）。 */
    static int countBraceDeltaIgnoringStrings(String line) {
        if (StringUtils.isEmpty(line)) {
            return 0;
        }
        int delta = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean escape = false;
        boolean inLineComment = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inLineComment) {
                continue;
            }
            if (escape) {
                escape = false;
                continue;
            }
            if (inSingle) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
            if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                inLineComment = true;
                continue;
            }
            if (c == '\'') {
                inSingle = true;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                continue;
            }
            if (c == '`') {
                inTemplate = true;
                continue;
            }
            if (c == '{') {
                delta++;
            } else if (c == '}') {
                delta--;
            }
        }
        return delta;
    }

    private static boolean isOrphanObjectPropertyLine(String line) {
        if (StringUtils.isEmpty(line)) {
            return false;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
            return false;
        }
        return ORPHAN_OBJECT_PROPERTY_LINE.matcher(line).matches()
                || ORPHAN_OBJECT_SHORTHAND_LINE.matcher(line).matches();
    }

    private static boolean isOrphanReactiveTailLine(String line) {
        return StringUtils.isNotEmpty(line) && ORPHAN_REACTIVE_TAIL_LINE.matcher(line).matches();
    }

    private static boolean previousLineOpensObjectLiteral(String prevLineTrimmed) {
        // 必须先于「=> { 函数块」排除：years.map(y => ({ 以 ({ 结尾，是隐式返回对象字面量。
        // 若先按 endsWith("{") + contains("=>") 判 false，嵌套 map 的属性行会被当成孤儿删光，
        // 留下 treeData.value = years.map(year => ({\n  }))\n})); 触发 Missing semicolon。
        if (prevLineTrimmed.endsWith("({") || prevLineTrimmed.endsWith("reactive({")) {
            return true;
        }
        if (prevLineTrimmed.endsWith("{")) {
            String s = prevLineTrimmed.trim();
            if (s.startsWith("if ") || s.startsWith("if(") || s.contains("} else if") || s.startsWith("else ")
                    || s.startsWith("else{")
                    || s.startsWith("for ") || s.startsWith("for(") || s.startsWith("while ") || s.startsWith("while(")
                    || s.startsWith("try ") || s.startsWith("try{") || s.contains("catch ") || s.contains("catch(")
                    || s.startsWith("finally ") || s.startsWith("finally{") || s.startsWith("switch ")
                    || s.startsWith("switch(")
                    || s.contains("=>") || s.startsWith("function ") || s.startsWith("function(")) {
                return false;
            }
            return true;
        }
        return isOrphanObjectPropertyLine(prevLineTrimmed);
    }

    private static boolean previousLineOpensArrayLiteral(String prevLineTrimmed) {
        return prevLineTrimmed.endsWith("[") || prevLineTrimmed.endsWith("([");
    }

    /** 沿属性链向上查找是否存在 {@code reactive({} / {@code {} / {@code [} 开口。 */
    private static boolean hasObjectLiteralOpeningAbove(String[] lines, int propertyLineIndex) {
        int idx = indexOfPreviousNonEmptyLine(lines, propertyLineIndex - 1);
        while (idx >= 0 && isOrphanObjectPropertyLine(lines[idx])) {
            idx = indexOfPreviousNonEmptyLine(lines, idx - 1);
        }
        if (idx < 0) {
            return false;
        }
        String trimmed = lines[idx].trim();
        if (previousLineOpensObjectLiteral(trimmed)) {
            return true;
        }
        // 简写属性也常见于数组字面量（如 [status, order]），不可当孤儿删掉
        return ORPHAN_OBJECT_SHORTHAND_LINE.matcher(lines[propertyLineIndex]).matches()
                && previousLineOpensArrayLiteral(trimmed);
    }

    private static int indexOfPreviousNonEmptyLine(String[] lines, int from) {
        for (int i = from; i >= 0; i--) {
            if (StringUtils.isNotEmpty(lines[i]) && !lines[i].trim().isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 未闭合且对象内首行为 const 时，返回应截断到的下标（开口行末尾），供剥离 AI 侧重复 reactive 使用。
     */
    public static int findUnclosedMalformedReactiveOpeningEnd(String script, int openBraceIndex) {
        if (!isMalformedFormReactiveAtOpenBrace(script, openBraceIndex)) {
            return -1;
        }
        if (findMatchingBraceEnd(script, openBraceIndex) >= 0) {
            return -1;
        }
        return indexOfLineEndExclusive(script, openBraceIndex);
    }

    /**
     * AI CUSTOM 区入口净化：修复畸形 form reactive，并移除 form/rules（由平台 CRUD 块注入）。
     */
    public static String sanitizeAiCustomScriptBody(String customBody) {
        if (StringUtils.isEmpty(customBody)) {
            return customBody;
        }
        String result = repairOrphanReactiveOpenings(customBody);
        result = repairOrphanObjectPropertyLines(result);
        result = stripAllReactiveDeclarationBlocks(result, "form");
        result = stripAllReactiveDeclarationBlocks(result, "rules");
        result = repairEchartsSeriesSyntax(result);
        return result;
    }

    /**
     * 静态校验前兜底：修复畸形 form reactive，并移除非平台块内的 form/rules 重复声明。
     */
    public static String sanitizeFormReactiveMergeSyntax(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        String result = repairOrphanReactiveOpenings(script);
        result = repairOrphanObjectPropertyLines(result);
        result = stripReactiveBlocksOutsidePlatformCrud(result, "form");
        result = stripReactiveBlocksOutsidePlatformCrud(result, "rules");
        result = repairEchartsSeriesSyntax(result);
        return result;
    }

    /**
     * 循环剥离 {@code const varName = reactive({...})}，直至不再匹配。
     */
    public static String stripAllReactiveDeclarationBlocks(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return script;
        }
        String result = script;
        while (true) {
            String next = stripReactiveDeclarationBlock(result, varName);
            if (next.equals(result)) {
                return result;
            }
            result = next;
        }
    }

    /**
     * 保留 {@link LowcodeSfcScriptContract#PLATFORM_CRUD_START} 块内
     * reactive，移除此外的同名声明。
     */
    public static String stripReactiveBlocksOutsidePlatformCrud(String script, String varName) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(varName)) {
            return script;
        }
        String startMarker = LowcodeSfcScriptContract.PLATFORM_CRUD_START;
        String endMarker = LowcodeSfcScriptContract.PLATFORM_CRUD_END;
        int platformStart = script.indexOf(startMarker);
        int platformEnd = script.indexOf(endMarker);
        if (platformStart < 0 || platformEnd <= platformStart) {
            return stripAllReactiveDeclarationBlocks(script, varName);
        }
        int platformEndExclusive = platformEnd + endMarker.length();
        String before = stripAllReactiveDeclarationBlocks(script.substring(0, platformStart), varName);
        String platform = script.substring(platformStart, platformEndExclusive);
        String after = stripAllReactiveDeclarationBlocks(script.substring(platformEndExclusive), varName);
        return before + platform + after;
    }

    private static String stripReactiveDeclarationBlock(String script, String varName) {
        Pattern pattern = Pattern.compile(
                "(?:^|[\\n\\r])\\s*(?:const|let|var)\\s+" + Pattern.quote(varName) + "\\s*=\\s*reactive\\s*\\(\\{",
                Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(script);
        if (!matcher.find()) {
            return script;
        }
        int start = matcher.start();
        int braceStart = script.indexOf('{', matcher.end() - 1);
        if (braceStart < 0) {
            return script;
        }
        int closeBrace = findMatchingBraceEnd(script, braceStart);
        if (closeBrace < 0) {
            int openingEnd = findUnclosedMalformedReactiveOpeningEnd(script, braceStart);
            if (openingEnd < 0) {
                return script;
            }
            return script.substring(0, start) + script.substring(openingEnd);
        }
        int removeEnd = closeBrace + 1;
        if (removeEnd < script.length() && script.charAt(removeEnd) == ')') {
            removeEnd++;
        }
        int semi = removeEnd < script.length() ? script.indexOf(';', removeEnd) : -1;
        if (semi >= 0) {
            removeEnd = semi + 1;
        }
        return script.substring(0, start) + script.substring(removeEnd);
    }

    private static String extractTopLevelConstLinesFromRegion(String script, int from, int toExclusive) {
        StringBuilder sb = new StringBuilder();
        int pos = from;
        while (pos < toExclusive) {
            int lineEnd = script.indexOf('\n', pos);
            if (lineEnd < 0 || lineEnd > toExclusive) {
                lineEnd = toExclusive;
            }
            String line = script.substring(pos, lineEnd);
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && TOP_LEVEL_CONST_LINE.matcher(line).find()) {
                sb.append(trimmed);
                if (!trimmed.endsWith(";")) {
                    sb.append(';');
                }
                sb.append('\n');
            }
            pos = lineEnd < script.length() ? lineEnd + 1 : lineEnd;
        }
        return sb.toString();
    }

    private static int computeReactiveDeclEndAfterBrace(String script, int closeBrace) {
        int removeEnd = closeBrace + 1;
        if (removeEnd < script.length() && script.charAt(removeEnd) == ')') {
            removeEnd++;
        }
        while (removeEnd < script.length() && Character.isWhitespace(script.charAt(removeEnd))) {
            removeEnd++;
        }
        if (removeEnd < script.length() && script.charAt(removeEnd) == ';') {
            removeEnd++;
        }
        while (removeEnd < script.length()
                && (script.charAt(removeEnd) == '\n' || script.charAt(removeEnd) == '\r')) {
            removeEnd++;
        }
        return removeEnd;
    }

    private static int computePlainObjectDeclEndAfterBrace(String script, int closeBrace) {
        int removeEnd = closeBrace + 1;
        while (removeEnd < script.length() && Character.isWhitespace(script.charAt(removeEnd))) {
            removeEnd++;
        }
        if (removeEnd < script.length() && script.charAt(removeEnd) == ';') {
            removeEnd++;
        }
        while (removeEnd < script.length()
                && (script.charAt(removeEnd) == '\n' || script.charAt(removeEnd) == '\r')) {
            removeEnd++;
        }
        return removeEnd;
    }

    /**
     * 在 script 标记（如 CUSTOM 区）之后注入片段；未找到标记时返回 null。
     */
    public static String injectAfterScriptMarker(String script, String marker, String snippet) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(marker) || StringUtils.isEmpty(snippet)) {
            return null;
        }
        int idx = script.indexOf(marker);
        if (idx < 0) {
            return null;
        }
        int insertAt = idx + marker.length();
        while (insertAt < script.length()
                && (script.charAt(insertAt) == '\n' || script.charAt(insertAt) == '\r')) {
            insertAt++;
        }
        String block = snippet.endsWith("\n") ? snippet : snippet + "\n";
        if (!block.startsWith("\n")) {
            block = "\n" + block;
        }
        return script.substring(0, insertAt) + block + script.substring(insertAt);
    }

    /**
     * 在 import 与 route/router 声明之后注入片段（无 CUSTOM 区时 tab ref 兜底插入点）。
     */
    public static String injectAfterImportAndRouteSetup(String script, String snippet) {
        if (StringUtils.isEmpty(script) || StringUtils.isEmpty(snippet)) {
            return script;
        }
        int insertAt = indexAfterImportAndRouteSetup(script);
        String block = snippet.endsWith("\n") ? snippet : snippet + "\n";
        return script.substring(0, insertAt) + block + script.substring(insertAt);
    }

    private static boolean nextNonEmptyLineIsTopLevelConst(String script, int from) {
        int pos = from;
        while (pos < script.length()) {
            int lineEnd = script.indexOf('\n', pos);
            if (lineEnd < 0) {
                lineEnd = script.length();
            }
            String line = script.substring(pos, lineEnd);
            if (line.trim().isEmpty()) {
                pos = lineEnd < script.length() ? lineEnd + 1 : lineEnd;
                continue;
            }
            return TOP_LEVEL_CONST_LINE.matcher(line).find();
        }
        return false;
    }

    private static int indexOfLineStart(String script, int pos) {
        int lineStart = script.lastIndexOf('\n', pos);
        return lineStart < 0 ? 0 : lineStart + 1;
    }

    private static int indexOfLineEndExclusive(String script, int pos) {
        int lineEnd = script.indexOf('\n', pos);
        return lineEnd < 0 ? script.length() : lineEnd + 1;
    }

    /**
     * 将 {@code const xxx = ...} 单行声明提升到 import/route 之后、首次引用之前，
     * 避免 injectMissingTemplateBindings 追加到 script 末尾触发 TDZ（如 watch(leftActiveTab)）。
     */
    public static String hoistLateConstDeclarationsBeforeFirstUse(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        script = repairOrphanFormReactiveOpenings(script);
        List<ConstDeclLine> decls = collectTdzConstDeclarations(script);
        if (decls.isEmpty()) {
            return script;
        }
        Map<String, ConstDeclLine> byName = new LinkedHashMap<>();
        for (ConstDeclLine decl : decls) {
            byName.put(decl.name, decl);
        }
        LinkedHashSet<String> hoistNames = new LinkedHashSet<>();
        for (ConstDeclLine decl : decls) {
            if (HOIST_TDZ_SKIP_NAMES.contains(decl.name)) {
                continue;
            }
            int firstUse = indexOfFirstBindingUseBefore(script, decl.name, decl.start);
            if (firstUse >= 0) {
                collectHoistWithDependencies(decl.name, byName, hoistNames, new HashSet<>());
            }
        }
        if (hoistNames.isEmpty()) {
            return script;
        }
        List<ConstDeclLine> toHoist = new ArrayList<>();
        for (String name : hoistNames) {
            ConstDeclLine decl = byName.get(name);
            if (decl != null) {
                toHoist.add(decl);
            }
        }
        sortHoistByDependency(toHoist);
        // 按源码位置从后往前删除
        List<ConstDeclLine> deleteOrder = new ArrayList<>(toHoist);
        deleteOrder.sort((a, b) -> Integer.compare(b.start, a.start));
        StringBuilder bodySb = new StringBuilder(script);
        for (ConstDeclLine decl : deleteOrder) {
            if (decl.start < 0 || decl.end < decl.start || decl.end > bodySb.length()) {
                continue;
            }
            bodySb.delete(decl.start, decl.end);
        }
        String body = bodySb.toString();
        StringBuilder hoisted = new StringBuilder();
        for (ConstDeclLine decl : toHoist) {
            hoisted.append(decl.text);
            if (!decl.text.endsWith("\n")) {
                hoisted.append('\n');
            }
        }
        int insertAt = indexAfterImportAndRouteSetup(body);
        if (insertAt < 0 || insertAt > body.length()) {
            insertAt = 0;
        }
        return body.substring(0, insertAt) + hoisted + body.substring(insertAt);
    }

    /** 将声明及其 RHS 依赖的其他 const 一并纳入提升集合。 */
    private static void collectHoistWithDependencies(String name, Map<String, ConstDeclLine> byName,
            LinkedHashSet<String> hoistNames, Set<String> visiting) {
        if (StringUtils.isEmpty(name) || HOIST_TDZ_SKIP_NAMES.contains(name) || hoistNames.contains(name)) {
            return;
        }
        ConstDeclLine decl = byName.get(name);
        if (decl == null || !visiting.add(name)) {
            return;
        }
        for (ConstDeclLine other : byName.values()) {
            if (other.name.equals(name) || HOIST_TDZ_SKIP_NAMES.contains(other.name)) {
                continue;
            }
            if (declReferencesName(decl.text, other.name)) {
                collectHoistWithDependencies(other.name, byName, hoistNames, visiting);
            }
        }
        hoistNames.add(name);
        visiting.remove(name);
    }

    /**
     * 检测 {@code const xxx} 首次引用是否位于声明之前（会触发 TDZ）。
     */
    public static String detectConstUseBeforeDeclaration(String script) {
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        List<ConstDeclLine> decls = collectTdzConstDeclarations(script);
        for (ConstDeclLine decl : decls) {
            if (HOIST_TDZ_SKIP_NAMES.contains(decl.name)) {
                continue;
            }
            int firstUse = indexOfFirstBindingUseBefore(script, decl.name, decl.start);
            if (firstUse >= 0) {
                return "const " + decl.name + " 位于首次引用之后，会导致 Cannot access '" + decl.name
                        + "' before initialization";
            }
        }
        return null;
    }

    private static final class ConstDeclLine {
        private final String name;
        private final String text;
        private final int start;
        private final int end;

        private ConstDeclLine(String name, String text, int start, int end) {
            this.name = name;
            this.text = text;
            this.start = start;
            this.end = end;
        }
    }

    private static int indexAfterImportAndRouteSetup(String script) {
        Matcher matcher = IMPORT_LINE.matcher(script);
        int insertAt = 0;
        while (matcher.find()) {
            insertAt = matcher.end();
        }

        String sub = script.substring(insertAt);
        int offset = 0;
        boolean matched;
        do {
            matched = false;

            // 跳过可能存在的空白/换行
            int w = 0;
            while (offset + w < sub.length() && Character.isWhitespace(sub.charAt(offset + w))) {
                w++;
            }
            int currentOffset = offset + w;
            if (currentOffset >= sub.length()) {
                break;
            }

            // 1. 尝试匹配 const route = useRoute(); / const router = useRouter();
            Matcher mRoute = Pattern.compile(
                    "^const\\s+(route|router)\\s*=\\s*use(Route|Router)\\s*\\(\\s*\\)\\s*;?[\\t ]*(?://.*)?(?:\\r?\\n)?")
                    .matcher(sub.substring(currentOffset));
            if (mRoute.lookingAt()) {
                offset = currentOffset + mRoute.end();
                matched = true;
                continue;
            }

            // 2. 尝试匹配 const props = defineProps(...) 或 defineProps(...)
            Matcher mProps = Pattern.compile("^(?:const\\s+props\\s*=\\s*)?defineProps\\b")
                    .matcher(sub.substring(currentOffset));
            if (mProps.lookingAt()) {
                int openParen = sub.indexOf('(', currentOffset + mProps.end() - 1);
                if (openParen >= 0) {
                    int closeParen = findMatchingParenEnd(sub, openParen);
                    if (closeParen >= 0) {
                        int end = closeParen + 1;
                        if (end < sub.length() && sub.charAt(end) == ';') {
                            end++;
                        }
                        offset = end;
                        matched = true;
                        continue;
                    }
                }
            }

            // 3. 尝试匹配 const emit = defineEmits(...) 或 defineEmits(...)
            Matcher mEmits = Pattern.compile("^(?:const\\s+emit\\s*=\\s*)?defineEmits\\b")
                    .matcher(sub.substring(currentOffset));
            if (mEmits.lookingAt()) {
                int openParen = sub.indexOf('(', currentOffset + mEmits.end() - 1);
                if (openParen >= 0) {
                    int closeParen = findMatchingParenEnd(sub, openParen);
                    if (closeParen >= 0) {
                        int end = closeParen + 1;
                        if (end < sub.length() && sub.charAt(end) == ';') {
                            end++;
                        }
                        offset = end;
                        matched = true;
                        continue;
                    }
                }
            }
        } while (matched);

        return insertAt + offset;
    }

    private static List<ConstDeclLine> collectGeneralConstDecls(String script) {
        List<ConstDeclLine> decls = new ArrayList<>();
        if (StringUtils.isEmpty(script)) {
            return decls;
        }
        Map<String, ConstDeclLine> byName = new LinkedHashMap<>();

        Pattern vueRefPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*(?:shallowRef|shallowReactive|ref|reactive|computed)\\s*\\(",
                Pattern.MULTILINE);
        Matcher matcher = vueRefPattern.matcher(script);
        while (matcher.find()) {
            String name = matcher.group(1);
            int blockStart = indexOfLineStart(script, matcher.start());
            if (!isTopLevelCodePosition(script, blockStart)) {
                continue;
            }
            int parenStart = script.indexOf('(', matcher.start());
            if (parenStart < 0) {
                continue;
            }
            int closeParen = findMatchingParenEnd(script, parenStart);
            if (closeParen < 0) {
                continue;
            }
            int end = endOfConstStatement(script, closeParen + 1);
            addConstDeclIfAbsent(byName, name, script.substring(blockStart, end), blockStart, end);
        }

        // 收集有花括号的箭头函数声明，如 const handleQuickCreate = () => { ... }
        Pattern fnPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*(async\\s*)?\\([^)]*\\)\\s*=>\\s*\\{",
                Pattern.MULTILINE);
        Matcher fnMatcher = fnPattern.matcher(script);
        while (fnMatcher.find()) {
            String name = fnMatcher.group(1);
            int blockStart = indexOfLineStart(script, fnMatcher.start());
            if (!isTopLevelCodePosition(script, blockStart)) {
                continue;
            }
            int openBrace = fnMatcher.end() - 1;
            int closeBrace = findMatchingBraceEnd(script, openBrace);
            if (closeBrace < 0) {
                continue;
            }
            int end = endOfConstStatement(script, closeBrace + 1);
            addConstDeclIfAbsent(byName, name, script.substring(blockStart, end), blockStart, end);
        }

        // 普通对象字面量：const queryFilters = { ... }
        Pattern objectPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*\\{",
                Pattern.MULTILINE);
        Matcher objectMatcher = objectPattern.matcher(script);
        while (objectMatcher.find()) {
            String name = objectMatcher.group(1);
            int blockStart = indexOfLineStart(script, objectMatcher.start());
            if (!isTopLevelCodePosition(script, blockStart)) {
                continue;
            }
            int openBrace = script.indexOf('{', objectMatcher.start());
            if (openBrace < 0) {
                continue;
            }
            int closeBrace = findMatchingBraceEnd(script, openBrace);
            if (closeBrace < 0) {
                continue;
            }
            int end = endOfConstStatement(script, closeBrace + 1);
            addConstDeclIfAbsent(byName, name, script.substring(blockStart, end), blockStart, end);
        }

        // 数组字面量：const columns = [ ... ]
        Pattern arrayPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*\\[",
                Pattern.MULTILINE);
        Matcher arrayMatcher = arrayPattern.matcher(script);
        while (arrayMatcher.find()) {
            String name = arrayMatcher.group(1);
            int blockStart = indexOfLineStart(script, arrayMatcher.start());
            if (!isTopLevelCodePosition(script, blockStart)) {
                continue;
            }
            int openBracket = script.indexOf('[', arrayMatcher.start());
            if (openBracket < 0) {
                continue;
            }
            int closeBracket = findMatchingBracketEnd(script, openBracket);
            if (closeBracket < 0) {
                continue;
            }
            int end = endOfConstStatement(script, closeBracket + 1);
            addConstDeclIfAbsent(byName, name, script.substring(blockStart, end), blockStart, end);
        }

        // 兜底：任意 const name = ...（覆盖 Object.assign / 三元 / 标识符赋值等）
        Pattern anyConstPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=",
                Pattern.MULTILINE);
        Matcher anyMatcher = anyConstPattern.matcher(script);
        while (anyMatcher.find()) {
            String name = anyMatcher.group(1);
            if (HOIST_TDZ_SKIP_NAMES.contains(name) || byName.containsKey(name)) {
                continue;
            }
            int blockStart = indexOfLineStart(script, anyMatcher.start());
            if (!isTopLevelCodePosition(script, blockStart)) {
                continue;
            }
            int end = resolveGeneralConstDeclEnd(script, anyMatcher.end());
            if (end < 0 || end <= blockStart) {
                continue;
            }
            addConstDeclIfAbsent(byName, name, script.substring(blockStart, end), blockStart, end);
        }

        decls.addAll(byName.values());
        return decls;
    }

    /**
     * 从 {@code =} 之后解析到语句结束（顶层分号，或括号平衡后的换行 ASI）。
     */
    private static int resolveGeneralConstDeclEnd(String script, int afterEquals) {
        if (StringUtils.isEmpty(script) || afterEquals < 0 || afterEquals >= script.length()) {
            return -1;
        }
        int i = afterEquals;
        while (i < script.length() && Character.isWhitespace(script.charAt(i)) && script.charAt(i) != '\n'
                && script.charAt(i) != '\r') {
            i++;
        }
        if (i >= script.length()) {
            return -1;
        }
        int paren = 0;
        int brace = 0;
        int bracket = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean escape = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        boolean seenValue = false;
        for (; i < script.length(); i++) {
            char c = script.charAt(i);
            char next = i + 1 < script.length() ? script.charAt(i + 1) : '\0';
            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                    if (seenValue && paren == 0 && brace == 0 && bracket == 0) {
                        return endOfConstStatement(script, i);
                    }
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
            if (escape) {
                escape = false;
                continue;
            }
            if (inSingle) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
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
            if (c == '\'') {
                inSingle = true;
                seenValue = true;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                seenValue = true;
                continue;
            }
            if (c == '`') {
                inTemplate = true;
                seenValue = true;
                continue;
            }
            if (c == '(') {
                paren++;
                seenValue = true;
                continue;
            }
            if (c == ')') {
                paren = Math.max(0, paren - 1);
                continue;
            }
            if (c == '{') {
                brace++;
                seenValue = true;
                continue;
            }
            if (c == '}') {
                brace = Math.max(0, brace - 1);
                continue;
            }
            if (c == '[') {
                bracket++;
                seenValue = true;
                continue;
            }
            if (c == ']') {
                bracket = Math.max(0, bracket - 1);
                continue;
            }
            if (c == ';' && paren == 0 && brace == 0 && bracket == 0) {
                return endOfConstStatement(script, i + 1);
            }
            if ((c == '\n' || c == '\r') && seenValue && paren == 0 && brace == 0 && bracket == 0) {
                return endOfConstStatement(script, i);
            }
            if (!Character.isWhitespace(c)) {
                seenValue = true;
            }
        }
        return seenValue ? script.length() : -1;
    }

    private static void addConstDeclIfAbsent(Map<String, ConstDeclLine> byName, String name, String text,
            int start, int end) {
        byName.putIfAbsent(name, new ConstDeclLine(name, text, start, end));
    }

    private static int endOfConstStatement(String script, int afterTokenEnd) {
        int end = afterTokenEnd;
        if (end < script.length() && script.charAt(end) == ';') {
            end++;
        }
        while (end < script.length() && (script.charAt(end) == ' ' || script.charAt(end) == '\t')) {
            end++;
        }
        while (end < script.length() && (script.charAt(end) == '\n' || script.charAt(end) == '\r')) {
            end++;
        }
        return end;
    }

    private static int findMatchingBracketEnd(String text, int openBracketIndex) {
        if (text == null || openBracketIndex < 0 || openBracketIndex >= text.length()
                || text.charAt(openBracketIndex) != '[') {
            return -1;
        }
        int depth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean escape = false;
        for (int i = openBracketIndex; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (inSingle) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inDouble) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inTemplate) {
                if (c == '\\') {
                    escape = true;
                } else if (c == '`') {
                    inTemplate = false;
                }
                continue;
            }
            if (c == '\'') {
                inSingle = true;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                continue;
            }
            if (c == '`') {
                inTemplate = true;
                continue;
            }
            if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** 被提升的声明按依赖排序：若 A 初始化体引用 B，则 B 排在 A 前。 */
    private static void sortHoistByDependency(List<ConstDeclLine> toHoist) {
        if (toHoist.size() <= 1) {
            return;
        }
        toHoist.sort((a, b) -> Integer.compare(a.start, b.start));
        // 循环依赖时 bubble sort 会来回交换导致死循环，限制轮次后保留源码顺序兜底
        int maxPasses = toHoist.size() * toHoist.size();
        for (int pass = 0; pass < maxPasses; pass++) {
            boolean swapped = false;
            for (int i = 0; i < toHoist.size() - 1; i++) {
                ConstDeclLine left = toHoist.get(i);
                ConstDeclLine right = toHoist.get(i + 1);
                if (declReferencesName(left.text, right.name)) {
                    toHoist.set(i, right);
                    toHoist.set(i + 1, left);
                    swapped = true;
                }
            }
            if (!swapped) {
                return;
            }
        }
    }

    private static boolean declReferencesName(String declText, String name) {
        if (StringUtils.isEmpty(declText) || StringUtils.isEmpty(name) || HOIST_TDZ_SKIP_NAMES.contains(name)) {
            return false;
        }
        return Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(declText).find();
    }

    /**
     * TDZ 检测/hoist 用：收集所有的 ref/reactive/computed 声明（包括多行和单行）。
     */
    private static List<ConstDeclLine> collectTdzConstDeclarations(String script) {
        List<ConstDeclLine> decls = collectGeneralConstDecls(script);
        Map<String, ConstDeclLine> byName = new LinkedHashMap<>();
        for (ConstDeclLine decl : decls) {
            byName.put(decl.name, decl);
        }
        return new ArrayList<>(byName.values());
    }

    private static int indexOfFirstBindingUseBefore(String script, String name, int declStart) {
        Pattern use = Pattern.compile("\\b" + Pattern.quote(name) + "\\b");
        Matcher matcher = use.matcher(script);
        while (matcher.find()) {
            int pos = matcher.start();
            if (pos >= declStart) {
                break;
            }
            if (isInsideImportLine(script, pos) || isOnConstDeclLineForName(script, pos, name)
                    || isInsideCommentLine(script, pos) || isObjectPropertyKeyAt(script, pos, name)
                    || isInsideConstArrowFunctionBody(script, pos)) {
                continue;
            }
            return pos;
        }
        return -1;
    }

    /** script setup 顶层（花括号深度为 0）。 */
    private static boolean isTopLevelCodePosition(String script, int pos) {
        return braceDepthAt(script, pos) == 0;
    }

    /**
     * 引用落在 {@code const fn = () => { ... }} 函数体内时，调用方尚未执行，不构成 TDZ。
     */
    private static boolean isInsideConstArrowFunctionBody(String script, int pos) {
        if (StringUtils.isEmpty(script) || pos < 0 || pos >= script.length()) {
            return false;
        }
        Pattern fnPattern = Pattern.compile(
                "(?m)^[ \\t]*const\\s+([a-zA-Z_$][\\w$]*)\\s*=\\s*(async\\s*)?\\([^)]*\\)\\s*=>\\s*\\{",
                Pattern.MULTILINE);
        Matcher fnMatcher = fnPattern.matcher(script);
        while (fnMatcher.find()) {
            int openBrace = fnMatcher.end() - 1;
            int closeBrace = findMatchingBraceEnd(script, openBrace);
            if (closeBrace >= 0 && pos > openBrace && pos <= closeBrace) {
                return true;
            }
        }
        return false;
    }

    /** 对象属性键 {@code name:} 不是对绑定的引用，避免误报 TDZ。 */
    private static boolean isObjectPropertyKeyAt(String script, int pos, String name) {
        int after = pos + name.length();
        while (after < script.length() && Character.isWhitespace(script.charAt(after))) {
            after++;
        }
        return after < script.length() && script.charAt(after) == ':';
    }

    private static boolean isOnConstDeclLineForName(String script, int pos, String name) {
        int lineStart = script.lastIndexOf('\n', pos);
        lineStart = lineStart < 0 ? 0 : lineStart + 1;
        int lineEnd = script.indexOf('\n', pos);
        if (lineEnd < 0) {
            lineEnd = script.length();
        }
        String line = script.substring(lineStart, lineEnd).trim();
        return line.startsWith("const " + name + " ") || line.startsWith("const " + name + "=");
    }

    private static boolean isInsideImportLine(String script, int pos) {
        int lineStart = script.lastIndexOf('\n', pos);
        lineStart = lineStart < 0 ? 0 : lineStart + 1;
        int lineEnd = script.indexOf('\n', pos);
        if (lineEnd < 0) {
            lineEnd = script.length();
        }
        String line = script.substring(lineStart, lineEnd);
        return line.trim().startsWith("import ");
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

    /**
     * 修复 ECharts 配置中由于 AI 幻觉导致的 series: [ 缺失问题。
     * 匹配 ], 后跟换行、缩进、以及 { name: '...', type: 'bar'/'line'/'pie' 的非法结构。
     */
    public static String repairEchartsSeriesSyntax(String script) {
        if (StringUtils.isEmpty(script)) {
            return script;
        }
        Pattern pattern = Pattern.compile("],([ \\t]*)\\r?\\n([ \\t]*)\\{[ \\t]*(name|type|data)[ \\t]*:");
        Matcher matcher = pattern.matcher(script);
        StringBuffer sb = new StringBuffer();
        boolean found = false;
        while (matcher.find()) {
            found = true;
            String indent = matcher.group(2);
            String field = matcher.group(3);
            String replacement = "]," + matcher.group(1) + "\n" + indent + "series: [\n" + indent + "  {" + field + ":";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        if (found) {
            matcher.appendTail(sb);
            return sb.toString();
        }
        return script;
    }
}
