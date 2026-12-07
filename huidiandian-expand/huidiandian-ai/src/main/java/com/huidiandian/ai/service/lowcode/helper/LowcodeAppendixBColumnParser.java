package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 从已渲染的步骤 1.1 Prompt 附录 B 段落解析物理列名，与 LLM 所见字段清单保持一致。
 */
public final class LowcodeAppendixBColumnParser {

    /** 附录 B 列名格式：申请人姓名[sqrxm,varchar] */
    private static final Pattern COLUMN_IN_BRACKETS = Pattern.compile("\\[([a-z][a-z0-9_]+)(?:,[^\\]]*)?\\]");

    private LowcodeAppendixBColumnParser() {
    }

    public static Set<String> parseColumnNames(String renderedPrompt) {
        Set<String> columns = new LinkedHashSet<>();
        if (StringUtils.isEmpty(renderedPrompt)) {
            return columns;
        }
        String section = extractAppendixBSection(renderedPrompt);
        if (StringUtils.isEmpty(section)) {
            return columns;
        }
        Matcher matcher = COLUMN_IN_BRACKETS.matcher(section);
        while (matcher.find()) {
            columns.add(matcher.group(1));
        }
        return columns;
    }

    private static String extractAppendixBSection(String prompt) {
        int start = indexOfAppendix(prompt, "附录 B");
        if (start < 0) {
            start = indexOfAppendix(prompt, "附录B");
        }
        if (start < 0) {
            return null;
        }
        int end = indexOfAppendix(prompt.substring(start + 1), "附录 C");
        if (end >= 0) {
            return prompt.substring(start, start + 1 + end);
        }
        return prompt.substring(start);
    }

    private static int indexOfAppendix(String text, String marker) {
        if (StringUtils.isEmpty(text)) {
            return -1;
        }
        return text.indexOf(marker);
    }
}
