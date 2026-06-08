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
}
