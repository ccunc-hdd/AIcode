package com.huidiandian.ai.service.agent.helper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.helper.DataServiceSqlNormalizer;

/**
 * 从 CLI Agent 工作区读取数据服务 custom_sql 产物。
 *
 * @author huidiandian
 */
@Component
public class AgentDataServiceSqlResultHelper {

    private static final Pattern AI_PROPERTIES_PATTERN = Pattern.compile(
            "<ai_properties>([\\s\\S]*?)</ai_properties>", Pattern.CASE_INSENSITIVE);

    private static final Pattern MARKDOWN_SQL_FENCE = Pattern.compile("```sql\\s*", Pattern.CASE_INSENSITIVE);

    /**
     * 读取工作区 {@code dataServiceSql/<serviceCode>.sql} 并规范化为可落库的 custom_sql。
     *
     * @param taskDir     任务工作区根目录
     * @param serviceCode 数据服务编码
     * @return 纯 SQL（已剔除 ai_properties 与 Markdown 包裹）
     */
    public String readCustomSql(Path taskDir, String serviceCode) {
        if (taskDir == null || StringUtils.isEmpty(serviceCode)) {
            throw new ServiceException("读取 SQL 产物失败：工作区或服务编码为空");
        }
        Path sqlFile = taskDir.resolve("dataServiceSql").resolve(serviceCode + ".sql").normalize();
        if (!sqlFile.startsWith(taskDir.normalize()) || !Files.isRegularFile(sqlFile)) {
            throw new ServiceException("工作区未生成 SQL 文件: dataServiceSql/" + serviceCode + ".sql");
        }
        String raw;
        try {
            raw = Files.readString(sqlFile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ServiceException("读取 SQL 产物失败: " + e.getMessage());
        }
        if (StringUtils.isEmpty(raw.trim())) {
            throw new ServiceException("SQL 产物文件为空: dataServiceSql/" + serviceCode + ".sql");
        }
        return normalizeOutput(raw);
    }

    /**
     * 剥离 ai_properties、Markdown 围栏与行首 sql 残留。
     */
    static String normalizeOutput(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return "";
        }
        String sql = raw.trim();
        sql = MARKDOWN_SQL_FENCE.matcher(sql).replaceAll("");
        sql = sql.replace("```", "");
        if (sql.regionMatches(true, 0, "sql", 0, 3)) {
            sql = sql.replaceFirst("(?i)^sql\\s+", "");
        }
        sql = sql.replaceAll("(?is)--\\s*<ai_properties>[\\s\\S]*?</ai_properties>\\s*", "");
        sql = AI_PROPERTIES_PATTERN.matcher(sql).replaceAll("");
        sql = DataServiceSqlNormalizer.normalize(sql.trim());
        return sql.trim();
    }

    /**
     * 从原始产物（含 ai_properties）解析 JSON 属性块文本（已去掉行首 {@code --}）。
     */
    static String extractAiPropertiesJson(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return null;
        }
        Matcher matcher = AI_PROPERTIES_PATTERN.matcher(raw);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1).replaceAll("(?m)^\\s*--\\s?", "").trim();
    }
}
