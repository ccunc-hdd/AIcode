package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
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
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;

/**
 * DataServiceHelper 辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeDataServiceHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeDataServiceHelper.class);

    /** AI 占位/幻觉服务编码，非真实 api_xxx 数据服务 */
    private static final Set<String> PLACEHOLDER_SERVICE_CODES = new HashSet<>(Arrays.asList(
            "entity", "custom", "default", "example", "test", "placeholder", "your_service", "service_code"));
    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    public List<SysLcDataService> parseDataServiceJson(String jsonText) {
        if (StringUtils.isEmpty(jsonText)) {
            return new ArrayList<>();
        }
        String trimmed = jsonText.trim();
        if (trimmed.matches("(?i).*\\b(无需|no service|none)\\b.*") && !trimmed.startsWith("[")) {
            return new ArrayList<>();
        }
        try {
            List<SysLcDataService> list = JSON.parseArray(trimmed, SysLcDataService.class);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            log.warn("步骤 1.3 数据服务 JSON 解析失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 从步骤 1.2 的 SQL 设计文档中构建数据服务配置（AI 步骤 1.3 失败时的兜底）
     */

    public List<SysLcDataService> buildDataServicesFromSqlDesign(String step12Result) {
        List<SysLcDataService> services = new ArrayList<>();
        if (StringUtils.isEmpty(step12Result)) {
            return services;
        }
        String content = step12Result;
        int startIdx = content.indexOf("<sqls>");
        int endIdx = content.indexOf("</sqls>");
        if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
            content = content.substring(startIdx + 6, endIdx);
        }
        Pattern servicePattern = Pattern.compile("###\\s*服务\\s*\\d+[：:]([^\\n]+)", Pattern.MULTILINE);
        Matcher serviceMatcher = servicePattern.matcher(content);
        List<Integer> serviceStarts = new ArrayList<>();
        List<String> serviceNames = new ArrayList<>();
        while (serviceMatcher.find()) {
            serviceStarts.add(serviceMatcher.start());
            serviceNames.add(serviceMatcher.group(1).trim());
        }
        for (int i = 0; i < serviceStarts.size(); i++) {
            int blockEnd = (i + 1 < serviceStarts.size()) ? serviceStarts.get(i + 1) : content.length();
            String block = content.substring(serviceStarts.get(i), blockEnd);
            String code = extractServiceCodeFromBlock(block);
            String sql = extractServiceSqlFromBlock(block);
            if (StringUtils.isEmpty(code) || StringUtils.isEmpty(sql)) {
                continue;
            }
            SysLcDataService service = new SysLcDataService();
            service.setName(serviceNames.get(i));
            service.setCode(code);
            service.setCustomSql(sql);
            service.setReqParamsJson(sqlHelper.buildReqParamsJsonFromBlock(block, sql));
            service.setResParamsJson(buildResParamsJsonFromSql(block, sql));
            services.add(service);
        }
        return services;
    }

    private String buildResParamsJsonFromSql(String block, String sql) {
        List<Map<String, String>> params = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        int resIdx = block.indexOf("响应参数");
        if (resIdx != -1) {
            String section = block.substring(resIdx);
            Pattern linePattern = Pattern.compile("`([a-zA-Z_][a-zA-Z0-9_]*)`");
            Matcher matcher = linePattern.matcher(section);
            while (matcher.find()) {
                String name = matcher.group(1);
                if (seen.add(name)) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("name", name);
                    item.put("type", "String");
                    params.add(item);
                }
            }
        }
        if (params.isEmpty()) {
            for (String field : fieldMappingHelper.extractSelectOutputFields(sql)) {
                if (seen.add(field)) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("name", field);
                    item.put("type", "String");
                    params.add(item);
                }
            }
        }
        return params.isEmpty() ? "[]" : JSON.toJSONString(params);
    }

    public String extractServiceCodeFromBlock(String block) {
        Pattern codePattern = Pattern.compile("编码建议[：:]\\s*`?(api_[a-zA-Z0-9_]+)`?", Pattern.CASE_INSENSITIVE);
        Matcher matcher = codePattern.matcher(block);
        if (matcher.find()) {
            return matcher.group(1);
        }
        matcher = Pattern.compile("`(api_[a-zA-Z0-9_]+)`").matcher(block);
        return matcher.find() ? matcher.group(1) : null;
    }

    public String extractServiceSqlFromBlock(String block) {
        Pattern fencePattern = Pattern.compile("```(?:sql)?\\s*([\\s\\S]+?)\\s*```");
        Matcher fenceMatcher = fencePattern.matcher(block);
        if (fenceMatcher.find()) {
            return fenceMatcher.group(1).trim();
        }
        int sqlLabelIdx = block.indexOf("SQL 语句");
        if (sqlLabelIdx == -1) {
            return null;
        }
        String afterLabel = block.substring(sqlLabelIdx);
        int firstLineEnd = afterLabel.indexOf('\n');
        if (firstLineEnd == -1) {
            return null;
        }
        StringBuilder sqlBuilder = new StringBuilder();
        String[] lines = afterLabel.substring(firstLineEnd + 1).split("\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("### ")
                    || trimmed.startsWith("- 请求参数")
                    || trimmed.startsWith("- 响应参数")
                    || trimmed.startsWith("请求参数")
                    || trimmed.startsWith("响应参数")) {
                break;
            }
            if (trimmed.startsWith("- 编码") || (trimmed.isEmpty() && sqlBuilder.length() == 0)) {
                continue;
            }
            if (trimmed.startsWith("-") && !trimmed.toUpperCase().startsWith("- SELECT")
                    && !trimmed.toUpperCase().startsWith("- UPDATE")) {
                continue;
            }
            String sqlLine = trimmed.startsWith("- ") ? trimmed.substring(2) : line;
            sqlBuilder.append(sqlLine).append("\n");
            if (trimmed.endsWith(";")) {
                break;
            }
        }
        return sqlBuilder.toString().trim();
    }

    /**
     * 根据最终脚本中引用的数据服务编码，从 SQL 设计结果补全缺失的服务配置
     */

    public void reconcileServicesFromScript(List<SysLcDataService> services, String script, String step12Result) {
        reconcileServicesFromScriptChecked(services, script, step12Result);
    }

    /**
     * 检查 Script 中引用的服务编码是否全部存在，缺失时尝试从 SQL 设计结果补全。
     *
     * @return 仍未能解决的服务编码列表（空表示全部已补全）
     */
    public List<String> reconcileServicesFromScriptChecked(List<SysLcDataService> services, String script,
            String step12Result) {
        List<String> unresolved = new ArrayList<>();
        if (StringUtils.isEmpty(script)) {
            return unresolved;
        }
        Set<String> referencedCodes = extractDataServiceCodesFromScript(script);
        if (referencedCodes.isEmpty()) {
            return unresolved;
        }
        Set<String> existingCodes = new LinkedHashSet<>();
        if (services != null) {
            for (SysLcDataService service : services) {
                if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                    existingCodes.add(service.getCode());
                }
            }
        }
        Map<String, SysLcDataService> sqlDesignMap = new LinkedHashMap<>();
        for (SysLcDataService service : buildDataServicesFromSqlDesign(step12Result)) {
            sqlDesignMap.put(service.getCode(), service);
        }
        for (String code : referencedCodes) {
            if (existingCodes.contains(code)) {
                continue;
            }
            SysLcDataService matched = sqlDesignMap.get(code);
            if (matched != null) {
                if (services != null) {
                    services.add(matched);
                }
                existingCodes.add(code);
                log.info("从 SQL 设计结果补全缺失的数据服务: {}", code);
            } else if (isChartOrStatsServiceCode(code)) {
                if (services != null) {
                    services.add(buildChartStatsPlaceholder(code));
                }
                existingCodes.add(code);
                log.info("为图表/统计 Script 引用补建占位数据服务: {}", code);
            } else {
                log.warn("脚本引用了数据服务 {}，但在 SQL 设计结果中未找到对应配置", code);
                unresolved.add(code);
            }
        }
        return unresolved;
    }

    /**
     * 查找所有类型为 list 的数据服务（供 fixListQueryParams 全量修正使用）
     */
    public List<SysLcDataService> findAllListDataServices(List<SysLcDataService> services) {
        List<SysLcDataService> result = new ArrayList<>();
        if (services == null || services.isEmpty()) {
            return result;
        }
        for (SysLcDataService service : services) {
            if (service != null && StringUtils.isNotEmpty(service.getCode())
                    && service.getCode().contains("list")) {
                result.add(service);
            }
        }
        // 若没有 code 含 list 的，取全部非 chart/stats 服务
        if (result.isEmpty()) {
            for (SysLcDataService service : services) {
                if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                    String code = service.getCode();
                    if (!code.contains("chart") && !code.contains("stats") && !code.contains("count")) {
                        result.add(service);
                    }
                }
            }
        }
        return result;
    }

    public Set<String> extractDataServiceCodesFromScript(String script) {
        Set<String> codes = new LinkedHashSet<>();
        Pattern pattern = Pattern.compile("/api/lc/data-service/([a-zA-Z0-9_]+)");
        Matcher matcher = pattern.matcher(script);
        while (matcher.find()) {
            String code = matcher.group(1);
            if (!isPlaceholderServiceCode(code)) {
                codes.add(code);
            }
        }
        return codes;
    }

    public boolean isPlaceholderServiceCode(String code) {
        if (StringUtils.isEmpty(code)) {
            return true;
        }
        String lower = code.toLowerCase();
        if (PLACEHOLDER_SERVICE_CODES.contains(lower)) {
            return true;
        }
        return !code.startsWith("api_") && code.length() < 12;
    }

    public List<String> filterResolvableServiceCodes(List<String> unresolved) {
        List<String> real = new ArrayList<>();
        for (String code : unresolved) {
            if (!isPlaceholderServiceCode(code)) {
                real.add(code);
            }
        }
        return real;
    }

    public void enrichServicesReqParams(List<SysLcDataService> services) {
        if (services == null) {
            return;
        }
        for (SysLcDataService service : services) {
            if (service == null || StringUtils.isEmpty(service.getCustomSql())) {
                continue;
            }
            String normalizedSql = sqlHelper.normalizeDataServiceSql(service.getCustomSql());
            service.setCustomSql(normalizedSql);
            Set<String> sqlParams = sqlHelper.extractSqlParams(normalizedSql);
            if (!sqlParams.isEmpty()) {
                service.setReqParamsJson(sqlHelper.buildReqParamsJson(sqlParams));
            }
        }
    }

    /**
     * 将 WHERE 中误用 SELECT 别名（camelCase）的冒号入参，规范为对应物理下划线列名
     */

    public SysLcDataService findListDataService(List<SysLcDataService> services) {
        if (services == null || services.isEmpty()) {
            return null;
        }
        for (SysLcDataService service : services) {
            if (service.getCode() != null && service.getCode().contains("list")) {
                return service;
            }
        }
        return services.get(0);
    }

    /**
     * 修正列表查询请求体参数名，使其与数据服务 SQL 占位符一致
     */

    private boolean isChartOrStatsServiceCode(String code) {
        if (StringUtils.isEmpty(code)) {
            return false;
        }
        String lower = code.toLowerCase();
        return lower.startsWith("api_chart_") || lower.startsWith("api_stats_");
    }

    private SysLcDataService buildChartStatsPlaceholder(String code) {
        SysLcDataService service = new SysLcDataService();
        service.setCode(code);
        service.setName(code);
        service.setCustomSql("SELECT 1 AS placeholder WHERE 1 = 0");
        service.setReqParamsJson("[]");
        service.setResParamsJson("[]");
        return service;
    }

}