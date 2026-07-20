package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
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

    /**
     * AI 占位/幻觉服务编码，非真实 api_xxx 数据服务
     */
    private static final Set<String> PLACEHOLDER_SERVICE_CODES = new HashSet<>(Arrays.asList(
            "entity", "custom", "default", "example", "test", "placeholder", "your_service", "service_code"));

    private static final Pattern HAS_CHINESE = Pattern.compile("[\\u4e00-\\u9fa5]");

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
     * 从步骤 1.2 的 SQL 设计文档中构建数据服务配置（AI 步骤 1.3 失败时的兜底）。
     * 支持两种 SQL 输出格式：
     * 1. 旧格式：&lt;sqls&gt; 包裹 + ### 服务 N： 标记
     * 2. 新格式（一键编写 W2）：&lt;sql_block&gt; 包裹 + -- service: api_xxx 标记
     */
    public List<SysLcDataService> buildDataServicesFromSqlDesign(String step12Result) {
        List<SysLcDataService> services = new ArrayList<>();
        if (StringUtils.isEmpty(step12Result)) {
            return services;
        }
        String content = stripSqlWrapper(step12Result);

        // 先尝试旧格式：### 服务 N：
        Pattern servicePattern = Pattern.compile("###\\s*服务\\s*\\d+[：:]([^\\n]+)", Pattern.MULTILINE);
        Matcher serviceMatcher = servicePattern.matcher(content);
        List<Integer> serviceStarts = new ArrayList<>();
        List<String> serviceNames = new ArrayList<>();
        while (serviceMatcher.find()) {
            serviceStarts.add(serviceMatcher.start());
            serviceNames.add(serviceMatcher.group(1).trim());
        }
        if (!serviceStarts.isEmpty()) {
            for (int i = 0; i < serviceStarts.size(); i++) {
                int blockEnd = (i + 1 < serviceStarts.size()) ? serviceStarts.get(i + 1) : content.length();
                String block = content.substring(serviceStarts.get(i), blockEnd);
                String code = extractServiceCodeFromBlock(block);
                String sql = extractServiceSqlFromBlock(block);
                if (StringUtils.isEmpty(code) || StringUtils.isEmpty(sql)) {
                    continue;
                }
                SysLcDataService service = new SysLcDataService();
                service.setCode(code);
                service.setName(resolveChineseServiceName(code, serviceNames.get(i)));
                service.setCustomSql(sql);
                service.setReqParamsJson(sqlHelper.buildReqParamsJsonFromBlock(block, sql));
                service.setResParamsJson(buildResParamsJsonFromSql(block, sql));
                services.add(service);
            }
            return services;
        }

        // 兜底：尝试新格式 -- service: api_xxx
        return buildDataServicesFromServiceComments(content);
    }

    /**
     * 剥离 &lt;sqls&gt; 或 &lt;sql_block&gt; 外层包裹。
     */
    private String stripSqlWrapper(String raw) {
        if (raw == null) {
            return raw;
        }
        String content = raw;
        int startIdx = content.indexOf("<sqls>");
        int endIdx = content.indexOf("</sqls>");
        if (startIdx == -1 || endIdx <= startIdx) {
            startIdx = content.indexOf("<sql_block>");
            endIdx = content.indexOf("</sql_block>");
        }
        if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
            int prefixLen = content.startsWith("<sqls>", startIdx) ? 6 : "<sql_block>".length();
            content = content.substring(startIdx + prefixLen, endIdx);
        }
        return content;
    }

    /**
     * 从 -- service: api_xxx 格式的 SQL 块中构建数据服务配置。
     * 支持：-- service: api_xxx | 中文名称
     */
    private List<SysLcDataService> buildDataServicesFromServiceComments(String content) {
        List<SysLcDataService> services = new ArrayList<>();
        if (StringUtils.isEmpty(content)) {
            return services;
        }
        String[] lines = content.split("\n");
        String currentCode = null;
        String currentName = null;
        StringBuilder sqlBuilder = new StringBuilder();
        boolean inSql = false;

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("-- service:")) {
                flushServiceComment(services, currentCode, currentName, sqlBuilder);
                String head = trimmed.substring("-- service:".length()).trim();
                int pipe = head.indexOf('|');
                if (pipe >= 0) {
                    currentCode = head.substring(0, pipe).trim();
                    currentName = head.substring(pipe + 1).trim();
                } else {
                    currentCode = head;
                    currentName = null;
                }
                sqlBuilder = new StringBuilder();
                inSql = false;
            } else if (currentCode != null && inSql && isSqlTrailerLine(trimmed)) {
                // SQL 未以分号结束时，LLM 常把 field_mappings / markdown 粘在后面
                inSql = false;
            } else if (currentCode != null && (isSqlStart(trimmed) || inSql)) {
                inSql = true;
                sqlBuilder.append(line).append("\n");
                if (trimmed.endsWith(";")) {
                    inSql = false;
                }
            }
        }
        flushServiceComment(services, currentCode, currentName, sqlBuilder);
        return services;
    }

    /**
     * 判断是否为 SQL 语句起始（SELECT 或 WITH/CTE）。
     */
    public static boolean isSqlStart(String trimmed) {
        if (StringUtils.isEmpty(trimmed)) {
            return false;
        }
        String upper = trimmed.toUpperCase();
        return upper.startsWith("SELECT") || upper.startsWith("WITH");
    }

    /**
     * 判断是否为 SQL 之后的尾部噪音行（field_mappings、围栏、JSON）。
     */
    public static boolean isSqlTrailerLine(String trimmed) {
        if (StringUtils.isEmpty(trimmed)) {
            return false;
        }
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("field_mappings") || lower.startsWith("<field_mappings")) {
            return true;
        }
        if (trimmed.startsWith("```")) {
            return true;
        }
        // 围栏剥离后残留的语言标签（```json → json），否则会拼进 SQL 导致 EXPLAIN near 'json'
        if ("json".equals(lower) || "sql".equals(lower) || "sql_block".equals(lower)) {
            return true;
        }
        char c = trimmed.charAt(0);
        return c == '[' || c == '{';
    }

    private void flushServiceComment(List<SysLcDataService> services, String code, String nameHint,
            StringBuilder sqlBuilder) {
        if (code == null || sqlBuilder.length() == 0) {
            return;
        }
        String sql = sqlBuilder.toString().trim();
        if (sql.isEmpty()) {
            return;
        }
        SysLcDataService service = new SysLcDataService();
        service.setCode(code);
        service.setName(resolveChineseServiceName(code, nameHint));
        service.setCustomSql(sql);
        service.setReqParamsJson(sqlHelper.buildReqParamsJsonFromBlock("", sql));
        service.setResParamsJson(buildResParamsJsonFromSql("", sql));
        services.add(service);
    }

    /**
     * 解析中文服务名：候选名含中文则采用，否则按 code 前缀中文兜底，禁止用纯英文 code 当名称。
     */
    public String resolveChineseServiceName(String code, String candidateName) {
        if (StringUtils.isNotEmpty(candidateName) && HAS_CHINESE.matcher(candidateName).find()) {
            return candidateName.trim();
        }
        return chineseFallbackName(code);
    }

    private String chineseFallbackName(String code) {
        if (code == null) {
            return "数据查询服务";
        }
        String lower = code.toLowerCase();
        if (lower.startsWith("api_stats_")) {
            return "统计指标服务";
        }
        if (lower.startsWith("api_chart_")) {
            return "图表数据服务";
        }
        if (lower.startsWith("api_list_")) {
            return "列表查询服务";
        }
        if (lower.startsWith("api_native_")) {
            return "原生展示服务";
        }
        return "数据查询服务";
    }

    private String buildResParamsJsonFromSql(String block, String sql) {
        List<Map<String, Object>> params = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        int resIdx = block.indexOf("响应参数");
        if (resIdx != -1) {
            String section = block.substring(resIdx);
            String[] lines = section.split("\n");
            for (String line : lines) {
                if (line.trim().startsWith("#") && !line.contains("响应参数")) {
                    break;
                }
                Pattern linePattern = Pattern.compile("`([a-zA-Z_][a-zA-Z0-9_]*)`([\\s\\S]*)");
                Matcher matcher = linePattern.matcher(line);
                if (matcher.find()) {
                    String name = matcher.group(1);
                    if (seen.add(name)) {
                        String desc = matcher.group(2).trim();
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("name", name);
                        item.put("type", "String");

                        String compType = "input";
                        if (desc.contains("select") || desc.contains("下拉")) {
                            compType = "select";
                        } else if (desc.contains("date") || desc.contains("日期")) {
                            compType = desc.contains("time") || desc.contains("时间") ? "datetime" : "date";
                        } else if (desc.contains("upload") || desc.contains("图片") || desc.contains("上传")) {
                            compType = "upload-image";
                        } else if (desc.contains("radio") || desc.contains("单选")) {
                            compType = "radio";
                        } else if (desc.contains("textarea") || desc.contains("多行")) {
                            compType = "textarea";
                        }
                        item.put("componentType", compType);

                        String cleanedDesc = desc.replaceAll("(?i)(String|Number|Boolean|Date|datetime|select|radio|upload-image|upload|textarea|input|options|dictType|：|:|：|-|——|\\s+)", "");
                        Pattern chinesePattern = Pattern.compile("([\\u4e00-\\u9fa5]+)");
                        Matcher chMatcher = chinesePattern.matcher(cleanedDesc);
                        String comment = name;
                        if (chMatcher.find()) {
                            comment = chMatcher.group(1);
                        }
                        // ⚠️ CRITICAL: 使用 'desc' 而非 'columnComment'，以符合前端 LcList 组件的字段映射规范
                        item.put("desc", comment);

                        if (desc.contains("options")) {
                            int optIdx = desc.indexOf("options");
                            Pattern jsonArrPattern = Pattern.compile("\\[[\\s\\S]*?\\]");
                            Matcher jsonMatcher = jsonArrPattern.matcher(desc.substring(optIdx));
                            if (jsonMatcher.find()) {
                                item.put("options", jsonMatcher.group(0));
                            }
                        }
                        params.add(item);
                    }
                }
            }
        }
        if (params.isEmpty()) {
            String[] sqlLines = sql.split("\n");
            Map<String, String> fieldComments = new HashMap<>();
            for (String sqlLine : sqlLines) {
                String trimmed = sqlLine.trim();
                int commentIdx = trimmed.indexOf("--");
                if (commentIdx == -1) {
                    commentIdx = trimmed.indexOf("/*");
                }
                if (commentIdx != -1) {
                    String commentText = trimmed.substring(commentIdx).replaceAll("(--|/\\*|\\*/)", "").trim();
                    String codePart = trimmed.substring(0, commentIdx).trim();
                    String cleanCode = codePart.replaceAll("[,;\\s]+$", "");
                    int lastSpace = cleanCode.lastIndexOf(' ');
                    String alias = lastSpace != -1 ? cleanCode.substring(lastSpace + 1) : cleanCode;
                    alias = alias.replace("`", "");
                    if (alias.matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
                        String camelAlias = LowcodeVueTextUtil.toCamelCase(alias);
                        fieldComments.put(camelAlias, commentText);
                        fieldComments.put(alias, commentText);
                    }
                }
            }

            for (String field : fieldMappingHelper.extractSelectOutputFields(sql)) {
                if (seen.add(field)) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", field);
                    item.put("type", "String");
                    item.put("componentType", "input");
                    String comment = fieldComments.getOrDefault(field, fieldComments.getOrDefault(LowcodeVueTextUtil.toCamelCase(field), field));
                    // ⚠️ CRITICAL: 使用 'desc' 而非 'columnComment'，以符合前端 LcList 组件的字段映射规范
                    item.put("desc", comment);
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
        if (StringUtils.isEmpty(script)) {
            return codes;
        }
        Pattern pattern = Pattern.compile("/api/lc/data-service/([a-zA-Z0-9_]+)");
        Matcher matcher = pattern.matcher(script);
        while (matcher.find()) {
            String code = matcher.group(1);
            if (!isPlaceholderServiceCode(code)) {
                codes.add(code);
            }
        }
        Pattern generalPattern = Pattern.compile("\\b(api_[a-zA-Z0-9_]+)\\b");
        Matcher generalMatcher = generalPattern.matcher(script);
        while (generalMatcher.find()) {
            String code = generalMatcher.group(1);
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
        // 真实数据服务编码均以 api_ 开头；camelCase 变量名（如 stageCounts）一律视为占位
        return !code.startsWith("api_");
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
        return lower.startsWith("api_");
    }

    private SysLcDataService buildChartStatsPlaceholder(String code) {
        SysLcDataService service = new SysLcDataService();
        service.setCode(code);
        
        String name = code;
        if (code != null) {
            if (code.startsWith("api_stats_")) {
                name = "统计指标占位服务(" + code + ")";
            } else if (code.startsWith("api_chart_")) {
                name = "图表数据占位服务(" + code + ")";
            } else if (code.startsWith("api_list_")) {
                name = "列表查询占位服务(" + code + ")";
            } else if (code.startsWith("api_native_")) {
                name = "原生展示占位服务(" + code + ")";
            } else {
                name = "AI数据占位服务(" + code + ")";
            }
        }
        service.setName(name);
        
        service.setCustomSql("SELECT 1 AS placeholder WHERE 1 = 0");
        service.setReqParamsJson("[]");
        service.setResParamsJson("[]");
        return service;
    }

}
