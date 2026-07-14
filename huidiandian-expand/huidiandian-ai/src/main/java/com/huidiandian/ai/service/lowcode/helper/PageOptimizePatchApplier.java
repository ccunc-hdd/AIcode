package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化：解析 AI 返回的 SEARCH/REPLACE 差异块，并应用到原源码。
 */
public final class PageOptimizePatchApplier {

    private static final Pattern PATCH_BLOCK = Pattern.compile(
            "<<<<<<<\\s*SEARCH\\r?\\n([\\s\\S]*?)\\r?\\n=======\\r?\\n([\\s\\S]*?)\\r?\\n>>>>>>>\\s*REPLACE",
            Pattern.MULTILINE);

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
            return errors.isEmpty() && appliedCount > 0;
        }
    }

    /**
     * 从模型输出中解析 SEARCH/REPLACE 块。
     */
    public static List<Patch> parsePatches(String aiOutput) {
        List<Patch> patches = new ArrayList<>();
        if (StringUtils.isEmpty(aiOutput)) {
            return patches;
        }
        Matcher matcher = PATCH_BLOCK.matcher(aiOutput);
        while (matcher.find()) {
            patches.add(new Patch(matcher.group(1), matcher.group(2)));
        }
        return patches;
    }

    /**
     * 将差异块按顺序应用到源码；全部成功才返回新源码，任一失败则保持原文不变。
     * 每条 find 仅替换首次出现。
     */
    public static ApplyResult apply(String originalSource, String aiOutput) {
        if (originalSource == null) {
            originalSource = "";
        }
        List<Patch> patches = parsePatches(aiOutput);
        if (patches.isEmpty()) {
            return new ApplyResult(originalSource, 0,
                    List.of("未解析到任何 <<<<<<< SEARCH / >>>>>>> REPLACE 差异块"));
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
            int idx = indexOfFlexible(current, find);
            if (idx < 0) {
                errors.add("第 " + (i + 1) + " 块 SEARCH 未在源码中匹配到（请确保与原文完全一致）");
                continue;
            }
            String matched = resolveMatchedSnippet(current, find, idx);
            current = current.substring(0, idx) + patch.getReplace() + current.substring(idx + matched.length());
            applied++;
        }
        if (!errors.isEmpty()) {
            return new ApplyResult(originalSource, 0, errors);
        }
        return new ApplyResult(current, applied, Collections.emptyList());
    }

    /**
     * 先精确匹配；失败则在统一换行后匹配（保留原文件中的换行形态由 resolveMatchedSnippet 处理）。
     */
    private static int indexOfFlexible(String source, String find) {
        int idx = source.indexOf(find);
        if (idx >= 0) {
            return idx;
        }
        String normSource = normalizeNewlines(source);
        String normFind = normalizeNewlines(find);
        int normIdx = normSource.indexOf(normFind);
        if (normIdx < 0) {
            return -1;
        }
        // 映射回原始下标：按字符推进（换行已统一为 \n，大致等长；\r\n 场景用扫描）
        return mapNormalizedIndexToOriginal(source, normIdx);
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
