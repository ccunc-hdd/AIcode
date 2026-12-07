package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化：解析 AI 返回的 SEARCH/REPLACE 差异块，并应用到原源码。
 */
public final class PageOptimizePatchApplier {

    /** SSE 事件类型：本轮每个 Patch 的结构化应用状态 */
    public static final String EVENT_PATCH_APPLY_STATUS = "patch_apply_status";

    /** SEARCH/REPLACE 摘要最大字符数（不含省略号） */
    static final int SUMMARY_MAX_CHARS = 96;

    /** 失败原因摘要最大字符数 */
    static final int REASON_MAX_CHARS = 200;
    /** 标准块：<<<<<<< SEARCH … ======= … >>>>>>> REPLACE */
    private static final Pattern PATCH_STANDARD = Pattern.compile(
            "<<<<<<<\\s*SEARCH\\s*\\n([\\s\\S]*?)\\n\\s*=======\\s*\\n([\\s\\S]*?)\\n\\s*>>>>>>>\\s*REPLACE\\b",
            Pattern.MULTILINE);

    /** 兼容：<<<<<<< 与 SEARCH 分行；REPLACE 可省略 */
    private static final Pattern PATCH_SPLIT_MARKER = Pattern.compile(
            "<<<<<<<\\s*\\n\\s*SEARCH\\s*\\n([\\s\\S]*?)\\n\\s*=======\\s*\\n([\\s\\S]*?)\\n\\s*>>>>>>>\\s*(?:REPLACE)?\\b?",
            Pattern.MULTILINE);

    /** 兼容：REPLACE 可省略；定界符允许行尾无换行 */
    private static final Pattern PATCH_LOOSE = Pattern.compile(
            "<<<<<<<\\s*SEARCH\\s*\\r?\\n([\\s\\S]*?)\\r?\\n\\s*=======\\s*\\r?\\n([\\s\\S]*?)\\r?\\n\\s*>>>>>>>\\s*(?:REPLACE)?\\b",
            Pattern.MULTILINE);

    /** 兼容：仅一行 ======= 分隔、>>>>>>> 结尾可不带 REPLACE */
    private static final Pattern PATCH_TRAILING = Pattern.compile(
            "<<<<<<<\\s*SEARCH\\s*\\n([\\s\\S]*?)\\n\\s*=======\\s*\\n([\\s\\S]*?)\\n\\s*>>>>>>>\\s*(?:REPLACE)?\\s*$",
            Pattern.MULTILINE);

    private static final Pattern[] PATCH_PATTERNS = {
            PATCH_STANDARD, PATCH_SPLIT_MARKER, PATCH_LOOSE, PATCH_TRAILING
    };

    private PageOptimizePatchApplier() {
    }

    /**
     * 单条替换：find → replace
     */
    public static final class Patch {
        private final String find;
        private final String replace;

        public Patch(String find, String replace) {
            this.find = find != null ? find : "";
            this.replace = replace != null ? replace : "";
        }

        public String getFind() {
            return find;
        }

        public String getReplace() {
            return replace;
        }
    }

    /**
     * 单条 Patch 应用状态（供 SSE 看板；不含完整源码）。
     */
    public static final class PatchStatus {
        private final int index;
        private final boolean success;
        private final String searchSummary;
        private final String replaceSummary;
        private final String reason;

        public PatchStatus(int index, boolean success, String searchSummary, String replaceSummary, String reason) {
            this.index = index;
            this.success = success;
            this.searchSummary = searchSummary != null ? searchSummary : "";
            this.replaceSummary = replaceSummary != null ? replaceSummary : "";
            this.reason = reason;
        }

        public int getIndex() {
            return index;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getSearchSummary() {
            return searchSummary;
        }

        public String getReplaceSummary() {
            return replaceSummary;
        }

        public String getReason() {
            return reason;
        }
    }

    /**
     * 应用结果
     */
    public static final class ApplyResult {
        private final String source;
        private final int appliedCount;
        private final List<String> errors;
        private final List<PatchStatus> statuses;

        public ApplyResult(String source, int appliedCount, List<String> errors) {
            this(source, appliedCount, errors, Collections.emptyList());
        }

        public ApplyResult(String source, int appliedCount, List<String> errors, List<PatchStatus> statuses) {
            this.source = source;
            this.appliedCount = appliedCount;
            this.errors = errors != null ? errors : Collections.emptyList();
            this.statuses = statuses != null ? statuses : Collections.emptyList();
        }

        public String getSource() {
            return source;
        }

        public int getAppliedCount() {
            return appliedCount;
        }

        public List<String> getErrors() {
            return errors;
        }

        public List<PatchStatus> getStatuses() {
            return statuses;
        }

        public boolean isSuccess() {
            return appliedCount > 0;
        }
    }

    /**
     * 将应用结果转为 SSE payload（mode=patch），不含完整源码。
     */
    public static Map<String, Object> buildPatchStatusPayload(ApplyResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("mode", "patch");
        List<PatchStatus> statuses = result != null ? result.getStatuses() : Collections.emptyList();
        int successCount = 0;
        int failCount = 0;
        List<Map<String, Object>> items = new ArrayList<>(statuses.size());
        for (PatchStatus status : statuses) {
            if (status.isSuccess()) {
                successCount++;
            } else {
                failCount++;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("index", status.getIndex());
            item.put("success", status.isSuccess());
            item.put("searchSummary", status.getSearchSummary());
            item.put("replaceSummary", status.getReplaceSummary());
            if (StringUtils.isNotEmpty(status.getReason())) {
                item.put("reason", status.getReason());
            }
            items.add(item);
        }
        payload.put("total", statuses.size());
        payload.put("successCount", successCount);
        payload.put("failCount", failCount);
        payload.put("patches", items);
        if (statuses.isEmpty() && result != null && !result.getErrors().isEmpty()) {
            payload.put("parseError", safeSummary(result.getErrors().get(0), REASON_MAX_CHARS));
        }
        return payload;
    }

    /**
     * 整页 Vue 降级路径的 SSE payload：明确 mode=full_page，不伪造逐 Patch 成功。
     */
    public static Map<String, Object> buildFullPageStatusPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("mode", "full_page");
        payload.put("total", 0);
        payload.put("successCount", 0);
        payload.put("failCount", 0);
        payload.put("patches", Collections.emptyList());
        return payload;
    }

    /**
     * 安全短摘要：折叠空白、去除控制字符、截断。
     */
    public static String safeSummary(String text, int maxChars) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        int limit = maxChars > 0 ? maxChars : SUMMARY_MAX_CHARS;
        StringBuilder sb = new StringBuilder(Math.min(text.length(), limit + 8));
        boolean lastWasSpace = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\r' || c == '\n' || c == '\t' || c == ' ' || c == '\u00A0' || c == '\u3000') {
                if (!lastWasSpace && sb.length() > 0) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
                continue;
            }
            if (c < 32) {
                continue;
            }
            sb.append(c);
            lastWasSpace = false;
            if (sb.length() > limit) {
                break;
            }
        }
        String out = sb.toString().trim();
        if (out.length() <= limit) {
            return out;
        }
        return out.substring(0, limit) + "…";
    }

    /**
     * 检测文本中是否残留 SEARCH/REPLACE 定界符（常见于畸形多块补丁被写入源码）。
     */
    public static boolean containsPatchMarkers(String text) {
        if (StringUtils.isEmpty(text)) {
            return false;
        }
        return text.contains("<<<<<<<") || text.contains(">>>>>>>");
    }

    /**
     * 规范化模型输出中的补丁定界符，便于匹配常见变体。
     */
    public static String normalizeAiPatchOutput(String aiOutput) {
        if (aiOutput == null) {
            return "";
        }
        String s = aiOutput.replace("\r\n", "\n").replace('\r', '\n');
        s = s.replace("&lt;", "<").replace("&gt;", ">");
        s = s.replace('＜', '<').replace('＞', '>');
        // 去掉包围整个补丁的无关说明行中的全角空格干扰
        s = s.replace('\u00A0', ' ').replace('\u3000', ' ');
        // 去掉包裹补丁的 markdown 围栏（仅独立成行的 ```）
        s = s.replaceAll("(?m)^```[a-zA-Z0-9_-]*\\s*\\n?", "");
        s = s.replaceAll("(?m)^```\\s*\\n?", "");
        // <<<<<<<\nSEARCH → <<<<<<< SEARCH；>>>>>>> \n REPLACE 同理
        s = s.replaceAll("<<<<<<<\\s*\\n\\s*SEARCH\\b", "<<<<<<< SEARCH");
        s = s.replaceAll(">>>>>>>\\s*\\n\\s*REPLACE\\b", ">>>>>>> REPLACE");
        // 误写成 <<<<<<<SEARCH（无空格）
        s = s.replaceAll("<<<<<<<SEARCH\\b", "<<<<<<< SEARCH");
        s = s.replaceAll(">>>>>>>REPLACE\\b", ">>>>>>> REPLACE");
        // AI 常把 SEARCH 与首行源码写在同一行：<<<<<<< SEARCH <div>... → 强制换行（仅空格/Tab，不含换行）
        s = s.replaceAll("<<<<<<<\\s*SEARCH[ \\t]+(\\S)", "<<<<<<< SEARCH\n$1");
        s = ungluePatchDelimiters(s);
        s = insertMissingReplaceDelimiters(s);
        return s.trim();
    }

    /**
     * 拆开粘在同一行的多块定界符（如 {@code >>>>>>> REPLACE <<<<<<< SEARCH}）。
     */
    private static String ungluePatchDelimiters(String s) {
        if (StringUtils.isEmpty(s)) {
            return s;
        }
        // >>>>>>> REPLACE <<<<<<< SEARCH → 两行
        s = s.replaceAll(">>>>>>>\\s*REPLACE[ \\t]*<<<<<<<\\s*SEARCH\\b", ">>>>>>> REPLACE\n<<<<<<< SEARCH");
        // ======= >>>>>>> REPLACE <<<<<<< SEARCH（空 REPLACE 后直接接下一块）
        s = s.replaceAll("=======\\s*>>>>>>>\\s*REPLACE[ \\t]*<<<<<<<\\s*SEARCH\\b",
                "=======\n>>>>>>> REPLACE\n<<<<<<< SEARCH");
        // <<<<<<< SEARCH 紧贴源码（无空格）：<<<<<<< SEARCH<el-button / <<<<<<< SEARCH//
        s = s.replaceAll("<<<<<<<\\s*SEARCH(?=[</\\w])", "<<<<<<< SEARCH\n");
        return s;
    }

    /**
     * AI 输出多块补丁时，常漏写中间 {@code >>>>>>> REPLACE}，导致 REPLACE 段吞掉后续 SEARCH。
     * 在下一个 {@code <<<<<<< SEARCH} 出现前自动补全缺失的 REPLACE 定界符。
     */
    static String insertMissingReplaceDelimiters(String normalized) {
        if (StringUtils.isEmpty(normalized)) {
            return normalized;
        }
        String[] lines = normalized.split("\n", -1);
        StringBuilder out = new StringBuilder(normalized.length() + 64);
        boolean inReplace = false;
        for (String line : lines) {
            if (isSearchStartLine(line)) {
                if (inReplace) {
                    out.append(">>>>>>> REPLACE\n");
                    inReplace = false;
                }
                out.append(line).append('\n');
                continue;
            }
            if (isSeparatorLine(line)) {
                inReplace = true;
                out.append(line).append('\n');
                continue;
            }
            if (isReplaceEndLine(line)) {
                int embeddedSearch = indexOfEmbeddedSearchMarker(line);
                if (embeddedSearch > 0) {
                    String endPart = line.substring(0, embeddedSearch).trim();
                    if (StringUtils.isNotEmpty(endPart)) {
                        out.append(endPart).append('\n');
                    }
                    inReplace = false;
                    out.append(line.substring(embeddedSearch)).append('\n');
                    continue;
                }
                inReplace = false;
                out.append(line).append('\n');
                continue;
            }
            out.append(line).append('\n');
        }
        if (out.length() > 0 && out.charAt(out.length() - 1) == '\n' && !normalized.endsWith("\n")) {
            out.setLength(out.length() - 1);
        }
        return out.toString();
    }

    private static boolean isSearchStartLine(String line) {
        return line != null && line.trim().matches("<<<<<<<\\s*SEARCH\\b.*");
    }

    private static boolean isSeparatorLine(String line) {
        return line != null && "=======".equals(line.trim());
    }

    private static boolean isReplaceEndLine(String line) {
        return line != null && line.trim().matches(">>>>>>>\\s*(?:REPLACE)?\\b.*");
    }

    private static int indexOfEmbeddedSearchMarker(String text) {
        if (StringUtils.isEmpty(text)) {
            return -1;
        }
        Matcher matcher = Pattern.compile("<<<<<<<\\s*SEARCH\\b").matcher(text);
        return matcher.find() ? matcher.start() : -1;
    }

    /**
     * 从模型输出中解析 SEARCH/REPLACE 块。
     */
    public static List<Patch> parsePatches(String aiOutput) {
        List<Patch> patches = new ArrayList<>();
        if (StringUtils.isEmpty(aiOutput)) {
            return patches;
        }
        String normalized = normalizeAiPatchOutput(aiOutput);
        Set<String> seen = new LinkedHashSet<>();
        for (Pattern pattern : PATCH_PATTERNS) {
            Matcher matcher = pattern.matcher(normalized);
            while (matcher.find()) {
                String find = matcher.group(1);
                String replace = matcher.group(2) != null ? matcher.group(2) : "";
                // 去掉 SEARCH 末尾/REPLACE 被定界符吃掉前常见的多余首尾空行（保留缩进）
                String key = find + "\u0000" + replace;
                if (seen.add(key)) {
                    patches.add(new Patch(find, replace));
                }
            }
            if (!patches.isEmpty()) {
                break;
            }
        }
        // 兜底：定界符换行不规范（挤在同一行/被压平）时，按锚点位置切分
        if (patches.isEmpty()) {
            for (Patch patch : parseByAnchors(normalized)) {
                String key = patch.getFind() + "\u0000" + patch.getReplace();
                if (seen.add(key)) {
                    patches.add(patch);
                }
            }
        }
        return flattenPatchesWithEmbeddedMarkers(patches);
    }

    /**
     * 若某块 REPLACE 内仍嵌套 {@code <<<<<<< SEARCH}（定界符粘连未完全拆开），拆成多块再解析。
     */
    private static List<Patch> flattenPatchesWithEmbeddedMarkers(List<Patch> patches) {
        if (patches == null || patches.isEmpty()) {
            return patches != null ? patches : Collections.emptyList();
        }
        List<Patch> flat = new ArrayList<>();
        for (Patch patch : patches) {
            String replace = patch.getReplace();
            int embedded = indexOfEmbeddedSearchMarker(replace);
            if (embedded < 0) {
                flat.add(patch);
                continue;
            }
            String headReplace = stripLeadingReplaceMarker(replace.substring(0, embedded));
            flat.add(new Patch(patch.getFind(), headReplace));
            String tail = replace.substring(embedded);
            for (Patch nested : parsePatches(tail)) {
                flat.add(nested);
            }
        }
        return flat;
    }

    private static String stripLeadingReplaceMarker(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceFirst("^[ \\t\\n\\r]*>>>>>>>\\s*REPLACE[ \\t\\n\\r]*", "").trim();
    }

    /**
     * 锚点切分兜底解析：不要求定界符独占一行，按 {@code <<<<<<< SEARCH} → {@code =======}
     * → {@code >>>>>>>} 的位置切出 find/replace。用于标准正则全部失败的畸形输出。
     */
    private static List<Patch> parseByAnchors(String normalized) {
        List<Patch> patches = new ArrayList<>();
        if (StringUtils.isEmpty(normalized)) {
            return patches;
        }
        Matcher startMatcher = Pattern.compile("<<<<<<<\\s*SEARCH\\b").matcher(normalized);
        int from = 0;
        while (startMatcher.find(from)) {
            int contentStart = startMatcher.end();
            int sepIdx = normalized.indexOf("=======", contentStart);
            if (sepIdx < 0) {
                break;
            }
            int endIdx = normalized.indexOf(">>>>>>>", sepIdx + "=======".length());
            if (endIdx < 0) {
                break;
            }
            String find = stripDelimiterResidue(normalized.substring(contentStart, sepIdx));
            String replace = stripDelimiterResidue(
                    normalized.substring(sepIdx + "=======".length(), endIdx));
            if (StringUtils.isNotEmpty(find)) {
                patches.add(new Patch(find, replace));
            }
            int after = endIdx + ">>>>>>>".length();
            Matcher replaceWord = Pattern.compile("^[ \\t]*REPLACE\\b").matcher(normalized.substring(after));
            if (replaceWord.find()) {
                after += replaceWord.end();
            }
            from = after;
        }
        return patches;
    }

    /**
     * 去掉紧邻定界符的残留空白：保留内容行的缩进，只剥离首尾单个换行；
     * 若内容被压平为单行则直接 trim。
     */
    private static String stripDelimiterResidue(String content) {
        String r = content.replaceFirst("^[ \\t]*\\r?\\n", "");
        r = r.replaceFirst("\\r?\\n[ \\t]*$", "");
        if (!r.contains("\n")) {
            r = r.trim();
        }
        return r;
    }

    /**
     * 解析失败时给出可操作的诊断信息。
     */
    public static String diagnoseParseFailure(String aiOutput) {
        if (StringUtils.isEmpty(aiOutput)) {
            return "未解析到任何 <<<<<<< SEARCH / >>>>>>> REPLACE 差异块（AI 输出为空）";
        }
        String normalized = normalizeAiPatchOutput(aiOutput);
        boolean hasSearch = normalized.contains("<<<<<<< SEARCH") || normalized.contains("<<<<<<<");
        if (!hasSearch) {
            return "未解析到任何 <<<<<<< SEARCH / >>>>>>> REPLACE 差异块（输出中无 SEARCH 定界符）";
        }
        if (!normalized.contains("=======")) {
            return "未解析到完整差异块：已有 <<<<<<< SEARCH，但缺少 ======= 分隔行（可能输出被截断）";
        }
        if (!normalized.contains(">>>>>>>")) {
            return "未解析到完整差异块：已有 =======，但缺少 >>>>>>> REPLACE 结尾（可能输出被截断）";
        }
        return "未解析到任何 <<<<<<< SEARCH / >>>>>>> REPLACE 差异块（定界符格式异常，请确保 SEARCH/=======/>>>>>>> 各占独立一行）";
    }

    /**
     * 将差异块按顺序应用到源码。
     * 能匹配的块会应用；匹配失败的记入 errors，不回滚已成功的修改。
     * 每条 find 仅替换首次出现。
     * 同时产出逐条 {@link PatchStatus}（含安全短摘要），供前端看板使用。
     */
    public static ApplyResult apply(String originalSource, String aiOutput) {
        if (originalSource == null) {
            originalSource = "";
        }
        List<Patch> patches = parsePatches(aiOutput);
        if (patches.isEmpty()) {
            return new ApplyResult(originalSource, 0,
                    List.of(diagnoseParseFailure(aiOutput)), Collections.emptyList());
        }
        String current = originalSource;
        int applied = 0;
        List<String> errors = new ArrayList<>();
        List<PatchStatus> statuses = new ArrayList<>(patches.size());
        for (int i = 0; i < patches.size(); i++) {
            int index = i + 1;
            Patch patch = patches.get(i);
            String find = patch.getFind();
            String searchSummary = safeSummary(find, SUMMARY_MAX_CHARS);
            String replaceSummary = safeSummary(patch.getReplace(), SUMMARY_MAX_CHARS);
            if (StringUtils.isEmpty(find)) {
                String reason = "第 " + index + " 块 SEARCH 为空";
                errors.add(reason);
                statuses.add(new PatchStatus(index, false, searchSummary, replaceSummary, reason));
                continue;
            }
            if (find.equals(patch.getReplace())) {
                String reason = "第 " + index + " 块 SEARCH 与 REPLACE 相同，跳过（无实际变化）";
                errors.add(reason);
                statuses.add(new PatchStatus(index, false, searchSummary, replaceSummary,
                        safeSummary(reason, REASON_MAX_CHARS)));
                continue;
            }
            // AI 漏写中间 >>>>>>> REPLACE 时，REPLACE 会吞掉后续 <<<<<<< SEARCH，禁止写入源码
            if (containsPatchMarkers(patch.getReplace())) {
                String reason = "第 " + index + " 块 REPLACE 含 SEARCH/REPLACE 定界符（多块补丁格式异常），已跳过以防污染源码";
                errors.add(reason);
                statuses.add(new PatchStatus(index, false, searchSummary, replaceSummary,
                        safeSummary(reason, REASON_MAX_CHARS)));
                continue;
            }
            MatchLoc loc = locateFlexible(current, find);
            if (loc == null) {
                String fullDiag = diagnoseSearchMiss(current, find, i);
                errors.add(fullDiag);
                statuses.add(new PatchStatus(index, false, searchSummary, replaceSummary,
                        safeSummary(fullDiag, REASON_MAX_CHARS)));
                continue;
            }
            int replaceEnd = loc.index + loc.matchedLength;
            if (loc.index < 0 || loc.matchedLength < 0 || loc.index > current.length()
                    || replaceEnd > current.length()) {
                String reason = "第 " + index + " 块 SEARCH 命中范围越界（index="
                        + loc.index + ", length=" + loc.matchedLength
                        + ", sourceLen=" + current.length() + "），已跳过";
                errors.add(reason);
                statuses.add(new PatchStatus(index, false, searchSummary, replaceSummary,
                        safeSummary(reason, REASON_MAX_CHARS)));
                continue;
            }
            current = current.substring(0, loc.index)
                    + patch.getReplace()
                    + current.substring(replaceEnd);
            applied++;
            statuses.add(new PatchStatus(index, true, searchSummary, replaceSummary, null));
        }
        if (applied == 0) {
            return new ApplyResult(originalSource, 0, errors, statuses);
        }
        // 兜底：结果仍含定界符则整单回退，避免污染编辑器
        if (containsPatchMarkers(current) && !containsPatchMarkers(originalSource)) {
            errors.add("应用后源码仍含 SEARCH/REPLACE 定界符，已回退原文");
            return new ApplyResult(originalSource, 0, errors, statuses);
        }
        return new ApplyResult(current, applied, errors, statuses);
    }

    private static final class MatchLoc {
        private final int index;
        private final int matchedLength;

        private MatchLoc(int index, int matchedLength) {
            this.index = index;
            this.matchedLength = matchedLength;
        }
    }

    /**
     * 精确 → 统一换行 → 忽略行尾空白，三级匹配。
     */
    private static MatchLoc locateFlexible(String source, String find) {
        int idx = source.indexOf(find);
        if (idx >= 0) {
            return new MatchLoc(idx, find.length());
        }
        String normSource = normalizeNewlines(source);
        String normFind = normalizeNewlines(find);
        int normIdx = normSource.indexOf(normFind);
        if (normIdx >= 0) {
            int origIdx = mapNormalizedIndexToOriginal(source, normIdx);
            String matched = resolveMatchedSnippet(source, find, origIdx);
            if (!matched.isEmpty()) {
                return new MatchLoc(origIdx, matched.length());
            }
        }
        return locateIgnoreTrailingWhitespace(source, find);
    }

    /**
     * 按行比对时忽略行尾空格/Tab，定位原文中的实际片段长度。
     */
    private static MatchLoc locateIgnoreTrailingWhitespace(String source, String find) {
        String normSource = normalizeNewlines(source);
        String normFind = normalizeNewlines(find);
        String[] srcLines = normSource.split("\n", -1);
        String[] findLines = normFind.split("\n", -1);
        if (findLines.length == 0 || findLines.length > srcLines.length) {
            return null;
        }
        outer:
        for (int i = 0; i <= srcLines.length - findLines.length; i++) {
            for (int j = 0; j < findLines.length; j++) {
                if (!stripTrailingWs(srcLines[i + j]).equals(stripTrailingWs(findLines[j]))) {
                    continue outer;
                }
            }
            int start = lineStartIndexInNormalized(srcLines, i);
            int last = i + findLines.length - 1;
            int endExclusive = lineStartIndexInNormalized(srcLines, last) + srcLines[last].length();
            int matchedNormLen = endExclusive - start;
            int origIdx = mapNormalizedIndexToOriginal(source, start);
            String matched = resolveMatchedByNormLength(source, origIdx, matchedNormLen);
            if (matched.isEmpty()) {
                return null;
            }
            return new MatchLoc(origIdx, matched.length());
        }
        return null;
    }

    private static int lineStartIndexInNormalized(String[] lines, int lineIndex) {
        int idx = 0;
        for (int i = 0; i < lineIndex; i++) {
            idx += lines[i].length() + 1;
        }
        return idx;
    }

    private static String resolveMatchedByNormLength(String source, int origIdx, int normLen) {
        if (origIdx < 0 || origIdx > source.length() || normLen <= 0) {
            return "";
        }
        String fromIdx = source.substring(origIdx);
        StringBuilder matched = new StringBuilder();
        int ni = 0;
        int si = 0;
        while (ni < normLen && si < fromIdx.length()) {
            char sc = fromIdx.charAt(si);
            if (sc == '\r' && si + 1 < fromIdx.length() && fromIdx.charAt(si + 1) == '\n') {
                matched.append("\r\n");
                si += 2;
                ni += 1;
            } else {
                matched.append(sc);
                si++;
                ni++;
            }
        }
        // 未能覆盖完整规范化长度，视为匹配失败
        if (ni < normLen) {
            return "";
        }
        return matched.length() > 0 ? matched.toString() : "";
    }

    private static String stripTrailingWs(String line) {
        int end = line.length();
        while (end > 0) {
            char c = line.charAt(end - 1);
            if (c == ' ' || c == '\t') {
                end--;
            } else {
                break;
            }
        }
        return line.substring(0, end);
    }

    private static String resolveMatchedSnippet(String source, String find, int idx) {
        if (idx < 0 || idx > source.length()) {
            return "";
        }
        if (source.startsWith(find, idx)) {
            return find;
        }
        String normFind = normalizeNewlines(find);
        String fromIdx = source.substring(idx);
        StringBuilder matched = new StringBuilder();
        int fi = 0;
        int si = 0;
        while (fi < normFind.length() && si < fromIdx.length()) {
            char fc = normFind.charAt(fi);
            char sc = fromIdx.charAt(si);
            if (fc == '\n') {
                if (sc == '\r' && si + 1 < fromIdx.length() && fromIdx.charAt(si + 1) == '\n') {
                    matched.append("\r\n");
                    si += 2;
                    fi++;
                    continue;
                }
                if (sc == '\n') {
                    matched.append('\n');
                    si++;
                    fi++;
                    continue;
                }
                return "";
            }
            if (sc == fc) {
                matched.append(sc);
                si++;
                fi++;
            } else {
                return "";
            }
        }
        // 必须完整覆盖 SEARCH（规范化后），禁止用 find 长度回退导致越界
        if (fi < normFind.length()) {
            return "";
        }
        return matched.toString();
    }

    private static String normalizeNewlines(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    /**
     * SEARCH 未命中诊断：附带最近似源码片段（仅诊断，绝不自动模糊替换）。
     */
    static String diagnoseSearchMiss(String source, String find, int patchIndex) {
        StringBuilder sb = new StringBuilder();
        sb.append("第 ").append(patchIndex + 1).append(" 块 SEARCH 未在源码中匹配到");
        NearestSnippet nearest = findNearestSnippet(source, find);
        if (nearest != null && nearest.similarity >= 0.35) {
            sb.append("。最近似片段（相似度 ")
                    .append(Math.round(nearest.similarity * 100))
                    .append("%，约第 ")
                    .append(nearest.startLine)
                    .append(" 行，仅供诊断，未自动替换）：\n")
                    .append(nearest.snippet);
        } else {
            sb.append("（请确保与原文完全一致）");
        }
        return sb.toString();
    }

    /**
     * 在源码中按行窗口寻找与 SEARCH 最相似的片段。
     */
    static NearestSnippet findNearestSnippet(String source, String find) {
        if (StringUtils.isEmpty(source) || StringUtils.isEmpty(find)) {
            return null;
        }
        String[] srcLines = normalizeNewlines(source).split("\n", -1);
        String[] findLines = normalizeNewlines(find).split("\n", -1);
        // 去掉 SEARCH 尾部空行，避免稀释相似度
        int findLen = findLines.length;
        while (findLen > 0 && stripTrailingWs(findLines[findLen - 1]).isEmpty()) {
            findLen--;
        }
        if (findLen == 0 || findLen > srcLines.length) {
            return null;
        }
        int bestMatches = -1;
        int bestStart = 0;
        for (int i = 0; i <= srcLines.length - findLen; i++) {
            int matches = 0;
            for (int j = 0; j < findLen; j++) {
                if (stripTrailingWs(srcLines[i + j]).equals(stripTrailingWs(findLines[j]))) {
                    matches++;
                }
            }
            if (matches > bestMatches) {
                bestMatches = matches;
                bestStart = i;
            }
        }
        if (bestMatches < 0) {
            return null;
        }
        double similarity = (double) bestMatches / (double) findLen;
        StringBuilder snippet = new StringBuilder();
        int end = Math.min(srcLines.length, bestStart + findLen);
        for (int i = bestStart; i < end; i++) {
            snippet.append(i + 1).append("| ").append(srcLines[i]).append("\n");
        }
        return new NearestSnippet(bestStart + 1, similarity, snippet.toString().trim());
    }

    static final class NearestSnippet {
        final int startLine;
        final double similarity;
        final String snippet;

        NearestSnippet(int startLine, double similarity, String snippet) {
            this.startLine = startLine;
            this.similarity = similarity;
            this.snippet = snippet;
        }
    }

    private static int mapNormalizedIndexToOriginal(String original, int normIndex) {
        int oi = 0;
        int ni = 0;
        while (oi < original.length() && ni < normIndex) {
            char c = original.charAt(oi);
            if (c == '\r' && oi + 1 < original.length() && original.charAt(oi + 1) == '\n') {
                oi += 2;
                ni += 1;
            } else {
                oi++;
                ni++;
            }
        }
        return oi;
    }
}
