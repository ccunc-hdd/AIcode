package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.service.IAiSqlGenLogService;

/**
 * Golden SQL 检索与安全 few-shot 组装。
 * <p>
 * 仅注入人工审核 accepted 且方言/指纹精确匹配的样本；查询或脱敏失败时静默降级。
 */
@Component
public class GoldenSqlSelectorHelper {

    private static final Logger log = LoggerFactory.getLogger(GoldenSqlSelectorHelper.class);

    /** DB 候选查询上限，再在 Java 侧去重截断 */
    public static final int DB_CANDIDATE_LIMIT = 20;

    /** 注入 Prompt 的最大条数 */
    public static final int MAX_SAMPLES = 2;

    /** 单条脱敏后长度硬上限 */
    public static final int MAX_SINGLE_LENGTH = 800;

    /** 全部样本合计长度硬上限 */
    public static final int MAX_TOTAL_LENGTH = 1600;

    private static final Pattern LINE_COMMENT = Pattern.compile("(?m)--.*?$");
    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*[\\s\\S]*?\\*/");
    /** MySQL 可执行注释：拒绝，不可静默剥离后放行 */
    private static final Pattern MYSQL_EXECUTABLE_COMMENT = Pattern.compile("/\\*!\\d*[\\s\\S]*?\\*/");
    private static final Pattern NUMBER_LITERAL = Pattern.compile(
            "(?<![\\w.])\\d+(\\.\\d+)?([eE][+-]?\\d+)?(?![\\w.])");
    private static final Pattern HEX_LITERAL = Pattern.compile("(?i)0x[0-9a-f]+");
    private static final Pattern MULTI_SPACE = Pattern.compile(" +");
    private static final Pattern DANGEROUS_PLACEHOLDER = Pattern.compile(
            "(?i)#\\s*\\{|\\$\\s*\\{|\\$\\{|INTO\\s+(OUTFILE|DUMPFILE)|LOAD\\s+DATA|LOAD_FILE\\s*\\("
                    + "|SLEEP\\s*\\(|BENCHMARK\\s*\\(|\\bHANDLER\\b");
    /**
     * 语句级危险关键字（含 DELETE 任意形态；REPLACE 仅 REPLACE INTO，避免误伤 REPLACE()）。
     */
    private static final Pattern NON_SELECT_STATEMENT = Pattern.compile(
            "(?i)\\b(DELETE|INSERT|UPDATE|DROP|ALTER|CREATE|TRUNCATE|GRANT|REVOKE|CALL|PROCEDURE|FUNCTION|TRIGGER"
                    + "|REPLACE\\s+INTO|EXEC(UTE)?|MERGE|HANDLER)\\b");
    /**
     * WITH 后出现 DDL/DML/例程关键字一律拒绝（USER 排除 USER() 函数形态）。
     */
    private static final Pattern WITH_THEN_DANGEROUS = Pattern.compile(
            "(?i)^\\s*WITH\\b[\\s\\S]*\\b(CREATE|ALTER|DROP|GRANT|REVOKE|TRUNCATE|DELETE|UPDATE|INSERT|REPLACE"
                    + "|CALL|HANDLER|PROCEDURE|FUNCTION|TRIGGER|USER)\\b(?!\\s*\\()");
    private static final Pattern FENCE_TRIPLE_BACKTICK = Pattern.compile("```");
    private static final Pattern PROMPT_TAG = Pattern.compile(
            "(?i)</?\\s*(system|user|assistant|sql_block|field_mappings|prompt|instruction)[^>]*>");
    private static final Pattern CHAT_INJECTION = Pattern.compile(
            "(?i)<\\|im_start\\|>|<\\|im_end\\|>|\\[INST\\]|\\[/INST\\]|<<SYS>>|<</SYS>>|"
                    + "<\\|system\\|>|<\\|user\\|>|<\\|assistant\\|>");

    @Autowired
    private IAiSqlGenLogService aiSqlGenLogService;

    /**
     * 检索并脱敏最多 2 条 Golden SQL；失败返回空列表，不抛异常。
     */
    public List<String> selectSafeSamples(String tableName, String dbDialect, String schemaFingerprint) {
        List<String> empty = List.of();
        if (StringUtils.isEmpty(tableName) || StringUtils.isEmpty(dbDialect)
                || StringUtils.isEmpty(schemaFingerprint)) {
            return empty;
        }
        List<AiSqlGenLog> candidates;
        try {
            candidates = aiSqlGenLogService.selectAcceptedGoldenCandidates(
                    tableName, dbDialect, schemaFingerprint, DB_CANDIDATE_LIMIT);
        } catch (Exception e) {
            log.warn("Golden SQL 查询失败，静默降级: table={}, err={}", tableName, e.getMessage());
            return empty;
        }
        if (candidates == null || candidates.isEmpty()) {
            return empty;
        }
        return dedupeAndSanitize(candidates);
    }

    /**
     * 若有安全样本则追加只读参考节；无样本返回原 prompt。
     */
    public String appendGoldenSection(String prompt, List<String> samples) {
        if (StringUtils.isEmpty(prompt) || samples == null || samples.isEmpty()) {
            return prompt;
        }
        StringBuilder section = new StringBuilder();
        section.append("\n\n【Golden SQL 只读参考（非必须照抄）】\n");
        section.append("以下为历史人工审核通过的同类 SELECT 示例，最多 ")
                .append(MAX_SAMPLES)
                .append(" 条。仅作结构参考；你仍必须遵守附录 B 白名单与服务契约，")
                .append("生成结果必须通过现有白名单/契约/EXPLAIN 校验。禁止输出示例之外的 DDL/DML。\n");
        int idx = 1;
        for (String sample : samples) {
            if (StringUtils.isEmpty(sample)) {
                continue;
            }
            section.append("示例").append(idx).append(":\n");
            section.append(sample).append("\n");
            idx++;
        }
        return prompt + section;
    }

    /**
     * 对候选做门禁二次校验、SQL-only 脱敏、归一化去重，最多保留 {@link #MAX_SAMPLES} 条。
     */
    public List<String> dedupeAndSanitize(List<AiSqlGenLog> candidates) {
        List<String> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        int totalLen = 0;
        if (candidates == null) {
            return result;
        }
        for (AiSqlGenLog row : candidates) {
            if (row == null || StringUtils.isEmpty(row.getSqlText())) {
                continue;
            }
            if (!isEligibleGoldenCandidate(row)) {
                continue;
            }
            // 绝不注入 error_msg / fixed_sql 等非 sql_text 字段
            String sanitized = sanitizeForPrompt(row.getSqlText());
            if (sanitized == null) {
                continue;
            }
            String dedupeKey = normalizeForDedupe(sanitized);
            if (!seen.add(dedupeKey)) {
                continue;
            }
            if (totalLen + sanitized.length() > MAX_TOTAL_LENGTH) {
                break;
            }
            result.add(sanitized);
            totalLen += sanitized.length();
            if (result.size() >= MAX_SAMPLES) {
                break;
            }
        }
        return result;
    }

    /**
     * Java 侧二次门禁：不信任仅 Mapper 过滤。
     */
    static boolean isEligibleGoldenCandidate(AiSqlGenLog row) {
        if (row == null) {
            return false;
        }
        if (!AiSqlGenLog.REVIEW_ACCEPTED.equals(row.getReviewStatus())) {
            return false;
        }
        if (row.getFinalPass() == null || row.getFinalPass() != 1) {
            return false;
        }
        if (row.getRetryCount() == null || row.getRetryCount() > 1) {
            return false;
        }
        return StringUtils.isNotEmpty(row.getSchemaFingerprint());
    }

    /**
     * SQL-only 安全脱敏：仅 SELECT/WITH；拒可执行注释/DDL/DML/多语句/危险函数；常量脱敏；防提示注入。
     *
     * @return 可注入文本；拒绝时 null
     */
    public String sanitizeForPrompt(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return null;
        }
        String cleaned = normalizeUnicodeWhitespace(sql).trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        if (containsPromptInjection(cleaned)) {
            return null;
        }
        // MySQL 可执行注释必须拒绝，不得剥离后放行
        if (MYSQL_EXECUTABLE_COMMENT.matcher(cleaned).find()) {
            return null;
        }
        cleaned = stripNormalComments(cleaned);
        cleaned = MULTI_SPACE.matcher(normalizeUnicodeWhitespace(cleaned)).replaceAll(" ").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        // 剥离普通注释后重新检测危险构造与注入标记
        if (containsPromptInjection(cleaned) || MYSQL_EXECUTABLE_COMMENT.matcher(cleaned).find()) {
            return null;
        }
        String upper = cleaned.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("SELECT") && !upper.startsWith("WITH")) {
            return null;
        }
        // 关键字检测在「字符串占位」视图上执行，避免字面量内合法词误杀；解析失败则拒绝
        String forKeywordScan = blankStringLiterals(cleaned);
        if (forKeywordScan == null) {
            return null;
        }
        if (containsDangerousSql(forKeywordScan)) {
            return null;
        }
        // 多语句：中间分号（末尾分号允许；分号检测同样忽略字符串内）
        String noTrailSemi = forKeywordScan;
        while (noTrailSemi.endsWith(";")) {
            noTrailSemi = noTrailSemi.substring(0, noTrailSemi.length() - 1).trim();
        }
        if (noTrailSemi.contains(";")) {
            return null;
        }
        while (cleaned.endsWith(";")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        String masked = maskLiteralsSafely(cleaned);
        if (masked == null) {
            return null;
        }
        cleaned = MULTI_SPACE.matcher(masked).replaceAll(" ").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        // 脱敏后再次确认无危险残留 / 注入标记
        if (containsDangerousSql(cleaned) || containsPromptInjection(cleaned)) {
            return null;
        }
        if (cleaned.length() > MAX_SINGLE_LENGTH) {
            cleaned = cleaned.substring(0, MAX_SINGLE_LENGTH);
        }
        if (!isSafeFenceText(cleaned)) {
            return null;
        }
        return cleaned;
    }

    /**
     * 归一化键：用于去重（压缩空白 + 小写）。
     */
    public static String normalizeForDedupe(String sql) {
        if (sql == null) {
            return "";
        }
        return MULTI_SPACE.matcher(normalizeUnicodeWhitespace(sql).trim().toLowerCase(Locale.ROOT))
                .replaceAll(" ");
    }

    static boolean isSafeFenceText(String text) {
        if (text == null) {
            return false;
        }
        return !containsPromptInjection(text);
    }

    static boolean containsPromptInjection(String text) {
        if (text == null) {
            return true;
        }
        return FENCE_TRIPLE_BACKTICK.matcher(text).find()
                || PROMPT_TAG.matcher(text).find()
                || CHAT_INJECTION.matcher(text).find();
    }

    static boolean containsDangerousSql(String sql) {
        if (sql == null) {
            return true;
        }
        if (DANGEROUS_PLACEHOLDER.matcher(sql).find()) {
            return true;
        }
        if (NON_SELECT_STATEMENT.matcher(sql).find()) {
            return true;
        }
        return WITH_THEN_DANGEROUS.matcher(sql).find();
    }

    /**
     * 将 Unicode 空白（含 NBSP 等 SPACE_SEPARATOR）规范为普通空格，再做关键字匹配。
     */
    static String normalizeUnicodeWhitespace(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); ) {
            int cp = input.codePointAt(i);
            if (Character.isWhitespace(cp) || Character.getType(cp) == Character.SPACE_SEPARATOR) {
                sb.append(' ');
            } else {
                sb.appendCodePoint(cp);
            }
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    /**
     * 仅剥离普通行注释与块注释；不处理可执行注释（调用前已拒绝）。
     */
    private static String stripNormalComments(String sql) {
        String noBlock = BLOCK_COMMENT.matcher(sql).replaceAll(" ");
        return LINE_COMMENT.matcher(noBlock).replaceAll(" ");
    }

    /**
     * 将字符串字面量替换为空格占位，供关键字扫描；无法安全解析时返回 null。
     */
    static String blankStringLiterals(String sql) {
        return transformStringLiterals(sql, " ");
    }

    /**
     * 安全脱敏字符串/数字/十六进制；反斜杠转义无法安全闭合时返回 null。
     */
    static String maskLiteralsSafely(String sql) {
        String maskedStrings = transformStringLiterals(sql, "'?'");
        if (maskedStrings == null) {
            return null;
        }
        String masked = HEX_LITERAL.matcher(maskedStrings).replaceAll("0x0");
        return NUMBER_LITERAL.matcher(masked).replaceAll("0");
    }

    /**
     * 扫描并替换引号字符串；支持 '' 与反斜杠转义；无法安全闭合则 null。
     */
    private static String transformStringLiterals(String sql, String replacement) {
        if (sql == null) {
            return null;
        }
        StringBuilder out = new StringBuilder(sql.length());
        int i = 0;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            if (c == '\'' || c == '"') {
                char quote = c;
                int j = i + 1;
                boolean closed = false;
                while (j < sql.length()) {
                    char d = sql.charAt(j);
                    if (d == '\\') {
                        if (j + 1 >= sql.length()) {
                            return null;
                        }
                        j += 2;
                        continue;
                    }
                    if (d == quote) {
                        if (j + 1 < sql.length() && sql.charAt(j + 1) == quote) {
                            j += 2;
                            continue;
                        }
                        closed = true;
                        j++;
                        break;
                    }
                    j++;
                }
                if (!closed) {
                    return null;
                }
                out.append(replacement);
                i = j;
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }
}

