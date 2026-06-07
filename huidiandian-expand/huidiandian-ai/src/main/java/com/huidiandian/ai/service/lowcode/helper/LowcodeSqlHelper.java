package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.utils.StringUtils;

/**
 * SqlHelper 辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeSqlHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeSqlHelper.class);
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<String> extractSqls(String content) {
        List<String> sqls = new ArrayList<>();
        int startIdx = content.indexOf("<sqls>");
        int endIdx = content.indexOf("</sqls>");
        String target = content;
        if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
            target = content.substring(startIdx + 6, endIdx);
        }
        
        Pattern pattern = Pattern.compile("```(?:sql)?\\s*([\\s\\S]+?)\\s*```");
        Matcher matcher = pattern.matcher(target);
        while (matcher.find()) {
            sqls.add(matcher.group(1).trim());
        }
        
        if (sqls.isEmpty()) {
            String[] lines = target.split("\n");
            StringBuilder sb = new StringBuilder();
            boolean recording = false;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.toUpperCase().startsWith("SELECT") || trimmed.toUpperCase().startsWith("UPDATE")) {
                    recording = true;
                }
                if (recording) {
                    if (trimmed.startsWith("-") || trimmed.startsWith("#") || trimmed.isEmpty()) {
                        if (sb.length() > 0) {
                            sqls.add(sb.toString().trim());
                            sb = new StringBuilder();
                            recording = false;
                        }
                    } else {
                        sb.append(line).append("\n");
                    }
                }
            }
            if (sb.length() > 0) {
                sqls.add(sb.toString().trim());
            }
        }
        return sqls;
    }

    public String validateSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return "SQL语句为空";
        }
        
        String lowerSql = sql.toLowerCase();
        String[] bannedKeywords = {
            "delete", "drop", "alter", "truncate", "create", 
            "rollback", "rename", "comment", "grant", "revoke", "commit"
        };
        for (String keyword : bannedKeywords) {
            if (lowerSql.matches(".*\\b" + keyword + "\\b.*")) {
                return "安全规则拦截：包含禁止使用的敏感词 [" + keyword + "]";
            }
        }
        
        try {
            // EXPLAIN 时替换冒号变量为 NULL
            String explainSql = sql.replaceAll(":[a-zA-Z0-9_]+", "NULL");
            // 移除可能导致 EXPLAIN 编译报错的 LIMIT 限制
            explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+\\d+(\\s*,\\s*\\d+)?", "");
            explainSql = explainSql.replaceAll("(?i)\\bLIMIT\\b\\s+NULL", "");
            
            jdbcTemplate.execute("EXPLAIN " + explainSql);
            return LowcodeAgentConstants.SQL_VALIDATE_SUCCESS;
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    /**
     * 合并 Template + Script + Style，并执行全部后处理规范化
     */

    public Set<String> extractSqlParams(String sql) {
        Set<String> params = new LinkedHashSet<>();
        if (StringUtils.isEmpty(sql)) {
            return params;
        }
        Pattern pattern = Pattern.compile("(?<!:):([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            String paramName = matcher.group(1);
            if (!"_limit".equals(paramName) && !"_offset".equals(paramName)) {
                params.add(paramName);
            }
        }
        return params;
    }

    /**
     * 从 SQL 设计文档块中构建请求参数 JSON，优先解析文档描述，兜底从 SQL 占位符提取
     */

    public String normalizeDataServiceSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        Map<String, String> paramRename = new LinkedHashMap<>();
        Pattern wherePattern = Pattern.compile(
                "t\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b[^:]*:([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = wherePattern.matcher(sql);
        while (matcher.find()) {
            String physicalCol = matcher.group(1);
            String paramName = matcher.group(2);
            if (paramName.equals(physicalCol)) {
                continue;
            }
            String context = matcher.group(0);
            String targetParam;
            if (context.matches("(?i).*(>=|>\\s).*") && isStartDateParam(paramName)) {
                targetParam = physicalCol + "_start";
            } else if (context.matches("(?i).*(<=|<\\s).*") && isEndDateParam(paramName)) {
                targetParam = physicalCol + "_end";
            } else {
                targetParam = physicalCol;
            }
            paramRename.put(paramName, targetParam);
        }
        if (paramRename.isEmpty()) {
            return sql;
        }
        String result = sql;
        for (Map.Entry<String, String> entry : paramRename.entrySet()) {
            result = result.replaceAll(":" + Pattern.quote(entry.getKey()) + "\\b", ":" + entry.getValue());
        }
        log.info("已规范化数据服务 SQL 入参占位符: {}", paramRename);
        return result;
    }

    public String buildReqParamsJson(Set<String> paramNames) {
        List<Map<String, String>> params = new ArrayList<>();
        for (String paramName : paramNames) {
            Map<String, String> item = new HashMap<>();
            item.put("name", paramName);
            item.put("type", "String");
            item.put("desc", "");
            params.add(item);
        }
        return JSON.toJSONString(params);
    }

    public String buildReqParamsJsonFromBlock(String block, String sql) {
        List<Map<String, String>> params = new ArrayList<>();
        int reqIdx = block.indexOf("请求参数");
        if (reqIdx != -1) {
            String section = block.substring(reqIdx);
            int resIdx = section.indexOf("响应参数");
            if (resIdx != -1) {
                section = section.substring(0, resIdx);
            }
            Pattern linePattern = Pattern.compile("`([a-zA-Z_][a-zA-Z0-9_]*)`");
            Matcher matcher = linePattern.matcher(section);
            Set<String> seen = new LinkedHashSet<>();
            while (matcher.find()) {
                String name = matcher.group(1);
                if (seen.add(name)) {
                    Map<String, String> item = new HashMap<>();
                    item.put("name", name);
                    item.put("type", "String");
                    item.put("desc", "");
                    params.add(item);
                }
            }
        }
        if (params.isEmpty()) {
            for (String paramName : extractSqlParams(sql)) {
                Map<String, String> item = new HashMap<>();
                item.put("name", paramName);
                item.put("type", "String");
                item.put("desc", "");
                params.add(item);
            }
        }
        return params.isEmpty() ? "[]" : JSON.toJSONString(params);
    }

    /**
     * 补全数据服务的 reqParamsJson（AI 输出或兜底构建时可能为空数组）
     */

    public boolean isStartDateParam(String paramName) {
        return "startDate".equals(paramName) || paramName.endsWith("Start") || paramName.endsWith("_start");
    }

    public boolean isEndDateParam(String paramName) {
        return "endDate".equals(paramName) || paramName.endsWith("End") || paramName.endsWith("_end");
    }

}