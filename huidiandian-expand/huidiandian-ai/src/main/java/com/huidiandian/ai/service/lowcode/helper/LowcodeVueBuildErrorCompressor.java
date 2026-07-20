package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 将构建/静态校验错误压缩为可回灌摘要（借鉴 AI Code Mother ESLint 压缩思路）。
 * <p>
 * 上限：最多 10 条；单条过长截断；可选附带相关源码片段。
 */
public final class LowcodeVueBuildErrorCompressor {

    private static final int MAX_ERRORS = 10;
    private static final int MAX_LINE_LEN = 240;
    private static final int SNIPPET_RADIUS = 8;

    private static final Pattern LOC_PATTERN = Pattern.compile(
            "(?:^|[\\s(])(?:([^:\\s(]+\\.(?:vue|js|ts|jsx|tsx)):)?(\\d+)(?::(\\d+))?");
    /** Vite err.frame 行号，如 {@code 274|      code}（文件绝对行，优先于 script 相对 loc）。 */
    private static final Pattern FRAME_LINE_PATTERN = Pattern.compile("^(\\d+)\\|");

    private LowcodeVueBuildErrorCompressor() {
    }

    /**
     * 压缩错误文本，供 SSE 展示与 LLM 回灌。
     *
     * @param rawError 原始错误
     * @param vueCode  可选，用于截取相关片段
     */
    public static String compress(String rawError, String vueCode) {
        if (StringUtils.isEmpty(rawError)) {
            return "";
        }
        List<String> lines = splitErrorLines(rawError);
        StringBuilder sb = new StringBuilder();
        sb.append("【错误摘要（已压缩，最多 ").append(MAX_ERRORS).append(" 条）】\n");
        int count = 0;
        Integer firstLine = null;
        Integer frameLine = null;
        for (String line : lines) {
            if (StringUtils.isEmpty(line)) {
                continue;
            }
            String trimmed = truncate(line.trim(), MAX_LINE_LEN);
            sb.append(++count).append(". ").append(trimmed).append("\n");
            if (frameLine == null) {
                Matcher frame = FRAME_LINE_PATTERN.matcher(trimmed);
                if (frame.find()) {
                    try {
                        frameLine = Integer.parseInt(frame.group(1));
                    } catch (NumberFormatException ignored) {
                        // ignore
                    }
                }
            }
            if (firstLine == null) {
                firstLine = tryParseLineNumber(trimmed);
            }
            if (count >= MAX_ERRORS) {
                int remain = lines.size() - count;
                if (remain > 0) {
                    sb.append("... 另有 ").append(remain).append(" 条已省略\n");
                }
                break;
            }
        }
        // Vite (N:M) 常为 script 相对行；frame 的 N| 才是整文件绝对行，截取片段优先用后者
        Integer snippetLine = frameLine != null ? frameLine : firstLine;
        if (StringUtils.isNotEmpty(vueCode) && snippetLine != null && snippetLine > 0) {
            String snippet = extractSnippet(vueCode, snippetLine, SNIPPET_RADIUS);
            if (StringUtils.isNotEmpty(snippet)) {
                sb.append("\n【相关源码片段（约第 ").append(snippetLine).append(" 行附近）】\n");
                sb.append("```vue\n").append(snippet).append("\n```\n");
            }
        }
        sb.append("\n【修复指令】只修复上述错误，不要重写无关代码。\n");
        return sb.toString();
    }

    static List<String> splitErrorLines(String rawError) {
        List<String> result = new ArrayList<>();
        if (StringUtils.isEmpty(rawError)) {
            return result;
        }
        String normalized = rawError.replace("\r\n", "\n");
        for (String part : normalized.split("\\n")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            result.add(trimmed);
        }
        if (result.isEmpty()) {
            result.add(truncate(rawError.trim(), MAX_LINE_LEN));
        }
        return result;
    }

    static Integer tryParseLineNumber(String line) {
        if (StringUtils.isEmpty(line)) {
            return null;
        }
        // 优先解析 Vite frame 绝对行号： "274|      code..."
        Matcher frame = FRAME_LINE_PATTERN.matcher(line);
        if (frame.find()) {
            try {
                return Integer.parseInt(frame.group(1));
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        Matcher matcher = LOC_PATTERN.matcher(line);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(2));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    static String extractSnippet(String vueCode, int centerLine, int radius) {
        if (StringUtils.isEmpty(vueCode) || centerLine <= 0) {
            return "";
        }
        String[] lines = vueCode.replace("\r\n", "\n").split("\n", -1);
        int start = Math.max(1, centerLine - radius);
        int end = Math.min(lines.length, centerLine + radius);
        StringBuilder sb = new StringBuilder();
        for (int i = start; i <= end; i++) {
            sb.append(i).append("| ").append(lines[i - 1]).append("\n");
        }
        return sb.toString().trim();
    }

    private static String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "…";
    }
}
