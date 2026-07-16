package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化：解析 AI 返回的 SEARCH/REPLACE 差异块，并应用到原源码。
 */
public final class PageOptimizePatchApplier {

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
     * 应用结果
     */
    public static final class ApplyResult {
        private final String source;
        private final int appliedCount;
        private final List<String> errors;

        public ApplyResult(String source, int appliedCount, List<String> errors) {
            this.source = source;
            this.appliedCount = appliedCount;
            this.errors = errors != null ? errors : Collections.emptyList();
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

        public boolean isSuccess() {
            return appliedCount > 0;
        }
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
        return s.trim();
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
        return patches;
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
     */
    public static ApplyResult apply(String originalSource, String aiOutput) {
        if (originalSource == null) {
            originalSource = "";
        }
        List<Patch> patches = parsePatches(aiOutput);
        if (patches.isEmpty()) {
            return new ApplyResult(originalSource, 0,
                    List.of(diagnoseParseFailure(aiOutput)));
        }
        String current = originalSource;
        int applied = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < patches.size(); i++) {
            Patch patch = patches.get(i);
            String find = patch.getFind();
            if (StringUtils.isEmpty(find)) {
                errors.add("第 " + (i + 1) + " 块 SEARCH 为空");
                continue;
            }
            if (find.equals(patch.getReplace())) {
                errors.add("第 " + (i + 1) + " 块 SEARCH 与 REPLACE 相同，跳过（无实际变化）");
                continue;
            }
            MatchLoc loc = locateFlexible(current, find);
            if (loc == null) {
                errors.add("第 " + (i + 1) + " 块 SEARCH 未在源码中匹配到（请确保与原文完全一致）");
                continue;
            }
            current = current.substring(0, loc.index)
                    + patch.getReplace()
                    + current.substring(loc.index + loc.matchedLength);
            applied++;
        }
        if (applied == 0) {
            return new ApplyResult(originalSource, 0, errors);
        }
        return new ApplyResult(current, applied, errors);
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
            return new MatchLoc(origIdx, matched.length());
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
                break;
            }
            if (sc == fc) {
                matched.append(sc);
                si++;
                fi++;
            } else {
                break;
            }
        }
        return matched.length() > 0 ? matched.toString() : find;
    }

    private static String normalizeNewlines(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n');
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
